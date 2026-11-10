# ODM 项目管理交付说明（V1 + V2 进行中）

基线：`docs/odm-项目管理完善方案-V1.2.md`  
更新：2026-11-10 00:20（Asia/Shanghai）

## A. 国家种子乱码（已修）

原因：与菜单相同——`update_odm_project_phase2_master.sql` 为 UTF-8，导入未加 `--default-character-set=utf8mb4`，中文名双重编码。

- 修复脚本：`script/sql/update/update_odm_project_phase2_country_fix_charset.sql`（已对本机 ry-vue 执行）
- 源文件 `update_odm_project_phase2_master.sql` 已加 `SET NAMES utf8mb4` + 文末幂等 UPDATE
- 核对：CN中国 / US美国 / GB英国 / AU澳大利亚 / JP日本 / DE德国 / FR法国 / KR韩国

## B. SBU 字典（已接）

- 系统字典：`dict_type = sbu`（当前数据含「箱包」等，以后台字典维护为准）
- 落点：线索任务 `task_sbu`（一期已有列；项目/客户按 V1.2 无 SBU 字段，未扩表）
- 前端：`views/odm/task/index.vue`、`detail.vue` 用 `useDict('sbu')` + `el-select` / `dict-tag`，不再手输硬编码选项

## V1 回顾（仍有效）

主数据国家/客户/品牌；项目/任务/跟进关联与快照；详情 Tab；历史 `sales_to_country` 只读；菜单改名；暂停字段与 `OdmOverdueUtils`。

## V2 本轮已落地

| 块 | 内容 |
|---|---|
| 跟进矩阵 | `OdmFollowMatrix`；`GET /odm/follow/availableTypes`；新建按阶段校验；生产/完结/暂停禁开；翻单方案/打样需 adjust_config；特权 `POST /odm/follow/advance` + 权限 `odm:follow:advance` |
| 状态机 | 开始执行 / 提交验收（写 complete_date）/ 验收中 / 通过（accept_time+accept_result=1）/ 驳回回执行中（accept_result=2，accept_time 清空）/ 取消(6) |
| 客户确认 | `PUT /odm/task/{id}/customerConfirm` + 权限 `odm:task:confirm`；详情 Tab 可保存四类确认 |
| 阶段/管理状态 | `PUT /odm/task/{id}/stage`、`/manageStatus`（暂停副作用复用）；暂停/终止禁改阶段 |
| 责任 party 表 | `odm_biz_party` DDL 在 `update_odm_project_phase3_v2.sql`（已执行）；**Java CRUD 未写** |
| 前端 | 跟进列表矩阵过滤类型；详情工具条状态机按钮；任务 SBU 字典；客户确认表单 |

SQL：`script/sql/update/update_odm_project_phase3_v2.sql`

## 测试

- `mvn -pl ruoyi-modules/ruoyi-odm -am -DskipTests compile` SUCCESS
- `mvn -pl ruoyi-admin -am -DskipTests package` SUCCESS；jar `2026-11-10 00:19:49`
- 后端已重启 PID 监听 8080，`/auth/code` 200；vite 5777 未杀（热更新即可）

## 未完成（V2 余量 → V3）

- 责任 party 前后端 CRUD、「我协同」数据写入
- 差异化表单完整态（方案/打样/报价/订单字段分区展示与校验）
- 项目级 stage/manageStatus 独立接口（任务已有；项目仍可走通用 update + 暂停副作用）
- 特权开单前端入口（按钮+原因）；生产阶段禁开已在矩阵后端落地
- 三维进度展示强化、stage=7 未管理完成统计口径前端提示（任务详情已有告警条）
- V3：待办中心、钉钉逾期批、附件 Tab 实装、oper_param 审计查询
- V4：看板分析（本期不做）

## Tom 验证建议

1. 重新登录（菜单/字典/新权限）
2. 国家下拉应为正常中文
3. 线索任务 SBU 下拉来自字典 `sbu`
4. 任务阶段=方案时仅能开「方案设计」；阶段=生产时 availableTypes 为空
5. 跟进：开始执行→提交验收→验收通过/驳回；看 complete_date 与 accept_time 分离
6. 客户确认 Tab 保存后回读

---

> V2/V3 续作见同目录 `odm-V2V3-交付说明.md`（2026-11-10）。
