package com.ccdd.picturetool.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ccdd.picturetool.annotation.AuthCheck;
import com.ccdd.picturetool.api.aliyun.AliYunAiApi;
import com.ccdd.picturetool.api.aliyun.model.response.CreatePictureOutPaintingResponse;
import com.ccdd.picturetool.api.aliyun.model.response.GetPictureOutPaintingTaskResponse;
import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.DeleteRequest;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.enums.PictureReviewStatusEnum;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.auth.model.SpaceUserPermissionConstant;
import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.picture.*;
import com.ccdd.picturetool.model.response.PictureResponse;
import com.ccdd.picturetool.service.PictureService;
import com.ccdd.picturetool.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 图片接口
 *
 * @author He_Fng
 */
@RequestMapping("/picture")
@RestController("/picture")
@Slf4j
public class PictureController {

    @Resource
    private PictureService pictureService;

    @Resource
    private UserService userService;

    @Resource
    private AliYunAiApi aliYunAiApi;

    /**
     * 图片文件上传
     *
     * @return
     */
    @PostMapping("/upload")
    @ApiOperation("图片文件上传")
    public BaseResult<PictureResponse> pictureUpload(PictureUploadRequest pictureUploadRequest,
                                                     HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(pictureUploadRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        MultipartFile multipartFile = pictureUploadRequest.getMultipartFile();
        String url = pictureUploadRequest.getUrl();
        Object inputSource = null;
        if (multipartFile == null) {
            if (StrUtil.isBlank(url)) {
                ThrowUtil.throwIf(true, ErrorCode.PARAMS_ERROR, "图片文件和图片url不能同时为空");
            } else {
                inputSource = url;
            }
        } else if (StrUtil.isNotBlank(url)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片文件和图片url只能上传其中一个");
        } else {
            inputSource = multipartFile;
        }
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        // 上传图片
        PictureResponse pictureResponse = pictureService.pictureUpload(pictureUploadRequest, inputSource, loginUser, null);
        return ResultUtil.ok(pictureResponse);
    }

    /**
     * 删除图片
     *
     * @param deleteRequest
     * @return
     */
    @DeleteMapping("/delete")
    @ApiOperation("删除图片")
    public BaseResult<Boolean> deletePicture(DeleteRequest deleteRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(deleteRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long pictureId = deleteRequest.getId();
        ThrowUtil.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        // 判断图片是否存在
        Picture picture = pictureService.lambdaQuery().eq(Picture::getId, pictureId).one();
        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
        // 校验权限 用户仅允许删除自己的图片或管理员删除图片
        // pictureService.checkPictureAuth(picture, userService.getLoginUser(request));
        pictureService.checkPermission(JSONUtil.toJsonStr(deleteRequest), SpaceUserPermissionConstant.PICTURE_DELETE);
        // 删除图片
        boolean success = pictureService.removeById(pictureId);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "图片删除失败");
        // 删除图片文件
        pictureService.deleteOldPicture(picture);
        return ResultUtil.ok(true);
    }

    /**
     * 管理员更新图片
     *
     * @param pictureUpdateRequest 图片更新请求
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/admin/update")
    @ApiOperation("更新图片")
    public BaseResult<Boolean> updatePicture(PictureUpdateRequest pictureUpdateRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(pictureUpdateRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long pictureId = pictureUpdateRequest.getId();
        ThrowUtil.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        // 判断图片是否存在
        Picture picture = pictureService.lambdaQuery().eq(Picture::getId, pictureId).one();
        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
        // 更新图片信息
        BeanUtil.copyProperties(pictureUpdateRequest, picture);
        // 补充审核信息
        picture.setReviewStatus(PictureReviewStatusEnum.ACCEPTED.getStatus());
        picture.setReviewMessage("管理员更新默认通过");
        User loginUser = userService.getLoginUser(request);
        picture.setReviewerId(loginUser.getId());
        picture.setReviewTime(new java.util.Date());
        List<String> tags = pictureUpdateRequest.getTags();
        if (tags != null) {
            picture.setTags(JSONUtil.toJsonStr(tags));
        }
        boolean success = pictureService.updateById(picture);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "图片更新失败");
        return ResultUtil.ok(true);
    }

    /**
     * 管理员分页查询图片
     *
     * @param
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @GetMapping("/admin/queryPage")
    @ApiOperation("分页查询图片")
    public BaseResult<Page<Picture>> queryPicturePage(PicturePageQueryRequest picturePageQueryRequest) {
        // 参数校验
        ThrowUtil.throwIf(picturePageQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        int pageNum = picturePageQueryRequest.getPageNum();
        int pageSize = picturePageQueryRequest.getPageSize();
        ThrowUtil.throwIf(pageNum <= 0 || pageSize <= 0, ErrorCode.PARAMS_ERROR, "分页参数不合法");
        Long id = picturePageQueryRequest.getId();
        ThrowUtil.throwIf(id != null && id <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        // 拼接查询条件
        Page<Picture> picturePage = new Page<>(pageNum, pageSize);
        Page<Picture> page = pictureService.page(picturePage, pictureService.getQueryWrapper(picturePageQueryRequest));
        return ResultUtil.ok(page);
    }

    /**
     * 管理员查询单个图片
     *
     * @param
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @GetMapping("/admin/query")
    @ApiOperation("查询单个图片")
    public BaseResult<Picture> queryOnePicture(Long pictureId) {
        // 参数校验
        ThrowUtil.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        // 查询
        Picture picture = pictureService.getById(pictureId);
        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
        return ResultUtil.ok(picture);
    }

    /**
     * 分页查询图片（脱敏）
     *
     * @param
     * @return
     */
    @GetMapping("/queryPage")
    @ApiOperation("分页查询图片（脱敏）")
    public BaseResult<Page<PictureResponse>> queryPicturePageResponse(PicturePageQueryRequest picturePageQueryRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(picturePageQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        int pageNum = picturePageQueryRequest.getPageNum();
        int pageSize = picturePageQueryRequest.getPageSize();
        ThrowUtil.throwIf(pageNum <= 0 || pageSize <= 0, ErrorCode.PARAMS_ERROR, "分页参数不合法");
        Long id = picturePageQueryRequest.getId();
        ThrowUtil.throwIf(id != null && id <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        // 限制每页最大查询数量
        ThrowUtil.throwIf(pageSize > 50, ErrorCode.PARAMS_ERROR, "每页查询数量不能超过50");
        // 脱敏处理
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(ObjUtil.isNull(loginUser), ErrorCode.NO_LOGIN);
        Page<PictureResponse> pictureResponsePage = pictureService.queryPictureResponsePage(picturePageQueryRequest, loginUser);
        return ResultUtil.ok(pictureResponsePage);
    }

    /**
     * 根据id获取图片（脱敏）
     *
     * @param
     * @return
     */
    @GetMapping("/query")
    @ApiOperation("根据id获取图片（脱敏）")
    public BaseResult<PictureResponse> queryPictureResponse(PictureQueryRequest pictureQueryRequest, HttpServletRequest request) {
        Long pictureId = pictureQueryRequest.getPictureId();
        // 参数校验
        ThrowUtil.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        PictureResponse pictureResponse = pictureService.queryPictureResponse(pictureQueryRequest, loginUser);
        return ResultUtil.ok(pictureResponse);
    }

    /**
     * 修改图片
     *
     * @param
     * @return
     */
    @GetMapping("edit")
    @ApiOperation("修改图片")
    public BaseResult<Boolean> editPicture(PictureEditRequest pictureEditRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(pictureEditRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long pictureId = pictureEditRequest.getId();
        ThrowUtil.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        Long spaceId = pictureEditRequest.getSpaceId();
        ThrowUtil.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        pictureService.editPicture(pictureEditRequest, loginUser);
        return ResultUtil.ok(true);
    }

    /**
     * 图片审核
     * @param pictureReviewRequest
     * @param request
     * @return
     */
    @PostMapping("review")
    @ApiOperation("图片审核")
    public BaseResult<Boolean> reviewPicture(PictureReviewRequest pictureReviewRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(pictureReviewRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long pictureId = pictureReviewRequest.getId();
        Integer reviewStatus = pictureReviewRequest.getReviewStatus();
        ThrowUtil.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片id不合法");
        ThrowUtil.throwIf(reviewStatus == null || PictureReviewStatusEnum.getByStatus(reviewStatus) == null,
                ErrorCode.PARAMS_ERROR, "审核状态不合法");
        // 判断用户是否为管理员
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        ThrowUtil.throwIf(!userService.isAdmin(loginUser), ErrorCode.NO_AUTH, "仅管理员可进行图片审核");
        // 判断图片是否存在
        Picture picture = pictureService.lambdaQuery().eq(Picture::getId, pictureId).one();
        ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在");
        // 封装审核信息
        picture.setReviewStatus(reviewStatus);
        picture.setReviewMessage(pictureReviewRequest.getReviewMessage());
        picture.setReviewerId(loginUser.getId());
        picture.setReviewTime(new java.util.Date());
        // 更新图片信息
        boolean success = pictureService.updateById(picture);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "图片审核失败");
        return ResultUtil.ok(true);
    }

    /**
     * 批量上传图片
     * @param pictureUploadByBatch
     * @param request
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/upload/batch")
    @ApiOperation("批量上传图片")
    public BaseResult<Integer> uploadPictureByBatch(PictureUploadByBatch pictureUploadByBatch, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(pictureUploadByBatch == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        // 批量上传图片
        Integer uploadCount = pictureService.uploadPictureByBatch(pictureUploadByBatch, loginUser);
        return ResultUtil.ok(uploadCount);
    }

    /**
     * 根据颜色相似度查询图片
     *
     */
    @GetMapping("/query/color")
    @ApiOperation("根据颜色相似度查询图片")
    public BaseResult<List<PictureResponse>> queryPictureByColor(PictureQueryByColorRequest pictureQueryByColorRequest,
                                                                 HttpServletRequest request) {
        ThrowUtil.throwIf(pictureQueryByColorRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        List<PictureResponse> pictureResponseList = pictureService.queryPictureByColor(pictureQueryByColorRequest, loginUser);
        return ResultUtil.ok(pictureResponseList);
    }

    /**
     * 批量编辑图片
     *
     * @param pictureEditBatchRequest
     * @param request
     * @return
     */
    @PostMapping("/edit/batch")
    @ApiOperation("批量编辑图片")
    public BaseResult<Boolean> editPictureByBatch(PictureEditBatchRequest pictureEditBatchRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(pictureEditBatchRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long spaceId = pictureEditBatchRequest.getSpaceId();
        ThrowUtil.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        pictureService.editPictureByBatch(pictureEditBatchRequest, loginUser);
        return ResultUtil.ok(true);
    }

    @PostMapping("/out_painting/create_task")
    @ApiOperation("创建扩图任务")
    public BaseResult<CreatePictureOutPaintingResponse> createPictureOutPainting(CreatePictureOutPaintingRequest createPictureOutPaintingRequest,
                                                                                 HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(createPictureOutPaintingRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        CreatePictureOutPaintingResponse response = pictureService.createPictureOutPainting(createPictureOutPaintingRequest, loginUser);
        return ResultUtil.ok(response);
    }

    /**
     * 获取扩图任务
     *
     * @param taskId 任务ID
     * @return
     */
    @GetMapping("/out_painting/get_task")
    @ApiOperation("获取扩图任务")
    public BaseResult<GetPictureOutPaintingTaskResponse> getPictureOutPaintingTask(String taskId) {
        // 参数校验
        ThrowUtil.throwIf(taskId == null || taskId.isEmpty(), ErrorCode.PARAMS_ERROR, "任务ID不能为空");
        GetPictureOutPaintingTaskResponse response = aliYunAiApi.getPictureOutPaintingTask(taskId);
        return ResultUtil.ok(response);
    }
}
