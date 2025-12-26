package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 图片批量编辑请求
 *
 * @author He_Fng
 * @date 2025/11/16
 */
@Data
public class PictureEditBatchRequest implements Serializable {
    /**
     * 图片 id 集合
     */
    private List<Long> ids;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 名称规则 “图片名称_{序号}”
     */
    private String nameRule;

    /**
     * 图片类型
     */
    private String pictureType;

    /**
     * 图片标签，多个标签用逗号分隔
     */
    private List<String> tags;

    private static final long serialVersionUID = 1L;
}
