package com.ccdd.picturetool.model.request.user;

import com.ccdd.picturetool.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

@EqualsAndHashCode(callSuper = true)
@Data
public class UserQueryPageRequest extends PageRequest implements Serializable {

    /**
     * 用户ID
     */
    private Long id;

    /**
     * 用户账号
     */
    private String userAccount;

    /**
     * 用户昵称
     */
    private String username;

    /**
     * 用户角色 0-普通用户 1-管理员
     */
    private Integer userRole;

    private static final long serialVersionUID = 1L;

}
