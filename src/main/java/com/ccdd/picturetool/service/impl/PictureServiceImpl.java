package com.ccdd.picturetool.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ccdd.picturetool.api.aliyun.AliYunAiApi;
import com.ccdd.picturetool.api.aliyun.model.request.CreatePictureOutPaintingRequest;
import com.ccdd.picturetool.api.aliyun.model.response.CreatePictureOutPaintingResponse;
import com.ccdd.picturetool.constant.CaffeineKeyConstant;
import com.ccdd.picturetool.constant.RedisKeyConstant;
import com.ccdd.picturetool.enums.PictureReviewStatusEnum;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.BloomFilterManager;
import com.ccdd.picturetool.manager.COSManager;
import com.ccdd.picturetool.manager.upload.PictureUploadByFile;
import com.ccdd.picturetool.manager.upload.PictureUploadByURL;
import com.ccdd.picturetool.manager.upload.PictureUploadTemplate;
import com.ccdd.picturetool.mapper.PictureMapper;
import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.picture.*;
import com.ccdd.picturetool.model.response.PictureResponse;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import com.ccdd.picturetool.service.PictureService;
import com.ccdd.picturetool.service.SpaceService;
import com.ccdd.picturetool.service.UserService;
import com.ccdd.picturetool.util.ColorSimilarityUtil;
import com.ccdd.picturetool.util.cache.CacheClient;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.awt.*;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * @author 20906
 * @description 针对表【picture(图片表)】的数据库操作Service实现
 * @createDate 2025-11-15 20:44:47
 */
