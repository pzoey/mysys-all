-- MetaBiz 一期
SET NAMES utf8mb4;

DROP TABLE IF EXISTS meta_view;
DROP TABLE IF EXISTS meta_action;
DROP TABLE IF EXISTS meta_relation;
DROP TABLE IF EXISTS meta_field;
DROP TABLE IF EXISTS meta_object_version;
DROP TABLE IF EXISTS meta_object;

CREATE TABLE meta_object (
  object_id bigint NOT NULL,
  api_code varchar(64) NOT NULL,
  object_name varchar(100) NOT NULL,
  table_name varchar(64) NOT NULL,
  pk_column varchar(64) NOT NULL DEFAULT 'id',
  logic_delete_column varchar(64) DEFAULT 'del_flag',
  logic_delete_value varchar(8) DEFAULT '1',
  logic_not_delete_value varchar(8) DEFAULT '0',
  status char(1) NOT NULL DEFAULT '0',
  published_version_id bigint DEFAULT NULL,
  draft_version_id bigint DEFAULT NULL,
  record_handlers varchar(500) DEFAULT NULL,
  remark varchar(500) DEFAULT NULL,
  del_flag char(1) NOT NULL DEFAULT '0',
  create_dept bigint DEFAULT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT NULL,
  PRIMARY KEY (object_id),
  UNIQUE KEY uk_meta_object_api_code (api_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz object';

CREATE TABLE meta_object_version (
  version_id bigint NOT NULL,
  object_id bigint NOT NULL,
  version_no int NOT NULL,
  publish_status varchar(16) NOT NULL,
  based_on_version_id bigint DEFAULT NULL,
  published_at datetime DEFAULT NULL,
  published_by bigint DEFAULT NULL,
  remark varchar(500) DEFAULT NULL,
  del_flag char(1) NOT NULL DEFAULT '0',
  create_dept bigint DEFAULT NULL,
  create_by bigint DEFAULT NULL,
  create_time datetime DEFAULT NULL,
  update_by bigint DEFAULT NULL,
  update_time datetime DEFAULT NULL,
  PRIMARY KEY (version_id),
  KEY idx_meta_ver_obj (object_id, publish_status),
  UNIQUE KEY uk_meta_ver_obj_no (object_id, version_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz object version';

CREATE TABLE meta_field (
  field_id bigint NOT NULL,
  version_id bigint NOT NULL,
  field_code varchar(64) NOT NULL,
  column_name varchar(64) DEFAULT NULL,
  field_label varchar(100) NOT NULL,
  data_type varchar(32) NOT NULL DEFAULT 'string',
  widget varchar(64) NOT NULL DEFAULT 'input',
  handler_key varchar(64) DEFAULT NULL,
  dict_type varchar(64) DEFAULT NULL,
  ref_api_code varchar(64) DEFAULT NULL,
  ref_label_field varchar(64) DEFAULT NULL,
  required_flag char(1) NOT NULL DEFAULT '0',
  searchable char(1) NOT NULL DEFAULT '0',
  sortable char(1) NOT NULL DEFAULT '0',
  list_show char(1) NOT NULL DEFAULT '1',
  form_show char(1) NOT NULL DEFAULT '1',
  virtual_flag char(1) NOT NULL DEFAULT '0',
  default_value varchar(200) DEFAULT NULL,
  order_num int NOT NULL DEFAULT 0,
  ext_json varchar(2000) DEFAULT NULL,
  remark varchar(500) DEFAULT NULL,
  PRIMARY KEY (field_id),
  UNIQUE KEY uk_meta_field_ver_code (version_id, field_code),
  KEY idx_meta_field_ver (version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz field';

CREATE TABLE meta_relation (
  relation_id bigint NOT NULL,
  version_id bigint NOT NULL,
  relation_code varchar(64) NOT NULL,
  target_api_code varchar(64) NOT NULL,
  relation_type varchar(32) NOT NULL DEFAULT 'ref',
  local_field varchar(64) NOT NULL,
  target_field varchar(64) NOT NULL,
  order_num int NOT NULL DEFAULT 0,
  remark varchar(500) DEFAULT NULL,
  PRIMARY KEY (relation_id),
  UNIQUE KEY uk_meta_rel_ver_code (version_id, relation_code),
  KEY idx_meta_rel_ver (version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz relation';

CREATE TABLE meta_action (
  action_id bigint NOT NULL,
  version_id bigint NOT NULL,
  action_code varchar(64) NOT NULL,
  action_name varchar(100) NOT NULL,
  action_type varchar(32) NOT NULL DEFAULT 'custom',
  handler_key varchar(64) DEFAULT NULL,
  perm_suffix varchar(64) DEFAULT NULL,
  order_num int NOT NULL DEFAULT 0,
  remark varchar(500) DEFAULT NULL,
  PRIMARY KEY (action_id),
  UNIQUE KEY uk_meta_act_ver_code (version_id, action_code),
  KEY idx_meta_act_ver (version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz action';

CREATE TABLE meta_view (
  view_id bigint NOT NULL,
  version_id bigint NOT NULL,
  view_code varchar(64) NOT NULL,
  view_type varchar(32) NOT NULL,
  layout_json mediumtext,
  remark varchar(500) DEFAULT NULL,
  PRIMARY KEY (view_id),
  UNIQUE KEY uk_meta_view_ver_code (version_id, view_code),
  KEY idx_meta_view_ver (version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz view';

-- ========== 种子：三对象（已发布 v1）==========
-- object
INSERT INTO meta_object (object_id, api_code, object_name, table_name, pk_column, logic_delete_column, status, published_version_id, draft_version_id, record_handlers, remark, del_flag, create_time)
SELECT 1770000000000000101, 'baseFeatureGroup', '物料大类', 'base_feature_group', 'group_id', 'del_flag', '0', 1770000000000000201, NULL, NULL, 'metabiz种子', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object WHERE api_code='baseFeatureGroup');

INSERT INTO meta_object (object_id, api_code, object_name, table_name, pk_column, logic_delete_column, status, published_version_id, draft_version_id, record_handlers, remark, del_flag, create_time)
SELECT 1770000000000000102, 'baseItem', '品号', 'base_item', 'item_id', 'del_flag', '0', 1770000000000000202, NULL, NULL, 'metabiz种子', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object WHERE api_code='baseItem');

INSERT INTO meta_object (object_id, api_code, object_name, table_name, pk_column, logic_delete_column, status, published_version_id, draft_version_id, record_handlers, remark, del_flag, create_time)
SELECT 1770000000000000103, 'baseBom', 'BOM', 'base_bom', 'bom_id', 'del_flag', '0', 1770000000000000203, NULL, 'bomGuard', 'metabiz种子；校验父子', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object WHERE api_code='baseBom');

-- versions published
INSERT INTO meta_object_version (version_id, object_id, version_no, publish_status, based_on_version_id, published_at, remark, del_flag, create_time)
SELECT 1770000000000000201, 1770000000000000101, 1, 'published', NULL, NOW(), '一期种子', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object_version WHERE version_id=1770000000000000201);
INSERT INTO meta_object_version (version_id, object_id, version_no, publish_status, based_on_version_id, published_at, remark, del_flag, create_time)
SELECT 1770000000000000202, 1770000000000000102, 1, 'published', NULL, NOW(), '一期种子', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object_version WHERE version_id=1770000000000000202);
INSERT INTO meta_object_version (version_id, object_id, version_no, publish_status, based_on_version_id, published_at, remark, del_flag, create_time)
SELECT 1770000000000000203, 1770000000000000103, 1, 'published', NULL, NOW(), '一期种子', '0', NOW()
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_object_version WHERE version_id=1770000000000000203);

-- helper note: fields inserted below only if version has no fields yet

-- fields featureGroup
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001101, 1770000000000000201, 'groupId', 'group_id', '大类ID', 'long', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001101);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001102, 1770000000000000201, 'groupCode', 'group_code', '大类编码', 'string', 'input', NULL, NULL, NULL, NULL, '1', '1', '1', '1', '1', '0', NULL, 10, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001102);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001103, 1770000000000000201, 'groupName', 'group_name', '大类名称', 'string', 'input', NULL, NULL, NULL, NULL, '1', '1', '1', '1', '1', '0', NULL, 20, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001103);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001104, 1770000000000000201, 'orderNum', 'order_num', '排序', 'long', 'number', NULL, NULL, NULL, NULL, '0', '0', '1', '1', '1', '0', '0', 30, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001104);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001105, 1770000000000000201, 'status', 'status', '状态', 'string', 'radio', NULL, NULL, NULL, NULL, '0', '1', '0', '1', '1', '0', '0', 40, '{"options":[{"l":"正常","v":"0"},{"l":"停用","v":"1"}]}'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001105);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001106, 1770000000000000201, 'remark', 'remark', '备注', 'string', 'textarea', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 50, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001106);
-- fields item
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001201, 1770000000000000202, 'itemId', 'item_id', '品号ID', 'long', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001201);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001202, 1770000000000000202, 'itemCode', 'item_code', '品号编码', 'string', 'input', NULL, NULL, NULL, NULL, '1', '1', '1', '1', '1', '0', NULL, 10, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001202);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001203, 1770000000000000202, 'itemName', 'item_name', '品名', 'string', 'input', NULL, NULL, NULL, NULL, '1', '1', '1', '1', '1', '0', NULL, 20, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001203);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001204, 1770000000000000202, 'featureGroupId', 'feature_group_id', '物料大类', 'long', 'metaPicker', NULL, NULL, 'baseFeatureGroup', 'groupName', '0', '1', '0', '1', '1', '0', NULL, 30, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001204);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001205, 1770000000000000202, 'spec', 'spec', '规格', 'string', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '1', '1', '0', NULL, 40, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001205);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001206, 1770000000000000202, 'summary', 'summary', '摘要', 'string', 'textarea', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 50, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001206);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001207, 1770000000000000202, 'unit', 'unit', '单位', 'string', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '1', '1', '0', NULL, 60, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001207);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001208, 1770000000000000202, 'lengthMm', 'length_mm', '长(mm)', 'decimal', 'number', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 70, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001208);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001209, 1770000000000000202, 'widthMm', 'width_mm', '宽(mm)', 'decimal', 'number', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 80, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001209);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001210, 1770000000000000202, 'heightMm', 'height_mm', '高(mm)', 'decimal', 'number', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 90, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001210);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001211, 1770000000000000202, 'weightKg', 'weight_kg', '重(kg)', 'decimal', 'number', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 100, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001211);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001212, 1770000000000000202, 'coverOssId', 'cover_oss_id', '主图OSS', 'long', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 110, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001212);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001213, 1770000000000000202, 'imageOssIds', NULL, '相册', 'string', 'slot:itemAlbum', 'itemAlbum', NULL, NULL, NULL, '0', '0', '0', '0', '1', '1', NULL, 120, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001213);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001214, 1770000000000000202, 'status', 'status', '状态', 'string', 'radio', NULL, NULL, NULL, NULL, '0', '1', '0', '1', '1', '0', '0', 130, '{"options":[{"l":"正常","v":"0"},{"l":"停用","v":"1"}]}'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001214);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001215, 1770000000000000202, 'remark', 'remark', '备注', 'string', 'textarea', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 140, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001215);
-- fields bom
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001301, 1770000000000000203, 'bomId', 'bom_id', 'BOM ID', 'long', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '0', '0', NULL, 0, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001301);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001302, 1770000000000000203, 'parentItemId', 'parent_item_id', '父品号', 'long', 'metaPicker', NULL, NULL, 'baseItem', 'itemName', '1', '1', '0', '1', '1', '0', NULL, 10, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001302);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001303, 1770000000000000203, 'childItemId', 'child_item_id', '子品号', 'long', 'metaPicker', NULL, NULL, 'baseItem', 'itemName', '1', '1', '0', '1', '1', '0', NULL, 20, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001303);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001304, 1770000000000000203, 'quantity', 'quantity', '用量', 'decimal', 'number', NULL, NULL, NULL, NULL, '1', '0', '0', '1', '1', '0', '1', 30, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001304);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001305, 1770000000000000203, 'unit', 'unit', '单位', 'string', 'input', NULL, NULL, NULL, NULL, '0', '0', '0', '1', '1', '0', NULL, 40, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001305);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001306, 1770000000000000203, 'orderNum', 'order_num', '排序', 'long', 'number', NULL, NULL, NULL, NULL, '0', '0', '1', '1', '1', '0', '0', 50, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001306);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001307, 1770000000000000203, 'status', 'status', '状态', 'string', 'radio', NULL, NULL, NULL, NULL, '0', '1', '0', '1', '1', '0', '0', 60, '{"options":[{"l":"正常","v":"0"},{"l":"停用","v":"1"}]}'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001307);
INSERT INTO meta_field (field_id, version_id, field_code, column_name, field_label, data_type, widget, handler_key, dict_type, ref_api_code, ref_label_field, required_flag, searchable, sortable, list_show, form_show, virtual_flag, default_value, order_num, ext_json)
SELECT 1770000000000001308, 1770000000000000203, 'remark', 'remark', '备注', 'string', 'textarea', NULL, NULL, NULL, NULL, '0', '0', '0', '0', '1', '0', NULL, 70, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_field WHERE field_id=1770000000000001308);

