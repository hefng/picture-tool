package com.ccdd.picturetool.manager.auth;

import cn.hutool.core.io.resource.ResourceUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.json.JSONUtil;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.manager.auth.model.SpaceUserAuthConfig;
import com.ccdd.picturetool.manager.auth.model.SpaceUserAuthContext;
import com.ccdd.picturetool.manager.auth.model.SpaceUserRole;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 空间用户权限管理器
 * @author He_Fng
 */
@Component
public class SpaceUserAuthManager {

    private static final SpaceUserAuthConfig SPACE_USER_AUTH_CONFIG;

    static {
        String json = ResourceUtil.readUtf8Str("biz/spaceUserAuthConfig.json");
        SPACE_USER_AUTH_CONFIG = cn.hutool.json.JSONUtil.toBean(json, SpaceUserAuthConfig.class);
    }

    /**
     * 根据角色键获取权限列表
     * @param roleKey
     * @return
     */
    public List<String> getPermissionsByRole(String roleKey) {
        SpaceUserRole spaceUserRole = SPACE_USER_AUTH_CONFIG.getRoles().stream()
                .filter(role -> role.getKey().equals(roleKey))
                .findFirst()
                .orElse(null);
        if (spaceUserRole == null) {
            return List.of();
        }
        return spaceUserRole.getPermissions();
    }

    /**
     * 从线程中获取需要鉴权的是哪个模块的id
     *
     * @return
     */
    public SpaceUserAuthContext getAuthContextByThreadLocal() {
        String requestJson = (String) ThreadLocalUtil.get("request");
        if (ObjUtil.isNull(requestJson)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "无法获取请求参数，无法进行空间用户权限鉴权");
        }
        SpaceUserAuthContext spaceUserAuthContext = JSONUtil.toBean(requestJson, SpaceUserAuthContext.class);
        Object tmpId = spaceUserAuthContext.getId();
        if (ObjUtil.isNotNull(tmpId)) {
            String id = String.valueOf(tmpId);
            String modelName = (String) ThreadLocalUtil.get("modelName");
            switch (modelName) {
                case "picture" :
                    spaceUserAuthContext.setPictureId(Long.valueOf(id));
                    break;
                case "space" :
                    spaceUserAuthContext.setSpaceId(Long.valueOf(id));
                    break;
                case "spaceUser" :
                    spaceUserAuthContext.setSpaceUserId(Long.valueOf(id));
                    break;
            }
        }
        return spaceUserAuthContext;
    }

}
