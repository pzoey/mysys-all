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

本方案在不改 Warm-Flow 内核与流程定义结构、不按 `apiCode` 在通用运行时堆分支的前提下，把流程接到 MetaBiz 的 meta 发布模型与 Handler 扩展点上。引擎 `business_id` 固定为 `apiCode + ':' + 记录主键`；启动与首节点办理走 `WorkflowService.startCompleteTask`；状态变更只消费 `ProcessEvent` / `ProcessDeleteEvent`。

**流程与业务对象的绑定入口在 Warm-Flow 审批定义侧**：配置/发布流程定义时选择 MetaBiz `apiCode`；一个 `flowCode` 绑定且仅绑定一个 `apiCode`；同一 `apiCode` 允许被多个 `flowCode` 绑定（一对象多流程）。对象设计器不提供「选 flowCode」作为主入口。绑定落库仍写入该对象当前草稿对应的 `meta_workflow` 行（`flow_code` + `api_code` 语义由对象版本承载），随对象草稿保存与发布生效；对 `flow_definition` **只在对象发布（或绑定确认发布）时回写 `form_path=/metabiz/approve/index`**，不把 `approveForm` 塞进定义表 ext/def_config/节点 ext。通用审批页路径固定为 `/metabiz/approve/index`。

对象常规表单的 `meta_view.layout_json` 与审批侧 `approveForm.layout` 共用 L1 **可视化拖拽布局设计器**与同一套运行时渲染组件；审批布局在相同节点上再标注 `mode`（`hidden` / `readonly` / `editable`）。主表 ref、关联列表一期只读、以及 `waiting`/`finish` 主表与子表锁写等规则仍按下文执行。

### 2.1 统一审批列与 Schema 补列

凡启用流程的对象，业务物理表强制具备下列三列（列名固定，不按对象改名）：

| 列名 | 类型建议 | 含义 |
| --- | --- | --- |
| `wf_status` | `varchar(32)` | 审批状态，取值对齐 `BusinessStatusEnum`：`draft` / `waiting` / `finish` / `back` / `cancel` / `invalid` / `termination`；未发起过流程时为 `draft` |
| `wf_flow_code` | `varchar(64)` | 当前（或最近一次）关联的流程编码 |
| `wf_instance_id` | `bigint` | 当前进行中实例 ID；无进行中实例时为空 |

对象在设计器勾选启用流程、或保存含流程绑定的草稿时，经 Schema Manager 比对物理表：缺列则生成 DDL 计划（ADD COLUMN），人工确认执行后再允许发布启用。禁止静默改表。这三列同时进入该对象已发布字段清单（可 `listShow`，默认表单区按审批布局控制显隐），与业务启停字段（如 `status`）互不占用。

主记录锁写规则固定：`wf_status` 为 `waiting` 或 `finish` 时，常规 MetaBiz 对该主行的增删改拒绝；`back` / `cancel` / `draft` 允许修改后再次提交；`invalid` / `termination` 只读。列表与常规表单在锁定态隐藏编辑入口。子表与关联列表的锁写与主记录同一套状态规则，见 2.5、2.6。

### 2.2 共用拖拽布局模型

布局 JSON 统一为「页面 → 区块 → Tab → 分组 → 字段或关联列表」树。对象表单写入 `meta_view.layout_json`（`viewType` 为 form/detail 等既有约定）；审批写入 `meta_workflow.approve_form` 内各节点的 `layout`。二者结构同构，差异仅在于审批节点上的字段/关联带 `mode`（及可选 `required`），对象表单布局不写审批 `mode`。

对象表单 `layout_json` 示例：

```json
{
  "version": 1,
  "blocks": [
    {
      "key": "main",
      "title": "基本信息",
      "tabs": [
        {
          "key": "base",
          "title": "主档",
          "groups": [
            {
              "key": "g1",
              "title": "标识",
              "items": [
                { "type": "field", "fieldCode": "itemCode" },
                { "type": "field", "fieldCode": "itemName" },
                { "type": "field", "fieldCode": "groupId" }
              ]
            },
            {
              "key": "g2",
              "title": "金额",
              "items": [
                { "type": "field", "fieldCode": "amount" },
                { "type": "field", "fieldCode": "currency" },
                { "type": "field", "fieldCode": "remark" }
              ]
            }
          ]
        },
        {
          "key": "bom",
          "title": "BOM",
          "groups": [
            {
              "key": "g_bom",
              "title": "明细",
              "items": [
                { "type": "relation", "relationCode": "bomLines" }
              ]
            }
          ]
        }
      ]
    }
  ]
}
```

