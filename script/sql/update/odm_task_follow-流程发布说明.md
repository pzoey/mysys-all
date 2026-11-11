# ODM 跟进流程 odm_task_follow 发布说明

本文件说明跟进流程的编码。不要手工向 `flow_definition`、`flow_node`、`flow_skip` 插入数据。

应用启动时 `OdmFollowFlowBootstrap` 会调用 `DefService.importDef` 和 `FlwDefinitionServiceImpl.publish` 发布 `odm_task_follow`。已发布且 `ext` 为 `odm-follow-graph:v1` 时不会再建第二条。也可以调用 `POST /odm/follow/bootstrapFlow`，权限为 `odm:follow:migrate`。只有 `upgrade=true` 才允许在图版本变化后导入新版本。设计器不再是发布的必经步骤。

## 必须遵守的编码

- 流程编码：`odm_task_follow`
- 执行节点编码：`odmFollowExecute`
- 验收节点编码：`odmFollowAccept`
- 业务表单路径：`/odm/follow-detail/:followId`

节点编码写错后，提交验收、验收通过、验收驳回和历史迁移都会找不到当前任务。

## 推荐结构

开始节点 → 执行节点（中间节点，`odmFollowExecute`）→ 验收节点（中间节点，`odmFollowAccept`）→ 结束节点。

开始执行、进入验收中仍是 ODM 业务按钮，不会推动流程节点。流程只在创建跟进时启动，并在提交验收、验收通过、验收驳回、取消时办理。

## 办理权限

现有请假等已发布流程没有留下可以直接照抄的 `permission_flag` 范本。`ry_workflow.sql` 对 `flow_node.permission_flag` 的注释是「权限类型:权限标识，可以多个，用@@隔开」，但不能据此伪造一套节点权限。

发布时按设计器惯例给执行节点、验收节点放置占位权限即可，例如 `${executor}`、`${acceptor}`。服务端启动时会写入变量 `executor`、`acceptor`、`pass:odmFollowAccept`。真正办理人在任务创建后由 `WorkflowService.updateAssignee` 校准为跟进的 `mainUserId` 或 `acceptUserId`。

如果发布后出现「当前用户不是办理人」一类错误，先确认节点编码是否正确，再检查设计器里该节点的权限占位是否阻止了已校准办理人，而不是改业务代码绕过校验。

## 操作顺序

1. 执行 `update_odm_sales_order_ddl.sql`、`update_odm_sales_order_menu.sql`、`update_odm_follow_workflow.sql`。
2. 重启后端，确认菜单和权限生效。
3. 在流程设计器创建并发布 `odm_task_follow`。
4. 使用具备 `odm:follow:migrate` 权限的账号，在跟进列表执行「迁移历史跟进流程」。
5. 再验证新建跟进、提交验收、驳回和我的待办。

未发布流程定义前，新建跟进会因为启动流程失败而整单回滚，这是预期行为。
