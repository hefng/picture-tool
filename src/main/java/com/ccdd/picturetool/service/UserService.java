package com.ccdd.picturetool.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ccdd.picturetool.model.entity.User;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ccdd.picturetool.model.request.user.UserAddRequest;
import com.ccdd.picturetool.model.request.user.UserLoginRequest;
import com.ccdd.picturetool.model.request.user.UserQueryPageRequest;
import com.ccdd.picturetool.model.request.user.UserRegisterRequest;
import com.ccdd.picturetool.model.response.UserResponse;

import javax.servlet.http.HttpServletRequest;

/**
 * @author 20906
 * @description 针对表【user(用户表)】的数据库操作Service
 * @createDate 2025-11-13 12:41:39
 */
public interface UserService extends IService<User> {
    /**
     * 用户注册
     *
     * @param userRegisterRequest
     * @return
     */
    long userRegister(UserRegisterRequest userRegisterRequest);

    /**
     * 用户登录
     *
     * @param userLoginRequest
     * @return
     */
    UserResponse userLogin(UserLoginRequest userLoginRequest, HttpServletRequest request);

    /**
     * 密码加密
     *
     * @param password
     * @return
     */
    String getEncryptedPassword(String password);

    /**
     * 获取当前登录用户
     *
     * @param request
     * @return
     */
    User getLoginUser(HttpServletRequest request);


    /**
     * 用户登出
     *
     * @param request
     * @return
     */
    Boolean userLogout(HttpServletRequest request);

    /**
     * 管理员创建用户
     * @param userAddRequest
     * @return
     */
    long adminAddUser(UserAddRequest userAddRequest);

    /**
     * 获取用户查询包装类
     * @param userQueryPageRequest
     * @return
     */
    QueryWrapper<User> getQueryWrapper(UserQueryPageRequest userQueryPageRequest);

    /**
     * 判断用户是否为管理员
     * @param loginUser
     * @return
     */
    boolean isAdmin(User loginUser);

    /**
     * 判断用户是否不为管理员
     *
     * @param loginUser
     * @return
     */
    boolean isNotAdmin(User loginUser);
}
