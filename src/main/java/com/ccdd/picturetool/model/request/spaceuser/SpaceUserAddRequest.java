package com.ccdd.picturetool.model.request.spaceuser;

import lombok.Data;

import java.io.Serializable;

/**
 * 添加空间成员请求
 *
 * @author He_Fng
 */
@Data
public class SpaceUserAddRequest implements Serializable {
    /**
     * 空间ID
     */
    private Long spaceId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 成员角色: viewer/editor/admin
     */
    private String userRole;

    private static final long serialVersionUID = 1L;
}