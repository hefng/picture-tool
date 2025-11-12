package com.ccdd.picturetool.exception;

import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.ResultUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 *  全局异常拦截器
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionInterceptor  {


    // @BusinessException 抛出异常处理
    @ExceptionHandler(BusinessException.class)
    public BaseResult<?> businessExceptionHandler(BusinessException e) {
        log.error("BusinessException:", e);
        return ResultUtil.error(e.getCode(), e.getMessage());
    }

    // @RuntimeException 抛出异常处理
    @ExceptionHandler(RuntimeException.class)
    public BaseResult<?> runtimeExceptionHandler(RuntimeException e) {
        log.error("RuntimeException:", e);
        return ResultUtil.error(ErrorCode.SYSTEM_ERROR, "系统异常");
    }
}
