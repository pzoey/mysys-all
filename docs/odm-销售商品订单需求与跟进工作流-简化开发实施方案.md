# ODM 销售商品、订单需求与跟进工作流 简化开发实施方案

> 版本：V1.2（简化）｜日期：2026-11-10（Asia/Shanghai）
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue` + 现有 Warm-Flow / `WorkflowService`）
> 定位：在 V1.1 业务模型上收口，直接指导本期开发。V1.1 仍作规则附录（档位边界、监听与迁移细节需要时查阅），本期以本文为准。
> 约束：项目管理方案 V1.2 中的矩阵、特权提前、暂停只读、客户确认、阶段不自动推进、确认价单独写入，继续有效。运行库 MySQL 8.0.32。

---

## 0. 结论

本期只交付三件事：线索任务下的**销售商品**（一层构成、构成价、MOQ、阶梯售价），线索任务下的**订单需求**（PO、数量、金额、交期），以及跟进的执行/验收改走现有 Warm-Flow。不建商品中心，不改工作流内核，不新增流程管理模块。

取舍原则：和数据一致性、历史订单金额、事务回滚、暂停禁办直接相关的规则留下；为扩展、对账、预览、专用改人、迁移台账准备的接口和表拿掉。生成列唯一索引、复制时锁任务行、订单行钉住版本、办理后用 `updateAssignee` 校准执行人——这些看起来像技术细节，其实是避免脏数据和待办跑到开单人身上的最少做法，予以保留。

开发按一个交付做完，顺序上先合单据和引用字段，再切跟进流程并补迁未结数据。不要并行改跟进状态写入路径。

---

## 1. 逐项取舍

### 必须保留

- 三个对象职责：销售商品是构成与售价，订单需求是下单台账，跟进是过程单据，业务字段留在 `odm_task_follow`。
- 销售商品：头 + 一层明细 + 阶梯价；构成价服务端汇总；字典 `odm_unit`；可空引用 `base_item`。
- 阶梯规则：数量与档位 `decimal(18,2)`，左闭右开 `[qty_from, qty_to)`，最后一档 `qty_to` 为空表示及以上；第一档下限等于 `moq`；档位连续、不重叠、不留空隙；低于 `moq` 不能下单。边界用例见 §3。
- 同一任务同一时间只有一个有效版本；被报价跟进或订单需求引用后只能复制新版本；复制在事务内完成，失败则旧版本仍有效；被引用版本不能删。
- MySQL 生成列 `effective_task_id` 加唯一索引，复制时 `SELECT … FOR UPDATE` 锁 `odm_task` 行。这是当前库能用的最简单互斥手段。
- 订单行钉住 `product_id + product_version_no`，金额按该版本档价计算并快照；改数量按原版本重算；销售商品出新版本不改已保存订单行；订单币种必须与所引版本币种相同，不做汇率折算。
- 报价跟进引用有效销售商品；类型 4 跟进引用一张订单需求；跟进上原 PO/数量/日期列只读历史，新单不从跟进表单写入。
- 跟进 1:1 启动 `flow_code=odm_task_follow`，`business_id` 为跟进主键字符串；用 `startWorkFlow`，不用 `startCompleteTask`；节点编码 `odmFollowExecute` / `odmFollowAccept`。
- 办理人沿用现字段：执行 = `mainUserId`，验收 = `acceptUserId`，默认值与现 `createInternal` 一致。不新增角色。不修改 `WorkflowGlobalListener`。启动后和任务创建事件里用 `updateAssignee` 校准，否则待办会落到开单人。
- `exec_status` 只由监听回写；`submitAccept` / `accept` / `cancel` 先走现有 `assertNotFrozen` 再调引擎，接口自身不写状态。前端办理不能直打 `/workflow/task/completeTask`。
- `complete_date`、`accept_time` 仍写在跟进行上。验收通过不自动改进度、客户确认、确认价。
- 在 `WorkflowService` 增加四个薄封装：`cancelProcessApply`、`updateAssignee`、`listCurrentTasks`、`backProcess`。`ruoyi-odm` 继续只依赖 `ruoyi-api`。
- 创建跟进时的矩阵、特权、暂停禁开，以及「开始执行 / 开始审」两个现有业务动作。

### 可以简化（本期已按此实施）

- 订单需求表仍用头 + 行，界面按**一行**录入即可，不做多商品选品。真要分两行，保存接口允许多行，但页面不为此展开。
- 明细和档价只随销售商品头一次保存，不做独立的 line/tier 资源接口。
- 去掉 `GET /odm/orderDemand/matchPrice`。录单时带出该版本档价，金额在保存时由服务端计算，不通过再给预览接口。
- 去掉专门的改人接口和改人模块。编辑跟进的 `mainUserId` / `acceptUserId` 时更新干系人；若已有当前节点待办，顺带 `updateAssignee`。
- 去掉迁移日志表 `odm_follow_wf_migrate_log`。幂等靠 `wf_instance_id` 和已有的 `getInstanceIdByBusinessId`，失败列表打日志即可。
- 监听幂等只保留两条：迁移变量 `odmMigrate=true` 时不改业务时间与 `exec_status`；跟进已是已完成且已有 `accept_time` 时，重复事件不覆盖。不做事件去重表。
- 不为迁移单独做「冻结办理」开关。先补迁未结跟进，核对后再把办理入口切到引擎封装。
- 不把开发拆成两套工程或两个版本包，只约定合入顺序。

### 可以暂缓

- 把验收节点 `permission_flag` 绑定到流程变量。本期发布时按设计器要求占位，真正办理人靠 `updateAssignee` 校准。
- 协同人进入平台工作流待办。本期协同人只出现在 ODM「我的待办」执行侧，与现码一致。
- 订单需求多行的完整编辑体验。
- 翻单时从源任务自动带出销售商品：复制接口要有，页面可以先手工点「复制为新版本」。

### 当前不需要实现

- 通用商品中心、跨任务选品、多级 BOM、物料展开、复用 `base_bom`、按档拆分明细。
- 用构成价或损耗/毛利自动倒算档价；币种自动折算。
- 新的工作流引擎、通用流程管理、改 Warm-Flow 内核、接入 MetaBiz 运行时。
- 把跟进业务数据迁入流程变量，或取消 `odm_task_follow` 表。
- 按跟进类型拆多条流程定义。
- 独立审计表、迁移台账表、版本中心、价格变更历史表（版本复制已能对照历史售价）。
- 修改全局监听去适配 ODM 申请节点规则。

---

## 2. 对象关系

销售商品、订单需求挂在线索任务上。报价跟进引用当前有效销售商品；类型 4 跟进引用一张订单需求。流程实例挂跟进主键。

```text
项目 → 线索任务 → 销售商品（明细、档价）
                → 订单需求（行：钉住某一商品版本并快照档价）
                → 线索任务跟进 1:1 flow_instance（odm_task_follow）
