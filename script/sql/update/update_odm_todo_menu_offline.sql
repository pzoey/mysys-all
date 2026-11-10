-- 下线 ODM 项目管理「我的待办」菜单（可重复执行）
-- 现网多半已执行过 update_odm_project_phase3_v3.sql 中的建菜单语句。
-- 本脚本停用菜单并清空权限字，同时移除角色授权，避免角色授权里继续露出入口。
-- 不修改历史插入脚本。流程待办改走 workflow「我的任务」。
SET NAMES utf8mb4;

UPDATE sys_menu
SET status = '1',
    visible = '1',
    perms = '',
    update_time = sysdate()
WHERE menu_id IN (1761600000000000170, 1761600000000000171)
  AND (status <> '1' OR visible <> '1' OR IFNULL(perms, '') <> '');

DELETE FROM sys_role_menu
WHERE menu_id IN (1761600000000000170, 1761600000000000171);
