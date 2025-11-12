package com.ccdd.picturetool.controller;

import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ThreadInfo;

@RestController("/main")
@Slf4j
public class Main {

    /**
     * 健康检查
     * @return
     */
    @GetMapping("/health")
    @ApiOperation("健康检查")
    public BaseResult<String> health() {
        return ResultUtil.ok("ok");
    }

}
