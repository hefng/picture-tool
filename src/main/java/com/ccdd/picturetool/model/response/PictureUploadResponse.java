package com.ccdd.picturetool.model.response;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片上传响应体
 *
 * @author 20906
 */
@Data
public class PictureUploadResponse implements Serializable {

    /**
     * 图片名称
     */
    private String pictureName;

    /**
     * 图片url
     */
    private String pictureUrl;

    /**
     * 图片缩略图url
     */
    private String thumbnailUrl;

    /**
     * 图片大小，单位：字节
     */
    private Long pictureSize;

    /**
     * 图片宽度，单位：像素
     */
    private Integer pictureWidth;

    /**
     * 图片高度，单位：像素
     */
    private Integer pictureHeight;

    /**
     * 图片宽高比
     */
    private Double pictureScale;

    /**
     * 图片格式
     */
    private String pictureFormat;

    /**
     * 图片颜色
     */
    private String pictureColor;

    /**
     * 图片上传路径
     */
    private String uploadPath;

    private static final long serialVersionUID = 1L;

}
