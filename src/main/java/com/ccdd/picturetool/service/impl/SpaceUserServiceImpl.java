package com.ccdd.picturetool.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ccdd.picturetool.enums.SpaceUserRoleEnum;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.manager.auth.StpKit;
import com.ccdd.picturetool.manager.auth.ThreadLocalUtil;
import com.ccdd.picturetool.mapper.SpaceUserMapper;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.SpaceUser;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.spaceuser.SpaceUserQueryRequest;
import com.ccdd.picturetool.model.response.SpaceResponse;
import com.ccdd.picturetool.model.response.SpaceUserResponse;
import com.ccdd.picturetool.service.SpaceService;
import com.ccdd.picturetool.service.SpaceUserService;
import com.ccdd.picturetool.service.UserService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author 20906
 * @description 针对表【space_user(空间成员关联表)】的数据库操作Service实现
 * @createDate 2026-01-01 13:46:03
 */
@Service
public class SpaceUserServiceImpl extends ServiceImpl<SpaceUserMapper, SpaceUser>
        implements SpaceUserService {

    @Resource
    private RedissonClient redissonClient;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private UserService userService;

    @Resource
    private SpaceService spaceService;

    private static final Map<String, Object> LOCK_MAP = new ConcurrentHashMap<>();

    @Override
    public Long addSpaceUser(SpaceUser spaceUser, User loginUser) {
        Long spaceId = spaceUser.getSpaceId();
        Long userId = spaceUser.getUserId();
        String userRole = spaceUser.getUserRole();
        // 校验参数
        ThrowUtil.throwIf(spaceId == null || spaceId < 0, ErrorCode.PARAMS_ERROR, "空间id不合法");
        ThrowUtil.throwIf(userId == null || userId < 0, ErrorCode.PARAMS_ERROR, "用户id不合法");
        ThrowUtil.throwIf(userRole == null || userRole.isEmpty(), ErrorCode.PARAMS_ERROR, "用户角色不能为空");
        SpaceUserRoleEnum spaceUserRoleEnum = SpaceUserRoleEnum.getEnumByValue(userRole);
        ThrowUtil.throwIf(spaceUserRoleEnum == null, ErrorCode.PARAMS_ERROR, "用户角色不合法");
        // 新增空间成员
        Object key = LOCK_MAP.computeIfAbsent(loginUser.getId().toString(), k -> new Object());
        // 获取锁对象
        RLock lock = redissonClient.getLock(key.toString());
        try {
            // 尝试获取分布式锁
            boolean locked = lock.tryLock(5, TimeUnit.SECONDS);
            if (!locked) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取锁失败，创建空间失败");
            }
            return transactionTemplate.execute(status -> {
                // 校验用户是否已经是空间成员
                this.lambdaQuery()
                        .eq(SpaceUser::getSpaceId, spaceId)
                        .eq(SpaceUser::getUserId, userId)
                        .oneOpt()
                        .ifPresent(u -> {
                            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户已经是空间成员");
                        });
                boolean save = save(spaceUser);
                ThrowUtil.throwIf(!save, ErrorCode.SYSTEM_ERROR, "空间创建失败");
                return spaceUser.getId();
            });
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "创建空间失败");
        } finally {
            // 防止内存泄漏
            LOCK_MAP.remove(loginUser.getId().toString());
            // 释放锁
            lock.unlock();
        }
    }

    @Override
    public QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest) {
        if (spaceUserQueryRequest == null) {
            return null;
        }
        Long id = spaceUserQueryRequest.getId();
        Long spaceId = spaceUserQueryRequest.getSpaceId();
        Long userId = spaceUserQueryRequest.getUserId();
        String userRole = spaceUserQueryRequest.getUserRole();
        QueryWrapper<SpaceUser> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotNull(spaceId), "spaceId", spaceId);
        queryWrapper.eq(ObjUtil.isNotNull(userId), "userId", userId);
        queryWrapper.eq(StrUtil.isNotBlank(userRole), "userRole", userRole);
        return queryWrapper;
    }

    @Override
    public List<SpaceUserResponse> getSpaceUserResponseList(List<SpaceUser> spaceUserList) {
        if (CollUtil.isEmpty(spaceUserList)) {
            return List.of();
        }
        List<SpaceUserResponse> spaceUserResponseList = spaceUserList.stream().map(SpaceUserResponse::objToVo).collect(Collectors.toList());
        Set<Long> userIds = spaceUserResponseList.stream().map(SpaceUserResponse::getUserId).collect(Collectors.toSet());
        Set<Long> spaceIds = spaceUserResponseList.stream().map(SpaceUserResponse::getSpaceId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIds).stream().collect(Collectors.groupingBy(User::getId));
        Map<Long, List<Space>> spaceIdSpaceListMap = spaceService.listByIds(spaceIds).stream().collect(Collectors.groupingBy(Space::getId));
        spaceUserResponseList.forEach(spaceUserResponse -> {
            List<User> users = userIdUserListMap.get(spaceUserResponse.getUserId());
            if (CollUtil.isNotEmpty(users)) {
                User user = users.get(0);
                spaceUserResponse.setUserResponse(User.userToVo(user));
            }
            List<Space> spaces = spaceIdSpaceListMap.get(spaceUserResponse.getSpaceId());
            if (CollUtil.isNotEmpty(spaces)) {
                Space space = spaces.get(0);
                spaceUserResponse.setSpaceResponse(SpaceResponse.objToVO(space));
            }
        });
        return spaceUserResponseList;
    }

    @Override
    public SpaceUserResponse getSpaceUserResponse(SpaceUser spaceUser) {
        if (ObjUtil.isNull(spaceUser)) {
            return null;
        }
        Long userId = spaceUser.getUserId();
        Long spaceId = spaceUser.getSpaceId();
        SpaceUserResponse spaceUserResponse = BeanUtil.copyProperties(spaceUser, SpaceUserResponse.class);
        if (ObjUtil.isNotNull(userId) && userId > 0) {
            User user = userService.getById(userId);
            if (ObjUtil.isNotNull(user)) {
                spaceUserResponse.setUserResponse(User.userToVo(user));
            }
        }
        if (ObjUtil.isNotNull(spaceId) && spaceId > 0) {
            Space space = spaceService.getById(spaceId);
            if (ObjUtil.isNotNull(space)) {
                spaceUserResponse.setSpaceResponse(SpaceResponse.objToVO(space));
            }
        }
        return spaceUserResponse;
    }

    @Override
    public void checkPermission(String json, String permission) {
        ThreadLocalUtil.set("request", json);
        ThreadLocalUtil.set("modelName", "spaceUser");
        boolean hasPermission = StpKit.SPACE.hasPermission(permission);
        ThrowUtil.throwIf(!hasPermission, ErrorCode.NO_AUTH, "无权限");
        ThreadLocalUtil.clear();
    }
}