设计器组件（建议挂在对象设计器内「布局」页签，流程页签复用同一组件）提供：从本版本字段/关联面板拖入画布、调整区块与 Tab 顺序、分组折叠标题、删除未使用项。未放入布局树的字段在对象表单按既有兜底策略处理（可继续用二期默认列表/表单显隐）；审批侧未出现在布局中的字段视为不展示（等价 `hidden`）。

### 2.3 版本化多流程绑定：`meta_workflow`（审批定义选对象）

审批配置的唯一存贮仍是 meta 版本子表 **`meta_workflow`**：按对象 `version_id` 归属，**一对象版本下多行，一行对应一个 `flowCode`**（故同一 `apiCode` 可挂多流程；每个 `flowCode` 只对应一个 `apiCode`）。行内持有 `approveForm`（布局 + mode）、标题字段、变量白名单等。

绑定与审批表单的配置入口：在 Warm-Flow **审批定义**（流程定义编辑/扩展配置）中选择已发布或可草稿编辑的 MetaBiz `apiCode`；选定后打开/跳转到该对象的审批表单布局编辑（复用 L1 拖拽组件，并提供 mode 标注）。也可从对象设计器「流程」页签查看本对象已绑定的 `flowCode` 列表并跳转编辑 `approveForm`，但**新增绑定以审批定义侧选对象为准**。改动写入该对象草稿的 `meta_workflow`，须对象「保存草稿 → 发布」后运行时才生效。Warm-Flow 只维护流程图与办理人；不把 `approveForm` 写入 `flow_definition` 的 ext/def_config/节点 ext。

行级属性示意：

| 列/属性 | 含义 |
| --- | --- |
| `workflow_id` | 主键 |
| `version_id` | 所属 meta 版本 |
| `binding_id` | 绑定稳定键 |
| `enabled` | 是否启用 |
| `flow_code` | Warm-Flow 已发布编码，同版本内唯一 |
| `title_field` / `code_field` | 映射 `flow_instance_biz_ext` |
| `variable_fields` | 提交写入流程变量的字段白名单 |
| `approve_form` | 审批表单 JSON（布局 + mode，见下） |
| `remark` | 备注 |

`approve_form` 示例：在共用 `layout` 树上为字段/关联标注 mode；`default` 为节点回落，`nodes.{nodeCode}` 覆盖当前任务节点。可从对象 `layout_json` 一键复制为审批初始布局，再改 mode。

```json
{
  "bindingId": "bind_price_approve",
  "enabled": true,
  "flowCode": "item_price_approve",
  "titleField": "itemName",
  "codeField": "itemCode",
  "variableFields": ["amount", "currency", "groupId"],
  "approveForm": {
    "default": {
      "layout": {
        "version": 1,
        "blocks": [
          {
            "key": "main",
            "title": "审批信息",
            "tabs": [
              {
                "key": "base",
                "title": "主档",
                "groups": [
                  {
                    "key": "g1",
                    "title": "标识",
                    "items": [
                      { "type": "field", "fieldCode": "itemCode", "mode": "readonly" },
                      { "type": "field", "fieldCode": "itemName", "mode": "readonly" },
                      { "type": "field", "fieldCode": "groupId", "mode": "editable", "required": true },
                      { "type": "field", "fieldCode": "amount", "mode": "editable", "required": true },
                      { "type": "field", "fieldCode": "remark", "mode": "editable", "required": false }
                    ]
                  }
                ]
              },
              {
                "key": "bom",
                "title": "BOM",
                "groups": [
                  {
                    "key": "g_bom",
                    "title": "明细",
                    "items": [
                      { "type": "relation", "relationCode": "bomLines", "mode": "readonly" }
                    ]
                  }
                ]
              }
            ]
          }
        ]
      }
    },
    "nodes": {
      "managerApprove": {
        "layout": {
          "version": 1,
          "blocks": [
            {
              "key": "main",
              "title": "审批信息",
              "tabs": [
                {
                  "key": "base",
                  "title": "主档",
                  "groups": [
                    {
                      "key": "g1",
                      "title": "标识",
                      "items": [
                        { "type": "field", "fieldCode": "itemCode", "mode": "readonly" },
                        { "type": "field", "fieldCode": "groupId", "mode": "readonly" },
                        { "type": "field", "fieldCode": "amount", "mode": "readonly" },
                        { "type": "field", "fieldCode": "remark", "mode": "readonly" }
                      ]
                    }
                  ]
                },
                {
                  "key": "bom",
                  "title": "BOM",
                  "groups": [
                    {
                      "key": "g_bom",
                      "title": "明细",
                      "items": [
                        { "type": "relation", "relationCode": "bomLines", "mode": "readonly" }
                      ]
                    }
                  ]
                }
              ]
            }
          ]
        }
      }
    }
  }
}
```

