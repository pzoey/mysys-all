# ODM 项目管理完善方案（硬编码落地）

> **状态：已由 V1.1 替代。** 请以同目录 `odm-项目管理完善方案-V1.1.md` 为准；本文保留作 V1.0 存档，勿按本文开发。


> 日期：2026-11-09（Asia/Shanghai）  
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue`）  
> 口径：在一期 CRUD 之上，按业务对象硬编码补主数据、详情聚合页、跟进场景矩阵、站内消息跳转与钉钉通知。字段与关系对齐本机 `crm-dev` 的 LTC 瘦身设计，不引入销售易同步。

## 1. 结论

本期把 ODM 从「三张表的增删改查对话框」升级成可日常跟进的项目管理面：主数据（国家 / 客户 / 品牌）挂进菜单；项目、线索任务、线索任务跟进都有上下结构的详情页；跟进按任务类型×业务阶段决定能发起哪几种单据；消息带可区分站内/站外的 URL；关键节点同时推站内消息和钉钉工作通知。

业务主线仍然是：**进度**（阶段、管理状态、执行状态）和**结果**（确认价、报价、PO、完成日、任务确认位）。过程说明字段保留，但页面与通知不围着过程流水转。

**已拍板（2026-11-09）：**

1. 翻单在方案/打样阶段：仅当任务存在调整项（`adjust_config` 非空）时，才允许发起方案设计或产品打样。  
2. 钉钉卡片公网前端域名：配置项 `odm.notify.public-base-url`，域名稍后由 Tom 提供；未配置前钉钉通知只发文本、不带跳转按钮。  
3. 钉钉工作通知 `agent-id`：与当前钉钉登录应用为同一应用。  
4. 一期仅有客户名/品牌名文本的数据：上线后人工补建 `odm_customer` / `odm_brand` 并回填 ID；补齐前列表与详情短期兼容「仅有名称、无 ID」展示。

## 2. 三个对象（以现码为准）

| 业务名 | 表 | 实体 | 现菜单文案 | 本期建议菜单文案 |
|--------|----|------|------------|------------------|
| ODM项目 | `odm_project` | `OdmProject` | 项目 | 项目 |
| 线索任务 | `odm_task` | `OdmTask` | 任务 | 线索任务 |
| 线索任务跟进 | `odm_task_follow` | `OdmTaskFollow` | 任务跟进 | 线索任务跟进 |

关系：`项目 1—N 线索任务 1—N 线索任务跟进`。跟进写库时已冗余 `project_id`。

用户口头说的「三个对象详情页」对应以上三者。客户、品牌、国家是主数据，不是这三个核心业务单据。

## 3. 现状（事实）

**后端**（`ruoyi-modules/ruoyi-odm`）只有 project / task / follow 的 Controller + Service + Domain，标准 CRUD + `optionselect`。无客户、品牌、国家实体；项目上 `customer_name`、`brand_name`、`sales_to_country` 是自由文本。

**前端**（`views/odm/{project,task,follow}/index.vue`）全部是「查询 + 列表 + Dialog」。没有独立详情路由，没有上方基本信息 + 下方 Tab Grid。列表「新建」按钮文案仍是「新增」；项目 Dialog 标题已是「新增ODM项目」，线索任务 Dialog 标题仍是「新增任务」。

**SQL**：`script/sql/update/update_odm_project_phase1.sql`、`update_odm_project_phase1_menu.sql` 已在本机 `ry-vue` 执行。菜单目录 `ODM项目管理`，子页 project / task / follow。

**站内消息**：`sys_message.path` + `PushPayloadDTO.path` 已有；前端消息中心点击一律 `router.push(path)`，外链会失败。`isExternal` 工具已在前端存在，消息点击未用。

**钉钉**：已有登录（JustAuth DINGTALK_V2）与组织同步（`DingTalkClient` 部门/人员、`sys_social` 绑定）。`DingTalkClient` **没有**工作通知发送方法。`ding-ref.tar.gz` 里 Jeecg 参考实现了 Text / Markdown / ActionCard 发送，可作为对照。本机 `dingtalk` 配置目前只有同步锚点，发消息还需要 `agent-id`。

**主数据缺口**：`ruoyi-base` 只有物料大类/品号/BOM，无国家/客户/品牌表；`metabiz` 也不承载这三张业务主数据。彩妆品牌字段以 `crm-dev/sql/010_ltc_lean_tables.sql` 的 `ltc_brand_library` 为准。

## 4. 数据模型

### 4.1 新增 `odm_country`（国家）

放在 `ruoyi-odm`，菜单挂在「ODM项目管理」下，作为销售国家主数据。项目的 `sales_to_country` 从自由文本改为引用本表（保留展示冗余字段）。

| 字段 | 类型 | 说明 |
|------|------|------|
| country_id | bigint PK | 雪花 |
| country_code | varchar(16) UK | ISO 二字码优先，如 CN / US |
| country_name | varchar(100) | 中文名 |
| country_name_en | varchar(100) | 英文名，可空 |
| phone_code | varchar(16) | 电话区号，可空 |
| order_num | int | 排序 |
| status | char(1) | 0正常 1停用 |
| remark | varchar(500) | |
| 审计 / del_flag | | 同现有表 |

接口：`/odm/country` CRUD + `optionselect`。权限：`odm:country:*`。

### 4.2 新增 `odm_customer`（客户）

字段从 `ltc_account` 瘦身，去掉销售易 ID。

| 字段 | 类型 | 说明 |
|------|------|------|
| customer_id | bigint PK | |
| customer_code | varchar(64) UK | 客户代码 |
| customer_name | varchar(200) | 客户全称 |
| customer_level | char(1) | 级别，字典 `odm_customer_level` |
| customer_status | char(1) | 状态，字典 `odm_customer_status` |
| parent_customer_id | bigint | 上级客户，可空 |
| owner_user_id | bigint | 客户负责人 → sys_user |
| phone | varchar(64) | |
| address | varchar(500) | |
| region | char(1) | 区域字典 |
| currency | varchar(16) | 默认币种 |
| country_id | bigint | 注册/主体国家 → odm_country |
| status / remark / 审计 / del_flag | | |

接口：`/odm/customer`。权限：`odm:customer:*`。

### 4.3 新增 `odm_brand`（品牌）

字段从 `ltc_brand_library`（彩妆销售品牌）整理，强制挂客户。

| 字段 | 类型 | 说明 |
|------|------|------|
| brand_id | bigint PK | |
| brand_code | varchar(64) | 可空；有则唯一 |
| brand_name | varchar(200) | 必填 |
| customer_id | bigint | **必填** → odm_customer |
| brand_positioning | varchar(500) | 品牌定位 |
| competing_brands | varchar(500) | 对标/竞对 |
| consumer_groups | varchar(500) | 消费人群 |
| content_level | varchar(128) | 内容物等级 |
| banned_raw_materials | varchar(500) | 禁用原料 |
| inspection_requirement | char(1) | 1是 2否 |
| testing_standards | varchar(500) | 特殊检验要求 |
| regulatory_standards | char(1) | 1欧标 2美标 3澳标 4日标 |
| sales_area | varchar(256) | 销售区域文本摘要 |
| sales_channels | char(1) | 1线上 2线下 3线上&线下 |
| vegetarian_recipe | char(1) | 1Yes 2No |
| owner_user_id | bigint | |
| status / remark / 审计 / del_flag | | |

接口：`/odm/brand`，列表支持按 `customerId` 过滤；`optionselect?customerId=`。权限：`odm:brand:*`。

### 4.4 三张业务表改造

**`odm_project`**

| 动作 | 字段 |
|------|------|
| 新增 | `customer_id`、`brand_id`、`country_id` |
| 保留冗余 | `customer_name`、`brand_name`；新增 `country_name` |
| 原 `sales_to_country` | 迁移含义到 `country_id` + `country_name`；旧列可先留空兼容一版，写接口只维护新字段 |

**`odm_task`（线索任务）**

| 动作 | 字段 |
|------|------|
| 新增 FK | `customer_id`、`brand_id`（从项目带入，允许个别任务改品牌时再议） |
| 新增冗余 | `customer_name`、`brand_name`、`project_code`、`project_name` |
| 结果向字段（本期补） | `design_confirm`、`sample_confirm`、`price_confirm`、`delivery_confirm`（char 1是/2否，默认 2）；翻单可继续用 `adjust_config` 文本 |

**`odm_task_follow`（线索任务跟进）**

| 动作 | 字段 |
|------|------|
| 新增 FK | `customer_id` |
| 新增冗余 | `customer_name`、`task_code`、`task_name`、`project_code` |
| 按跟进类型差异化（同表可空列） | 方案：`design_type`（已有）；打样：`sample_type`（已有）；报价：补 `target_gross_rate`、`final_price`（已有 final_price）、`real_cost`、`act_cost`；订单评审：`order_po_num`/`order_qty`/`order_date`（已有），补 `request_delivery_date` |
| 结果 | `request_confirm`、`customer_confirm`（1是/2否） |

冗余规则（写死在 Service，不靠触发器）：

1. 选客户/品牌/国家时，把名称写入冗余列。  
2. 新建线索任务：从项目拷贝 `customer_id/brand_id` 及名称、项目编号名称。  
3. 新建跟进：从任务拷贝 `project_id`、客户、任务编号名称；`project_id` 继续冗余。  
4. 客户/品牌改名时：本期不做全量级联回写；列表展示以冗余为准，详情可再查主表。需要级联时单开脚本。

库层：MySQL 上对业务 FK 用索引；是否加 `CONSTRAINT FOREIGN KEY` 与一期一致——**加索引、应用层校验存在性**，避免硬 FK 拖住历史脏数据清理。

## 5. 详情页结构（三个对象统一）

路由（动态菜单外挂隐式路由，或列表点行进详情）：

- `/odm/project/detail/:projectId`
- `/odm/task/detail/:taskId`
- `/odm/follow/detail/:followId`

页面骨架上下两段：

**上：工具条 + 基本信息**

- 左：返回列表、编辑、删除（按权限）
- 中/右：状态动作（项目：改管理状态/阶段；线索任务：推进阶段、发起跟进下拉；跟进：改执行状态、验收完成）
- 基本信息用 Descriptions / 只读表单，突出阶段、状态、客户、品牌、目标量额、计划/实际完成、确认结果

**下：Tab + Grid**

项目详情 Tab：

| Tab | 数据 | 操作 |
|-----|------|------|
| 线索任务 | `odm_task` where project_id | 新增线索任务、进任务详情 |
| 跟进汇总 | 该项目下全部 follow | 只读跳转 |
| 品牌/客户快照 | 当前关联客户、品牌关键字段 | 跳主数据详情（若有） |
| 消息记录 | 本项目发出的站内消息（按 dataJson 业务键筛，二期可做；一期可先空或只放操作日志占位） | |

线索任务详情 Tab：

| Tab | 数据 |
|-----|------|
| 跟进任务 | 本任务 follow 列表；工具条按矩阵展示「发起方案/报价/打样/订单评审」 |
| 结果确认 | 设计/样品/价格/交期确认位 + 确认价 |
| 归属项目 | 项目摘要卡片，跳项目详情 |

跟进详情 Tab：

| Tab | 数据 |
|-----|------|
| 差异化字段 | 按 `follow_type` 渲染方案/报价/打样/订单评审字段组 |
| 执行与验收 | exec_status、请求/回复/验收说明、完成日 |
| 归属线索任务 | 摘要 + 跳转 |

列表页行操作增加「详情」；双击行进详情。Dialog 仅用于快速新建/轻量编辑；重编辑可进详情上的编辑抽屉，避免两套表单长期分叉——一期允许 Dialog 与详情共用同一 Form 组件。

## 6. 跟进发起矩阵（类型 × 阶段）

跟进仍落一张表 `odm_task_follow`，`follow_type`：

| 值 | 名称 | 主要差异字段 |
|----|------|--------------|
| 1 | 方案设计 | design_type、request/response/confirm_note |
| 2 | 产品报价 | real_cost、act_cost、毛利率、final_price、pre_order_qty |
| 3 | 产品打样 | sample_type、plan/complete_date |
| 4 | 订单需求评审 | order_po_num、order_qty、order_date、request_delivery_date |

线索任务类型 `task_type`：1 新产品开发、2 产品升级更新、3 翻单。  
业务阶段 `business_stage`：1 需求沟通 … 7 完结。

**默认可发起规则（前端按钮显隐 + 后端校验双端一致）：**

| 阶段 \\ 类型 | 新产品(1) / 升级(2) | 翻单(3) |
|--------------|---------------------|---------|
| 1 需求沟通 | 不发起跟进（先完善需求） | 同左 |
| 2 方案 | 方案设计 | 仅当 `adjust_config` 非空时允许方案设计，否则不可发起 |
| 3 打样 | 打样 | 仅当 `adjust_config` 非空时允许产品打样，否则不可发起 |
| 4 报价 | 报价 | 报价（主路径） |
| 5 下单 | 订单需求评审 | 订单需求评审 |
| 6 生产 | 仅查看进行中跟进 | 同左 |
| 7 完结 | 全部禁用新建 | 同左 |

补充约束：

- 同一任务下，同类型跟进允许并行（例如多轮打样），不强制唯一。  
- 翻单（`task_type=3`）在阶段 2/3：`availableTypes` 判定方案设计、产品打样前必须校验 `adjust_config` 非空（去空白后仍有内容）；无调整项则不返回这两种类型。  
- 「发起」按钮预填 `task_id/project_id/customer_id/follow_type`，标题默认「{任务名}-{跟进类型}-{日期}」。  
- 完结类管理状态（项目已完成/已终止，或任务阶段完结）禁止新建跟进。  
- 矩阵配置落后端常量类 `OdmFollowMatrix`（或 JSON 配置文件），前端接口 `GET /odm/follow/availableTypes?taskId=` 返回当前可发起类型列表，避免前后端各写一份。

跟进表单按 `follow_type` 切换字段组；公共字段：标题、执行人、期望完成、请求说明、执行状态。

## 7. 进度与结果（相对一期的补强）

项目管理页与详情首屏固定展示：

- 项目：`project_stage`、`manage_status`、目标数量/金额、计划完成日；聚合只读：线索任务数、进行中跟进数、最近完成跟进日（Service 统计，不建宽表）。  
- 线索任务：`business_stage`、目标量价额、`confirm_price`、四个确认位、预计下单日。  
- 跟进：`exec_status`、实际完成日、`final_price` / PO / 订单量。

过程类长文本（需求描述、请求/回复说明）放次要折叠区或 Tab，不进列表列。

阶段推进：一期用手改下拉；跟进「已完成」时可选回写任务确认位（方案完成 → design_confirm=是；打样完成 → sample_confirm；报价完成写 confirm_price + price_confirm；订单评审完成写 delivery 或保持交期位人工点）。回写规则写在 `OdmTaskFollowServiceImpl` 完成态变更处。

## 8. 列表按钮文案（需求 4、5）

| 页面 | 现文案 | 改后 |
|------|--------|------|
| 项目列表工具条 | 新增 | **新增ODM项目** |
| 线索任务列表工具条 | 新增 | **新增线索任务** |
| 线索任务 Dialog 标题 | 新增任务 | 新增线索任务 |
| 跟进列表（可选统一） | 新增 | 新增线索任务跟进 |

菜单「任务」改为「线索任务」，「任务跟进」改为「线索任务跟进」（改 `sys_menu.menu_name`，脚本幂等 update）。

## 9. 站内消息 URL（需求 7）

表与推送体继续用 `path`，约定协议：

| path 形态 | 判定 | 前端行为 |
|-----------|------|----------|
| 以 `http://` / `https://` 开头 | 站外 | `window.open(path, '_blank')` |
| 以 `/` 开头的前端路由 | 站内 | `router.push(path)`，可带 query |
| 空 | 无跳转 | 仅标已读 |

