-- 钉钉职位初始化系统岗位、角色和菜单权限
-- 数据库：MySQL，表结构以 script/sql/ry_vue.sql 及 script/sql/update 下的 ODM 菜单脚本为准。
-- 本脚本不发明岗位名称。职位来自已同步员工的 sys_user.remark。
-- 同步代码 DingTalkOrgSyncServiceImpl 把钉钉 title 写入 remark，不写 sys_post。
-- 钉钉身份在 sys_social：source 为 DINGTALK_V2（兼容 dingtalk、DINGTALK），userid 在 access_code。
--
-- 用法：
-- 1. 在目标库整段执行到事务之前，查看干跑结果。
-- 2. 确认没有「菜单缺失」「职位超长」「同一部门岗位名截断冲突」。
-- 3. 同一会话执行：SET @ding_post_apply = 1; 然后重新 source 本文件。
--    未设置该变量时，INSERT/UPDATE 的 WHERE 不成立，不会写入岗位、角色和授权。
-- 4. 重复执行只补尚未存在的岗位、角色、用户关联。已经授权并记为 ding-applied 的角色，不会把人工删掉的菜单加回去。
--
-- 不会授予 role_id = 1761300000000000001（超级管理员），也不会写入流程设计、系统管理菜单。
-- sys_post.dept_id 非空，因此同一职位在每个部门各建一条岗位。角色按职位全称一条，跨部门共用。
-- 数据范围固定为 '5'（仅本人）。放宽数据范围由人工在角色管理里改，重复执行不会覆盖。

SET NAMES utf8mb4;

DROP TEMPORARY TABLE IF EXISTS tmp_ding_staff;
CREATE TEMPORARY TABLE tmp_ding_staff AS
SELECT DISTINCT
    u.user_id,
    u.dept_id,
    u.nick_name,
    u.user_name,
    TRIM(u.remark) AS title,
    CASE
        WHEN TRIM(u.remark) LIKE '%管理员%' OR TRIM(u.remark) LIKE '%超级管理%' OR LOWER(TRIM(u.remark)) LIKE '%admin%' THEN 'review'
        WHEN TRIM(u.remark) LIKE '%销售%' OR TRIM(u.remark) LIKE '%业务%' OR TRIM(u.remark) LIKE '%商务%'
          OR TRIM(u.remark) LIKE '%大区%' OR TRIM(u.remark) LIKE '%渠道%' OR UPPER(TRIM(u.remark)) LIKE '%KA%' THEN 'sales'
        WHEN TRIM(u.remark) LIKE '%项目%' OR TRIM(u.remark) LIKE '%产品经理%' OR UPPER(TRIM(u.remark)) LIKE '%PM%' THEN 'project'
        WHEN TRIM(u.remark) LIKE '%研发%' OR TRIM(u.remark) LIKE '%配方%' OR TRIM(u.remark) LIKE '%工程师%'
          OR TRIM(u.remark) LIKE '%技术%' OR TRIM(u.remark) LIKE '%工艺%' THEN 'rd'
        WHEN TRIM(u.remark) LIKE '%质量%' OR UPPER(TRIM(u.remark)) LIKE '%QA%' OR UPPER(TRIM(u.remark)) LIKE '%QC%'
          OR TRIM(u.remark) LIKE '%法规%' OR TRIM(u.remark) LIKE '%检测%' THEN 'qa'
        WHEN TRIM(u.remark) LIKE '%采购%' OR TRIM(u.remark) LIKE '%供应链%' OR TRIM(u.remark) LIKE '%仓储%'
          OR TRIM(u.remark) LIKE '%生产%' OR TRIM(u.remark) LIKE '%计划员%' THEN 'supply'
        WHEN TRIM(u.remark) LIKE '%财务%' OR TRIM(u.remark) LIKE '%会计%' THEN 'finance'
        WHEN TRIM(u.remark) LIKE '%经理%' OR TRIM(u.remark) LIKE '%总监%' OR TRIM(u.remark) LIKE '%主管%'
          OR TRIM(u.remark) LIKE '%负责人%' OR TRIM(u.remark) LIKE '%部长%' OR TRIM(u.remark) LIKE '%主任%' THEN 'manager'
        ELSE 'minimal'
    END AS template_code
FROM sys_user u
INNER JOIN sys_social s
        ON s.user_id = u.user_id
       AND s.source IN ('DINGTALK_V2', 'dingtalk', 'DINGTALK')
       AND s.del_flag = '0'
