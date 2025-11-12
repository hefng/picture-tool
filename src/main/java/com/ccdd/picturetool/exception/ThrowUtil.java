package com.ccdd.picturetool.exception;

/**
 * 抛异常工具类
 */
public class ThrowUtil {

    /**
     * 抛异常
     * @param error 满足条件抛异常
     * @param errorCode 错误码
     * @param m 消息
     */
    public static void throwIf(boolean error, ErrorCode errorCode, String m) {
        if (error) {
            throw new BusinessException(errorCode, m);
        }
    }

    /**
     * 抛异常
     * @param error 满足条件抛异常
     * @param errorCode 错误码
     */
    public static void throwIf(boolean error, ErrorCode errorCode) {
        throwIf(error, errorCode, errorCode.getMessage());
    }

}