改动点：

1. `layout/components/notice/index.vue` 的 `onNewsClick`：用已有 `isExternal`/`isHttp` 分支。  
2. 可选：`sys_message` 增加 `link_type` char(1)（1站内 2站外），写入时根据 path 自动填；前端优先读 link_type，缺省再嗅探 path。一期只靠嗅探也够。  
3. ODM 发消息时 path 示例：站内 `/odm/task/detail/123`；站外完整 URL（例如钉钉文档、客户门户）。  
4. `dataJson` 建议固定业务键：`{ bizType, bizId, projectId, taskId }`，方便以后消息列表反查。

推送仍走现有 `MessageService.publishMessage` + SSE/WebSocket（`ruoyi-common-push`）。

## 10. 钉钉消息通知（需求 8）

在现有钉钉能力上补「工作通知」通道，与站内消息并行。

**发送入口**

- 新建 `DingTalkMessageClient`（或扩 `DingTalkClient`）：调用 `topapi/message/corpconversation/asyncsend_v2`。  
- 首期消息形态：ActionCard（标题 + markdown 摘要 + 单按钮跳转 URL）或 Markdown；对照 `ding-ref` 的 `sendActionCardMessage`。  
- 配置项扩到 `DingTalkProperties`：`agent-id`（必填才能发，**与当前钉钉登录应用为同一应用**）、可选 `message.enabled`。client-id/secret 继续与登录凭证回退同一套。

