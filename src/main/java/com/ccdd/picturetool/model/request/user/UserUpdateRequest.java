package com.ccdd.picturetool.model.request.user;

import lombok.Getter;

import java.io.Serializable;

@Getter
public class UserUpdateRequest implements Serializable {

    /**
     * 用户ID
     */
    private Long id;

    /**
     * 用户昵称
     */
    private String username;

    /**
     * 用户头像
     */
    private String userAvatar;

    /**
     * 用户简介
     */
    private String userProfile;

    /**
     * 用户角色 0-普通用户 1-管理员
     */
    private Integer userRole;

    private static final long serialVersionUID = 1L;

}
