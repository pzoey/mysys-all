# MetaBiz 工作流接入方案

> 调研范围：mysys `ruoyi-workflow` / Warm-Flow / plus-ui-6.X-Vue / ry-vue。Tom 已拍板关键决策；本文只写选定做法与约束。实施前据此拆任务，本文件本身不落代码。

## 1. 现状事实

引擎落在 `ruoyi-modules/ruoyi-workflow`，根 `pom.xml` 锁定 `warm-flow.version=2.1.1`，依赖 `warm-flow-mybatis-plus-sb4-starter` 与 `warm-flow-plugin-ui-sb-web`。开关在 `ruoyi-admin/src/main/resources/application.yml` 的 `warm-flow.enabled` / `warm-flow.ui`；模块内用 `@ConditionalOnEnable`（即 `warm-flow.enabled=true`）控制 Bean 装载。任务启动与办理走 LiteFlow 编排（`FlwTaskServiceImpl` + `classpath:liteflow/*.el.xml`）。

库表以 `script/sql/ry_workflow.sql` 为准，ry-vue 已落地：`flow_definition`、`flow_node`、`flow_skip`、`flow_instance`、`flow_task`、`flow_his_task`、`flow_user`、`flow_event_wait`、`flow_spel`、`flow_category`、`flow_instance_biz_ext`，以及示例业务表 `test_leave`。定义侧关键字段是 `flow_code`、`form_custom`、`form_path`、`listener_*`、`def_config`、`tenant_id`；实例侧用 `business_id` 挂业务主键，`flow_status` 取值含 draft / waiting / finish / back / cancel / invalid / termination；任务与历史任务各自带 `form_path`；`flow_instance_biz_ext` 存 `business_code`、`business_title` 供待办列表展示。业务状态码与引擎实例状态共用 `BusinessStatusEnum`（`ruoyi-common-core`）。

流程设计器是 Warm-Flow 自带 UI：前端 `plus-ui-6.X-Vue/src/views/workflow/processDefinition/design.vue` 用 iframe 打开 `/warm-flow-ui/index.html?id={definitionId}`，列表与发布在 `processDefinition/index.vue`。分类、SpEL 定义、定时等待分别对应 `category` / `spel` / `timer` 页面。

业务挂接模式以请假为样板。后端 `TestLeaveServiceImpl.submitAndFlowStart` 落库后构造 `StartProcessDTO`（`businessId`=请假主键字符串，`flowCode` 默认或前端传入，`variables` 可带 `ignore`），调用 `WorkflowService.startCompleteTask`。对外契约在 `ruoyi-api/.../WorkflowService.java`：`startWorkFlow`、`startCompleteTask`、`completeTask`、`deleteInstance`、按 `businessId` 查实例与状态等。状态回写不写在引擎里：全局监听 `WorkflowGlobalListener`（实现 Warm-Flow `GlobalListener`）在 `finish` 里经 `FlowProcessEventHandler` 发布 Spring 事件 `ProcessEvent` / `ProcessTaskEvent` / `ProcessDeleteEvent`；请假服务用 `@EventListener(condition = "#processEvent.flowCode.startsWith('demo')")` 把 `status` 写回 `test_leave.status`。抄送与消息走 `WorkflowCopyEvent`、`WorkflowTaskMessageEvent`、`WorkflowResultMessageEvent`。条件分支侧有 `flow_skip.skip_condition`、`flow_spel` 管理端，以及 `SpelRuleComponent` 这类可被表达式调用的 Bean；请假里还有 `eval(leaveDays)` 示例。

待办 / 已办 / 抄送 / 我的单据前端在 `plus-ui-6.X-Vue/src/views/workflow/task/`（`taskWaiting`、`taskFinish`、`taskCopyList`、`myDocument`、`allTaskWaiting`）。办理跳转统一经 `api/workflow/workflowCommon` 的 `routerJump`：按任务上的 `formPath` 路由，query 带 `id=businessId`、`instanceId`、`type`、`taskId`。审批交互组件在 `plus-ui-6.X-Vue/src/components/Process/`（`approvalButton`、`submitVerify`、`approvalRecord`、流程图等）。请假编辑页 `workflow/leave/leaveEdit.vue` 组合上述组件；列表入口 `workflow/leave/index.vue`。权限菜单来自 `ry_workflow.sql` 种子（如 `workflow:definition:*`、`workflow:task:list`、`workflow:leave:*`）；流程表均有 `tenant_id` 列，当前 workflow 业务代码未见额外 `TenantHelper` 包装，租户隔离主要跟平台与引擎字段走。

