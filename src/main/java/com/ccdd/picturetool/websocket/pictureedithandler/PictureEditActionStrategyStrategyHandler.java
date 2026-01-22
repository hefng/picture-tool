package com.ccdd.picturetool.websocket.pictureedithandler;

import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.websocket.PictureEditWebSocketHandler;
import com.ccdd.picturetool.websocket.model.PictureEditActionEnum;
import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import com.ccdd.picturetool.websocket.model.PictureEditMessageResponse;
import com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.WebSocketSession;

import javax.annotation.Resource;

/**
 * 图片协同编辑操作处理器
 *
 * @author He_Fng
 */
@Slf4j
public class PictureEditActionStrategyStrategyHandler implements PictureEditStrategyHandler {

    @Resource
    private PictureEditWebSocketHandler pictureEditWebSocketHandler;

    @Override
    public void handle(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        // 检查是否是正在编辑该图片的用户
        if (pictureEditWebSocketHandler.pictureEditingUserMap.get(pictureId) != null &&
                pictureEditWebSocketHandler.pictureEditingUserMap.get(pictureId).equals(user.getId())) {
            // 是正在编辑的用户，广播其编辑操作
            String editAction = pictureEditMessageRequest.getEditAction();
            PictureEditActionEnum enumByValue = PictureEditActionEnum.getEnumByValue(editAction);
            if (enumByValue == null) {
                log.warn("Unknown edit action: {}", editAction);
                return;
            }
            PictureEditMessageResponse editActionMessage = new PictureEditMessageResponse();
            editActionMessage.setType(PictureEditMessageTypeEnum.EDIT_ACTION.getValue());
            editActionMessage.setMessage("用户" + user.getUsername() + "进行了" + enumByValue.getText() +"操作");
            editActionMessage.setUserResponse(User.userToVo(user));
            editActionMessage.setEditAction(editAction);
            try {
                // 广播编辑操作消息，排除发送该消息的会话，避免重复接收
                pictureEditWebSocketHandler.broadcastMessage(pictureId, editActionMessage, session);
            } catch (JsonProcessingException e) {
                log.error("Error broadcasting edit action message for picture {}", pictureId, e);
            }
        }
    }

    @Override
    public PictureEditMessageTypeEnum getType() {
        return PictureEditMessageTypeEnum.EDIT_ACTION;
    }
}
