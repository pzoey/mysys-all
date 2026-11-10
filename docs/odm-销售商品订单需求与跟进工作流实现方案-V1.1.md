# ODM 销售商品、订单需求与跟进工作流实现方案 V1.1

> 版本：V1.1｜日期：2026-11-10（Asia/Shanghai）
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue`）
> 相对 V1.0：不改三个对象的职责，不改硬编码与 Warm-Flow 技术路线；补齐阶梯区间、有效版本并发、办理人与状态回写、订单版本快照、历史迁移幂等五处缺口，使方案可直接按本文开发。
> 相对 V1.2：V1.2 已确定的矩阵、特权提前、暂停只读、客户确认、阶段不自动推进、确认价单独写入、跟进完成不等于客户确认，全部继续有效。
> 运行库：当前开发环境为 MySQL 8.0.32（`application-dev.yml` / `application-prod.yml` 均为 `com.mysql.cj.jdbc.Driver`，库名 `ry-vue`）。索引与锁按 MySQL 8.0 能力写，不使用 PostgreSQL 式部分唯一索引。
> 标记：【业务事实】现码或已拍板；【设计决策】本期选定做法；【待确认】仍无法从现码或既有方案判定、开发时不得自行发明。

---

## 0. 结论

本期在【ODM项目管理】下新增两个独立结果单据：**销售商品**、**订单需求**，都挂在线索任务上。销售商品用一层商品明细构成单件构成价，并同期维护起订量阶梯价；订单需求是下单结果台账，行金额按订单数量命中的档单价计算，保存后以行内快照为准。

**线索任务跟进**仍是过程单据，物理表 `odm_task_follow` 保留，业务字段不迁入流程变量。执行与验收由一条 Warm-Flow 实例按 1:1 挂在跟进上（`business_id` 为跟进主键字符串，`flow_code` 固定 `odm_task_follow`）。`exec_status` 是监听回写的投影，办理入口走 ODM 封装后的引擎调用，禁止业务接口与引擎各写一套状态。

办理人沿用现有跟进字段，不新增角色：执行节点为 `mainUserId`（主要执行人，创建时默认 `task.ownerUserId`，并写入干系人 `executor`）；验收节点为 `acceptUserId`（创建时默认 `task.acceptUserId`，为空则当前登录人，并写入干系人 `acceptor`）。这与 `OdmTaskFollowServiceImpl.createInternal` 现逻辑一致。

开发分两步：第一步只落销售商品、订单需求及任务详情页签、引用字段；第二步再切跟进状态机、待办与历史迁移。第一步不得启动流程、不得改 `exec_status` 写入路径。

---

## 0.1 相对 V1.0 修改了什么

1. 阶梯价由「左右均闭、连续不重叠」改为左闭右开 `[qty_from, qty_to)`，最后一档 `qty_to` 为空表示 `[qty_from, +∞)`；数量与档位统一 `decimal(18,2)`，与现有 `pre_order_qty`、`order_qty` 精度一致；补了边界用例。
2. 同一任务一个有效版本：在服务校验和事务之外，增加 MySQL 生成列唯一索引，复制/切换时对 `odm_task` 行加 `SELECT … FOR UPDATE`；被引用版本禁止删除；复制失败必须回滚，旧版本保持有效。
3. 写清办理人来源、驳回后如何回到原执行人、中途改人如何转办；说明全局监听会把第一个中间节点当成申请人节点并写成 `instance.createBy`，ODM 用任务创建后的 `updateAssignee` 校准，不改 `WorkflowGlobalListener`。状态只由监听回写。提交验收、验收、取消走 ODM 接口再调引擎，以便沿用现有 `assertNotFrozen`。
4. 订单行必须钉住具体 `product_id + product_version_no`；改数量时按该历史版本重新匹配档价并重写快照；销售商品出新版本不影响已保存订单行；增加币种一致性规则。
5. 给出可重复执行的迁移步骤、节点对应关系、幂等判断、中断恢复和迁移期间监听不得覆盖业务时间字段的约定。
6. 在 `WorkflowService`（`ruoyi-api`）上为跟进补充已有引擎能力的门面方法，避免 `ruoyi-odm` 直接依赖 `ruoyi-workflow`（现 `ruoyi-odm/pom.xml` 只依赖 `ruoyi-api` 与 common 包）。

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
  flow_instance }o--|| odm_task_follow : "business_id=followId"
```

【设计决策】销售商品与订单需求是结果单据，跟进是过程单据。报价跟进（`follow_type=2`）引用该任务当前有效的销售商品版本；订单需求评审跟进（`follow_type=4`）引用一张订单需求。跟进验收通过后，不自动改任务阶段、不自动点亮客户确认、不自动写入 `confirm_price`；确认价仍走显式「写入确认价」。

