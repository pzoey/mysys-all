# ODM 跟进流程自动初始化方案

日期：2026-11-11。引擎版本 `io.github.sgs98:warm-flow-*:2.1.1`，表结构以 `script/sql/ry_workflow.sql` 为准。实体在依赖包 `org.dromara.warm.flow.orm.entity`，本仓库没有再包一层。结论来自 `DefService`、`DefServiceImpl`、`FlwDefinitionServiceImpl` 和 `OdmFollowWorkflowHelper` 的代码，没有在测试库执行过发布。

## 选定做法

跟进流程 `odm_task_follow` 由 `ruoyi-odm` 里的一个初始化类在应用启动时补齐，并提供一个手动入口重复调用。初始化类组装 `org.dromara.warm.flow.core.dto.DefJson`，调用 `DefService.importDef` 写入定义、节点和跳转，再调用 `org.dromara.workflow.service.impl.FlwDefinitionServiceImpl.publish` 发布。

已经存在一条已发布定义，且 `flow_definition.ext` 等于本图版本号时，方法直接返回。重复启动不会再建第二条已发布流程。

节点编码与 `OdmFollowWorkflowHelper` 保持一致：执行节点 `odmFollowExecute`，验收节点 `odmFollowAccept`。业务监听继续用现有的 `OdmFollowWorkflowListener`，不往 `flow_node.listener_path` 里写类名。

`script/sql/update/odm_task_follow-流程发布说明.md` 里的编码和变量仍然有效。初始化程序按这些编码调用引擎，发布步骤不再打开设计器。

## 引擎里实际能用的接口

定义控制器是 `org.dromara.workflow.controller.FlwDefinitionController`，前缀 `/workflow/definition`。

| 动作 | 入口 | 引擎方法 | 权限 |
|---|---|---|---|
| 保存定义头 | `POST /workflow/definition` | `DefService.checkAndSave` | `workflow:definition:add` |
| 导入整张图 | `POST /workflow/definition/importDef` | `FlwDefinitionServiceImpl.importJson` → `DefService.importDef` | `workflow:definition:import` |
| 设计器保存 | `POST /warm-flow/save-json` | `DefService.saveDef(DefJson, boolean)` | 设计器自身的登录态 |
| 发布 | `PUT /workflow/definition/publish/{id}` | `FlwDefinitionServiceImpl.publish` → `DefService.publish` | `workflow:definition:publish` |
| 激活或挂起 | `PUT /workflow/definition/active/{id}?active=` | `DefService.active` / `unActive` | `workflow:definition:active` |

初始化走 Java 调用，不走 HTTP，这样不依赖当前登录人是否具备 `workflow:definition:publish`。类写在 `org.dromara.odm.workflow`，注入 `FlwDefinitionServiceImpl` 和 `DefService`（`FlowEngine.defService()`）。

`checkAndSave` 只插入 `flow_definition`，不写节点。`DefService.publish` 在节点为空时抛出「未绘制流程图，不可发布」。所以初始化必须走 `importDef` 或 `saveDef`，不能只插入定义头。

`importDef` 的实现是 `DefJson.copyDef`，再 `FlowConfigUtil.structureFlow`，然后 `insertFlow`。`insertFlow` 用 `getNewVersion` 写版本号，`save` 定义行，`saveGraph` 批量插入 `flow_node` 和 `flow_skip`。它不把 `is_publish` 改成 1。发布是下一步。

`saveDef` 在定义已经发布或失效时直接拒绝修改，提示先复制新版本。新建时也会 `checkFlowLegal` 再 `saveGraph`。初始化和升级都用 `importDef` 产生新版本，不调用 `saveDef` 去改已发布行。

## 发布时写什么

`FlwDefinitionServiceImpl.publish` 先按 `definition_id` 读 `flow_node`。中间节点里，除申请人节点以外，`permission_flag` 为空就抛「节点【名称】未配置办理人」。申请人节点是 `FlwCommonServiceImpl.applyNodeCode`：`FlowEngine.nodeService().getFirstBetweenNode` 的第一个中间节点。本图里第一个中间节点是 `odmFollowExecute`，验收节点必须带 `permission_flag`。

通过这层检查后，`DefService.publish` 做这些事：

1. 节点列表为空则拒绝发布。
2. `checkFlowLegal`：流程编码和名称不能空；跳转必须能挂回节点；再调用 `FlowConfigUtil.validateGraph`。开始节点和中间节点没有出边时，校验文案是「开始或者中间节点必须画跳转线」。
3. `FlowConfigUtil.validateEventCapability`。本图没有事件节点，这项可以通过。
4. 同一个 `flow_code` 下，其他已发布定义如果已有流程实例，`is_publish` 改为 9；如果没有实例，改为 0。
5. 当前定义 `is_publish` 改为 1。`activity_status` 仍用插入时的默认值 1（激活）。发布不增加 `version`。

