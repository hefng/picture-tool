package com.ccdd.picturetool.websocket.pictureedithandler;

import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.websocket.PictureEditWebSocketHandler;
import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import com.ccdd.picturetool.websocket.model.PictureEditMessageResponse;
import com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.WebSocketSession;

import javax.annotation.Resource;

/**
 * 未知消息类型处理器
 *
 * @author He_Fng
 */
@Slf4j
public class DefaultPictureEditStrategyStrategyHandler implements PictureEditStrategyHandler {

    @Resource
    private PictureEditWebSocketHandler pictureEditWebSocketHandler;

    @Override
    public void handle(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        String type = pictureEditMessageRequest.getType();
        // 原 default 分支的错误处理逻辑
        log.warn("Unknown message type: {}", type);
        PictureEditMessageResponse errorMessage = new PictureEditMessageResponse();
        errorMessage.setType(PictureEditMessageTypeEnum.ERROR.getValue());
        errorMessage.setMessage("未知的消息类型: " + type);
        try {
            pictureEditWebSocketHandler.broadcastMessage(pictureId, errorMessage);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public PictureEditMessageTypeEnum getType() {
        // 默认策略无对应类型，返回 null 即可
        return null;
    }
}
