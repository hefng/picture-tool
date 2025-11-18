package com.ccdd.picturetool.common;

import com.ccdd.picturetool.exception.ErrorCode;

/**
 * 响应类工具类
 */
public class ResultUtil {

    /**
     * 成功响应
     * @param data 返回的数据
     * @return
     * @param <T>
     */
    public static <T> BaseResult<T> ok(T data) {
        return new BaseResult<>(ErrorCode.SUCCESS, data);
    }

    /**
     * 错误响应
     * @param errorCode 错误码
     * @param message 错误消息
     * @return
     */
    public static BaseResult<String> error(ErrorCode errorCode, String message) {
        return new BaseResult<>(errorCode, message);
    }

    /**
     * 错误响应
     * @param errorCode 错误码
     * @return
     */
    public static BaseResult<?> error(ErrorCode errorCode) {
        return new BaseResult<>(errorCode);
    }

    /**
     *
     * @param code
     * @param mes
     * @return
     */
    public static BaseResult<?> error(int code, String mes) {
        return new BaseResult<>(code, mes, null);
    }

}
