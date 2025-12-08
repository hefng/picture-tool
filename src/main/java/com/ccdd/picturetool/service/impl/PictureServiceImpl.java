package com.ccdd.picturetool.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ccdd.picturetool.config.CacheConfig;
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
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.picture.PicturePageQueryRequest;
import com.ccdd.picturetool.model.request.picture.PictureUploadByBatch;
import com.ccdd.picturetool.model.response.PictureResponse;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import com.ccdd.picturetool.service.PictureService;
import com.ccdd.picturetool.service.UserService;
import com.github.benmanes.caffeine.cache.Cache;
import com.qcloud.cos.utils.Md5Utils;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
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
    private UserService userService;

    @Resource
    private PictureUploadByFile pictureUploadByFile;

    @Resource
    private PictureUploadByURL pictureUploadByUrl;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CacheConfig cacheConfig;

    @Resource
    private BloomFilterManager bloomFilterManager;

    /**
     * 图片上传
     *
     * @param pictureId
     * @param inputSource
     * @return
     */
    @Override
    public PictureResponse pictureUpload(Long pictureId, Object inputSource, User loginUser, String pictureName) {
        PictureUploadResponse pictureUploadResponse;
        Picture picture = null;
        String uploadPathPrefix;
        if (pictureId == null) {
            // 新增图片上传逻辑
            // 构建文件上传路径前缀
            uploadPathPrefix = String.format("public/%s", loginUser.getId());
        } else {
            // 更新图片上传逻辑
            // 判断图片是否存在
            picture = lambdaQuery().eq(Picture::getId, pictureId).one();
            ThrowUtil.throwIf(picture == null, ErrorCode.NOT_FOUND, "图片不存在,无法更新");
            // 仅允许图片所有者或管理员更新图片
            ThrowUtil.throwIf(ObjUtil.notEqual(picture.getUserId(), loginUser.getId()) && !userService.isAdmin(loginUser),
                    ErrorCode.NO_AUTH, "无权限更新该图片");
            // 删除旧图片文件
            String pictureUrl = picture.getPictureUrl();
            deleteOldPicture(pictureUrl);
            // 更新图片需要更新id和编辑时间
            picture.setEditTime(new Date());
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
        fillReviewParams(picture, loginUser);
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
        // 保存图片信息到数据库
        boolean success = this.saveOrUpdate(picture);
        ThrowUtil.throwIf(!success, ErrorCode.OPERATION_ERROR, "图片信息保存失败");
        // 构建返回结果
        return PictureResponse.objToVO(picture);
    }

    /**
     * 删除旧图片
     *
     * @param pictureUrl
     */
    @Override
    public void deleteOldPicture(String pictureUrl) {
        // 判断图片是否被多次引用
        long count = lambdaQuery().eq(Picture::getPictureUrl, pictureUrl).count();
        if (count <= 1) {
            // 删除图片文件
            cosManager.deleteObject(pictureUrl);
        }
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
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotNull(userId), "userId", userId);
        queryWrapper.eq(StrUtil.isNotBlank(pictureType), "pictureType", pictureType);
        queryWrapper.eq(ObjUtil.isNotNull(pictureWidth), "pictureWidth", pictureWidth);
        queryWrapper.eq(ObjUtil.isNotNull(pictureHeight), "pictureHeight", pictureHeight);
        queryWrapper.eq(StrUtil.isNotBlank(pictureFormat), "pictureFormat", pictureFormat);
        queryWrapper.eq("reviewStatus", PictureReviewStatusEnum.ACCEPTED.getStatus());
        queryWrapper.orderBy(StrUtil.isNotBlank(sortFiled), "asc".equals(sorted), sortFiled);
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
    public Page<PictureResponse> queryPictureResponsePage(PicturePageQueryRequest picturePageQueryRequest) {
        int pageNum = picturePageQueryRequest.getPageNum();
        int pageSize = picturePageQueryRequest.getPageSize();
        // 查询本地缓存
        Cache<String, String> cache = cacheConfig.caffeineInstance();
        String queryCondition = JSONUtil.toJsonStr(picturePageQueryRequest);
        String hashKey = Md5Utils.md5Hex(queryCondition.getBytes());
        String caffeineKey = CaffeineKeyConstant.PICTURE_PAGE_CACHE_KEY + ":" + hashKey;
        String picturePageJson = cache.getIfPresent(caffeineKey);
        Page<PictureResponse> pictureResponsePage;
        if (StrUtil.isNotBlank(picturePageJson)) {
            // 有缓存，直接返回缓存数据
            log.info("从本地缓存中获取图片分页数据");
            pictureResponsePage = JSONUtil.toBean(picturePageJson, Page.class);
            return pictureResponsePage;
        }
        // 本地无缓存，查询 Redis 是否有缓存
        ValueOperations<String, String> opsForValue = stringRedisTemplate.opsForValue();
        String redisKey = RedisKeyConstant.PICTURE_PAGE_CACHE_KEY + ":" + hashKey;
        picturePageJson = opsForValue.get(redisKey);
        if (StrUtil.isNotBlank(picturePageJson)) {
            // 有缓存，直接返回缓存数据，并设置到本地缓存
            log.info("从Redis缓存中获取图片分页数据");
            cache.put(caffeineKey, picturePageJson);
            pictureResponsePage = JSONUtil.toBean(picturePageJson, Page.class);
            return pictureResponsePage;
        }
        // 分页查询
        Page<Picture> picturePage = page(new Page<>(pageNum, pageSize),
                getQueryWrapper(picturePageQueryRequest));
        pictureResponsePage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        List<Picture> pictureList = picturePage.getRecords();
        List<PictureResponse> pictureResponseList = getPictureResponseList(pictureList);
        pictureResponsePage.setRecords(pictureResponseList);
        // 将结果缓存到 Redis 设置 5 - 10 分钟过期时间
        log.info("将图片分页数据缓存到Redis");
        opsForValue.set(redisKey,
                JSONUtil.toJsonStr(pictureResponsePage),
                300 + RandomUtil.randomInt(0, 301),
                TimeUnit.SECONDS);
        // 设置到本地缓存
        log.info("将图片分页数据缓存到本地缓存");
        cache.put(CaffeineKeyConstant.PICTURE_PAGE_CACHE_KEY, JSONUtil.toJsonStr(pictureResponsePage));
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
    public PictureResponse queryPictureResponse(Long pictureId) {
        // 判断布隆过滤器是否存在该图片id
        ThrowUtil.throwIf(!bloomFilterManager.contains(String.valueOf(pictureId)),
                ErrorCode.PARAMS_ERROR, "图片不存在");
        ValueOperations<String, String> opsForValue = stringRedisTemplate.opsForValue();
        Cache<String, String> cache = cacheConfig.caffeineInstance();
        // 查询本地缓存
        String caffeineKey = CaffeineKeyConstant.PICTURE_QUERY_CACHE_KEY + pictureId;
        String pictureJson = cache.getIfPresent(caffeineKey);
        if (StrUtil.isNotBlank(pictureJson)) {
            log.info("从本地缓存中获取图片数据，id={}", pictureId);
            return JSONUtil.toBean(pictureJson, PictureResponse.class);
        }
        // 查询 Redis 缓存
        String redisKey = RedisKeyConstant.PICTURE_QUERY_CACHE_KEY + pictureId;
        pictureJson = opsForValue.get(redisKey);
        if (StrUtil.isNotBlank(pictureJson)) {
            log.info("从Redis缓存中获取图片数据，id={}", pictureId);
            // 写入本地缓存
            cache.put(caffeineKey, pictureJson);
            return JSONUtil.toBean(pictureJson, PictureResponse.class);
        }
        // 查询
        Picture picture = getById(pictureId);
        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
        ThrowUtil.throwIf(ObjUtil.notEqual(picture.getReviewStatus(), PictureReviewStatusEnum.ACCEPTED.getStatus()),
                ErrorCode.NO_AUTH, "图片未通过审核，无法访问");
        PictureResponse pictureResponse = getPictureResponse(picture);
        // 写入 Redis 缓存
        opsForValue.set(redisKey,
                JSONUtil.toJsonStr(pictureResponse),
                300 + RandomUtil.randomInt(0, 301),
                TimeUnit.SECONDS);
        // 写入本地缓存
        cache.put(caffeineKey, JSONUtil.toJsonStr(pictureResponse));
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
            if (userService.isAdmin(loginUser)) {
                picture.setReviewerId(loginUser.getId());
                picture.setReviewTime(new Date());
                picture.setReviewStatus(PictureReviewStatusEnum.ACCEPTED.getStatus());
                picture.setReviewMessage("管理员默认通过");
            } else {
                picture.setReviewStatus(PictureReviewStatusEnum.PENDING_REVIEW.getStatus());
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