**用户映射**

- `sys_user.user_id` → `sys_social`（source ∈ dingtalk / DINGTALK / DINGTALK_V2）取钉钉 userid。  
- 无绑定：跳过钉钉，只发站内，写发送日志「未绑定」。

**业务触发点（ODM）**

| 事件 | 接收人 | 站内 path |
|------|--------|-----------|
| 新建/指派线索任务 | owner、项目 AR/SR | 任务详情 |
| 发起跟进 | main_user、任务 owner | 跟进详情 |
| 跟进待验收 / 已完成 | 发起人、任务 owner | 跟进详情 |
| 项目阶段或管理状态变更 | AR/SR/FR/owner | 项目详情 |

封装 `OdmNotifyService`：先 `MessageService` 落库+推 SSE，再异步调钉钉；钉钉失败只记 `sys_dingtalk_sync_log` 同类或新建 `odm_notify_log`，**不回滚业务事务**。

跳转 URL：钉钉卡片用配置项 `odm.notify.public-base-url`（公网前端域名，**稍后由 Tom 提供**）拼站内路由。未配置该域名时，钉钉通知只发文本摘要、不带跳转按钮；域名到位后再打开 ActionCard 单按钮跳转。

## 11. 菜单与权限

在 `ODM项目管理` 下增加：