MetaBiz 侧已具备与接入相关的扩展点：`MetaActionHandler` / `MetaRecordHandler` / `MetaFieldHandler`（`ruoyi-metabiz/.../ext`），运行时 `MetaRuntimeService.action` 按动作上的 `handlerKey` 分发；前端壳在 `components/metabiz`（`MetaListPage`、`MetaFormHost`、`MetaPicker`、`MetaRelatedList` 等）。二期已有字段权限、关联名与关联列表。现有种子对象的 `status` 仍是业务启停语义，与审批状态分离。

## 2. 选定做法

本方案在不改 Warm-Flow 内核与流程定义结构、不按 `apiCode` 在通用运行时堆分支的前提下，把流程接到 MetaBiz 运行时与 Handler 扩展点上。引擎 `business_id` 固定为 `apiCode + ':' + 记录主键`；启动默认 `startWorkFlow` + `submitVerify`/`completeTask`（绑定可开一键 `startCompleteTask` 例外）；状态变更只消费 `ProcessEvent` / `ProcessDeleteEvent`。

**流程与业务对象的绑定入口在 Warm-Flow 审批定义侧**：创建或编辑流程定义时选择 MetaBiz `apiCode`。选择时**不看对象草稿/发布状态**，不按 `apiCode` 自动 `ensureDraft`，也不要求操作者先到对象设计器建草稿；只要 `apiCode` 在 `meta_object` 中存在即可落绑定。一个 `flowCode` 绑定且仅绑定一个 `apiCode`，**绑定一旦创建，`apiCode` 不可更改**；同一 `apiCode` 仍允许被多个 `flowCode` 绑定。对象设计器既有草稿/发布/回滚机制保持不变，也不再承担「选 flowCode / 存审批表单」的主数据职责。

审批表单 `approveForm`（含 layout + mode）挂在该审批定义的绑定记录上，**不随对象 meta 版本发布**。运行时与配置校验一律按该 `apiCode` **当前最新已发布**对象字段/关联渲染；对象草稿中的字段变更不影响已保存的审批布局，直至对象发布后，审批页按新已发布字段集解释 layout。对 `flow_definition` 在绑定保存（或流程定义发布）时回写 `form_path=/metabiz/approve/index`，不把 `approveForm` 写入定义表 ext/def_config/节点 ext。通用审批页路径固定为 `/metabiz/approve/index`。

对象常规表单的 `meta_view.layout_json` 与审批侧 `approveForm.layout` 共用 L1 **可视化拖拽布局设计器**与同一套运行时渲染组件；审批布局在相同节点上再标注 `mode`。主表 ref、关联列表一期只读、以及 `waiting`/`finish` 主表与子表锁写等规则仍按下文执行。

### 2.1 统一审批列与 Schema 补列

凡已被任一流程绑定的业务对象，物理表强制具备下列三列（列名固定）：

| 列名 | 类型建议 | 含义 |
| --- | --- | --- |
| `wf_status` | `varchar(32)` | 审批状态，取值对齐 `BusinessStatusEnum`：`draft` / `waiting` / `finish` / `back` / `cancel` / `invalid` / `termination`；未发起过流程时为 `draft` |
| `wf_flow_code` | `varchar(64)` | 当前（或最近一次）关联的流程编码 |
| `wf_instance_id` | `bigint` | 当前进行中实例 ID；无进行中实例时为空 |

首次将某 `apiCode` 绑定到任一 `flowCode` 时，经 Schema Manager 比对该对象物理表：缺列则生成 DDL 计划，人工确认执行后再允许该绑定启用提交。禁止静默改表。三列与业务启停字段（如 `status`）互不占用。

主记录锁写：`wf_status` 为 `waiting` 或 `finish` 时，常规 MetaBiz 对该主行增删改拒绝；`back` / `cancel` / `draft` 允许修改后再次提交；`invalid` / `termination` 只读。子表/关联列表锁写与主记录同一套状态，见 2.5、2.6。

### 2.2 共用拖拽布局模型

布局 JSON 统一为「页面 → 区块 → Tab → 分组 → 字段或关联列表」树。对象表单写入 `meta_view.layout_json`（随对象版本草稿/发布）；审批写入绑定表 `approve_form` 内各节点的 `layout`。二者结构同构；审批节点上的字段/关联另带 `mode`（及可选 `required`）。

对象表单 `layout_json` 继续由对象设计器 L1 维护（已实施），示例结构与二期种子一致（`version` + `blocks`/`tabs`/`groups`/`fields`，可选 `fieldSpans`）。审批侧可从对象**最新已发布** form 布局一键复制为初始 `approveForm.layout`，再标 mode。

### 2.3 绑定存贮：`meta_workflow`（按 flowCode 归属）

