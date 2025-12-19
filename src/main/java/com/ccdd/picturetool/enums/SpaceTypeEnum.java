package com.ccdd.picturetool.enums;

import lombok.Getter;

/**
 * 空间类型枚举
 *
 * @author He_Fng
 */
@Getter
public enum SpaceTypeEnum {

    NORMAL(0, "普通", 100, 100L * 1024L * 1024L),
    ADVANCED(1, "高级", 1000, 1000L * 1024L * 1024L),
    FLAGSHIP(2, "旗舰", 10000, 10000L * 1024L * 1024L);

    private final int type;
    private final String description;
    private final Integer totalCount;
    private final Long totalSize;

    SpaceTypeEnum(int type, String description, Integer totalCount, Long totalSize) {
        this.type = type;
        this.description = description;
        this.totalCount = totalCount;
        this.totalSize = totalSize;
    }

    public static SpaceTypeEnum getByType(Integer type) {
        if (type == null) {
            return null;
        }
        for (SpaceTypeEnum spaceTypeEnum : values()) {
            if (spaceTypeEnum.getType() == type) {
                return spaceTypeEnum;
            }
        }
        return null;
    }
}
