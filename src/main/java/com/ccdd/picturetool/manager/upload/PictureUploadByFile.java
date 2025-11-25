package com.ccdd.picturetool.manager.upload;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import com.ccdd.picturetool.constant.FileConstant;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.manager.COSManager;
import com.qcloud.cos.model.PutObjectResult;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.List;

/**
 * 通过文件上传图片
 *
 * @author He_Fng
 */
@Service
public class PictureUploadByFile extends PictureUploadTemplate {

    @Resource
    private COSManager cosManager;

    @Override
    protected String validFile(Object inputSource) {
        MultipartFile file = (MultipartFile) inputSource;
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }
        // 校验文件大小
        long size = file.getSize();
        if (size > FileConstant.MAX_FILE_SIZE) {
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
            return suffix;
        }
        return null;
    }

    @Override
    protected String buildUploadPath(String filePathPrefix, String suffix) {
        String uuid = RandomUtil.randomString(8);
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
        MultipartFile multipartFile = (MultipartFile) inputSource;
        file = File.createTempFile(uploadPath, null);
        multipartFile.transferTo(file);
        return cosManager.putPictureObject(uploadPath, file);
    }
}
