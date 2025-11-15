package com.ccdd.picturetool.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ccdd.picturetool.annotation.AuthCheck;
import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.DeleteRequest;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.*;
import com.ccdd.picturetool.model.response.UserResponse;
import com.ccdd.picturetool.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@RestController("/user")
@Slf4j
public class UserController {

    @Resource
    private UserService userService;

    /**
     * 用户注册
     *
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/register")
    @ApiOperation("用户注册")
    public BaseResult<Long> userRegister(UserRegisterRequest userRegisterRequest) {
        // 参数校验
        ThrowUtil.throwIf(userRegisterRequest == null, ErrorCode.PARAMS_ERROR, "用户注册请求参数为空");
        long userId = userService.userRegister(userRegisterRequest);
        return ResultUtil.ok(userId);
    }

    /**
     * 用户登录
     *
     * @return
     */
    @PostMapping("/login")
    @ApiOperation("用户登录")
    public BaseResult<UserResponse> userLogin(UserLoginRequest userLoginRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(userLoginRequest == null, ErrorCode.PARAMS_ERROR, "用户登录请求参数为空");
        UserResponse userResponse = userService.userLogin(userLoginRequest, request);
        return ResultUtil.ok(userResponse);
    }

    /**
     * 用户登出
     *
     * @return
     */
    @PostMapping("/logout")
    @ApiOperation("用户登出")
    public BaseResult<Boolean> userLogin(HttpServletRequest request) {
        return ResultUtil.ok(userService.userLogout(request));
    }

    /**
     * 管理员创建用户
     *
     * @return
     */
    @PostMapping("/admin/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @ApiOperation("管理员创建用户")
    public BaseResult<Long> adminAddUser(UserAddRequest userAddRequest) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(userAddRequest), ErrorCode.PARAMS_ERROR, "用户创建请求参数为空");
        long userId = userService.adminAddUser(userAddRequest);
        return ResultUtil.ok(userId);
    }

    /**
     * 管理员删除用户
     *
     * @return
     */
    @DeleteMapping("/admin/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @ApiOperation("管理员删除用户")
    public BaseResult<Boolean> adminDeleteUser(DeleteRequest deleteRequest) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(deleteRequest), ErrorCode.PARAMS_ERROR, "用户删除请求参数为空");
        Long userId = deleteRequest.getId();
        ThrowUtil.throwIf(ObjUtil.isNull(userId) || userId <= 0, ErrorCode.PARAMS_ERROR, "用户ID不合法");
        // 判断用户是否存在
        User user = userService.getById(userId);
        ThrowUtil.throwIf(ObjUtil.isNull(user), ErrorCode.PARAMS_ERROR, "用户不存在");
        // 删除用户
        boolean success = userService.removeById(userId);
        return ResultUtil.ok(success);
    }

    /**
     * 管理员修改用户
     *
     * @return
     */
    @PostMapping("/admin/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @ApiOperation("管理员修改用户")
    public BaseResult<Boolean> adminUpdateUser(UserUpdateRequest userUpdateRequest) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(userUpdateRequest), ErrorCode.PARAMS_ERROR, "用户更新请求参数为空");
        Long userId = userUpdateRequest.getId();
        ThrowUtil.throwIf(ObjUtil.isNull(userId) || userId <= 0, ErrorCode.PARAMS_ERROR, "用户ID不合法");
        // 判断用户是否存在
        User user = userService.getById(userId);
        ThrowUtil.throwIf(ObjUtil.isNull(user), ErrorCode.PARAMS_ERROR, "用户不存在");
        // 更新用户
        User updateUser = new User();
        BeanUtil.copyProperties(userUpdateRequest, updateUser);
        boolean success = userService.updateById(updateUser);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "系统错误，用户更新失败");
        return ResultUtil.ok(true);
    }

    /**
     * 管理员查询单个用户
     *
     * @return
     */
    @GetMapping("/admin/queryOne")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @ApiOperation("管理员查询单个用户")
    public BaseResult<User> adminQueryOneUser(Long userId) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(userId) || userId <= 0, ErrorCode.PARAMS_ERROR, "用户ID不合法");
        // 查询用户
        User user = userService.getById(userId);
        ThrowUtil.throwIf(ObjUtil.isNull(user), ErrorCode.PARAMS_ERROR, "用户不存在");
        return ResultUtil.ok(user);
    }

    /**
     * 查询单个用户(脱敏)
     *
     * @return
     */
    @GetMapping("/queryOne")
    @ApiOperation("查询单个用户")
    public BaseResult<UserResponse> queryOneUser(Long userId) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(userId) || userId <= 0, ErrorCode.PARAMS_ERROR, "用户ID不合法");
        // 查询用户
        User user = userService.getById(userId);
        ThrowUtil.throwIf(ObjUtil.isNull(user), ErrorCode.PARAMS_ERROR, "用户不存在");
        // 脱敏用户信息
        UserResponse userResponse = User.userToVo(user, UserResponse.class);
        return ResultUtil.ok(userResponse);
    }

    /**
     * 管理员分页查询用户
     *
     * @return
     */
    @GetMapping("/admin/queryPage")
    @ApiOperation("分页查询用户")
    public BaseResult<Page<UserResponse>> queryUserPage(UserQueryPageRequest userQueryPageRequest) {
        // 参数校验
        ThrowUtil.throwIf(ObjUtil.isNull(userQueryPageRequest), ErrorCode.PARAMS_ERROR, "用户分页查询请求参数为空");
        int pageNum = userQueryPageRequest.getPageNum();
        int pageSize = userQueryPageRequest.getPageSize();
        ThrowUtil.throwIf(pageNum <= 0 || pageSize <= 0, ErrorCode.PARAMS_ERROR, "分页参数不合法");
        // 构造查询条件
        Page<User> userPage = userService.page(new Page<>(pageNum, pageSize),
                userService.getQueryWrapper(userQueryPageRequest));
        // 脱敏用户信息
        Page<UserResponse> userResponsePage = new Page<>(userPage.getCurrent(),
                userPage.getSize(),
                userPage.getTotal());
        userResponsePage.setRecords(User.userToVoList(userPage.getRecords()));
        return ResultUtil.ok(userResponsePage);
    }


}
