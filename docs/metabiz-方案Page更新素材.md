# MetaBiz 方案 Page 更新素材（可粘贴）

供 Cola 写入已有 metabiz 方案 Page。连续短文，只写选定做法与约束。

---

## L1

对象设计器在字段页用拖拽调整字段顺序，松手后按步长写回 `orderNum`；布局页用同一套可视化设计器维护 form 视图的 `layout_json`，结构仍是页面到区块、Tab、分组再到字段或关联列表，并支持字段占用宽度。运行时表单继续走 `MetaFormLayout` 消费该 JSON。设计器与审批侧共用组件，审批场景再打开字段 `mode`。列表 columns 不做可视化；改布局必须保存草稿后再发布才进运行时。

## W1

流程与业务对象的绑定落在 `meta_workflow`，一行对应一个 `flow_code`，创建时选定 `apiCode` 且此后不可改；同一对象仍可被多个流程绑定。审批布局 `approveForm`（含 layout 与 mode）存在该绑定行上，不进对象 meta 版本包。绑定保存或流程发布时把对应 `flow_definition.form_path` 写成 `/metabiz/approve/index`。业务表经 Schema 计划人工确认后补齐 `wf_status`、`wf_flow_code`、`wf_instance_id`；缺列时绑定不得启用。列表动作用 `handlerKey=workflowSubmit` 并在 `extJson` 里带 `flowCode` 启动流程，`businessId` 固定为 `apiCode:主键`。状态只听 `ProcessEvent` / `ProcessDeleteEvent` 回写；`waiting` 与 `finish` 时 `workflowGuard` 锁主表及已发布关联子表的常规写；删实例只把主行打回草稿并清空实例字段，不删业务数据。通用审批页只保留这一条路由，可填字段走专用 patch，与字段权限取更严。端到端用独立对象 `wfDemo` / `wfDemoLine` 与流程 `wf_demo_approve` 冒烟，未改 `base_item` 等业务表结构。

## 当前未决

绑定表继续维持 `meta_workflow`，本阶段不把业务对象挂钩改到流程定义的 `def_config` 或新列上。是否对 `base_item`（或其他正式业务表）执行已生成或待生成的 `wf_*` DDL 计划，仍等 Tom 拍板；在拍板前正式品号对象不启用工作流提交。
