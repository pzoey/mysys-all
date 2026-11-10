# SOP 与 MetaBiz / Workflow 集成技术设计 V1.1

> 仓库：pzoey/mysys-all · 分支：6.X  
> 目标目录：docs/基础优化  
> 状态：技术方案待评审，**未授权建表、改库或实施业务代码**  
> 依据：2026-11-10 SOP V0.3 产品方案及 15 表 SQL 讨论稿；当前 GitHub 6.X 实际源码。

## 一、架构决策

SOP 是企业作业标准的定义与执行层，不是审批引擎，不是项目主数据，也不是另一套 Meta 对象设计器。

- **MetaBiz**：负责对象/字段元数据、业务记录读取与受控写入；真实业务数据存于业务物理表。
- **SOP**：负责标准模板、版本、步骤、依赖、执行实例、指标、成果、评价与日志。
- **Workflow**：负责需要人工审批的步骤，SOP 不重建审批、驳回、会签能力。
- **ODM**：作为首个接入的业务场景；ODM 项目、任务、跟进单仍由原模块维护。
- **系统模块**：负责人员、组织、角色、租户、OSS、通知等公共能力。

### 端到端数据流

```mermaid
flowchart LR
 A[ODM 项目/任务/跟进单] -->|显式调用或领域事件| B[SOP 实例服务]
 C[SOP 模板及发布版本] --> B
 B --> D[SOP 步骤实例]
 D --> E{步骤类型}
 E -->|人工执行| F[SOP 执行表单]
 E -->|审批| G[现有 WorkflowService]
 E -->|数据核验| H[MetaBiz 绑定适配器]
 F --> H
 G -->|审批结果回调| D
 H -->|apiCode + fieldCode| I[MetaDefinitionService / MetaRuntimeService]
 I --> J[真实业务表]
 D --> K[验收/指标/成果/评价]
 K -->|受控业务动作| A
```

**唯一状态所有权**：SOP 实例与步骤状态由 SOP 维护；审批状态由 Workflow 维护；业务记录状态由 ODM/MetaBiz 维护。跨模块只通过接口/事件更新，不允许 SOP 直接更新 ODM 或 Workflow 表。

## 二、已核实的源码与对接点

| 代码位置 | 当前实际能力 | SOP 复用方案 |
|---|---|---|
| `ruoyi-modules/ruoyi-metabiz/.../meta/domain/MetaObjectEntity.java` | apiCode、tableName、pkColumn、publishedVersionId、draftVersionId | 使用 apiCode 绑定业务对象，锁定已发布元数据版本 |
| `.../meta/domain/MetaFieldEntity.java` | fieldCode、columnName、dataType、widget、refApiCode、refLabelField、extJson | 字段选择器、数据类型校验、指标与输出字段绑定 |
| `.../meta/domain/MetaRelationEntity.java` | relationCode、targetApiCode、localField、targetField | 受控关联字段路径；不自行拼 JOIN |
| `.../meta/service/MetaDefinitionService.java` | requirePublished(apiCode)、requireObject(apiCode)、发布缓存 | 定义校验与发布版本解析 |
| `.../runtime/service/MetaRuntimeService.java` | meta/query/get/create/update/action | 受控读取和写入；必须复核权限上下文 |
| `.../runtime/model/MetaQueryRequest.java` | filters、sorts、pageNum、pageSize | 复用白名单查询，不直接执行 SQL |
| `.../permission/MetaPermissionService.java` | 对象、字段、记录范围权限 | SOP 不能绕过字段/记录权限 |
| `ruoyi-api/.../workflow/api/WorkflowService.java` | startWorkFlow、completeTask、getBusinessStatus、listCurrentTasks 等 | 审批步骤启动、状态查询、回调对账 |
| `ruoyi-api/.../system/api/TaskAssigneeService.java` | 按用户/部门/岗位/角色查询指派候选人 | 负责人选择 |
| `ruoyi-api/.../system/api/OssService.java` | OSS ID 关联和查询 | SOP 附件与成果文件 |
| `ruoyi-modules/ruoyi-odm/.../controller/OdmProjectController.java` | /odm/project CRUD 与权限 | 项目详情 SOP 标签页及启动入口 |
| `ruoyi-modules/ruoyi-odm/.../domain/OdmProject.java` | projectId、ownerUserId、projectStage、manageStatus 等 | 首个业务上下文，按真实字段接入 |
| `ruoyi-modules/ruoyi-odm/.../service/impl/OdmProjectServiceImpl.java` | 项目查询、状态和汇总 | 通过应用服务集成，避免 SOP 直接依赖 ODM Mapper |

