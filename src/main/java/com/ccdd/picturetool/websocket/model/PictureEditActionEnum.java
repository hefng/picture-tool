package com.ccdd.picturetool.websocket.model;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;

/**
 * 图片协同编辑动作枚举
 * (ROTATE_LEFT: 左旋, ROTATE_RIGHT: 右旋, ZOOM_IN: 放大, ZOOM_OUT: 缩小)
 *
 *
 * @author He_Fng
 */
@Getter
public enum PictureEditActionEnum {

    ROTATE_LEFT("ROTATE_LEFT", "左旋"),
    ROTATE_RIGHT("ROTATE_RIGHT", "右旋"),
    ZOOM_IN("ZOOM_IN", "放大"),
    ZOOM_OUT("ZOOM_OUT", "缩小");

    private final String value;
    private final String text;

    PictureEditActionEnum(String value, String text) {
        this.value = value;
        this.text = text;
    }

    /**
     * 根据 value 获取枚举
     *
     * @param value 角色值
     * @return 枚举对象
     */
    public static PictureEditActionEnum getEnumByValue(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        for (PictureEditActionEnum item : PictureEditActionEnum.values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