对象名称与跟进类型「订单需求评审」字面相近，职责分开：前者是下单结果台账，后者是评审过程。

---

## 2. 销售商品

### 2.1 单据口径

【设计决策】销售商品挂在线索任务上，表示该任务对外销售的构成与售价。任务下同一时间只有一个有效版本。被报价跟进或订单需求引用之后，再改明细或阶梯，须复制生成新版本并把新版本设为有效，旧版本保留供已引用单据对照。翻单任务从源任务有效版本复制后再改。

构成价按「1 个销售单位」计算：明细用量是组成该单位的用量，不是订单数量；行小计 = 用量 × 单价；头表构成价 = 各行小计之和，一律服务端重算，前端只展示。损耗、目标毛利率仍作为报价跟进上的过程参数人工维护，不由构成价自动倒算档价。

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
| is_effective | char(1) | 1 有效 / 0 历史 |
| moq | decimal(18,2) not null | 起订量，必须等于第一档 `qty_from` |
| compose_price | decimal(18,4) | 构成价，服务端汇总 |
| currency | varchar(16) | 默认带出线索任务 `currency`，任务为空则带出项目 `currency`，可改 |
| source_product_id | bigint | 复制来源 |
| effective_task_id | bigint 生成列 | 见 §2.4，不要由应用直接写入 |
| remark | varchar(500) | |
| 审计列 | | 与现表一致：status / del_flag / create_* / update_* |

`odm_sales_product_line`（商品明细，一层）：

| 列 | 类型 | 说明 |
|----|------|------|
| line_id | bigint PK | |
| product_id | bigint not null | |
| line_no | int | 项次，服务端按保存顺序编号 |
| item_name | varchar(200) not null | 明细名称 |
| base_item_id | bigint | 可选，→ `base_item` |
| quantity | decimal(18,6) not null | 用量（每 1 个销售单位，允许小数） |
| unit | varchar(32) not null | 字典 `odm_unit` |
| unit_price | decimal(18,4) not null | 单价 |
| line_amount | decimal(18,4) not null | 小计 = 用量 × 单价，服务端写 |

`odm_sales_product_tier`（起订量阶梯价）：

| 列 | 类型 | 说明 |
|----|------|------|
| tier_id | bigint PK | |
| product_id | bigint not null | |
| qty_from | decimal(18,2) not null | 档下限，含 |
| qty_to | decimal(18,2) | 档上限，不含；空表示该档及以上 |
| unit_price | decimal(18,4) not null | 该档销售单价 |

索引：`idx_odm_sales_product_task (task_id)`、`idx_odm_sales_product_project (project_id)`、`uk_odm_sales_product_effective_task (effective_task_id)`。明细、档价以 `product_id` 建普通索引。

### 2.3 阶梯价格规则

【设计决策】订单数量、起订量、档位边界一律使用 `decimal(18,2)`，允许小数（例如 1.50）。比较与校验在服务端用 `BigDecimal.compareTo`，不要转成 `double`。

档位采用左闭右开：第 i 档覆盖 `[qty_from_i, qty_to_i)`；最后一档 `qty_to` 必须为空，表示 `[qty_from, +∞)`；前面各档 `qty_to` 不得为空。校验在保存头、档价时一次做完：

1. 至少一档。
2. 按 `qty_from` 升序排列后，第一档 `qty_from` 必须等于头表 `moq`，且 `moq > 0`。
3. 相邻两档满足 `qty_from_{i+1}.compareTo(qty_to_i) == 0`，既连续又不能重叠，也不会留空隙。
4. 每档 `qty_from` 小于 `qty_to`（最后一档除外）；`unit_price` 不得为负。
5. 至多也必须恰好一档 `qty_to` 为空，且是排序后的最后一档。

命中规则：给定订单数量 `qty`，唯一命中满足 `qty_from <= qty` 且（`qty_to` 为空或 `qty < qty_to`）的那一档。`qty < moq` 不得命中任何档，调用方拒绝保存并提示低于起订量。按上述连续规则，命中档要么没有、要么恰好一档；若出现多档或零档（且 `qty >= moq`），视为数据错误，拒绝保存。

修改 `moq` 时必须同时改第一档 `qty_from`（或由服务端按新 `moq` 重写第一档下限并重跑校验），二者不允许长期不一致。

**边界用例**（`moq=100`，三档 `[100, 500)` / `[500, 1000)` / `[1000, +∞)`，单价分别为 10 / 9 / 8）：

