package com.ccdd.picturetool.websocket.pictureedithandler;

import com.ccdd.picturetool.websocket.model.PictureEditMessageTypeEnum;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;


/**
 * 策略工厂，负责创建和缓存策略实例
 * @author He_Fng
 */
@Component
public class PictureEditStrategyFactory {
    // 缓存策略实例，避免重复创建
    private static final Map<PictureEditMessageTypeEnum, PictureEditStrategyHandler> STRATEGY_MAP = new HashMap<>();

    // 静态初始化，加载所有策略
    static {
        STRATEGY_MAP.put(PictureEditMessageTypeEnum.ENTER_EDIT, new PictureEditEnterEditStrategyStrategyHandler());
        STRATEGY_MAP.put(PictureEditMessageTypeEnum.LEAVE_EDIT, new PictureEditLeaveEditStrategyHandler());
        STRATEGY_MAP.put(PictureEditMessageTypeEnum.EDIT_ACTION, new PictureEditActionStrategyStrategyHandler());
    }

    // 根据消息类型获取策略
    public PictureEditStrategyHandler getStrategy(PictureEditMessageTypeEnum typeEnum, String type) {
        // 先从缓存中获取对应策略
        PictureEditStrategyHandler strategy = STRATEGY_MAP.get(typeEnum);
        // 如果没有匹配的策略，返回默认策略
        if (strategy == null) {
            return new DefaultPictureEditStrategyStrategyHandler();
        }
        return strategy;
    }
}