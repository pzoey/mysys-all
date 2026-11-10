# ODM 项目管理完善方案 V1.1（硬编码落地）

> **状态：已由 V1.2 替代。** 请以同目录 `odm-项目管理完善方案-V1.2.md` 为准；本文保留作 V1.1 存档，勿按本文开发。


> 版本：V1.1｜日期：2026-11-09（Asia/Shanghai）  
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue`）  
> 相对 V1.0：保留主数据与三对象硬编码路径，补齐三维进度、结果语义、责任与时间、全局待办、看板口径、通知可靠性、附件与审计、分版本验收。  
> 标记约定：【业务事实】来自现码/现库/已拍板；【设计决策】本期选定做法；【待确认】未拍板，不得当已定规则开发。  
> 字段标记：【新增】/【修改】/【删除】/【保留】。

---

## 0. 结论

以**进度**和**结果**为中心做 ODM 项目管理面：管理者打开系统就能看到阶段、任务进度、谁在做、谁逾期、谁待验收、客户确认到哪一步。过程说明字段保留，系统不做成审批流或过程流水账。

实现方式：在 `ruoyi-odm` 硬编码扩展；复用现有 RBAC、用户组织、`sys_message`+push、`sys_oss`、字典、`@Log`/`sys_oper_log`。公共能力共享，业务表独立。

**【业务事实｜已拍板】**

1. 翻单在方案/打样阶段：仅当 `adjust_config` 去空白后非空，才允许发起方案设计或产品打样。  
2. `odm.notify.public-base-url` 公网域名稍后由 Tom 提供；未配置前钉钉只发文本、不带跳转按钮。  
3. 钉钉工作通知 `agent-id` 与当前登录应用为同一应用。  
4. 一期仅有客户名/品牌名文本：上线后人工补建主数据并回填 ID；补齐前列表/详情兼容「仅有名称、无 ID」。

**【设计决策】** 开发按 V1→V4 分期；确认本 V1.1 后再动代码。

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
业务单据（「三个对象」）：**ODM项目** `odm_project`、**线索任务** `odm_task`、**线索任务跟进** `odm_task_follow`。【业务事实】以现码实体为准；菜单文案「任务/任务跟进」本期改为「线索任务/线索任务跟进」。

辅助：`odm_biz_file`（附件关系）、`odm_biz_party`（责任角色）、`odm_notify_log`（通知发送日志）。均不复制业务主数据。

### 1.2 与公共能力的边界

| 能力 | 现工程位置 | ODM 用法 |
|------|------------|----------|
| RBAC | `sys_menu` / Sa-Token `odm:*` | 菜单+按钮权限；特权提前发起用独立权限位 |
| 用户组织 | `sys_user` / `sys_dept` | AR/SR/FR/责任人存 userId |
| 站内消息 | `sys_message` + `MessageService` + push | 落库+SSE；扩展 path 站内外跳转 |
| 钉钉 | 登录+组织同步已有；发消息待补 | 工作通知 asyncsend；绑定走 `sys_social` |
| 文件 | `sys_oss` + `SysOssController`；品号相册模式 | 业务只存 `oss_id` 关系表 |
| 字典 | `sys_dict_*` | 阶段/状态/类型等文案 |
| 审计 | `@Log` → `sys_oper_log` | 关键写操作打点；业务变更摘要可写 oper_param |

---

## 2. 三维进度（必须独立）

**【设计决策】** 三套状态互不替代、互不自动推导成「另一维已完成」。

| 维度 | 落点 | 取值（与一期对齐处标事实） | 谁改 |
|------|------|---------------------------|------|
| 业务阶段 | 项目 `project_stage`；线索任务 `business_stage` | 【业务事实】1需求沟通 2方案 3打样 4报价 5下单 6生产 7完结 | **人工确认**推进 |
| 管理状态 | 项目 `manage_status`；线索任务【新增】`manage_status` | 【业务事实·项目】1待启动 2进行中 3已暂停 4已完成 5已终止。任务同码。【设计决策】前端文案可将「待启动/进行中」理解为管理上的正常运转 | 人工 |
| 跟进执行状态 | `odm_task_follow.exec_status` | 【业务事实】1待执行 2执行中 3待验收 4验收中 5已完成；【新增】6已取消。界面「待执行」展示为「待处理」 | 执行人/验收人流转 |

规则：

- 某一跟进变为「已完成」，**不得**自动把线索任务或项目的业务阶段推到下一档。  
- 系统可按已完成跟进类型给出**阶段建议**（见 §7），界面展示「建议进入：打样」，由有权限用户点确认后才改 `business_stage` / `project_stage`。  
- 管理状态「已暂停/已终止」时：禁止新建跟进；进行中跟进可只读或仅允许取消。【设计决策】暂停中禁止改阶段。

---

## 3. 完整数据模型

审计列（`create_dept/create_by/create_time/update_by/update_time/del_flag`）凡业务表均【保留】同一套，下表不重复罗列。主键均为雪花 bigint。

### 3.1 【新增】`odm_country`

| 字段 | 类型 | 标记 | 说明 |
|------|------|------|------|
| country_id | bigint PK | 新增 | |
| country_code | varchar(16) UK | 新增 | ISO 优先 |
| country_name | varchar(100) | 新增 | |
| country_name_en | varchar(100) | 新增 | 可空 |
| phone_code | varchar(16) | 新增 | 可空 |
| order_num | int | 新增 | |
| status | char(1) | 新增 | 0正常 1停用 |
| remark | varchar(500) | 新增 | |

用途拆分见 §4.2：同一张国家表，被客户注册国与项目销售目的地**分别引用**。

### 3.2 【新增】`odm_customer`

| 字段 | 类型 | 标记 | 说明 |
|------|------|------|------|
| customer_id | bigint PK | 新增 | |
| customer_code | varchar(64) UK | 新增 | |
| customer_name | varchar(200) | 新增 | |
| customer_level | char(1) | 新增 | 字典 |
| customer_status | char(1) | 新增 | 字典 |
| parent_customer_id | bigint | 新增 | 可空 |
| owner_user_id | bigint | 新增 | → sys_user |
| phone / address | varchar | 新增 | |
| region | char(1) | 新增 | 区域字典 |
| currency | varchar(16) | 新增 | |
| country_id | bigint | 新增 | **注册/主体国家** → odm_country |
| country_name | varchar(100) | 新增 | 名称快照 |
| status / remark | | 新增 | |

### 3.3 【新增】`odm_brand`（彩妆销售品牌字段来自 crm-dev `ltc_brand_library`）

| 字段 | 类型 | 标记 | 说明 |
|------|------|------|------|
| brand_id | bigint PK | 新增 | |
| brand_code | varchar(64) | 新增 | 可空；有则唯一 |
| brand_name | varchar(200) | 新增 | 必填 |
| customer_id | bigint | 新增 | **必填** → odm_customer |
| brand_positioning / competing_brands / consumer_groups | varchar(500) | 新增 | |
| content_level | varchar(128) | 新增 | |
| banned_raw_materials | varchar(500) | 新增 | |
| inspection_requirement | char(1) | 新增 | 1是 2否 |
| testing_standards | varchar(500) | 新增 | |
| regulatory_standards | char(1) | 新增 | 1欧 2美 3澳 4日 |
| sales_area | varchar(256) | 新增 | 文本摘要 |
| sales_channels | char(1) | 新增 | 1线上 2线下 3线上&线下 |
| vegetarian_recipe | char(1) | 新增 | 1Yes 2No |
| owner_user_id | bigint | 新增 | |
| status / remark | | 新增 | |

### 3.4 【修改】`odm_project`

| 字段 | 标记 | 说明 |
|------|------|------|
| project_id…project_desc | 保留 | 一期已有 |
| customer_id | **新增** | → odm_customer |
| customer_name | **修改** | 由可编辑主数据改为**创建/变更当时快照**；有 ID 时从主数据带出后固化 |
| brand_id | **新增** | → odm_brand，且必须属于 customer_id |
| brand_name | **修改** | 同上，快照 |
| sales_country_id | **新增** | **销售目的地** → odm_country |
| sales_country_name | **新增** | 快照 |
| sales_to_country | **修改** | 一期自由文本；迁移期保留只读兼容，新写入走 sales_country_*；【待确认】稳定后是否物理删列 |
| ar_user_id / sr_user_id / fr_user_id / owner_user_id | 保留 | |
| project_stage / manage_status | 保留 | 三维中的阶段与管理状态 |
| project_year / currency / target_qty / target_amount / plan_complete_date | 保留 | |
| status / remark | 保留 | status=启用停用，与 manage_status 不同 |

### 3.5 【修改】`odm_task`（线索任务）

| 字段 | 标记 | 说明 |
|------|------|------|
| task_id / project_id / task_code / task_name / task_type / business_stage / task_sbu / demand_desc | 保留 | |
| target_qty / target_price / target_amount / confirm_price / currency / plan_order_date / adjust_config | 保留 | adjust_config 翻单矩阵关键 |
| owner_user_id | 保留 | 语义收紧为**主责人**（见 §8） |
| customer_id / brand_id | **新增** | 默认继承项目 |
| customer_name / brand_name / project_code / project_name | **新增** | 快照/冗余展示 |
| manage_status | **新增** | 同项目码表 |
| initiator_user_id | **新增** | 发起人；默认 create_by |
| accept_user_id | **新增** | 默认验收人（可空，跟进可覆盖） |
| plan_start_date / plan_end_date | **新增** | 计划起止；plan_end 可与原业务「预计完成」对齐 |
| actual_start_date / actual_end_date | **新增** | 实际起止 |
| overdue_days | **不落库** | 【设计决策】接口计算字段，见 §8.3 |
| cust_design_confirm | **新增** | **客户确认·方案** 1是/2否 默认2 |
| cust_sample_confirm | **新增** | **客户确认·样品** |
| cust_price_confirm | **新增** | **客户确认·报价** |
| cust_delivery_confirm | **新增** | **客户确认·交付/交期要求** |
| （V1.0 草案名 design_confirm 等） | **删除（方案层）** | 不用易与「内部完成」混淆的短名；库中尚未建这些列，无物理删除负担 |

`confirm_price`【保留】：业务接受的确认单价（结果金额），与 `cust_price_confirm`（客户是否认可报价）分离。

### 3.6 【修改】`odm_task_follow`

| 字段 | 标记 | 说明 |
|------|------|------|
| follow_id / task_id / project_id / follow_code / follow_title / follow_type | 保留 | |
| exec_status | **修改** | 增 6=已取消；文案待处理=原待执行 |
| design_type / sample_type | 保留 | 类型差异字段 |
| main_user_id | **修改** | 语义=**执行人** |
| initiator_user_id | **新增** | 发起人 |
| owner_user_id | **新增** | 本跟进主责，可默认=任务主责 |
| accept_user_id | **新增** | 验收人 |
| request_note / response_note / confirm_note | 保留 | 过程说明，次要展示 |
| plan_start_date | **新增** | |
| plan_complete_date | 保留 | 计划完成 |
| actual_start_date | **新增** | |
| complete_date | **修改** | 语义固定为**实际完成日**（内部执行完成） |
| accept_time | **新增** | 业务验收通过时间 |
| accept_result | **新增** | 1通过 2驳回；空=未验收 |
| customer_confirm | **新增** | 本跟进维度客户是否认可交付物 1是/2否；与任务级客户确认分离 |
| pre_order_qty / final_price / order_po_num / order_qty / order_date | 保留 | |
| real_cost / act_cost / target_gross_rate | **新增** | 报价场景 |
| request_delivery_date | **新增** | 订单评审场景 |
| customer_id + customer_name / task_code / task_name / project_code | **新增** | 冗余快照 |
| advance_flag | **新增** | 是否特权提前发起 Y/N |
| advance_reason | **新增** | 提前发起原因，advance_flag=Y 时必填 |
| advance_by | **新增** | 操作人 |

协同人员不进宽表，见 `odm_biz_party`。

### 3.7 【新增】`odm_biz_party`（责任角色，可多协同）

| 字段 | 说明 |
|------|------|
| party_id | PK |
| biz_type | project / task / follow |
| biz_id | |
| role_type | initiator / owner / executor / collaborator / acceptor |
| user_id | → sys_user |
| 唯一 | (biz_type, biz_id, role_type, user_id) |

【设计决策】发起/主责/执行/验收以单据上的单值字段为权威；`odm_biz_party` 主要用于**协同多人**及待办「我协同」。写入单值字段时同步维护 party 行。

### 3.8 【新增】`odm_biz_file`（附件，对齐 base_item_image）

| 字段 | 说明 |
|------|------|
| file_id | PK |
| biz_type | project / task / follow |
| biz_id | |
| oss_id | → sys_oss |
| file_name_snapshot | 上传时原名快照 |
| sort_num | |
| remark | |

上传走现有 `/resource/oss`（或工程现行 OSS 接口）；ODM 只维护关系。前端复用 `FileUpload`/`ImageUpload` 模式。

### 3.9 【新增】`odm_notify_log`

| 字段 | 说明 |
|------|------|
| log_id | PK |
| dedupe_key | UK，防重 |
| channel | site / dingtalk |
| event_code | 如 TASK_ASSIGN / FOLLOW_ACCEPT |
| biz_type / biz_id | |
| user_id | 接收人 |
| site_message_id | 可空 → sys_message |
| dingtalk_task_id | 钉钉返回 |
| send_status | 0待发 1成功 2失败 3跳过(未绑定) |
| retry_count | |
| last_error | |
| request_payload | 摘要 JSON |
| create_time / update_time | |

---

## 4. 关联与冗余规则

### 4.1 客户–品牌–项目–任务

**【设计决策】**

1. 一客户多品牌；一品牌必须且仅归属一客户。  
2. 一项目关联**一个**客户 + **一个**品牌；选品牌时 option 接口强制 `customerId` 过滤。  
3. 新建线索任务：默认拷贝项目的 customer_id/brand_id 及名称快照、project_code/name。  
4. 项目已有下属线索任务时，修改客户或品牌：后端校验——若新品牌不属于新客户则拒绝；若下属任务已按旧客户产生跟进，【设计决策】默认**拒绝直接改客户**，要求无下属任务或仅允许改品牌（同客户下）；【待确认】是否允许「管理员强制改客户并只影响今后新建任务」。  
5. 主数据改名：**不**级联覆盖业务表快照字段。列表优先显示快照；详情可附「主数据当前名」只读对照。

### 4.2 国家：注册国 vs 销售目的地

| 概念 | 字段 | 说明 |
|------|------|------|
| 客户注册/主体国家 | `odm_customer.country_id` + `country_name` 快照 | |
| 产品销售目的地 | `odm_project.sales_country_id` + `sales_country_name` | 替代业务含义上的一期 `sales_to_country` 文本 |

二者可不同国。禁止用客户注册国自动覆盖销售目的地。

### 4.3 冗余写入时机

Service 内固化：选主数据 → 写 ID + 当时名称；建任务/跟进 → 从上级拷贝 ID+快照。跟进继续冗余 `project_id`。【业务事实】一期 follow 已冗余 project_id。

---

## 5. 三个详情页布局与 Tab

路由：`/odm/project/detail/:id`、`/odm/task/detail/:id`、`/odm/follow/detail/:id`（隐式路由，不单独占侧栏）。

统一骨架：上工具条+基本信息（进度/结果字段置顶）；下 Tab+Grid。

### 5.1 项目详情

首屏（结果与进度）：当前阶段、管理状态、线索任务数、已完成任务数、进行中数、待验收跟进数、逾期任务数、**项目完成率**（口径 §10）。

工具条：返回、编辑、删、改阶段（人工）、改管理状态、新增线索任务。

Tab：线索任务｜跟进汇总｜附件｜客户/品牌快照。

### 5.2 线索任务详情

首屏：业务阶段、管理状态、主责人、目标量/额、计划起止、实际起止、逾期天数、四类**客户确认**、确认单价。

工具条：推进阶段（可看系统建议）、发起跟进（矩阵+特权入口）、改主责。

Tab：跟进列表｜结果确认（客户确认操作区）｜责任人/协同｜附件｜归属项目。

### 5.3 跟进详情

首屏：follow_type、exec_status、执行人、验收人、计划/实际时间、逾期、验收结果、本单客户确认。

Tab：类型差异字段｜执行与验收操作｜附件｜归属任务。

列表「新增」文案：【设计决策】项目→「新增ODM项目」；线索任务→「新增线索任务」；跟进→「新增线索任务跟进」。

---

## 6. 跟进矩阵与灵活性

follow_type【业务事实】：1方案设计 2产品报价 3产品打样 4订单需求评审。

| 阶段 \\ 类型 | 新产品/升级 | 翻单 |
|--------------|-------------|------|
| 1 需求沟通 | 不发起 | 同左 |
| 2 方案 | 方案设计 | **仅** adjust_config 有效时允许方案设计 |
| 3 打样 | 打样 | **仅** adjust_config 有效时允许打样 |
| 4 报价 | 报价 | 报价（主路径） |
| 5 下单 | 订单评审 | 订单评审 |
| 6 生产 | 不可新建 | 同左 |
| 7 完结 | 不可新建 | 同左 |

**【设计决策】**

- 同任务允许多轮同类型跟进，不强制唯一。  
- 默认按上表控制；前端按钮与 `GET /odm/follow/availableTypes?taskId=` **同一规则源**（`OdmFollowMatrix`）。  
- 特权提前发起：权限 `odm:follow:advance`；写入 advance_flag/reason/by；仍校验翻单 adjust_config（有调整项才允许提前开方案/打样）。  
- 管理状态暂停/终止或阶段完结：普通与特权均不可新建（特权也不能对已终止项目开单）。【待确认】特权是否允许在「生产」阶段补开报价——默认否。

差异化字段组：方案→design_type；打样→sample_type；报价→成本/毛利/final_price；订单评审→PO/数量/日期/要求交货日。

---

## 7. 结果语义（纠正 V1.0 混淆）

V1.0 用 design/sample/price/delivery_confirm，且倾向「跟进完成就回写」，会把三种结果搅在一起。V1.1 拆开：

| 概念 | 含义 | 落点 | 谁写入 |
|------|------|------|--------|
| 内部完成 | 执行人做完活 | follow.exec_status→已完成 + complete_date | 执行流转 |
| 业务验收 | 发起人/指定验收人认可交付 | follow.accept_result/accept_time/accept_user | 验收动作；通过后常伴随 exec 到已完成 |
| 客户确认 | 客户认可方案/样品/报价/交付要求 | task.cust_*_confirm；可选 follow.customer_confirm | **显式「客户确认」操作**，不跟完成自动挂钩 |

禁止规则：

- 打样跟进内部完成 ≠ 自动 cust_sample_confirm=是。  
- 报价跟进完成 ≠ 自动 cust_price_confirm=是，也 ≠ 改写 confirm_price（confirm_price 由报价验收通过时人工确认或单独「写入确认价」动作）。  
- 订单评审完成 ≠ 交付已完成；cust_delivery_confirm 只表示客户接受交期/交付条款。

阶段建议（非自动）：例如任务下「方案类跟进存在验收通过」→建议阶段≥方案；「打样验收通过」→建议≥打样。建议列表 API 返回，确认仍走改阶段接口并打审计。

---

## 8. 任务责任与时间

### 8.1 角色

| 角色 | 任务 | 跟进 |
|------|------|------|
| 发起人 | initiator_user_id | initiator_user_id |
| 主责 | owner_user_id | owner_user_id |
| 执行 | 可空；多执行用 party | main_user_id |
| 协同 | odm_biz_party collaborator | 同左 |
| 验收 | accept_user_id | accept_user_id |

非每场景必填齐全；新建跟进默认：发起人=当前用户，主责=任务主责，执行可指定，验收=任务 accept 或发起人。

### 8.2 时间字段

计划开始/结束、实际开始/结束见 §3。跟进沿用 plan_complete_date + complete_date，并补 plan_start/actual_start。

### 8.3 逾期天数

**【设计决策】** 仅后端计算，Vo 带出 `overdueDays`：

- 未完成（任务：actual_end 空且 manage 非完成/终止；跟进：exec 非已完成/已取消）：`max(0, 今天 - 计划结束日)`。  
- 已完成：`max(0, 实际完成日 - 计划结束日)`（历史逾期）。  
- 无计划结束日：返回 null，不当 0。

前端只展示，不算。

---

## 9. 全局待办中心

菜单：ODM 下「我的待办」→ `odm/todo/index`。

**【设计决策】** 聚合查询，不建待办业务副本表。数据源=task + follow + party。

| 页签 | 条件（示意） |
|------|----------------|
| 待我执行 | follow：exec∈(待执行,执行中) 且 (main_user=me 或 party executor)；或 task：进行中且 owner=me 且无实际开始【待确认】任务是否进「待执行」——默认跟进为主、任务主责待办进「待我执行」轻量条 |
| 待我验收 | follow：exec∈(待验收,验收中) 且 accept_user=me |
| 我发起 | follow.initiator=me 或 task.initiator=me |
| 我协同 | party.collaborator=me 且单据未完结 |
| 已逾期 | 上述范围内 overdueDays>0 |

接口：`GET /odm/todo/summary`、`GET /odm/todo/list?tab=&page=`。行点击跳对应详情；跳转前鉴权，无权限提示。

---

## 10. 结果管理与进度看板口径

### 10.1 任务进度（0–100）

**【设计决策】** 按业务阶段权重，不用跟进条数：

| business_stage | 进度 |
|----------------|------|
| 1 | 10% |
| 2 | 25% |
| 3 | 40% |
| 4 | 55% |
| 5 | 70% |
| 6 | 85% |
| 7 | 100% |

管理状态「已终止」：进度单独展示为终止，不计入项目完成率分子。【待确认】已暂停是否冻结展示值——默认冻结在暂停前阶段对应进度。

客户确认不直接加进度分，避免「客户未确认却阶段已完结」时双口径打架；客户确认在首屏独立灯位展示。

### 10.2 项目完成率

**【设计决策】**

- 分母：未删除且 manage_status≠已终止 的线索任务数；若为 0，完成率 null。  
- 分子：各任务进度之和。  
- 完成率 = 分子 / (分母×100) ，百分比一位小数。  

「已完成任务数」= manage_status=已完成 或 business_stage=7 的任务数（二者【设计决策】以 manage_status=已完成 为准计数，阶段完结但管理未点完成仍算进行中）。【待确认】若希望 stage=7 即算完成，可改口径。

进行中 / 待验收 / 逾期：分别统计任务 manage=进行中、下属 follow 待验收数、任务 overdueDays>0 数。

项目阶段与任务阶段独立；项目阶段仍人工维护，看板可旁注「下属任务最高阶段」。

---

## 11. 站内消息与钉钉

沿用 `OdmNotifyService`：业务提交成功后异步通知；**失败不回滚业务**。

### 11.1 站内

- path：`http(s)://`→`window.open`；`/`→`router.push`；空不跳。点击时校验当前用户是否在 send_user_ids 且对目标单据有 query 权限。  
- category 建议 `system`，source=`odm`，dataJson=`{bizType,bizId,projectId,taskId,eventCode}`。

