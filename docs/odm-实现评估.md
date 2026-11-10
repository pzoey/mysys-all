# ODM 项目管理实现评估（相对 V1.2）

> 评估日期：2026-11-10（Asia/Shanghai）  
> 基线：`docs/odm-项目管理完善方案-V1.2.md`  
> 对照交付说明：`odm-V1-交付说明.md`、`odm-V2V3-交付说明.md`  
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue`）  
> 方法：对照 V1.2 章节核实现码 / SQL / 前端页面；标记 **已实现 / 部分实现 / 未实现**，并给证据。  
> 约束回顾：硬编码；不 Meta；不工作流；V4 大分析本期不做。弱项（钉钉 social 映射、公网域名、操作记录 Tab 等）**只记待办，本评估轮不补代码**。

---

## 1. 总览结论

| 分期 | 符合度（主观） | 一句话 |
|------|----------------|--------|
| **V1 业务基础** | **高** | 主数据、FK/快照、详情 Tab、改客户校验、sales_to_country 只读已落地 |
| **V2 业务流程** | **高** | 矩阵/特权/差异表单/状态机/客户确认/暂停逾期已落地；项目级专用 stage/manage 接口与阶段建议 API 偏弱 |
| **V3 业务协同** | **中高** | 待办/附件/通知骨架/日批/@Log 约定已有；钉钉 userid 映射、公网跳转、操作记录 Tab、业务事件主动推送未齐 |
| **V4 管理分析** | **未做（符合不做）** | 看板/转化分析明确不在本期 |
| **§18 不做事项** | **遵守** | 未见 Meta/工作流/销售易/独立审计表/强制改客户 |

**整体**：V1～V3 主路径可演示、可联调；生产级钉钉与审计查询 UI 仍属待办。配置项 `odm.notify.public-base-url` 已留空位，等 Tom 提供。

---

## 2. 分章节对照

### 2.1 §0～§1 架构与公共能力

| 项 | 状态 | 证据 |
|----|------|------|
| 硬编码 `ruoyi-odm`，复用 RBAC/OSS/字典/@Log | 已实现 | 模块 `ruoyi-modules/ruoyi-odm`；菜单 `odm:*`（phase2/3 SQL） |
| `odm_biz_file` / `odm_biz_party` / `odm_notify_log` | 已实现 | 实体+表 DDL：`update_odm_project_phase3_v2.sql`、`phase3_v3.sql` |
| 站内 MessageService + path | 部分实现 | `OdmNotifyServiceImpl#notifyUsers` → `PushPayloadDTO.of(..., path)`；业务写操作尚未普遍调用 notify |
| 钉钉工作通知 | 部分实现 | 同实现类 `trySendDingTalk`；凭证取 `dingtalk`/`justauth`；**userid 未映射 sys_social** |
| 公网域名 | 部分实现（配置位） | `application.yml` → `odm.notify.public-base-url` 为空则只发文本 |

### 2.2 §2 三维进度

| 项 | 状态 | 证据 |
|----|------|------|
| 业务阶段 / 管理状态 / exec_status 独立 | 已实现 | 实体字段；详情页独立选择器 |
| 跟进完成不自动改阶段 | 已实现 | `submitAccept`/`accept` 只改跟进，不写 `business_stage` |
| stage=7 且 manage≠完成提示 | 已实现 | `task/detail.vue` 黄条 Alert |
| 暂停/终止禁新建跟进、禁改阶段 | 已实现 | `OdmTaskFollowServiceImpl#createInternal`；`OdmTaskServiceImpl#changeStage` |
| 阶段建议 API | 未实现 | 无 `suggestStage` 类接口；阶段靠人工改 |

### 2.3 §3～§4 数据模型与关联规则

| 项 | 状态 | 证据 |
|----|------|------|
| country / customer / brand CRUD | 已实现 | `OdmCountry|Customer|BrandController` + `views/odm/{country,customer,brand}` |
| project / task / follow 增改字段 | 已实现 | phase2 alter + domain/bo/vo |
| party / file / notify_log | 已实现 | 见上 |
| 有下属任务禁止改客户 | 已实现 | `OdmProjectServiceImpl#updateByBo`；FE `:disabled="!!form.hasTasks"` |
| 品牌必须同客户 | 已实现 | `fillSnapshots` 校验；`optionselect?customerId=` |
| sales_to_country 保留不新写 | 已实现 | insert/update 置 null 或保留库值；FE 只读展示历史 |
| 快照不级联改名 | 已实现（设计遵守） | 写路径拷贝当时名称 |

### 2.4 §5 详情页布局