**现状说明**：已检查 MetaBiz 的对象、字段、关系、发布、运行时、权限代码和 ODM 项目相关实现；但尚未证明所有 ODM 对象都已经注册为 MetaBiz 已发布对象。不得将 ODM Java 实体名直接视为有效 apiCode。先建立“业务实体 → Meta apiCode”清单，缺失时走显式 ODM 适配器，不擅自新增 Meta 对象。

## 三、Meta 元数据与 SOP 的映射设计

### 3.1 元数据绑定实体：sop_binding_def（建议新增）

这是 V0.3 需要重点补足的结构。原有各表的 source_ref 不足以表达对象、字段、来源、目标、权限和版本。

| 字段 | 建议类型 | 说明 |
|---|---|---|
| binding_id | BIGINT | 主键 |
| tenant_id | VARCHAR(20) | 与项目租户模型保持一致，最终以工程配置为准 |
| template_version_id | BIGINT | 所属 SOP 模板版本 |
| step_id | BIGINT NULL | 可绑定具体步骤 |
| binding_code | VARCHAR(100) | 模板内唯一标识 |
| binding_purpose | VARCHAR(30) | CONTEXT / INPUT / OUTPUT / METRIC / CONDITION |
| source_kind | VARCHAR(30) | MANUAL / META_FIELD / STEP_RESULT / CONSTANT |
| api_code | VARCHAR(100) NULL | 业务对象 apiCode |
| field_code | VARCHAR(100) NULL | 业务字段 fieldCode |
| meta_version_id | BIGINT NULL | 配置时的已发布元数据版本 |
| record_selector | VARCHAR(30) | CONTEXT / RELATED / EXPLICIT |
| relation_code | VARCHAR(100) NULL | Meta 关联关系编码 |
| value_type | VARCHAR(30) | STRING / NUMBER / BOOLEAN / DATE / DATETIME / JSON |
| required_flag | CHAR(1) | 是否必填 |
| write_policy | VARCHAR(30) | NONE / ACTION_ONLY / CONTROLLED_FIELD |
| binding_config | JSON | 受控的映射参数，不允许任意 SQL/SpEL |
| status | CHAR(1) | 启停状态 |

约束：同一版本 binding_code 唯一；字段必须在已发布元数据中存在；Meta 版本变更必须做兼容性检查。已运行 SOP 的绑定规则采用实例快照，不随新版本自动改变。

### 3.2 三类数据读取

1. **上下文绑定**：启动 SOP 时给定 `apiCode + businessId`，如 ODM 项目。
2. **输入绑定**：读取上下文业务记录中的某个 fieldCode，作为作业指导或执行条件。
3. **指标绑定**：读取目标值/实际值并保存快照，评价时可选择重新读取实际值，保留两次读取记录。

不得通过前端传入 tableName、columnName 或自由 SQL。字段选择器的数据来自 `MetaDefinitionService.requirePublished` 返回的已发布字段。

### 3.3 业务写回

原则上**优先调用业务动作**，而不是直接修改状态字段：

- ODM 项目、订单、跟进单等有业务校验的对象：调用 ODM 应用服务或已注册 Meta Action。
- 普通可编辑 Meta 字段：在权限与状态校验通过后，才允许使用 MetaRuntimeService.update。
- 审批类结果：通过 Workflow 回调同步到 SOP，必要时再调用业务模块正式状态转换服务。

