-- MetaBiz W1 E2E：独立测试对象 wfDemo / wfDemoLine（不改业务表）
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS meta_wf_demo (
  demo_id         bigint       NOT NULL,
  demo_code       varchar(64)  NOT NULL,
  demo_title      varchar(200) NOT NULL,
  amount          decimal(18,2) DEFAULT NULL,
  remark          varchar(500)  DEFAULT NULL,
  wf_status       varchar(32)   DEFAULT 'draft',
  wf_flow_code    varchar(64)   DEFAULT NULL,
  wf_instance_id  bigint        DEFAULT NULL,
  status          char(1)       DEFAULT '0',
  del_flag        char(1)       DEFAULT '0',
  create_dept     bigint        DEFAULT NULL,
  create_by       bigint        DEFAULT NULL,
  create_time     datetime      DEFAULT NULL,
  update_by       bigint        DEFAULT NULL,
  update_time     datetime      DEFAULT NULL,
  PRIMARY KEY (demo_id),
  UNIQUE KEY uk_meta_wf_demo_code (demo_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='W1工作流测试主表';

CREATE TABLE IF NOT EXISTS meta_wf_demo_line (
  line_id         bigint       NOT NULL,
  demo_id         bigint       NOT NULL,
  line_name       varchar(200) NOT NULL,
  qty             decimal(18,4) DEFAULT 1,
  remark          varchar(500)  DEFAULT NULL,
  status          char(1)       DEFAULT '0',
  del_flag        char(1)       DEFAULT '0',
  create_dept     bigint        DEFAULT NULL,
  create_by       bigint        DEFAULT NULL,
  create_time     datetime      DEFAULT NULL,
  update_by       bigint        DEFAULT NULL,
  update_time     datetime      DEFAULT NULL,
  PRIMARY KEY (line_id),
  KEY idx_meta_wf_demo_line_demo (demo_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='W1工作流测试子表';

-- meta object ids: 1773000...
INSERT INTO meta_object (object_id, api_code, object_name, table_name, pk_column, logic_delete_column, status, published_version_id, draft_version_id, record_handlers, remark, del_flag, create_time)
SELECT 1773000000000000101, 'wfDemo', '工作流演示单', 'meta_wf_demo', 'demo_id', 'del_flag', '0', 1773000000000000201, NULL, 'workflowGuard', 'W1 E2E 测试主对象', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object WHERE api_code='wfDemo');

INSERT INTO meta_object (object_id, api_code, object_name, table_name, pk_column, logic_delete_column, status, published_version_id, draft_version_id, record_handlers, remark, del_flag, create_time)
SELECT 1773000000000000102, 'wfDemoLine', '工作流演示明细', 'meta_wf_demo_line', 'line_id', 'del_flag', '0', 1773000000000000202, NULL, NULL, 'W1 E2E 测试子对象', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object WHERE api_code='wfDemoLine');

INSERT INTO meta_object_version (version_id, object_id, version_no, publish_status, based_on_version_id, published_at, remark, del_flag, create_time)
SELECT 1773000000000000201, 1773000000000000101, 1, 'published', NULL, NOW(), 'W1 E2E', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object_version WHERE version_id=1773000000000000201);
INSERT INTO meta_object_version (version_id, object_id, version_no, publish_status, based_on_version_id, published_at, remark, del_flag, create_time)
SELECT 1773000000000000202, 1773000000000000102, 1, 'published', NULL, NOW(), 'W1 E2E', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object_version WHERE version_id=1773000000000000202);

-- fields main
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001101, 1773000000000000201, 'demoId', 'demo_id', '主键', 'long', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 0, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001101);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001102, 1773000000000000201, 'demoCode', 'demo_code', '单号', 'string', 'input', NULL, NULL, NULL, NULL, '1', '1', '1', '1', '1', '0', NULL, 10, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001102);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001103, 1773000000000000201, 'demoTitle', 'demo_title', '标题', 'string', 'input', NULL, NULL, NULL, NULL, '1', '1', '1', '1', '1', '0', NULL, 20, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001103);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001104, 1773000000000000201, 'amount', 'amount', '金额', 'decimal', 'number', NULL, NULL, NULL, NULL, '0', '0', '0', '1', '1', '0', NULL, 30, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001104);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001105, 1773000000000000201, 'remark', 'remark', '备注', 'string', 'textarea', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 40, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001105);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001106, 1773000000000000201, 'wfStatus', 'wf_status', '审批状态', 'string', 'input', NULL, NULL, NULL, NULL, '0', '1', '0', '1', '1', '0', 'draft', 50, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001106);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001107, 1773000000000000201, 'wfFlowCode', 'wf_flow_code', '流程编码', 'string', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 60, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001107);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001108, 1773000000000000201, 'wfInstanceId', 'wf_instance_id', '实例ID', 'long', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 70, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001108);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001109, 1773000000000000201, 'status', 'status', '启停', 'string', 'radio', NULL, NULL, NULL, NULL, '0', '0', '0', '1', '1', '0', '0', 80, '{"options":[{"l":"正常","v":"0"},{"l":"停用","v":"1"}]}' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001109);

