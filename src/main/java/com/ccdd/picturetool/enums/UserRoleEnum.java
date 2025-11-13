package com.ccdd.picturetool.enums;

import lombok.Getter;

@Getter
public enum UserRoleEnum {

    DEFAULT_USER(0, "默认用户"),
    ADMIN_USER(1, "管理员用户");

    private final int role;
    private final String description;

    UserRoleEnum(int role, String description) {
        this.role = role;
        this.description = description;
    }

    public static UserRoleEnum getByRole(Integer role) {
        if (role == null) {
            return null;
        }
        for (UserRoleEnum userRoleEnum : values()) {
            if (userRoleEnum.getRole() == role) {
                return userRoleEnum;
            }
        }
        return null;
    }
}