表名沿用 **`meta_workflow`**，但**不再挂 `version_id`、不再作为对象 meta 版本子表**。一行对应一个审批定义绑定，以 `flow_code` 唯一标识，归属 Warm-Flow 审批定义侧配置生命周期。

| 列 | 含义 |
| --- | --- |
| `workflow_id` | 主键 |
| `flow_code` | Warm-Flow 流程编码，**唯一**；创建后不可改 |
| `api_code` | 绑定的 MetaBiz 对象编码；**创建后不可改** |
| `definition_id` | 可选，关联 `flow_definition.id` 便于联查 |
| `enabled` | 是否启用（未补齐 `wf_*` 列前可存为未启用） |
| `title_field` / `code_field` | 映射 `flow_instance_biz_ext` |
| `variable_fields` | 提交写入流程变量的字段白名单（JSON 数组） |
| `approve_form` | 审批表单 JSON（layout + mode） |
| `remark` | 备注 |
| 审计列 | `create_by` / `create_time` / `update_by` / `update_time` / `del_flag` 等按平台惯例 |

配置入口：Warm-Flow 审批定义页选择 `apiCode`（忽略对象草稿态）→ 保存绑定行并编辑 `approveForm`（复用 L1 拖拽组件 + mode）。对象设计器可提供「查看哪些 flowCode 绑了本对象」的只读列表并跳转审批定义，但不编辑绑定主键、不存审批 JSON。Warm-Flow 继续只维护流程图与办理人。

`approve_form` 示例：

```json
{
  "titleField": "itemName",
  "codeField": "itemCode",
  "variableFields": ["amount", "currency", "groupId"],
  "approveForm": {
    "default": {
      "layout": {
        "version": 1,
        "blocks": [
          {
            "code": "main",
            "title": "审批信息",
            "type": "tabs",
            "tabs": [
              {
                "code": "base",
                "title": "主档",
                "groups": [
                  {
                    "code": "g1",
                    "title": "标识",
                    "fields": ["itemCode", "itemName", "groupId", "amount", "remark"],
                    "fieldSpans": { "itemCode": 12, "itemName": 12, "groupId": 12, "amount": 12, "remark": 24 },
                    "fieldModes": {
                      "itemCode": "readonly",
                      "itemName": "readonly",
                      "groupId": "editable",
                      "amount": "editable",
                      "remark": "editable"
                    }
                  }
                ]
              },
              {
                "code": "bom",
                "title": "BOM",
                "groups": []
              }
            ]
          },
          {
            "code": "bomRel",
            "title": "BOM组成",
            "type": "relatedList",
            "apiCode": "baseBom",
            "foreignField": "parentItemId",
            "localField": "itemId",
            "inlineEdit": false,
            "mode": "readonly"
          }
        ]
      }
    },
    "nodes": {
      "managerApprove": {
        "layout": { "...": "同构；各字段 fieldModes 多为 readonly" }
      }
    }
  }
}
```

字段 `mode`：`hidden` / `readonly` / `editable`；关联列表一期仅 `hidden` / `readonly`。主表 ref：readonly 出 Label，editable 用 `MetaPicker`；可填回写含 ref 主键，并校验目标对象最新已发布定义与记录范围。

**字段/关联失效规则：** 配置页打开或保存 `approveForm` 时，对照 `apiCode` 最新已发布字段与关联：引用已不存在的 `fieldCode` / `relationCode` / relatedList `apiCode` → **配置页告警列表展示**，允许暂存但不阻断编辑；审批运行时渲染**跳过**这些项（不报错打断整页），可填回写白名单也不包含它们。对象重新发布补回同名字段后，无需改绑定即可再次显示（layout 中仍保留该编码）。

绑定保存校验：`api_code` 在 `meta_object` 存在；`flow_code` 对应流程定义存在；`api_code` 创建后只读；`approve_form` JSON 结构合法；一期关联无 `editable`。不要求对象当前有草稿，也不把绑定写入对象版本包。

提交时由业务 Action（`handlerKey=workflowSubmit` + `extJson.flowCode`）指定流程；该 `flowCode` 须在 `meta_workflow` 且 `enabled`。同一业务行同时最多一个进行中实例；仅 `draft` / `back` / `cancel` 可启动。

**`form_path` 回写时机：** 绑定首次保存成功，或流程定义发布成功时，将对应 `flow_definition.form_path` 写成 `/metabiz/approve/index`。与对象发布流水线解耦。

### 2.4 Action 提交审批

