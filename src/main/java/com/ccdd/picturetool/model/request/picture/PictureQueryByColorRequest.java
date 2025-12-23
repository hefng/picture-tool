package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 按颜色查询图片请求
 *
 * @author He_Fng
 * @description: 按颜色查询图片请求参数
 */
@Data
public class PictureQueryByColorRequest implements Serializable {

    /**
     * 颜色值，格式为十六进制字符串，例如 "#FFFFFF"
     */
    private String colorHex;

    /**
     * 空间id
     */
    private Long spaceId;

    private static final long serialVersionUID = 1L;

}
