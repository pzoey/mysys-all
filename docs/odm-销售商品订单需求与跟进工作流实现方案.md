# ODM 销售商品、订单需求与跟进工作流实现方案

> 版本：本期增量｜日期：2026-11-10（Asia/Shanghai）
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue`）
> 相对 V1.2：在已落地的项目 / 线索任务 / 线索任务跟进之上，增加销售侧结果单据，并把跟进的执行与验收过程交给 Warm-Flow。V1.2 其余约束（矩阵、特权提前、暂停、客户确认、阶段不自动推进、确认价单独写入、跟进完成不等于客户确认）继续有效。
> 标记：【业务事实】已拍板或现码；【设计决策】本期选定做法。

---

## 0. 结论

本期在【ODM项目管理】下新增两个独立结果单据：**销售商品**、**订单需求**，都挂在线索任务上。销售商品用一层商品明细构成单件构成价，并同期维护起订量阶梯价；订单需求是下单结果台账，行金额按订单数量命中的档单价计算。

**线索任务跟进**仍是过程单据，物理表 `odm_task_follow` 保留。执行与验收过程由 Warm-Flow 实例按 1:1 挂在跟进行上；跟进行继续保存类型、差异字段、时间、引用，以及由监听回写的状态投影。业务字段不迁入流程变量。实现仍在 `ruoyi-odm` 硬编码，直接调用已有 `WorkflowService`，不经 MetaBiz 运行时。

开发分两步：先落销售商品、订单需求及任务详情页签；再把跟进状态机切到 Warm-Flow，并把「待我执行 / 待我验收」改查流程待办。

---

## 1. 对象关系

```mermaid
erDiagram
  odm_project ||--o{ odm_task : "project_id"
  odm_task ||--o{ odm_task_follow : "task_id"
  odm_task ||--o{ odm_sales_product : "task_id"
  odm_task ||--o{ odm_order_demand : "task_id"
  odm_sales_product ||--o{ odm_sales_product_line : "product_id"
  odm_sales_product ||--o{ odm_sales_product_tier : "product_id"
  odm_order_demand ||--o{ odm_order_demand_line : "demand_id"
  odm_sales_product ||--o{ odm_order_demand_line : "引用并快照"
  odm_task_follow }o--o| odm_sales_product : "报价跟进引用"
  odm_task_follow }o--o| odm_order_demand : "评审跟进引用"
  flow_instance }o--|| odm_task_follow : "business_id=follow_id"
```

【设计决策】销售商品与订单需求是结果单据，跟进是过程单据。报价跟进（`follow_type=2`）引用该任务当前有效的销售商品版本；订单需求评审跟进（`follow_type=4`）引用一张订单需求。跟进验收通过后，不自动改任务阶段、不自动点亮客户确认、不自动写入 `confirm_price`；确认价仍走显式「写入确认价」。

对象名称与跟进类型「订单需求评审」字面相近，职责分开：前者是下单结果台账，后者是评审过程。

---

## 2. 销售商品

### 2.1 单据口径

【设计决策】销售商品挂在线索任务上，表示该任务对外销售的构成与售价。任务下同一时间只有一个有效版本。被报价跟进或订单需求引用之后，再改明细或阶梯，须复制生成新版本并把新版本设为有效，旧版本保留供已引用单据对照。翻单任务从源任务有效版本复制后再改。

构成价按「1 个销售单位」计算：明细用量是组成该单位的用量，不是订单数量；行小计 = 用量 × 单价；头表构成价 = 各行小计之和，一律服务端重算，前端只展示。损耗、目标毛利率仍作为报价跟进上的过程参数人工维护，本期不由构成价自动倒算档价。

计量单位走系统字典 `odm_unit`，种子先给「个 / 克 / 人时」，允许在字典管理里增补。明细行可空引用 `base_item`（只读带出名称与单位，不引用 `base_bom`，也不在本期做物料展开）。

### 2.2 表结构

`odm_sales_product`（销售商品头）：

| 列 | 类型 | 说明 |
|----|------|------|
| product_id | bigint PK | |
| product_code | varchar(64) | 编号，服务端生成 |
| product_name | varchar(200) | 名称 |
| task_id | bigint not null | 所属线索任务 |
| project_id | bigint | 冗余，便于按项目查 |
| version_no | int not null | 从 1 起，复制时 +1 |
| is_effective | char(1) | 1 有效 / 0 历史；同一 `task_id` 最多一行有效 |
| moq | decimal(18,2) not null | 起订量，同时是第一档 `qty_from` |
| compose_price | decimal(18,4) | 构成价，服务端汇总 |
| currency | varchar(16) | 默认带出项目币种，可改 |
| source_product_id | bigint | 复制来源 |
| remark | varchar(500) | |
| 审计列 | | 与现表一致：status / del_flag / create_* / update_* |

唯一约束：有效版本用部分唯一不便直接建时，由服务在保存、复制、切换有效时校验「同一任务仅一行 `is_effective=1`」。索引：`task_id`、`project_id`、`(task_id, is_effective)`。

`odm_sales_product_line`（商品明细，一层）：

| 列 | 类型 | 说明 |
|----|------|------|
| line_id | bigint PK | |
| product_id | bigint not null | |
| line_no | int | 项次，服务端按保存顺序编号 |
| item_name | varchar(200) not null | 明细名称 |
| base_item_id | bigint | 可选，→ `base_item` |
| quantity | decimal(18,6) not null | 用量（每 1 个销售单位） |
| unit | varchar(32) not null | 字典 `odm_unit` |
| unit_price | decimal(18,4) not null | 单价 |
| line_amount | decimal(18,4) not null | 小计 = 用量 × 单价，服务端写 |

`odm_sales_product_tier`（起订量阶梯价）：

| 列 | 类型 | 说明 |
|----|------|------|
| tier_id | bigint PK | |
| product_id | bigint not null | |
| qty_from | decimal(18,2) not null | 数量下限，含 |
| qty_to | decimal(18,2) | 数量上限，含；空表示该档及以上 |
| unit_price | decimal(18,4) not null | 该档销售单价 |

档位规则由服务端在保存时一次校验：档与档连续、不重叠、不留空隙；第一档 `qty_from` 必须等于头表 `moq`；至多一档 `qty_to` 为空，且必须是最后一档；数量比较按销售单位整数或小数与字段精度一致。明细不按档拆分，各档共用同一套商品明细。

### 2.3 接口与界面

菜单挂在【ODM项目管理】下，位于「线索任务跟进」之后、「我的待办」之前：销售商品 `order_num=6`，路径 `odm/sales-product`，权限前缀 `odm:salesProduct:*`。线索任务详情增加「销售商品」页签，列出该任务各版本，有效版本置顶。头详情内用 Tab 维护明细和阶梯，交互与现有干系人 / 附件子表相同：先有头，再在页签里增删改子行；保存头时一并提交明细和档价并重算构成价。

被引用后的有效版本：头、明细、档价只读，提供「复制为新版本」；新版本保存成功后成为有效版本，旧行 `is_effective=0`。未引用前可以直接改当前有效版本。

主要接口（均在 `ruoyi-odm`）：

- `GET /odm/salesProduct/list`、`GET /odm/salesProduct/{id}`、`POST /odm/salesProduct`、`PUT /odm/salesProduct`、`DELETE /odm/salesProduct/{ids}`
- `GET /odm/salesProduct/byTask/{taskId}`：任务下全部版本，含有效标记
- `POST /odm/salesProduct/{id}/copy`：复制为新版本（翻单或引用后改价走这条）
- 明细、档价随头保存提交；单独维护时用 ` /odm/salesProduct/{id}/line `、` /odm/salesProduct/{id}/tier ` 的增删改，服务端仍重算并重校验档位

权限按钮：`odm:salesProduct:list|query|add|edit|remove|copy`。

---

## 3. 订单需求

### 3.1 单据口径

【设计决策】订单需求是线索任务的下单结果单据，PO 号、下单日期、要求交期、订单数量与金额以本单为台账。类型 4 跟进通过 `order_demand_id` 引用其中一张；跟进详情展示所挂订单需求，不再从跟进表单写入 `order_po_num` / `order_qty` / `order_date` / `request_delivery_date`。这四列保留在 `odm_task_follow` 上供历史行展示。

订单行必须引用该任务的有效销售商品（或下单当时选定的已引用版本，写入后快照版本号）。行金额 = 订单数量 × 命中档的单价。数量低于 `moq` 拒绝保存。命中规则：`qty_from ≤ 订单数量`，且（`qty_to` 为空或 `订单数量 ≤ qty_to`）。保存时把档下限、档上限、档单价一并快照到订单行，之后销售商品再出新版本，已保存的订单行金额不改。

同一线索任务允许有多张订单需求（分批下单）；一张类型 4 跟进只引用其中一张。

### 3.2 表结构

`odm_order_demand`（头）：

| 列 | 类型 | 说明 |
|----|------|------|
| demand_id | bigint PK | |
| demand_code | varchar(64) | 编号，服务端生成 |
| task_id | bigint not null | |
| project_id | bigint | 冗余 |
| po_num | varchar(64) | 客户 PO |
| order_date | date | 下单日期 |
| request_delivery_date | date | 要求交期 |
| total_qty | decimal(18,2) | 服务端汇总 |
| total_amount | decimal(18,4) | 服务端汇总 |
| currency | varchar(16) | 默认项目币种 |
| remark | varchar(500) | |
| 审计列 | | 同现表 |

`odm_order_demand_line`（行）：

| 列 | 类型 | 说明 |
|----|------|------|
| line_id | bigint PK | |
| demand_id | bigint not null | |
| line_no | int | |
| product_id | bigint not null | 引用的销售商品 |
| product_version_no | int not null | 写入时版本快照 |
| order_qty | decimal(18,2) not null | 本行订单数量 |
| unit | varchar(32) | 销售单位，带出 |
| tier_qty_from | decimal(18,2) not null | 命中档快照 |
| tier_qty_to | decimal(18,2) | 快照，空表示及以上 |
| tier_unit_price | decimal(18,4) not null | 命中档单价快照 |
| line_amount | decimal(18,4) not null | 数量 × 档单价，服务端写 |

任务以一件有效销售商品为主时，订单需求通常一行；表结构仍按多行，便于同一单写多个数量行或后续扩展。

### 3.3 接口与界面

菜单 `order_num=7`，路径 `odm/order-demand`，权限前缀 `odm:orderDemand:*`。线索任务详情增加「订单需求」页签。头详情内 Tab 维护行项目，保存时服务端匹配档价、写快照、汇总头金额。已有类型 4 跟进引用时，单据仍可改尚未锁定的业务说明字段；数量与档价一经保存即以快照为准，改数量须重新匹配当前引用版本的档并重写快照。

主要接口：

- `GET /odm/orderDemand/list`、`GET /odm/orderDemand/{id}`、`POST /odm/orderDemand`、`PUT /odm/orderDemand`、`DELETE /odm/orderDemand/{ids}`
- `GET /odm/orderDemand/byTask/{taskId}`
- `GET /odm/orderDemand/matchPrice?productId=&qty=`：按当前有效版本预览命中档与行金额，供录单时展示

权限按钮：`odm:orderDemand:list|query|add|edit|remove`。

报价跟进引用有效销售商品后，若填写了 `pre_order_qty`，详情按该数量匹配档单价，供报价人对照后写入 `final_price`。`final_price` 仍是跟进过程字段，不由销售商品自动回写。

---

## 4. 跟进状态改由工作流承载

### 4.1 职责划分

【设计决策】`odm_task_follow` 继续保存跟进编号、类型、执行人、说明、计划与实际时间、报价与打样等差异字段，以及 `sales_product_id`、`order_demand_id`。过程流转交给一条 Warm-Flow 实例：`business_id` 为跟进主键字符串，`flow_code` 固定为 `odm_task_follow`。四种跟进类型共用这一条流程定义，节点相同，不按类型拆流程。

跟进行新增并回写：

| 列 | 说明 |
|----|------|
| wf_instance_id | 当前实例 ID，无进行中实例时为空 |
| wf_flow_code | 启动时写入 `odm_task_follow` |
| wf_status | 对齐 `BusinessStatusEnum`：draft / waiting / finish / back / cancel / invalid / termination |
| sales_product_id | 报价跟进引用 |
| order_demand_id | 类型 4 跟进引用 |

`exec_status` 保留，作为列表、逾期、矩阵辅助查询的投影，由流程监听写入，禁止业务接口绕过引擎直接改终态。`complete_date` 仍在提交验收时写入（再次提交则刷新）；`accept_time` / `accept_result` 仍在验收通过或驳回时按 V1.2 §7.1 写入。这两个时间字段是业务台账，不以历史任务时间替代。

创建跟进时，矩阵、特权提前（`odm:follow:advance`）、项目或任务暂停禁开等规则仍在 `OdmFollowMatrix` 与跟进服务里校验通过后，再 `startWorkFlow`。客户确认、任务改阶段、写入确认价仍是任务侧显式接口，流程结束事件不触发这些写入。

### 4.2 流程节点与状态投影

引擎实例状态比六态执行机粗，细状态用当前节点区分，再投影到 `exec_status`：

```text
创建跟进并启动流程
  → 当前节点「执行」，exec_status=1 待执行，wf_status=waiting
「开始执行」（跟进业务动作，不办结流程任务）
  → 仍在「执行」节点，exec_status=2 执行中，写入实际开始时间
「提交验收」（办理通过，流入「验收」节点）
  → exec_status=3 待验收，写入/刷新 complete_date
验收人「开始审」（跟进业务动作，可选）
  → 仍在「验收」节点，exec_status=4 验收中
「验收通过」（办理通过，流程结束）
  → exec_status=5 已完成，wf_status=finish，accept_result=1，accept_time=通过时刻
「验收驳回」（退回「执行」节点）
  → exec_status=2 执行中，wf_status=waiting，accept_result=2，accept_time 置空，允许再次提交验收
未终态「取消」（cancelProcessApply 或等价终止）
  → exec_status=6 已取消，wf_status=cancel
```

跟进详情复用平台已有办理组件（`approvalButton`、`submitVerify`、`approvalRecord` 与流程图），办理走 `/workflow/task/*`。跟进服务只保留创建（含启动流程）、「开始执行」、「开始审」这类不对应引擎办理的动作。回写统一走 `ProcessEvent` / `ProcessTaskEvent` 的 ODM 监听（按 `flow_code=odm_task_follow` 过滤），与请假、MetaBiz 的回写方式一致：删实例只把跟进行打回可再启动的状态并清空 `wf_instance_id`，不删跟进行、干系人、附件和引用的结果单据。

驳回后跟行投影必须回到执行中，列表按 `exec_status=2` 筛选即可，不让单据停在仅有 `wf_status=back`、无法对接现有待办口径的状态。监听在退回事件里把 `wf_status` 写回 `waiting`、`exec_status` 写回 `2`。

流程变量只放办理需要的少量字段（例如跟进类型、任务阶段），作为网关或办理人条件的快照，不是主数据。本期流程定义按上述直线节点即可，分支条件若以后要按类型走不同验收人，再加变量白名单。

### 4.3 待办与历史数据

【设计决策】ODM「我的待办」继续作为业务入口，其中「待我执行 / 待我验收」改为按 `flow_code=odm_task_follow` 查当前用户的 `flow_task`，用当前节点区分执行与验收；「线索任务待推进」仍查未拆跟进或待改阶段的线索任务。避免跟进过程同时出现两套待办列表。逾期与暂停冻结仍按跟进行上的计划结束日、`exec_status` 投影、任务/项目暂停字段计算，算法与 V1.2 §8 相同。

上线迁移：未终态跟进按当前 `exec_status` 补启动实例并跳到对应节点（待执行/执行中落在「执行」，待验收/验收中落在「验收」）；已完成、已取消跟进只回填 `wf_status`（finish / cancel），不建活动任务。新单全部走引擎。迁移脚本与流程定义发布放在同一批 SQL 里执行。

原跟进办理接口（如提交验收、验收通过/驳回、取消）在切换完成后由前端改走流程办理组件；后端对应方法可保留为管理修复入口，但正常路径以引擎为准，防止两套写入不一致。

---

## 5. 菜单、权限与脚本

可见菜单顺序：国家、客户、品牌、项目、线索任务、线索任务跟进、**销售商品**、**订单需求**、我的待办。销售商品、订单需求另各增一条隐藏详情路由，写法与现有 `project-detail` / `task-detail` / `follow-detail` 相同。线索任务详情页签顺序：既有信息之后接销售商品、订单需求、跟进列表。

脚本放在 `script/sql/update/`：

- `update_odm_sales_order_ddl.sql`：四张业务表、跟进加 `wf_*` 与引用列、字典 `odm_unit`
- `update_odm_sales_order_menu.sql`：菜单与按钮权限
- `update_odm_follow_workflow.sql`：流程定义种子（若设计器导出可进仓库）、未终态跟进补实例与状态回填

前后端目录沿用现有约定：`ruoyi-modules/ruoyi-odm` 增加 Product / Demand 及跟进工作流监听；`plus-ui-6.X-Vue/src/views/odm/`、`src/api/odm/` 增加对应页面与 API。审计继续走 `@Log` + `sys_oper_log` 的 biz 追溯结构（V1.2 §12），销售商品复制版本、订单需求保存快照、跟进启动/办结都要能从操作日志追到业务主键。

---

## 6. 分期与验收

第一步：建表、字典、菜单；销售商品（明细、构成价、阶梯校验、复制版本、任务页签）；订单需求（档价匹配、快照、低于起订量拒绝、任务页签）；报价跟进与类型 4 跟进分别加上引用字段和展示。

第二步：发布 `odm_task_follow` 流程定义；创建跟进时启动实例；监听回写 `wf_*` 与 `exec_status`、`complete_date`、`accept_time`；跟进详情接入办理组件；待办两项改查 `flow_task`；执行历史数据补实例脚本。

验收时至少覆盖：同一任务只能有一个有效销售商品版本；引用后修改必须出新版本；档位不连续或第一档不等于起订量时保存失败；订单数量低于起订量被拒绝；改档价后已保存订单行金额不变；报价完成与评审完成都不会改任务确认价和客户确认；提交验收与验收通过的两个时间分别落在 `complete_date`、`accept_time`；驳回后跟进回到执行中且执行人再有待办；取消后无活动任务；暂停中的项目不能新开跟进；历史未结跟进补实例后待办与投影一致。
