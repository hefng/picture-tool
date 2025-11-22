package com.ccdd.picturetool.enums;

import lombok.Getter;

/**
 * 图片审核状态枚举
 *
 * @author He_Fng
 */
@Getter
public enum PictureReviewStatusEnum {

    PENDING_REVIEW(0, "待审核"),
    ACCEPTED(1, "已通过"),
    REJECTED(2, "已拒绝");

    private final int status;
    private final String description;

    PictureReviewStatusEnum(int status, String description) {
        this.status = status;
        this.description = description;
    }

    public static PictureReviewStatusEnum getByStatus(Integer status) {
        if (status == null) {
            return null;
        }
        for (PictureReviewStatusEnum userRoleEnum : values()) {
            if (userRoleEnum.getStatus() == status) {
                return userRoleEnum;
            }
        }
        return null;
    }
}
