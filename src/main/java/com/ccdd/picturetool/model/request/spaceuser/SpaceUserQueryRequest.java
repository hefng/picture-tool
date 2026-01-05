package com.ccdd.picturetool.model.request.spaceuser;

import lombok.Data;

import java.io.Serializable;

/**
 * 查询空间成员请求
 *
 * @author He_Fng
 */
@Data
public class SpaceUserQueryRequest implements Serializable {

    /**
     * ID
     */
    private Long id;

    /**
     * 空间ID
     */
    private Long spaceId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 成员角色
     */
    private String userRole;
    private static final long serialVersionUID = 1L;
}