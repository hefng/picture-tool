package com.ccdd.picturetool.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.space.SpaceQueryRequest;
import com.ccdd.picturetool.model.response.SpaceResponse;

import javax.servlet.http.HttpServletRequest;

/**
 * @author He_Fng
 * @description 针对表【space(空间表)】的数据库操作Service
 * @createDate 2025-12-09 22:13:05
 */
public interface SpaceService extends IService<Space> {

    /**
     * 校验空间参数
     *
     * @param space 空间
     * @param add   是否为添加空间
     */
    void validSpace(Space space, boolean add);

    /**
     * 填充空间默认字段
     *
     * @param space
     */
    void fillSpace(Space space);

    /**
     * 拼接查询条件
     *
     * @param spaceQueryRequest 空间分页查询请求
     * @return
     */
    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    /**
     * 获取脱敏后的空间响应
     *
     * @param space 空间
     * @return
     */
    SpaceResponse getSpaceResponse(Space space);

    /**
     * 根据空间id获取脱敏后的空间响应
     *
     * @param spaceId 空间id
     * @return
     */
    SpaceResponse querySpaceResponse(Long spaceId, HttpServletRequest request);

    /**
     * 更新空间
     *
     * @param space 空间
     */
    void updateSpace(Space space);

    /**
     * 编辑空间
     *
     * @param space
     */
    void editSpace(Space space, User loginUser);

    /**
     * 新增空间
     *
     * @param space     空间
     * @param loginUser 当前登录用户
     * @return
     */
    Long addSpace(Space space, User loginUser);
}