| 数量 | 期望 |
|------|------|
| 99.99 | 拒绝，低于起订量 |
| 100.00 | 第一档，单价 10 |
| 499.99 | 第一档，单价 10 |
| 500.00 | 第二档，单价 9 |
| 999.99 | 第二档，单价 9 |
| 1000.00 | 第三档，单价 8 |
| 10000.00 | 第三档，单价 8 |

非法档位至少覆盖：第一档 `qty_from ≠ moq`；`[100, 500)` 与 `[501, 1000)` 留空隙；`[100, 500)` 与 `[499, 1000)` 重叠；中间档 `qty_to` 为空；最后一档仍填了 `qty_to` 且没有「及以上」档。以上均应保存失败。

### 2.4 有效版本的并发与引用保护

【业务事实】当前 ODM 表只有普通唯一键（如 `uk_odm_project_code`），代码里未见 `SELECT … FOR UPDATE`。MySQL 8.0 的普通唯一键不能表达「`is_effective=1` 时 `task_id` 唯一」，因为历史版本的 `is_effective=0` 会冲突。MySQL 8.0.13 起的函数索引也不能按部分条件唯一，这里不用。

【设计决策】增加存储生成列，利用「唯一索引允许多个 NULL」保证最多一个有效版本：

```sql
effective_task_id bigint
  GENERATED ALWAYS AS (IF(is_effective = '1' AND del_flag = '0', task_id, NULL)) STORED,
UNIQUE KEY uk_odm_sales_product_effective_task (effective_task_id)
```

复制或切换有效版本必须在同一事务内完成，方法加 `@Transactional(rollbackFor = Exception.class)`，步骤如下：

1. `SELECT * FROM odm_task WHERE task_id = ? FOR UPDATE`（可用 MyBatis-Plus `last("FOR UPDATE")`），锁住任务行，避免两个请求同时复制。
2. 查询当前有效版本（若应存在却不存在则失败）。
3. 插入新行：`version_no = 旧版+1`，`is_effective='1'`，并复制明细与档价。
4. 将旧版 `is_effective` 更新为 `'0'`（生成列随即变为 NULL，不再占用唯一键）。
5. 任一步失败则整单回滚；旧行保持 `is_effective='1'`，不得先清旧有效再插新行（避免中途失败导致任务暂时没有有效版本，也避免并发插入两个有效行）。

唯一键冲突（并发下第二笔插入）转换为明确的业务异常：「该任务已有有效销售商品版本，请刷新后重试」，事务回滚。未引用前可以直接修改当前有效版本的明细和档价，仍在同一任务行锁下保存。

引用保护：存在 `odm_order_demand_line.product_id` 指向该版本，或 `odm_task_follow.sales_product_id` 指向该版本时，禁止物理删除和逻辑删除。未引用且非有效版本允许删除；有效版本在任务下是唯一现行本，删除前须先有新的有效版本或确认任务下不再需要销售商品。【设计决策】本期不提供「只删有效版本、留下任务无有效商品」的入口，避免下单时无版本可引。

### 2.5 接口与界面

菜单挂在【ODM项目管理】下，位于「线索任务跟进」之后、「我的待办」之前：销售商品 `order_num=6`，路径 `odm/sales-product`，权限前缀 `odm:salesProduct:*`。线索任务详情增加「销售商品」页签，列出该任务各版本，有效版本置顶。头详情内用 Tab 维护明细和阶梯，交互与现有干系人 / 附件子表相同：先有头，再在页签里增删改子行；保存头时一并提交明细和档价并重算构成价、校验档位。

被引用后的有效版本：头、明细、档价只读，提供「复制为新版本」；新版本保存成功后成为有效版本，旧行 `is_effective=0`。未引用前可以直接改当前有效版本。

主要接口（均在 `ruoyi-odm`）：

- `GET /odm/salesProduct/list`、`GET /odm/salesProduct/{id}`、`POST /odm/salesProduct`、`PUT /odm/salesProduct`、`DELETE /odm/salesProduct/{ids}`
- `GET /odm/salesProduct/byTask/{taskId}`：任务下全部版本，含有效标记
- `POST /odm/salesProduct/{id}/copy`：复制为新版本（翻单或引用后改价走这条）
- 明细、档价随头保存提交；单独维护时用 `/odm/salesProduct/{id}/line`、`/odm/salesProduct/{id}/tier` 的增删改，服务端仍重算并重校验档位

权限按钮：`odm:salesProduct:list|query|add|edit|remove|copy`。

---

## 3. 订单需求

### 3.1 单据口径

