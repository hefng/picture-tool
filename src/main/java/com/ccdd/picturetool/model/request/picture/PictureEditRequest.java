package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 图片编辑请求
 *
 * @author He_Fng
 * @date 2025/11/16
 */
@Data
public class PictureEditRequest implements Serializable {
    /**
     * 图片id
     */
    private Long id;

    /**
     * 上传用户id
     */
    private Long userId;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 图片名称
     */
    private String pictureName;

    /**
     * 图片类型
     */
    private String pictureType;

    /**
     * 图片标签，多个标签用逗号分隔
     */
    private List<String> tags;

    /**
     * 图片描述
     */
    private String pictureDesc;

    private static final long serialVersionUID = 1L;
}