字段 `mode` 仅允许 `hidden` / `readonly` / `editable`；关联列表一期仅允许 `hidden` / `readonly`，渲染复用 `MetaRelatedList`，审批页内不增删改子行。未出现在该节点 `layout` 中的字段/关联视为 `hidden`。

主表 ref（`widget=metaPicker` 或声明 `refApiCode`）：**readonly** 显示关联 Label；**editable** 使用二期 `MetaPicker`。可填回写白名单包含 ref 主键；校验目标对象已发布且所选行在当前用户对该目标的记录范围内。

发布校验：`flowCode` 已发布且同版本唯一；`layout` 内 `fieldCode` / `relationCode` 属于本版本；ref 的 `refApiCode` 已发布；审批 `layout` 合法；一期关联无 `editable`。

同一对象可有多条启用绑定（多个 `flowCode` → 同一 `apiCode`）。提交时仍由业务 Action（`handlerKey=workflowSubmit` + `extJson.flowCode` 或 `bindingId`）指定走哪一条已绑定流程；`flowCode` 必须已在该对象已发布的 `meta_workflow` 中且 `enabled`。同一业务行同时最多一个进行中实例；仅 `draft` / `back` / `cancel` 可启动。`finish` 保留 `wf_flow_code` 与最后 `wf_instance_id`；`back` / `cancel` 清空 `wf_instance_id`、保留 `wf_flow_code`。

对象发布成功后，按本版本启用行的 `flow_code` 自动把对应 `flow_definition.form_path` 写成 `/metabiz/approve/index`，除此不改 Warm-Flow 定义。

### 2.4 Action 提交审批

通用 Handler `workflowSubmit`：按 Action 的 `flowCode` 加载已发布 `meta_workflow` 行 → 加载主行 → 校验无进行中实例且状态允许 → `StartProcessDTO`（`businessId=apiCode:主键`，变量含 `apiCode` 与 `variableFields` 快照含 ref 主键，`bizExt` 用 title/code）→ `startCompleteTask`。`wf_*` 以 `ProcessEvent`（`submit=true`）回写为准。

### 2.5 状态同步与删实例

单一 `@EventListener` 消费 `ProcessEvent` / `ProcessDeleteEvent`：能解析 `apiCode:id` 且存在已发布 `meta_workflow` 才处理。更新 `wf_status` 与 `wf_flow_code` / `wf_instance_id`；禁止按 `apiCode` 分支。删实例只把主行置 `draft` 并清空 `wf_instance_id`（建议同时清空 `wf_flow_code`），不删业务主行与子表行。

### 2.6 记录锁（workflowGuard，主表与子表一致）

启用流程时挂上 `workflowGuard`。主行 `wf_status ∈ {waiting, finish}` 时：拒绝主行常规 update/delete；对该主行下经 `meta_relation` 定位的关联/子表行的 create/update/delete 一并拒绝。`back` / `cancel` / `draft` 下子表恢复可维护。审批办理对主表可填字段（含 ref）的回写走专用通道，须校验当前用户确有对应待办。

### 2.7 通用审批页与布局渲染

