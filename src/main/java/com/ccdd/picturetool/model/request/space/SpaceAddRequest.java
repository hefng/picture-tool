package com.ccdd.picturetool.model.request.space;

import lombok.Data;

import java.io.Serializable;

/**
 * 空间添加请求
 *
 * @author He_Fng
 */
@Data
public class SpaceAddRequest implements Serializable {

    /**
     * 空间名称
     */
    private String spaceName;

    /**
     * 空间类型
     */
    private Integer spaceType;

    /**
     * 空间分类
     */
    private Integer spaceCategory;

    private static final long serialVersionUID = 1L;

}
