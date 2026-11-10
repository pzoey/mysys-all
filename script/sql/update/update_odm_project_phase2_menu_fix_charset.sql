-- ODM 菜单中文名乱码修复（可重复执行）
-- 原因：导入时客户端未用 utf8mb4，UTF-8 字节被按 latin1/cp1252 再编码入库
-- 用法：mysql --default-character-set=utf8mb4 -uroot -p ry-vue < 本文件
SET NAMES utf8mb4;

UPDATE sys_menu SET menu_name='线索任务', order_num=4, update_time=sysdate() WHERE menu_id=1761600000000000110;
UPDATE sys_menu SET menu_name='线索任务跟进', order_num=5, update_time=sysdate() WHERE menu_id=1761600000000000120;
UPDATE sys_menu SET menu_name='线索任务查询', update_time=sysdate() WHERE menu_id=1761600000000000111;
UPDATE sys_menu SET menu_name='线索任务新增', update_time=sysdate() WHERE menu_id=1761600000000000112;
UPDATE sys_menu SET menu_name='线索任务修改', update_time=sysdate() WHERE menu_id=1761600000000000113;
UPDATE sys_menu SET menu_name='线索任务删除', update_time=sysdate() WHERE menu_id=1761600000000000114;
UPDATE sys_menu SET menu_name='跟进查询', update_time=sysdate() WHERE menu_id=1761600000000000121;
UPDATE sys_menu SET menu_name='跟进新增', update_time=sysdate() WHERE menu_id=1761600000000000122;
UPDATE sys_menu SET menu_name='跟进修改', update_time=sysdate() WHERE menu_id=1761600000000000123;
UPDATE sys_menu SET menu_name='跟进删除', update_time=sysdate() WHERE menu_id=1761600000000000124;
UPDATE sys_menu SET menu_name='ODM项目管理', update_time=sysdate() WHERE menu_id=1761600000000000100;
UPDATE sys_menu SET menu_name='项目', update_time=sysdate() WHERE menu_id=1761600000000000101;
UPDATE sys_menu SET menu_name='项目查询', update_time=sysdate() WHERE menu_id=1761600000000000102;
UPDATE sys_menu SET menu_name='项目新增', update_time=sysdate() WHERE menu_id=1761600000000000103;
UPDATE sys_menu SET menu_name='项目修改', update_time=sysdate() WHERE menu_id=1761600000000000104;
UPDATE sys_menu SET menu_name='项目删除', update_time=sysdate() WHERE menu_id=1761600000000000105;
UPDATE sys_menu SET menu_name='线索任务', update_time=sysdate() WHERE menu_id=1761600000000000110;
UPDATE sys_menu SET menu_name='线索任务查询', update_time=sysdate() WHERE menu_id=1761600000000000111;
UPDATE sys_menu SET menu_name='线索任务新增', update_time=sysdate() WHERE menu_id=1761600000000000112;
UPDATE sys_menu SET menu_name='线索任务修改', update_time=sysdate() WHERE menu_id=1761600000000000113;
UPDATE sys_menu SET menu_name='线索任务删除', update_time=sysdate() WHERE menu_id=1761600000000000114;
UPDATE sys_menu SET menu_name='线索任务跟进', update_time=sysdate() WHERE menu_id=1761600000000000120;
UPDATE sys_menu SET menu_name='跟进查询', update_time=sysdate() WHERE menu_id=1761600000000000121;
UPDATE sys_menu SET menu_name='跟进新增', update_time=sysdate() WHERE menu_id=1761600000000000122;
UPDATE sys_menu SET menu_name='跟进修改', update_time=sysdate() WHERE menu_id=1761600000000000123;
UPDATE sys_menu SET menu_name='跟进删除', update_time=sysdate() WHERE menu_id=1761600000000000124;
UPDATE sys_menu SET menu_name='国家', update_time=sysdate() WHERE menu_id=1761600000000000130;
UPDATE sys_menu SET menu_name='国家查询', update_time=sysdate() WHERE menu_id=1761600000000000131;
UPDATE sys_menu SET menu_name='国家新增', update_time=sysdate() WHERE menu_id=1761600000000000132;
UPDATE sys_menu SET menu_name='国家修改', update_time=sysdate() WHERE menu_id=1761600000000000133;
UPDATE sys_menu SET menu_name='国家删除', update_time=sysdate() WHERE menu_id=1761600000000000134;
UPDATE sys_menu SET menu_name='客户', update_time=sysdate() WHERE menu_id=1761600000000000140;
UPDATE sys_menu SET menu_name='客户查询', update_time=sysdate() WHERE menu_id=1761600000000000141;
UPDATE sys_menu SET menu_name='客户新增', update_time=sysdate() WHERE menu_id=1761600000000000142;
UPDATE sys_menu SET menu_name='客户修改', update_time=sysdate() WHERE menu_id=1761600000000000143;
UPDATE sys_menu SET menu_name='客户删除', update_time=sysdate() WHERE menu_id=1761600000000000144;
UPDATE sys_menu SET menu_name='品牌', update_time=sysdate() WHERE menu_id=1761600000000000150;
UPDATE sys_menu SET menu_name='品牌查询', update_time=sysdate() WHERE menu_id=1761600000000000151;
UPDATE sys_menu SET menu_name='品牌新增', update_time=sysdate() WHERE menu_id=1761600000000000152;
UPDATE sys_menu SET menu_name='品牌修改', update_time=sysdate() WHERE menu_id=1761600000000000153;
UPDATE sys_menu SET menu_name='品牌删除', update_time=sysdate() WHERE menu_id=1761600000000000154;
UPDATE sys_menu SET menu_name='项目详情', update_time=sysdate() WHERE menu_id=1761600000000000160;
UPDATE sys_menu SET menu_name='线索任务详情', update_time=sysdate() WHERE menu_id=1761600000000000161;
UPDATE sys_menu SET menu_name='线索任务跟进详情', update_time=sysdate() WHERE menu_id=1761600000000000162;

-- remark 同步纠正（导入乱码时一并覆盖）
UPDATE sys_menu SET remark='ODM项目/任务/跟进（全新，非销售易）' WHERE menu_id=1761600000000000100;
UPDATE sys_menu SET remark='odm_project' WHERE menu_id=1761600000000000101;
UPDATE sys_menu SET remark='odm_task' WHERE menu_id=1761600000000000110;
UPDATE sys_menu SET remark='odm_task_follow' WHERE menu_id=1761600000000000120;
UPDATE sys_menu SET remark='odm_country' WHERE menu_id=1761600000000000130;
UPDATE sys_menu SET remark='odm_customer' WHERE menu_id=1761600000000000140;
UPDATE sys_menu SET remark='odm_brand' WHERE menu_id=1761600000000000150;
UPDATE sys_menu SET remark='ODM项目详情' WHERE menu_id=1761600000000000160;
UPDATE sys_menu SET remark='线索任务详情' WHERE menu_id=1761600000000000161;
UPDATE sys_menu SET remark='线索任务跟进详情' WHERE menu_id=1761600000000000162;
