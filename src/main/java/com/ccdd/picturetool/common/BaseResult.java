package com.ccdd.picturetool.common;

import com.ccdd.picturetool.exception.ErrorCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class BaseResult<T> {

    private int code;

    private String message;

    private T data;

    public BaseResult(ErrorCode errorCode, T data) {
        this(errorCode.getCode(), errorCode.getMessage(), data);
    }

    public BaseResult(ErrorCode errorCode, String message) {
        this(errorCode.getCode(), message, null);
    }

    public BaseResult(ErrorCode errorCode) {
        this(errorCode.getCode(), errorCode.getMessage(), null);
    }

}