### 11.2 防重与日志

- dedupe_key = `eventCode + ':' + bizType + ':' + bizId + ':' + userId + ':' + channel`（同一业务状态变更一次一把钥匙；状态再变则 event 带新状态码）。  
- 先插 `odm_notify_log`（UK 撞车则跳过），再发站内/钉钉，回写 status。  
- 钉钉失败：status=失败，retry_count+1；定时或手动重试，上限【设计决策】3 次，间隔指数退避。  
- 无 `sys_social` 钉钉绑定：status=跳过，不重试。绑定失效（API 显式用户无效）：标记跳过并提示用户重绑。  
- 频率：同一 user+eventCode 同类 10 分钟内合并为一条【设计决策】。

### 11.3 钉钉

AgentId=登录应用；public-base-url 未配置则纯文本。卡片 URL = public-base-url + 站内 path；外网打开后走登录态，无权限进 403 页。

触发点：任务指派、跟进发起、待验收、验收结果、阶段/管理状态变更、客户确认变更、逾期提醒（【待确认】是否 V3 做日批——默认 V3 做待验收/指派，逾期日批放 V4）。

---

## 12. 附件与操作审计

附件：§3.8，复用 OSS，不新建上传栈。

审计：

- 接口层：现有 `@Log` 覆盖增删改。  
- 业务关键：阶段变更、管理状态变更、主责变更、客户确认、跟进发起、验收、特权提前发起——`@Log` title 固定前缀 `ODM-`，oper_param 写清 before/after 关键字段。  
- 不建评论、不做过程时间轴 UI。【设计决策】若 oper_log 检索不便，V3 可加只读「操作记录」页签查 oper_log by title+bizId（bizId 需打进 param）。【待确认】是否要独立 `odm_audit_extra`——默认否，先吃 sys_oper_log。

