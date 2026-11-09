-- MetaBiz 二期：布局种子 + 记录范围 + 字段权限示例
SET NAMES utf8mb4;

SET @col_exists := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'meta_object' AND COLUMN_NAME = 'record_scope'
);
SET @ddl := IF(@col_exists = 0,
  'ALTER TABLE meta_object ADD COLUMN record_scope varchar(32) NOT NULL DEFAULT ''none'' COMMENT ''record scope none/self/dept'' AFTER record_handlers',
  'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE meta_field SET ext_json = '{"editRoles":["superadmin"],"viewRoles":["*"]}'
WHERE field_code = 'remark' AND version_id = 1770000000000000202
  AND (ext_json IS NULL OR ext_json NOT LIKE '%editRoles%');

UPDATE meta_view SET layout_json = '{"version": 1, "columns": ["groupCode", "groupName", "orderNum", "status"]}' WHERE view_id = 1770000000000003101;
UPDATE meta_view SET layout_json = '{"version": 1, "blocks": [{"code": "main", "title": "基本信息", "type": "tabs", "tabs": [{"code": "base", "title": "基础", "groups": [{"code": "id", "title": "标识", "fields": ["groupCode", "groupName", "orderNum", "status"]}, {"code": "more", "title": "其它", "fields": ["remark"]}]}]}]}' WHERE view_id = 1770000000000003102;
UPDATE meta_view SET layout_json = '{"version": 1, "columns": ["itemCode", "itemName", "featureGroupId", "unit", "status", "coverOssId"]}' WHERE view_id = 1770000000000003201;
UPDATE meta_view SET layout_json = '{"version": 1, "blocks": [{"code": "main", "title": "品号信息", "type": "tabs", "tabs": [{"code": "base", "title": "基础", "groups": [{"code": "id", "title": "标识", "fields": ["itemCode", "itemName", "featureGroupId", "unit", "status"]}, {"code": "spec", "title": "规格尺寸", "fields": ["spec", "summary", "lengthMm", "widthMm", "heightMm", "weightKg"]}]}, {"code": "album", "title": "相册", "groups": [{"code": "imgs", "title": "图片", "fields": ["imageOssIds"], "components": [{"slot": "itemAlbum", "field": "imageOssIds"}]}]}, {"code": "more", "title": "备注", "groups": [{"code": "r", "title": "备注", "fields": ["remark"]}]}]}, {"code": "bomRel", "title": "BOM组成", "type": "relatedList", "apiCode": "baseBom", "foreignField": "parentItemId", "localField": "itemId", "inlineEdit": true, "titleField": "childItemId"}]}' WHERE view_id = 1770000000000003202;
UPDATE meta_view SET layout_json = '{"version": 1, "columns": ["parentItemId", "childItemId", "quantity", "unit", "orderNum", "status"]}' WHERE view_id = 1770000000000003301;
UPDATE meta_view SET layout_json = '{"version": 1, "blocks": [{"code": "main", "title": "BOM行", "type": "tabs", "tabs": [{"code": "base", "title": "组成", "groups": [{"code": "rel", "title": "父子品号", "fields": ["parentItemId", "childItemId", "quantity", "unit", "orderNum", "status"]}, {"code": "more", "title": "备注", "fields": ["remark"]}]}]}]}' WHERE view_id = 1770000000000003302;

UPDATE meta_object SET record_scope = 'none' WHERE api_code IN ('baseFeatureGroup','baseItem','baseBom');
