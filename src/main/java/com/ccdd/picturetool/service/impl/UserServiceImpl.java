package com.ccdd.picturetool.service.impl;

import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.auth.StpKit;
import com.ccdd.picturetool.mapper.UserMapper;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.user.UserAddRequest;
import com.ccdd.picturetool.model.request.user.UserLoginRequest;
import com.ccdd.picturetool.model.request.user.UserQueryPageRequest;
import com.ccdd.picturetool.model.request.user.UserRegisterRequest;
import com.ccdd.picturetool.model.response.UserResponse;
import com.ccdd.picturetool.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import javax.servlet.http.HttpServletRequest;

/**
 * @author 20906
 * @description 针对表【user(用户表)】的数据库操作Service实现
 * @createDate 2025-11-13 12:41:39
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserService {

    /**
     * 用户注册
     *
     * @param userRegisterRequest 用户注册请求体
     * @return 用户ID
     */
    @Override
    public long userRegister(UserRegisterRequest userRegisterRequest) {
        String userAccount = userRegisterRequest.getUserAccount();
        String userPassword = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();
        // 校验参数
        ThrowUtil.throwIf(ObjUtil.isNull(userRegisterRequest), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtil.throwIf(ObjUtil.hasEmpty(userAccount, userPassword, checkPassword), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtil.throwIf(userAccount.length() < 4, ErrorCode.PARAMS_ERROR, "用户账号过短");
        ThrowUtil.throwIf(userPassword.length() < 8, ErrorCode.PARAMS_ERROR, "用户密码过短");
        ThrowUtil.throwIf(!userPassword.equals(checkPassword), ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        // 用户密码必须包含数字和字母
        String passwordPattern = "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]+$";
        ThrowUtil.throwIf(!userPassword.matches(passwordPattern), ErrorCode.PARAMS_ERROR, "用户密码必须包含数字和字母");
        // 判断账号是否重复
        User existingUser = this.lambdaQuery()
                .eq(User::getUserAccount, userAccount)
                .one();
        ThrowUtil.throwIf(ObjUtil.isNotNull(existingUser), ErrorCode.PARAMS_ERROR, "用户账号已存在");
        // 加密密码
        String encryptedPassword = getEncryptedPassword(userPassword);
        // 插入数据
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptedPassword);
        user.setUsername("user_" + UUID.randomUUID().toString().substring(0, 8));
        boolean success = this.save(user);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "系统错误，用户注册失败");
        return user.getId();
    }

    /**
     * 用户登录
     * @param userLoginRequest 用户登录请求体
     * @return
     */
    @Override
    public UserResponse userLogin(UserLoginRequest userLoginRequest, HttpServletRequest request) {
        // 校验参数
        String userAccount = userLoginRequest.getUserAccount();
        String userPassword = userLoginRequest.getUserPassword();
        ThrowUtil.throwIf(ObjUtil.isNull(userLoginRequest), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtil.throwIf(ObjUtil.hasEmpty(userAccount, userPassword), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtil.throwIf(userAccount.length() < 4, ErrorCode.PARAMS_ERROR, "用户账号过短");
        ThrowUtil.throwIf(userPassword.length() < 8, ErrorCode.PARAMS_ERROR, "用户密码过短");
        // 判断用户是否存在
        User user = this.lambdaQuery()
                .eq(User::getUserAccount, userAccount)
                .one();
        ThrowUtil.throwIf(ObjUtil.isNull(user), ErrorCode.PARAMS_ERROR, "用户不存在");
        // 验证密码
        String encryptedPassword = getEncryptedPassword(userPassword);
        ThrowUtil.throwIf(!user.getUserPassword().equals(encryptedPassword), ErrorCode.PARAMS_ERROR, "用户密码错误");
        // 生成登录响应结果
        UserResponse userLoginResponse = User.userToVo(user);
        // 保存用户登录态
        request.getSession().setAttribute(UserConstant.USER_LOGIN_STATE, user);
        // 记录用户登录态到 Sa-Token
        StpKit.SPACE.login(user.getId());
        StpKit.SPACE.getSession().set(UserConstant.USER_LOGIN_STATE, user);
        return userLoginResponse;
    }

    /**
     * 密码加密
     * @param password 明文密码
     * @return
     */
    @Override
    public String getEncryptedPassword(String password) {
        // 加盐
        String salt = "ccdd_picture_tool_salt";
        return DigestUtils.md5DigestAsHex((salt + password).getBytes());
    }

    /**
     * 获取当前登录用户
     * @param request
     * @return
     */
    @Override
    public User getLoginUser(HttpServletRequest request) {
        Object userObj = request.getSession().getAttribute(UserConstant.USER_LOGIN_STATE);
        if (ObjectUtil.isNotEmpty(userObj) && userObj instanceof User) {
            User user = (User) userObj;
            // 查询用户信息
            user = this.getById(user.getId());
            return user;
        }
        return null;
    }

    /**
     * 用户登出
     * @param request
     * @return
     */
    @Override
    public Boolean userLogout(HttpServletRequest request) {
        // 判断用户是否登录
        ThrowUtil.throwIf(getLoginUser(request) == null, ErrorCode.NO_LOGIN, "用户未登录");
        try {
            request.getSession().removeAttribute(UserConstant.USER_LOGIN_STATE);
            StpKit.SPACE.logout();
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "用户登出失败");
        }
        return true;
    }

    /**
     * 管理员创建用户
     * @param userAddRequest
     * @return
     */
    @Override
    public long adminAddUser(UserAddRequest userAddRequest) {
        // 参数校验
        String userAccount = userAddRequest.getUserAccount();
        String userPassword = userAddRequest.getUserPassword();
        String checkPassword = userAddRequest.getCheckPassword();
        Integer userRole = userAddRequest.getUserRole();
        ThrowUtil.throwIf(ObjUtil.isNull(userAddRequest), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtil.throwIf(ObjUtil.hasEmpty(userAccount, userPassword, userRole), ErrorCode.PARAMS_ERROR, "参数为空");
        ThrowUtil.throwIf(userAccount.length() < 4, ErrorCode.PARAMS_ERROR, "用户账号过短");
        ThrowUtil.throwIf(userPassword.length() < 8, ErrorCode.PARAMS_ERROR, "用户密码过短");
        ThrowUtil.throwIf(!userPassword.equals(checkPassword), ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        // 判断账号是否重复
        User existingUser = this.lambdaQuery()
                .eq(User::getUserAccount, userAccount)
                .one();
        ThrowUtil.throwIf(ObjUtil.isNotNull(existingUser), ErrorCode.PARAMS_ERROR, "用户账号已存在");
        // 加密密码
        String encryptedPassword = getEncryptedPassword(userPassword);
        // 插入数据
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptedPassword);
        user.setUserRole(userRole);
        user.setUsername("user_" + UUID.randomUUID().toString().substring(0, 8));
        boolean success = this.save(user);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "系统错误，用户创建失败");
        return user.getId();
    }

    /**
     * 获取用户查询包装类
     * @param userQueryPageRequest
     * @return
     */
    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryPageRequest userQueryPageRequest) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(userQueryPageRequest), ErrorCode.PARAMS_ERROR, "参数为空");
        // 构造查询条件
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        Long id = userQueryPageRequest.getId();
        String userAccount = userQueryPageRequest.getUserAccount();
        String username = userQueryPageRequest.getUsername();
        Integer userRole = userQueryPageRequest.getUserRole();
        String sortFiled = userQueryPageRequest.getSortFiled();
        String sorted = userQueryPageRequest.getSorted();
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);
        queryWrapper.like(ObjUtil.isNotEmpty(userAccount), "userAccount", userAccount);
        queryWrapper.like(ObjUtil.isNotEmpty(username), "username", username);
        queryWrapper.eq(ObjUtil.isNotNull(userRole), "userRole", userRole);
        queryWrapper.orderBy(ObjUtil.isNotEmpty(sortFiled),
                "asc".equals(sorted), sortFiled);
        return queryWrapper;
    }

    /**
     * 判断用户是否为管理员
     * @param loginUser
     * @return
     */
    @Override
    public boolean isAdmin(User loginUser) {
        return loginUser != null && loginUser.getUserRole().equals(UserConstant.ADMIN_ROLE);
    }

    @Override
    public boolean isNotAdmin(User loginUser) {
        return !isAdmin(loginUser);
    }
}




