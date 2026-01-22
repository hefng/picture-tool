package com.ccdd.picturetool.websocket.disruptor;

import cn.hutool.core.thread.ThreadFactoryBuilder;
import com.ccdd.picturetool.websocket.disruptor.model.PictureEditEvent;
import com.lmax.disruptor.dsl.Disruptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.annotation.Resource;

/**
 * Disruptor 配置类
 *
 * @author He_Fng
 */
@Configuration
public class DisruptorConfiguration {

    @Resource
    private PictureEditEventWorkHandler pictureEditEventWorkHandler;

    @Bean("pictureEditEventDisruptor")
    public Disruptor<PictureEditEvent> pictureEditEventDisruptor() {
        // 配置 Disruptor 实例
        Disruptor<PictureEditEvent> disruptor = new Disruptor<>(
                PictureEditEvent::new,
                1024,
                ThreadFactoryBuilder.create()
                        .setNamePrefix("picture-edit-disruptor")
                        .build()
        );

        // 配置消费者（WorkHandler）
        disruptor.handleEventsWithWorkerPool(pictureEditEventWorkHandler);
        // 启动 Disruptor
        disruptor.start();
        return disruptor;
    }

}
