-- MetaBiz 三期：Schema 计划表 + 设计器/管理菜单
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS meta_schema_plan (
  plan_id       bigint       NOT NULL,
  api_code      varchar(64)  NOT NULL,
  version_id    bigint                DEFAULT NULL COMMENT '比对所用草稿/发布版本',
  plan_status   varchar(16)  NOT NULL DEFAULT 'draft' COMMENT 'draft/confirmed/executed/cancelled',
  plan_json     mediumtext   NOT NULL COMMENT '变更项 JSON',
  ddl_text      mediumtext            COMMENT '生成的 DDL 文本',
  confirm_by    bigint                DEFAULT NULL,
  confirm_time  datetime              DEFAULT NULL,
  execute_by    bigint                DEFAULT NULL,
  execute_time  datetime              DEFAULT NULL,
  execute_log   mediumtext            COMMENT '执行日志',
  remark        varchar(500)          DEFAULT NULL,
  del_flag      char(1)      NOT NULL DEFAULT '0',
  create_dept   bigint                DEFAULT NULL,
  create_by     bigint                DEFAULT NULL,
  create_time   datetime              DEFAULT NULL,
  update_by     bigint                DEFAULT NULL,
  update_time   datetime              DEFAULT NULL,
  PRIMARY KEY (plan_id),
  KEY idx_meta_schema_api (api_code, plan_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz DDL 变更计划（人工确认后执行）';

-- 管理目录
INSERT INTO sys_menu SELECT 1772000000000000100,'MetaBiz管理',0,4,'metabizAdmin',NULL,'','N','Y','M','0','0','','tool','','',1761000000000000103,1761100000000000001,NOW(),null,null,'对象设计器/发布/Schema' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000100);

INSERT INTO sys_menu SELECT 1772000000000000101,'对象设计器',1772000000000000100,1,'designer','metabiz/designer/index','','N','Y','C','0','0','metabiz:admin:query','edit','','',1761000000000000103,1761100000000000001,NOW(),null,null,'草稿编辑' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000101);
INSERT INTO sys_menu SELECT 1772000000000000102,'设计查询',1772000000000000101,1,'','','','N','Y','F','0','0','metabiz:admin:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000102);
INSERT INTO sys_menu SELECT 1772000000000000103,'设计编辑',1772000000000000101,2,'','','','N','Y','F','0','0','metabiz:admin:edit','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000103);
INSERT INTO sys_menu SELECT 1772000000000000104,'发布',1772000000000000101,3,'','','','N','Y','F','0','0','metabiz:admin:publish','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000104);

INSERT INTO sys_menu SELECT 1772000000000000110,'Schema计划',1772000000000000100,2,'schema','metabiz/schema/index','','N','Y','C','0','0','metabiz:schema:query','table','','',1761000000000000103,1761100000000000001,NOW(),null,null,'DDL 人工确认' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000110);
INSERT INTO sys_menu SELECT 1772000000000000111,'Schema查询',1772000000000000110,1,'','','','N','Y','F','0','0','metabiz:schema:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000111);
INSERT INTO sys_menu SELECT 1772000000000000112,'Schema确认执行',1772000000000000110,2,'','','','N','Y','F','0','0','metabiz:schema:execute','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000112);

-- 超管角色授权（role_id=1）；其它角色请在菜单管理分配
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000100 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000100);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000101 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000101);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000102 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000102);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000103 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000103);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000104 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000104);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000110 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000110);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000111 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000111);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000112 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000112);
