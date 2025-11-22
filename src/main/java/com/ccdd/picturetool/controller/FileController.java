package com.ccdd.picturetool.controller;

import com.ccdd.picturetool.annotation.AuthCheck;
import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.config.COSClientConfig;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.manager.COSManager;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.COSObject;
import com.qcloud.cos.model.COSObjectInputStream;
import com.qcloud.cos.utils.IOUtils;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.IOException;

@RestController("/file")
@Slf4j
public class FileController {

    @Resource
    private COSClientConfig cosClientConfig;

    @Resource
    private COSClient cosClient;

    @Resource
    private COSManager cosManager;

    @PostMapping("/file/test/upload")
    @ApiOperation("测试文件上传")
    public BaseResult<String> testUpload(MultipartFile multipartFile, String uploadPath) {
        String filename = multipartFile.getOriginalFilename();
        log.info("文件名:{}", filename);
        String key = String.format("/test/%s/%s", uploadPath, filename);
        File file = null;
        try {
            file = File.createTempFile(key, null);
            multipartFile.transferTo(file);
            cosClient.putObject(cosClientConfig.getBucket(), key, file);
            return ResultUtil.ok(key);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "文件上传失败");
        } finally {
            // 删除临时文件
            if (file != null && file.exists()) {
                boolean delete = file.delete();
                if (!delete) {
                    log.warn("临时文件删除失败:{}", file.getAbsolutePath());
                }
            }
        }
    }

    /**
     * 测试文件下载
     *
     * @param filepath
     * @param response
     * @return
     */
    @GetMapping("/test/download/")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @ApiOperation("测试文件下载")
    public void testDownloadFile(String filepath, HttpServletResponse response) throws IOException {
        COSObjectInputStream cosObjectInput = null;
        try {
            COSObject cosObject = cosManager.getObject(filepath);
            cosObjectInput = cosObject.getObjectContent();
            // 处理下载到的流
            byte[] bytes = IOUtils.toByteArray(cosObjectInput);
            // 设置响应头
            response.setContentType("application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=" + filepath);
            // 写入响应
            response.getOutputStream().write(bytes);
            response.getOutputStream().flush();
        } catch (Exception e) {
            log.error("file download error, filepath = " + filepath, e);
            throw new RuntimeException("下载失败");
        } finally {
            if (cosObjectInput != null) {
                cosObjectInput.close();
            }
        }
    }
}
