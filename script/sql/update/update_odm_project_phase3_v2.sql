-- ODM V2：责任 party 表 + 跟进/任务权限位（幂等）
-- 用法：mysql --default-character-set=utf8mb4 -uroot -p ry-vue < 本文件
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS odm_biz_party (
    party_id     bigint(20)   not null comment 'ID',
    biz_type     varchar(16)  not null comment 'project|task|follow',
    biz_id       bigint(20)   not null comment '业务主键',
    role_type    varchar(32)  not null comment 'initiator|owner|executor|collaborator|acceptor',
    user_id      bigint(20)   not null comment '用户',
    remark       varchar(500) default null,
    del_flag     char(1)      default '0',
    create_dept  bigint(20)   default null,
    create_by    bigint(20)   default null,
    create_time  datetime     default null,
    update_by    bigint(20)   default null,
    update_time  datetime     default null,
    primary key (party_id),
    unique key uk_odm_biz_party (biz_type, biz_id, role_type, user_id),
    key idx_odm_biz_party_user (user_id)
) engine=innodb comment='ODM业务干系人';

-- 权限按钮（挂在跟进/任务菜单下）
INSERT INTO sys_menu SELECT 1761600000000000125,'特权提前开跟进',1761600000000000120,5,'','','','N','Y','F','0','0','odm:follow:advance','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000125);
INSERT INTO sys_menu SELECT 1761600000000000115,'客户确认',1761600000000000110,5,'','','','N','Y','F','0','0','odm:task:confirm','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000115);
INSERT INTO sys_menu SELECT 1761600000000000116,'任务改阶段',1761600000000000110,6,'','','','N','Y','F','0','0','odm:task:stage','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000116);

INSERT IGNORE INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM sys_role_menu WHERE menu_id BETWEEN 1761600000000000100 AND 1761600000000000169
      UNION SELECT 1761300000000000001 UNION SELECT 1) r
CROSS JOIN (SELECT menu_id FROM sys_menu WHERE menu_id IN (1761600000000000125,1761600000000000115,1761600000000000116)) m;
