package com.ccdd.picturetool.model.request.spaceuser;

import lombok.Data;

import java.io.Serializable;

/**
 * 更新空间成员信息请求
 *
 * @author He_Fng
 */
@Data
public class SpaceUserUpdateRequest implements Serializable {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 用户id
     */
    private Long userId;

    /**
     * 成员角色: viewer/editor/admin
     */
    private String userRole;
    private static final long serialVersionUID = 1L;
}