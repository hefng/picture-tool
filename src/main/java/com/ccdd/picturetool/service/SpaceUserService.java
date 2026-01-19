package com.ccdd.picturetool.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ccdd.picturetool.model.entity.SpaceUser;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.spaceuser.SpaceUserQueryRequest;
import com.ccdd.picturetool.model.response.SpaceUserResponse;

import java.util.List;

/**
 * @author 20906
 * @description 针对表【space_user(空间成员关联表)】的数据库操作Service
 * @createDate 2026-01-01 13:46:03
 */
public interface SpaceUserService extends IService<SpaceUser> {

    /**
     * 新增空间用户
     *
     * @param spaceUser 空间用户
     * @param loginUser 登录用户
     * @return 空间用户id
     */
    Long addSpaceUser(SpaceUser spaceUser, User loginUser);

    /**
     * 拼接查询条件
     *
     * @param spaceUserQueryRequest 空间分页查询请求
     * @return
     */
    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);

    /**
     * 获取脱敏后的空间用户响应列表
     *
     * @param spaceUserList 空间成员响应列表
     * @return
     */
    List<SpaceUserResponse> getSpaceUserResponseList(List<SpaceUser> spaceUserList);

    /**
     * 获取脱敏后的空间用户响应
     *
     * @param spaceUser 空间
     * @return
     */
    SpaceUserResponse getSpaceUserResponse(SpaceUser spaceUser);

    /**
     * 检查用户是否有权限
     * @param permission 需要的权限
     */
    void checkPermission(String request, String permission);
}
