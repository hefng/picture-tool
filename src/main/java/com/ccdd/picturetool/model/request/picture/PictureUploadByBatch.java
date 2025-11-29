package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 批量上传图片请求
 *
 * @author He_Fng
 * @date 2025/11/29
 */
@Data
public class PictureUploadByBatch implements Serializable {

    /**
     * 关键词
     */
    private String keyword;

    /**
     * 图片名称
     */
    private String pictureName;

    /**
     * 上传数量
     */
    private Integer count;

    private static final long serialVersionUID = 1L;
}
