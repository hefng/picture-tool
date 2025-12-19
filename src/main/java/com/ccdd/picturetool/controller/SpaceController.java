package com.ccdd.picturetool.controller;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ccdd.picturetool.annotation.AuthCheck;
import com.ccdd.picturetool.common.BaseResult;
import com.ccdd.picturetool.common.DeleteRequest;
import com.ccdd.picturetool.common.ResultUtil;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.space.SpaceAddRequest;
import com.ccdd.picturetool.model.request.space.SpaceEditRequest;
import com.ccdd.picturetool.model.request.space.SpaceQueryRequest;
import com.ccdd.picturetool.model.request.space.SpaceUpdateRequest;
import com.ccdd.picturetool.model.response.SpaceResponse;
import com.ccdd.picturetool.service.SpaceService;
import com.ccdd.picturetool.service.UserService;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 空间接口
 *
 * @author He_Fng
 */
@RequestMapping("/space")
@RestController("/space")
@Slf4j
public class SpaceController {

    @Resource
    private SpaceService spaceService;

    @Resource
    private UserService userService;

    /**
     * 新增空间
     *
     * @param spaceAddRequest 新增空间请求
     * @return
     */
    @PostMapping("/add")
    @ApiOperation("新增空间")
    public BaseResult<Long> addSpace(SpaceAddRequest spaceAddRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(spaceAddRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Space space = new Space();
        BeanUtil.copyProperties(spaceAddRequest, space);
        User loginUser = userService.getLoginUser(request);
        return ResultUtil.ok(spaceService.addSpace(space, loginUser));
    }

    /**
     * 删除空间
     *
     * @param deleteRequest
     * @return
     */
    @DeleteMapping("/delete")
    @ApiOperation("删除空间")
    public BaseResult<Boolean> deleteSpace(DeleteRequest deleteRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(deleteRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long spaceId = deleteRequest.getId();
        ThrowUtil.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 判断空间是否存在
        Space space = spaceService.lambdaQuery().eq(Space::getId, spaceId).one();
        ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在");
        // 校验权限 用户仅允许删除自己的空间或管理员删除
        User loginUser = userService.getLoginUser(request);
        if (userService.isNotAdmin(loginUser)) {
            ThrowUtil.throwIf(!space.getUserId().equals(loginUser.getId()), ErrorCode.NO_AUTH, "无权限删除该空间");
        }
        // 删除空间
        boolean success = spaceService.removeById(spaceId);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "空间删除失败");
        // todo 删除空间关联文件
        return ResultUtil.ok(true);
    }

    /**
     * 管理员更新空间
     *
     * @param spaceUpdateRequest 空间更新请求
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/admin/update")
    @ApiOperation("更新空间")
    public BaseResult<Boolean> updateSpace(SpaceUpdateRequest spaceUpdateRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(spaceUpdateRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        Long spaceId = spaceUpdateRequest.getId();
        ThrowUtil.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 判断空间是否存在
        Space space = spaceService.lambdaQuery().eq(Space::getId, spaceId).one();
        ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在");
        // 更新空间信息
        BeanUtil.copyProperties(spaceUpdateRequest, space);
        spaceService.updateSpace(space);
        return ResultUtil.ok(true);
    }

    /**
     * 管理员分页查询空间
     *
     * @param
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @GetMapping("/admin/queryPage")
    @ApiOperation("分页查询空间")
    public BaseResult<Page<Space>> querySpacePage(SpaceQueryRequest spacePageQueryRequest) {
        // 参数校验
        ThrowUtil.throwIf(spacePageQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        int pageNum = spacePageQueryRequest.getPageNum();
        int pageSize = spacePageQueryRequest.getPageSize();
        ThrowUtil.throwIf(pageNum <= 0 || pageSize <= 0, ErrorCode.PARAMS_ERROR, "分页参数不合法");
        Long id = spacePageQueryRequest.getId();
        ThrowUtil.throwIf(id != null && id <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 拼接查询条件
        Page<Space> spacePage = new Page<>(pageNum, pageSize);
        Page<Space> page = spaceService.page(spacePage, spaceService.getQueryWrapper(spacePageQueryRequest));
        return ResultUtil.ok(page);
    }

    /**
     * 管理员查询单个空间
     *
     * @param
     * @return
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @GetMapping("/admin/query")
    @ApiOperation("查询单个空间")
    public BaseResult<Space> queryOneSpace(Long spaceId) {
        // 参数校验
        ThrowUtil.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 查询
        Space space = spaceService.getById(spaceId);
        ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不存在");
        return ResultUtil.ok(space);
    }

    /**
     * 根据id获取空间（脱敏）
     *
     * @param
     * @return
     */
    @GetMapping("/query")
    @ApiOperation("根据id获取空间（脱敏）")
    public BaseResult<SpaceResponse> querySpaceResponse(Long spaceId, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        SpaceResponse spaceResponse = spaceService.querySpaceResponse(spaceId, request);
        return ResultUtil.ok(spaceResponse);
    }

    /**
     * 编辑空间
     *
     * @param
     * @return
     */
    @GetMapping("/edit")
    @ApiOperation("编辑空间")
    public BaseResult<Boolean> editSpace(SpaceEditRequest spaceEditRequest, HttpServletRequest request) {
        // 参数校验
        ThrowUtil.throwIf(spaceEditRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        ThrowUtil.throwIf(spaceEditRequest.getId() == null || spaceEditRequest.getId() <= 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        // 更新空间信息
        Space space = new Space();
        BeanUtil.copyProperties(spaceEditRequest, space);
        spaceService.editSpace(space, loginUser);
        return ResultUtil.ok(true);
    }
}
