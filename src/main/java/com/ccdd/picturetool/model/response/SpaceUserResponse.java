package com.ccdd.picturetool.model.response;

import cn.hutool.core.bean.BeanUtil;
import com.ccdd.picturetool.model.entity.SpaceUser;
import lombok.Data;

import java.io.Serializable;

/**
 * 空间成员响应
 *
 * @author He_Fng
 */
@Data
public class SpaceUserResponse implements Serializable {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 空间ID
     */
    private Long spaceId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 成员角色: viewer/editor/admin
     */
    private String userRole;

    /**
     * 空间响应
     */
    private SpaceResponse spaceResponse;

    /**
     * 用户响应
     */
    private UserResponse userResponse;

    private static final long serialVersionUID = 1L;

    public static SpaceUser voToObj(SpaceUserResponse spaceUserResponse) {
        if (spaceUserResponse == null) {
            return null;
        }
        SpaceUser spaceUser = new SpaceUser();
        BeanUtil.copyProperties(spaceUserResponse, spaceUser);
        return spaceUser;
    }

    public static SpaceUserResponse objToVo(SpaceUser spaceUser) {
        if (spaceUser == null) {
            return null;
        }
        SpaceUserResponse spaceUserResponse = new SpaceUserResponse();
        BeanUtil.copyProperties(spaceUser, spaceUserResponse);
        return spaceUserResponse;
    }

}
