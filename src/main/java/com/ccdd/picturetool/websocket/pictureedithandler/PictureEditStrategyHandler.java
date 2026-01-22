package com.ccdd.picturetool.websocket.pictureedithandler;

import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum;
import org.springframework.web.socket.WebSocketSession;

/**
 * 图片协同编辑处理器接口
 *
 * @author He_Fng
 */
public interface PictureEditStrategyHandler {

    // 核心处理方法，参数与原handler保持一致
    void handle(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest);

    // 获取当前策略对应的消息类型（用于工厂匹配）
    PictureEditMessageTypeEnum getType();

}