INSERT INTO meta_relation (relation_id, version_id, relation_code, target_api_code, relation_type, local_field, target_field, order_num, remark)
SELECT 1770000000000002101, 1770000000000000202, 'featureGroup', 'baseFeatureGroup', 'ref', 'featureGroupId', 'groupId', 1, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_relation WHERE relation_id=1770000000000002101);
INSERT INTO meta_relation (relation_id, version_id, relation_code, target_api_code, relation_type, local_field, target_field, order_num, remark)
SELECT 1770000000000002102, 1770000000000000203, 'parentItem', 'baseItem', 'ref', 'parentItemId', 'itemId', 1, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_relation WHERE relation_id=1770000000000002102);
INSERT INTO meta_relation (relation_id, version_id, relation_code, target_api_code, relation_type, local_field, target_field, order_num, remark)
SELECT 1770000000000002103, 1770000000000000203, 'childItem', 'baseItem', 'ref', 'childItemId', 'itemId', 2, NULL
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_relation WHERE relation_id=1770000000000002103);


INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1770000000000003101, 1770000000000000201, 'defaultList', 'list', NULL, '默认列表' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1770000000000003101);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1770000000000003102, 1770000000000000201, 'defaultForm', 'form', NULL, '默认表单' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1770000000000003102);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1770000000000003201, 1770000000000000202, 'defaultList', 'list', NULL, '默认列表' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1770000000000003201);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1770000000000003202, 1770000000000000202, 'defaultForm', 'form', NULL, '默认表单' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1770000000000003202);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1770000000000003301, 1770000000000000203, 'defaultList', 'list', NULL, '默认列表' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1770000000000003301);
INSERT INTO meta_view (view_id, version_id, view_code, view_type, layout_json, remark)
SELECT 1770000000000003302, 1770000000000000203, 'defaultForm', 'form', NULL, '默认表单' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_view WHERE view_id=1770000000000003302);


