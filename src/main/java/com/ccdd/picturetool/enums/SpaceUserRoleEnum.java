package com.ccdd.picturetool.enums;

import cn.hutool.core.util.StrUtil;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 空间成员角色枚举
 *
 * @author He_Fng
 */
@Getter
public enum SpaceUserRoleEnum {

    VIEWER("viewer", "浏览者"),
    EDITOR("editor", "编辑者"),
    ADMIN("admin", "管理员");

    private final String value;
    private final String text;

    SpaceUserRoleEnum(String value, String text) {
        this.value = value;
        this.text = text;
    }

    /**
     * 根据 value 获取枚举
     *
     * @param value 角色值
     * @return 枚举对象
     */
    public static SpaceUserRoleEnum getEnumByValue(String value) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        for (SpaceUserRoleEnum item : SpaceUserRoleEnum.values()) {
            if (item.value.equals(value)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 获取值列表 (用于校验)
     */
    public static List<String> getValues() {
        return Arrays.stream(values()).map(item -> item.value).collect(Collectors.toList());
    }
}