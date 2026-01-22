package com.ccdd.picturetool.websocket.disruptor;

import com.ccdd.picturetool.websocket.disruptor.model.PictureEditEvent;
import com.ccdd.picturetool.websocket.model.PictureEditMessageRequest;
import com.lmax.disruptor.RingBuffer;
import com.lmax.disruptor.dsl.Disruptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import javax.annotation.PreDestroy;
import javax.annotation.Resource;

/**
 * 图片协同编辑事件生产者
 *
 * @author He_Fng
 */
@Component
@Slf4j
public class PictureEditEventProducer {

    @Resource
    private Disruptor<PictureEditEvent> pictureEditEventDisruptor;

    /**
     * 发布图片编辑事件
     * @param session
     * @param pictureEditMessageRequest
     */
    public void publishEvent(WebSocketSession session, PictureEditMessageRequest pictureEditMessageRequest) {
        RingBuffer<PictureEditEvent> ringBuffer = pictureEditEventDisruptor.getRingBuffer();
        long next = ringBuffer.next();
        PictureEditEvent pictureEditEvent = ringBuffer.get(next);
        pictureEditEvent.setPictureEditMessageRequest(pictureEditMessageRequest);
        pictureEditEvent.setSession(session);
        // 发布事件
        log.info("Publishing PictureEditEvent: sessionId={}, messageType={}", session.getId(), pictureEditMessageRequest.getType());
        ringBuffer.publish(next);
    }

    @PreDestroy
    public void close() {
        log.info("Shutting down PictureEditEvent Disruptor");
        pictureEditEventDisruptor.shutdown();
    }

}
