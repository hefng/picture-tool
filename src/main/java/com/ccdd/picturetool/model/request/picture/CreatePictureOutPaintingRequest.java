package com.ccdd.picturetool.model.request.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建扩图请求
 * @author He_Fng
 */
@Data
public class CreatePictureOutPaintingRequest implements Serializable {

    /**
     * 图片id
     */
    private Long pictureId;

    private static final long serialVersionUID = 1L;

}
