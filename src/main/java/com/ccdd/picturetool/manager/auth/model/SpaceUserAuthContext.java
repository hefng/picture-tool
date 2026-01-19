package com.ccdd.picturetool.manager.auth.model;

import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.SpaceUser;
import lombok.Data;

import java.io.Serializable;

/**
 * 空间用户权限认证上下文
 * @author He_Fng
 */
@Data
public class SpaceUserAuthContext implements Serializable {

    /**
     * 用于接收不同模块的id
     */
    private Long id;

    /**
     * 图片id
     */
    private Long pictureId;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 空间用户id
     */
    private Long spaceUserId;

    /**
     * 图片
     */
    private Picture picture;

    /**
     * 空间
     */
    private Space space;

    /**
     * 空间用户
     */
    private SpaceUser spaceUser;

    private static final long serialVersionUID = 1L;

}
