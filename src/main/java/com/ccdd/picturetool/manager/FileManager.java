package com.ccdd.picturetool.manager;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import com.ccdd.picturetool.config.COSClientConfig;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.util.Date;
import java.util.List;

@Service
@Slf4j
public class FileManager {

    @Resource
    private COSManager cosManager;

    @Resource
    private COSClientConfig cosClientConfig;


    /**
     * 上传文件
     *
     * @param filePathPrefix 文件路径前缀
     * @param multipartFile
     * @return
     */
    public PictureUploadResponse uploadFile(String filePathPrefix, MultipartFile multipartFile) {
        // 构建文件上传路径
        String uuid = RandomUtil.randomString(8);
        String suffix = FileUtil.getSuffix(multipartFile.getOriginalFilename());
        String uploadFileName = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, suffix);
        String uploadPath = String.format("%s/%s/%s/%s",
                filePathPrefix,
                DateUtil.format(new Date(), DatePattern.NORM_YEAR_PATTERN),
                DateUtil.format(new Date(), "MM"),
                uploadFileName
        );
        File file = null;
        try {
            // 这里可以添加文件上传的具体实现逻辑
            log.info("Uploading multipartFile to path: {}", uploadPath);
            // 校验文件
            validFile(multipartFile);
            // 上传文件
            file = File.createTempFile(uploadPath, null);
            multipartFile.transferTo(file);
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            // 获取上传结果
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            PictureUploadResponse pictureUploadResponse = new PictureUploadResponse();
            buildResult(imageInfo, pictureUploadResponse, multipartFile, uploadPath, uploadFileName);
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
     * 构建返回结果
     *
     * @param imageInfo
     * @param pictureUploadResponse
     */
    private void buildResult(ImageInfo imageInfo, PictureUploadResponse pictureUploadResponse, MultipartFile multipartFile, String uploadPath, String uploadFileName) {
        String format = imageInfo.getFormat();
        int width = imageInfo.getWidth();
        int height = imageInfo.getHeight();
        long size = multipartFile.getSize();
        pictureUploadResponse.setPictureUrl(cosClientConfig.getHost() + "/" + uploadPath);
        pictureUploadResponse.setPictureName(uploadFileName);
        pictureUploadResponse.setPictureSize(size);
        pictureUploadResponse.setPictureWidth(width);
        pictureUploadResponse.setPictureHeight(height);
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

    /**
     * 校验文件
     *
     * @param file
     */
    private void validFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }
        // 校验文件大小
        long size = file.getSize();
        long ONE_MB = 1024 * 1024;
        if (size > 5 * ONE_MB) {
            throw new IllegalArgumentException("文件大小不能超过5MB");
        }
        // 校验文件类型
        List<String> allowedTypes = List.of("jpeg", "png", "webp", "jpg");
        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null) {
            String suffix = FileUtil.getSuffix(originalFilename);
            if (!allowedTypes.contains(suffix.toLowerCase())) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的文件类型：" + suffix);
            }
        }
    }
}