| 顺序 | 菜单 | 路由 | 权限前缀 |
|------|------|------|----------|
| 0 | 国家 | odm/country/index | odm:country |
| 1 | 客户 | odm/customer/index | odm:customer |
| 2 | 品牌 | odm/brand/index | odm:brand |
| 3 | 项目 | 已有 | odm:project |
| 4 | 线索任务 | 已有（改名） | odm:task |
| 5 | 线索任务跟进 | 已有（改名） | odm:follow |

详情页可不单独挂菜单，用路由 `hidden` 或前端静态附属路由。按钮权限沿用 list/query/add/edit/remove；跟进「发起」用 `odm:follow:add`。

字典建议（`sys_dict_type/data`）：项目阶段、管理状态、任务类型、跟进类型、执行状态、方案细分、打样子类型、客户级别、法规标准、销售渠道——把前端写死的 options 迁一部分进字典，便于运营改文案；矩阵规则仍代码常量。

## 12. 接口清单（相对一期增量）

- `/odm/country/**`、`/odm/customer/**`、`/odm/brand/**`  
- `GET /odm/project/{id}/summary`：基本信息 + 任务/跟进计数  
- `GET /odm/task/{id}/summary`  
- `GET /odm/follow/availableTypes?taskId=`  
- `PUT /odm/follow/{id}/execStatus`：改执行状态并触发结果回写与通知  
- 列表查询增加 `customerId`、`brandId`、`countryId` 过滤  