```

---

## 3. 销售商品

表 `odm_sales_product`：`product_id`，`product_code`（服务端生成），`product_name`，`task_id`，`project_id`（冗余），`version_no`（从 1 起，复制 +1），`is_effective`（1/0），`moq decimal(18,2)`，`compose_price decimal(18,4)`（服务端汇总），`currency`（默认任务币种，空则项目币种），`source_product_id`，`remark`，常规审计列。另加生成列：

```sql
effective_task_id bigint
  GENERATED ALWAYS AS (IF(is_effective = '1' AND del_flag = '0', task_id, NULL)) STORED,
UNIQUE KEY uk_odm_sales_product_effective_task (effective_task_id)
```

表 `odm_sales_product_line`：`line_id`，`product_id`，`line_no`，`item_name`，`base_item_id`（可空），`quantity decimal(18,6)`（每 1 个销售单位的用量），`unit`（字典 `odm_unit`，种子：个 / 克 / 人时），`unit_price decimal(18,4)`，`line_amount`（用量×单价，服务端写）。

表 `odm_sales_product_tier`：`tier_id`，`product_id`，`qty_from decimal(18,2)`，`qty_to decimal(18,2)`（空表示及以上），`unit_price decimal(18,4)`。

档位校验（保存时一次做完，比较用 `BigDecimal.compareTo`）：至少一档；第一档 `qty_from = moq` 且 `moq > 0`；按 `qty_from` 排序后相邻档 `qty_from_{i+1} = qty_to_i`；仅最后一档 `qty_to` 为空；每档下限小于上限；单价不为本期负。命中：`qty_from <= qty` 且（`qty_to` 为空或 `qty < qty_to`）。`qty < moq` 拒绝。

边界用例（`moq=100`，档 `[100,500)` / `[500,1000)` / `[1000, +∞)`，单价 10 / 9 / 8）：99.99 拒绝；100 与 499.99 命中 10；500 与 999.99 命中 9；1000 与 10000 命中 8。

复制：`@Transactional`，先锁任务行，插入新有效版本并复制子表，再把旧版改为无效。不要先清旧有效再插入。唯一键冲突提示「该任务已有有效版本，请刷新」。未引用前可直接改当前有效版本。存在订单行或 `follow.sales_product_id` 引用时禁止删除。不提供「删掉唯一有效版本、任务下没有商品」的入口。

接口：`GET/POST/PUT/DELETE /odm/salesProduct`，`GET /odm/salesProduct/byTask/{taskId}`，`POST /odm/salesProduct/{id}/copy`。权限 `odm:salesProduct:list|query|add|edit|remove|copy`。菜单 `order_num=6`，路径 `odm/sales-product`，任务详情加页签。页面在头下用 Tab 编辑明细和档价，一次提交。

---

## 4. 订单需求

表 `odm_order_demand`：`demand_id`，`demand_code`（服务端生成），`task_id`，`project_id`，`po_num`，`order_date`，`request_delivery_date`，`total_qty` / `total_amount`（服务端汇总），`currency`，`remark`，审计列。

表 `odm_order_demand_line`：`line_id`，`demand_id`，`line_no`，`product_id`，`product_version_no`（落库后不再随有效版本变化；已存在的行不准改这两个字段，要换版本就删行重建），`order_qty decimal(18,2)`，`unit`，以及档位快照 `tier_qty_from` / `tier_qty_to` / `tier_unit_price` / `line_amount`。

新建行默认带出任务当前有效版本。保存时按**行上钉住的版本**匹配档价、写快照、汇总头金额。改数量同样按原版本重算；低于该版本 `moq` 拒绝。头 `currency` 必须与所引版本 `currency` 相同，默认带出该币种。

接口：`GET/POST/PUT/DELETE /odm/orderDemand`，`GET /odm/orderDemand/byTask/{taskId}`。权限 `odm:orderDemand:list|query|add|edit|remove`。菜单 `order_num=7`，路径 `odm/order-demand`，任务详情加页签。页面按一行录入：PO、交期、下单日、数量、所引销售商品版本。

类型 4 跟进增加 `order_demand_id`；报价跟进增加 `sales_product_id`。若报价跟进填了 `pre_order_qty`，详情按有效版本档价展示对照，`final_price` 仍由报价人填写。

---

## 5. 跟进接 Warm-Flow

跟进增加 `wf_instance_id`、`wf_flow_code`、`wf_status`（取值同 `BusinessStatusEnum`），以及上面两个引用列。`exec_status` 含义不变。

流程：开始 → `odmFollowExecute`（执行）→ `odmFollowAccept`（验收）→ 结束。`form_path` 用已有隐藏路由 `/odm/follow-detail/:followId`。四种跟进类型共用这一条定义。

创建：现有矩阵 / 特权 / 暂停校验通过并插入跟进后，同一事务里 `startWorkFlow`（`handler=mainUserId`，变量带 `executor`、`acceptor`、`pass:odmFollowAccept=acceptUserId`，`bizExt` 用标题和编号），再用返回的 `taskId` 把办理人校准为 `mainUserId`。失败则整单回滚。

状态（由监听写入，业务接口不写 `exec_status`）：

```text
启动 → 执行节点，exec=1，wf_status=waiting
开始执行（现 changeExecStatus 1→2，写 actual_start_date，不办结任务）→ exec=2
提交验收（ODM 校验后 completeTask）→ 验收节点，exec=3，刷新 complete_date
开始审（现 changeExecStatus 3→4）→ exec=4
验收通过（ODM 校验后 completeTask）→ exec=5，wf_status=finish，accept_result=1，写入 accept_time
验收驳回（ODM 校验后 backProcess 到 odmFollowExecute）→ exec=2，wf_status=back（引擎把首个中间节点当申请节点），accept_result=2，清空 accept_time
取消（ODM 校验后 cancelProcessApply）→ exec=6，wf_status=cancel
管理员删实例 → 只清 wf_*、wf_status=draft，不删跟进，不改 exec 和时间；需要时可再启动
```

列表、待办、逾期仍看 `exec_status`，不要把 `wf_status=back` 当成关闭。

监听放在 `ruoyi-odm`，条件 `#processEvent.flowCode=='odm_task_follow'`（Task、Delete 事件同样）。到达执行/验收节点时按 `mainUserId` / `acceptUserId` 校准办理人。删实例监听不得删除跟进行（不要抄请假示例）。迁移补实例时变量带 `odmMigrate=true`。

