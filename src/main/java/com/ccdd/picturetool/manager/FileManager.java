package com.ccdd.picturetool.manager;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.ccdd.picturetool.config.COSClientConfig;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Date;
import java.util.List;

/**
 * 文件管理器 (已弃用，使用 upload 包下的 PictureUploadTemplate 代替)
 *
 * @author He_Fng
 * @since 2024/5/10 16:28
 */
@Service
@Slf4j
@Deprecated
public class FileManager {

    @Resource
    private COSManager cosManager;

    @Resource
    private COSClientConfig cosClientConfig;

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024; // 5MB


    /**
     * 上传文件
     *
     * @param filePathPrefix 文件路径前缀
     * @param multipartFile
     * @return
     */
    public PictureUploadResponse uploadFile(String filePathPrefix, MultipartFile multipartFile) {
        // 校验文件
        validFile(multipartFile);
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
            // 上传文件
            file = File.createTempFile(uploadPath, null);
            multipartFile.transferTo(file);
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            // 获取上传结果
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            PictureUploadResponse pictureUploadResponse = new PictureUploadResponse();
            buildResult(imageInfo, pictureUploadResponse, uploadPath, uploadFileName, file);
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
     * 通过url上传文件
     *
     * @param filePathPrefix 文件路径前缀
     * @param url            文件url
     * @return
     */
    public PictureUploadResponse uploadFile(String filePathPrefix, String url) {
        // 校验文件
        String format = validFile(url);
        // 构建文件上传路径
        String uuid = RandomUtil.randomString(8);
        // 文件后缀
        String suffix = format.split("/")[1];
        String uploadFileName = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, suffix);
        String uploadPath = String.format("%s/%s/%s/%s",
                filePathPrefix,
                DateUtil.format(new Date(), DatePattern.NORM_YEAR_PATTERN),
                DateUtil.format(new Date(), "MM"),
                uploadFileName
        );
        File file = null;
        try {
            log.info("Uploading multipartFile to path: {}", uploadPath);
            // 上传文件
            file = File.createTempFile(uploadPath, null);
            // 通过url下载文件到临时文件
            HttpUtil.downloadFile(url, file);
            PutObjectResult putObjectResult = cosManager.putPictureObject(uploadPath, file);
            // 获取上传结果
            ImageInfo imageInfo = putObjectResult.getCiUploadResult().getOriginalInfo().getImageInfo();
            PictureUploadResponse pictureUploadResponse = new PictureUploadResponse();
            buildResult(imageInfo, pictureUploadResponse, uploadPath, uploadFileName, file);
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
     * @param imageInfo             图片信息
     * @param pictureUploadResponse 返回结果
     * @param uploadPath            上传路径
     * @param uploadFileName        上传文件名
     * @param file                  上传文件
     */
    private void buildResult(ImageInfo imageInfo, PictureUploadResponse pictureUploadResponse, String uploadPath, String uploadFileName, File file) {
        String format = imageInfo.getFormat();
        int width = imageInfo.getWidth();
        int height = imageInfo.getHeight();
        pictureUploadResponse.setPictureUrl(cosClientConfig.getHost() + "/" + uploadPath);
        pictureUploadResponse.setPictureName(uploadFileName);
        pictureUploadResponse.setPictureSize(FileUtil.size(file));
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
        if (size > MAX_FILE_SIZE) {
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

    /**
     * 校验文件url
     *
     * @param fileUrl 文件url
     */
    private String validFile(String fileUrl) {
        // 校验非空
        ThrowUtil.throwIf(StrUtil.isBlank(fileUrl), ErrorCode.PARAMS_ERROR, "文件URL不能为空");
        // 校验 URL 格式
        try {
            URL url = new URL(fileUrl);
        } catch (MalformedURLException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件URL格式不正确");
        }
        // 校验协议
        ThrowUtil.throwIf(!fileUrl.startsWith("http://") && !fileUrl.startsWith("https://"),
                ErrorCode.PARAMS_ERROR, "仅支持HTTP/HTTPS协议的文件URL");
        // 发送 head 请求获取文件信息
        HttpResponse httpResponse = HttpUtil.createRequest(Method.HEAD, fileUrl).execute();
        // 未正常返回
        ThrowUtil.throwIf(ObjUtil.notEqual(httpResponse.getStatus(), HttpStatus.HTTP_OK)
                , ErrorCode.PARAMS_ERROR
                , "无法访问该文件URL, 请更换其他URL");
        // 获取文件类型
        String type = httpResponse.header("Content-Type");
        ThrowUtil.throwIf(type == null || !type.startsWith("image/"),
                ErrorCode.PARAMS_ERROR, "仅支持图片类型的文件URL");
        // 校验文件类型
        List<String> allowedTypes = List.of("image/jpeg", "image/png", "image/webp", "image/jpg");
        ThrowUtil.throwIf(!allowedTypes.contains(type.toLowerCase()),
                ErrorCode.PARAMS_ERROR, "不支持的文件类型：" + type);
        // 校验文件大小
        String contentLengthStr = httpResponse.header("Content-Length");
        if (contentLengthStr != null) {
            long contentLength = Long.parseLong(contentLengthStr);
            ThrowUtil.throwIf(contentLength > 5 * MAX_FILE_SIZE,
                    ErrorCode.PARAMS_ERROR, "文件大小不能超过5MB");
            // 返回文件类型
            return type;
        } else {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "无法获取文件大小，请更换其他URL");
        }
    }
}
