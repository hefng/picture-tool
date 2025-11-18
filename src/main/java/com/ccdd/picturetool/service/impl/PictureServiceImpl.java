package com.ccdd.picturetool.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.COSManager;
import com.ccdd.picturetool.manager.FileManager;
import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.response.PictureResponse;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import com.ccdd.picturetool.service.PictureService;
import com.ccdd.picturetool.mapper.PictureMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.Date;

/**
 * @author 20906
 * @description 针对表【picture(图片表)】的数据库操作Service实现
 * @createDate 2025-11-15 20:44:47
 */
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureService {

    @Resource
    private FileManager fileManager;

    @Resource
    private COSManager cosManager;

    /**
     * 图片上传
     *
     * @param pictureId
     * @param multipartFile
     * @return
     */
    @Override
    public PictureResponse pictureUpload(Long pictureId, MultipartFile multipartFile, User loginUser) {
        PictureUploadResponse pictureUploadResponse = null;
        Picture picture = null;
        if (pictureId == null) {
            // 新增图片上传逻辑
            // 构建文件上传路径前缀
            String uploadPathPrefix = String.format("public/%s", loginUser.getId());
            pictureUploadResponse = fileManager.uploadFile(uploadPathPrefix, multipartFile);
        } else {
            // 更新图片上传逻辑
            // 判断图片是否存在
            picture = lambdaQuery().eq(Picture::getId, pictureId).one();
            ThrowUtil.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片不存在,无法更新");
            // 删除旧图片文件
            String pictureUrl = picture.getPictureUrl();
            deleteOldPicture(pictureUrl);
            // 构建文件上传路径前缀
            String uploadPathPrefix = String.format("public/%s", loginUser.getId());
            pictureUploadResponse = fileManager.uploadFile(uploadPathPrefix, multipartFile);
            // 更新图片需要更新id和编辑时间
            picture.setEditTime(new Date());
        }
        // 构建图片信息
        if (picture == null) {
            // 如果是新增图片，则需要new一个picture对象
            picture = new Picture();
        }
        picture.setId(pictureId);
        picture.setUserId(loginUser.getId());
        picture.setPictureUrl(pictureUploadResponse.getPictureUrl());
        picture.setPictureName(pictureUploadResponse.getPictureName());
        picture.setPictureSize(pictureUploadResponse.getPictureSize());
        picture.setPictureWidth( pictureUploadResponse.getPictureWidth());
        picture.setPictureHeight( pictureUploadResponse.getPictureHeight());
        picture.setPictureScale( pictureUploadResponse.getPictureScale());
        picture.setPictureFormat(pictureUploadResponse.getPictureFormat());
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
}




