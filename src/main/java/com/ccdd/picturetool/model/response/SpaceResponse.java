package com.ccdd.picturetool.model.response;

import cn.hutool.core.bean.BeanUtil;
import com.ccdd.picturetool.model.entity.Space;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 空间响应类
 *
 * @author He_Fng
 */
@Data
public class SpaceResponse implements Serializable {
    /**
     * 空间ID
     */
    private Long id;

    /**
     * 创建用户ID
     */
    private Long userId;

    /**
     * 空间名称
     */
    private String spaceName;

    /**
     * 空间总大小，单位：字节
     */
    private Long totalSize;

    /**
     * 空间总空间数量
     */
    private Integer totalCount;

    /**
     * 已使用大小，单位：字节
     */
    private Long usedSize;

    /**
     * 已使用空间数量
     */
    private Integer usedCount;

    /**
     * 空间类型 0-普通 1-高级 2-旗舰
     */
    private Integer spaceType;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 最后编辑时间
     */
    private Date editTime;

    /**
     * 用户信息响应类
     */
    private UserResponse user;

    /**
     * 空间类转空间响应类
     */
    public static SpaceResponse objToVO(Space space) {
        if (space == null) {
            return null;
        }
        SpaceResponse spaceResponse = new SpaceResponse();
        BeanUtil.copyProperties(space, spaceResponse);
        return spaceResponse;
    }

    /**
     * 空间响应类转空间类
     */
    public static Space voToObj(SpaceResponse spaceResponse) {
        if (spaceResponse == null) {
            return null;
        }
        Space space = new Space();
        BeanUtil.copyProperties(spaceResponse, space);
        return space;
    }

    private static final long serialVersionUID = 1L;
}