---

## 13. 数据迁移与历史兼容

步骤：

1. 建国家/客户/品牌表；导入常用国家。  
2. alter 业务表加 ID/快照/责任/结果新列；`sales_to_country` 保留。  
3. 人工（或半自动按名称唯一匹配）建客户/品牌，回填 project/task 的 ID；无法匹配的留 NULL+原名称。  
4. 过渡期 UI：有 ID 显示主数据链+快照；无 ID 显示快照文本并角标「待补主数据」。  
5. 校验 SQL（示例）：

```sql
-- 项目有名无 ID
SELECT project_id, customer_name, brand_name FROM odm_project
WHERE del_flag='0' AND ((customer_name IS NOT NULL AND customer_id IS NULL)
   OR (brand_name IS NOT NULL AND brand_id IS NULL));

-- 品牌客户一致性
SELECT p.project_id FROM odm_project p
JOIN odm_brand b ON p.brand_id=b.brand_id
WHERE p.customer_id IS NOT NULL AND p.customer_id<>b.customer_id;

-- 跟进项目冗余一致
SELECT f.follow_id FROM odm_task_follow f
JOIN odm_task t ON f.task_id=t.task_id
WHERE f.project_id IS NOT NULL AND f.project_id<>t.project_id;
```

迁移前后各跑一遍，差异清单人工消化。