`StartPrepareInstanceComponent` 启动时调用 `DefService.getPublishByFlowCode`。该方法按 `flow_code` 加 `is_publish = 1` 做 `getOne`。同编码同时有两条已发布记录时，启动会不确定甚至报错。初始化只通过 `publish()` 切换旧版本，保证发布后只有一条 `is_publish = 1`。

`flow_definition` 上没有 `(flow_code, version, is_publish)` 唯一索引。去重不能靠数据库约束，要靠初始化类先查询再决定是否 `importDef`。

## 表和字段

初始化会写入下面三张表。字段名来自 `script/sql/ry_workflow.sql`。

`flow_definition`：`flow_code`、`flow_name`、`model_value`、`version`、`is_publish`、`form_custom`、`form_path`、`activity_status`、`ext`、`del_flag`、`tenant_id`。`category`、`listener_type`、`listener_path` 本流程留空。`model_value` 用默认 `CLASSICS`。`form_custom` 为 `Y`。`form_path` 为 `/odm/follow-detail/:followId`，长度在 `varchar(100)` 以内。

`flow_node`：`node_type`、`definition_id`、`node_code`、`node_name`、`permission_flag`、`node_ratio`、`form_custom`、`form_path`。`node_type` 的键是 `NodeType`：开始 0、中间 1、结束 2。`node_ratio` 空着时引擎 `normalizeNodeRatios` 会写成 `0`。

`flow_skip`：`definition_id`、`now_node_code`、`now_node_type`、`next_node_code`、`next_node_type`、`skip_name`、`skip_type`。`SkipType.PASS` 的键是字符串 `PASS`。本图只画通过边。驳回不依赖一条 `REJECT` 跳转：`OdmFollowWorkflowHelper.rejectToExecute` 调用 `workflowService.backProcess(taskId, NODE_EXECUTE, message, null)`，`FlwTaskServiceImpl.backProcess` 把目标编码放进 `RejectCommand.targetNodeCode`。

运行之后才会出现 `flow_instance`、`flow_task`、`flow_user`、`flow_his_task`、`flow_instance_biz_ext`。初始化不插入这些表。

本仓库的 `flow_skip` 建表语句没有 `node_id`。引擎 JAR 里的 `FlowSkip` 带这个属性。初始化走 `saveGraph`，由引擎按当前库的映射写入，不手写 INSERT。

## 跟进这张图

图版本写在 `flow_definition.ext`，固定字符串 `odm-follow-graph:v1`。以后节点或办理人占位有变，把版本改成 `v2`，升级入口才会再导入一版。

| 节点编码 | node_type | 名称 | permission_flag | 出边 |
|---|---|---|---|---|
| `start` | 0 | 开始 | 空 | PASS 到 `odmFollowExecute` |
| `odmFollowExecute` | 1 | 执行 | `${executor}` | PASS 到 `odmFollowAccept` |
| `odmFollowAccept` | 1 | 验收 | `${acceptor}` | PASS 到 `end` |
| `end` | 2 | 结束 | 空 | 无 |

`${executor}` 和 `${acceptor}` 以 `$` 开头。`TaskAssigneeEnum.isSpelExpression` 会把这种值当成表达式，而 `FlwTaskAssigneeServiceImpl.convertPermissions` 对表达式分支返回空列表。真正的办理人不是靠这个占位解析出来的。`OdmFollowWorkflowHelper.startForFollow` 在 `startWorkFlow` 返回后立刻 `updateAssignee`，`FlwTaskServiceImpl.updateAssignee` 删掉该任务的 `flow_user` 再插入 `type = 1`、`processed_by = 用户 ID`。提交验收进入验收节点时，`OdmFollowWorkflowListener` 再按 `acceptUserId` 校准一次。

占位仍然要写上。验收节点是第二个中间节点，不是申请人节点，`permission_flag` 为空时 `FlwDefinitionServiceImpl.publish` 会拒绝发布。

启动变量保持现有代码：`executor` 为执行人，`acceptor` 和 `pass:odmFollowAccept` 为验收人。`WorkflowGlobalListener.assignment` 在通过时如果变量里有 `pass:节点编码`，会把下一节点的办理人改成这个值，随后业务监听里的 `updateAssignee` 再对齐到 `accept_user_id`。

定义级和节点级的 `listener_type`、`listener_path` 留空。跟进状态回写已经在 `OdmFollowWorkflowListener`：条件是 `#processEvent.flowCode eq 'odm_task_follow'`。事件由 `WorkflowGlobalListener.finish` 经 `FlowProcessEventHandler` 发出。

## 初始化步骤

类名建议 `org.dromara.odm.workflow.OdmFollowFlowBootstrap`。

