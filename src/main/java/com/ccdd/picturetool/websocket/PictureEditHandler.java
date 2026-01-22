package com.ccdd.picturetool.websocket;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.websocket.model.PictureEditActionEnum;
import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import com.ccdd.picturetool.websocket.model.PictureEditMessageResponse;
import com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图片协同编辑处理器
 *
 * @author He_Fng
 */
@Component
@Slf4j
public class PictureEditHandler extends TextWebSocketHandler {

    // 记录正在编辑图片的用户 (pictureId -> userId)
    private final Map<Long, Long> pictureEditingUserMap = new ConcurrentHashMap<>();

    // 记录进入图片编辑的会话 (pictureId -> 用户的WebSocketSession)
    private final Map<Long, Set<WebSocketSession>> pictureSessionsMap = new ConcurrentHashMap<>();

    /**
     * 连接建立后调用
     * @param session
     * @throws Exception
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        // 将用户session添加到对应图片的会话集合中
        User user = (User) session.getAttributes().get("user");
        Long pictureId = (Long) session.getAttributes().get("pictureId");
        pictureSessionsMap.putIfAbsent(pictureId, ConcurrentHashMap.newKeySet());
        pictureSessionsMap.get(pictureId).add(session);
        log.info("User {} connected to edit picture {}", user.getUsername(), pictureId);
        // 向所有用户广播该用户进入编辑
        PictureEditMessageResponse enterMessage = new PictureEditMessageResponse();
        enterMessage.setType(PictureEditMessageTypeEnum.INFO.getValue());
        enterMessage.setMessage("用户" + user.getUsername() + "进入了编辑");
        enterMessage.setUserResponse(User.userToVo(user));
        broadcastMessage(pictureId, enterMessage, null);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        PictureEditMessageRequest pictureEditMessageRequest = JSONUtil.toBean(message.getPayload(), PictureEditMessageRequest.class);
        String type = pictureEditMessageRequest.getType();
        PictureEditMessageTypeEnum pictureEditMessageTypeEnum = PictureEditMessageTypeEnum.valueOf(type);

        Long pictureId = (Long) session.getAttributes().get("pictureId");
        User user = (User) session.getAttributes().get("user");
        switch (pictureEditMessageTypeEnum) {
            case ENTER_EDIT:
                pictureEditEnterEditHandler(pictureId, user, session, pictureEditMessageRequest);
                break;
            case LEAVE_EDIT:
                pictureEditLeaveEditHandler(pictureId, user, session, pictureEditMessageRequest);
                break;
            case EDIT_ACTION:
                pictureEditActionHandler(pictureId, user, session, pictureEditMessageRequest);
                break;
            default:
                log.warn("Unknown message type: {}", type);
                // 向所有用户广播错误消息
                PictureEditMessageResponse errorMessage = new PictureEditMessageResponse();
                errorMessage.setType(PictureEditMessageTypeEnum.ERROR.getValue());
                errorMessage.setMessage("未知的消息类型: " + type);
                broadcastMessage(pictureId, errorMessage, null);
                break;
        }
    }

    /**
     * 处理用户进入编辑的消息
     * @param pictureId
     * @param user
     * @param session
     * @param pictureEditMessageRequest
     */
    private void pictureEditEnterEditHandler(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        // 检查是否有人正在编辑该图片
        if (!pictureEditingUserMap.containsKey(pictureId)) {
            // 没有人编辑，允许该用户编辑
            pictureEditingUserMap.put(pictureId, user.getId());
            log.info("User {} started editing picture {}", user.getUsername(), pictureId);
            // 向所有用户广播该用户开始编辑
            PictureEditMessageResponse startEditMessage = new PictureEditMessageResponse();
            startEditMessage.setType(PictureEditMessageTypeEnum.ENTER_EDIT.getValue());
            startEditMessage.setMessage("用户" + user.getUsername() + "开始了编辑");
            startEditMessage.setUserResponse(User.userToVo(user));
            try {
                broadcastMessage(pictureId, startEditMessage, null);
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

    /**
     * 处理用户编辑操作的消息
     * @param pictureId
     * @param user
     * @param session
     * @param pictureEditMessageRequest
     */
    private void pictureEditActionHandler(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        // 检查是否是正在编辑该图片的用户
        if (pictureEditingUserMap.get(pictureId) != null && pictureEditingUserMap.get(pictureId).equals(user.getId())) {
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
                broadcastMessage(pictureId, editActionMessage, session);
            } catch (JsonProcessingException e) {
                log.error("Error broadcasting edit action message for picture {}", pictureId, e);
            }
        }
    }

    /**
     * 处理用户离开编辑的消息
     * @param pictureId
     * @param user
     * @param session
     * @param pictureEditMessageRequest
     */
    private void pictureEditLeaveEditHandler(Long pictureId, User user, WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        // 检查是否是正在编辑该图片的用户
        if (pictureEditingUserMap.get(pictureId) != null && pictureEditingUserMap.get(pictureId).equals(user.getId())) {
            // 是正在编辑的用户，允许其离开编辑
            pictureEditingUserMap.remove(pictureId);
            log.info("User {} stopped editing picture {}", user.getUsername(), pictureId);
            // 向所有用户广播该用户停止编辑
            PictureEditMessageResponse stopEditMessage = new PictureEditMessageResponse();
            stopEditMessage.setType(PictureEditMessageTypeEnum.LEAVE_EDIT.getValue());
            stopEditMessage.setMessage("用户" + user.getUsername() + "停止了编辑");
            stopEditMessage.setUserResponse(User.userToVo(user));
            try {
                broadcastMessage(pictureId, stopEditMessage, null);
            } catch (JsonProcessingException e) {
                log.error("Error broadcasting stop edit message for picture {}", pictureId, e);
            }
        }
        log.info("User {} attempted to leave editing picture {} but was not the editor", user.getUsername(), pictureId);
    }

    /**
     * 连接关闭后调用
     * @param session 当前会话
     * @param status 关闭状态
     * @throws Exception
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        // 将用户session从对应图片的会话集合中移除
        User user = (User) session.getAttributes().get("user");
        Long pictureId = (Long) session.getAttributes().get("pictureId");
        Set<WebSocketSession> sessions = pictureSessionsMap.get(pictureId);
        if (sessions != null) {
            sessions.remove(session);
            log.info("User {} disconnected from editing picture {}", user.getUsername(), pictureId);
            // 向所有用户广播该用户离开编辑
            PictureEditMessageResponse leaveMessage = new PictureEditMessageResponse();
            leaveMessage.setType(PictureEditMessageTypeEnum.INFO.getValue());
            leaveMessage.setMessage("用户" + user.getUsername() + "离开了编辑");
            leaveMessage.setUserResponse(User.userToVo(user));
            broadcastMessage(pictureId, leaveMessage, null);
        }
        if (CollUtil.isEmpty(sessions)) {
            pictureSessionsMap.remove(pictureId);
        }
    }

    /**
     * 广播消息给所有编辑该图片的用户，排除指定会话
     * @param pictureId 图片ID
     * @param pictureEditMessageResponse 要广播的消息
     * @param excludeSession 排除的会话
     * @throws JsonProcessingException
     */
    private void broadcastMessage(Long pictureId, PictureEditMessageResponse pictureEditMessageResponse, WebSocketSession excludeSession) throws JsonProcessingException {
        Set<WebSocketSession> sessions = pictureSessionsMap.get(pictureId);
        // 解决精度丢失问题
        ObjectMapper objectMapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, ToStringSerializer.instance);
        module.addSerializer(Long.TYPE, ToStringSerializer.instance);
        objectMapper.registerModule(module);
        String message = objectMapper.writeValueAsString(pictureEditMessageResponse);
        if (sessions != null) {
            for (WebSocketSession session : sessions) {
                try {
                    // 跳过关闭的会话
                    if (!session.isOpen()) {
                        continue;
                    }
                    // 排除指定会话
                    if (excludeSession != null) {
                        if (session.equals(excludeSession)) {
                            continue;
                        }
                    }
                    // 发送消息
                    session.sendMessage(new TextMessage(message));
                } catch (Exception e) {
                    log.error("Error broadcasting message to session: {}", session.getId(), e);
                }
            }
        }
    }

    /**
     * 广播消息给所有编辑该图片的用户
     * @param pictureId 图片ID
     * @param pictureEditMessageResponse 要广播的消息
     * @throws JsonProcessingException
     */
    private void broadcastMessage(Long pictureId, PictureEditMessageResponse pictureEditMessageResponse) throws JsonProcessingException {
        broadcastMessage(pictureId, pictureEditMessageResponse, null);
    }

}
