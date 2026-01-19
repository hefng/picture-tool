package com.ccdd.picturetool.controller;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.DeleteRequest;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.enums.SpaceUserRoleEnum;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.auth.StpKit;
import com.ccdd.picturetool.manager.auth.model.SpaceUserPermissionConstant;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.SpaceUser;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.spaceuser.SpaceUserAddRequest;
import com.ccdd.picturetool.model.request.spaceuser.SpaceUserQueryRequest;
import com.ccdd.picturetool.model.request.spaceuser.SpaceUserUpdateRequest;
import com.ccdd.picturetool.model.response.SpaceUserResponse;
import com.ccdd.picturetool.service.SpaceService;
import com.ccdd.picturetool.service.SpaceUserService;
import com.ccdd.picturetool.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 空间用户接口
 *
 * @author He_Fng
 */
@RequestMapping("/spaceUser")
@RestController("/spaceUser")
@Slf4j
public class SpaceUserController {

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private UserService userService;

    @Resource
    private SpaceService spaceService;

    /**
     * 新增空间用户
     *
     * @param spaceUserAddRequest 新增空间用户请求
     * @return
     */
    @PostMapping("/add")
    @ApiOperation("新增空间用户")
    public BaseResult<Long> addSpaceUser(SpaceUserAddRequest spaceUserAddRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(spaceUserAddRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        // 校验权限
        User loginUser = userService.getLoginUser(request);
        spaceUserService.checkPermission(JSONUtil.toJsonStr(spaceUserAddRequest), SpaceUserPermissionConstant.SPACE_USER_MANAGER);
        SpaceUser spaceUser = new SpaceUser();
        BeanUtil.copyProperties(spaceUserAddRequest, spaceUser);
        return ResultUtil.ok(spaceUserService.addSpaceUser(spaceUser, loginUser));
    }

    /**
     * 删除空间用户
     *
     * @param deleteRequest
     * @return
     */
    @PostMapping("/delete")
    @ApiOperation("删除空间用户")
    public BaseResult<Boolean> deleteSpaceUser(DeleteRequest deleteRequest) {
        // 参数校验
        ThrowUtil.throwIf(deleteRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long spaceUserId = deleteRequest.getId();
        ThrowUtil.throwIf(spaceUserId == null || spaceUserId <= 0, ErrorCode.PARAMS_ERROR, "空间用户id不合法");
        // 判断空间用户是否存在
        SpaceUser spaceUser = spaceUserService.lambdaQuery().eq(SpaceUser::getId, spaceUserId).one();
        ThrowUtil.throwIf(spaceUser == null, ErrorCode.PARAMS_ERROR, "空间用户不存在");
        // 校验权限
        spaceUserService.checkPermission(JSONUtil.toJsonStr(deleteRequest), SpaceUserPermissionConstant.PICTURE_DELETE);
        // 删除空间用户
        boolean success = spaceUserService.removeById(spaceUserId);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "空间用户删除失败");
        return ResultUtil.ok(true);
    }

    /**
     * 更新空间用户
     *
     * @param spaceUserUpdateRequest 空间用户更新请求
     * @return
     */
    @PostMapping("/update")
    @ApiOperation("更新空间用户")
    public BaseResult<Boolean> updateSpaceUser(SpaceUserUpdateRequest spaceUserUpdateRequest) {
        // 参数校验
        ThrowUtil.throwIf(spaceUserUpdateRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long spaceUserId = spaceUserUpdateRequest.getId();
        Long spaceId = spaceUserUpdateRequest.getSpaceId();
        Long userId = spaceUserUpdateRequest.getUserId();
        String userRole = spaceUserUpdateRequest.getUserRole();
        ThrowUtil.throwIf(spaceUserId == null || spaceUserId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        ThrowUtil.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        ThrowUtil.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR, "用户id不合法");
        ThrowUtil.throwIf(userRole == null || userRole.isEmpty(), ErrorCode.PARAMS_ERROR, "用户角色不能为空");
        SpaceUserRoleEnum spaceUserRoleEnum = SpaceUserRoleEnum.getEnumByValue(userRole);
        ThrowUtil.throwIf(spaceUserRoleEnum == null, ErrorCode.PARAMS_ERROR, "用户角色不合法");
        // 校验权限
        spaceUserService.checkPermission(JSONUtil.toJsonStr(spaceUserUpdateRequest), SpaceUserPermissionConstant.PICTURE_EDIT);
        // 判断空间是否存在
        boolean exists = spaceService.lambdaQuery().eq(Space::getId, spaceId)
                .exists();
        ThrowUtil.throwIf(!exists, ErrorCode.PARAMS_ERROR, "空间不存在");
        // 判断用户是否存在
        boolean userExists = userService.lambdaQuery().eq(User::getId, userId)
                .exists();
        ThrowUtil.throwIf(!userExists, ErrorCode.PARAMS_ERROR, "用户不存在");
        // 判断空间用户是否存在
        SpaceUser spaceUser = spaceUserService.lambdaQuery().eq(SpaceUser::getId, spaceUserId)
                .oneOpt()
                .orElseThrow(() -> new BusinessException(ErrorCode.PARAMS_ERROR, "空间用户不存在"));
        // 更新空间信息
        BeanUtil.copyProperties(spaceUserUpdateRequest, spaceUser);
        boolean success = spaceUserService.updateById(spaceUser);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "空间用户更新失败");
        return ResultUtil.ok(true);
    }

    /**
     * 查询空间用户
     *
     * @param
     * @return
     */
    @PostMapping("/spaceUsers")
    @ApiOperation("查询空间用户列表")
    public BaseResult<List<SpaceUserResponse>> querySpaceUserPage(SpaceUserQueryRequest spaceUserQueryRequest) {
        // 参数校验
        ThrowUtil.throwIf(spaceUserQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long id = spaceUserQueryRequest.getId();
        ThrowUtil.throwIf(id != null && id <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 校验权限
        StpKit.SPACE.checkLogin();
        // 拼接查询条件
        QueryWrapper<SpaceUser> queryWrapper = spaceUserService.getQueryWrapper(spaceUserQueryRequest);
        // 查询
        List<SpaceUser> spaceUserList = spaceUserService.list(queryWrapper);
        List<SpaceUserResponse> spaceUserResponseList = spaceUserService.getSpaceUserResponseList(spaceUserList);
        return ResultUtil.ok(spaceUserResponseList);
    }

    /**
     * 查询单个空间用户
     *
     * @param
     * @return
     */
    @PostMapping("/spaceUser")
    @ApiOperation("查询单个空间用户(脱敏)")
    public BaseResult<SpaceUserResponse> queryOneSpaceUser(Long spaceUserId) {
        // 参数校验
        ThrowUtil.throwIf(spaceUserId == null || spaceUserId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 校验权限
        StpKit.SPACE.checkLogin();
        // 查询
        SpaceUser spaceUser = spaceUserService.getById(spaceUserId);
        ThrowUtil.throwIf(spaceUser == null, ErrorCode.PARAMS_ERROR, "空间用户不存在");
        SpaceUserResponse spaceUserResponse = spaceUserService.getSpaceUserResponse(spaceUser);
        return ResultUtil.ok(spaceUserResponse);
    }
}