INSERT INTO meta_action (action_id, version_id, action_code, action_name, action_type, handler_key, perm_suffix, order_num, remark)
SELECT 1770000000000004101, 1770000000000000202, 'refreshAlbum', '刷新相册缓存展示', 'custom', 'itemAlbumRefresh', 'edit', 1, '可选；一期主要走字段 handler'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM meta_action WHERE action_id=1770000000000004101);


-- MetaBiz 壳菜单（与手写 base 并存；菜单只传 apiCode）
INSERT INTO sys_menu SELECT 1771000000000000100,'MetaBiz基础数据',0,3,'metabiz',NULL,'','N','Y','M','0','0','','component','','',1761000000000000103,1761100000000000001,NOW(),null,null,'MetaBiz一期壳：仅传 apiCode' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000100);

INSERT INTO sys_menu SELECT 1771000000000000101,'物料大类(Meta)',1771000000000000100,1,'featureGroup','metabiz/runtime/index','{"apiCode":"baseFeatureGroup"}','N','Y','C','0','0','metabiz:baseFeatureGroup:list','list','','',1761000000000000103,1761100000000000001,NOW(),null,null,'metabiz壳' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000101);
INSERT INTO sys_menu SELECT 1771000000000000102,'查询',1771000000000000101,1,'','','','N','Y','F','0','0','metabiz:baseFeatureGroup:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000102);
INSERT INTO sys_menu SELECT 1771000000000000103,'新增',1771000000000000101,2,'','','','N','Y','F','0','0','metabiz:baseFeatureGroup:add','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000103);
INSERT INTO sys_menu SELECT 1771000000000000104,'修改',1771000000000000101,3,'','','','N','Y','F','0','0','metabiz:baseFeatureGroup:edit','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000104);
INSERT INTO sys_menu SELECT 1771000000000000105,'删除',1771000000000000101,4,'','','','N','Y','F','0','0','metabiz:baseFeatureGroup:remove','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000105);

