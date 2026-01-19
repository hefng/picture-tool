package com.ccdd.picturetool.manager.auth;

import cn.dev33.satoken.stp.StpInterface;
import cn.hutool.core.util.ObjUtil;
import com.ccdd.picturetool.constant.UserConstant;
import com.ccdd.picturetool.enums.SpaceCategoryEnum;
import com.ccdd.picturetool.enums.SpaceUserRoleEnum;
import com.ccdd.picturetool.enums.UserRoleEnum;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.auth.model.SpaceUserAuthContext;
import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.SpaceUser;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.service.PictureService;
import com.ccdd.picturetool.service.SpaceService;
import com.ccdd.picturetool.service.SpaceUserService;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * 自定义权限加载接口实现类
 */
@Component    // 保证此类被 SpringBoot 扫描，完成 Sa-Token 的自定义权限验证扩展
public class StpInterfaceImpl implements StpInterface {

    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;

    @Resource
    private SpaceUserService spaceUserService;

    @Resource
    private SpaceService spaceService;

    @Resource
    private PictureService pictureService;

    /**
     * 返回一个账号所拥有的权限码集合 
     */
    @Override
    public List<String> getPermissionList(Object loginId, String loginType) {
        // 如果不是空间账户体系，则返回空权限列表
        if (!StpKit.SPACE_STP_LOGIC_NAME.equals(loginType)) {
            return new ArrayList<>();
        }
        // 管理员权限列表
        List<String> adminPermissions = spaceUserAuthManager.getPermissionsByRole(SpaceUserRoleEnum.ADMIN.getValue());
        // 获取上下文对象
        SpaceUserAuthContext authContext = spaceUserAuthManager.getAuthContextByThreadLocal();
        // 如果对象的所有字段都为空，则代表是公共空间的访问，直接返回管理员权限列表
        if (allFieldsAreNull(authContext)) {
            return adminPermissions;
        }
        // 获取当前登录用户
        User loginUser = (User) StpKit.SPACE.getSessionByLoginId(loginId).get(UserConstant.USER_LOGIN_STATE);
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.NO_LOGIN, "未登录或登录已过期");
        }
        Long loginUserId = loginUser.getId();
        // 如果当前登录用户是系统管理员，直接返回所有权限
        if (ObjUtil.equals(loginUser.getUserRole(), UserRoleEnum.ADMIN_USER.getRole())) {
            return adminPermissions;
        }
        // 优先判断 spaceUser
        Long spaceUserId = authContext.getSpaceUserId();
        if (spaceUserId != null) {
            SpaceUser spaceUser = spaceUserService.lambdaQuery()
                    .select(SpaceUser::getSpaceId)
                    .eq(SpaceUser::getId, spaceUserId)
                    .one();
            if (spaceUser == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "空间用户不存在");
            }
            // 当前登录用户的空间成员信息
            SpaceUser loginSpaceUser = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, spaceUser.getSpaceId())
                    .eq(SpaceUser::getUserId, loginUserId)
                    .one();
            ThrowUtil.throwIf(loginSpaceUser == null, ErrorCode.NOT_FOUND, "当前用户不在对应空间内，无法进行权限验证");
            return spaceUserAuthManager.getPermissionsByRole(loginSpaceUser.getUserRole());
        }
        // 如果空间用户id为空，则获取空间id
        Long spaceId = authContext.getSpaceId();
        if (spaceId != null) {
            Space space = spaceService.lambdaQuery()
                    .select(Space::getSpaceCategory, Space::getUserId)
                    .eq(Space::getId, spaceId)
                    .one();
            if (space == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "空间不存在");
            }
            // 如果是私有空间，仅空间创建人有权限
            if (ObjUtil.equals(space.getSpaceCategory(), SpaceCategoryEnum.PRIVATE.getType())) {
                if (ObjUtil.equals(space.getUserId(), loginUserId)) {
                    return adminPermissions;
                } else {
                    // 其余用户无权限
                    return new ArrayList<>();
                }
            } else if (ObjUtil.equals(space.getSpaceCategory(), SpaceCategoryEnum.TEAM.getType())) {
                // 团队空间则获取对应的 spaceUser 角色权限
                SpaceUser spaceUser = spaceUserService.lambdaQuery()
                        .eq(SpaceUser::getSpaceId, spaceId)
                        .eq(SpaceUser::getUserId, loginUserId)
                        .one();
                if (spaceUser == null) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "当前用户不在对应空间内，无法进行权限验证");
                }
                return spaceUserAuthManager.getPermissionsByRole(spaceUser.getUserRole());
            }
        }
        // 如果空间 id 也为空，获取图片id
        Long pictureId = authContext.getPictureId();
        if (pictureId != null) {
            Picture picture = pictureService.lambdaQuery()
                    .select(Picture::getSpaceId, Picture::getUserId)
                    .eq(Picture::getId, pictureId)
                    .one();
            if (picture == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "图片不存在");
            }
            // 获取图片所属空间id
            Long pictureSpaceId = picture.getSpaceId();
            if (pictureSpaceId == null) {
                // 公共图库，仅本人可操作
                if (ObjUtil.equals(picture.getUserId(), loginUserId)) {
                    return adminPermissions;
                }
            } else {
                // 私有空间，根据空间角色返回对应权限列表
                SpaceUser spaceUser = spaceUserService.lambdaQuery()
                        .eq(SpaceUser::getSpaceId, pictureSpaceId)
                        .eq(SpaceUser::getUserId, loginUserId)
                        .one();
                if (spaceUser == null) {
                    throw new BusinessException(ErrorCode.NOT_FOUND, "空间用户不存在");
                }
                return spaceUserAuthManager.getPermissionsByRole(spaceUser.getUserRole());
            }
        }
        // 所有的id都没有，返回管理员权限列表
        return adminPermissions;
    }

    /**
     * 获取角色列表(本项目不使用)
     */
    @Override
    public List<String> getRoleList(Object loginId, String loginType) {
        return new ArrayList<>();
    }

    /**
     * 检查对象的所有字段是否均为 null
     * @param obj
     * @return
     * @throws IllegalAccessException
     */
    public static boolean allFieldsAreNull(Object obj) {
        if (obj == null) return true;
        for (Field field : obj.getClass().getDeclaredFields()) {
            // 允许访问私有字段
            field.setAccessible(true);
            Object value = null;
            try {
                value = field.get(obj);
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
            if (value != null) {
                // 只要有一个字段不为空，就返回 false
                return false;
            }
        }
        return true;
    }

}