1. `DefService.getPublishByFlowCode("odm_task_follow")`。
2. 若返回非空，读取该定义的节点。同时存在 `odmFollowExecute` 和 `odmFollowAccept`，并且 `ext` 等于当前图版本，直接返回。
3. 已发布但节点编码不对，或 `ext` 不是当前图版本：默认参数下抛出明确异常并记日志，不自动覆盖。升级要显式传入升级标记。
4. 没有已发布定义时，组装 `DefJson`：`flowCode = odm_task_follow`，`flowName = ODM线索任务跟进`，`modelValue = CLASSICS`，`formCustom = Y`，`formPath = /odm/follow-detail/:followId`，`ext = odm-follow-graph:v1`，`isPublish` 不设为 1。`nodeList` 按上一节四节点和三条 PASS 跳转填写，跳转放在对应 `NodeJson.skipList`。
5. `DefService.importDef(defJson)`。版本号由 `getNewVersion` 生成：同编码已有数字版本时取最大值加 1，没有则为 `1`。
6. `FlwDefinitionServiceImpl.publish(新定义 id)`。
7. 再查一次 `getPublishByFlowCode`，确认 `is_publish = 1` 且两个业务节点都在。

`ApplicationRunner` 调用第 1 到第 7 步，且不带升级标记。失败只打错误日志，不让整个应用起不来。未发布时新建跟进仍会按现有逻辑回滚，日志里要能看到初始化失败原因。

手动入口放在跟进控制器旁：`POST /odm/follow/bootstrapFlow`，权限沿用 `odm:follow:migrate`。查询参数 `upgrade=true` 时允许在 `ext` 版本变化后导入新版本并发布。同一个 `ext` 重复调用仍然直接返回。

升级时 `publish` 会把旧的已发布定义改成 9 或 0。已经跑着的 `flow_instance.definition_id` 仍指向旧定义，不受新版本影响。新的跟进走新的已发布定义。旧实例不要用删除定义的方式清理，`DefServiceImpl.removeDef` 在定义已经有过审批任务时会拒绝。

历史跟进仍用现有 `POST /odm/follow/migrateWorkflow`。`OdmFollowWorkflowHelper.migrateOne` 已有实例不会再次 `startWorkFlow`。

## 和业务状态的对应

创建跟进：`startForFollow` 启动流程，当前节点停在 `odmFollowExecute`，办理人改为 `main_user_id`，`wf_status` 写成待审。

提交验收：`completeCurrentNode(..., NODE_EXECUTE, ...)`，流程进入 `odmFollowAccept`，办理人改为 `accept_user_id`。

验收通过：在验收节点办理通过，流程进入 `end`。`OdmFollowWorkflowListener` 回写执行状态和 `accept_time`。

驳回：`backProcess` 回到 `odmFollowExecute`。

取消：`cancelProcessApply`。

待办查询 `FlwTaskMapper.getListRunTask` 用 `flow_user.processed_by` 等于当前用户，且 `flow_user.type` 为 1、2、3，实例状态为待审。`updateAssignee` 写入的就是这个 `processed_by`。所以待办名单和业务单据上的执行人、验收人一致，前提是这两个用户 ID 在 `sys_user` 里真实存在。

## 部署和升级

1. 目标库先执行已有的 `script/sql/update/update_odm_sales_order_ddl.sql`、`update_odm_sales_order_menu.sql`、`update_odm_follow_workflow.sql`。前两个补 `wf_instance_id`、`wf_flow_code`、`wf_status` 和菜单，最后一个只补 `odm:follow:migrate` 菜单，不插入流程表。
2. 部署带 `OdmFollowFlowBootstrap` 的版本并重启。看日志里的发布结果，或调用 `POST /odm/follow/bootstrapFlow`。
3. 用执行人账号新建一条跟进，确认「我的待办」出现该任务，表单路径能打开跟进详情。
4. 执行人提交验收，验收人账号在待办中通过，再准备一条做驳回。核对 `odm_task_follow.wf_status`、`exec_status` 和待办是否同时变化。
5. 需要改节点时，修改初始化类里的图和 `ext` 版本，调用 `bootstrapFlow?upgrade=true`。调用前确认没有人依赖旧节点编码。业务代码里的 `NODE_EXECUTE`、`NODE_ACCEPT` 若一起改，历史运行中的实例要单独处理，升级程序不会改它们的 `node_code`。
6. 回退方式是再发布一版已知可用的图，把 `ext` 设回该图的版本号。不要直接把 `is_publish` 改回 1，否则会留下两条已发布定义。

## 限制

`getPublishByFlowCode` 是 `getOne`。初始化若绕过 `publish()` 自行把多行更新为已发布，启动阶段的行为就不确定。因此发布必须调用 `FlwDefinitionServiceImpl.publish`。

设计器 JSON 里的坐标、颜色不是启动条件。`importDef` 不要求 `coordinate`。流程图在设计器里的位置可能不美观，办理逻辑不受影响。需要好看的图时，再在设计器里打开已发布定义查看；已发布行不能直接 `saveDef`，要按引擎提示复制后再改，那一次改动会形成新的未发布版本，仍要用发布接口切过去。

本方案只覆盖 `odm_task_follow` 这一条固定流程。其他业务对象要流程时，按同样的 `DefJson` 和 `ext` 版本另写一个初始化方法，不抽公共流程引擎。
