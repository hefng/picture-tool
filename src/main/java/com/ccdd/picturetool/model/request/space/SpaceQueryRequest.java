package com.ccdd.picturetool.model.request.space;

import com.ccdd.picturetool.common.PageRequest;
import lombok.Data;

import java.io.Serializable;

/**
 * 空间分页查询请求
 *
 * @author He_Fng
 */
@Data
public class SpaceQueryRequest extends PageRequest implements Serializable {

    /**
     * 空间id
     */
    private Long id;

    /**
     * 用户id
     */
    private Long userId;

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