---

## 14. 接口清单（增量）

| 方法 | 路径 | 说明 |
|------|------|------|
| CRUD | `/odm/country|customer|brand/**` | 主数据；brand/optionselect?customerId= |
| GET | `/odm/project/{id}/summary` | 首屏统计+完成率 |
| GET | `/odm/task/{id}/summary` | |
| GET | `/odm/follow/availableTypes` | 矩阵+特权标记 |
| POST | `/odm/follow/advance` | 特权发起 |
| PUT | `/odm/follow/{id}/execStatus` | 执行流转 |
| PUT | `/odm/follow/{id}/accept` | 业务验收 |
| PUT | `/odm/task/{id}/customerConfirm` | 客户确认四灯 |
| PUT | `/odm/task\|project/{id}/stage` | 人工改阶段（可带采纳建议标记） |
| GET | `/odm/todo/summary\|list` | 待办 |
| CRUD | `/odm/file/**` | 按 biz 挂 OSS |
| GET | `/odm/party/**` | 协同维护 |

权限前缀：`odm:country|customer|brand|project|task|follow|todo|file` + list/query/add/edit/remove；另 `odm:follow:advance`、`odm:task:confirm`、`odm:project:stage`。

---

## 15. 菜单

| 顺序 | 名称 | path/component |
|------|------|----------------|
| 0 | 国家 | odm/country/index |
| 1 | 客户 | odm/customer/index |
| 2 | 品牌 | odm/brand/index |
| 3 | 项目 | odm/project/index |
| 4 | 线索任务 | odm/task/index（改名） |
| 5 | 线索任务跟进 | odm/follow/index（改名） |
| 6 | 我的待办 | odm/todo/index |

