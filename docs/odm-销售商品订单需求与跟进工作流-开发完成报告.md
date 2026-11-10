# ODM 销售商品、订单需求与跟进工作流开发完成报告

编写时间：2026-11-10 11:04（Asia/Shanghai）。开发基准是 V1.2 简化实施方案。代码只写在本机工程 `/Users/vicky/Documents/projects/my/mysys-all/mysys/`，没有 clone，也没有 push。本报告不覆盖 V1.0、V1.1、V1.2 方案原文。

## 实现功能

### 第一阶段：销售商品与订单需求

销售商品支持构成明细、构成价服务端汇总、销售单位 `sales_unit`、MOQ、左闭右开阶梯售价、版本复制和被引用版本删除保护。MOQ、阶梯数量和订单数量统一使用销售单位，构成明细的 `unit` 保持独立。金额一律用 `BigDecimal` 计算，构成价和行单价保留 4 位小数，订单行金额和头表汇总保留 2 位小数，禁止 `double`。

版本复制在同一事务内先锁定线索任务行，再把当前有效版本设为无效，然后插入新的有效版本并复制子表。任一步失败都会回滚，旧版本会重新保持有效。有效版本依赖 MySQL 生成列 `effective_task_id` 的唯一索引约束。

订单需求支持客户 PO、下单日期、交付日期、数量和金额。新订单行只能引用任务当前有效商品版本，并写入价格快照。修改已有订单行时不能改商品或版本，数量变化按原版本档价重新计算。历史订单金额不受商品新版本影响。

线索任务详情增加了销售商品、订单需求页签。报价跟进可以引用本任务销售商品版本，并展示与当前有效版本档价的对照，不会自动改任务确认价和客户确认。订单需求评审跟进可以引用本任务订单需求，只做展示，不从跟进表单改写订单头字段。

### 第二阶段：Warm-Flow 集成

跟进创建或特权提前开单成功后，在同一事务中启动流程 `odm_task_follow`，启动失败则整单回滚。启动后把执行节点办理人校准为 `mainUserId`。提交验收、验收通过、验收驳回、取消改为走引擎；开始执行、进入验收中仍是原来的业务动作，只把执行状态从 1 改为 2、从 3 改为 4，不推动流程节点。

`OdmFollowWorkflowListener` 只监听 `odm_task_follow`。提交验收后回写待验收并刷新内部完成日期。验收通过后回写已完成、验收结果和验收时间。验收驳回后回写执行中并清空验收时间。取消后回写已取消。删除流程实例时只清除 `wf_instance_id`、`wf_flow_code`，并把 `wf_status` 设为 `draft`，不会删除业务跟进记录。没有修改 `WorkflowGlobalListener`。

暂停或终止的项目和线索任务仍会拦住提交验收和验收办理，不能通过直接调用工作流接口绕过 ODM 校验，因为跟进详情没有接入会直接办理的 `approvalButton`，只复用了审批记录和流程图展示组件。执行人或验收人变更时，会同步当前节点办理人。「待我执行」按当前执行节点办理人或跟进协同人过滤；「待我验收」按当前验收节点办理人过滤。尚未接入流程的历史数据仍回退到 `mainUserId` / `acceptUserId`。

历史迁移接口为 `POST /odm/follow/migrateWorkflow`，权限标识是 `odm:follow:migrate`。已完成和已取消跟进只回填流程状态，不建实例。未结跟进按执行状态启动流程，待验收和验收中会再办理到验收节点。已有实例不会重复创建。迁移时带 `odmMigrate=true`，监听器不改业务时间和执行状态。该接口可重复执行，并会补推停留在错误节点的已有实例。

## 构建和测试结果

在本机使用 Java 21.0.13.0.3，于 2026-11-10 11:02（Asia/Shanghai）执行：

`mvn -pl ruoyi-modules/ruoyi-odm,ruoyi-modules/ruoyi-workflow -am test -Dtest=OdmSalesPriceRulesTest -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`

结果是 `BUILD SUCCESS`。`OdmSalesPriceRulesTest` 运行 5 个测试，失败 0，错误 0。该测试覆盖构成价汇总和阶梯价格边界，包括左闭右开命中规则。

随后于 11:04（Asia/Shanghai）执行 `mvn -pl ruoyi-admin -am compile -DskipTests`，结果也是 `BUILD SUCCESS`，`ruoyi-admin` 可以编译通过。

没有对运行中的 MySQL 执行升级脚本，也没有做跟进流程的端到端联调。前端没有单独执行构建。版本复制、删除保护、订单快照、暂停不能办理、驳回后待办回到执行人、取消不删业务记录、迁移不重复建实例等项，需要在执行 SQL 并发布流程后手工验证。

## 未完成事项和已知限制

流程定义没有写入 `flow_node`，因为现有已发布流程没有留下可以照抄的 `permission_flag` 范本。`ry_workflow.sql` 只说明该字段是「权限标识，可以多个，用@@隔开」，不能据此伪造配置。必须由人工在 Warm-Flow 设计器中绘制并发布，节点编码必须是 `odmFollowExecute` 和 `odmFollowAccept`。发布说明见 `script/sql/update/odm_task_follow-流程发布说明.md`。

