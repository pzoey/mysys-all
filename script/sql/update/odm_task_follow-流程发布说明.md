# ODM 跟进流程 odm_task_follow 发布说明

本文件说明跟进流程的编码。不要手工向 `flow_definition`、`flow_node`、`flow_skip` 插入数据。

应用启动时 `OdmFollowFlowBootstrap` 会调用 `DefService.importDef` 和 `FlwDefinitionServiceImpl.publish` 发布 `odm_task_follow`。已发布且 `ext` 为 `odm-follow-graph:v1`，定义/业务节点表单路径、节点类型、办理人占位和三条通过连线均匹配时，不会再建第二条。也可以调用 `POST /odm/follow/bootstrapFlow`，权限为 `odm:follow:migrate`。只有 `upgrade=true` 才允许在图版本变化后导入新版本。设计器不再是发布的必经步骤。

## 必须遵守的编码

- 流程编码：`odm_task_follow`
- 执行节点编码：`odmFollowExecute`
- 验收节点编码：`odmFollowAccept`
- 业务表单路径：`/odm/follow-detail/:followId`

节点编码写错后，提交验收、验收通过、验收驳回和历史迁移都会找不到当前任务。

## 推荐结构

开始节点 → 执行节点（中间节点，`odmFollowExecute`）→ 验收节点（中间节点，`odmFollowAccept`）→ 结束节点。

开始执行、进入验收中仍是 ODM 业务按钮，不会推动流程节点。流程只在创建跟进时启动，并在提交验收、验收通过、验收驳回、取消时办理。创建后及驳回到执行节点后，通过已有 WorkflowService 的业务待办激活接口将当前实例置为 waiting；不自动办理执行节点，不跳过提交验收。通用流程的草稿启动行为不变。

## 办理权限

现有请假等已发布流程没有留下可以直接照抄的 `permission_flag` 范本。`ry_workflow.sql` 对 `flow_node.permission_flag` 的注释是「权限类型:权限标识，可以多个，用@@隔开」，但不能据此伪造一套节点权限。

发布时按设计器惯例给执行节点、验收节点放置占位权限即可，例如 `${executor}`、`${acceptor}`。服务端启动时会写入变量 `executor`、`acceptor`、`pass:odmFollowAccept`。真正办理人在任务创建后由 `WorkflowService.updateAssignee` 校准为跟进的 `mainUserId` 或 `acceptUserId`。

如果发布后出现「当前用户不是办理人」一类错误，先确认节点编码是否正确，再检查设计器里该节点的权限占位是否阻止了已校准办理人，而不是改业务代码绕过校验。

## 操作顺序

1. 核对目标库已有脚本执行状态。跟进的 `wf_instance_id`、`wf_flow_code`、`wf_status` 由 `update_odm_sales_order_ddl.sql` 补齐；`update_odm_sales_order_menu.sql` 与 `update_odm_follow_workflow.sql` 提供菜单/权限。按缺口安排已有脚本，不盲目重跑历史脚本。基础工作流表来自 `script/sql/ry_workflow.sql`；本次不新增表字段。
2. 后端启动时自动初始化；也可由具备 `odm:follow:migrate` 权限的管理员调用 `POST /odm/follow/bootstrapFlow`。正常结果为 `PUBLISHED` 或 `SKIPPED`，无需先在设计器手工绘图。
3. 已发布图不符合当前版本/路径/节点/办理人/连线要求时，默认拒绝覆盖并提示原因。管理员核对后才显式调用 `POST /odm/follow/bootstrapFlow?upgrade=true`；升级通过引擎发布 API 完成，不直接改流程表。已有实例保留原定义，新建跟进使用新定义。
4. 仅在确有历史未接入流程的跟进时，安排「迁移历史跟进流程」；不把历史迁移作为新建跟进的必经步骤。
5. 开发回归分别检查：重复初始化跳过；创建后执行节点待办；执行中提交验收；验收驳回后执行人继续办理；再次提交并通过；另建跟进取消。流程记录复用现有审批记录组件，表单路径为 `/odm/follow-detail/:followId`。

## 失败行为

- 初始化异常只记错误日志，应用继续启动；没有可用定义时，新建跟进给出“跟进流程尚未就绪”的业务提示。保存时只核验，不自动导入或升级。
- 导入、发布或发布后核验失败，初始化事务回滚，不返回成功；发布返回 false 也视为失败。
- 跟进创建、提交、驳回、通过、取消保留既有服务事务。启动未返回实例/首任务、办理人分配失败、流程办理/驳回/取消返回失败、流程关联保存失败均向外抛出业务异常，由调用事务回滚。
- 本说明列出开发行为和后续验证步骤，不表示已执行目标库迁移或真实账号联调。实际开发和验证结果统一记录在 PRD 的 D02。