【设计决策】订单需求是线索任务的下单结果单据，PO 号、下单日期、要求交期、订单数量与金额以本单为台账。类型 4 跟进通过 `order_demand_id` 引用其中一张；跟进详情展示所挂订单需求，不再从跟进表单写入 `order_po_num` / `order_qty` / `order_date` / `request_delivery_date`。这四列保留在 `odm_task_follow` 上供历史行展示。

同一线索任务允许有多张订单需求（分批下单）；一张类型 4 跟进只引用其中一张。表结构按多行，便于同一单写多个数量行；本期常见情况是一行，指向该任务的某一个销售商品版本。不要在本期扩展成独立商品目录或跨任务选品。

### 3.2 版本钉死、改数量与币种

新建或新增行时：必须显式写入 `product_id` 与 `product_version_no`。默认带出该任务当前有效版本，但落库后只认行上这两个字段，不再隐式改指向「当前有效」。若调用方只传了 `product_id` 未传版本号，服务端按保存时刻的有效版本补上并返回；一旦行已存在，编辑不得改 `product_id` / `product_version_no`（要换版本则删行重建）。

改 `order_qty` 时：用行上钉住的版本加载该版本档价（即使该版本已不是有效版本），按 §2.3 重新命中，重写 `tier_qty_from` / `tier_qty_to` / `tier_unit_price` / `line_amount`，再汇总头表 `total_qty`、`total_amount`。低于该版本 `moq` 拒绝保存。销售商品之后再发布新版本、改档价或改构成价，都不得回写已保存订单行。

币种：头表 `currency` 新建时默认与所引销售商品版本的 `currency` 相同。保存时每一行引用版本的 `currency` 必须与订单头 `currency` 相同，否则拒绝。本期不提供自动汇率折算。若要改订单币种，须所引版本币种一致，或先换引用版本再改。

已保存行的数量、档位上下限、档单价、行金额构成历史追溯，列表和详情直接展示行内快照，不需要再查当时的销售商品才能看出下单金额。

### 3.3 表结构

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
| currency | varchar(16) | 见 §3.2 |
| remark | varchar(500) | |
| 审计列 | | 同现表 |

`odm_order_demand_line`（行）：

| 列 | 类型 | 说明 |
|----|------|------|
| line_id | bigint PK | |
| demand_id | bigint not null | |
| line_no | int | |
| product_id | bigint not null | 引用的销售商品（具体版本行） |
| product_version_no | int not null | 写入时版本快照，之后不再随有效版本变化 |
| order_qty | decimal(18,2) not null | 本行订单数量 |
| unit | varchar(32) | 销售单位，带出 |
| tier_qty_from | decimal(18,2) not null | 命中档快照 |
| tier_qty_to | decimal(18,2) | 快照，空表示及以上 |
| tier_unit_price | decimal(18,4) not null | 命中档单价快照 |
| line_amount | decimal(18,4) not null | 数量 × 档单价，服务端写 |

索引：`idx_odm_order_demand_task (task_id)`、`idx_odm_order_demand_line_product (product_id, product_version_no)`。

### 3.4 接口与界面

菜单 `order_num=7`，路径 `odm/order-demand`，权限前缀 `odm:orderDemand:*`。线索任务详情增加「订单需求」页签。头详情内 Tab 维护行项目，保存时服务端按钉住版本匹配档价、写快照、汇总头金额，并做币种校验。

主要接口：

- `GET /odm/orderDemand/list`、`GET /odm/orderDemand/{id}`、`POST /odm/orderDemand`、`PUT /odm/orderDemand`、`DELETE /odm/orderDemand/{ids}`
- `GET /odm/orderDemand/byTask/{taskId}`
- `GET /odm/orderDemand/matchPrice?productId=&versionNo=&qty=`：按指定版本（默认当前有效版本）预览命中档与行金额，供录单时展示

权限按钮：`odm:orderDemand:list|query|add|edit|remove`。

报价跟进引用有效销售商品后，若填写了 `pre_order_qty`，详情按该数量匹配档单价，供报价人对照后写入 `final_price`。`final_price` 仍是跟进过程字段，不由销售商品自动回写。

**验收用例**：有效版本单价已变，旧订单行金额不变；把旧订单数量从 499.99 改到 500.00，按旧版本档价重算到下一档；把数量改到低于该版本 `moq`，保存失败；订单头币种与引用版本币种不一致，保存失败。

---

## 4. 跟进状态改由工作流承载

本章在第二阶段实施。第一阶段只给跟进增加 `sales_product_id`、`order_demand_id` 及展示，不增加 `wf_*` 写入、不启动实例。

### 4.1 职责划分

