package com.ccdd.picturetool.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 图片表
 * @author He_Fng
 * @TableName picture
 */
@TableName(value = "picture")
@Data
public class Picture implements Serializable {
    /**
     * 图片id
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 上传用户id
     */
    private Long userId;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 图片url
     */
    private String pictureUrl;

    /**
     * 缩略图url
     */
    private String thumbnailUrl;

    /**
     * 图片名称
     */
    private String pictureName;

    /**
     * 图片类型
     */
    private String pictureType;

    /**
     * 图片标签，多个标签用逗号分隔
     */
    private String tags;

    /**
     * 图片描述
     */
    private String pictureDesc;

    /**
     * 图片大小，单位：字节
     */
    private Long pictureSize;

    /**
     * 图片宽度，单位：像素
     */
    private Integer pictureWidth;

    /**
     * 图片高度，单位：像素
     */
    private Integer pictureHeight;

    /**
     * 图片宽高比
     */
    private Double pictureScale;

    /**
     * 图片格式
     */
    private String pictureFormat;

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
     * 图片审核状态 0-未审核 1-审核通过 2-审核不通过
     */
    private Integer reviewStatus;

    /**
     * 审核不通过原因
     */
    private String reviewMessage;

    /**
     * 审核时间
     */
    private Date reviewTime;

    /**
     * 审核人ID
     */
    private Long reviewerId;

    /**
     * 逻辑删除 0-未删除 1-已删除
     */
    private Integer deleted;

    /**
     * 图片主色调
     */
    private String pictureColor;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}