详情隐式路由。字典：阶段、管理状态、任务类型、跟进类型、执行状态、方案/打样细分、客户级别、法规、渠道等。

---

## 16. 分版本实施与验收

### V1 业务基础

交付：三国主数据、三对象 FK/快照/选择器、三详情+Tab、历史兼容、按钮文案与菜单改名。  
验收：能建客户→品牌→项目（销售目的地国）→线索任务→跟进；无 ID 老数据列表不炸；品牌必属客户。

### V2 业务流程

交付：矩阵+特权提前、差异化表单、责任与协同、三维状态、结果三分离与客户确认、时间与逾期。  
验收：新品主路径跑通；翻单无调整项开不出方案/打样；跟进完成不自动改客户确认；改阶段必须人工；逾期天数各页一致。

### V3 业务协同

交付：站内站外跳转、钉钉通知+日志防重重试、全局待办、附件、关键操作审计。  
验收：待办可跳详情；钉钉失败不丢业务；未配公网域名时无坏链按钮；无权限跳转被拦。

### V4 管理分析

交付：项目进度看板强化、任务统计、逾期分析、周期与报价转化统计。  
验收：完成率与 §10 口径一致；管理者能按逾期/待验收筛选。

---

## 17. 风险

- 存量纯文本主数据依赖人工补齐，过渡期筛选「按客户 ID」会漏无 ID 行——列表需提供按名称模糊。  
- AgentId 漏配导致钉钉全失败，需启动检查。  
- 完成率权重若业务不服，只改 §10 表，不改跟进计数。  
- 特权提前易被滥用——靠权限+原因必填+审计。  
- 详情与 Dialog 双 Form 易漂移——抽公共表单组件。