`workflowSubmit`：按 Action 的 `flowCode` 读 `meta_workflow` → 用行内 `api_code` 加载业务主行 → 校验无进行中实例且 `wf_status` 允许 → `StartProcessDTO`（`businessId=apiCode:主键`，变量含 `apiCode` 与有效 `variableFields` 快照，`bizExt` 用 title/code）。列表/表单提交默认走 `startWorkFlow` + `submitVerify` 再 `completeTask`（§8）；仅当绑定开启一键提交例外时才 `startCompleteTask`。`wf_*` 以 `ProcessEvent`（`submit=true`）回写为准。

### 2.5 状态同步与删实例

单一 `@EventListener`：能解析 `apiCode:id` 且该 `apiCode` 存在任一启用 `meta_workflow` 绑定才处理。更新 `wf_status` / `wf_flow_code` / `wf_instance_id`。删实例只回写主行为 `draft` 并清空 `wf_instance_id`（建议同时清空 `wf_flow_code`），不删业务主行与子表行。

### 2.6 记录锁（workflowGuard）

对象存在启用绑定后挂上 `workflowGuard`。主行 `wf_status ∈ {waiting, finish}` 时拒绝主行常规改删，并对该主行下经 `meta_relation`（按**最新已发布**对象定义）定位的子表行拒绝 create/update/delete。`back` / `cancel` / `draft` 下子表恢复可维护。审批可填字段回写走专用通道，须校验当前用户确有对应待办。

### 2.7 通用审批页与布局渲染

仅保留 `/metabiz/approve/index`。顶部复用审批组件；下方用 L1 布局渲染组件消费当前节点 `approveForm.layout`（解析 mode；跳过已失效字段）。对象业务页仍消费对象版本内 `layout_json`。

路由 query：`id`（合成 `businessId`）、`instanceId`、`type`、`taskId`。按任务/`wf_flow_code` 取 `meta_workflow` 行。

权限合并（取更严）：layout 的 mode ∩ 二期字段权限（隐藏优先，其次只读）；`required` 仅最终可编辑时生效。关联列表一期只按 JSON 显隐。超管不绕过审批 `hidden`。

办理通过时回写本节点最终 `editable` 且仍存在于已发布字段集中的主表字段（含 ref）；关联列表不回写。待办继续 `routerJump`。

### 2.8 条件分支

提交时写入仍有效的 `variableFields`；网关条件读实例变量。细则与类型、刷新时机见 **§7**。

## 3. 边界与分期

不替换 Warm-Flow 设计器。`approveForm` 只存 `meta_workflow`（按 `flow_code`），不进对象版本包；对象设计器草稿/发布/回滚范围不含审批绑定。对 `flow_definition` 仅回写 `form_path`。L1 布局组件已实施并复用于审批。主行 `waiting`/`finish` 时主表与关联子表一并锁写；一期审批内关联列表只读。

| 期次 | 内容 |
| --- | --- |
| **L1** | **已实施**：对象设计器字段排序 + 布局设计器；`layout_json`；运行时 `MetaFormLayout`；为审批 `fieldModes` 预留扩展 |
| **W1** | **已实施**（2026-11-09）：`meta_workflow`（按 `flow_code`）；审批定义选 `apiCode`（忽略对象草稿态，apiCode 创建后不可改）；approveForm 复用 L1 组件；绑定保存/流程发布时写 `form_path`；Schema 补 `wf_*`（出计划、人工确认后执行）；失效字段配置告警 + 运行跳过；`workflowSubmit`；事件回写与删实例只改状态；`workflowGuard`；通用审批页 |
| **W2** | 设计已定（见 §6、§8）；待实施：待办/已办/抄送联调、办理可填回写、bizExt、重提与撤销；列表提交默认 `submitVerify` 选人/抄送/消息（§8，与 W2 同迭代） |
| **W3** | 设计已定（见 §7）；待实施：`variableFields` 主表快照入流程变量、条件网关仅用 `算子@@字段|值`、办理时合并可填白名单变量 |

## 4. 风险

合成 `businessId` 与请假纯数字主键并存。同行仅一进行中实例。审批 layout 与对象已发布字段可能短暂不一致：依赖「配置告警 + 运行跳过」，避免因对象删字段导致审批页整页失败，但审批人可能看不到仍留在 JSON 里的旧项。子表锁依赖最新已发布关联定义。审批回写须校验待办归属。条件变量是提交快照。`apiCode` 不可改绑意味着建错对象只能停用/重建流程定义，历史实例仍指向原 `businessId` 前缀。

## 5. 待 Tom 决策

无。W3 / 提交弹窗相关五项已于 2026-11-09 19:57（Asia/Singapore）拍板，写入 §7、§8。

## 6. W2 设计（待办联调、可填回写、bizExt、重提撤销）

