package com.ccdd.picturetool.manager.upload;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.http.HttpUtil;
import cn.hutool.http.Method;
import com.ccdd.picturetool.constant.FileConstant;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.COSManager;
import com.qcloud.cos.model.PutObjectResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Date;
import java.util.List;

/**
 * 通过URL上传图片
 *
 * @author He_Fng
 */
@Service
@Slf4j
public class PictureUploadByURL extends PictureUploadTemplate {

    @Resource
    private COSManager cosManager;

    @Override
    protected String validFile(Object inputSource) {
        String fileUrl = (String) inputSource;
        // 校验非空
        ThrowUtil.throwIf(StrUtil.isBlank(fileUrl), ErrorCode.PARAMS_ERROR, "文件URL不能为空");
        // 校验 URL 格式
        try {
            new URL(fileUrl);
        } catch (MalformedURLException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件URL格式不正确");
        }
        // 校验协议
        ThrowUtil.throwIf(!fileUrl.startsWith("http://") && !fileUrl.startsWith("https://"),
                ErrorCode.PARAMS_ERROR, "仅支持HTTP/HTTPS协议的文件URL");
        // 发送 head 请求获取文件信息
        HttpResponse httpResponse = null;
        try {
            httpResponse = HttpUtil.createRequest(Method.HEAD, fileUrl).execute();
            log.info("File URL HEAD response status: {}", httpResponse.getStatus());
            if (httpResponse.getStatus() != HttpStatus.HTTP_OK) {
                return null;
            }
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
                ThrowUtil.throwIf(contentLength > 5 * FileConstant.MAX_FILE_SIZE,
                        ErrorCode.PARAMS_ERROR, "文件大小不能超过5MB");
                // 返回文件类型
                return type;
            } else {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "无法获取文件大小，请更换其他URL");
            }
        } finally {
            if (httpResponse != null) {
                httpResponse.close();
            }
        }
    }

    @Override
    protected String buildUploadPath(String filePathPrefix, String suffix) {
        String uuid = RandomUtil.randomString(8);
        // 文件后缀
        if (StrUtil.isNotBlank(suffix)) {
            suffix = suffix.split("/")[1];
        }
        String uploadFileName = String.format("%s_%s.%s", DateUtil.formatDate(new Date()), uuid, suffix);
        return String.format("%s/%s/%s/%s",
                filePathPrefix,
                DateUtil.format(new Date(), DatePattern.NORM_YEAR_PATTERN),
                DateUtil.format(new Date(), "MM"),
                uploadFileName
        );
    }

    @Override
    protected PutObjectResult uploadToCOS(String uploadPath, File file, Object inputSource) throws IOException {
        String url = (String) inputSource;
        // 上传文件
        file = File.createTempFile(uploadPath, null);
        // 通过url下载文件到临时文件
        HttpUtil.downloadFile(url, file);

        return cosManager.putPictureObject(uploadPath, file);
    }
}
