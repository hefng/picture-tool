package com.ccdd.picturetool.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 空间表
 *
 * @author He_Fng
 * @TableName space
 */
@TableName(value = "space")
@Data
public class Space implements Serializable {
    /**
     * 空间ID
     */
    @TableId(type = IdType.ASSIGN_ID)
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
     * 空间总图片数量
     */
    private Integer totalCount;

    /**
     * 已使用大小，单位：字节
     */
    private Long usedSize;

    /**
     * 已使用图片数量
     */
    private Integer usedCount;

    /**
     * 空间类型 0-普通 1-高级 2-旗舰
     */
    private Integer spaceType;

    /**
     * 空间分类 0-个人 1-团队
     */
    private Integer spaceCategory;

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
     * 逻辑删除 0-未删除 1-已删除
     */
    @TableLogic
    private Integer deleted;

    private static final long serialVersionUID = 1L;
}