现有 `submitAccept`、`accept`、`cancel` 保留为办理入口，内部改调引擎。详情可继续展示流程图和审批记录，提交打这些 ODM 接口。

编辑执行人或验收人时更新干系人；若当前待办就在对应节点，顺带转办。

待办：ODM「我的待办」仍做入口。「待我执行」= `exec_status` 为 1 或 2，且我是当前执行待办人或跟进协同人。「待我验收」= `exec_status` 为 3 或 4，且我是 `acceptUserId`。暂停/终止仍排除。逾期等其它页签规则不变。

---

## 6. 历史跟进迁移

可重复执行的管理接口或一次性命令即可。已完成、已取消只回填 `wf_status` 为 `finish` / `cancel`，不建实例。未结跟进：

| exec_status | 做法 |
|-------------|------|
| 1、2 | `startWorkFlow`，校准为 `mainUserId`，停在执行节点 |
| 3、4 | 先启动，再 `completeTask` 执行节点（`ignore=true`，`odmMigrate=true`，带验收人变量），校准为 `acceptUserId`，停在验收节点 |

每条先看 `wf_instance_id` 或 `getInstanceIdByBusinessId`，已有实例则不再启动，只核对节点和办理人，不一致写日志，不自动开第二个实例。计划时间、实际开始、完成、验收时间一律保留。全部未结迁完并核对后再切换办理入口。