【设计决策】`odm_task_follow` 继续保存跟进编号、类型、执行人、说明、计划与实际时间、报价与打样等差异字段，以及引用字段。过程流转交给一条 Warm-Flow 实例：`business_id = String.valueOf(followId)`（与请假样板相同，不用 MetaBiz 的 `apiCode:id`），`flow_code = odm_task_follow`。四种跟进类型共用这一条流程定义，节点相同。

跟进行新增列：

| 列 | 说明 |
|----|------|
| wf_instance_id | 当前实例 ID；无实例时为空 |
| wf_flow_code | 启动时写入 `odm_task_follow` |
| wf_status | 与引擎实例状态对齐，取值见 `BusinessStatusEnum`：draft / waiting / finish / back / cancel / invalid / termination |
| sales_product_id | 报价跟进引用 |
| order_demand_id | 类型 4 跟进引用 |

`exec_status` 保留，由流程监听按 §4.4 投影写入。`complete_date`、`accept_time`、`accept_result`、`reject_note`、`actual_start_date` 仍按 V1.2 §7.1 写在跟进行上，不以历史任务时间替代。

创建跟进时，`OdmFollowMatrix.assertCreatable`、特权提前（`advanceCreate` / `odm:follow:advance`）、项目或任务暂停/终止禁开（`createInternal` 现有判断）全部保持，校验通过并插入跟进行之后，在同一事务内调用 `WorkflowService.startWorkFlow`。启动失败则整单回滚，避免出现没有实例的新跟进。调用约定：

- `StartProcessDTO.businessId` = 跟进主键字符串
- `flowCode` = `odm_task_follow`
- `handler` = `mainUserId` 字符串（`StartProcessDTO` 已有该字段，用于覆盖当前节点办理人）
- `variables` 放入 `executor`（`mainUserId`）、`acceptor`（`acceptUserId`），以及 `pass:odmFollowAccept` = `acceptUserId` 字符串，供流入验收节点时 `WorkflowGlobalListener.processTaskPermission` 使用
- `bizExt.businessTitle` / `businessCode` 用跟进标题和编号，供流程待办列表展示
- 使用 `startWorkFlow`，不要用 `startCompleteTask`，避免首个执行节点被直接办结
- 启动返回的首任务再调用 `WorkflowService.updateAssignee`，把办理人校准为 `mainUserId`（原因见 §4.3）

客户确认、任务改阶段、写入确认价仍是任务侧显式接口。流程结束事件不得触发这些写入。

### 4.2 流程定义

节点编码固定，开发与迁移都按此写，不要改名：

```text
开始 → 中间节点 odmFollowExecute（执行）→ 中间节点 odmFollowAccept（验收）→ 结束
```

`form_path` 使用已有隐藏路由 `/odm/follow-detail/:followId`（菜单在 `update_odm_project_phase2_menu.sql`，`component=odm/follow/detail`）。流程待办跳转时 `id` 传 `followId`（即 `businessId`），并带 `instanceId`、`taskId`、`type`。

【业务事实】`FlwCommonServiceImpl.applyNodeCode` 把定义中第一个中间节点视为申请人节点。`WorkflowGlobalListener.assignment` 会把该节点办理人改写成 `instance.getCreateBy()`；退回到该节点时，`FlwTaskServiceImpl.backProcess` 会把实例状态置为 `back`。跟进的执行人并不是开单人（开单人是 `initiatorUserId`，默认当前登录人），因此不能依赖「申请节点 = 执行人」。本期不修改 `WorkflowGlobalListener`，以免影响请假和 MetaBiz。

【设计决策】执行节点就是这条流程的第一个中间节点。创建后立刻用 `updateAssignee` 把执行待办改到 `mainUserId`；验收驳回后在 `ProcessTaskEvent` 里再次校准。验收节点不是申请节点，发布定义时平台要求非申请中间节点必须配置 `permission_flag`（见 `FlwDefinitionServiceImpl.requiresAssignee`）。办理人的权威来源仍是跟进字段：流入验收时带上 `pass:odmFollowAccept`，并在任务创建事件里 `updateAssignee` 到 `acceptUserId`。定义上的 `permission_flag` 只满足发布校验，真正待办以校准后的为准。填写方式见 §8。

驳回使用已有 `POST /workflow/task/backProcess`，目标节点 `odmFollowExecute`。因目标是申请节点，实例 `flow_status` / 跟进 `wf_status` 为 `back`；`exec_status` 投影为 `2`。列表、逾期、ODM 待办一律看 `exec_status`，不要把 `wf_status=back` 当成业务关闭。

### 4.3 办理人、改人与待办

