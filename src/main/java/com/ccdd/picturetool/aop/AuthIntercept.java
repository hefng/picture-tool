package com.ccdd.picturetool.aop;

import cn.hutool.core.util.ObjUtil;
import com.ccdd.picturetool.annotation.AuthCheck;
import com.ccdd.picturetool.enums.UserRoleEnum;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.service.UserService;
import lombok.extern.apachecommons.CommonsLog;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@Aspect
@Component
public class AuthIntercept {

    @Resource
    private UserService userService;

    @Around("@annotation(authCheck)")
    public Object doAuthCheck(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        // 获取必须要具有的角色
        int mustRole = authCheck.mustRole();
        // 获取当前用户的角色信息
        HttpServletRequest request = ((ServletRequestAttributes) RequestContextHolder.getRequestAttributes()).getRequest();
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(ObjUtil.isNull(loginUser), ErrorCode.NO_LOGIN, "用户未登录");
        // 必须有权限才能通过
        UserRoleEnum userRoleEnum = UserRoleEnum.getByRole(loginUser.getUserRole());
        ThrowUtil.throwIf(ObjUtil.isNull(userRoleEnum) || userRoleEnum.getRole() < mustRole, ErrorCode.NO_AUTH, "用户无权限");
        ThrowUtil.throwIf(mustRole == UserRoleEnum.ADMIN_USER.getRole()
                && userRoleEnum != UserRoleEnum.ADMIN_USER,
                ErrorCode.NO_AUTH, "用户无权限");
        // 如果验证通过，继续执行原方法
        return joinPoint.proceed();
    }

}
