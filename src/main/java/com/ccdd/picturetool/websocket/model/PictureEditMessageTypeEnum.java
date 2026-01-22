package com.ccdd.picturetool.websocket.model;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;

/**
 * 图片协同编辑消息类型枚举
 * 消息类型 (ENTER_EDIT: 进入编辑, LEAVE_EDIT: 离开编辑, EDIT_ACTION: 编辑操作, INFO: 提示信息, ERROR: 错误信息)
 *
 *
 * @author He_Fng
 */
@Getter
public enum PictureEditMessageTypeEnum {

    ENTER_EDIT("ENTER_EDIT", "进入编辑"),
    LEAVE_EDIT("LEAVE_EDIT", "离开编辑"),
    EDIT_ACTION("EDIT_ACTION", "编辑操作"),
    INFO("INFO", "提示信息"),
    ERROR("ERROR", "错误信息");

    private final String value;
    private final String text;

    PictureEditMessageTypeEnum(String value, String text) {
        this.value = value;
        this.text = text;
    }

    /**
     * 根据 value 获取枚举
     *
     * @param value 角色值
     * @return 枚举对象
     */
    public static PictureEditMessageTypeEnum getEnumByValue(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        for (PictureEditMessageTypeEnum item : PictureEditMessageTypeEnum.values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }
}
