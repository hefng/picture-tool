package com.ccdd.picturetool.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ccdd.picturetool.api.aliyun.model.response.CreatePictureOutPaintingResponse;
import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.picture.*;
import com.ccdd.picturetool.model.response.PictureResponse;

import java.util.List;

/**
 * @author 20906
 * @description 针对表【picture(图片表)】的数据库操作Service
 * @createDate 2025-11-15 20:44:47
 */
public interface PictureService extends IService<Picture> {

    /**
     * 图片上传
     *
     * @param pictureUploadRequest    图片上传请求
     * @param inputSource  输入源，支持MultipartFile和String(url)
     * @param loginUser     当前登录用户
     * @return
     */
    PictureResponse pictureUpload(PictureUploadRequest pictureUploadRequest, Object inputSource, User loginUser, String pictureName);

    /**
     * 删除旧图片
     *
     * @param oldPicture 旧图片
     */
    void deleteOldPicture(Picture oldPicture);

    /**
     * 拼接查询条件
     *
     * @param picturePageQueryRequest 图片分页查询请求
     * @return
     */
    QueryWrapper<Picture> getQueryWrapper(PicturePageQueryRequest picturePageQueryRequest);

    /**
     * 获取脱敏后的图片分页响应
     *
     * @param picturePageQueryRequest 图片分页查询请求
     * @return
     */
    Page<PictureResponse> queryPictureResponsePage(PicturePageQueryRequest picturePageQueryRequest, User loginUser);

    /**
     * 获取脱敏后的图片响应
     *
     * @param picture 图片
     * @return
     */
    PictureResponse getPictureResponse(Picture picture);

    /**
     * 根据图片id获取脱敏后的图片响应
     *
     * @param pictureQueryRequest 图片查询请求
     * @return
     */
    PictureResponse queryPictureResponse(PictureQueryRequest pictureQueryRequest, User loginUser);

    /**
     * 获取脱敏后的图片响应列表
     *
     * @param pictureList 图片列表
     * @return
     */
    List<PictureResponse> getPictureResponseList(List<Picture> pictureList);

    /**
     * 填充图片审核参数
     *
     * @param picture  图片
     * @param loginUser 当前登录用户
     */
    void fillReviewParams(Picture picture, User loginUser);

    /**
     * 批量上传图片
     *
     * @param pictureUploadByBatch 批量上传请求
     * @param loginUser            当前登录用户
     * @return 上传成功数量
     */
    Integer uploadPictureByBatch(PictureUploadByBatch pictureUploadByBatch, User loginUser);

    /**
     * 校验图片权限
     *
     * @param picture   图片
     * @param loginUser 当前登录用户
     */
    void checkPictureAuth(Picture picture, User loginUser);

    /**
     * 编辑图片
     *
     * @param pictureEditRequest 图片编辑请求
     * @param loginUser          当前登录用户
     */
    void editPicture(PictureEditRequest pictureEditRequest, User loginUser);

    /**
     * 根据颜色查询图片
     *
     * @param pictureQueryByColorRequest 图片按颜色查询请求
     * @param loginUser 当前登录用户
     */
    List<PictureResponse> queryPictureByColor(PictureQueryByColorRequest pictureQueryByColorRequest, User loginUser);

    /**
     * 批量编辑图片
     *
     * @param pictureEditBatchRequest 图片批量编辑请求
     * @param loginUser               当前登录用户
     */
    void editPictureByBatch(PictureEditBatchRequest pictureEditBatchRequest, User loginUser);

    /**
     * 创建扩图任务
     *
     * @param createPictureOutPaintingRequest  创建扩图请求
     * @param loginUser 当前登录用户
     * @return
     */
    CreatePictureOutPaintingResponse createPictureOutPainting(CreatePictureOutPaintingRequest createPictureOutPaintingRequest, User loginUser);

    /**
     * 图片标签检测
     *
     * @param objectKey 图片在cos中的名称
     * @return
     */
    List<String> detectImageLabels(String objectKey);

    /**
     * 检查用户是否有权限
     * @param permission 需要的权限
     */
    void checkPermission(String request, String permission);
}