本方案在 W1 已落地的 `meta_workflow` 绑定、通用审批页、`workflowSubmit`、`ProcessEvent` 回写与 `workflowGuard` 之上，把办理侧页面联调与状态动作收齐。不改 Warm-Flow 内核与 `flow_*` 表结构；运行时仍不按 `apiCode` 写分支；绑定与 `approveForm` 继续落在 `meta_workflow`（按 `flow_code`）。近期关于定义表 `def_config` / 新增列挂钩业务对象的调研结论不纳入本轮实施。

### 6.1 选定做法

待办、已办、抄送与我的单据继续使用现有工作流任务页与 `routerJump`：任务行上的 `formPath` 已是 `/metabiz/approve/index` 时，跳转到通用审批页，query 固定带 `id`（合成 `businessId=apiCode:主键`）、`instanceId`、`taskId`、`type`（办理为可编辑类型，已办/抄送为只读类型）。审批页沿用 W1 的 `getApproveContext` 装载绑定、`approveForm.layout`、字段权限交集与失效字段跳过；顶部继续挂 `approvalButton` / `submitVerify` / `approvalRecord`，办理通过、驳回、退回走引擎既有 `completeTask` 链路，不另造办理 API。

审批人可填字段回写采用「办理提交前自动 patch + 页内显式保存」：在 `submitVerify` 确认办理前，审批页先调用已有 `POST /metabiz/workflow/approve/patch`，只写入当前节点 layout 中最终为 `editable`、且仍存在于最新已发布字段集、并通过字段权限校验的主表字段（含 ref 主键）；关联列表不回写。`patch` 须校验当前登录用户对该 `taskId` 确有待办（与 `workflow:task:edit` 同权），禁止无待办身份改业务行。`workflowGuard` 对常规 MetaBiz 写入口在 `waiting`/`finish` 仍拒绝；patch 走专用通道，不经 list/form 的 update Action。

`bizExt` 在 `workflowSubmit` 启动时按绑定的 `title_field` / `code_field` 从业务行取值，写入 `StartProcessDTO.bizExt`（`businessTitle` / `businessCode`），由引擎现有 LiteFlow 落 `flow_instance_biz_ext`，供待办/已办/抄送列表展示。字段编码用 MetaBiz `fieldCode`（驼峰）；缺字段或空值时该侧留空，不阻断启动。W2 补齐绑定对话框对 title/code 的必填或告警策略，并在联调时核对列表列能读到演示单的编码与标题。

重提与撤销不新增 MetaBiz 状态机：申请人在「我的单据」对进行中实例走平台已有 `PUT /workflow/instance/cancelProcessApply`（`businessId` 为合成串），引擎置 `cancel` 后由既有 `MetaWorkflowProcessListener` 把主行 `wf_status` 回写为 `cancel` 并清 `wf_instance_id`。退回由审批人在办理弹窗选择退回，监听回写 `back`。`draft` / `back` / `cancel` 下主表与子表锁解除，列表上同一 `workflowSubmit` 动作可再次提交；提交前仍校验无 `waiting` 进行中实例。管理员删实例继续走 `deleteInstance`：只把主行打回 `draft` 并清空实例字段，保留业务主行与子行。

### 6.2 涉及文件与接口

后端（在 W1 包上增量，不新开模块）：

| 点 | 路径 / 接口 | W2 动作 |
| --- | --- | --- |
| 可填回写 | `MetaWorkflowController` `POST /metabiz/workflow/approve/patch`（已有） | 补齐「当前用户对该 taskId 有待办」校验；办理前由前端先调 |
| 审批上下文 | `GET /metabiz/workflow/approve/context`（已有） | 按需带回当前节点 key / 可填字段集，供页头与 patch 白名单一致 |
| 提交 | `WorkflowSubmitActionHandler`（已有 bizExt 赋值） | 核对 title/code 空值与驼峰列映射；重提路径与锁条件回归 |
| 事件 | `MetaWorkflowProcessListener` | 确认 cancel / back / finish / delete 与 `wf_*` 回写一致，无需按 apiCode 分支 |
| 锁 | `WorkflowLockService` + `workflowGuard` | 保持；patch 专用通道登记豁免 |
| 平台撤销 | `FlwInstanceController` `PUT /workflow/instance/cancelProcessApply` | 直接复用，businessId 传合成串 |
| 平台办理 | 既有 completeTask / 退回接口 | 不改签名 |

前端：

