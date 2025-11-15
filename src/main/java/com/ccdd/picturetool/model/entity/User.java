package com.ccdd.picturetool.model.entity;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.model.request.UserQueryPageRequest;
import com.ccdd.picturetool.model.response.UserResponse;
import lombok.Data;

/**
 * 用户表
 * @TableName user
 */
@TableName(value ="user")
@Data
public class User implements Serializable {
    /**
     * 用户ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户账号
     */
    private String userAccount;

    /**
     * 用户密码
     */
    private String userPassword;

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

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 最后编辑时间
     */
    private Date editTime;

    /**
     * 逻辑删除 0-未删除 1-已删除
     */
    @TableLogic
    private Integer deleted;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;

    /**
     * 实体类转视图类
     * @param user 实体类对象
     * @param clazz 视图类字节码对象
     * @return
     * @param <T>
     */
    public static <T> T userToVo(User user, Class<T> clazz) {
        if (user == null) {
            return null;
        }
        return BeanUtil.toBean(user, clazz);
    }

    /**
     * 实体类列表转视图类列表
     * @param userList
     * @return
     */
    public static List<UserResponse> userToVoList(List<User> userList) {
        // 判空
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream().map(user -> userToVo(user, UserResponse.class)).collect(Collectors.toList());
    }
}