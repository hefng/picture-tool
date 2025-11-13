package com.ccdd.picturetool.model.response;

import lombok.Data;

/**
 * @author 20906
 * @description 用户登录响应体
 */
@Data
public class UserLoginResponse implements java.io.Serializable {

    /**
     * 用户ID
     */
    private Long id;

    /**
     * 用户账号
     */
    private String userAccount;

    /**
     * 用户昵称
     */
    private String username;

    /**
     * 用户头像
     */
    private String userAvatar;

    /**
     * 用户角色 0-普通用户 1-管理员
     */
    private Integer userRole;

    private static final long serialVersionUID = 1L;

}