| 页 | 状态 | 证据 |
|----|------|------|
| 项目：线索任务｜跟进汇总｜附件｜客户/品牌快照 | 已实现 | `views/odm/project/detail.vue` |
| 任务：跟进｜客户确认｜责任/协同｜附件｜归属项目 | 已实现 | `views/odm/task/detail.vue` + `OdmPartyPanel`/`OdmFilePanel` |
| 跟进：差异字段｜执行与验收｜附件｜归属任务（+责任/协同） | 已实现 | `views/odm/follow/detail.vue`（多了责任/协同，合理增强） |
| 首屏阶段进度估算 | 部分实现 | 项目详情有 `stageProgressPct`（`OdmProjectServiceImpl#fillSummary`）；任务 Vo 有字段，详情展示弱于项目 |
| 独立 `GET .../summary` | 部分实现 | 汇总多在 `queryById`/`fillSummary` 内嵌，无单独 `/summary` 路径（V1.2 清单有该路径） |

### 2.5 §6 跟进矩阵与特权

| 项 | 状态 | 证据 |
|----|------|------|
| availableTypes 前后端同一矩阵 | 已实现 | `OdmFollowMatrix`；`GET /odm/follow/availableTypes`；列表/特权弹窗 |
| 生产/完结不可新建（含特权） | 已实现 | 矩阵 stage 6/7 |
| 翻单方案/打样看 adjust_config | 已实现 | `OdmFollowMatrix` + createInternal |
| 特权 advance + 原因必填 | 已实现 | `POST /odm/follow/advance`；`advanceReason` 校验；任务详情/跟进列表入口 |

### 2.6 §7 状态机与客户确认

| 项 | 状态 | 证据 |
|----|------|------|
| 开始执行 / 提交验收 / 验收中 / 通过 / 驳回 / 取消 | 已实现 | `OdmTaskFollowController` + `OdmTaskFollowServiceImpl`；跟进详情按钮 |
| complete_date ≠ accept_time | 已实现 | 提交验收写 completeDate；通过写 acceptTime |
| 驳回回执行中可再提 | 已实现 | accept reject → execStatus=2 |
| 客户确认独立接口 | 已实现 | `PUT /odm/task/{id}/customerConfirm`；任务详情 Tab |
| 跟进完成不自动点亮客户确认 | 已实现 | 无自动挂钩代码 |

### 2.7 §8 责任、时间、逾期、暂停

| 项 | 状态 | 证据 |
|----|------|------|
| party 协同 + CRUD | 已实现 | `/odm/party/**`；面板；新建跟进 upsert initiator/owner/executor/acceptor |
| 有效逾期算法 | 已实现 | `OdmOverdueUtils`；列表/详情 overdueDays + overdueFrozen |
| 项目/任务暂停副作用 | 已实现 | `applyPauseSideEffect`（项目 updateByBo；任务 changeManageStatus） |
| 项目暂停联动任务逾期冻结 | 已实现 | mergePause 合并项目/任务 pause |

### 2.8 §9 全局待办（V3）

| 项 | 状态 | 证据 |
|----|------|------|
| 菜单「我的待办」 | 已实现 | menu_id `…170`；`views/odm/todo/index.vue` |
| summary + list + itemKind | 已实现 | `OdmTodoController` / `OdmTodoServiceImpl`；待我执行可筛 task_pending / follow_exec |
| 五类 Tab | 已实现 | exec / accept / initiated / collaborated / overdue |

### 2.9 §10 阶段进度估算

| 项 | 状态 | 证据 |
|----|------|------|
| 项目级估算展示 | 已实现 | fillSummary → stageProgressPct；项目详情 Tag「阶段进度约 x%」 |
| 文案避免「工作量完成率」 | 已实现 | Vo 注释与 UI 文案 |
| V4 看板强化 | 未实现 | 按分期不做 |

### 2.10 §11 站内与钉钉

| 项 | 状态 | 证据 |
|----|------|------|
| path 推送骨架 | 已实现 | `OdmNotifyServiceImpl` |
| 业务事件（发起/验收等）主动站内/钉钉 | 部分实现 / 偏弱 | **除逾期日批外**，跟进状态机等未调用 `notifyUsers` |
| 钉钉 agent-id=登录应用 | 部分实现 | 读配置；未验证生产绑定 |
| sys_social 钉钉 userid | 未实现 | 骨架用系统 userId 字符串 |
| 逾期日批每日一次、排除完成/取消/暂停 | 已实现 | `OdmOverdueNotifyJob` + `sendOverdueDingTalkDaily`；dedupe_key 含日期 |

### 2.11 §12 附件与审计

| 项 | 状态 | 证据 |
|----|------|------|
| odm_biz_file + OSS 上传关联 | 已实现 | `OdmBizFileController`；`OdmFilePanel` |
| @Log 落 sys_oper_log，不建独立审计表 | 已实现 | 各 Controller `@Log`；title 多已 `ODM-` 前缀 |
| oper_param 含 bizType/bizId/before/after | 部分实现 | 跟进状态机/验收用 `OdmAudit.fill` + 可变 RequestBody；普通 CRUD 仍主要是 BO 序列化，未统一信封 |
| 详情「操作记录」Tab + 后台封装查询 | 未实现 | 无对应前端 Tab / 专用查询 API |

### 2.12 §13～§15 迁移、接口、菜单

