package com.ccdd.picturetool.model.request.picture;

import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;

/**
 * 图片上传请求
 *
 * @author He_Fng
 */
@Data
public class PictureUploadRequest implements Serializable {

    /**
     * 图片ID
     */
    private Long pictureId;

    /**
     * 图片文件
     */
    MultipartFile multipartFile;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 图片URL
     */
    String url;

    private static final long serialVersionUID = 4804411134368958384L;
}