【业务事实】`createInternal` 默认值：`initiatorUserId` 默认当前登录人，`ownerUserId` 默认 `task.ownerUserId`，`acceptUserId` 默认 `task.acceptUserId` 否则当前登录人，`mainUserId` 默认 `task.ownerUserId`；并分别写入干系人 `initiator` / `owner` / `executor` / `acceptor`。现有待办：`exec_status` 为 1 或 2 时，`mainUserId` 或跟进协同人进入「待我执行」；`exec_status` 为 3 或 4 时，仅 `acceptUserId` 进入「待我验收」。项目或任务暂停/终止时这两类不进入待办。

【设计决策】执行节点办理人 = `mainUserId`；验收节点办理人 = `acceptUserId`。不新增业务角色。协同人不写入流程待办，但 ODM「我的待办」里「待我执行」在第二阶段仍包含跟进协同人（与现码一致），查询时为：流程当前任务办理人是我，或我是该跟进协同人且 `exec_status` 为 1 或 2。「待我验收」仍仅验收人。「线索任务待推进」「我发起」「我协同」「已逾期」规则不变，逾期算法仍用 V1.2 §8。

中途改执行人或验收人：不得只改 `updateByBo`（现实现不维护干系人，也不改流程待办）。第二阶段提供专门接口（例如 `PUT /odm/follow/{followId}/assignee`），在同一事务内更新跟进行、`upsertParty`，若当前实例仍在对应节点，再调用 `WorkflowService.updateAssignee`。改执行人只影响执行节点当前待办或后续再次进入执行节点；改验收人同理。已办结任务不回改历史办理人。

验收驳回后，引擎在执行节点生成新待办；监听按 `mainUserId` 校准，原执行人重新看到待办。不要依赖「退回申请人 = createBy」。

`ruoyi-odm` 不能直接注入 `IFlwTaskService` / `IFlwInstanceService`。在 `org.dromara.workflow.api.WorkflowService` 增加门面方法，实现放在已有 `WorkflowServiceImpl`：

- `cancelProcessApply(String businessId, String message)`，内部走现有 `IFlwInstanceService.cancelProcessApply`
- `updateAssignee(Collection<Long> taskIds, String userId)`，内部走现有 `IFlwTaskService.updateAssignee`
- `listCurrentTasks(String businessId)`，按 `getInstanceIdByBusinessId` + `IFlwTaskService.selectByInstId` 返回当前待办任务（含 `taskId`、`nodeCode`）
- `backProcess(Long taskId, String nodeCode, String message)`，内部走现有 `IFlwTaskService.backProcess`

参数用 `ruoyi-api` 中的 DTO，不要让 odm 引用 workflow 模块的 `Bo`。`completeTask`、`startWorkFlow`、`getInstanceIdByBusinessId`、`deleteInstance`、`setVariable` 已存在，直接用。

### 4.4 状态投影与单一写入路径

`exec_status` 与引擎的对应关系：

```text
创建并 startWorkFlow
  → 当前节点 odmFollowExecute，exec_status=1，wf_status=waiting
「开始执行」（仅 ODM：changeExecStatus 1→2，写 actual_start_date；不办结流程任务）
  → 仍在执行节点，exec_status=2
「提交验收」（ODM 校验后 completeTask 执行节点，变量带 pass:odmFollowAccept）
  → 当前节点 odmFollowAccept，exec_status=3，刷新 complete_date，清空 accept_result / accept_time
「开始审」（仅 ODM：changeExecStatus 3→4）
  → 仍在验收节点，exec_status=4
「验收通过」（ODM 校验后 completeTask 验收节点）
  → 流程结束，exec_status=5，wf_status=finish，accept_result=1，accept_time=通过时刻
「验收驳回」（ODM 校验后 backProcess 到 odmFollowExecute）
  → exec_status=2，wf_status=back，accept_result=2，accept_time 置空，可再次提交验收
未终态「取消」（ODM 校验后 cancelProcessApply）
  → exec_status=6，wf_status=cancel
作废 / 终止（管理员走平台 invalid / termination）
  → exec_status=6，wf_status 与引擎一致
管理员删实例（deleteInstance / ProcessDeleteEvent）
  → 只把 wf_status 置 draft，清空 wf_instance_id、wf_flow_code；不删跟进行、干系人、附件、引用单据，也不改 exec_status 与时间字段；需要时可再次 startWorkFlow
```

【设计决策】`submitAccept`、`accept`、`cancel` 三个已有接口保留为唯一业务入口：先 `assertNotFrozen`（项目或任务 `manage_status` 为暂停 `3` 或终止 `5` 时只读，现码已实现），再调引擎，**方法本身不写 `exec_status`**。投影、时间和 `wf_*` 只在监听里写，避免两套状态机。跟进详情可以继续挂 `approvalButton` / `submitVerify` / `approvalRecord` / 流程图做展示与意见录入，但提交动作必须打到上述 ODM 接口，不能让前端直接打 `/workflow/task/completeTask`，否则会绕过暂停校验。

