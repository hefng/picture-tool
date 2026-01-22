package com.ccdd.picturetool.websocket;


import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import javax.annotation.Resource;

/**
 * websocket 配置类
 *
 * @author He_Fng
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Resource
    private PictureEditWebSocketHandler pictureEditWebSocketHandler;

    @Resource
    PictureEditHandShakeInterceptor pictureEditHandShakeInterceptor;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(pictureEditWebSocketHandler, "/ws/picture/edit")
                .addInterceptors(pictureEditHandShakeInterceptor)
                .setAllowedOrigins("*");
    }
}