在流程尚未发布前，新建跟进会因为启动流程失败而整单回滚。这是预期行为。历史未结跟进在迁移完成前，提交验收、验收和取消如果已经走到引擎入口，会提示需要先做历史迁移。

没有改请假流程，也没有改与本需求无关的模块。`ruoyi-admin/src/main/resources/application-dev.yml` 在本机已有未提交改动，本次开发没有改这个文件，也没有做 git 提交，避免影响你现有的未提交改动。

## 需要人工处理的事项

请按下面顺序在本机处理。

第一，在 MySQL 中依次执行：

1. `script/sql/update/update_odm_sales_order_ddl.sql`
2. `script/sql/update/update_odm_sales_order_menu.sql`
3. `script/sql/update/update_odm_follow_workflow.sql`

第二，重启后端，必要时刷新前端缓存，确认销售商品、订单需求菜单和跟进迁移按钮可见。

第三，打开 Warm-Flow 设计器，创建并发布流程 `odm_task_follow`。流程名称可用「ODM线索任务跟进」。业务表单路径填 `/odm/follow-detail/:followId`。节点顺序为开始 → 执行（编码 `odmFollowExecute`）→ 验收（编码 `odmFollowAccept`）→ 结束。权限标识按设计器惯例占位，例如 `${executor}`、`${acceptor}`。服务端启动时会写入 `executor`、`acceptor`、`pass:odmFollowAccept`，真正办理人由 `updateAssignee` 校准。如果发布后出现当前用户不是办理人的错误，先核对节点编码和设计器权限占位，不要改业务代码绕过校验。

第四，使用具备 `odm:follow:migrate` 权限的账号，在跟进列表点击「迁移历史跟进流程」，或调用 `POST /odm/follow/migrateWorkflow`。该操作可重复执行。迁移结果会返回新建、推进、补推、跳过和失败数量；失败明细会打在浏览器控制台。

第五，按实施方案核验：商品构成价、档价边界、版本复制和有效版本唯一、被引用版本不能删除、订单历史价格不受新版本影响、改数量按原版本重算、报价和评审不自动改确认价和客户确认、执行人和验收人正确、驳回后执行人重新获得待办、暂停状态不能办理、取消或删除流程实例不删除业务跟进、历史迁移不重复创建实例。

## 修改文件

### 数据库和流程说明

- `script/sql/update/update_odm_sales_order_ddl.sql`
- `script/sql/update/update_odm_sales_order_menu.sql`
- `script/sql/update/update_odm_follow_workflow.sql`
- `script/sql/update/odm_task_follow-流程发布说明.md`

### 后端新增

- 销售商品和订单需求的实体、BO、VO、Mapper、Service、Controller，以及价格规则 `OdmSalesPriceRules` 和测试 `OdmSalesPriceRulesTest`
- `ruoyi-api/src/main/java/org/dromara/workflow/api/domain/WorkflowTaskDTO.java`
- `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowHelper.java`
- `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowListener.java`
- `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmFollowWorkflowMigrateVo.java`

主要路径都在 `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/` 下的 `controller`、`domain`、`mapper`、`service` 目录。

### 后端修改

- `ruoyi-api/src/main/java/org/dromara/workflow/api/WorkflowService.java`：增加取消、改办理人、查询当前待办、驳回四个薄接口
- `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/WorkflowServiceImpl.java`：实现上述接口。取消走引擎撤销命令，不校验实例发起人，因为 ODM 已经做过权限和暂停校验。查询当前待办不走带读取权限校验的用户接口，避免待办列表被误拦
- `OdmTaskFollow`、`OdmTaskFollowBo`、`OdmTaskFollowVo`：增加销售商品、订单需求和流程字段
- `IOdmTaskFollowService`、`OdmTaskFollowServiceImpl`、`OdmTaskFollowController`：创建启动流程，提交验收、验收、取消接入引擎，变更办理人时同步，并提供迁移接口
- `OdmTodoServiceImpl`：待办过滤改为适配当前流程办理人

### 前端新增

- `plus-ui-6.X-Vue/src/api/odm/salesProduct/`
- `plus-ui-6.X-Vue/src/api/odm/orderDemand/`
- `plus-ui-6.X-Vue/src/views/odm/sales-product/index.vue`
- `plus-ui-6.X-Vue/src/views/odm/sales-product/detail.vue`
- `plus-ui-6.X-Vue/src/views/odm/order-demand/index.vue`
- `plus-ui-6.X-Vue/src/views/odm/order-demand/detail.vue`

### 前端修改

- `plus-ui-6.X-Vue/src/api/odm/follow/index.ts`
- `plus-ui-6.X-Vue/src/api/odm/follow/types.ts`
- `plus-ui-6.X-Vue/src/views/odm/follow/index.vue`：增加历史迁移按钮
- `plus-ui-6.X-Vue/src/views/odm/follow/detail.vue`：增加流程记录页签，只展示流程图和审批记录，不直接调用办理接口
- `plus-ui-6.X-Vue/src/views/odm/task/detail.vue`：增加销售商品和订单需求页签