`changeExecStatus` 仍只承担 1→2 与 3→4，这是现码已有、且不对应引擎办理的动作。

监听放在 `ruoyi-odm`，例如 `OdmFollowProcessListener`，用 `@EventListener(condition = "#processEvent.flowCode=='odm_task_follow'")`（以及 Task / Delete 事件的同样条件）识别，不要按 `businessId` 猜测。与请假 `TestLeaveServiceImpl.processHandler`、MetaBiz `MetaWorkflowProcessListener` 同一事件来源（`WorkflowGlobalListener.finish` → `FlowProcessEventHandler`）。注意：请假在 `ProcessDeleteEvent` 里会删除请假行；跟进监听严禁仿照删除业务行，只清 `wf_*`，与 MetaBiz「删实例不删业务行」一致。

监听幂等与防覆盖：

1. 若变量中 `odmMigrate=true`（历史补实例时由迁移程序写入），只回写 `wf_instance_id`、`wf_flow_code`、`wf_status`，不改 `exec_status`、`complete_date`、`accept_time`、`accept_result`、`actual_start_date`、`reject_note`。
2. 非迁移事件：按 §4.4 计算目标投影；若库中 `exec_status`、`wf_status`、`wf_instance_id` 已与目标一致，跳过业务字段更新。`complete_date` 仅在本次事件是从执行节点办理进入验收时刷新；`accept_time` 仅在首次进入已完成（当前还不是 5）时写入，重复事件不改已有验收时间。
3. `ProcessTaskEvent` 在任务创建后按节点调用 `updateAssignee`。目标人已是当前办理人则不再调。
4. 监听必须能处理跟进行已删除或 `followId` 无法解析的情况（直接返回），避免影响其他流程。

### 4.5 待办查询

第二阶段 `OdmTodoServiceImpl` 中「待我执行 / 待我验收」改为结合 `exec_status` 与 `WorkflowService.listCurrentTasks`：以投影状态为准过滤类型，以当前流程任务办理人（加执行侧协同人）为准过滤「待我」。不要另开一套只查 `flow_task`、不顾 `exec_status` 的列表，以免「开始执行」尚未办结任务时口径漂移。平台「待办 / 已办」菜单仍可显示同一实例，这是平台能力，ODM 待办保持原入口。

---

## 5. 菜单、权限、脚本与门面

可见菜单顺序：国家、客户、品牌、项目、线索任务、线索任务跟进、**销售商品**、**订单需求**、我的待办。销售商品、订单需求另各增一条隐藏详情路由，写法与现有 `project-detail` / `task-detail` / `follow-detail` 相同。线索任务详情页签在既有信息之后接销售商品、订单需求、跟进列表。

脚本放在 `script/sql/update/`：

- `update_odm_sales_order_ddl.sql`：四张业务表、生成列唯一索引、跟进加引用列（第一阶段）及 `wf_*`（可同脚本一次加列，第一阶段不写这些列）
- `update_odm_sales_order_menu.sql`：菜单与按钮权限
- `update_odm_follow_workflow.sql`：流程定义发布所需种子（建议用设计器导出 JSON 入库，节点编码必须是 `odmFollowExecute` / `odmFollowAccept`）

前后端目录沿用现有约定。审计继续走 `@Log` + `sys_oper_log` 的 biz 追溯结构（V1.2 §12），销售商品复制版本、订单需求保存快照、跟进启动/办结都要能从操作日志追到业务主键。

---

## 6. 分期、开发边界与验收

**第一阶段（只做结果单据）**

建表、字典、菜单；销售商品（明细、构成价、左闭右开档位校验、生成列唯一约束、任务行锁复制、引用后禁止删除、任务页签）；订单需求（钉住版本、改数量按原版本重算、低于起订量拒绝、币种一致、任务页签）；报价跟进与类型 4 跟进加上引用字段和展示。跟进办理仍走现有 `changeExecStatus` / `submitAccept` / `accept` / `cancel`，不启动 Warm-Flow。

验收至少包括：§2.3 边界表与非法档位；同一任务并发两次复制，只能成功一个有效版本，失败方回滚且旧版本仍有效；被订单引用的版本删除失败；出新版本后旧订单金额不变，改旧单数量按旧档价重算；币种不一致拒绝；报价完成与评审完成都不会改任务确认价和客户确认。

**第二阶段（跟进切流程）**

