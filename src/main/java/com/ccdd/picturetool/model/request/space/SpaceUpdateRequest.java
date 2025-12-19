package com.ccdd.picturetool.model.request.space;

import lombok.Data;

import java.io.Serializable;

/**
 * 空间更新请求
 *
 * @author He_Fng
 */
@Data
public class SpaceUpdateRequest implements Serializable {

    /**
     * 空间ID
     */
    private Long id;

    /**
     * 空间名称
     */
    private String spaceName;

    /**
     * 空间大小
     */
    private Long totalSize;

    /**
     * 空间图片数量
     */
    private Integer totalCount;

    /**
     * 空间类型
     */
    private Integer spaceType;

    private static final long serialVersionUID = 1L;
}
