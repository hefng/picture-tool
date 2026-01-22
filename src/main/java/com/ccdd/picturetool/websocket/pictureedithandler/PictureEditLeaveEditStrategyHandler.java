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
 * 图片协同编辑离开编辑处理器
 *
 * @author He_Fng
 */
@Slf4j
public class PictureEditLeaveEditStrategyHandler implements PictureEditStrategyHandler {

    @Resource
    private PictureEditWebSocketHandler pictureEditWebSocketHandler;

    @Override
    public void handle(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        // 检查是否是正在编辑该图片的用户
        if (pictureEditWebSocketHandler.pictureEditingUserMap.get(pictureId) != null &&
                pictureEditWebSocketHandler.pictureEditingUserMap.get(pictureId).equals(user.getId())) {
            // 是正在编辑的用户，允许其离开编辑
            pictureEditWebSocketHandler.pictureEditingUserMap.remove(pictureId);
            log.info("User {} stopped editing picture {}", user.getUsername(), pictureId);
            // 向所有用户广播该用户停止编辑
            PictureEditMessageResponse stopEditMessage = new PictureEditMessageResponse();
            stopEditMessage.setType(PictureEditMessageTypeEnum.LEAVE_EDIT.getValue());
            stopEditMessage.setMessage("用户" + user.getUsername() + "停止了编辑");
            stopEditMessage.setUserResponse(User.userToVo(user));
            try {
                pictureEditWebSocketHandler.broadcastMessage(pictureId, stopEditMessage, null);
            } catch (JsonProcessingException e) {
                log.error("Error broadcasting stop edit message for picture {}", pictureId, e);
            }
        }
        log.info("User {} attempted to leave editing picture {} but was not the editor", user.getUsername(), pictureId);
    }

    @Override
    public PictureEditMessageTypeEnum getType() {
        return PictureEditMessageTypeEnum.LEAVE_EDIT;
    }
}
