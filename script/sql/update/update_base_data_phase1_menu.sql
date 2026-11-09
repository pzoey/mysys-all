-- 基础数据管理一期菜单（MySQL）
-- 目录：基础数据管理；页面：物料大类 / 品号 / BOM
-- 超管自动可见全部菜单，无需写入 sys_role_menu。

-- 一级目录
INSERT INTO sys_menu
SELECT 1761500000000000100, '基础数据管理', 0, 2, 'base', NULL, '', 'N', 'Y', 'M', '0', '0', '', 'dictionary', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '基础数据（物料/BOM），补充 ERP / 偏 PDM'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000100);

-- 物料大类
INSERT INTO sys_menu
SELECT 1761500000000000101, '物料大类', 1761500000000000100, 1, 'featureGroup', 'base/featureGroup/index', '', 'N', 'Y', 'C', '0', '0', 'base:featureGroup:list', 'list', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'ERP FEATURE_GROUP'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000101);

INSERT INTO sys_menu SELECT 1761500000000000102, '大类查询', 1761500000000000101, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:featureGroup:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000102);
INSERT INTO sys_menu SELECT 1761500000000000103, '大类新增', 1761500000000000101, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:featureGroup:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000103);
INSERT INTO sys_menu SELECT 1761500000000000104, '大类修改', 1761500000000000101, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:featureGroup:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000104);
INSERT INTO sys_menu SELECT 1761500000000000105, '大类删除', 1761500000000000101, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:featureGroup:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000105);

-- 品号
INSERT INTO sys_menu
SELECT 1761500000000000110, '品号', 1761500000000000100, 2, 'item', 'base/item/index', '', 'N', 'Y', 'C', '0', '0', 'base:item:list', 'component', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'ERP ITEM / 相册关系'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000110);

INSERT INTO sys_menu SELECT 1761500000000000111, '品号查询', 1761500000000000110, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:item:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000111);
INSERT INTO sys_menu SELECT 1761500000000000112, '品号新增', 1761500000000000110, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:item:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000112);
INSERT INTO sys_menu SELECT 1761500000000000113, '品号修改', 1761500000000000110, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:item:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000113);
INSERT INTO sys_menu SELECT 1761500000000000114, '品号删除', 1761500000000000110, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:item:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000114);

-- BOM
INSERT INTO sys_menu
SELECT 1761500000000000120, 'BOM', 1761500000000000100, 3, 'bom', 'base/bom/index', '', 'N', 'Y', 'C', '0', '0', 'base:bom:list', 'tree', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'ERP BOM 物料组成'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000120);

INSERT INTO sys_menu SELECT 1761500000000000121, 'BOM查询', 1761500000000000120, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:bom:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000121);
INSERT INTO sys_menu SELECT 1761500000000000122, 'BOM新增', 1761500000000000120, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:bom:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000122);
INSERT INTO sys_menu SELECT 1761500000000000123, 'BOM修改', 1761500000000000120, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:bom:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000123);
INSERT INTO sys_menu SELECT 1761500000000000124, 'BOM删除', 1761500000000000120, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'base:bom:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 1761500000000000124);
