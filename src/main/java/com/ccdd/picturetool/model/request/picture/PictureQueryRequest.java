package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片查询请求
 *
 * @author 20906
 * @description: 图片查询请求参数
 * @date 2025-11-15 21:30:00
 */
@Data
public class PictureQueryRequest implements Serializable {
    /**
     * 图片id
     */
    private Long pictureId;

    /**
     * 空间id
     */
    private Long spaceId;

    private static final long serialVersionUID = 1L;
}
