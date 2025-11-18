package com.ccdd.picturetool.controller;

import com.ccdd.picturetool.annotation.AuthCheck;
import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.picture.PictureUploadRequest;
import com.ccdd.picturetool.model.response.PictureResponse;
import com.ccdd.picturetool.model.response.PictureUploadResponse;
import com.ccdd.picturetool.service.PictureService;
import com.ccdd.picturetool.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.http.ResponseUtil;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

@RestController("/picture")
@Slf4j
public class PictureController {

    @Resource
    private PictureService pictureService;

    @Resource
    private UserService userService;

    /**
     * 图片上传
     *
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/upload")
    @ApiOperation("图片上传")
    public BaseResult<PictureResponse> pictureUpload(@RequestPart("file") MultipartFile multipartFile,
                                                     PictureUploadRequest pictureUploadRequest,
                                                     HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(multipartFile == null || multipartFile.isEmpty(), ErrorCode.PARAMS_ERROR, "上传图片不能为空");
        ThrowUtil.throwIf(pictureUploadRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long pictureId = pictureUploadRequest.getPictureId();
        User loginUser = userService.getLoginUser(request);
        ThrowUtil.throwIf(loginUser == null, ErrorCode.NO_LOGIN);
        // 上传图片
        PictureResponse pictureResponse = pictureService.pictureUpload(pictureId, multipartFile, loginUser);
        return ResultUtil.ok(pictureResponse);
    }
}
