package com.ccdd.picturetool.manager.auth.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 用户权限配置
 * @author He_Fng
 */
@Data
public class SpaceUserAuthConfig implements Serializable {

    /**
     * 用户权限
     */
    private List<SpaceUserPermission> permissions;

    /**
     * 用户角色
     */
    private List<SpaceUserRole> roles;

    private static final long serialVersionUID = 1L;
}
