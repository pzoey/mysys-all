-- ODM 线索任务跟进接入 Warm-Flow
-- 本脚本只增加迁移权限菜单，不手写 flow_definition / flow_node。
-- 流程定义必须在 Warm-Flow 设计器中绘制并发布，编码必须为 odm_task_follow。
--
-- 发布前请按下列约定配置（节点编码必须完全一致，办理人由服务端 updateAssignee 校准）：
-- 1. 流程编码：odm_task_follow
-- 2. 流程名称：ODM线索任务跟进
-- 3. 业务表单路径 form_path：/odm/follow-detail/:followId
-- 4. 节点：开始 -> 执行(odmFollowExecute) -> 验收(odmFollowAccept) -> 结束
-- 5. 执行节点：中间节点，编码 odmFollowExecute，名称「执行」
-- 6. 验收节点：中间节点，编码 odmFollowAccept，名称「验收」
-- 7. permission_flag：按设计器惯例占位。推荐在节点上使用变量占位 ${executor}、${acceptor}，
--    或依赖启动变量 pass:odmFollowAccept=验收人ID。实际办理人以服务端校准结果为准。
--    本期无法从现有已发布流程中确认一套唯一的 permission_flag 写法，不要手工插入 flow_node。
-- 8. 启动时业务变量：executor、acceptor、pass:odmFollowAccept。
-- 9. 发布状态必须为已发布，否则新建跟进会因启动流程失败而整单回滚。
-- 10. 发布完成后，使用具备 odm:follow:migrate 权限的账号，在跟进列表点击「迁移历史跟进流程」，
--     或调用 POST /odm/follow/migrateWorkflow。该接口可重复执行，不会为同一跟进重复创建实例。

INSERT INTO sys_menu
SELECT 1761600000000000126,'历史跟进流程迁移',1761600000000000120,6,'','','','N','Y','F','0','0','odm:follow:migrate','#','','',1761000000000000103,1761100000000000001,sysdate(),null,null,''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id=1761600000000000126);

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM (SELECT DISTINCT role_id FROM sys_role_menu WHERE menu_id IN (1761600000000000120,1761600000000000123,1761600000000000125)) r
JOIN (SELECT 1761600000000000126 AS menu_id FROM DUAL) m
WHERE NOT EXISTS (SELECT 1 FROM sys_role_menu rm WHERE rm.role_id=r.role_id AND rm.menu_id=m.menu_id);
