package com.ccdd.picturetool.controller;

import com.ccdd.picturetool.annotation.AuthCheck;
import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.enums.UserRoleEnum;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.model.request.UserLoginRequest;
import com.ccdd.picturetool.model.request.UserRegisterRequest;
import com.ccdd.picturetool.model.response.UserLoginResponse;
import com.ccdd.picturetool.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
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
     * @return
     */
    @PostMapping("/login")
    @ApiOperation("用户登录")
    public BaseResult<UserLoginResponse> userLogin(UserLoginRequest userLoginRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(userLoginRequest == null, ErrorCode.PARAMS_ERROR, "用户注册请求参数为空");
        UserLoginResponse userLoginResponse = userService.userLogin(userLoginRequest, request);
        return ResultUtil.ok(userLoginResponse);
    }

    /**
     * 用户登出
     * @return
     */
    @PostMapping("/logout")
    @ApiOperation("用户登出")
    public BaseResult<Boolean> userLogin(HttpServletRequest request) {
        return ResultUtil.ok(userService.userLogout(request));
    }
}
