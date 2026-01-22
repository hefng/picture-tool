package com.ccdd.picturetool.websocket.pictureedithandler;

import cn.hutool.json.JSONUtil;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.websocket.PictureEditWebSocketHandler;
import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import com.ccdd.picturetool.websocket.model.PictureEditMessageResponse;
import com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import javax.annotation.Resource;

/**
 * 图片协同编辑进入编辑处理器
 *
 * @author He_Fng
 */
@Slf4j
public class PictureEditEnterEditStrategyStrategyHandler implements PictureEditStrategyHandler {

    @Resource
    private PictureEditWebSocketHandler pictureEditWebSocketHandler;

    @Override
    public void handle(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        // 检查是否有人正在编辑该图片
        if (!pictureEditWebSocketHandler.pictureEditingUserMap.containsKey(pictureId)) {
            // 没有人编辑，允许该用户编辑
            pictureEditWebSocketHandler.pictureEditingUserMap.put(pictureId, user.getId());
            log.info("User {} started editing picture {}", user.getUsername(), pictureId);
            // 向所有用户广播该用户开始编辑
            PictureEditMessageResponse startEditMessage = new PictureEditMessageResponse();
            startEditMessage.setType(PictureEditMessageTypeEnum.ENTER_EDIT.getValue());
            startEditMessage.setMessage("用户" + user.getUsername() + "开始了编辑");
            startEditMessage.setUserResponse(User.userToVo(user));
            try {
                pictureEditWebSocketHandler.broadcastMessage(pictureId, startEditMessage, null);
            } catch (JsonProcessingException e) {
                log.error("Error broadcasting start edit message for picture {}", pictureId, e);
            }
        } else {
            // 已经有人在编辑，拒绝该用户的编辑请求
            log.info("User {} attempted to edit picture {} but it is already being edited", user.getUsername(), pictureId);
            PictureEditMessageResponse rejectMessage = new PictureEditMessageResponse();
            rejectMessage.setType(PictureEditMessageTypeEnum.ERROR.getValue());
            rejectMessage.setMessage("图片正在被其他用户编辑，无法进入编辑状态");
            try {
                session.sendMessage(new TextMessage(JSONUtil.toJsonStr(rejectMessage)));
            } catch (Exception e) {
                log.error("Error sending reject edit message to user {} for picture {}", user.getUsername(), pictureId, e);
            }
        }
    }

    @Override
    public com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum getType() {
        return PictureEditMessageTypeEnum.ENTER_EDIT;
    }
}
