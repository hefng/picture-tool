package com.ccdd.picturetool.websocket.disruptor.model;

import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import lombok.Data;
import org.springframework.web.socket.WebSocketSession;

import java.io.Serializable;

/**
 * 图片协同编辑事件请求
 *
 * @author He_Fng
 */
@Data
public class PictureEditEvent implements Serializable {

    /**
     * 图片协同编辑消息请求
     */
    private PictureEditMessageRequest pictureEditMessageRequest;

    /**
     * 当前用户会话
     */
    private WebSocketSession session;

    private static final long serialVersionUID = 1L;

}
