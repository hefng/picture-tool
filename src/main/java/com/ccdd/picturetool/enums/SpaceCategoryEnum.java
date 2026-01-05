package com.ccdd.picturetool.enums;

import lombok.Getter;

/**
 * 空间分类枚举
 *
 * @author He_Fng
 */
@Getter
public enum SpaceCategoryEnum {

    PRIVATE(0, "私人空间"),
    TEAM(1, "团队空间");

    private final int type;
    private final String description;

    SpaceCategoryEnum(int type, String description) {
        this.type = type;
        this.description = description;
    }

    public static SpaceCategoryEnum getByType(Integer type) {
        if (type == null) {
            return null;
        }
        for (SpaceCategoryEnum spaceTypeEnum : values()) {
            if (spaceTypeEnum.getType() == type) {
                return spaceTypeEnum;
            }
        }
        return null;
    }
}