INSERT INTO sys_menu SELECT 1771000000000000110,'品号(Meta)',1771000000000000100,2,'item','metabiz/runtime/index','{"apiCode":"baseItem"}','N','Y','C','0','0','metabiz:baseItem:list','list','','',1761000000000000103,1761100000000000001,NOW(),null,null,'metabiz壳+相册slot' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000110);
INSERT INTO sys_menu SELECT 1771000000000000111,'查询',1771000000000000110,1,'','','','N','Y','F','0','0','metabiz:baseItem:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000111);
INSERT INTO sys_menu SELECT 1771000000000000112,'新增',1771000000000000110,2,'','','','N','Y','F','0','0','metabiz:baseItem:add','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000112);
INSERT INTO sys_menu SELECT 1771000000000000113,'修改',1771000000000000110,3,'','','','N','Y','F','0','0','metabiz:baseItem:edit','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000113);
INSERT INTO sys_menu SELECT 1771000000000000114,'删除',1771000000000000110,4,'','','','N','Y','F','0','0','metabiz:baseItem:remove','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000114);

INSERT INTO sys_menu SELECT 1771000000000000120,'BOM(Meta)',1771000000000000100,3,'bom','metabiz/runtime/index','{"apiCode":"baseBom"}','N','Y','C','0','0','metabiz:baseBom:list','list','','',1761000000000000103,1761100000000000001,NOW(),null,null,'metabiz壳+bomGuard' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000120);
INSERT INTO sys_menu SELECT 1771000000000000121,'查询',1771000000000000120,1,'','','','N','Y','F','0','0','metabiz:baseBom:query','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000121);
INSERT INTO sys_menu SELECT 1771000000000000122,'新增',1771000000000000120,2,'','','','N','Y','F','0','0','metabiz:baseBom:add','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000122);
INSERT INTO sys_menu SELECT 1771000000000000123,'修改',1771000000000000120,3,'','','','N','Y','F','0','0','metabiz:baseBom:edit','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000123);
INSERT INTO sys_menu SELECT 1771000000000000124,'删除',1771000000000000120,4,'','','','N','Y','F','0','0','metabiz:baseBom:remove','#','','',1761000000000000103,1761100000000000001,NOW(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1771000000000000124);