---

## 7. 脚本、页面与合入顺序

`script/sql/update/update_odm_sales_order_ddl.sql`：四张表、生成列、跟进新列、字典 `odm_unit`。  
`update_odm_sales_order_menu.sql`：销售商品、订单需求菜单与隐藏详情路由，位置在「线索任务跟进」和「我的待办」之间。  
`update_odm_follow_workflow.sql`：流程定义用设计器按本文节点编码画好后导出入库，不要手写 `flow_node`。

前端放在现有 `views/odm`、`api/odm`。审计继续 `@Log` + `sys_oper_log`。

合入顺序：先单据、页签、引用字段，跟进办理仍走原状态机；再发布流程、门面方法、监听、改办理入口；最后跑迁移。

---

## 8. 验收（只测这些）

销售商品：构成价等于明细小计之和；§3 边界数量和非法档位（空隙、重叠、第一档不等于起订量）保存失败；并发两次复制只成功一个，失败者回滚且旧版本仍有效；被订单引用的版本不能删。

订单需求：低于起订量拒绝；出新版本后旧单金额不变；把旧单数量从 499.99 改到 500，按旧版本进入下一档；币种不一致拒绝。

跟进：执行待办在 `mainUserId` 名下（与开单人不同时必须覆盖）；开始执行不办结节点；提交验收后验收人有待办，且只有 `complete_date`；驳回后原执行人再有待办，`exec_status=2`；通过后有 `accept_time`，确认价、客户确认、任务阶段都不变；暂停项目不能新开也不能验收；取消后无活动任务；删实例跟进行还在；重复办结不覆盖已有 `accept_time`。迁移再跑一遍不会重复建实例，历史时间不被改掉。

---

## 9. 待确认

开发时不要自行发明：

1. 验收节点在设计器里 `permission_flag` 怎么填才能通过发布校验。暂定占位，办理人靠 `updateAssignee`。
2. 流程定义导出 JSON 的存放路径（仓库内固定文件或直接进 `update_odm_follow_workflow.sql`）由开发按现有工作流惯例选定即可，不影响行为。

协同人是否进入平台流程待办已暂缓，本期按「不进入」实现。
