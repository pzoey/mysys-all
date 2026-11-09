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

本方案在不改 Warm-Flow 内核与流程定义结构、不按 `apiCode` 在通用运行时堆分支的前提下，把流程接到 MetaBiz 运行时与 Handler 扩展点上。引擎 `business_id` 固定为 `apiCode + ':' + 记录主键`；启动与首节点办理走 `WorkflowService.startCompleteTask`；状态变更只消费 `ProcessEvent` / `ProcessDeleteEvent`。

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

`workflowSubmit`：按 Action 的 `flowCode` 读 `meta_workflow` → 用行内 `api_code` 加载业务主行 → 校验无进行中实例且 `wf_status` 允许 → `StartProcessDTO`（`businessId=apiCode:主键`，变量含 `apiCode` 与有效 `variableFields` 快照，`bizExt` 用 title/code）→ `startCompleteTask`。`wf_*` 以 `ProcessEvent`（`submit=true`）回写为准。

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

提交时写入仍有效的 `variableFields`。网关 SpEL 读变量。可选一个通用 SpEL Bean，且 `fieldCode` ∈ 该绑定白名单并存在于最新已发布字段。

## 3. 边界与分期

不替换 Warm-Flow 设计器。`approveForm` 只存 `meta_workflow`（按 `flow_code`），不进对象版本包；对象设计器草稿/发布/回滚范围不含审批绑定。对 `flow_definition` 仅回写 `form_path`。L1 布局组件已实施并复用于审批。主行 `waiting`/`finish` 时主表与关联子表一并锁写；一期审批内关联列表只读。

| 期次 | 内容 |
| --- | --- |
| **L1** | **已实施**：对象设计器字段排序 + 布局设计器；`layout_json`；运行时 `MetaFormLayout`；为审批 `fieldModes` 预留扩展 |
| **W1** | **已实施**（2026-11-09）：`meta_workflow`（按 `flow_code`）；审批定义选 `apiCode`（忽略对象草稿态，apiCode 创建后不可改）；approveForm 复用 L1 组件；绑定保存/流程发布时写 `form_path`；Schema 补 `wf_*`（出计划、人工确认后执行）；失效字段配置告警 + 运行跳过；`workflowSubmit`；事件回写与删实例只改状态；`workflowGuard`；通用审批页 |
| **W2** | 待办/已办/抄送联调；办理可填回写；bizExt；重提与撤销 |
| **W3** | `variableFields` 与条件网关；可选 SpEL Bean |

## 4. 风险

合成 `businessId` 与请假纯数字主键并存。同行仅一进行中实例。审批 layout 与对象已发布字段可能短暂不一致：依赖「配置告警 + 运行跳过」，避免因对象删字段导致审批页整页失败，但审批人可能看不到仍留在 JSON 里的旧项。子表锁依赖最新已发布关联定义。审批回写须校验待办归属。条件变量是提交快照。`apiCode` 不可改绑意味着建错对象只能停用/重建流程定义，历史实例仍指向原 `businessId` 前缀。

## 5. 待 Tom 决策

无。