前端 API：`src/api/odm/{country,customer,brand}`；详情组件放 `views/odm/**/detail.vue`，列表 `index.vue` 改按钮文案并链到详情。

## 13. SQL 与实现顺序

脚本建议：

1. `update_odm_project_phase2_master.sql` — 建 `odm_country` / `odm_customer` / `odm_brand`；种子若干常用国家。  
2. `update_odm_project_phase2_alter.sql` — alter 三张业务表加 FK 列、冗余列、确认位、报价扩展列；一期仅有名称文本的行不自动建客户/品牌，上线后人工补建主数据并回填 ID，过渡期列表兼容纯文本。  
3. `update_odm_project_phase2_menu.sql` — 国家/客户/品牌菜单；任务菜单改名；字典。  
4. `update_odm_project_phase2_message.sql` — 可选 `sys_message.link_type`；钉钉发消息配置项只写文档与 yml 示例，密钥不入库。

开发顺序：

1. 主数据三表 + 菜单 + 选项接口  
2. 业务表 alter + 项目/任务表单改为选择器（客户→品牌级联，国家选择）  
3. 三个详情页骨架与 Tab  
4. 跟进矩阵 + 差异化表单 + 结果回写  
5. 消息点击站内外跳转  
6. 钉钉工作通知 + ODM 触发点  
7. 按钮文案与菜单改名（可最早改，成本低）

## 14. 风险

- 一期冒烟及存量数据多为客户名/品牌名文本：上线后人工补建主数据并回填 ID；补齐前列表与筛选必须兼容「仅有名称、无 ID」，避免空白或报错。  
- 钉钉工作通知与登录共用同一应用的 `agent-id`；配置漏填或填错会导致发送失败，需在 yml 显式写出并与登录应用核对。  
- `odm.notify.public-base-url` 未提供前不发带链卡片；域名配错会导致卡片点开 404，上线前用测试账号点一次验证。  
- 翻单方案/打样依赖 `adjust_config` 非空；若业务把调整项只写在备注里，按钮会不开——调整项必须进 `adjust_config`。矩阵变更只改 `OdmFollowMatrix` / `availableTypes`。  
- 详情页与 Dialog 双入口容易字段漂移，Form 必须抽公共组件。

## 15. 明确不做的边界（本期）

- 销售易同步、Meta 运行时对象、审批流引擎、产品方案 BOM 子域、订单对象。  
- 客户/品牌改名全库级联。  
- 钉钉待办（todo）接口；只做工作通知。  
- 过程时间轴/评论系统。