发布 `odm_task_follow` 定义；扩展 `WorkflowService` 门面；创建跟进时启动实例并校准执行人；实现 `OdmFollowProcessListener`；把 `submitAccept` / `accept` / `cancel` 改为先校验再调引擎、自身不写状态；跟进详情办理走 ODM 接口；改人接口；待办两项按 §4.5 调整；按 §7 执行迁移。

验收至少包括：新建跟进后执行待办在 `mainUserId` 名下，不在开单人名下（二者不同时必须覆盖）；开始执行只改投影和时间、流程仍停在执行节点；提交验收后验收人看到待办，`complete_date` 有值、`accept_time` 仍空；驳回后原执行人再有待办，`exec_status=2`，`wf_status=back`；再次提交验收刷新 `complete_date`；通过后 `accept_time` 有值且确认价、客户确认、任务阶段均未变；暂停中的项目不能新开跟进，也不能提交验收或验收；取消后无活动任务且 `exec_status=6`；删实例不删跟进行；重复投递同一办结事件不覆盖已有 `accept_time`；改执行人后待办转移。

---

## 7. 历史数据迁移与幂等性

【设计决策】迁移用可重复执行的应用层任务（管理接口或一次性 Command），不要只靠手工插 `flow_instance`。时间字段、计划日期、实际开始、完成、验收结果一律保留原值，迁移不得改写。

先把已完成（`exec_status=5`）、已取消（`exec_status=6`）的跟进回填 `wf_status` 为 `finish` / `cancel`，`wf_flow_code=odm_task_follow`，`wf_instance_id` 留空，不建实例、不建活动任务。

未终态跟进按当前 `exec_status` 补实例：

| exec_status | 动作 |
|-------------|------|
| 1 待执行 | `startWorkFlow`，校准办理人为 `mainUserId`，停在 `odmFollowExecute` |
| 2 执行中 | 同上，停在执行节点（`actual_start_date` 保持原值） |
| 3 待验收、4 验收中 | 先 `startWorkFlow`，再对执行节点 `completeTask`（`variables.ignore=true`，`odmMigrate=true`，`pass:odmFollowAccept=acceptUserId`），停在 `odmFollowAccept`，校准办理人为 `acceptUserId` |

执行人、验收人从跟进行原字段恢复，不按开单人推断。

幂等：对每一条跟进，先查 `wf_instance_id`，若空再查 `WorkflowService.getInstanceIdByBusinessId(followId)`。已有实例则本轮不再 `startWorkFlow`，只做核对（当前节点是否与 `exec_status` 相符、办理人是否为 `mainUserId` / `acceptUserId`、`wf_*` 是否已填）。不一致写入迁移报告，不自动再开第二个实例。`business_id` 唯一对应跟进主键，重复执行不会叠出两条业务行。

中断恢复：任务按 `follow_id` 逐条提交事务；已成功的行因幂等被跳过；失败行记录 `follow_id`、阶段、异常后继续后续行，修数后整批再跑即可。建议增加迁移日志表 `odm_follow_wf_migrate_log`（`follow_id` 唯一、`instance_id`、`from_exec_status`、`target_node`、`run_status`、`error_msg`、`update_time`），便于核对。

迁移启动与办结必须带 `odmMigrate=true`，避免监听把历史 `complete_date` / `accept_time` 覆盖成迁移当日。迁移期间应暂停普通用户对未迁完跟进的办理（或在业务入口判断：未终态且无实例时拒绝办理并提示等待迁移）。全部未终态跟进迁完且核对通过后，再切换第二阶段办理入口。

---

## 8. 待确认事项

开发不得在下列事项上自行发明；确认前可用括号中的暂定做法继续设计，但发布流程定义或写死 permission 表达式前必须得到确认。

1. **验收节点 `permission_flag` 在设计器中的填写方式。** 平台发布时非申请中间节点不能为空，现码未见「把流程变量名直接填进 permission_flag」的现成样例。暂定：发布时先按设计器支持的方式占位，真正办理人一律在任务创建后用 `updateAssignee` 校准到 `acceptUserId`。若设计器支持变量或表达式，再改成与 `acceptor` 变量绑定，校准逻辑仍保留作兜底。
2. **流程定义种子以何种形式入库。** 现库流程多在设计器维护；暂定由开发在设计器按本文节点编码画好并导出 JSON，放入 `update_odm_follow_workflow.sql` 或仓库固定路径，不手写 `flow_node` 行。
3. **协同人是否需要出现在平台工作流待办，而不只是 ODM「我的待办」。** 现码只把协同人算进 ODM 待办执行侧。暂定不写入 `flow_user`，避免与校准后的单一执行人冲突。

除此以外，五个审查问题均已在上文给出设计决策，不再列为待确认。
