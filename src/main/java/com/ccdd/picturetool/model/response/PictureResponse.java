package com.ccdd.picturetool.model.response;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ccdd.picturetool.model.entity.Picture;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 图片响应类
 *
 * @TableName picture
 */
@Data
public class PictureResponse implements Serializable {
    /**
     * 图片id
     */
    private Long id;

    /**
     * 上传用户id
     */
    private Long userId;

    /**
     * 图片url
     */
    private String pictureUrl;

    /**
     * 图片名称
     */
    private String pictureName;

    /**
     * 图片类型
     */
    private String pictureType;

    /**
     * 图片标签
     */
    private List<String> tags;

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
    private String pictureScale;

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
     * 创建用户信息
     */
    private UserResponse userResponse;

    /**
     * 图片类转图片响应类
     */
    public static PictureResponse objToVO(Picture picture) {
        if (picture == null) {
            return null;
        }
        PictureResponse pictureResponse = new PictureResponse();
        BeanUtil.copyProperties(picture, pictureResponse);
        // 处理tags字段
        List<String> tags = JSONUtil.parseArray(picture.getTags()).toList(String.class);
        pictureResponse.setTags(tags);
        return pictureResponse;
    }

    /**
     * 图片响应类转图片类
     */
    public static Picture voToObj(PictureResponse pictureResponse) {
        if (pictureResponse == null) {
            return null;
        }
        Picture picture = new Picture();
        BeanUtil.copyProperties(pictureResponse, picture);
        // 处理tags字段
        String tagsJson = JSONUtil.toJsonStr(pictureResponse.getTags());
        picture.setTags(tagsJson);
        return picture;
    }

    private static final long serialVersionUID = 1L;
}