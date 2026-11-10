-- ODM V2/V3 余量：附件表、通知日志、待办/干系人/附件权限与菜单（幂等）
-- 用法：mysql --default-character-set=utf8mb4 -uroot -p ry-vue < 本文件
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS odm_biz_file (
    file_id            bigint(20)   not null comment 'ID',
    biz_type           varchar(16)  not null comment 'project|task|follow',
    biz_id             bigint(20)   not null comment '业务主键',
    oss_id             bigint(20)   not null comment 'sys_oss.id',
    file_name_snapshot varchar(255) default null comment '上传时文件名快照',
    sort_num           int(11)      default 0,
    del_flag           char(1)      default '0',
    create_dept        bigint(20)   default null,
    create_by          bigint(20)   default null,
    create_time        datetime     default null,
    update_by          bigint(20)   default null,
    update_time        datetime     default null,
    primary key (file_id),
    key idx_odm_biz_file_biz (biz_type, biz_id)
) engine=innodb comment='ODM业务附件';

CREATE TABLE IF NOT EXISTS odm_notify_log (
    log_id           bigint(20)    not null comment 'ID',
    dedupe_key       varchar(191)  not null comment '去重键',
    channel          varchar(16)   not null comment 'site|dingtalk',
    event_code       varchar(64)   default null,
    biz_type         varchar(16)   default null,
    biz_id           bigint(20)    default null,
    user_id          bigint(20)    default null,
    site_message_id  bigint(20)    default null,
    dingtalk_task_id varchar(64)   default null,
    send_status      char(1)       default '0' comment '0失败 1成功 2跳过',
    retry_count      int(11)       default 0,
    last_error       varchar(1000) default null,
    request_payload  text          default null,
    del_flag         char(1)       default '0',
    create_dept      bigint(20)    default null,
    create_by        bigint(20)    default null,
    create_time      datetime      default null,
    update_by        bigint(20)    default null,
    update_time      datetime      default null,
    primary key (log_id),
    unique key uk_odm_notify_dedupe (dedupe_key),
    key idx_odm_notify_biz (biz_type, biz_id),
    key idx_odm_notify_user (user_id)
) engine=innodb comment='ODM通知发送日志';

-- 我的待办菜单
INSERT INTO sys_menu SELECT 1761600000000000170,'我的待办',1761600000000000100,9,'todo','odm/todo/index','','N','Y','C','0','0','odm:todo:list','checkbox','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'ODM全局待办' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000170);
INSERT INTO sys_menu SELECT 1761600000000000171,'待办查询',1761600000000000170,1,'','','','N','Y','F','0','0','odm:todo:list','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000171);

-- 干系人权限（挂任务菜单）
INSERT INTO sys_menu SELECT 1761600000000000180,'干系人查询',1761600000000000110,10,'','','','N','Y','F','0','0','odm:party:list','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000180);
INSERT INTO sys_menu SELECT 1761600000000000181,'干系人新增',1761600000000000110,11,'','','','N','Y','F','0','0','odm:party:add','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000181);
INSERT INTO sys_menu SELECT 1761600000000000182,'干系人编辑',1761600000000000110,12,'','','','N','Y','F','0','0','odm:party:edit','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000182);
INSERT INTO sys_menu SELECT 1761600000000000183,'干系人删除',1761600000000000110,13,'','','','N','Y','F','0','0','odm:party:remove','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000183);

-- 附件权限
INSERT INTO sys_menu SELECT 1761600000000000190,'附件查询',1761600000000000110,14,'','','','N','Y','F','0','0','odm:file:list','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000190);
INSERT INTO sys_menu SELECT 1761600000000000191,'附件新增',1761600000000000110,15,'','','','N','Y','F','0','0','odm:file:add','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000191);
INSERT INTO sys_menu SELECT 1761600000000000192,'附件删除',1761600000000000110,16,'','','','N','Y','F','0','0','odm:file:remove','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000192);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM sys_role_menu WHERE menu_id BETWEEN 1761600000000000100 AND 1761600000000000199
      UNION SELECT 1761300000000000001 UNION SELECT 1) r
CROSS JOIN (SELECT menu_id FROM sys_menu WHERE menu_id IN (
  1761600000000000170,1761600000000000171,
  1761600000000000180,1761600000000000181,1761600000000000182,1761600000000000183,
  1761600000000000190,1761600000000000191,1761600000000000192
)) m;