仅保留 `plus-ui-6.X-Vue/src/views/metabiz/approve/index.vue`。顶部复用 `ApprovalButton` / `SubmitVerify` / `ApprovalRecord`；下方用与对象表单相同的布局渲染组件，输入为当前节点 `approveForm` 的 `layout`（解析 mode 后）。对象业务页的 `MetaFormHost` 等同理消费 `layout_json`。禁止再为单对象/单流程做模板页。

路由 query：`id`（合成 `businessId`）、`instanceId`、`type`、`taskId`。按 `wf_flow_code` 取绑定，再取 `nodes[nodeCode]` 或 `default` 的 `layout`。

**权限合并（取更严）：** 遍历 layout 中的 field/relation → 得到审批 `mode` → 与二期字段权限交集（隐藏优先，其次只读，两侧可编辑才可编辑；`required` 仅在最终可编辑时生效）。关联列表一期只按 JSON 显隐。超管也不绕过审批 layout 中的 `hidden`。

`type=approval` 办理通过时，将本节点最终为 `editable` 的主表字段（含 ref）白名单回写后 complete；关联列表不回写。`type=view` 全部只读。发起人在 `back`/`cancel` 下走常规业务页（对象 layout）修改后再 Action 重提。待办等继续 `routerJump`。

### 2.8 条件分支

提交时只把该行 `variableFields` 写入流程变量。网关 SpEL 读变量。若需服务端再取数，只允许一个通用 SpEL Bean，且 `fieldCode` ∈ 该行 `variableFields`。

## 3. 边界与分期

不替换 Warm-Flow 设计器。审批 JSON 只存 `meta_workflow`；对 `flow_definition` 仅写 `form_path`。拖拽布局是相对二期「手写/种子 layout_json」的**新增能力**：设计器组件与对象表单消费、审批页消费必须共用，避免两套布局模型。主行 `waiting`/`finish` 时主表与关联子表一并锁写；一期审批内关联列表只读。多租户沿用现有能力。

拖拽设计器工作量独立且偏前端，推荐与工作流接入拆期，避免 W1 同时承载「布局画布 + 流程绑定 + 事件锁 + 审批页」导致周期过长。若强制并入 W1，须按 L1+W1 合计估时，发布与联调窗口会明显拉长。

| 期次 | 内容 |
| --- | --- |
| **L1** | **已实施**：共用拖拽布局设计器组件；对象设计器字段拖拽排序 +「布局」页签维护 `meta_view.layout_json`；业务表单/详情用统一渲染组件消费该 JSON；兼容二期已有 layout 结构；为 W1 approveForm.layout 预留 mode 扩展位 |
| **W1** | `meta_workflow`；Warm-Flow 审批定义选 `apiCode` 完成绑定；approveForm 复用 L1 布局组件并标 mode（可从对象 layout 复制）；对象设计器「流程」页签只读/跳转编辑；Schema 补 `wf_*`；`workflowSubmit`；事件回写与删实例只改状态；`workflowGuard` 主表+子表锁；通用审批页按 layout 渲染（ref Label/MetaPicker、关联只读）；发布只写 `form_path`；字段权限与 mode 合并；ref 校验 |
| **W2** | 待办/已办/抄送联调；办理时主表可填（含 ref）回写；bizExt；重提与撤销 |
| **W3** | `variableFields` 与条件网关；可选通用 SpEL Bean |

## 4. 风险

合成 `businessId` 与请假纯数字主键并存，监听器须先解析。同行仅一进行中实例。发布改绑定/布局不影响在途实例。子表锁依赖关联键识别完整。审批回写通道须校验待办归属。拖拽设计器与运行时渲染若分叉，会出现「设计器能摆、页面对不上」；L1 必须先打通对象表单闭环再挂审批。对象 layout 与审批 layout 复制后双份维护，改字段编码时两处都要过发布校验。条件变量是提交快照。

## 5. 待 Tom 决策

1. 审批定义侧选择 `apiCode` 时，若目标对象仅有已发布版本、无草稿：是自动 `ensureDraft` 再写 `meta_workflow`，还是要求用户先到对象设计器建草稿。  
2. 一个 `flowCode` 更换绑定的 `apiCode`（改绑）时，在途实例是否一律禁止改绑，仅允许未发布定义修改。
