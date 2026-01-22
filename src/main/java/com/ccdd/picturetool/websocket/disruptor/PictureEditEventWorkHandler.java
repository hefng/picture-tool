package com.ccdd.picturetool.websocket.disruptor;

import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.websocket.disruptor.model.PictureEditEvent;
import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum;
import com.ccdd.picturetool.websocket.pictureedithandler.PictureEditStrategyFactory;
import com.ccdd.picturetool.websocket.pictureedithandler.PictureEditStrategyHandler;
import com.lmax.disruptor.WorkHandler;
import org.springframework.web.socket.WebSocketSession;

import javax.annotation.Resource;

/**
 * 图片协同编辑事件处理器（消费者）
 *
 * @author He_Fng
 */
public class PictureEditEventWorkHandler implements WorkHandler<PictureEditEvent> {

    @Resource
    private PictureEditStrategyFactory pictureEditStrategyFactory;

    @Override
    public void onEvent(PictureEditEvent pictureEditEvent) throws Exception {
        PictureEditMessageRequest pictureEditMessageRequest = pictureEditEvent.getPictureEditMessageRequest();
        WebSocketSession session = pictureEditEvent.getSession();
        String type = pictureEditMessageRequest.getType();
        PictureEditMessageTypeEnum pictureEditMessageTypeEnum = PictureEditMessageTypeEnum.valueOf(type);
        Long pictureId = (Long) session.getAttributes().get("pictureId");
        User user = (User) session.getAttributes().get("user");
        PictureEditStrategyHandler handler = pictureEditStrategyFactory.getStrategy(pictureEditMessageTypeEnum, type);
        handler.handle(pictureId, user, session, pictureEditMessageRequest);
    }
}