| 点 | 路径 | W2 动作 |
| --- | --- | --- |
| 待办/已办/抄送/我的单据 | `plus-ui-6.X-Vue/src/views/workflow/task/*.vue` | 联调 `routerJump`；确认 MetaBiz 任务 `formPath` 进入审批页；我的单据「撤销」对合成 businessId 可用 |
| 跳转 | `api/workflow/workflowCommon` `routerJump` | 不改契约；核对 query 四元组 |
| 审批页 | `views/metabiz/approve/index.vue`、`components/metabiz/MetaApproveLayout.vue` | 办理确认前自动 `patchApproveFields`；只读 type 隐藏保存与可填控件；办结回调关页 |
| 绑定对话框 | `views/workflow/processDefinition/index.vue` 内 MetaBiz 绑定 | 暴露/校验 `titleField`、`codeField` |
| 列表提交 | `components/metabiz/MetaListPage.vue` | 重提按钮在 `draft/back/cancel` 可见；`waiting/finish` 不展示或禁用 |

数据读写：业务主表只经 patch 与 `ProcessEvent` 改 `wf_*` 及可填业务列；`flow_instance_biz_ext` 只在启动/恢复流程时由引擎写入；`meta_workflow` 仍是绑定与 `approveForm` 唯一配置源；不对 `flow_definition` 做结构变更（`form_path` 回写逻辑保持 W1）。

### 6.3 状态、锁与权限

主行 `wf_status` 与引擎实例状态对齐：`draft` → 提交 → `waiting` → 办理通过至结束 → `finish`；审批退回 → `back`；申请人撤销 → `cancel`；删实例 → `draft`（清 `wf_instance_id`，建议同时清 `wf_flow_code`）。`waiting`/`finish` 下 `workflowGuard` 拒绝主行与已发布关联子表的常规增删改；`back`/`cancel`/`draft` 解锁后可改可重提。`invalid`/`termination` 只读，不提供重提。

权限：任务列表与办理沿用 `workflow:task:list` / `workflow:task:edit`；绑定配置沿用 `workflow:definition:query|edit`；业务列表提交动作沿用对象 Action 权限。审批 layout 的 `hidden`/`readonly`/`editable` 与二期字段权限取更严，超管不绕过审批 `hidden`。撤销仅申请人侧「我的单据」入口（平台现有校验），不在审批页再造撤销按钮。

与 `form_path=/metabiz/approve/index` 的衔接：W1 已在绑定保存与流程发布时回写；W2 联调以任务行 `formPath` 为准，发现空或旧路径时回到绑定对话框触发 `syncFormPath`，不在任务查询里按 apiCode 改写路径。

### 6.4 验收标准（W2 实施后）

1. 用 `admin` 在「工作流演示(Meta)」对草稿单提交后，待办列表出现该单，业务标题/编码列能显示绑定字段映射值；点办理进入 `/metabiz/approve/index`，query 含合成 `id` 与 `taskId`。
2. 审批页改可填字段后点办理通过：库中业务列已更新，只读字段未变；无待办用户调 patch 被拒。
3. 两级都通过后主行 `finish`，主/子表常规改删被拒；已办可打开只读审批页，不可保存可填字段。
4. 退回后主行 `back`，列表可改子表并可再次提交；撤销后主行 `cancel`，同样可改可重提；删实例后主行 `draft`、实例字段清空，业务行与子行仍在。
5. 抄送列表若产生抄送任务，跳转同一审批页且为只读。全程无 Warm-Flow 内核改动，无按 `apiCode` 的运行时分支，`meta_workflow` 仍为绑定表。

## 7. W3 设计（variableFields 与条件网关）

本方案在维持 `meta_workflow`、不改 Warm-Flow 内核、运行时不按 `apiCode` 分支的前提下，把绑定上的 `variable_fields` 白名单落到流程实例变量，并约定设计器里条件网关写法。引擎侧条件求值能力以 Warm-Flow **2.1.1**（含 `warm-flow-plugin-modes-sb`）为准。W3 一期网关只用内置比较算子，不上 SpEL Bean。

### 7.1 变量写入

`meta_workflow.variable_fields` 存 JSON 字符串数组，元素仅为 MetaBiz **主表** `fieldCode`（驼峰）；配置与保存校验均拒绝子表字段与聚合表达式。`workflowSubmit`（及重提）在组装 `StartProcessDTO.variables` 时：始终放入 `apiCode`；再按白名单从当前主行快照取值；白名单中已从最新已发布字段集消失的编码跳过并打日志。需要「行数/合计」类条件时，由业务在主表冗余列维护，再把该列纳入白名单。

