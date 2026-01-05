package com.ccdd.picturetool.service.impl;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ccdd.picturetool.enums.SpaceCategoryEnum;
import com.ccdd.picturetool.enums.SpaceTypeEnum;
import com.ccdd.picturetool.enums.SpaceUserRoleEnum;
import com.ccdd.picturetool.exception.BusinessException;
import com.ccdd.picturetool.exception.ErrorCode;
import com.ccdd.picturetool.exception.ThrowUtil;
import com.ccdd.picturetool.mapper.SpaceMapper;
import com.ccdd.picturetool.model.entity.Space;
import com.ccdd.picturetool.model.entity.SpaceUser;
import com.ccdd.picturetool.model.entity.User;
import com.ccdd.picturetool.model.request.space.SpaceQueryRequest;
import com.ccdd.picturetool.model.response.SpaceResponse;
import com.ccdd.picturetool.service.SpaceService;
import com.ccdd.picturetool.service.SpaceUserService;
import com.ccdd.picturetool.service.UserService;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * @author 20906
 * @description 针对表【space(空间表)】的数据库操作Service实现
 * @createDate 2025-12-09 22:13:05
 */
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
        implements SpaceService {

    @Resource
    private UserService userService;

    @Resource
    private TransactionTemplate transactionTemplate;

    @Resource
    private RedissonClient redissonClient;

    @Resource
    @Lazy
    private SpaceUserService spaceUserService;

    private static final Map<String, Object> LOCK_MAP = new ConcurrentHashMap<>();

    @Override
    public void validSpace(Space space, boolean add) {
        ThrowUtil.throwIf(space == null, ErrorCode.PARAMS_ERROR, "空间不能为空");
        String spaceName = space.getSpaceName();
        Integer spaceType = space.getSpaceType();
        ThrowUtil.throwIf(spaceName != null && spaceName.length() > 30, ErrorCode.PARAMS_ERROR, "空间名称过长");
        Integer spaceCategory = space.getSpaceCategory();
        if (add) {
            ThrowUtil.throwIf(ObjUtil.isNull(spaceType), ErrorCode.PARAMS_ERROR, "空间类型不能为空");
            if (ObjUtil.isNull(spaceCategory)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间分类不能为空");
            } else {
                // 空间分类只能是0-普通空间，1-团队空间
                SpaceCategoryEnum spaceCategoryEnum = SpaceCategoryEnum.getByType(spaceCategory);
                ThrowUtil.throwIf(spaceCategoryEnum == null, ErrorCode.PARAMS_ERROR, "空间分类不合法");
            }
        }
        if (spaceType != null) {
            SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getByType(spaceType);
            ThrowUtil.throwIf(spaceTypeEnum == null, ErrorCode.PARAMS_ERROR, "空间类型不合法");
        }
    }

    @Override
    public void fillSpace(Space space) {
        if (space.getSpaceType() == null) {
            return;
        }
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getByType(space.getSpaceType());
        if (spaceTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间类型不合法");
        }
        if (space.getTotalCount() == null) {
            space.setTotalCount(spaceTypeEnum.getTotalCount());
        }
        if (space.getTotalSize() == null) {
            space.setTotalSize(spaceTypeEnum.getTotalSize());
        }
    }

    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        Long id = spaceQueryRequest.getId();
        Long userId = spaceQueryRequest.getUserId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        String sortFiled = spaceQueryRequest.getSortFiled();
        String sorted = spaceQueryRequest.getSorted();
        Integer spaceCategory = spaceQueryRequest.getSpaceCategory();
        queryWrapper.eq(ObjUtil.isNotNull(id), "id", id);
        queryWrapper.eq(ObjUtil.isNotNull(userId), "userId", userId);
        queryWrapper.like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName);
        queryWrapper.eq(ObjUtil.isNotNull(spaceType), "spaceType", spaceType);
        queryWrapper.eq(ObjUtil.isNotNull(spaceCategory), "spaceCategory", spaceCategory);
        queryWrapper.orderBy(StrUtil.isNotBlank(sortFiled), "asc".equals(sorted), sortFiled);
        return queryWrapper;
    }

    @Override
    public SpaceResponse getSpaceResponse(Space space) {
        SpaceResponse spaceResponse = SpaceResponse.objToVO(space);
        // 封装用户信息
        Long userId = spaceResponse.getUserId();
        // 判断用户是否存在
        User user = userService.getById(userId);
        if (user != null) {
            spaceResponse.setUser(User.userToVo(user));
        }
        return spaceResponse;
    }

    /**
     * 根据空间id获取脱敏后的空间响应
     *
     * @param spaceId 空间id
     * @return
     */
    @Override
    public SpaceResponse querySpaceResponse(Long spaceId, HttpServletRequest request) {
        // 查询
        Space space = this.getById(spaceId);
        ThrowUtil.throwIf(space == null, ErrorCode.NOT_FOUND, "空间不存在");
        // 判断当前用户是否为当前空间管理员
        User user = userService.getLoginUser(request);
        ThrowUtil.throwIf(ObjUtil.notEqual((space.getUserId()), user.getId()), ErrorCode.NO_AUTH, "无权限访问该空间");
        return getSpaceResponse(space);
    }

    /**
     * 管理员更新空间
     *
     * @param space 空间
     */
    @Override
    public void updateSpace(Space space) {
        // 自动填充数据
        fillSpace(space);
        // 校验空间
        validSpace(space, false);
        // 判断空间是否存在
        boolean exists = this.lambdaQuery()
                .eq(Space::getId, space.getId())
                .exists();
        ThrowUtil.throwIf(!exists, ErrorCode.NOT_FOUND, "空间不存在");
        // 更新空间
        boolean success = this.updateById(space);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "空间更新失败");
    }

    /**
     * 编辑空间
     *
     * @param space
     */
    @Override
    public void editSpace(Space space, User loginUser) {
        // 校验空间
        validSpace(space, false);
        // 判断空间是否存在
        Space oldSpace = this.lambdaQuery()
                .eq(Space::getId, space.getId())
                .one();
        ThrowUtil.throwIf(ObjUtil.isNull(oldSpace), ErrorCode.NOT_FOUND, "空间不存在");
        // 只能编辑自己的空间
        ThrowUtil.throwIf(ObjUtil.notEqual(oldSpace.getUserId(), loginUser.getId()), ErrorCode.NO_AUTH, "无权限编辑该空间");
        // 编辑空间
        boolean success = this.updateById(space);
        ThrowUtil.throwIf(!success, ErrorCode.SYSTEM_ERROR, "空间编辑失败");
    }

    /**
     * 新增空间
     *
     * @param space     空间
     * @param loginUser 当前登录用户
     * @return
     */
    @Override
    public Long addSpace(Space space, User loginUser) {
        if (StrUtil.isBlank(space.getSpaceName())) {
            space.setSpaceName(loginUser.getUsername() + "的空间");
        }
        if (ObjUtil.isNull(space.getSpaceType())) {
            space.setSpaceType(SpaceTypeEnum.NORMAL.getType());
        }
        if (ObjUtil.isNull(space.getSpaceCategory())) {
            space.setSpaceCategory(0);
        }
        // 自动填充参数
        fillSpace(space);
        // 校验空间
        validSpace(space, true);
        // 权限校验
        // 普通用户只能创建普通空间
        if (userService.isNotAdmin(loginUser)) {
            // 用户不是管理员并且创建空间类型不是普通空间，就报错
            ThrowUtil.throwIf(ObjUtil.notEqual(space.getSpaceType(), SpaceTypeEnum.NORMAL.getType()),
                    ErrorCode.NO_AUTH, "无权限创建该类型空间");
        }
        // 新增空间
        Object key = LOCK_MAP.computeIfAbsent(loginUser.getId().toString(), k -> new Object());
        // 获取锁对象
        RLock lock = redissonClient.getLock(key.toString());
        try {
            // 尝试获取分布式锁
            boolean locked = lock.tryLock(5, TimeUnit.SECONDS);
            if (!locked) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "获取锁失败，创建空间失败");
            }
            Integer spaceCategory = space.getSpaceCategory();
            return transactionTemplate.execute(status -> {
                boolean exists = this.lambdaQuery()
                        .eq(Space::getUserId, loginUser.getId())
                        .eq(ObjUtil.isNotNull(spaceCategory), Space::getSpaceCategory, spaceCategory)
                        .exists();
                ThrowUtil.throwIf(exists, ErrorCode.PARAMS_ERROR, "每人每类空间只能创建一个");
                space.setUserId(loginUser.getId());
                space.setUsedCount(0);
                space.setUsedSize(0L);
                boolean save = save(space);
                // 创建空间后判断创建的是否为团队空间，若是团队空间则自动添加当前用户为空间管理员
                if (ObjUtil.equals(spaceCategory, SpaceCategoryEnum.TEAM.getType())) {
                    // 自动添加空间用户
                    // spaceUserService.addSpaceUser(space.getId(), loginUser.getId(), SpaceUserRoleEnum.ADMIN.getValue(), loginUser);
                    // 由于存在分布式锁，直接在此处添加空间用户，避免死锁
                    spaceUserService.lambdaQuery()
                            .eq(SpaceUser::getSpaceId, space.getId())
                            .eq(SpaceUser::getUserId, loginUser.getId())
                            .oneOpt()
                            .ifPresent(u -> {
                                throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户已经是空间成员");
                            });
                    SpaceUser spaceUser = new SpaceUser();
                    spaceUser.setSpaceId(space.getId());
                    spaceUser.setUserId(loginUser.getId());
                    spaceUser.setUserRole(SpaceUserRoleEnum.ADMIN.getValue());
                    boolean userSave = spaceUserService.save(spaceUser);
                    ThrowUtil.throwIf(!userSave, ErrorCode.OPERATION_ERROR, "空间用户创建失败");
                }
                ThrowUtil.throwIf(!save, ErrorCode.OPERATION_ERROR, "空间创建失败");
                return space.getId();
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
}