应定义 `SopBusinessDataGateway`：
```java
public interface SopBusinessDataGateway {
    Object readField(String apiCode, Object businessId, String fieldCode);
    void validateBinding(String apiCode, String fieldCode, String purpose);
    void executeBusinessAction(String apiCode, Object businessId,
                               String actionCode, Map<String,Object> params);
}
```
上述是拟新增接口，不是声称现有代码已经实现。业务回写必须有幂等键、调用身份、审计日志和失败状态；禁止在后台任务中简单伪装超级管理员。

## 四、SOP 与现有流程的结合

### 4.1 ODM 触发 SOP

第一期只做 **显式调用**：在 ODM 项目/任务详情增加“启动 SOP”，由 ODM 应用服务调用 SOP Facade。关联键为 `tenantId + apiCode + businessId + templateId`。允许同一项目多次启动同一 SOP，但需要显式的业务批次号/幂等键。

第二期才增加领域事件：
- ODM 创建或状态变化 → 业务事件（含 eventId、eventType、businessId、tenantId）；
- SOP 事件订阅器根据配置判断是否启动；
- 使用 eventId + ruleId 保证重复投递不重复启动；
- 业务事件在本地事务提交后可靠投递，优先采用 outbox/现有可靠事件机制，不能仅靠内存监听保证不丢。

### 4.2 Workflow 审批步骤

SOP 步骤类型：
- MANUAL：人工执行；
- CHECK：字段/指标核验；
- APPROVAL：委托现有工作流审批；
- SUB_SOP：启动子 SOP（第二期）。

APPROVAL 步骤配置 flowCode，启动时调用现有 WorkflowService.startWorkFlow；存储 instanceId/businessId 关联；审批完成后通过既有流程事件/监听回调更新 SOP 步骤。回调需验签/鉴权、幂等、状态合法性检查；事件丢失时可按实例 ID 定期对账。**审批任务只在 Workflow 存一份**，SOP 作业项仅保存关联和展示状态，避免“双待办”与双重完成。

### 4.3 ODM Task 与 SOP Step 的关系

`odm_task` 是 ODM 业务任务；`sop_step_instance` 是 SOP 执行步骤，二者不是同一个对象。需要映射时，建立 `sop_business_link` 或在实例层存业务关联，不复制 ODM Task 数据。ODM 项目详情汇总 SOP 进度时调用 SOP 查询服务；不要让 ODM Mapper JOIN SOP 内部表。

## 五、V0.3 SQL 调整清单

原 15 表保留为设计基线：
`sop_template`、`sop_template_version`、`sop_step`、`sop_step_dependency`、`sop_metric_def`、`sop_risk_def`、`sop_output_def`、`sop_trigger`、`sop_instance`、`sop_step_instance`、`sop_metric_result`、`sop_risk_record`、`sop_output_record`、`sop_execution_log`、`sop_evaluation`。

**建议增加两张候选表（需最终 SQL 评审）：**
- `sop_binding_def`：标准化 Meta 对象/字段/版本/用途绑定，避免大量含义不明确的 JSON 引用。
- `sop_business_link`：一个 SOP 实例关联多个业务记录时使用；一期若只支持一个上下文对象，可暂不落表。

其他必须落实：
- sop_instance 增加/确认 context_api_code、context_business_id、template_version_id、baseline_json、idempotency_key；
- sop_step_instance 增加/确认 workflow_instance_id、assignee_user_id、step_type、result_json、completed_at；
- sop_execution_log 记录 action、actor、request_id、before/after、error；
- sop_metric_result 记录 source_api_code、source_field_code、source_record_id、observed_at、status；
- 各表 tenant_id、审计字段与工程 BaseEntity 对齐；
- 实例及步骤的高频查询索引，唯一幂等键，版本外键，删除策略；
- 对已发布版本不可变、实例快照、租户隔离做数据库和服务双层约束。

**注意**：这不是最终可执行 DDL。必须逐字段核对 V0.3 原 SQL 与 BaseEntity/租户约定，形成 V1.1 DDL 差异表，审核后才能生成迁移脚本。

## 六、模块实现与依赖

建议新增 `ruoyi-modules/ruoyi-sop`，注册到 `ruoyi-modules/pom.xml` 和 `ruoyi-admin/pom.xml`。包建议：
```
org.dromara.sop
  controller/
  domain/{bo,vo}/
  mapper/
  service/{template,instance,execution,evaluation}/
  integration/{meta,workflow,odm,system}/
  engine/{SopStepStateMachine,SopDependencyResolver,SopCompletionValidator}/
  event/
```

