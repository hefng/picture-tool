package com.ccdd.picturetool.websocket;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.json.JSONUtil;
import com.ccdd.picturetool.enums.SpaceCategoryEnum;
import com.ccdd.picturetool.manager.auth.model.SpaceUserPermissionConstant;
import com.ccdd.picturetool.model.entity.Picture;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.SpaceUser;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.service.PictureService;
import com.ccdd.picturetool.service.SpaceService;
import com.ccdd.picturetool.service.SpaceUserService;
import com.ccdd.picturetool.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * 图片协同编辑握手拦截器
 *
 * @author He_Fng
 */
@Component
@Slf4j
public class PictureEditHandShakeInterceptor implements HandshakeInterceptor {

    @Resource
    private UserService userService;

    @Resource
    private PictureService pictureService;

    @Resource
    private SpaceService spaceService;

    @Resource
    private SpaceUserService spaceUserService;

    /**
     * 在握手之前调用 进行权限校验、空间校验操作
     * @param request 当前请求
     * @param response 当前响应
     * @param wsHandler 处理 WebSocket 消息的处理器
     * @param attributes 用于在 WebSocket 会话中传递属性的映射
     * @return
     * @throws Exception
     */
    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Map<String, Object> attributes) throws Exception {
        if (request instanceof ServletServerHttpRequest) {
            ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;
            HttpServletRequest httpServletRequest = servletRequest.getServletRequest();
            // 从请求中获取图片id
            Long pictureId = Long.valueOf(httpServletRequest.getParameter("pictureId"));
            if (ObjUtil.isNull(pictureId)) {
                // 图片id为空，拒绝握手
                log.error("PictureEditHandShakeInterceptor beforeHandshake pictureId is null");
                return false;
            }
            User loginUser = userService.getLoginUser(httpServletRequest);
            if (ObjUtil.isNull(loginUser)) {
                // 用户未登录，拒绝握手
                log.error("PictureEditHandShakeInterceptor beforeHandshake user is not logged in");
                return false;
            }
            // 检查是否是团队空间的图片，并且用户是否有权限编辑该图片
            Picture picture = pictureService.getById(pictureId);
            if (ObjUtil.isNull(picture)) {
                // 图片不存在，拒绝握手
                log.error("PictureEditHandShakeInterceptor beforeHandshake picture not found, pictureId: {}", pictureId);
                return false;
            }
            Long spaceId = picture.getSpaceId();
            if (ObjUtil.isNull(spaceId)) {
                // 图片不属于任何空间，拒绝握手
                log.error("PictureEditHandShakeInterceptor beforeHandshake picture does not belong to any space, pictureId: {}", pictureId);
                return false;
            }
            Space space = spaceService.getById(spaceId);
            if (ObjUtil.isNull(space)) {
                // 空间不存在，拒绝握手
                log.error("PictureEditHandShakeInterceptor beforeHandshake space not found, spaceId: {}", spaceId);
                return false;
            }
            if (space.getSpaceCategory().equals(SpaceCategoryEnum.PRIVATE.getType())) {
                // 私有空间，拒绝握手
                log.error("PictureEditHandShakeInterceptor beforeHandshake space is private, spaceId: {}", spaceId);
                return false;
            }
            SpaceUser spaceUser = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, spaceId)
                    .eq(SpaceUser::getUserId, loginUser.getId())
                    .select(SpaceUser::getId, SpaceUser::getUserRole)
                    .one();
            if (ObjUtil.isNull(spaceUser)) {
                // 用户不是空间成员，拒绝握手
                log.error("PictureEditHandShakeInterceptor beforeHandshake user is not a member of the space, userId: {}, spaceId: {}", loginUser.getId(), spaceId);
                return false;
            }
            // 校验用户权限
            spaceUserService.checkPermission(JSONUtil.toJsonStr(spaceUser), SpaceUserPermissionConstant.PICTURE_EDIT);
            // 将必要的信息存储在 attributes 中，以便在 WebSocket 会话中使用
            attributes.put("pictureId", pictureId);
            attributes.put("user", loginUser);
        }
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response, WebSocketHandler wsHandler, Exception exception) {
    }
}
