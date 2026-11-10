# ODM 项目管理完善方案 V1.2（硬编码落地）

> 版本：V1.2｜日期：2026-11-09（Asia/Shanghai）  
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue`）  
> 相对 V1.1：收口全部原【待确认】项；明确跟进「内部完成 / 验收通过 / 验收驳回」状态机；暂停冻结与有效逾期算法；审计落 `sys_oper_log` 的 JSON 约定；项目进度改称「阶段进度估算」；逾期钉钉进 V3。  
> 标记约定：【业务事实】现码/现库/已拍板；【设计决策】本期选定做法；【待确认】未拍板（本版无新增待确认）。  
> 字段标记：【新增】/【修改】/【删除】/【保留】。

---

## 0. 结论

以**进度**和**结果**为中心做 ODM 项目管理面：管理者看到阶段、任务进度、执行中事项、逾期、待验收、客户确认。过程说明保留，不做审批流或过程流水账。

实现：`ruoyi-odm` 硬编码扩展；复用 RBAC、用户组织、`sys_message`+push、`sys_oss`、字典、`@Log`/`sys_oper_log`。

**【业务事实｜已拍板（含 V1.0～V1.2）】**

1. 翻单在方案/打样：仅当 `adjust_config` 去空白后非空，才允许发起方案或打样。  
2. `odm.notify.public-base-url` 稍后由 Tom 提供；未配置前钉钉只发文本、不带跳转。  
3. 钉钉工作通知 `agent-id` = 当前登录应用。  
4. 一期纯文本客户/品牌：人工补建主数据并回填 ID；过渡期兼容无 ID。  
5. 项目已有下属线索任务时**禁止改客户**；无下属任务可改；**无**管理员强制改客户入口。  
6. `sales_to_country` 旧列**保留、不再写入**；新业务只用 `sales_country_id` + `sales_country_name`。  
7. 生产阶段（含特权）**不允许**补开报价；矩阵阶段 6/7 一律不可新建跟进。  
8. 「已完成任务数」以 `manage_status=已完成` 为准；`business_stage=7` 不自动等于管理完成，不一致时提示人工确认。  
9. 暂停期间冻结进度展示与逾期增长；恢复后继续；见 §8.4。  
10. 逾期钉钉提醒进 **V3**：每日最多一次，只通知相关责任人，排除已完成/已取消/暂停。  
11. 不建独立业务审计表；复用 `sys_oper_log`，oper_param 强制带 biz 追溯结构（§12）。  
12. 「待我执行」含尚未拆跟进的线索任务，并区分「线索任务待推进」与「跟进任务待执行」。

**【设计决策】** 开发按 V1→V4 分期；**以本 V1.2 为开发依据**，确认后即可开工。

**自检**：下文数据模型、状态机、接口、权限、待办、通知分期已按上列规则对齐，无相互打架项。

---

## 1. 业务架构与对象关系

### 1.1 核心链路

```mermaid
erDiagram
  odm_country ||--o{ odm_customer : "注册国 country_id"
  odm_country ||--o{ odm_project : "销售目的地 sales_country_id"
  odm_customer ||--o{ odm_brand : "customer_id"
  odm_customer ||--o{ odm_project : "customer_id"
  odm_brand ||--o{ odm_project : "brand_id"
  odm_project ||--o{ odm_task : "project_id"
  odm_task ||--o{ odm_task_follow : "task_id"
  odm_project ||--o{ odm_biz_file : "biz"
  odm_task ||--o{ odm_biz_file : "biz"
  odm_task_follow ||--o{ odm_biz_file : "biz"
  odm_task ||--o{ odm_biz_party : "责任人"
  odm_task_follow ||--o{ odm_biz_party : "责任人"
```

主数据：国家、客户、品牌。  
业务单据：**ODM项目**、**线索任务**、**线索任务跟进**。【业务事实】现码三实体；菜单「任务/任务跟进」改为「线索任务/线索任务跟进」。

辅助：`odm_biz_file`、`odm_biz_party`、`odm_notify_log`（含逾期日批去重）。不复制业务主数据。

### 1.2 公共能力

| 能力 | 现工程 | ODM 用法 |
|------|--------|----------|
| RBAC | sys_menu / Sa-Token | `odm:*`；特权 `odm:follow:advance` |
| 用户组织 | sys_user / sys_dept | 责任人 userId |
| 站内消息 | sys_message + MessageService + push | 落库+SSE；path 站内外 |
| 钉钉 | 登录+组织同步；发消息待补 | 工作通知；绑定 sys_social |
| 文件 | sys_oss；base_item_image 模式 | odm_biz_file 只存 oss_id |
| 字典 | sys_dict_* | 阶段/状态/类型 |
| 审计 | @Log → sys_oper_log | 唯一审计落点；见 §12 JSON 约定 |

---

## 2. 三维进度（必须独立）

**【设计决策】** 三套状态互不替代；跟进完成不自动推业务阶段。

| 维度 | 落点 | 取值 | 谁改 |
|------|------|------|------|
| 业务阶段 | project_stage / business_stage | 【业务事实】1需求沟通…7完结 | 人工确认 |
| 管理状态 | manage_status（项目保留；任务【新增】） | 【业务事实】1待启动 2进行中 3已暂停 4已完成 5已终止 | 人工 |
| 跟进执行状态 | exec_status | 【业务事实】1待执行 2执行中 3待验收 4验收中 5已完成；【新增】6已取消。界面「待执行」=「待处理」 | 执行/验收流转，见 §7.1 |

规则：

- 系统可给阶段**建议**，不自动改阶段。  
- `business_stage=7` 且 `manage_status≠已完成`：详情/列表提示「阶段已完结，请确认是否将管理状态标为已完成」；统计上**不算**已完成任务。  
- 已暂停/已终止：禁止新建跟进、禁止改阶段；暂停中跟进只读或仅允许取消。【设计决策】暂停禁止改阶段。

---

## 3. 完整数据模型

审计列一律【保留】。主键雪花 bigint。

### 3.1 【新增】`odm_country`

| 字段 | 类型 | 标记 | 说明 |
|------|------|------|------|
| country_id | bigint PK | 新增 | |
| country_code | varchar(16) UK | 新增 | ISO 优先 |
| country_name | varchar(100) | 新增 | |
| country_name_en | varchar(100) | 新增 | 可空 |
| phone_code | varchar(16) | 新增 | 可空 |
| order_num | int | 新增 | |
| status / remark | | 新增 | status 0正常 1停用 |

同一表服务注册国与销售目的地两种引用。

### 3.2 【新增】`odm_customer`

| 字段 | 标记 | 说明 |
|------|------|------|
| customer_id / customer_code UK / customer_name | 新增 | |
| customer_level / customer_status | 新增 | 字典 |
| parent_customer_id | 新增 | 可空 |
| owner_user_id | 新增 | |
| phone / address / region / currency | 新增 | |
| country_id + country_name | 新增 | **注册/主体国家** + 快照 |
| status / remark | 新增 | |

### 3.3 【新增】`odm_brand`

| 字段 | 标记 | 说明 |
|------|------|------|
| brand_id / brand_code / brand_name | 新增 | brand_name 必填；code 可空唯一 |
| customer_id | 新增 | **必填** |
| brand_positioning / competing_brands / consumer_groups / content_level / banned_raw_materials | 新增 | 彩妆品牌字段 |
| inspection_requirement / testing_standards / regulatory_standards | 新增 | |
| sales_area / sales_channels / vegetarian_recipe | 新增 | |
| owner_user_id / status / remark | 新增 | |

### 3.4 【修改】`odm_project`

| 字段 | 标记 | 说明 |
|------|------|------|
| 一期业务字段 | 保留 | 含 AR/SR/FR/owner、阶段、管理状态、目标等 |
| customer_id | 新增 | |
| customer_name | 修改 | **快照**；有下属任务后不可随改客户而变 |
| brand_id | 新增 | 必须属于 customer_id |
| brand_name | 修改 | 快照 |
| sales_country_id / sales_country_name | 新增 | **销售目的地** |
| sales_to_country | **保留·只读** | 一期文本；**新代码禁止写入**；迁移展示兼容 |
| pause_at | 新增 | 进入已暂停的时刻；非暂停为 null |
| pause_days_accum | 新增 | int，已结束的暂停段累计整天数，默认 0 |
| status / remark | 保留 | status=启用停用 ≠ manage_status |

### 3.5 【修改】`odm_task`

| 字段 | 标记 | 说明 |
|------|------|------|
| 一期字段 | 保留 | 含 adjust_config、confirm_price 等 |
| owner_user_id | 保留 | 主责人 |
| customer_id / brand_id + 名称快照 / project_code / project_name | 新增 | 默认继承项目 |
| manage_status | 新增 | 同项目码表 |
| initiator_user_id / accept_user_id | 新增 | |
| plan_start_date / plan_end_date / actual_start_date / actual_end_date | 新增 | |
| pause_at / pause_days_accum | 新增 | 同项目，任务级暂停 |
| overdue_days | 不落库 | Vo 计算，§8.3 |
| stage_progress_pct | 不落库 | Vo：阶段进度估算 |
| cust_design_confirm / cust_sample_confirm / cust_price_confirm / cust_delivery_confirm | 新增 | **客户确认** 1是/2否 默认2 |
| V1.0 短名 design_confirm 等 | 删除（方案层） | 库未建列 |

### 3.6 【修改】`odm_task_follow`

| 字段 | 标记 | 说明 |
|------|------|------|
| 一期核心字段 | 保留 | |
| exec_status | 修改 | +6已取消；流转见 §7.1 |
| main_user_id | 修改 | 执行人 |
| initiator_user_id / owner_user_id / accept_user_id | 新增 | |
| plan_start_date / actual_start_date | 新增 | |
| plan_complete_date | 保留 | 计划完成 |
| complete_date | 修改 | **内部执行完成时间**（提交验收时写入/刷新） |
| accept_time | 新增 | **业务验收通过时间**；驳回时置空 |
| accept_result | 新增 | 1通过 2驳回；空=尚未得出验收结论 |
| reject_note | 新增 | 最近一次驳回原因可空；也可用 confirm_note |
| customer_confirm | 新增 | 本跟进客户认可 1/2 |
| 报价/订单扩展列 | 新增/保留 | real_cost、act_cost、target_gross_rate、request_delivery_date 等 |
| 冗余快照 | 新增 | customer_*、task_*、project_code |
| advance_flag / advance_reason / advance_by | 新增 | 特权提前 |
| pause_at / pause_days_accum | 新增 | 跟进也可随任务暂停只读；字段预留与任务暂停联动时可不用跟进自己暂停 |

### 3.7 【新增】`odm_biz_party`

party_id；biz_type∈project|task|follow；biz_id；role_type∈initiator|owner|executor|collaborator|acceptor；user_id；UK(biz_type,biz_id,role_type,user_id)。

单值字段权威；party 承载多协同并供待办「我协同」。

### 3.8 【新增】`odm_biz_file`

file_id；biz_type；biz_id；oss_id；file_name_snapshot；sort_num。上传走现有 OSS。

### 3.9 【新增】`odm_notify_log`

log_id；dedupe_key UK；channel；event_code；biz_type/biz_id；user_id；site_message_id；dingtalk_task_id；send_status；retry_count；last_error；request_payload；时间戳。

逾期日批 dedupe_key 含日期：`OVERDUE:{bizType}:{bizId}:{userId}:dingtalk:{yyyyMMdd}`，保证每日一次。

---

## 4. 关联与冗余规则

### 4.1 客户–品牌–项目–任务

**【设计决策｜已拍板】**

1. 一客户多品牌；一品牌必须归属一客户。  
2. 一项目一个客户 + 一个品牌；品牌 option 必带 customerId。  
3. 新建线索任务拷贝项目客户/品牌及快照、项目编号名称。  
4. **改客户**：`count(下属未删除线索任务)=0` 才允许；有下属任务直接拒绝，前端无「管理员强制」入口。  
5. **改品牌**：允许在**同一客户**下更换；新 brand.customer_id 必须等于项目 customer_id。有下属任务不阻改品牌（快照：已有任务/跟进保留旧 brand_name；项目行更新为新品牌快照；新建任务用新品牌）。【设计决策】已落地任务不回写品牌快照。  
6. 主数据改名不级联覆盖业务快照。

### 4.2 国家

| 概念 | 字段 |
|------|------|
| 客户注册/主体国 | customer.country_id + country_name |
| 销售目的地 | project.sales_country_id + sales_country_name |

`sales_to_country`：只读兼容历史，禁止新写。

### 4.3 冗余写入

选主数据写 ID+当时名；建任务/跟进从上级拷贝；follow 继续冗余 project_id。

---

## 5. 三个详情页布局与 Tab

路由：`/odm/project|task|follow/detail/:id`（隐式）。

上：工具条 + 基本信息（进度/结果置顶）。下：Tab + Grid。

### 5.1 项目

首屏：阶段、管理状态、任务数、**已完成任务数（manage=已完成）**、进行中、待验收跟进数、逾期数、**阶段进度估算**（§10，勿称工作量完成率）。  
stage=7 且 manage≠已完成时黄条提示人工确认管理完成。  
工具条：编辑时若有下属任务，客户选择器禁用。  
Tab：线索任务｜跟进汇总｜附件｜客户/品牌快照。

### 5.2 线索任务

首屏：阶段、管理状态、主责、目标量额、计划/实际、有效逾期、客户确认四灯、确认单价、阶段进度估算。  
Tab：跟进｜客户确认｜责任/协同｜附件｜归属项目。

### 5.3 跟进

首屏：类型、exec_status、执行/验收人、计划、**内部完成时间 complete_date**、**验收通过时间 accept_time**、accept_result、逾期。  
Tab：差异字段｜执行与验收｜附件｜归属任务。

列表按钮：新增ODM项目 / 新增线索任务 / 新增线索任务跟进。

---

## 6. 跟进矩阵

follow_type【业务事实】：1方案 2报价 3打样 4订单评审。

| 阶段 | 新产品/升级 | 翻单 |
|------|-------------|------|
| 1 需求沟通 | 不发起 | 同左 |
| 2 方案 | 方案 | 仅 adjust_config 有效 |
| 3 打样 | 打样 | 仅 adjust_config 有效 |
| 4 报价 | 报价 | 报价（主路径） |
| 5 下单 | 订单评审 | 订单评审 |
| 6 生产 | **不可新建（含特权）** | 同左 |
| 7 完结 | **不可新建（含特权）** | 同左 |

**【设计决策】**

- 同类型可多轮。  
- `availableTypes` 与前端按钮同一 `OdmFollowMatrix`。  
- 特权 `odm:follow:advance`：仅允许相对当前阶段**提前**进入矩阵内「尚未到达、但非 6/7 禁用」的类型；**生产/完结阶段特权同样拒绝**；翻单方案/打样仍要 adjust_config。  
- 暂停/终止：普通与特权均不可新建。

---

## 7. 结果语义与跟进状态机

### 7.1 跟进 exec 状态机【设计决策】

```text
待执行(1) --开始执行--> 执行中(2)
执行中(2) --提交验收--> 待验收(3)   ※ 写入/刷新 complete_date = 内部执行完成时间
待验收(3) --验收人开始审--> 验收中(4)  ※ 可选，可从待验收直接过
待验收(3)/验收中(4) --验收通过--> 已完成(5)
        ※ accept_result=1，accept_time=验收通过时间；complete_date 保持提交验收时的内部完成时间
待验收(3)/验收中(4) --验收驳回--> 执行中(2)
        ※ accept_result=2，accept_time=null，可写 reject_note；允许再次提交验收
任意未终态 --取消--> 已取消(6)
已完成/已取消为终态（已完成不可驳回回退；纠错走数据修复权限外流程）
```

要点：

- **内部执行完成时间** = `complete_date`（提交验收时落库）。  
- **业务验收通过时间** = `accept_time`（仅通过时）。  
- 驳回回到执行中，可再提交；再次提交验收时刷新 `complete_date`。  
- 「内部完成」≠ 客户确认；≠ 自动改任务阶段。

### 7.2 三类结果对照

| 概念 | 落点 | 写入时机 |
|------|------|----------|
| 内部完成 | complete_date + 曾进入待验收 | 提交验收 |
| 业务验收 | accept_result / accept_time | 验收通过/驳回 |
| 客户确认 | task.cust_* ；可选 follow.customer_confirm | 显式客户确认接口 |

禁止：跟进已完成自动点亮客户确认；报价完成自动改 confirm_price（确认价单独动作或验收通过时可选填）。

阶段建议仍可按「某类跟进验收通过」提示，人工改阶段。

---

## 8. 责任、时间、逾期与暂停

### 8.1 角色

发起 / 主责 / 执行 / 协同(party) / 验收。跟进默认：发起=当前用户，主责=任务主责，验收=任务 accept 或发起人。

### 8.2 时间字段

任务、跟进均具备计划起止与实际起止（跟进实际完成用 complete_date 表达内部完成；任务 actual_end 在管理完成或阶段完结时人工/规则写入——【设计决策】改 manage=已完成时若 actual_end 空则填当天）。

### 8.3 有效逾期天数（后端统一）

定义：

- `pause_days_accum`：历史已结束暂停段的整天数之和。  
- 若当前 `manage_status=已暂停` 且 `pause_at` 非空：额外 `current_pause_days = 日期差(今天, pause_at)`（按日历日）。  
- `paused_total = pause_days_accum + (当前暂停? current_pause_days : 0)`。

未完成单据：

- `raw = max(0, 今天 - 计划结束日)`（无计划结束 → overdueDays=null）。  
- **非暂停**：`overdueDays = max(0, raw - pause_days_accum)`。  
- **暂停中**：逾期**冻结**——返回进入暂停那一刻的值：`max(0, 日期差(pause_at日期, 计划结束日) - pause_days_accum)`，Vo 同时 `overdueFrozen=true`；暂停期间数值不随日期增加。

已完成（任务 manage=已完成或跟进 exec=已完成）：

- `raw = max(0, 实际完成日 - 计划结束日)`；`overdueDays = max(0, raw - pause_days_accum)`（完成前已累计的暂停仍扣减）。

已取消 / 已终止：overdueDays 不纳入待办逾期列表；可返回 null。

前端只展示 Vo，不算。

### 8.4 暂停 / 恢复【设计决策】

进入已暂停：

1. 校验当前非暂停；设 manage_status=已暂停，`pause_at=now`。  
2. 冻结阶段进度展示（阶段本不可改；Vo `stageProgressFrozen=true`）。  
3. 禁止新建跟进、改阶段。

恢复为进行中：

1. `pause_days_accum += 日历日差(今天, pause_at)`（至少按日取整，不足一日【设计决策】按 0 记，满一日记 1，与逾期日粒度一致）。  
2. `pause_at=null`，manage_status=进行中。  
3. 进度与逾期按新公式继续。

项目暂停与任务暂停【设计决策】：项目暂停时，下属未完成任务批量只读并视为冻结（接口层按项目状态拦截写）；不强制改写每条任务 manage_status，避免恢复时状态污染。任务自身也可单独暂停。

---

## 9. 全局待办中心

菜单：我的待办 → `odm/todo/index`。聚合查询，无副本表。

| 页签 | 内容 |
|------|------|
| 待我执行 | 两类行，`itemKind` 区分：① **线索任务待推进** `itemKind=task_pending`：owner=me，manage=进行中，**不存在**未删除跟进，项目未终止/暂停；② **跟进任务待执行** `itemKind=follow_exec`：exec∈(待执行,执行中)，main_user=me 或 party executor，所属任务/项目未暂停终止 |
| 待我验收 | follow exec∈(待验收,验收中)，accept_user=me |
| 我发起 | initiator=me 的任务或跟进 |
| 我协同 | party.collaborator=me，单据未终态 |
| 已逾期 | 上列相关范围内 overdueDays>0 且未冻结排除项（暂停行不进已逾期页签，或进了但标记已冻结——【设计决策】**暂停不进已逾期页签**） |

`GET /odm/todo/summary` 返回各 tab 计数（待我执行可拆 taskPendingCount / followExecCount）。  
`GET /odm/todo/list?tab=&itemKind=&page=`。点击跳详情并鉴权。

---

## 10. 阶段进度估算与看板

### 10.1 任务「阶段进度估算」

**【设计决策】** 名称统一为 **阶段进度估算**（`stageProgressPct`）。表示阶段位置估算，**不代表工作量完成率，不代表交付成果完成率**。

| business_stage | 估算 |
|----------------|------|
| 1…7 | 10% / 25% / 40% / 55% / 70% / 85% / 100% |

已终止：不计入项目聚合分子，单独展示终止。  
已暂停：估算值按当前 stage 计算但标记冻结（stage 不变故数值不变）。

客户确认不进估算公式，独立灯位。

### 10.2 项目「阶段进度估算」

- 分母：未删除且 manage≠已终止的线索任务数；0 → null。  
- 分子：各任务 stageProgressPct 之和。  
- 项目估算 = 分子/(分母×100)，一位小数。  
- UI 文案：**阶段进度估算**，禁止写成「完成率/工作量完成」。

已完成任务数 = `manage_status=已完成` 的任务数。  
进行中 = manage=进行中；待验收 = 下属 follow 待验收/验收中条数；逾期 = 有效逾期>0 且未暂停。

---

## 11. 站内消息与钉钉

业务成功后异步通知；失败不回滚。

### 11.1 站内

path 站内外嗅探；点击校验接收人 + 单据 query 权限。dataJson 含 bizType/bizId/eventCode。

### 11.2 防重与日志

odm_notify_log + dedupe_key；失败重试最多 3 次；未绑定跳过；10 分钟同 event 合并。

### 11.3 钉钉

AgentId=登录应用；无 public-base-url 则纯文本。

触发：指派、跟进发起、待验收、验收结果、阶段/管理状态、客户确认；**逾期提醒（V3）**。

**逾期日批【设计决策｜V3】**

- 定时每天一次（时点【设计决策】默认工作日 09:30 服务器时区 Asia/Shanghai，可配置）。  
- 扫描有效逾期>0 的任务/跟进；排除 manage∈(已完成,已终止,已暂停)、follow exec∈(已完成,已取消)、所属上级暂停。  
- 接收人：任务主责、跟进执行人、跟进验收人（去重）。  
- dedupe 按人+单据+日；每日最多一条钉钉。  
- 同步可写站内，同一 dedupe 规则。

---

## 12. 附件与操作审计

附件：odm_biz_file + 现有 OSS。

**【设计决策｜已拍板】** 不建 odm 独立审计表。全部关键写操作打 `@Log`，落入 `sys_oper_log`。

**oper_param 约定（JSON 字符串，≤4000）**：

```json
{
  "bizType": "project|task|follow",
  "bizId": 123456789,
  "action": "CUSTOMER_CHANGE|STAGE_CHANGE|MANAGE_STATUS|OWNER_CHANGE|CUSTOMER_CONFIRM|FOLLOW_SUBMIT_ACCEPT|FOLLOW_ACCEPT_PASS|FOLLOW_ACCEPT_REJECT|FOLLOW_ADVANCE|PAUSE|RESUME",
  "before": { "field": "old" },
  "after": { "field": "new" }
}
```

- `title`：`ODM-{对象}-{动作中文}`，便于 like 查询。  
- `business_type`：INSERT/UPDATE/DELETE/OTHER（状态机类用 UPDATE 或 OTHER）。  
- 操作人：现有 oper_name / user_id。  
- 查询：按 title 前缀 `ODM-` + oper_param JSON 内 bizId；详情页「操作记录」Tab（V3）用后台封装查询，避免前端解析巨型日志表无索引——【设计决策】对 oper_param 不做 DB 函数索引；查询条件 title + 时间范围 + oper_name，再内存过滤 bizId；量增大时再加生成列【非本期】。

必须打点的动作：创建/修改/删除、负责人变更、阶段变更、管理状态（含暂停恢复）、客户确认、跟进发起、提交验收、验收通过/驳回、特权提前。before/after 至少含状态与责任人相关字段。

---

## 13. 数据迁移与历史兼容

1. 建国家/客户/品牌；种子国家。  
2. alter 业务表；**保留 sales_to_country，应用层停止写入**；读：优先 sales_country_*，空则回落 sales_to_country 文本。  
3. 人工补客户/品牌并回填 ID。  
4. 过渡期 UI 兼容无 ID。  
5. 校验 SQL：

```sql
SELECT project_id, customer_name, brand_name FROM odm_project
WHERE del_flag='0' AND ((customer_name IS NOT NULL AND customer_id IS NULL)
   OR (brand_name IS NOT NULL AND brand_id IS NULL));

SELECT p.project_id FROM odm_project p
JOIN odm_brand b ON p.brand_id=b.brand_id
WHERE p.customer_id IS NOT NULL AND p.customer_id<>b.customer_id;

SELECT f.follow_id FROM odm_task_follow f
JOIN odm_task t ON f.task_id=t.task_id
WHERE f.project_id IS NOT NULL AND f.project_id<>t.project_id;

-- 阶段完结但管理未完成（提示类）
SELECT task_id, business_stage, manage_status FROM odm_task
WHERE del_flag='0' AND business_stage='7' AND manage_status<>'4';
```

---

## 14. 接口清单（增量）

| 方法 | 路径 | 说明 |
|------|------|------|
| CRUD | `/odm/country\|customer\|brand/**` | brand/optionselect?customerId= |
| GET | `/odm/project/{id}/summary` | 含阶段进度估算、已完成任务数口径 |
| GET | `/odm/task/{id}/summary` | |
| PUT | `/odm/project/{id}` | 有下属任务改客户 → 业务错误码 |
| GET | `/odm/follow/availableTypes` | 矩阵；生产/完结无类型 |
| POST | `/odm/follow/advance` | 特权；阶段 6/7 拒绝 |
| PUT | `/odm/follow/{id}/execStatus` | 开始执行等 |
| PUT | `/odm/follow/{id}/submitAccept` | 提交验收，写 complete_date |
| PUT | `/odm/follow/{id}/accept` | body: pass\|reject + note |
| PUT | `/odm/task/{id}/customerConfirm` | |
| PUT | `/odm/task\|project/{id}/stage` | 人工阶段 |
| PUT | `/odm/task\|project/{id}/manageStatus` | 含暂停/恢复副作用 |
| GET | `/odm/todo/summary\|list` | itemKind 筛选 |
| CRUD | `/odm/file/**` | |
| GET/PUT | `/odm/party/**` | |

权限：`odm:country|customer|brand|project|task|follow|todo|file:*`；`odm:follow:advance`；`odm:task:confirm`；`odm:project:stage`；`odm:task:stage`。无「强制改客户」权限位。

---

## 15. 菜单

国家｜客户｜品牌｜项目｜线索任务｜线索任务跟进｜我的待办。详情隐式路由。字典同 V1.1。

---

## 16. 分版本实施与验收

### V1 业务基础

主数据、FK/快照、详情 Tab、历史兼容、改客户校验、sales_to_country 只读。  
验收：客户→品牌→项目→任务→跟进；有下属任务无法改客户；无 ID 列表正常。

### V2 业务流程

矩阵（含生产不可开单）、特权、差异化表单、责任、三维状态、跟进状态机（提交验收/通过/驳回）、客户确认、时间与暂停/有效逾期。  
验收：驳回回执行中可再提；complete_date 与 accept_time 分离；暂停逾期不涨；stage=7 未管理完成有提示且不计入已完成数。

### V3 业务协同

站内/钉钉、防重重试、**逾期日批钉钉**、全局待办（含任务待推进/跟进待执行）、附件、oper_param 审计约定与操作记录查询。  
验收：待办两类可区分；逾期钉钉同人同单日仅一条；暂停/完成/取消不收逾期钉；审计能追 bizType/bizId/前后值。

### V4 管理分析

看板强化、逾期分析、周期与报价转化。验收文案使用「阶段进度估算」。

---

## 17. 风险

- 纯文本主数据补齐前按 ID 筛选会漏行——保留名称模糊。  
- AgentId / public-base-url 未配导致钉钉弱能力。  
- oper_param 靠 title+时间捞再过滤 bizId，日志量极大时查询变慢——V4 前可接受。  
- 项目暂停不改写子任务 manage，前端需同时判项目状态。  
- 双 Form 漂移——抽公共组件。

---

## 18. 不做事项

- Meta 运行时承载 ODM；工作流引擎；销售易同步；BOM/订单子域。  
- 评论/过程时间轴产品；钉钉待办 API。  
- 客户/品牌改名级联快照；独立业务审计表；管理员强制改客户。  
- 物理删除 sales_to_country（本版明确保留）。

---

## 19. 与现码兼容性

| 项 | 结论 |
|----|------|
| 一期三表字段 | 全保留，只增改 |
| sales_to_country | 列保留，写路径关闭 |
| sys_message / push | 扩展跳转与 ODM 事件 |
| DingTalkClient | 增发消息能力 |
| sys_oss | 附件关系复用 |
| sys_oper_log | 唯一审计；JSON 约定 |
| RBAC | 无强制改客户权限 |

---

## 20. 【待确认】

**无新的待确认事项。** 原 V1.1 §20 八项均已在本版定为【业务事实｜已拍板】或【设计决策】并写入对应章节。公网域名仍按既有拍板「稍后由 Tom 提供配置值」，属实施配置项，不阻塞方案定稿与编码启动（未配置时钉钉无跳转按钮即可开发联调）。