INNER JOIN sys_dept d
        ON d.dept_id = u.dept_id
       AND d.del_flag = '0'
WHERE u.del_flag = '0'
  AND u.remark IS NOT NULL
  AND CHAR_LENGTH(TRIM(u.remark)) BETWEEN 1 AND 50;

-- ---------- 干跑：将要生成的职位 ----------
SELECT title,
       template_code,
       CHAR_LENGTH(title) AS title_len,
       COUNT(DISTINCT user_id) AS user_cnt,
       COUNT(DISTINCT dept_id) AS dept_cnt,
       LEFT(title, 30) AS role_name_preview
FROM tmp_ding_staff
GROUP BY title, template_code
ORDER BY template_code, title;

-- 职位超过 30 字时，sys_role.role_name 会被截断。确认显示名能否区分。
SELECT title, CHAR_LENGTH(title) AS title_len, LEFT(title, 30) AS role_name_preview, COUNT(*) AS user_cnt
FROM tmp_ding_staff
WHERE CHAR_LENGTH(title) > 30
GROUP BY title;

-- 同一部门内，截断到 50 字后的岗位名冲突则本脚本不会为这些员工建岗。当前过滤已排除超过 50 字的职位，
-- 本查询用于发现「全称不同、前 50 字相同」的情况。有结果时先处理数据，再授权。
SELECT dept_id, LEFT(title, 50) AS post_name, COUNT(DISTINCT title) AS title_cnt
FROM tmp_ding_staff
GROUP BY dept_id, LEFT(title, 50)
HAVING COUNT(DISTINCT title) > 1;

-- 有钉钉绑定但备注为空，或部门无效。这些员工不会进入岗位和角色。
SELECT u.user_id, u.user_name, u.nick_name, u.dept_id, u.remark,
       CASE
           WHEN u.remark IS NULL OR CHAR_LENGTH(TRIM(u.remark)) = 0 THEN '职位为空'
           WHEN CHAR_LENGTH(TRIM(u.remark)) > 50 THEN '职位超过50字'
           WHEN u.dept_id IS NULL THEN '部门为空'
           WHEN d.dept_id IS NULL THEN '部门不存在或已删除'
           ELSE '其他'
       END AS skip_reason
FROM sys_user u
INNER JOIN sys_social s
        ON s.user_id = u.user_id
       AND s.source IN ('DINGTALK_V2', 'dingtalk', 'DINGTALK')
       AND s.del_flag = '0'
LEFT JOIN sys_dept d
       ON d.dept_id = u.dept_id
      AND d.del_flag = '0'
WHERE u.del_flag = '0'
  AND (
        u.remark IS NULL
        OR CHAR_LENGTH(TRIM(u.remark)) = 0
        OR CHAR_LENGTH(TRIM(u.remark)) > 50
        OR u.dept_id IS NULL
        OR d.dept_id IS NULL
      );

-- 岗位主键预览。有重复行时不要授权。
SELECT post_id, COUNT(*) AS cnt
FROM (
    SELECT 1761820000000000000
               + CAST(CONV(SUBSTRING(LOWER(MD5(CONCAT('P|', dept_id, '|', title))), 1, 12), 16, 10) AS UNSIGNED) AS post_id
    FROM (SELECT DISTINCT dept_id, title FROM tmp_ding_staff) x
) t
GROUP BY post_id
HAVING COUNT(*) > 1;

SELECT role_id, COUNT(*) AS cnt
FROM (
    SELECT 1761830000000000000
               + CAST(CONV(SUBSTRING(LOWER(MD5(CONCAT('R|', title))), 1, 12), 16, 10) AS UNSIGNED) AS role_id
    FROM (SELECT DISTINCT title FROM tmp_ding_staff) x
) t
GROUP BY role_id
HAVING COUNT(*) > 1;

-- ---------- 权限模板。menu_id 来自现有菜单脚本，见说明文档 ----------
DROP TEMPORARY TABLE IF EXISTS tmp_ding_tpl;
CREATE TEMPORARY TABLE tmp_ding_tpl (
    template_code varchar(16) NOT NULL,
    menu_id       bigint      NOT NULL,
    PRIMARY KEY (template_code, menu_id)
);

INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
-- 我的任务 + ODM 目录 + 五张详情路由。review 与 minimal 相同，不含增删改。
('minimal', 1761400000000011618),
('minimal', 1761400000000011619),
('minimal', 1761400000000011629),
('minimal', 1761400000000011632),
('minimal', 1761400000000011633),
('minimal', 1761600000000000100),
('minimal', 1761600000000000160),
('minimal', 1761600000000000161),
('minimal', 1761600000000000162),
('minimal', 1761600000000000206),
('minimal', 1761600000000000215),
('review', 1761400000000011618),
('review', 1761400000000011619),
('review', 1761400000000011629),
('review', 1761400000000011632),
('review', 1761400000000011633),
('review', 1761600000000000100),
('review', 1761600000000000160),
('review', 1761600000000000161),
('review', 1761600000000000162),
('review', 1761600000000000206),
('review', 1761600000000000215);

-- 其他模板先带上与 minimal 相同的菜单。不能从 tmp_ding_tpl 自身 SELECT 再插回自身。
DROP TEMPORARY TABLE IF EXISTS tmp_ding_base;
CREATE TEMPORARY TABLE tmp_ding_base AS
SELECT menu_id FROM tmp_ding_tpl WHERE template_code = 'minimal';

INSERT INTO tmp_ding_tpl (template_code, menu_id)
SELECT 'sales', menu_id FROM tmp_ding_base;
INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
('sales', 1761600000000000130), ('sales', 1761600000000000131), ('sales', 1761600000000000132), ('sales', 1761600000000000133),
('sales', 1761600000000000140), ('sales', 1761600000000000141), ('sales', 1761600000000000142), ('sales', 1761600000000000143),
('sales', 1761600000000000150), ('sales', 1761600000000000151), ('sales', 1761600000000000152), ('sales', 1761600000000000153),
('sales', 1761600000000000101), ('sales', 1761600000000000102), ('sales', 1761600000000000103), ('sales', 1761600000000000104),
('sales', 1761600000000000110), ('sales', 1761600000000000111), ('sales', 1761600000000000112), ('sales', 1761600000000000113),
('sales', 1761600000000000115),
('sales', 1761600000000000120), ('sales', 1761600000000000121), ('sales', 1761600000000000122), ('sales', 1761600000000000123),
('sales', 1761600000000000200), ('sales', 1761600000000000201), ('sales', 1761600000000000202), ('sales', 1761600000000000203),
('sales', 1761600000000000210), ('sales', 1761600000000000211), ('sales', 1761600000000000212), ('sales', 1761600000000000213),
('sales', 1761600000000000180), ('sales', 1761600000000000181), ('sales', 1761600000000000182),
('sales', 1761600000000000190), ('sales', 1761600000000000191);

INSERT INTO tmp_ding_tpl (template_code, menu_id)
SELECT 'project', menu_id FROM tmp_ding_base;
INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
('project', 1761600000000000130), ('project', 1761600000000000131),
('project', 1761600000000000140), ('project', 1761600000000000141),
('project', 1761600000000000150), ('project', 1761600000000000151),
('project', 1761600000000000101), ('project', 1761600000000000102), ('project', 1761600000000000103), ('project', 1761600000000000104),
('project', 1761600000000000110), ('project', 1761600000000000111), ('project', 1761600000000000112), ('project', 1761600000000000113),
('project', 1761600000000000115), ('project', 1761600000000000116),
('project', 1761600000000000120), ('project', 1761600000000000121), ('project', 1761600000000000122), ('project', 1761600000000000123),
('project', 1761600000000000200), ('project', 1761600000000000201), ('project', 1761600000000000202), ('project', 1761600000000000203),
('project', 1761600000000000210), ('project', 1761600000000000211), ('project', 1761600000000000212), ('project', 1761600000000000213),
('project', 1761600000000000180), ('project', 1761600000000000181), ('project', 1761600000000000182),
('project', 1761600000000000190), ('project', 1761600000000000191);

INSERT INTO tmp_ding_tpl (template_code, menu_id)
SELECT 'rd', menu_id FROM tmp_ding_base;
INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
('rd', 1761600000000000101), ('rd', 1761600000000000102),
('rd', 1761600000000000110), ('rd', 1761600000000000111), ('rd', 1761600000000000113),
('rd', 1761600000000000120), ('rd', 1761600000000000121), ('rd', 1761600000000000123),
('rd', 1761600000000000200), ('rd', 1761600000000000201),
('rd', 1761600000000000210), ('rd', 1761600000000000211),
('rd', 1761600000000000190), ('rd', 1761600000000000191);

