package com.ccdd.picturetool.websocket.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片协同编辑消息请求
 *
 * @author He_Fng
 */
@Data
public class PictureEditMessageRequest implements Serializable {

    /**
     * 消息类型 (ENTER_EDIT: 进入编辑, LEAVE_EDIT: 离开编辑, EDIT_ACTION: 编辑操作)
     */
    private String type;

    /**
     * 编辑操作（放大、缩小、旋转、裁剪等）
     */
    private String editAction;

    private static final long serialVersionUID = 1L;
}
