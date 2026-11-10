-- ODM V1 菜单：国家/客户/品牌 + 线索任务改名 + 排序 + 详情隐式路由
-- 幂等 INSERT ... WHERE NOT EXISTS；文末 UPDATE 纠正菜单中文名（可重复执行）
-- 执行务必：mysql --default-character-set=utf8mb4 ... < 本文件
SET NAMES utf8mb4;

-- 国家 1761600000000000130
INSERT INTO sys_menu SELECT 1761600000000000130,'国家',1761600000000000100,0,'country','odm/country/index','','N','Y','C','0','0','odm:country:list','international','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'odm_country' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000130);
INSERT INTO sys_menu SELECT 1761600000000000131,'国家查询',1761600000000000130,1,'','','','N','Y','F','0','0','odm:country:query','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000131);
INSERT INTO sys_menu SELECT 1761600000000000132,'国家新增',1761600000000000130,2,'','','','N','Y','F','0','0','odm:country:add','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000132);
INSERT INTO sys_menu SELECT 1761600000000000133,'国家修改',1761600000000000130,3,'','','','N','Y','F','0','0','odm:country:edit','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000133);
INSERT INTO sys_menu SELECT 1761600000000000134,'国家删除',1761600000000000130,4,'','','','N','Y','F','0','0','odm:country:remove','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000134);

-- 客户 1761600000000000140
INSERT INTO sys_menu SELECT 1761600000000000140,'客户',1761600000000000100,1,'customer','odm/customer/index','','N','Y','C','0','0','odm:customer:list','peoples','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'odm_customer' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000140);
INSERT INTO sys_menu SELECT 1761600000000000141,'客户查询',1761600000000000140,1,'','','','N','Y','F','0','0','odm:customer:query','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000141);
INSERT INTO sys_menu SELECT 1761600000000000142,'客户新增',1761600000000000140,2,'','','','N','Y','F','0','0','odm:customer:add','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000142);
INSERT INTO sys_menu SELECT 1761600000000000143,'客户修改',1761600000000000140,3,'','','','N','Y','F','0','0','odm:customer:edit','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000143);
INSERT INTO sys_menu SELECT 1761600000000000144,'客户删除',1761600000000000140,4,'','','','N','Y','F','0','0','odm:customer:remove','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000144);

-- 品牌 1761600000000000150
INSERT INTO sys_menu SELECT 1761600000000000150,'品牌',1761600000000000100,2,'brand','odm/brand/index','','N','Y','C','0','0','odm:brand:list','component','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'odm_brand' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000150);
INSERT INTO sys_menu SELECT 1761600000000000151,'品牌查询',1761600000000000150,1,'','','','N','Y','F','0','0','odm:brand:query','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000151);
INSERT INTO sys_menu SELECT 1761600000000000152,'品牌新增',1761600000000000150,2,'','','','N','Y','F','0','0','odm:brand:add','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000152);
INSERT INTO sys_menu SELECT 1761600000000000153,'品牌修改',1761600000000000150,3,'','','','N','Y','F','0','0','odm:brand:edit','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000153);
INSERT INTO sys_menu SELECT 1761600000000000154,'品牌删除',1761600000000000150,4,'','','','N','Y','F','0','0','odm:brand:remove','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,'' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000154);

-- 项目/线索任务/跟进：顺序与改名
UPDATE sys_menu SET order_num=3, update_time=sysdate() WHERE menu_id=1761600000000000101;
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

-- 详情隐式路由（visible=1 隐藏；active_menu 高亮列表）
INSERT INTO sys_menu SELECT 1761600000000000160,'项目详情',1761600000000000100,6,'project-detail/:projectId','odm/project/detail','','N','N','C','1','0','odm:project:query','#','/odm/project','',1761000000000000103,1761100000000000001,sysdate(),null,null,'ODM项目详情' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000160);
INSERT INTO sys_menu SELECT 1761600000000000161,'线索任务详情',1761600000000000100,7,'task-detail/:taskId','odm/task/detail','','N','N','C','1','0','odm:task:query','#','/odm/task','',1761000000000000103,1761100000000000001,sysdate(),null,null,'线索任务详情' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000161);
INSERT INTO sys_menu SELECT 1761600000000000162,'线索任务跟进详情',1761600000000000100,8,'follow-detail/:followId','odm/follow/detail','','N','N','C','1','0','odm:follow:query','#','/odm/follow','',1761000000000000103,1761100000000000001,sysdate(),null,null,'线索任务跟进详情' FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000162);

-- ========== 纠正中文菜单名（幂等；覆盖导入乱码）==========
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
