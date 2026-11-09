-- MetaBiz 业务对象多布局（2026-11-09）
-- 约定：同一 version_id + view_type 有且仅一个 is_default='1'；种子 view_code 可用 defaultList/defaultForm/defaultDetail。
-- 分配表 meta_view_assign：同一版本下 (role_id, view_type) 唯一；未分配走该类型默认视图。

ALTER TABLE meta_view
  ADD COLUMN is_default char(1) NOT NULL DEFAULT '0' COMMENT '是否该 view_type 默认视图(0否1是)' AFTER view_type;

-- 现有 defaultList / defaultForm 标为默认
UPDATE meta_view SET is_default = '1'
WHERE view_code IN ('defaultList', 'defaultForm')
  AND (is_default IS NULL OR is_default = '0');

-- 若同类型已有其它 is_default，保持 default* 优先：先清再标
UPDATE meta_view v
  INNER JOIN (
    SELECT version_id, view_type FROM meta_view
    WHERE view_code IN ('defaultList', 'defaultForm', 'defaultDetail')
  ) d ON v.version_id = d.version_id AND v.view_type = d.view_type
SET v.is_default = CASE WHEN v.view_code IN ('defaultList', 'defaultForm', 'defaultDetail') THEN '1' ELSE '0' END;

-- 补默认 detail：从同版本 defaultForm（或任意 form 默认）复制 layout
INSERT INTO meta_view (view_id, version_id, view_code, view_type, is_default, layout_json, remark)
SELECT
  -- 稳定派生 id：version_id 基础上偏置（若冲突则后续手工处理）
  (v.version_id + 900000) AS view_id,
  v.version_id,
  'defaultDetail',
  'detail',
  '1',
  v.layout_json,
  '默认详情（自 defaultForm 复制，运行时只读）'
FROM meta_view v
WHERE v.view_code = 'defaultForm'
  AND NOT EXISTS (
    SELECT 1 FROM meta_view x WHERE x.version_id = v.version_id AND x.view_code = 'defaultDetail'
  );

-- 若无 defaultForm 但有 is_default form，也补 detail
INSERT INTO meta_view (view_id, version_id, view_code, view_type, is_default, layout_json, remark)
SELECT
  (v.version_id + 900001),
  v.version_id,
  'defaultDetail',
  'detail',
  '1',
  v.layout_json,
  '默认详情（自默认 form 复制，运行时只读）'
FROM meta_view v
WHERE v.view_type = 'form' AND v.is_default = '1'
  AND NOT EXISTS (
    SELECT 1 FROM meta_view x WHERE x.version_id = v.version_id AND x.view_code = 'defaultDetail'
  );

CREATE TABLE IF NOT EXISTS meta_view_assign (
  assign_id bigint NOT NULL,
  version_id bigint NOT NULL,
  role_id bigint NOT NULL,
  view_type varchar(32) NOT NULL COMMENT 'list/form/detail',
  view_code varchar(64) NOT NULL,
  remark varchar(500) DEFAULT NULL,
  PRIMARY KEY (assign_id),
  UNIQUE KEY uk_meta_view_assign (version_id, role_id, view_type),
  KEY idx_meta_view_assign_ver (version_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MetaBiz 角色视图分配';