INSERT INTO tmp_ding_tpl (template_code, menu_id)
SELECT 'qa', menu_id FROM tmp_ding_base;
INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
('qa', 1761600000000000101), ('qa', 1761600000000000102),
('qa', 1761600000000000110), ('qa', 1761600000000000111),
('qa', 1761600000000000120), ('qa', 1761600000000000121), ('qa', 1761600000000000123),
('qa', 1761600000000000190);

INSERT INTO tmp_ding_tpl (template_code, menu_id)
SELECT 'supply', menu_id FROM tmp_ding_base;
INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
('supply', 1761600000000000101), ('supply', 1761600000000000102),
('supply', 1761600000000000110), ('supply', 1761600000000000111),
('supply', 1761600000000000210), ('supply', 1761600000000000211), ('supply', 1761600000000000212), ('supply', 1761600000000000213),
('supply', 1761600000000000190);

INSERT INTO tmp_ding_tpl (template_code, menu_id)
SELECT 'finance', menu_id FROM tmp_ding_base;
INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
('finance', 1761600000000000101), ('finance', 1761600000000000102),
('finance', 1761600000000000200), ('finance', 1761600000000000201),
('finance', 1761600000000000210), ('finance', 1761600000000000211);

INSERT INTO tmp_ding_tpl (template_code, menu_id)
SELECT 'manager', menu_id FROM tmp_ding_base;
INSERT INTO tmp_ding_tpl (template_code, menu_id) VALUES
('manager', 1761600000000000101), ('manager', 1761600000000000102), ('manager', 1761600000000000103), ('manager', 1761600000000000104),
('manager', 1761600000000000110), ('manager', 1761600000000000111), ('manager', 1761600000000000112), ('manager', 1761600000000000113),
('manager', 1761600000000000115), ('manager', 1761600000000000116),
('manager', 1761600000000000120), ('manager', 1761600000000000121), ('manager', 1761600000000000122), ('manager', 1761600000000000123),
('manager', 1761600000000000130), ('manager', 1761600000000000131), ('manager', 1761600000000000132), ('manager', 1761600000000000133),
('manager', 1761600000000000140), ('manager', 1761600000000000141), ('manager', 1761600000000000142), ('manager', 1761600000000000143),
('manager', 1761600000000000150), ('manager', 1761600000000000151), ('manager', 1761600000000000152), ('manager', 1761600000000000153),
('manager', 1761600000000000200), ('manager', 1761600000000000201), ('manager', 1761600000000000202), ('manager', 1761600000000000203),
('manager', 1761600000000000205),
('manager', 1761600000000000210), ('manager', 1761600000000000211), ('manager', 1761600000000000212), ('manager', 1761600000000000213),
('manager', 1761600000000000180), ('manager', 1761600000000000181), ('manager', 1761600000000000182),
('manager', 1761600000000000190), ('manager', 1761600000000000191);

-- 模板里的菜单必须已经在库里。有结果就先执行 ODM 菜单脚本，再授权。
SELECT t.template_code, t.menu_id
FROM tmp_ding_tpl t
LEFT JOIN sys_menu m ON m.menu_id = t.menu_id
WHERE m.menu_id IS NULL
ORDER BY t.template_code, t.menu_id;

-- 每个职位将获得的菜单数量（只统计库里真实存在的菜单）。
SELECT s.title, s.template_code, COUNT(DISTINCT m.menu_id) AS menu_cnt
FROM (SELECT DISTINCT title, template_code FROM tmp_ding_staff) s
JOIN tmp_ding_tpl t ON t.template_code = s.template_code
JOIN sys_menu m ON m.menu_id = t.menu_id
GROUP BY s.title, s.template_code
ORDER BY s.template_code, s.title;

-- ---------- 写入。默认不执行，直到同一会话 SET @ding_post_apply = 1 ----------
START TRANSACTION;

