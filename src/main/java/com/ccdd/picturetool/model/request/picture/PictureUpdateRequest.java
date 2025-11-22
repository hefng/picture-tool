package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 图片更新请求
 *
 * @author 20906
 * @description: 图片更新请求参数
 * @date 2025-11-15 21:30:00
 */
@Data
public class PictureUpdateRequest implements Serializable {

    /**
     * 图片id
     */
    private Long id;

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