---

## 18. 不做事项（本期边界）

- Meta 运行时对象承载 ODM。  
- 工作流引擎审批。  
- 销售易同步。  
- BOM / 订单子域。  
- 评论系统、过程时间轴产品。  
- 钉钉待办（todo）API。  
- 客户/品牌改名全库级联快照。

---

## 19. 与现码兼容性核对摘要

| 项 | 结论 |
|----|------|
| odm 三表一期字段 | 全部保留；本方案只增改 |
| 前端三 index Dialog | 保留快速入口；详情为正式工作台 |
| sys_message.path | 已有；补前端嗅探与权限 |
| DingTalkClient | 仅组织 API；发消息新客户端方法 |
| sys_oss / base_item_image | 附件关系表照此模式 |
| @Log / sys_oper_log | 直接用；BusinessType 枚举无自定义值，用 UPDATE/INSERT/OTHER |
| 字典 / RBAC | 标准扩展菜单 SQL |

---

## 20. 【待确认】清单（开发前需 Tom 拍板）

1. 项目已有下属任务时，是否允许管理员强制更换客户（默认不允许）。  
2. `sales_to_country` 列在迁移稳定后是否物理删除。  
3. 特权是否允许在「生产」阶段补开报价类跟进（默认否）。  
4. 「已完成任务」计数以 manage_status 为准还是 business_stage=7 为准（默认 manage_status）。  
5. 已暂停任务的进度是否冻结（默认冻结）。  
6. 逾期日批钉钉提醒是否进 V3 或 V4（默认 V4）。  
7. 是否需要独立业务审计表（默认否，用 sys_oper_log）。  
8. 待办「待我执行」是否包含「主责任务但尚未拆跟进」的任务行（默认包含一条任务待办）。