INSERT INTO sys_post (
    post_id, dept_id, post_code, post_category, post_name, post_sort,
    status, del_flag, create_time, remark
)
SELECT
    1761820000000000000
        + CAST(CONV(SUBSTRING(LOWER(MD5(CONCAT('P|', s.dept_id, '|', s.title))), 1, 12), 16, 10) AS UNSIGNED),
    s.dept_id,
    CONCAT('dt', SUBSTRING(LOWER(MD5(CONCAT(s.dept_id, '|', s.title))), 1, 16)),
    'dingtalk',
    s.title,
    100,
    '0',
    '0',
    SYSDATE(),
    LEFT(CONCAT('ding-init|', s.title), 500)
FROM (SELECT DISTINCT dept_id, title FROM tmp_ding_staff) s
WHERE @ding_post_apply = 1
  AND NOT EXISTS (
      SELECT 1
      FROM sys_post p
      WHERE p.del_flag = '0'
        AND p.dept_id = s.dept_id
        AND p.post_name = s.title
  );

INSERT INTO sys_role (
    role_id, role_name, role_key, role_sort, data_scope,
    menu_check_strictly, dept_check_strictly, status, del_flag,
    create_time, remark
)
SELECT
    1761830000000000000
        + CAST(CONV(SUBSTRING(LOWER(MD5(CONCAT('R|', t.title))), 1, 12), 16, 10) AS UNSIGNED),
    LEFT(t.title, 30),
    CONCAT('dt', SUBSTRING(LOWER(MD5(t.title)), 1, 16)),
    100,
    '5',
    1,
    1,
    '0',
    '0',
    SYSDATE(),
    CONCAT('ding-init:', t.template_code)
FROM (
    SELECT title, MIN(template_code) AS template_code
    FROM tmp_ding_staff
    GROUP BY title
) t
WHERE @ding_post_apply = 1
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role r
      WHERE r.del_flag = '0'
        AND r.role_key = CONCAT('dt', SUBSTRING(LOWER(MD5(t.title)), 1, 16))
  );

INSERT INTO sys_user_post (user_id, post_id)
SELECT s.user_id, p.post_id
FROM tmp_ding_staff s
JOIN sys_post p
  ON p.post_id = (
      SELECT MIN(p2.post_id)
      FROM sys_post p2
      WHERE p2.del_flag = '0'
        AND p2.dept_id = s.dept_id
        AND p2.post_name = s.title
  )
WHERE @ding_post_apply = 1
  AND NOT EXISTS (
      SELECT 1
      FROM sys_user_post up
      WHERE up.user_id = s.user_id
        AND up.post_id = p.post_id
  );

INSERT INTO sys_user_role (user_id, role_id)
SELECT s.user_id, r.role_id
FROM tmp_ding_staff s
JOIN sys_role r
  ON r.del_flag = '0'
 AND r.role_key = CONCAT('dt', SUBSTRING(LOWER(MD5(s.title)), 1, 16))
WHERE @ding_post_apply = 1
  AND NOT EXISTS (
      SELECT 1
      FROM sys_user_role ur
      WHERE ur.user_id = s.user_id
        AND ur.role_id = r.role_id
  );

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
JOIN tmp_ding_tpl t
  ON r.remark = CONCAT('ding-init:', t.template_code)
JOIN sys_menu m
  ON m.menu_id = t.menu_id
WHERE @ding_post_apply = 1
  AND r.del_flag = '0'
  AND r.remark LIKE 'ding-init:%'
  AND NOT EXISTS (
      SELECT 1
      FROM sys_role_menu rm
      WHERE rm.role_id = r.role_id
        AND rm.menu_id = m.menu_id
  );

UPDATE sys_role
SET remark = CONCAT('ding-applied:', SUBSTRING_INDEX(remark, ':', -1)),
    update_time = SYSDATE()
WHERE @ding_post_apply = 1
  AND del_flag = '0'
  AND remark LIKE 'ding-init:%'
  AND role_key REGEXP '^dt[0-9a-f]{16}$';

COMMIT;

-- 执行后抽样。未设置 @ding_post_apply 时结果应仍是执行前的数量。
SELECT 'post' AS item, COUNT(*) AS cnt
FROM sys_post
WHERE del_flag = '0' AND post_category = 'dingtalk'
UNION ALL
SELECT 'role', COUNT(*)
FROM sys_role
WHERE del_flag = '0' AND remark LIKE 'ding-applied:%'
UNION ALL
SELECT 'user_role', COUNT(*)
FROM sys_user_role ur
JOIN sys_role r ON r.role_id = ur.role_id
WHERE r.remark LIKE 'ding-applied:%';
