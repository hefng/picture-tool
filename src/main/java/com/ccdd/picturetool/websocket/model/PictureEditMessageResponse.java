package com.ccdd.picturetool.websocket.model;

import com.ccdd.picturetool.model.response.UserResponse;
import lombok.Data;

import java.io.Serializable;

/**
 * 图片协同编辑消息响应
 *
 * @author He_Fng
 */
@Data
public class PictureEditMessageResponse implements Serializable {

    /**
     * 消息类型 (ENTER_EDIT: 进入编辑, LEAVE_EDIT: 离开编辑, EDIT_ACTION: 编辑操作, INFO: 提示信息, ERROR: 错误信息)
     */
    private String type;

    /**
     * 消息内容
     */
    private String message;

    /**
     * 编辑操作（放大、缩小、旋转、裁剪等）
     */
    private String editAction;

    /**
     * 用户信息
     */
    private UserResponse userResponse;

    private static final long serialVersionUID = 1L;
}