**避免循环 Maven 依赖**：SOP 不直接依赖 ODM 实现模块；公共接口放 ruoyi-api 或已有公共接口层，ODM 和 SOP 通过注入接口协作。SOP 若依赖 MetaBiz 实现，需核对模块依赖方向；优先在 api 模块暴露受控 Meta 读取/业务动作契约，再由 MetaBiz 实现。

状态：
- 模板版本 DRAFT/PUBLISHED/RETIRED；
- 实例 PENDING/RUNNING/BLOCKED/COMPLETED/CANCELLED；
- 步骤 PENDING/READY/RUNNING/WAIT_APPROVAL/BLOCKED/COMPLETED/SKIPPED。

状态转换统一在服务端，使用事务和乐观锁/条件更新防止重复完成。审批步骤不得直接通过 SOP complete 接口绕过 Workflow。

## 七、API 与前端

建议 API：
- `/sop/template`：CRUD、版本、步骤、发布；
- `/sop/instance/start`：按模板版本与业务上下文创建实例；
- `/sop/instance/{id}`：详情、步骤、成果、指标、日志；
- `/sop/task/my`：当前用户可执行 SOP 步骤；
- `/sop/task/{id}/start|submit|complete|rework`：步骤执行；
- `/sop/binding/objects|fields|validate`：Meta 对象字段选择和验证；
- `/sop/instance/{id}/evaluate`：评价。

前端新增 `plus-ui-6.X-Vue/src/api/sop` 和 `src/views/sop`。模板编辑器左侧步骤树、右侧步骤/绑定配置；字段选择器必须使用 Meta 已发布对象及字段，展示字段名称、类型、只读/可写、来源对象。ODM 项目详情新增 SOP 相关页签，不能复制一套项目详情页。

## 八、分期任务与开发验收

### P0：源码核查和 DDL 定稿（先做）
1. 列出 ODM 各实体及 Meta apiCode 映射，标明已注册/未注册。
2. 核查 MetaRuntimeService 权限、业务 Action、字段更新边界。
3. 核查 Workflow 监听器与回调契约，明确流程完成/驳回如何通知 SOP。
4. 核查 BaseEntity、tenant_id 类型、ID 生成、OSS 和菜单 SQL。
5. 对 V0.3 SQL 逐表逐字段出 V1.1 差异说明、ER 图和待评审 DDL。
6. 交付接口契约、状态机和数据字典；**不执行 SQL**。

### P1：最小闭环
模板、版本、步骤树、手动启动、步骤实例、我的作业项、执行日志、实例详情。用 ODM 测试项目启动 SOP；先不自动回写真实业务字段。

### P2：Meta/Workflow 联动
字段绑定选择器、指标读取、成果回写、审批步骤、验收规则、ODM 业务详情关联；补齐跨模块幂等、失败恢复、权限和租户测试。

### P3：事件驱动
业务事件自动启动、子 SOP、风险与评价增强、项目维度聚合。

### 必测场景
- 发布 V2 不改变运行中的 V1 实例。
- Meta 字段被删除/重命名或权限变化时，给出可诊断错误，不静默取错字段。
- 同一审批回调重复投递，步骤只完成一次。
- Workflow 驳回后 SOP 保持待处理/返工状态，不能自动完成。
- 业务回写失败时保留失败状态与重试依据。
- 非负责人、跨租户用户不可执行或读取数据。
- ODM 项目业务状态变更不会被 SOP 直接越权覆盖。

## 九、交付定义

在开始业务编码前，应有以下可审查产物：
1. `SOP-Meta对象字段映射清单.md`
2. `SOP-数据库模型-V1.1.sql`（**待审核、不可自动执行**）
3. `SOP-接口契约与状态机.md`
4. `SOP-实施任务清单.md`

本文件只完成**技术设计基线**，不代表上述四项已完成。开发人员必须先完成 P0，再申请进入 P1。
