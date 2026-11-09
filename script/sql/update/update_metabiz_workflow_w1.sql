-- MetaBiz 工作流 W1：绑定表（按 flow_code）+ 审批页隐藏菜单
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS meta_workflow (
  workflow_id     bigint       NOT NULL,
  flow_code       varchar(64)  NOT NULL COMMENT 'Warm-Flow 流程编码，唯一且创建后不可改',
  api_code        varchar(64)  NOT NULL COMMENT 'MetaBiz 对象编码，创建后不可改',
  definition_id   bigint                DEFAULT NULL COMMENT '关联 flow_definition.id',
  enabled         char(1)      NOT NULL DEFAULT '0' COMMENT '1启用 0未启用（缺 wf_* 列时保持0）',
  title_field     varchar(64)           DEFAULT NULL,
  code_field      varchar(64)           DEFAULT NULL,
  variable_fields json                  DEFAULT NULL COMMENT '变量字段白名单 JSON 数组',
  approve_form    mediumtext            COMMENT '审批表单 JSON（layout+mode）',
  remark          varchar(500)          DEFAULT NULL,
  del_flag        char(1)      NOT NULL DEFAULT '0',
  create_dept     bigint                DEFAULT NULL,
  create_by       bigint                DEFAULT NULL,
  create_time     datetime              DEFAULT NULL,
  update_by       bigint                DEFAULT NULL,
  update_time     datetime              DEFAULT NULL,
  PRIMARY KEY (workflow_id),
  UNIQUE KEY uk_meta_workflow_flow (flow_code),
  KEY idx_meta_workflow_api (api_code, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz 流程绑定（按 flowCode，不随对象版本）';

-- 隐藏路由：待办跳转通用审批页
INSERT INTO sys_menu SELECT 1772000000000000120,'MetaBiz审批页',1772000000000000100,9,'approve/index','metabiz/approve/index','','N','N','C','1','0','metabiz:admin:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'通用审批壳' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1772000000000000120);
INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1, 1772000000000000120 FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu WHERE role_id=1 AND menu_id=1772000000000000120);

-- Action 扩展：workflowSubmit 的 flowCode 等放 ext_json
SET @col_exists := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'meta_action' AND COLUMN_NAME = 'ext_json');
SET @sql := IF(@col_exists = 0, 'ALTER TABLE meta_action ADD COLUMN ext_json varchar(2000) DEFAULT NULL COMMENT ''动作扩展 JSON（如 workflowSubmit.flowCode）'' AFTER remark', 'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