| 项 | 状态 | 证据 |
|----|------|------|
| phase1～phase3 SQL | 已实现 | `script/sql/update/update_odm_project_phase*.sql`（含 charset 修复） |
| 接口清单主体 | 大部分已实现 | 见各 Controller；缺独立 project/task `/summary`、project `/stage`/`manageStatus` 专用路径（项目阶段/管理经通用 PUT） |
| 菜单七项 | 已实现 | 国家/客户/品牌/项目/线索任务/跟进/我的待办 + 隐式详情路由 |

### 2.13 §16 分期验收口径

| 分期 | 状态 | 说明 |
|------|------|------|
| V1 | 已实现 | 主链路与改客户校验可验收 |
| V2 | 基本已实现 | 矩阵/状态机/确认/逾期；阶段建议、部分接口形态差异 |
| V3 | 部分实现 | 待办/附件/日批/骨架齐；social 映射、公网、操作记录 Tab、事件推送弱 |
| V4 | 未实现 | **刻意不做** |

### 2.14 §18 不做事项（应保持未做）

| 不做项 | 核查 |
|--------|------|
| Meta / 工作流 / 销售易 / BOM 订单子域 | 未见引入 |
| 评论/过程时间轴 / 钉钉待办 API | 未见 |
| 改名级联快照 / 独立业务审计表 / 强制改客户 | 未见；改客户无强制权限位 |
| 物理删除 sales_to_country | 列保留 |

---

## 3. 符合度摘要（给决策用）

- **可对外说「V1～V2 主路径已交付」**：主数据→项目→线索任务→跟进矩阵与状态机、客户确认、暂停逾期、详情 Tab、责任协同、差异表单、特权提前。  
- **V3 可说「骨架与待办/附件已交付，通知生产能力待配置与补齐」**：全局待办与附件可用；钉钉需 social 映射 + 公网域名；站内事件推送未全挂业务点；操作记录查询 UI 未做。  
- **V4 未做且不应算欠账**（方案分期）。  
- **与 V1.2 接口表的主要形态差**：`/summary` 独立路径、项目 `/stage` `/manageStatus` 专用接口——功能多由 queryById 汇总或通用 PUT 覆盖，属「部分实现」。

---

## 4. 待办（明确不在本轮补代码）

> Tom 要求：下列弱项**作为待办留下**。

1. **钉钉 sys_social 用户映射**  
   将系统 `userId` 映射为钉钉 userid 后再调 `asyncsend_v2`；当前骨架直传系统 ID，生产不可靠。

2. **公网域名配置落地**  
   由 Tom 提供后写入 `odm.notify.public-base-url`；未配时钉钉保持纯文本（已符合方案拍板）。

3. **详情页「操作记录」Tab**  
   按 V1.2 §12：后台按 title 前缀 `ODM-` + 时间/操作人查询，再内存过滤 bizId；前端项目/任务/跟进详情展示。

4. **业务事件主动通知挂点（建议）**  
   跟进发起、提交验收、验收通过/驳回、特权提前等调用 `IOdmNotifyService#notifyUsers`（今日仅逾期日批稳定调用）。

5. **oper_param 信封全面统一（建议）**  
   项目/任务阶段与管理状态变更、客户确认等与跟进状态机同级写入 before/after。

6. **阶段建议 API（可选，V2 文案有）**  
   按已验收跟进类型返回建议阶段，仍人工确认改阶段。

7. **接口形态对齐（可选）**  
   补 `GET /odm/project|task/{id}/summary`、`PUT /odm/project/{id}/stage|manageStatus`（若希望与清单字面一致）。

8. **V4 分析看板**  
   明确后续专项；本期不做。

---

## 5. 主要证据索引（路径速查）

| 类别 | 路径 |
|------|------|
| 方案 | `docs/odm-项目管理完善方案-V1.2.md` |
| 交付 | `docs/odm-V1-交付说明.md`、`docs/odm-V2V3-交付说明.md` |
| SQL | `script/sql/update/update_odm_project_phase1*.sql` … `phase3_v3.sql` |
| 矩阵/逾期/审计工具 | `…/util/OdmFollowMatrix.java`、`OdmOverdueUtils.java`、`OdmAudit.java` |
| 通知/日批 | `…/service/impl/OdmNotifyServiceImpl.java`、`…/job/OdmOverdueNotifyJob.java` |
| 待办 | `OdmTodoController` / `OdmTodoServiceImpl` / `views/odm/todo/index.vue` |
| 附件/干系人 UI | `views/odm/components/OdmFilePanel.vue`、`OdmPartyPanel.vue` |
| 配置位 | `ruoyi-admin/src/main/resources/application.yml` → `odm.notify` |

---

## 6. 评估说明与局限

- 本评估基于仓库源码与 SQL 脚本静态核对，以及此前本机编译重启联调经验；**未**在本轮重跑全量手测用例。  
- `odm-V2V3-交付说明.md` §6 曾写「新建跟进未自动写 party」——现码已在 `OdmTaskFollowServiceImpl#createInternal` upsert 四类角色，以本文为准。  
- `application-dev.yml` 中若出现真实库密/钉钉密钥，**不得**进入版本库；评估提交应排除该类文件。