类型按字段 `dataType` 写入 Java 侧常见可比较类型：整数/长整/小数写入 Number（网关 `gt`/`lt` 等依赖数值比较）；布尔写入 Boolean；日期时间写入可被 `String.valueOf` 稳定表示的值或 epoch，与条件右值字面量约定一致；其余作字符串。变量名与 `fieldCode` 完全一致，网关表达式里的变量名必须同名（请假样例要求变量叫 `day`，MetaBiz 则直接用字段编码，例如 `amount`）。

启动链路：`StartProcessDTO.variables` → `StartPrepareRequestComponent` 放入上下文 → `startWorkFlow` / `startCompleteTask` 的 `command.setVariables`；若实例已存在而走恢复，`StartResumeComponent` 对实例做 `mergeVariable`。办理链路：`CompleteTaskDTO`/`CompleteTaskBo.variables` 在 `CompletePrepareComponent` 中与抄送、消息、弹窗选人结果一并合并后交给引擎；弹窗选人写入的是 `pass:nodeCode` / `back:nodeCode` 形式的办理人变量，与业务字段变量共用同一变量表。

### 7.2 条件网关写法

`flow_skip.skip_condition` 由表达式策略按**前缀**匹配（`ExpressionUtil.evalCondition`）：

内置比较策略（`ConditionStrategy*`，分隔符 `@@`）：`eq` / `ne` / `gt` / `ge` / `lt` / `le` / `like` / `notLike`。形态为 **`算子@@变量名|比较值`**，引擎用变量表中该键的字符串化值与 `|` 右侧比较；数值两侧均可解析为数字时走数值比较。官方演示与请假注释均为这一形态，例如 `gt@@day|3`、`lt@@day|3`、`eq@@veto|1`。

插件策略：`spel`（`ConditionStrategySpel`）对去掉类型前缀后的表达式做 SpEL 求值，结果须为 Boolean；`default`（`ConditionStrategyDefault`）先做变量占位替换再按 SpEL 求值。办理人表达式另有 `#{@bean.method(#var)}`、`${initiator}` 等，登记在 `flow_spel`（管理端「流程表达式」），与跳转条件不是同一配置面，但共用 SpEL 基础设施。

MetaBiz 绑定配置页只维护 `variableFields` 白名单与字段存在性告警；**网关线条上的 `skip_condition` 仍在 Warm-Flow 设计器绘制**，实施时在方案/培训里写明「变量名 = fieldCode」。绑定保存时可选做弱校验：解析本 `flow_code` 已发布定义上各 skip 中 `算子@@名|` 的变量名，对不在白名单且不是引擎保留键的名称给出告警列表，不阻断保存。

### 7.3 审批中改字段后变量是否刷新

`approve/patch` 只改业务表可填列，**不**在 patch 当时改写流程实例变量。每次办理 `completeTask` 时，审批页（或封装接口）按绑定 `variableFields` ∩ 当前节点最终可填且仍有效的字段，从主行最新值组装 `variables` 并入办理参数，与引擎合并策略一致，使后续网关读到办理瞬间的快照。仅只读展示、未进入可填白名单的字段不因办理而改写实例变量。重提（`draft`/`back`/`cancel` 再 `workflowSubmit`）重新按主行做整份白名单快照并 `mergeVariable`。

条件网关依赖「提交快照 + 每次办理时对白名单可填字段的增量合并」；设计流程时把会影响分支的字段放进 `variableFields`，并在需要中途改分支的节点上标为可填。

### 7.4 SpEL 与办理人表达式

W3 一期网关条件**只用**内置形态 `算子@@字段|值`（`eq`/`ne`/`gt`/`ge`/`lt`/`le`/`like`/`notLike`），不交付 MetaBiz 专用 SpEL Bean，也不在绑定或 `approveForm` 中接收自由 SpEL 字符串。引擎插件虽具备 `spel`/`default` 条件策略，本阶段流程设计约定不使用它们做业务分支。`flow_spel` 表与现有 `SpelRuleComponent` 仍仅服务于 Warm-Flow 节点**办理人**等平台既有配置，与 MetaBiz 变量白名单无关；MetaBiz 运行时不按 `apiCode` 切换表达式 Bean。

### 7.5 涉及落点与验收（实施时）

后端：`WorkflowSubmitActionHandler` 强化主表白名单与类型转换；审批办理前按 §7.3 合并变量；绑定保存校验拒绝非主表字段。前端：绑定对话框维护 `variableFields` 多选（仅已发布主表字段）。设计器：Warm-Flow 网关线填写 `gt@@amount|100` 这类条件。验收：对 `wfDemo` 增加金额分支演示流或临时定义，提交不同 `amount` 走不同节点；审批中改可填且在白名单的字段后再办理，后续网关读到新值；不在白名单的字段改了不影响变量。

