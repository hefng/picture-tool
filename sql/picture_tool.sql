-- 创建数据库
create
    database if not exists picture_tool;

use picture_tool;

-- 用户表
create table if not exists user
(
    id           bigint auto_increment primary key comment '用户ID',
    userAccount  varchar(50)                                                    not null comment '用户账号',
    userPassword varchar(64)                                                    not null comment '用户密码',
    username     varchar(50)                                                    not null comment '用户昵称',
    userAvatar   varchar(256) comment '用户头像',
    userProfile  varchar(512) comment '用户简介',
    userRole     int      default 0                                             not null comment '用户角色 0-普通用户 1-管理员',
    createTime   datetime default current_timestamp                             not null comment '创建时间',
    updateTime   datetime default current_timestamp on update current_timestamp not null comment '更新时间',
    editTime     datetime default current_timestamp                             not null comment '最后编辑时间',
    deleted      tinyint  default 0                                             not null comment '逻辑删除 0-未删除 1-已删除',
    unique key uk_user_account (userAccount),
    index idx_username (username)
) comment '用户表';

-- 图片表
create table if not exists picture
(
    id            bigint auto_increment primary key comment '图片id',
    userId        bigint                                                         not null comment '上传用户id',
    pictureUrl    varchar(256)                                                   not null comment '图片url',
    pictureName   varchar(100)                                                   not null comment '图片名称',
    pictureType   varchar(50) comment '图片类型',
    tags          varchar(256) comment '图片标签，多个标签用逗号分隔',
    pictureDesc   varchar(512) comment '图片描述',
    pictureSize   bigint                                                         not null comment '图片大小，单位：字节',
    pictureWidth  int                                                            not null comment '图片宽度，单位：像素',
    pictureHeight int                                                            not null comment '图片高度，单位：像素',
    pictureScale  double                                                         not null comment '图片宽高比',
    pictureFormat varchar(32)                                                    not null comment '图片格式',
    createTime    datetime default current_timestamp                             not null comment '创建时间',
    updateTime    datetime default current_timestamp on update current_timestamp not null comment '更新时间',
    editTime      datetime default current_timestamp                             not null comment '最后编辑时间',
    deleted       tinyint  default 0                                             not null comment '逻辑删除 0-未删除 1-已删除'
) comment '图片表';

-- 创建图片表索引
create index idx_user_id on picture (userId);
create index idx_picture_name on picture (pictureName);
create index idx_tags on picture (tags);
create index idx_picture_type on picture (pictureType);

-- 新增图片审核字段
alter table picture
    add column reviewStatus int default 0 not null comment '图片审核状态 0-未审核 1-审核通过 2-审核不通过',
    add column reviewMessage varchar(256) comment '审核不通过原因',
    add column reviewTime   datetime comment '审核时间',
    add column reviewerId   bigint comment '审核人ID';
-- 创建审核相关索引
create index idx_review_status on picture (reviewStatus);

-- 新增图片缩略图url
alter table picture
    add column thumbnailUrl varchar(256) comment '图片缩略图url';

-- 空间表
create table if not exists space
(
    id         bigint auto_increment primary key comment '空间ID',
    userId     bigint                                                         not null comment '创建用户ID',
    spaceName  varchar(100)                                                   not null comment '空间名称',
    totalSize  bigint                                                         not null comment '空间总大小，单位：字节',
    totalCount int                                                            not null comment '空间总图片数量',
    usedSize   bigint   default 0                                             not null comment '已使用大小，单位：字节',
    usedCount  int      default 0                                             not null comment '已使用图片数量',
    spaceType  int                                                            not null comment '空间类型 0-普通 1-高级 2-旗舰',
    createTime datetime default current_timestamp                             not null comment '创建时间',
    updateTime datetime default current_timestamp on update current_timestamp not null comment '更新时间',
    editTime   datetime default current_timestamp                             not null comment '最后编辑时间',
    deleted    tinyint  default 0                                             not null comment '逻辑删除 0-未删除 1-已删除',
    index idx_spaceName (spaceName),
    index idx_userId (userId)
) comment '空间表';

-- 给图片表添加空间id字段
alter table picture
    add column spaceId bigint comment '空间id';

-- 给图片表添加图片颜色字段
alter table picture
    add column pictureColor varchar(16) comment '图片主色调，十六进制颜色值';

-- 给空间表添加空间分类字段
alter table space
    add column spaceCategory int comment '空间分类 0-私人空间 1-团队空间';

-- 创建空间成员关联表
create table if not exists space_user
(
    id         bigint auto_increment primary key comment 'ID',
    spaceId    bigint                                                         not null comment '空间ID',
    userId     bigint                                                         not null comment '用户ID',
    userRole   varchar(128)                                                   not null comment '成员角色 viewer/editor/admin',
    createTime datetime default current_timestamp                             not null comment '创建时间',
    updateTime datetime default current_timestamp on update current_timestamp not null comment '更新时间',
    editTime   datetime default current_timestamp                             not null comment '最后编辑时间',
    unique key uk_space_user (spaceId, userId),
    index idx_userId (userId)
) comment '空间成员关联表';
