package com.ccdd.picturetool.model.request.picture;

import com.ccdd.picturetool.common.PageRequest;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 图片分页查询请求
 *
 * @author 20906
 * @description: 图片分页查询请求参数
 * @date 2025-11-15 21:30:00
 */
@Data
public class PicturePageQueryRequest extends PageRequest implements Serializable {
    /**
     * 图片id
     */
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
     * 空间id是否为空
     */
    private boolean spaceIdIsNull;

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
    private List<String> tags;

    /**
     * 图片描述
     */
    private String pictureDesc;

    /**
     * 图片宽度，单位：像素
     */
    private Integer pictureWidth;

    /**
     * 图片高度，单位：像素
     */
    private Integer pictureHeight;

    /**
     * 图片格式
     */
    private String pictureFormat;

    /**
     * 搜索词，同时搜索描述和图片名称
     */
    private String searchText;

    /**
     * 开始编辑时间
     */
    private Date beginEditTime;

    /**
     * 结束编辑时间
     */
    private Date endEditTime;

    private static final long serialVersionUID = 1L;
}