## 8. 提交时选人与抄送（与 W2 同迭代）

列表「提交审批」今日只有确认框后直接 `workflowSubmit` → `startCompleteTask`（启动并自动办结首任务，消息类型写死站内信、无抄送、无弹窗选人）。本方案对齐请假等业务：先 `startWorkFlow` 拿到首个待办 `taskId`，再打开同一套 `submitVerify` 弹窗，由用户确认消息类型、附件、抄送、下一步审批人后调用 `completeTask`。列表提交**默认都开**该弹窗；本能力与 §6 待办联调在 **W2 同一迭代**交付。

### 8.1 复用方式

前端 `MetaListPage`（及表单上的同名动作）对 `handlerKey=workflowSubmit`：确认后调用后端「仅启动」接口（新建或扩展现有 metabiz workflow API，内部调 `WorkflowService.startWorkFlow`，写入与今日相同的 `businessId`、`flowCode`、`variables`、`bizExt`，**不**再调 `startCompleteTask`），返回 `taskId`（及 `instanceId`）；随即 `submitVerify.openDialog(taskId)`，`task-variables` 传入本次变量快照。弹窗内逻辑全部沿用 `plus-ui-6.X-Vue/src/components/Process/submitVerify.vue`：`getTask` 取当前任务与 `buttonList`；`getNextNodeList`（`POST /workflow/task/getNextNodeList`，body 含 `taskId` 与 `variables`）得到下一步中间节点列表；用户点提交则 `completeTask`，body 含 `taskId`、`message`、`messageType`、`fileId`、`flowCopyList`、`assigneeMap`、`variables`。成功回调刷新列表。审批页办理继续直接 `openDialog(route.taskId)`，与请假编辑页一致。

后端 `WorkflowSubmitActionHandler`（或并列 API）提供「仅启动」为主路径：列表/表单提交调用 `startWorkFlow` 后由前端打开 `submitVerify`。绑定级保留「一键 `startCompleteTask`」例外开关，**默认关闭**；仅显式开启时跳过弹窗、启动并自动办结首任务（消息类型仍按引擎默认站内信）。状态回写仍只靠 `ProcessEvent`；`workflowGuard` 在首任务尚未 complete、实例已 `waiting` 时即按 W1 锁行。

### 8.2 何时弹出选人、抄送、附件

是否展示不由 MetaBiz 按对象分支，而由**当前待办节点**扩展权限决定。`getTask` 经 `FlwNodeExtServiceImpl.parseNodeExt` 把节点 `ext` 解析为 `buttonList`（`ButtonPermissionVo`）；前端 `buttonObj[code]=show`。与提交弹窗相关的码在 `ButtonPermissionEnum`：`pop`（弹窗选人，默认关）、`copy`（抄送，默认开）、`file`（附件，默认开），以及委托/转办/退回/加签/减签/终止等办理期按钮。`pop=true` 且 `getNextNodeList` 返回非空中间节点时，必须为每个 `nodeCode` 选择审批人，写入 `assigneeMap[nodeCode]`（用户 ID 逗号串）；后端 `CompletePrepareComponent.setPopAssigneeMap` 转为 `pass:nodeCode` / `back:nodeCode` 办理人变量。下一步节点办理人权限范围来自节点配置的 `permissionFlag`（选人组件 `userIds` 受限名单）；未开 `pop` 时不展示选人，引擎按节点上配置的角色/用户/SpEL 办理人解析。

抄送：`buttonObj.copy` 为真时可选多人，提交体 `flowCopyList: [{userId,nickName}]`；`FlwTaskServiceImpl.setCopy` 落抄送历史并按消息类型通知。消息类型：`messageType` 字符串列表，`1` 站内信（组件里默认勾选且站内信禁用取消）、`2` 邮件、`3` 短信；`startCompleteTask` 今日写死仅站内信，改为弹窗后以用户勾选为准。附件：`file` 为真时 `fileId` 走现有上传组件。

流程设计约定：需要申请人指定下一办理人的节点，在 Warm-Flow 节点扩展里打开「是否弹窗选人」；仅固定角色办理则可保持关闭，弹窗仍可用于抄送与意见。MetaBiz 绑定页可只读提示「首节点/提交后第一待办是否开启 pop/copy」，不在运行时写死。

### 8.3 与 W2 的衔接

§6 的待办联调、办理前自动 patch、撤销重提仍成立。列表提交从静默 `startCompleteTask` 改为默认「启动 + `submitVerify`」，与审批页共用弹窗，在 W2 同一迭代内按序落地：先打通 `startWorkFlow` 返回给列表，再挂弹窗，再做办理前 patch 与变量合并。

