package com.ccdd.picturetool.controller;

import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.ResultUtil;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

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
