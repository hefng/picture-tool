-- 创建数据库
create
database if not exists picture_tool;

use picture_tool;

-- 用户表
create table if not exists user (
    id bigint auto_increment primary key comment '用户ID',
    userAccount varchar(50) not null comment '用户账号',
    userPassword varchar(64) not null comment '用户密码',
    username varchar(50) not null comment '用户昵称',
    userAvatar varchar(256) comment '用户头像',
    userProfile varchar(512) comment '用户简介',
    userRole int default 0 not null comment '用户角色 0-普通用户 1-管理员',
    createTime datetime default current_timestamp not null comment '创建时间',
    updateTime datetime default current_timestamp on update current_timestamp not null comment '更新时间',
    editTime datetime default current_timestamp not null comment '最后编辑时间',
    deleted tinyint default 0 not null comment '逻辑删除 0-未删除 1-已删除',
    unique key uk_user_account (userAccount),
    index idx_username (username)
) comment '用户表';