-- fields line
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001201, 1773000000000000202, 'lineId', 'line_id', '明细ID', 'long', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 0, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001201);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001202, 1773000000000000202, 'demoId', 'demo_id', '主单ID', 'long', 'metaPicker', NULL, NULL, 'wfDemo', 'demoTitle', '1', '1', '0', '1', '1', '0', NULL, 10, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001202);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001203, 1773000000000000202, 'lineName', 'line_name', '明细名', 'string', 'input', NULL, NULL, NULL, NULL, '1', '1', '0', '1', '1', '0', NULL, 20, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001203);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001204, 1773000000000000202, 'qty', 'qty', '数量', 'decimal', 'number', NULL, NULL, NULL, NULL, '0', '0', '0', '1', '1', '0', '1', 30, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001204);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001205, 1773000000000000202, 'remark', 'remark', '备注', 'string', 'textarea', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 40, NULL FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001205);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1773000000000001206, 1773000000000000202, 'status', 'status', '启停', 'string', 'radio', NULL, NULL, NULL, NULL, '0', '0', '0', '1', '1', '0', '0', 50, '{"options":[{"l":"正常","v":"0"},{"l":"停用","v":"1"}]}' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1773000000000001206);

-- relation parent -> child (for lock + relatedList)
INSERT INTO meta_relation (relation_id, version_id, relation_code, target_api_code, relation_type, local_field, target_field, order_num, remark)
SELECT 1773000000000002101, 1773000000000000201, 'lines', 'wfDemoLine', 'oneToMany', 'demoId', 'demoId', 1, 'W1 子表锁'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_relation WHERE relation_id=1773000000000002101);

-- action workflowSubmit
INSERT INTO meta_action (action_id, version_id, action_code, action_name, action_type, handler_key, perm_suffix, order_num, remark, ext_json)
SELECT 1773000000000004101, 1773000000000000201, 'submitApprove', '提交审批', 'button', 'workflowSubmit', 'edit', 1, 'W1 E2E', '{"flowCode":"wf_demo_approve"}'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_action WHERE action_id=1773000000000004101);

-- views
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1773000000000003101, 1773000000000000201, 'defaultList', 'list',
 '{"version":1,"columns":["demoCode","demoTitle","amount","wfStatus","status"]}', '列表'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1773000000000003101);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1773000000000003102, 1773000000000000201, 'defaultForm', 'form',
 '{"version":1,"blocks":[{"code":"main","title":"基本信息","type":"tabs","tabs":[{"code":"base","title":"基础","groups":[{"code":"g1","title":"单据","fields":["demoCode","demoTitle","amount","remark","wfStatus"]}]}]},{"code":"lines","title":"明细","type":"relatedList","apiCode":"wfDemoLine","foreignField":"demoId","localField":"demoId","inlineEdit":true,"titleField":"lineName"}]}',
 '表单含明细'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1773000000000003102);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1773000000000003201, 1773000000000000202, 'defaultList', 'list',
 '{"version":1,"columns":["demoId","lineName","qty","status"]}', '明细列表'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1773000000000003201);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1773000000000003202, 1773000000000000202, 'defaultForm', 'form',
 '{"version":1,"blocks":[{"code":"main","title":"明细","type":"form","groups":[{"code":"g1","title":"行","fields":["demoId","lineName","qty","remark","status"]}]}]}',
 '明细表单'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1773000000000003202);

-- menus
INSERT INTO sys_menu SELECT 1771000000000000130,'工作流演示(Meta)',1771000000000000100,4,'wfDemo','metabiz/runtime/index','{"apiCode":"wfDemo"}','N','Y','C','0','0','metabiz:wfDemo:list','documentation','','',1761000000000000103,1761100000000000001,NOW(),null,null,'W1 E2E' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000130);
INSERT INTO sys_menu SELECT 1771000000000000131,'查询',1771000000000000130,1,'','','','N','Y','F','0','0','metabiz:wfDemo:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000131);
INSERT INTO sys_menu SELECT 1771000000000000132,'新增',1771000000000000130,2,'','','','N','Y','F','0','0','metabiz:wfDemo:add','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000132);
INSERT INTO sys_menu SELECT 1771000000000000133,'修改',1771000000000000130,3,'','','','N','Y','F','0','0','metabiz:wfDemo:edit','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000133);
INSERT INTO sys_menu SELECT 1771000000000000134,'删除',1771000000000000130,4,'','','','N','Y','F','0','0','metabiz:wfDemo:remove','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000134);

INSERT INTO sys_menu SELECT 1771000000000000140,'工作流演示明细(Meta)',1771000000000000100,5,'wfDemoLine','metabiz/runtime/index','{"apiCode":"wfDemoLine"}','N','Y','C','0','0','metabiz:wfDemoLine:list','list','','',1761000000000000103,1761100000000000001,NOW(),null,null,'W1 E2E 子表' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000140);
INSERT INTO sys_menu SELECT 1771000000000000141,'查询',1771000000000000140,1,'','','','N','Y','F','0','0','metabiz:wfDemoLine:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000141);
INSERT INTO sys_menu SELECT 1771000000000000142,'新增',1771000000000000140,2,'','','','N','Y','F','0','0','metabiz:wfDemoLine:add','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000142);
INSERT INTO sys_menu SELECT 1771000000000000143,'修改',1771000000000000140,3,'','','','N','Y','F','0','0','metabiz:wfDemoLine:edit','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000143);
INSERT INTO sys_menu SELECT 1771000000000000144,'删除',1771000000000000140,4,'','','','N','Y','F','0','0','metabiz:wfDemoLine:remove','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000144);

INSERT INTO sys_role_menu (role_id, menu_id) SELECT 1761300000000000001, m.menu_id FROM (
  SELECT 1771000000000000130 menu_id UNION ALL SELECT 1771000000000000131 UNION ALL SELECT 1771000000000000132 UNION ALL SELECT 1771000000000000133 UNION ALL SELECT 1771000000000000134
  UNION ALL SELECT 1771000000000000140 UNION ALL SELECT 1771000000000000141 UNION ALL SELECT 1771000000000000142 UNION ALL SELECT 1771000000000000143 UNION ALL SELECT 1771000000000000144
) m WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id=1761300000000000001 AND rm.menu_id=m.menu_id);
