package com.ccdd.picturetool.manager.upload;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import com.ccdd.picturetool.config.COSClientConfig;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.manager.COSManager;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.CIObject;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * 文件管理类
 *
 * @author He_Fng
 */
@Service
@Slf4j
public abstract class PictureUploadTemplate {

    @Resource
    private COSManager cosManager;

    @Resource
    private COSClientConfig cosClientConfig;

    /**
     * 上传文件
     *
     * @param filePathPrefix 文件路径前缀
     * @param inputSource    文件路径前缀
     * @return
     */
    public PictureUploadResponse uploadFile(String filePathPrefix, Object inputSource) {
        // 校验文件
        String format = validFile(inputSource);
        // 构建文件上传路径
        String uploadPath = buildUploadPath(filePathPrefix, format);
        File file = null;
        try {
            // 上传文件
            PutObjectResult putObjectResult = uploadToCOS(uploadPath, file, inputSource);
            // 获取上传结果
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            PictureUploadResponse pictureUploadResponse = new PictureUploadResponse();
            List<CIObject> objectList = putObjectResult.getCiUploadResult().getProcessResults().getObjectList();
            if (CollUtil.isNotEmpty(objectList)) {
                CIObject compressedPic = objectList.get(0);
                // 缩略图默认等于压缩图
                CIObject thumbnailPic = compressedPic;
                if (objectList.size() > 1) {
                    // 获取缩略图
                    thumbnailPic = objectList.get(1);
                }
                buildResult(compressedPic, pictureUploadResponse, thumbnailPic, imageInfo);
                // 删除原图
                cosManager.deleteObject(uploadPath);
                return pictureUploadResponse;
            }
            buildResult(imageInfo, pictureUploadResponse, uploadPath, file);
            return pictureUploadResponse;
        } catch (Exception e) {
            log.error("File upload failed", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "文件上传失败");
        } finally {
            // 删除临时文件
            deleteTempFile(file);
        }
    }

    /**
     * 校验文件
     *
     * @param inputSource 文件源(MultipartFile 或 String url)
     * @return 文件格式
     */
    protected abstract String validFile(Object inputSource);

    /**
     * 构建文件上传路径
     *
     * @param filePathPrefix 文件路径前缀
     * @param format         文件格式
     * @return 上传路径
     */
    protected abstract String buildUploadPath(String filePathPrefix, String format);

    /**
     * 上传文件到COS
     *
     * @param uploadPath  文件上传路径
     * @param file        上传文件
     * @param inputSource 文件源(MultipartFile 或 String url)
     * @return PutObjectResult
     */
    protected abstract PutObjectResult uploadToCOS(String uploadPath, File file, Object inputSource) throws IOException;

    /**
     * 构建返回结果
     *
     * @param compressedPic 压缩后的图片信息
     * @param pictureUploadResponse 返回结果
     */
    private void buildResult(CIObject compressedPic, PictureUploadResponse pictureUploadResponse,
                             CIObject thumbnailPic, ImageInfo imageInfo) {
        int width = compressedPic.getWidth();
        int height = compressedPic.getHeight();
        pictureUploadResponse.setPictureUrl(cosClientConfig.getHost() + "/" + compressedPic.getKey());
        pictureUploadResponse.setPictureName(FileUtil.mainName(compressedPic.getKey()));
        pictureUploadResponse.setPictureSize(Long.valueOf(compressedPic.getSize()));
        pictureUploadResponse.setPictureWidth(width);
        pictureUploadResponse.setPictureHeight(height);
        pictureUploadResponse.setThumbnailUrl(cosClientConfig.getHost() + "/" + thumbnailPic.getKey());
        pictureUploadResponse.setPictureColor(imageInfo.getAve());
        pictureUploadResponse.setUploadPath(compressedPic.getKey());
        // 宽高比，保留四舍五入保留一位小数
        pictureUploadResponse.setPictureScale(Math.round((double) width / height * 10) / 10.0);
        pictureUploadResponse.setPictureFormat(compressedPic.getFormat());
    }

    /**
     * 构建返回结果
     *
     * @param imageInfo             图片信息
     * @param pictureUploadResponse 返回结果
     * @param uploadPath            上传路径
     * @param file                  上传文件
     */
    private void buildResult(ImageInfo imageInfo, PictureUploadResponse pictureUploadResponse,
                             String uploadPath, File file) {
        String format = imageInfo.getFormat();
        int width = imageInfo.getWidth();
        int height = imageInfo.getHeight();
        pictureUploadResponse.setPictureUrl(cosClientConfig.getHost() + "/" + uploadPath);
        pictureUploadResponse.setPictureName(uploadPath.split("/")[uploadPath.split("/").length - 1]);
        pictureUploadResponse.setPictureSize(FileUtil.size(file));
        pictureUploadResponse.setPictureWidth(width);
        pictureUploadResponse.setPictureHeight(height);
        pictureUploadResponse.setPictureColor(imageInfo.getAve());
        pictureUploadResponse.setUploadPath(uploadPath);
        // 宽高比，保留四舍五入保留一位小数
        pictureUploadResponse.setPictureScale(Math.round((double) width / height * 10) / 10.0);
        pictureUploadResponse.setPictureFormat(format);
    }

    /**
     * 删除临时文件
     */
    private void deleteTempFile(File file) {
        if (file != null && file.exists()) {
            boolean delete = file.delete();
            if (!delete) {
                log.warn("临时文件删除失败:{}", file.getAbsolutePath());
            }
        }
    }
}
