package com.ccdd.picturetool.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.picture.PicturePageQueryRequest;
import com.ccdd.picturetool.model.request.picture.PictureUploadByBatch;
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
     * @param pictureId     图片id
     * @param inputSource  输入源，支持MultipartFile和String(url)
     * @param loginUser     当前登录用户
     * @return
     */
    PictureResponse pictureUpload(Long pictureId, Object inputSource, User loginUser, String pictureName);

    /**
     * 删除旧图片
     *
     * @param pictureUrl 旧图片url
     */
    void deleteOldPicture(String pictureUrl);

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
    Page<PictureResponse> queryPictureResponsePage(PicturePageQueryRequest picturePageQueryRequest);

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
     * @param pictureId 图片id
     * @return
     */
    PictureResponse queryPictureResponse(Long pictureId);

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

    Integer uploadPictureByBatch(PictureUploadByBatch pictureUploadByBatch, User loginUser);
}