@Service
@Slf4j
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureService {

    @Resource
    private COSManager cosManager;

    @Resource
    @Lazy
    private PictureService pictureService;

    @Resource
    private UserService userService;

    @Resource
    private PictureUploadByFile pictureUploadByFile;

    @Resource
    private PictureUploadByURL pictureUploadByUrl;

    @Resource
    private BloomFilterManager bloomFilterManager;

    @Resource
    private CacheClient cacheClient;

    @Resource
    private SpaceService spaceService;

    @Resource
    private AliYunAiApi aliYunAiApi;

    /**
     * 图片上传
     *
     * @param pictureUploadRequest
     * @param inputSource
     * @return
     */
    @Override
    public PictureResponse pictureUpload(PictureUploadRequest pictureUploadRequest, Object inputSource, User loginUser, String pictureName) {
        Long pictureId = pictureUploadRequest.getPictureId();
        Long spaceId = pictureUploadRequest.getSpaceId();
        if (spaceId != null) {
            // 校验空间是否存在
            Space space = spaceService.getById(spaceId);
            ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在，无法上传图片");
        }
        PictureUploadResponse pictureUploadResponse;
        Picture picture = null;
        String uploadPathPrefix;
        if (pictureId == null) {
            // 新增图片上传逻辑
            // 构建文件上传路径前缀
            if (spaceId == null) {
                // 公共图库上传逻辑
                uploadPathPrefix = String.format("public/%s", loginUser.getId());
            } else {
                // 私有空间上传逻辑
                uploadPathPrefix = String.format("space/%s", spaceId);
                // 不能往别人的空间上传图片
                Space space = spaceService.getById(spaceId);
                ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在，无法上传图片");
                ThrowUtil.throwIf(ObjUtil.notEqual(space.getUserId(), loginUser.getId()),
                        ErrorCode.NO_AUTH, "无权限往该空间上传图片");
            }
        } else {
            // 更新图片上传逻辑
            // 判断图片是否存在
            picture = lambdaQuery().eq(Picture::getId, pictureId).one();
            ThrowUtil.throwIf(picture == null, ErrorCode.NOT_FOUND, "图片不存在,无法更新");
            // 仅允许图片所有者或管理员更新图片
            ThrowUtil.throwIf(ObjUtil.notEqual(picture.getUserId(), loginUser.getId()) && !userService.isAdmin(loginUser),
                    ErrorCode.NO_AUTH, "无权限更新该图片");
            // 删除旧图片文件
            deleteOldPicture(picture);
            // 更新图片需要更新id和编辑时间
            picture.setEditTime(new Date());
            // 校验空间是否一致
            if (spaceId != null) {
                // 传空间id，说明是私有空间，校验空间id是否和原本一致
                ThrowUtil.throwIf(ObjUtil.notEqual(picture.getSpaceId(), spaceId),
                        ErrorCode.PARAMS_ERROR, "图片空间id不匹配，无法更新");
            }
            // 构建文件上传路径前缀
            uploadPathPrefix = String.format("public/%s", loginUser.getId());
        }
        // 处理不同的输入源
        PictureUploadTemplate pictureUploadTemplate = pictureUploadByFile;
        if (inputSource instanceof String) {
            pictureUploadTemplate = pictureUploadByUrl;
        }
        // 上传图片文件
        pictureUploadResponse = pictureUploadTemplate.uploadFile(uploadPathPrefix, inputSource);
        // 构建图片信息
        if (picture == null) {
            // 如果是新增图片，则需要new一个picture对象
            picture = new Picture();
        }
        // 填充图片审核参数
        picture.setSpaceId(spaceId);
        fillReviewParams(picture, loginUser);
        // 设置图片信息
        picture.setId(pictureId);
        picture.setUserId(loginUser.getId());
        picture.setPictureUrl(pictureUploadResponse.getPictureUrl());
        picture.setPictureName(pictureName == null ? pictureUploadResponse.getPictureName() : pictureName);
        picture.setPictureSize(pictureUploadResponse.getPictureSize());
        picture.setPictureWidth(pictureUploadResponse.getPictureWidth());
        picture.setPictureHeight(pictureUploadResponse.getPictureHeight());
        picture.setPictureScale(pictureUploadResponse.getPictureScale());
        picture.setPictureFormat(pictureUploadResponse.getPictureFormat());
        picture.setThumbnailUrl(pictureUploadResponse.getThumbnailUrl());
        picture.setPictureColor(pictureUploadResponse.getPictureColor());
        // 保存图片信息到数据库
        boolean success = this.saveOrUpdate(picture);
        ThrowUtil.throwIf(!success, ErrorCode.OPERATION_ERROR, "图片信息保存失败");
        // 添加图片id到布隆过滤器
        bloomFilterManager.add(String.valueOf(picture.getId()));
        // 构建返回结果
        return PictureResponse.objToVO(picture);
    }

    /**
     * 删除旧图片
     *
     * @param oldPicture
     */
    @Override
    public void deleteOldPicture(Picture oldPicture) {
        // 判断图片是否被多次引用
        String pictureUrl = oldPicture.getPictureUrl();
        long count = lambdaQuery().eq(Picture::getPictureUrl, pictureUrl).count();
        if (count > 1) {
            return;
        }
        // 删除图片文件
        cosManager.deleteObject(pictureUrl);
        // 删除缩略图文件
        String thumbnailUrl = oldPicture.getThumbnailUrl();
        if (StrUtil.isBlank(thumbnailUrl)) {
            return;
        }
        cosManager.deleteObject(thumbnailUrl);
    }

    /**
     * 拼接查询条件
     *
     * @param picturePageQueryRequest
     * @return
     */
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PicturePageQueryRequest picturePageQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (picturePageQueryRequest == null) {
            return queryWrapper;
        }
        Long id = picturePageQueryRequest.getId();
        Long userId = picturePageQueryRequest.getUserId();
        String pictureName = picturePageQueryRequest.getPictureName();
        String pictureType = picturePageQueryRequest.getPictureType();
        List<String> tags = picturePageQueryRequest.getTags();
        String pictureDesc = picturePageQueryRequest.getPictureDesc();
        Integer pictureWidth = picturePageQueryRequest.getPictureWidth();
        Integer pictureHeight = picturePageQueryRequest.getPictureHeight();
        String pictureFormat = picturePageQueryRequest.getPictureFormat();
        String searchText = picturePageQueryRequest.getSearchText();
        String sortFiled = picturePageQueryRequest.getSortFiled();
        String sorted = picturePageQueryRequest.getSorted();
        Long spaceId = picturePageQueryRequest.getSpaceId();
        Date beginEditTime = picturePageQueryRequest.getBeginEditTime();
        Date endEditTime = picturePageQueryRequest.getEndEditTime();
        boolean spaceIdIsNull = picturePageQueryRequest.isSpaceIdIsNull();
        queryWrapper.eq(ObjUtil.isNotNull(spaceId), "spaceId", spaceId);
        queryWrapper.isNull(spaceIdIsNull, "spaceId");
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotNull(userId), "userId", userId);
        queryWrapper.eq(StrUtil.isNotBlank(pictureType), "pictureType", pictureType);
        queryWrapper.eq(ObjUtil.isNotNull(pictureWidth), "pictureWidth", pictureWidth);
        queryWrapper.eq(ObjUtil.isNotNull(pictureHeight), "pictureHeight", pictureHeight);
        queryWrapper.eq(StrUtil.isNotBlank(pictureFormat), "pictureFormat", pictureFormat);
        queryWrapper.eq("reviewStatus", PictureReviewStatusEnum.ACCEPTED.getStatus());
        queryWrapper.orderBy(StrUtil.isNotBlank(sortFiled), "asc".equals(sorted), sortFiled);
        queryWrapper.ge(ObjUtil.isNotNull(beginEditTime), "editTime", beginEditTime);
        queryWrapper.lt(ObjUtil.isNotNull(endEditTime), "editTime", endEditTime);
        // Json 数组查询
        if (CollUtil.isNotEmpty(tags)) {
            for (String tag : tags) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }
        // 多字段搜索
        if (StrUtil.isNotBlank(searchText)) {
            queryWrapper.and(qw -> qw.like("pictureName", pictureName)
                    .or()
                    .like("pictureDesc", pictureDesc));
        }
         return queryWrapper;
    }

    /**
     * 查询图片分页响应
     *
     * @param picturePageQueryRequest
     * @return
     */
    @Override
    public Page<PictureResponse> queryPictureResponsePage(PicturePageQueryRequest picturePageQueryRequest, User loginUser) {
        int pageNum = picturePageQueryRequest.getPageNum();
        int pageSize = picturePageQueryRequest.getPageSize();
//        Long spaceId = picturePageQueryRequest.getSpaceId();
//        Page<PictureResponse> pictureResponsePage;
//        if (spaceId == null) {
//            // 公共图库，使用缓存
//        } else {
//            // 私有图库，不使用缓存
//        }
//        // 查询本地缓存
//        Cache<String, String> cache = cacheConfig.caffeineInstance();
//        String queryCondition = JSONUtil.toJsonStr(picturePageQueryRequest);
//        String hashKey = Md5Utils.md5Hex(queryCondition.getBytes());
//        String caffeineKey = CaffeineKeyConstant.PICTURE_PAGE_CACHE_KEY + ":" + hashKey;
//        String picturePageJson = cache.getIfPresent(caffeineKey);
//        if (StrUtil.isNotBlank(picturePageJson)) {
//            // 有缓存，直接返回缓存数据
//            log.info("从本地缓存中获取图片分页数据");
//            pictureResponsePage = JSONUtil.toBean(picturePageJson, Page.class);
//            return pictureResponsePage;
//        }
//        // 本地无缓存，查询 Redis 是否有缓存
//        ValueOperations<String, String> opsForValue = stringRedisTemplate.opsForValue();
//        String redisKey = RedisKeyConstant.PICTURE_PAGE_CACHE_KEY + ":" + hashKey;
//        picturePageJson = opsForValue.get(redisKey);
//        if (StrUtil.isNotBlank(picturePageJson)) {
//            // 有缓存，直接返回缓存数据，并设置到本地缓存
//            log.info("从Redis缓存中获取图片分页数据");
//            cache.put(caffeineKey, picturePageJson);
//            pictureResponsePage = JSONUtil.toBean(picturePageJson, Page.class);
//            return pictureResponsePage;
//        }
//        // 分页查询
//        Page<Picture> picturePage = page(new Page<>(pageNum, pageSize),
//                getQueryWrapper(picturePageQueryRequest));
//        pictureResponsePage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
//        List<Picture> pictureList = picturePage.getRecords();
//        List<PictureResponse> pictureResponseList = getPictureResponseList(pictureList);
//        pictureResponsePage.setRecords(pictureResponseList);
//        // 将结果缓存到 Redis 设置 5 - 10 分钟过期时间
//        log.info("将图片分页数据缓存到Redis");
//        opsForValue.set(redisKey,
//                JSONUtil.toJsonStr(pictureResponsePage),
//                300 + RandomUtil.randomInt(0, 301),
//                TimeUnit.SECONDS);
//        // 设置到本地缓存
//        log.info("将图片分页数据缓存到本地缓存");
//        cache.put(caffeineKey, JSONUtil.toJsonStr(pictureResponsePage));
        Long spaceId = picturePageQueryRequest.getSpaceId();
        Page<PictureResponse> pictureResponsePage;
        if (spaceId == null) {
            pictureResponsePage = cacheClient.queryWhitSaveNull(
                    CaffeineKeyConstant.PICTURE_PAGE_CACHE_KEY,
                    RedisKeyConstant.PICTURE_PAGE_CACHE_KEY,
                    picturePageQueryRequest,
                    Page.class,
                    key -> {
                        // 分页查询
                        Page<Picture> pg = page(new Page<>(pageNum, pageSize),
                                getQueryWrapper(picturePageQueryRequest));
                        Page<PictureResponse> picResPage = new Page<>(pg.getCurrent(), pg.getSize(), pg.getTotal());
                        List<Picture> picList = pg.getRecords();
                        List<PictureResponse> picResList = getPictureResponseList(picList);
                        picResPage.setRecords(picResList);
                        return picResPage;
                    },
                    300 + RandomUtil.randomInt(0, 301),
                    TimeUnit.SECONDS
            );
        } else {
            // 私有图库，不使用缓存
            // 校验当前用户是否有权限访问该私有空间
            Space space = spaceService.getById(spaceId);
            ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在");
            if (!loginUser.getId().equals(space.getUserId()) && !userService.isAdmin(loginUser)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "无权限访问该空间图片");
            }
            // 分页查询
            Page<Picture> picturePage = this.page(new Page<>(pageNum, pageSize),
                    getQueryWrapper(picturePageQueryRequest));
            pictureResponsePage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
            List<Picture> pictureList = picturePage.getRecords();
            List<PictureResponse> pictureResponseList = getPictureResponseList(pictureList);
            pictureResponsePage.setRecords(pictureResponseList);
        }
        return pictureResponsePage;
    }

    /**
     * 获取脱敏后的图片响应
     *
     * @param picture
     * @return
     */
    @Override
    public PictureResponse getPictureResponse(Picture picture) {
        PictureResponse pictureResponse = PictureResponse.objToVO(picture);
        // 封装用户信息
        Long userId = pictureResponse.getUserId();
        // 判断用户是否存在
        User user = userService.getById(userId);
        if (user != null) {
            pictureResponse.setUserResponse(User.userToVo(user));
        }
        return pictureResponse;
    }

    @Override
    public PictureResponse queryPictureResponse(PictureQueryRequest pictureQueryRequest, User loginUser) {
        Long pictureId = pictureQueryRequest.getPictureId();
        Long spaceId = pictureQueryRequest.getSpaceId();
        PictureResponse pictureResponse;
        if (spaceId == null) {
            // 公共图库，调用缓存接口查询
            pictureResponse = cacheClient.queryWhitBloomFilter(
                    CaffeineKeyConstant.PICTURE_QUERY_CACHE_KEY,
                    RedisKeyConstant.PICTURE_QUERY_CACHE_KEY,
                    pictureId,
                    PictureResponse.class,
                    key -> {
                        // 查询
                        Picture picture = getById(pictureId);
                        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
                        ThrowUtil.throwIf(ObjUtil.notEqual(picture.getReviewStatus(), PictureReviewStatusEnum.ACCEPTED.getStatus()),
                                ErrorCode.NO_AUTH, "图片未通过审核，无法访问");
                        ThrowUtil.throwIf(picture.getSpaceId() != null,
                                ErrorCode.PARAMS_ERROR, "图片不存在");
                        return getPictureResponse(picture);
                    },
                    300 + RandomUtil.randomInt(0, 301),
                    TimeUnit.SECONDS
            );
        } else {
            // 私有空间，校验当前用户是否有权限访问该私有空间
            // 校验当前用户是否有权限访问该私有空间
            Space space = spaceService.getById(spaceId);
            ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在");
            if (!loginUser.getId().equals(space.getUserId()) && !userService.isAdmin(loginUser)) {
                throw new BusinessException(ErrorCode.NO_AUTH, "无权限访问该空间图片");
            }
            // 查询
            Picture picture = getById(pictureId);
            ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
            ThrowUtil.throwIf(ObjUtil.notEqual(picture.getReviewStatus(), PictureReviewStatusEnum.ACCEPTED.getStatus()),
                    ErrorCode.NO_AUTH, "图片未通过审核，无法访问");
            pictureResponse = getPictureResponse(picture);
        }
        return pictureResponse;
    }

    /**
     * 获取脱敏后的图片响应列表
     *
     * @param pictureList
     * @return
     */
    @Override
    public List<PictureResponse> getPictureResponseList(List<Picture> pictureList) {
        if (CollUtil.isEmpty(pictureList)) {
            return CollUtil.newArrayList();
        }
        List<PictureResponse> pictureResponseList = pictureList.stream().map(this::getPictureResponse).collect(Collectors.toList());
        // 获取用户id列表
        List<Long> userIdList = pictureResponseList.stream()
                .map(PictureResponse::getUserId)
                .distinct()
                .collect(Collectors.toList());
        // 批量获取用户信息
        List<User> userList = userService.listByIds(userIdList);
        // 构建用户id到用户信息的映射
        Map<Long, User> userMap = userList.stream()
                .collect(Collectors.toMap(User::getId, user -> user));
        // 填充用户信息到图片响应中
        for (PictureResponse pictureResponse : pictureResponseList) {
            Long userId = pictureResponse.getUserId();
            User user = userMap.get(userId);
            if (user != null) {
                pictureResponse.setUserResponse(User.userToVo(user));
            }
        }
        return pictureResponseList;
    }

    @Override
    public void fillReviewParams(Picture picture, User loginUser) {
        if (loginUser != null) {
            Long spaceId = picture.getSpaceId();
            if (userService.isAdmin(loginUser)) {
                // 如果是管理员上传，默认通过审核
                picture.setReviewerId(loginUser.getId());
                picture.setReviewTime(new Date());
                picture.setReviewStatus(PictureReviewStatusEnum.ACCEPTED.getStatus());
                picture.setReviewMessage("管理员默认通过");
            } else {
                // 非管理员上传图片
                if (spaceId != null) {
                    // 私有空间上传，默认通过审核
                    picture.setReviewerId(loginUser.getId());
                    picture.setReviewTime(new Date());
                    picture.setReviewStatus(PictureReviewStatusEnum.ACCEPTED.getStatus());
                    picture.setReviewMessage("私有空间上传，默认通过");
                } else {
                    // 公共图库上传，设置为待审核
                    picture.setReviewStatus(PictureReviewStatusEnum.PENDING_REVIEW.getStatus());
                }
            }
        }
    }

    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatch pictureUploadByBatch, User loginUser) {
        // 参数校验
        ThrowUtil.throwIf(pictureUploadByBatch == null,
                ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        String keyword = pictureUploadByBatch.getKeyword();
        String pictureName = pictureUploadByBatch.getPictureName();
        if (StrUtil.isBlank(pictureName)) {
            pictureName = keyword;
        }
        Integer limit = pictureUploadByBatch.getCount();
        if (keyword == null) {
            keyword = "";
        }

        String encoded = URLEncoder.encode(keyword, StandardCharsets.UTF_8);
        String url = "https://www.bing.com/images/search?q=" + encoded;

        Document doc = null;
        try {
            doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0")
                    .timeout(15000)
                    .get();
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "无法连接到Bing图片搜索");
        }

        Elements items = doc.select("a.iusc");

        int count = 0;
        for (Element item : items) {
            if (count >= limit) {
                break;
            }

            String imageUrl = extractImageUrl(item);
            if (imageUrl == null || imageUrl.isEmpty()) {
                continue;
            }

            try {
                String picName = pictureName + "_" + (count + 1);
                this.pictureUpload(null, imageUrl, loginUser, picName);
                log.info("上传成功：{}", imageUrl);
                count++;
            } catch (Exception e) {
                log.error("上传失败：{}", imageUrl, e);
            }
        }
        return count;
    }

    /**
     * 校验图片访问权限
     *
     * @param picture   图片
     * @param loginUser 当前登录用户
     */
    @Override
    public void checkPictureAuth(Picture picture, User loginUser) {
        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            // 公共图库，校验是否为管理员或者图片创建人
            ThrowUtil.throwIf(!userService.isAdmin(loginUser) && !ObjUtil.equal(picture.getUserId(), loginUser.getId()),
                    ErrorCode.NO_AUTH, "无权限访问该图片");
        } else {
            // 私有空间，校验是否为空间管理员
            ThrowUtil.throwIf(ObjUtil.notEqual(picture.getUserId(), loginUser.getId()),
                    ErrorCode.NO_AUTH, "无权限访问该图片");
        }
    }

    /**
     * 编辑图片
     *
     * @param pictureEditRequest 图片编辑请求
     * @param loginUser          当前登录用户
     */
    @Override
    public void editPicture(PictureEditRequest pictureEditRequest, User loginUser) {
        Long pictureId = pictureEditRequest.getId();
        // 判断图片是否存在
        Picture picture = lambdaQuery().eq(Picture::getId, pictureId).one();
        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
        // 判断空间是否存在
        boolean exists = spaceService.lambdaQuery().eq(Space::getId, picture.getSpaceId()).exists();
        ThrowUtil.throwIf(!exists, ErrorCode.PARAMS_ERROR, "图片所属空间不存在，无法编辑图片");
        // 校验权限
        checkPictureAuth(picture, loginUser);
        // 更新图片信息
        BeanUtil.copyProperties(pictureEditRequest, picture);
        List<String> tags = pictureEditRequest.getTags();
        if (CollUtil.isNotEmpty(tags)) {
            picture.setTags(JSONUtil.toJsonStr(tags));
        }
        // 填充图片审核参数
        fillReviewParams(picture, loginUser);
        boolean success = updateById(picture);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "图片更新失败");
    }

    /**
     * 根据颜色相似度查询图片
     *
     * @param spaceId  空间ID
     * @param colorHex 颜色十六进制值
     * @param loginUser 当前登录用户
     */
    @Override
    public List<PictureResponse> queryPictureByColor(Long spaceId, String colorHex, User loginUser) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(spaceId),
                ErrorCode.PARAMS_ERROR, "空间ID不能为空");
        ThrowUtil.throwIf(StrUtil.isBlank(colorHex),
                ErrorCode.PARAMS_ERROR, "颜色十六进制值格式不正确");
        ThrowUtil.throwIf(ObjUtil.isNull(loginUser),
                ErrorCode.NO_LOGIN, "用户未登录，无法访问私有空间图片");
        // 校验空间是否存在
        Space space = spaceService.getById(spaceId);
        ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在");
        // 校验空间权限
        ThrowUtil.throwIf(ObjUtil.notEqual(space.getUserId(), loginUser.getId()),
                ErrorCode.NO_AUTH, "无权限访问该空间图片");
        // 查询当前空间的所有 有图片颜色的图片
        List<Picture> pictureList = lambdaQuery()
                .eq(Picture::getSpaceId, spaceId)
                .isNotNull(Picture::getPictureColor)
                .list();
        // 没有图片颜色，直接返回空列表
        if (CollUtil.isEmpty(pictureList)) {
            return CollUtil.newArrayList();
        }
        // 有图片颜色，计算颜色相似度，取相似度最高的前 50 张图片
        List<PictureResponse> pictureResponseList = pictureList.stream()
                .sorted(Comparator.comparingDouble(picture -> {
                    String picColorHex = picture.getPictureColor();
                    Color c1 = Color.decode(colorHex);
                    Color c2 = Color.decode(picColorHex);
                    // 计算颜色相似度
                    return -ColorSimilarityUtil.getSimilarityScore(c1, c2);
                }))
                .limit(50)
                .map(PictureResponse::objToVO)
                .collect(Collectors.toList());
        // 返回
        return pictureResponseList;
    }

    /**
     * 批量编辑图片
     *
     * @param pictureEditBatchRequest 图片批量编辑请求
     * @param loginUser               当前登录用户
     */
    @Override
    public void editPictureByBatch(PictureEditBatchRequest pictureEditBatchRequest, User loginUser) {
        // 参数校验
        List<Long> ids = pictureEditBatchRequest.getIds();
        Long spaceId = pictureEditBatchRequest.getSpaceId();
        String nameRule = pictureEditBatchRequest.getNameRule();
        String pictureType = pictureEditBatchRequest.getPictureType();
        List<String> tags = pictureEditBatchRequest.getTags();
        ThrowUtil.throwIf(CollUtil.isEmpty(ids),
                ErrorCode.PARAMS_ERROR, "图片ID列表不能为空");
        ThrowUtil.throwIf(ObjUtil.isNull(spaceId),
                ErrorCode.PARAMS_ERROR, "空间ID不能为空");
        // 校验权限
        Space space = spaceService.getById(spaceId);
        ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在");
        ThrowUtil.throwIf(ObjUtil.notEqual(space.getUserId(), loginUser.getId()),
                ErrorCode.NO_AUTH, "无权限往该空间编辑图片");
        // 查询图片列表
        List<Picture> pictureList = lambdaQuery()
                .select(Picture::getId, Picture::getSpaceId)
                .in(Picture::getId, ids)
                .list();
        if (CollUtil.isEmpty(pictureList)) {
            return;
        }
        int count = 1;
        for (Picture picture : pictureList) {
            ThrowUtil.throwIf(ObjUtil.notEqual(picture.getSpaceId(), spaceId),
                    ErrorCode.PARAMS_ERROR, "图片ID：" + picture.getId() + "，不属于该空间，无法编辑");
            // 更新图片类型
            if (StrUtil.isNotBlank(pictureType)) {
                picture.setPictureType(pictureType);
            }
            // 更新图片标签
            if (CollUtil.isNotEmpty(tags)) {
                picture.setTags(JSONUtil.toJsonStr(tags));
            }
            if (StrUtil.isNotBlank(nameRule)) {
                String newName = nameRule.replaceAll("\\{序号}", String.valueOf(count++));
                picture.setPictureName(newName);
            }
        }
        boolean success = pictureService.updateBatchById(pictureList);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "图片批量更新失败");
    }

    /**
     * 创建扩图任务
     *
     * @param createPictureOutPaintingRequest 扩图请求参数
     * @param loginUser 当前登录用户
     * @return
     */
    @Override
    public CreatePictureOutPaintingResponse createPictureOutPainting(com.ccdd.picturetool.model.request.picture.CreatePictureOutPaintingRequest createPictureOutPaintingRequest,
                                                                     User loginUser) {
        // 查询图片
        Long pictureId = createPictureOutPaintingRequest.getPictureId();
        Picture picture = this.getById(pictureId);
        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
        // 校验权限
        checkPictureAuth(picture, loginUser);
        // 发送请求
        CreatePictureOutPaintingRequest request = new CreatePictureOutPaintingRequest();
        request.setModel("image-out-painting");
        CreatePictureOutPaintingRequest.Parameters parameters = new CreatePictureOutPaintingRequest.Parameters();
        parameters.setYScale(1.5D);
        parameters.setXScale(1.5D);
        request.setParameters(parameters);
        CreatePictureOutPaintingRequest.Input input = new CreatePictureOutPaintingRequest.Input();
        input.setImageUrl(picture.getPictureUrl());
        request.setInput(input);
        return aliYunAiApi.createPictureOutPainting(request);
    }

    /**
     * 从 Bing 图片节点中解析图片 URL（尽量获取原图 murl）
     */
    private String extractImageUrl(Element item) {
        String mAttr = item.attr("m");
        if (mAttr != null && !mAttr.isEmpty()) {
            Matcher matcher = Pattern.compile("\"murl\"\\s*:\\s*\"(.*?)\"").matcher(mAttr);
            if (matcher.find()) {
                return matcher.group(1)
                        .replace("\\/", "/")
                        .replace("\\u0026", "&");
            }
        }
        Element img = item.selectFirst("img");
        if (img != null) {
            return img.hasAttr("data-src") ? img.attr("data-src") : img.attr("src");
        }
        return null;
    }
}




