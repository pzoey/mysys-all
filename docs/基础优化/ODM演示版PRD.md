# ODM 演示版 PRD（含代码盘点）

## 1. 基线、证据与结论

- 仓库：`pzoey/mysys-all`，目标分支 `6.X`，盘点基线 `2c8e9bf26`；盘点日期：2026-11-11（北京时间）。
- 本阶段仅阅读、分析、编写文档。本文的修复、补充及验收要求是后续开发任务，本次没有执行代码修改、SQL、初始化接口、部署或发布。
- 阅读范围：仓库目录与模块依赖、近期 35 条提交、合并 PR #2–#8；ODM 后端 controller/service/domain/bo/vo/mapper/workflow/util/job，八类对象列表、五个详情页、首页、对象导航、全部 ODM API，相关公共组件及 SQL。基础功能沿实际调用核查，不对无关模块逐行审计；不声称完整阅读了仓库全部 1717 个文件。
- 判定分为「代码已实现」「静态确认缺陷」「运行待验」。未提供演示站、已登录会话、隔离库及账号，本次未运行应用或连接数据库。**没有任何功能被本报告认定为已经通过客户演示环境的实测验收**。PR 里的构建/单测结果是历史记录，不是本次测试结果。
- 当前已有业务骨架，但全新任务到跟进的责任人链路、日期字段、普通编辑绕过状态控制等问题影响完整演示，不能仅凭“已合并”宣布可交付。

本文路径均为仓库根目录相对路径。下列为主要证据目录（下文路径从仓库根目录起）：

| 前缀 | 完整目录 |
|---|---|
| J | `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/` |
| V | `plus-ui-6.X-Vue/src/views/odm/` |
| A | `plus-ui-6.X-Vue/src/api/odm/` |
| S | `script/sql/update/` |
| W | `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/` |

### 1.1 近期提交与已合并 PR

Git merge 记录与 GitHub `is:merged base:6.X` 查询交叉核对：

| PR / 提交 | 已合并内容 | 当前代码核对 / 限制 |
|---|---|---|
| [#8](https://github.com/pzoey/mysys-all/pull/8)，`2c8e9bf26` | 停止跟踪 dev profile | `.gitignore` 忽略 `ruoyi-admin/src/main/resources/application-dev.yml`；克隆无该配置，不恢复历史凭证，不推断能直接启动 |
| [#7](https://github.com/pzoey/mysys-all/pull/7)，`91eb9adfe` | 20 页签、阶段映射、流程初始化、对象串联、首页待办 | `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/ltc/OdmLtcObjectMap.java`、`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowFlowBootstrap.java`、`plus-ui-6.X-Vue/src/views/odm/objectNav.ts`、`plus-ui-6.X-Vue/src/views/odm/home/default.vue`；初始化失败允许应用继续启动，故启动成功不等于跟进可创建 |
| [#6](https://github.com/pzoey/mysys-all/pull/6)，`e5f0f122d` | V1.2 方案及权限 SQL | 文档/SQL 不是导入、日历、多布局功能的实现证据 |
| [#5](https://github.com/pzoey/mysys-all/pull/5)，`50e459f46` | 开发评估 | 文档提交，不计入已实现功能 |
| [#4](https://github.com/pzoey/mysys-all/pull/4)，`c6c61c13c` | 其余六个普通 ODM 列表迁移 Grid、密度、页签刷新 | 八个对象列表现在都使用 BizDataGrid；详情内 el-table 保留，不要求全部替换 |
| [#3](https://github.com/pzoey/mysys-all/pull/3)，`e57f15085` | Grid 主题、筛选层级、排序、查询恢复 | `plus-ui-6.X-Vue/src/components/BizDataGrid/index.vue`、`src/utils/gridWorkspace.ts` |
| [#2](https://github.com/pzoey/mysys-all/pull/2)，`e813cc827` | 常驻页签、项目/国家 Grid | `src/layout/components/AppMain.vue`、`src/store/modules/tagsView.ts`；旧 PR 的 15 上限已由 #7 改为 20 |
| `6a78918ab`、`45d38c91d` | 销售商品、订单需求、跟进 Workflow | 与 Service 和页面核对，存在单行 UI 与多行后端差异 |
| `218052142` | 下线旧 ODM 待办 | `script/sql/update/update_odm_todo_menu_offline.sql`；不恢复不存在的 `odm/todo/index` |

未合并 PR #1 的内容不能当作 6.X 已完成依据。本次不合并、不重做这些 PR。

## 2. 本周业务范围与边界

演示链路沿用：国家 → 客户 → 品牌 → 项目 → 线索任务 → 阶段允许的跟进 → 执行/验收；任务下维护版本化销售商品和订单需求，报价/订单评审跟进引用相应对象；当前办理人从首页或 Workflow 我的任务进入详情。

现有阶段仍为需求沟通、方案、打样、报价、下单、生产、完结；生产只演示既有阶段状态，**不承诺生产排程、采购、库存、制造或 ERP 下单**。客户确认仍在任务维护，验收通过不自动替代客户确认、不自动推进任务阶段。

本周只修复该链路及直接依赖：用户选择、字典、菜单/角色、文件上传与关联、流程记录、公共列表/页签。禁止扩展 Meta、Metabiz、元数据配置器、新 SOP 配置器，禁止全项目重构、更换 UI 框架、另造公共组件、擅自加业务表字段、无关优化。

国家/客户/品牌本期沿用列表和弹窗，无独立详情页；订单需求演示沿用现有单行录入，不扩展多行编辑，但必须防止已有多行数据被覆盖。Excel 导入、日历、多布局、完整钉钉通知不列为本周必交能力；若客户必须演示，先确认范围和另行安排，不以旧方案自动扩大本期。

## 3. 实际功能盘点

表内「具备实现」只表示页面/API/Service 存在可核对链路，正常使用仍需通过第 6 节实测。

| 模块/页面 | 已实现及业务规则 | 缺口 / 运行前提 | 实际依据 |
|---|---|---|---|
| 国家列表与弹窗 | CRUD、启停、编码唯一、选项、包含/等于、状态多选、关键词、排序 | 跨对象进入缓存列表需验证；没有 Excel 导入接口 | `plus-ui-6.X-Vue/src/views/odm/country/index.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/controller/OdmCountryController.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmCountryServiceImpl.java` |
| 客户列表与弹窗 | CRUD、国家快照、客户代码唯一；按国家或客户 ID 查询；品牌/项目入口 | 没有独立详情或导入；删除未检查品牌/项目引用 | `plus-ui-6.X-Vue/src/views/odm/customer/index.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmCustomerServiceImpl.java` |
| 品牌列表与弹窗 | CRUD、所属客户存在校验、编码唯一、名称批量补齐、进入项目列表 | 缺失记录详情会触发 `List.of(null)`；删除未检查项目引用 | `plus-ui-6.X-Vue/src/views/odm/brand/index.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBrandServiceImpl.java#queryById` |
| 项目列表/详情 | 客户品牌联动、销售国家快照、编号唯一；已有任务禁止改客户；任务/跟进汇总、进度估算、附件 | 删除不检查子对象；角色人员无完整选择入口；任务/跟进子表固定取前 200 条 | `plus-ui-6.X-Vue/src/views/odm/project/index.vue`、`detail.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmProjectServiceImpl.java#fillSnapshots/updateByBo/fillSummary` |
| 任务列表/详情 | 项目快照继承、三种任务类型、七阶段、管理状态、客户四项确认、跟进/商品/需求/干系人/附件页签；待推进筛选 | 日期字段不一致；没有主责选择导致新跟进失败；brandId 筛选后端漏用；通用更新绕过专用阶段校验 | `plus-ui-6.X-Vue/src/views/odm/task/index.vue`、`detail.vue`；`plus-ui-6.X-Vue/src/api/odm/task/types.ts`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java` |
| 跟进列表/详情 | 方案/报价/打样/订单评审；阶段矩阵；提前开单须权限和原因；我的发起/接收/协同；开始、提交、验收、驳回、取消、记录 | 新单执行人缺失阻断；普通修改可直接写执行状态；详情加载无条件依赖商品和订单权限；删除不清理流程 | `plus-ui-6.X-Vue/src/views/odm/follow/index.vue`、`detail.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/util/OdmFollowMatrix.java` |
| 销售商品列表/详情 | 任务下单一有效版本；构成行、阶梯价格、MOQ；复制生成新有效版本，旧版本失效；引用后不可改删 | UI 禁止编辑无效版本，后端只检查已引用；任务暂停时商品写入是否允许需确认；基础品号选项需要额外权限 | `plus-ui-6.X-Vue/src/views/odm/sales-product/detail.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmSalesProductServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/util/OdmSalesPriceRules.java` |
| 订单需求列表/详情 | PO、订单/交期、按任务有效商品定价；旧行保留版本；服务端汇总数量/金额；被跟进引用不可删除 | 后端多行，UI 仅首行，保存会替换所有行；切换新单任务到无有效商品时旧行引用未清空；引用后仍可编辑是当前行为，冻结规则待确认 | `plus-ui-6.X-Vue/src/views/odm/order-demand/detail.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmOrderDemandServiceImpl.java#priceLines/updateByBo` |
| 首页、工作流待办 | 首页直接使用 `pageByTaskWait`，按当前用户查询；formPath 替换业务 ID | 不限 ODM 流程；不是所有业务提醒；返回首页无自动刷新，需手动刷新；实际权限/路由待验 | `plus-ui-6.X-Vue/src/views/odm/home/default.vue`；`plus-ui-6.X-Vue/src/views/index.vue`；`src/api/workflow/workflowCommon/formPath.ts`；`ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/FlwTaskServiceImpl.java#pageByTaskWait` |
| 干系人 | 按 bizType/bizId 查、增、删除、替换协同；UserSelect、姓名批量回填 | 添加 executor/acceptor 只写 party 表，不回写跟进人员和流程；改派时旧 party 未移除；软删关系唯一键可能阻止重新添加，需实测 | `plus-ui-6.X-Vue/src/views/odm/components/OdmPartyPanel.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBizPartyServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java#upsertParty` |
| 附件 | 公共上传组件上传 OSS 后写关联、名称快照、删除关联 | 关联列表无下载/预览操作；上传控件缺 `odm:file:add` 显隐；OSS 权限/存储可用性待验；删除关联不等于删除 OSS 文件 | `plus-ui-6.X-Vue/src/views/odm/components/OdmFilePanel.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBizFileServiceImpl.java` |
| 通知/逾期 | 逾期工具、日批、站内消息与发送日志；钉钉请求骨架 | 钉钉使用系统 userId 代替钉钉 userid；同 dedupe 跨渠道冲突；非完整通知重试系统；重叠暂停累计直接相加不等于时间并集 | `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmNotifyServiceImpl.java#trySendDingTalk/notifyUsers`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/job/OdmOverdueNotifyJob.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/util/OdmOverdueUtils.java#mergePause` |

### 3.1 工作流真实关联

`OdmTaskFollowServiceImpl.createInternal` 在同一事务中插入跟进、写 party、调用 `OdmFollowWorkflowHelper.startForFollow`。流程编码 `odm_task_follow`，businessId 为 followId 字符串；执行节点 `odmFollowExecute`，验收节点 `odmFollowAccept`，变量 executor/acceptor/pass:odmFollowAccept。实例回写 `wf_instance_id/wf_flow_code/wf_status`。

开始执行通过专用状态接口从 1 到 2；提交验收办理执行节点，监听器回写状态 3 和内部完成日期；进入验收中为 3 到 4；通过办理验收节点回写 5、通过时间与结果；驳回回到执行节点并回写 2；取消回写 6。依据：`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowHelper.java`、`OdmFollowWorkflowListener.java` 与 `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java`。

定义由 `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowFlowBootstrap.java` 调用已有 `importDef/publish`；同图版本跳过，版本不符默认拒绝覆盖。Runner 捕获初始化异常而不中断启动。图版本匹配只检查 ext 和两个节点存在，不能等价于所有连线/办理人已正确配置。管理员初始化/迁移接口已有，不能在本次盘点调用。历史未结跟进迁移失败按条汇总；需后续逐条核对，不以“接口成功返回”代表全量迁移成功。

首页经 `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/controller/FlwTaskController.java` 和 `ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/FlwTaskServiceImpl.java` 查当前账号待办，再由 `plus-ui-6.X-Vue/src/api/workflow/workflowCommon/index.ts` 跳转详情。办理经 WorkflowService 与既有任务执行链；本次不将“ODM 按钮都用 edit 权限”直接判定为工作流办理越权，仍须用第三账号验证实际引擎拒绝行为。

### 3.2 数据库、菜单与基础功能

| 既有脚本 | 覆盖内容 / 核验点 |
|---|---|
| `script/sql/ry_vue.sql`、`ry_workflow.sql` | 用户、角色、菜单、字典、OSS、流程运行基础；实际库执行状态未知 |
| `script/sql/update/update_odm_project_phase1.sql`、`update_odm_project_phase1_menu.sql` | 项目、任务、跟进及初始菜单；exec_status 旧注释只到 5，代码已有取消 6 |
| `script/sql/update/update_odm_project_phase2_master.sql`、`update_odm_project_phase2_alter.sql` | 国家/客户/品牌、国家初始数据、快照、责任人、计划日期、暂停累计等字段；不是完整演示数据集 |
| `script/sql/update/update_odm_project_phase2_menu.sql`、两个 `*_fix_charset.sql` | 基础对象及隐藏详情菜单、历史字符集修正；按实际库核对，不盲目重跑历史修正 |
| `script/sql/update/update_odm_project_phase3_v2.sql`、`update_odm_project_phase3_v3.sql` | party、file、notify_log，权限按钮；v3 仍会插入旧待办菜单 |
| `script/sql/update/update_odm_sales_order_ddl.sql`、`update_odm_sales_order_menu.sql` | 商品头/构成/阶梯、需求头/行、跟进引用与 wf 字段、odm_unit 字典、隐藏详情；有效版本生成列唯一索引依赖 MySQL 8 |
| `script/sql/update/update_odm_follow_workflow.sql` | 历史迁移权限授权；流程图由代码导入发布，脚本注释中的手工绘制要求已不是唯一初始化方式 |
| `script/sql/update/update_odm_todo_menu_offline.sql` | 最终关闭旧待办菜单和角色授权，避免导航到已删除页面 |
| `docs/基础优化/钉钉岗位角色权限初始化方案.sql` | 已有岗位角色授权材料；并非自动已执行，不能代替双账号授权核验 |

共 14 张 ODM 业务/辅助表：国家、客户、品牌、项目、任务、跟进、干系人、附件、通知日志、商品头/构成/阶梯、订单需求头/行。关联多由 Service 和业务 ID 维护；不能依赖外键自动阻止删除或清理流程。基础品号只作为商品构成可选引用，依据 `plus-ui-6.X-Vue/src/views/odm/sales-product/detail.vue#searchItems`、`ruoyi-modules/ruoyi-base/src/main/java/org/dromara/base/controller/BaseItemController.java#optionselect`。不扩展 BOM/特征组业务。

## 4. 本周修复与补充需求（按演示影响排序）

P0：阻断完整链路或可能损失数据；P1：明显错误、越过既有规则、影响角色演示；P2：非核心体验或待确认后再排。每项均需记录真实账号、对象 ID、接口响应和验收结果。

### 4.1 唯一管理依据与字段约定

本 PRD 是 ODM 当前阶段唯一的需求管理、开发进度和验收记录依据。第 1～3 节保留基线及代码盘点，第 4 节为唯一需求台账，第 5 节保留页面复用分析，第 6 节为验收场景，第 7 节保留待确认事项。开发规范只负责技术实现约束；AGENTS.md 负责自动读取和强制执行。不得另建进度文档、验收文档、Excel 台账或任务管理模块；历史文档仅作来源证据，不再维护平行状态。

- 每条需求必须填写：需求编号、优先级、需求类型、需求描述、业务规则、验收标准、当前状态、实现说明、涉及文件、对应 PR、验证结果、验收记录。无实际结果时明确写“未实施”“未执行”或“尚无用户确认”，不得留空后推定通过。
- 需求类型只用“新增 / 修复 / 优化”，描述工作性质；“待确认”“待验”属于说明，不是需求类型或额外状态。D01～D16 的原盘点分类原文保留在实现说明中，新类型归类不改变原业务范围。
- 实现说明区分原始代码证据和本次开发结果；涉及文件区分候选参考路径与实际变更文件，不把计划修改当成已经实现。
- 对应 PR 记录与该需求实际交付有关的完整 URL，可记录多个 PR，并注明待合并/已合并；文档 PR、历史相关 PR 均不等于该需求已经实现或验收。
- 验证结果逐次追加日期、验证人、commit、环境、方法/命令、预期与实际、通过/失败/未执行及限制。只有本次真实执行过的验证才能写通过。
- 验收记录逐次追加验收日期、需求编号、对应第 6 节场景、commit/环境、账号角色、业务 ID、预期与实际、证据链接、用户明确确认原文或可追溯来源；失败及复验记录保留，不覆盖历史。
- 新需求先检索是否已有同一问题；已有需求补充原编号，不重复建项。确属新需求时分配当前最大 D 编号加一，编号永不复用、不因排序而重排。并行分支提交前须核对最新台账的编号冲突，不覆盖其他任务记录。
- 用户安排开发时引用需求编号；AI 先核对该项业务规则、验收标准与第 7 节相关疑问。不明确之处先询问并在原项记录答复，在明确前不实施依赖该答复的行为。
- 开发记录、用户澄清、状态变更、实现及验收历史一律写回本 PRD 对应编号。PR/聊天可引用和讨论，但结论必须归档回本项，不能成为另一份需求台账。
- D01～D16 初始状态均为“待处理”：本次没有新增其业务实现或用户验收证据；即使存在历史代码/PR，也不得据此升级状态。待确认不自动等于用户已决定暂缓。
- 第 1 节的“本阶段仅阅读”及历史测试限制是原盘点时的记录；后续开发授权和真实验证在对应需求中追加，不覆盖原始业务分析，也不将旧盘点结论冒充当前结果。

### 4.2 状态与开发交付闭环

状态字段只允许下列五个值。**代码已完成不等于已验收；PR 已提交、已合并、CI 通过或 AI 自测通过也不能替代用户验收。**

| 当前状态 | 进入条件与下一步 |
|---|---|
| 待处理 | 已登记、尚未开始实施；补充疑问和验收标准，等待任务安排。 |
| 进行中 | 已开始该编号的开发，或验收失败后重新打开原需求进行修复；记录开始/重开原因及实施进展。 |
| 待验收 | 该项完整约定范围已实现且已提交 PR；实现说明、实际变更文件、PR 地址及实际验证结果已回填。未执行的验证及原因仍需明确；部分实现不得冒充整项待验收。 |
| 已验收 | **只有用户明确确认该编号的测试通过**，并将确认及验收证据记入本项后，才可进入。一般“OK”、同意计划或批准合并而未确认测试通过不能作为依据。 |
| 暂缓 | 有明确的暂缓安排；保留原编号、分析、优先级、已有实现及验证记录，写清原因和恢复条件，不删除。恢复后按实际进度回到待处理或进行中。 |

闭环顺序：新需求登记并分配编号 → 核对规则/验收标准、询问不明事项 → 实施时标记进行中 → 完成并提交关联编号的 PR → 回填实现/文件/PR/真实验证，标记待验收 → 用户明确确认测试通过 → 回填验收记录并标记已验收。

验收失败（包括已验收后发现原验收范围回归）时，按原需求编号重开为进行中，记录失败场景、现象、证据和原验收历史；修复后重新提交/更新 PR、验证并回到待验收，再由用户确认。不要另建重复需求或擦除失败记录。新增加的业务范围才另分配新编号并关联原项。

需求内容与代码尽量同 PR 提交；PR 创建后尚未知的 URL 用后续文档提交补齐到同一 PR，交付前不得留下占位地址。每个相关 PR 的标题/正文引用需求编号；多项交付逐项记录，不把一个 PR 的通过结论扩散到所有需求。仅因修改机制文档，不能改变 D01～D16 的业务状态。

### 4.3 需求逐项台账

以下逐项保留原表的用户操作、触发证据、业务规则与验收标准全文，并增加统一管理字段。状态和交付记录只在本节各编号下维护，不另设重复进度汇总表。

#### D01 责任人选择与跟进启动链路

| 字段 | 内容 |
|---|---|
| 需求编号 | D01 |
| 优先级 | P0 |
| 需求类型 | 新增 |
| 需求描述 | 从页面新建任务再新建跟进；`plus-ui-6.X-Vue/src/views/odm/task/index.vue`、`plus-ui-6.X-Vue/src/views/odm/follow/index.vue` 无人员控件；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java#insertByBo` 不补 owner；Helper 拒绝 mainUserId 空 |
| 业务规则 | 复用 UserSelect 维护既有 owner/main/accept 字段；责任关系与流程一致；不以手改库作为客户操作。缺失时保存前明确提示；默认归属需业务确认<br>2026-11-11 用户澄清后的本次规则（替代原手选任务主责/验收人的方案，原文保留为历史）：项目创建时 AR、FR、SR 必填；方案/打样/报价由 AR 发起、SR 执行，订单评审由 AR 发起、FR 执行；实际发起人验收，不另选验收人。AR 是发起角色，不等同于主责；主责表示动态所属人，创建/执行归执行人，提交验收归发起人，驳回归执行人，通过或取消后清空。项目人员变更只影响新跟进，已有跟进保留原人员及待办。沿用已有项目编辑权限维护项目角色；本次不提供跟进任意改派入口。 |
| 验收标准 | 全新项目下任务经页面选 A 主责、B 验收；新跟进成功且执行待办归 A，提交后归 B；刷新仍显示正确人员；party 单独加人不能伪装流程已改派<br>按本次澄清执行：项目用既有 UserSelect 选择 AR=A、SR=B、FR=C，缺失或无效人员保存被拒；A 从页面创建任务，再按既有阶段规则创建四类跟进；方案/打样/报价待办及动态主责归 B，订单评审归 C；提交验收后归 A，驳回回到 B/C，通过/取消主责为空；刷新展示对应姓名及历史发起/执行/验收人。更换项目 SR/FR 后旧跟进和旧待办不变，新跟进归新人员。非 AR 发起、同人执行验收、伪造人员/主责和普通编辑改派被拒或由服务端保留真实值；party 添加关系不会改派流程。 |
| 当前状态 | 待验收 |
| 实现说明 | 未实施本项修复；原盘点分类：D01 / P0 / 补充。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。<br>2026-11-11：本次 D01 开发从远端最新 `6.X`（`d5f0efdb0`）建立 `codex/d01-odm`；已读取 AGENTS、PRD、开发规范及前后端 reference，核对任务/跟进创建与编辑、既有 UserSelect 用例和 Workflow Helper。任务未补主责；跟进执行默认任务主责，验收默认任务验收人或登录人。已向用户询问默认归属、同人执行验收、人员修改权限与范围，答复前不实施依赖这些规则的行为。<br>2026-11-11 用户澄清：“【项目】层面，应该明确【AR】、【FR】、【SR】三个具体的人员，任务也基本上是在三者之间流转决定，通常，验收人为发起人，不需要选择。接收人由程序根据规则确定。”关于同一人执行验收：“不会存在这个情况”；关于人员修改权限的原问题：“不是太理解这个问题”。因此不按此前手选任务/跟进主责与验收人的建议实施。已确认项目 Entity/BO 有 `arUserId`、`frUserId`、`srUserId`，尚未发现自动分派映射；继续询问角色职责、任务主责和四类跟进的发起/接收角色、验收例外，以及更换项目角色人员对未完成跟进的影响。业务代码尚未修改。<br>2026-11-11 后续用户答复原文：项目角色“在项目创建时，作为必填字段写入”；换人“已有跟进保持张三，新跟进分给李四”；“方案、打样、报价，都是AR发起，SR去跟进，订单评审，通常是AR发起，FR跟进”；“不是任务主责统一取AR，而是任务发起人目前几个任务类型基本都是AR，执行人是SR或者FR，不代表【主责】是AR。”；“没错，发起人做验收。现有【主责】字段，原有的设计是为了表示【动态】所属人。”；对于创建→执行人、提交→发起人、驳回→执行人的确认及终态处理：“可以，通过、取消后，清空。”<br>本次在既有项目列表弹窗/详情增量加入 UserSelect（参考 `plus-ui-6.X-Vue/src/views/odm/components/OdmPartyPanel.vue` 的单选调用，保留原表单/Grid/路由），项目服务端校验角色必填、有效启用、AR 与执行角色不相同；任务记录实际 AR 发起人，不将 AR 静态写为主责。跟进创建按当前项目 SR/FR 确定执行人、实际 AR 为发起和验收人，沿用事务及 `OdmFollowWorkflowHelper` 启动流程；编辑保留创建时人员快照、当前流程状态和动态主责，不提供普通编辑改派。现有流程监听器在执行/验收/驳回/通过/取消事件维护主责，使用 MyBatis-Plus 显式空值策略写入终态空主责；跟进详情通过既有批量翻译展示人员姓名，party 面板明确关系添加不会改派。无新增页面/业务表/字段，不执行 SQL、部署或发布；不处理 D02～D16 的其他独立事项。<br>2026-11-11：实现提交 `cee1d4dbb` 已创建独立 PR #11（目标 `6.X`，未合并）；本次按澄清后的约定范围完成，更新为“待验收”，等待用户在真实环境测试确认。PR 地址与最终记录由同一 PR 的后续文档提交补齐。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/task/index.vue`；`plus-ui-6.X-Vue/src/views/odm/follow/index.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java#insertByBo`。<br>本次实际变更文件：`docs/基础优化/ODM演示版PRD.md`；`plus-ui-6.X-Vue/src/api/odm/follow/types.ts`；`plus-ui-6.X-Vue/src/views/odm/components/OdmPartyPanel.vue`；`plus-ui-6.X-Vue/src/views/odm/follow/detail.vue`；`plus-ui-6.X-Vue/src/views/odm/follow/index.vue`；`plus-ui-6.X-Vue/src/views/odm/project/detail.vue`；`plus-ui-6.X-Vue/src/views/odm/project/index.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmTaskFollow.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmProjectBo.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmProjectVo.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmTaskFollowVo.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmProjectServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowListener.java`；`ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/service/OdmFollowAssignmentTest.java`；`ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/service/OdmProjectRolesTest.java`；`ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/service/OdmTaskInitiatorTest.java`；`ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/workflow/OdmFollowOwnershipTest.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。<br>2026-11-11 本次业务交付：[PR #11](https://github.com/pzoey/mysys-all/pull/11)，`codex/d01-odm` → `6.X`，待合并；不直接合并。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。<br>2026-11-11，验证人：AI，基线 `d5f0efdb0`，本地 Cloud 环境；本次前端目标文件 oxlint 通过，`pnpm test` 3 项通过，`pnpm build` 通过。Chromium 使用真实项目页面及 UserSelect、模拟 API 验证角色缺失阻止保存，分别选择 AR/FR/SR 后姓名与提交用户 ID 正确，无页面运行异常；这是模拟接口页面验证，不是真实账号联调。`vue-tsc --noEmit` 未通过：与原始基线在相同生成类型声明下均为 24 个错误，忽略代码插入导致的行号变化后诊断完全一致，本次没有新增诊断。后端命令 `bash mvnw -B -ntp -pl ruoyi-modules/ruoyi-odm -am test -DskipTests=false`（本地使用独立 JDK21、代理/CA、工作区 Maven 缓存及 `-Duser.home`）通过：21 个 reactor 模块全部 SUCCESS，ODM 22 项测试通过，其中本次新增 10 项；首次遇到运行时缺少 JDK21 编译器及只读用户目录导致的 MapStruct 缓存失败，已在工作区修复环境后重跑通过，未修改项目构建配置；无演示站、隔离库或登录会话，未执行数据库迁移、真实双账号流程联调或用户页面验收。<br>验证对象：实现提交 `cee1d4dbb`；本次测试源码与该提交一致。新增 10 项覆盖：四类自动分派、拒绝非 AR/缺失角色/执行验收同人、伪造字段保留真实值、项目换人后旧跟进人员不漂移、发起人与主责区分、主责随验收/驳回转换及通过/取消清空。`git diff --check`、PRD 原始内容保留及仅 D01 台账变更检查通过。最终文档回填只更新本项状态、实现/PR/验证记录，不改业务代码，执行文档差异检查；GitHub CI 结果尚未作为本次本地验证结论。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |




#### D02 跟进流程定义及全流程验收

| 字段 | 内容 |
|---|---|
| 需求编号 | D02 |
| 优先级 | P0 |
| 需求类型 | 修复 |
| 需求描述 | 新建跟进依赖已发布图及 wf 列；BootstrapRunner 异常不阻启动 |
| 业务规则 | 核验已有 SQL 和定义，不新建流程引擎；无定义时给业务可理解错误，不能假成功 |
| 验收标准 | 隔离库核对 wf 字段、已发布图和 formPath；连续初始化不重复发布；新建、提交、驳回、再提交、通过、取消分别走通；失败整单回滚 |
| 当前状态 | 待验收 |
| 实现说明 | 未实施本项修复；原盘点分类：D02 / P0 / 待验与必要修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。<br>2026-11-11：基于远端 6.X `d5f0efdb0adcd90c33260f7585ccdad9baddcc41` 开始 D02 核查，独立分支 `fix/odm-d02-follow-assignees`。已读取根 AGENTS、开发规范、编码规范及后端参考，目录树仅发现根 AGENTS。已核查 Bootstrap/Runner/Helper、跟进 Service 与流程 SQL/发布说明：现有自动导入发布及图匹配跳过逻辑；Runner 捕获异常后继续启动；创建跟进在事务内写跟进/责任关系并启动流程。发布说明仍混有自动发布与设计器手动发布步骤。待用户明确初始化失败时是否维持继续启动，以及隔离测试环境、脚本执行状态和测试账号；明确前不实施依赖该答复的变更。<br>2026-11-11 用户后续指示原文：“验证环境，不用这么苛刻，现在整体还是【前期开发】阶段，远远没到上线测试。专注于【开发任务】。”据此本次完成代码与开发检查，不以隔离库或上线联调为开工条件；运行验收留待后续并如实记录。保留初始化异常不中断应用启动的既有策略。同步已合并 D01 的最新 6.X `4efdd27ddd97fdf9747fa7681d6bac6a1beef814`，保留其人员分派和动态主责规则。<br>2026-11-11 本次 D02 开发：复用原 Bootstrap/Helper、DefService/NodeService/getFlowCombineNoDef、FlwDefinitionServiceImpl.publish、WorkflowService 及既有事务。初始化跳过和新实例启动前核验已发布状态、图版本、四节点类型、定义及业务节点 formPath/表单模式、办理人占位、三条无条件 PASS 连线；发布 false 或发布后不是本次导入定义均抛业务异常，默认不覆盖不匹配图。业务保存只核验，不自动初始化/升级。保留 Runner 失败记日志且继续启动。定位到通用启动为 draft、退回首节点为 back，但待办只查 waiting；新增仅供业务服务调用的 activateBusinessTask，复用现有 IFlwInstanceService 查询/更新状态和当前任务查询，将草稿/退回实例的当前任务置为 waiting，不办理或跳过执行节点、不修改其他流程默认行为。Helper 在创建与驳回后调用该接口，关联状态同步为 waiting，驳回后读取监听器最新记录，保留 D01 人员/主责与执行状态。启动缺实例/首任务、分派失败、流程关联写入失败、取消 false 均抛异常，沿用跟进创建/提交/验收/取消的服务事务向外传播失败。修正原流程发布说明中仍要求设计器手工发布的过期步骤。无新页面、表字段或 SQL 执行，不部署。新 Helper 单测先复制现有 OdmFollowOwnershipTest.java，再改为当前业务 API 的正常/失败用例；其他均在原文件增量修改。<br>2026-11-11：实现提交 `51d6f44166d492289c3df1f0443eb58cf855e5a5` 已创建独立 PR #12，目标 6.X，未合并；约定的本轮开发范围完成，状态转为“待验收”。真实 PR 地址与本记录由同一 PR 的后续提交补齐，等待用户明确测试通过。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowFlowBootstrap.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowFlowBootstrapRunner.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowHelper.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowListener.java`。<br>本次实际变更文件：`docs/基础优化/ODM演示版PRD.md`；`ruoyi-api/src/main/java/org/dromara/workflow/api/WorkflowService.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowFlowBootstrap.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowHelper.java`；`ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/workflow/OdmFollowFlowBootstrapTest.java`；`ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/workflow/OdmFollowWorkflowHelperTest.java`；`ruoyi-modules/ruoyi-workflow/src/main/java/org/dromara/workflow/service/impl/WorkflowServiceImpl.java`；`ruoyi-modules/ruoyi-workflow/src/test/java/org/dromara/workflow/service/impl/WorkflowServiceImplEventTest.java`；`script/sql/update/odm_task_follow-流程发布说明.md`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。<br>本次业务交付：[PR #12](https://github.com/pzoey/mysys-all/pull/12)，`fix/odm-d02-follow-assignees` → `6.X`，未合并。 |
| 验证结果 | 2026-11-11：本次已进行远端源码静态核查；未执行编译、单测、数据库初始化、接口联调或页面验收，尚未提供隔离环境及测试账号；未部署或执行迁移。原记录：本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。<br>2026-11-11，验证人 AI，基线 6.X `4efdd27dd`。本地 Git 直接克隆缺少 GitHub HTTPS 凭据，因此通过已授权 GitHub 连接读取本次源码；使用同基线 D01 提交 `4532da2e2` 的 CI 构建产物（run 42977809008、artifact 13836423605）提取真实依赖，JDK21 对本次四个生产 Java 文件及四个相关测试类重新编译，再执行 JUnit Console：24/24 项通过（本次新增 14 项；另含原初始化、动态主责、通用工作流事件回归）。这是本次修改源码的真实编译/单元测试，不是引用历史 CI 通过作为本次结果，也不是完整 Maven reactor 构建。单元模拟覆盖重复初始化、显式升级、缺定义、坏路径/办理人/连线、发布异常/false、不阻断启动、首任务/分派/关联保存失败、创建待办激活、提交→驳回→再提交→通过的调用目标与人员变量、取消失败与成功、终态/无任务拒绝激活，D01 主责场景亦通过；引擎/Mapper 为 mock，不能等同真实工作流引擎/数据库全流程验证。初次本地运行修正了测试夹具的 FlowCombine 引擎依赖、Mockito 嵌套 stub 及 Long 默认值后重跑通过。静态核验既有 wf 三字段来源、formPath、API 权限与事务边界，`git diff --check` 通过。未执行目标库初始化、数据库事务实际回滚、真实账号 API/页面联调或用户验收；用户已明确本轮聚焦前期开发，不以这些运行条件阻塞。GitHub PR CI 在创建后按实际结果追加记录。<br>验证源码对应实现提交 `51d6f4416`；后续仅回填 PR 地址、状态及验证记录并清理目标文件末尾多余空行，不改变业务逻辑。截至本次回填，PR CI run 42981674492 正在运行，尚未声称其通过；本次后续文档提交会触发新的 CI，以 PR 检查页最终结果为准。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |



#### D03 历史多行订单需求完整性保护

| 字段 | 内容 |
|---|---|
| 需求编号 | D03 |
| 优先级 | P0 |
| 需求类型 | 修复 |
| 需求描述 | 多行历史需求打开仅 `data.lines?.[0]`，保存 `lines:[line]`；Service 删除旧行后全量插入 |
| 业务规则 | 本期单行 UI 保留；多行历史记录必须完整保留，最小可先明确只读，不能静默截断 |
| 验收标准 | 含 2 行需求打开和尝试保存后行数/版本/总金额不变；单行需求创建、改量、刷新正常；不得为本项扩展多行编辑业务 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D03 / P0 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/order-demand/detail.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmOrderDemandServiceImpl.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D04 任务计划结束日期字段统一

| 字段 | 内容 |
|---|---|
| 需求编号 | D04 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | 任务弹窗/API 类型为 planCompleteDate，BO/Service 为 planEndDate；`plus-ui-6.X-Vue/src/views/odm/task/index.vue`、`plus-ui-6.X-Vue/src/api/odm/task/types.ts`、`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmTaskBo.java` |
| 业务规则 | 计划结束沿用既有 planEndDate；不新增同义字段 |
| 验收标准 | 弹窗填日期后请求携带 planEndDate，详情与库回显相同，逾期计算使用该值；再次编辑不丢日期 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D04 / P1 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/task/index.vue`；`plus-ui-6.X-Vue/src/api/odm/task/types.ts`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmTaskBo.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D05 普通编辑的冻结与状态流转控制

| 字段 | 内容 |
|---|---|
| 需求编号 | D05 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | 普通任务 updateByBo 不调用 changeStage 的冻结校验；跟进编辑弹窗可改 execStatus，updateByBo 未调用 assertNotFrozen |
| 业务规则 | 对已有冻结/流程规则补齐普通更新入口；执行状态只能通过已有业务动作改变；完整 VO 回传不能覆盖流程派生字段 |
| 验收标准 | 暂停项目下用弹窗/详情/API 均不能改任务阶段或跟进业务内容；普通 PUT 改 execStatus/wf 字段被拒或忽略；正常编辑备注不倒退流程；冻结下取消是否允许保留为待确认规则 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D05 / P1 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java`；`plus-ui-6.X-Vue/src/views/odm/task/detail.vue`；`plus-ui-6.X-Vue/src/views/odm/follow/index.vue`；`plus-ui-6.X-Vue/src/views/odm/follow/detail.vue`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D06 缓存列表的关联跳转与开单

| 字段 | 内容 |
|---|---|
| 需求编号 | D06 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | 对象链接给缓存列表传 query；`plus-ui-6.X-Vue/src/views/odm/*/index.vue` 只 onMounted 读取；AppMain 缓存 key 为 path |
| 业务规则 | 复用既有 Grid 外部条件接口处理每次对象定位；普通切换保留查询，明确跳转覆盖相应关联条件 |
| 验收标准 | 先打开客户列表，再从国家 A/B 连续进入，结果分别仅 A/B；任务→跟进 openAdd 在已有页签也弹出且任务正确；不会重复弹窗或污染别的缓存页 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D06 / P1 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/objectNav.ts`；`plus-ui-6.X-Vue/src/views/odm/customer/index.vue`；`plus-ui-6.X-Vue/src/views/odm/follow/index.vue`；`plus-ui-6.X-Vue/src/components/BizDataGrid/index.vue`；`plus-ui-6.X-Vue/src/layout/components/AppMain.vue`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D07 任务品牌条件的服务端过滤

| 字段 | 内容 |
|---|---|
| 需求编号 | D07 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | `plus-ui-6.X-Vue/src/views/odm/task/index.vue#toTaskQuery` 传 brandId，`OdmTaskServiceImpl#buildQueryWrapper` 不使用 |
| 业务规则 | 有条件标签必须有真实服务端过滤，不做前端伪过滤 |
| 验收标准 | 建两个品牌同客户的任务，从品牌进入任务列表只返回目标品牌；清除标签恢复全部；请求与返回证据一致 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D07 / P1 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/task/index.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D08 关联对象删除保护

| 字段 | 内容 |
|---|---|
| 需求编号 | D08 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | 客户/品牌/项目/任务删除直接 deleteByIds；跟进删除不处置实例 |
| 业务规则 | 沿用已存在的引用保护语义补删除校验，不做级联删除；存量关联不能成为孤儿 |
| 验收标准 | 有品牌的客户、有任务的项目、有跟进/商品/需求的任务、未结流程跟进禁止误删并提示；无引用对象删除正常；不出现首页残留不可打开待办 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D08 / P1 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmCustomerServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBrandServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmProjectServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D09 缺失记录的详情空态

| 字段 | 内容 |
|---|---|
| 需求编号 | D09 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | 品牌/任务/跟进 queryById 把可能 null 的 VO 放入 List.of |
| 业务规则 | 无记录时返回项目统一业务提示/空态，不能 NPE |
| 验收标准 | 删除记录后用旧链接访问 3 类详情，均无 500 堆栈、无上一条数据残留；回列表仍可用 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D09 / P1 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBrandServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D10 责任关系与流程改派一致性

| 字段 | 内容 |
|---|---|
| 需求编号 | D10 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | party 面板可添加 executor/acceptor，但只写关系表；人员改动仅 upsert 新 party |
| 业务规则 | 区分“协同关系”与真实主责/办理人；维护来源字段时同步现有 WorkflowService；禁止靠新增关系伪装改派 |
| 验收标准 | 改派 A→C 后执行待办只归 C，旧 A 不再以当前执行人出现；协同移除再添加不报唯一键；保留业务操作审计；不造第二套责任人表 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D10 / P1 / 补充与修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/components/OdmPartyPanel.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBizPartyServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskFollowServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/workflow/OdmFollowWorkflowHelper.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D11 附件下载与上传权限

| 字段 | 内容 |
|---|---|
| 需求编号 | D11 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | `OdmFilePanel.vue` 已关联表无下载；上传不按 add 权限隐藏 |
| 业务规则 | 复用既有 OSS 下载能力和权限；只删业务关联 |
| 验收标准 | 上传后刷新可见原文件名，点击可取回原文件；无新增权限不出现上传入口；删除关联不误删其他业务共享 OSS；超限/失败不提示成功 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D11 / P1 / 补充与修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/components/OdmFilePanel.vue`；`plus-ui-6.X-Vue/src/plugins/download.ts`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBizFileServiceImpl.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D12 普通角色的跟进访问与办理

| 字段 | 内容 |
|---|---|
| 需求编号 | D12 |
| 优先级 | P1 |
| 需求类型 | 修复 |
| 需求描述 | 跟进详情无条件请求 byTask 商品/需求接口，普通执行人可能缺相关 list 权限 |
| 业务规则 | 最小演示角色能加载所需数据，非报价/评审不应被无关接口失败阻断；不得一律授超级管理员 |
| 验收标准 | A/B 普通角色打开方案跟进无 403；报价/评审能按必要授权打开引用对象；第三账号不能办理别人的流程；隐藏详情路由可达 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D12 / P1 / 待验与必要修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/follow/detail.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/controller/OdmSalesProductController.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/controller/OdmOrderDemandController.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D13 ODM 枚举展示一致性

| 字段 | 内容 |
|---|---|
| 需求编号 | D13 |
| 优先级 | P2 |
| 需求类型 | 修复 |
| 需求描述 | 项目/任务详情 execOptions 只有 1–5，跟进有 6；页面重复定义阶段/状态数组 |
| 业务规则 | 本期只统一 ODM 展示文案与既有枚举值，不建设元数据字典系统 |
| 验收标准 | 取消跟进在列表、项目、任务、跟进详情均显示“已取消”，不裸露 6；三类任务名称一致 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D13 / P2 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/project/detail.vue`；`plus-ui-6.X-Vue/src/views/odm/task/detail.vue`；`plus-ui-6.X-Vue/src/views/odm/follow/detail.vue`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D14 切换任务时清理订单商品引用

| 字段 | 内容 |
|---|---|
| 需求编号 | D14 |
| 优先级 | P2 |
| 需求类型 | 修复 |
| 需求描述 | 订单新建切换任务，onTaskChange 无有效商品分支不清 line；旧行显示可能残留 |
| 业务规则 | 切换任务清空旧商品/档价/金额，无商品时不可提交 |
| 验收标准 | 选有商品任务再切到无商品任务，不显示旧版本，不携带旧 productId；返回有商品任务可正常创建 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D14 / P2 / 修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/order-demand/detail.vue`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D15 商品与订单编辑政策确认

| 字段 | 内容 |
|---|---|
| 需求编号 | D15 |
| 优先级 | P2 |
| 需求类型 | 修复 |
| 需求描述 | 商品 UI readonly 无效或被引用，后端只拒被引用；需求被引用仍可改；商品/需求未冻结校验 |
| 业务规则 | 先确认无效版本、引用需求、暂停任务的编辑政策；不把未知业务规则自行落地 |
| 验收标准 | 确认后前后端同一拒绝/放行行为，旧订单版本和金额不得因新商品生效自动改变 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D15 / P2 / 待确认后修复。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`plus-ui-6.X-Vue/src/views/odm/sales-product/detail.vue`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmSalesProductServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmOrderDemandServiceImpl.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D16 暂停计时及通知边界核对

| 字段 | 内容 |
|---|---|
| 需求编号 | D16 |
| 优先级 | P2 |
| 需求类型 | 修复 |
| 需求描述 | `OdmOverdueUtils.mergePause` 累加项目/任务暂停；日批钉钉映射及 dedupe 存缺口 |
| 业务规则 | 演示只承诺已验过的单层暂停及站内路径；重叠暂停和钉钉通知未验不宣称完成 |
| 验收标准 | 用重叠/不重叠日期核对业务口径；钉钉若不在本周范围不补集成、不安排真实发送 |
| 当前状态 | 待处理 |
| 实现说明 | 未实施本项修复；原盘点分类：D16 / P2 / 待确认。现状及缺口见第 3 节和本项需求描述，后续逐次追加实现与状态变更，不覆盖原始分析。 |
| 涉及文件 | 实际变更文件：无（本次只完善管理机制）；候选参考：`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/util/OdmOverdueUtils.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmNotifyServiceImpl.java`；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/job/OdmOverdueNotifyJob.java`。 |
| 对应 PR | 尚无本项业务交付 PR；第 1.1 节的历史 PR 只作来源，不能据此判定完成。 |
| 验证结果 | 本项仅有原盘点静态代码分析；未新增运行验证，原触发证据保留于需求描述；待按验收标准实际验证。 |
| 验收记录 | 尚无用户明确确认测试通过；待验收时按第 4.1 节记录，失败与复验历史追加在此。 |

#### D17 统一 PRD 需求管理与开发验收闭环

| 字段 | 内容 |
|---|---|
| 需求编号 | D17 |
| 优先级 | P1 |
| 需求类型 | 优化 |
| 需求描述 | 按本次用户任务，将本 PRD 作为 ODM 当前阶段唯一需求、开发进度和验收记录依据，并由根 AGENTS.md 强制执行。 |
| 业务规则 | D01～D16 原编号、详细分析、代码路径、业务规则和验收标准全部保留；每项具备统一字段；状态仅使用五个规定值；只有用户明确确认测试通过才能已验收；失败重开原编号；暂缓保留分析；不新增平行台账、管理模块或扩展业务。 |
| 验收标准 | D01～D16 各一项且原文内容完整；统一字段齐全；内部编号、链接及规则一致；AGENTS.md 自动读取并要求全流程回填 PRD；本 PR 的 Git 差异仅包含本 PRD 和 AGENTS.md，无 Java/Vue/SQL 改动；独立 PR 提交且不直接合并；由用户检查并明确确认通过。 |
| 当前状态 | 待验收 |
| 实现说明 | 2026-11-11：登记本次机制需求，基于原详细分析调整为逐项台账，补充唯一管理入口、编号规则、五状态、开发与用户验收闭环；不实施 D01～D16 业务修复。<br>2026-11-11：完成文档调整并提交 PR #10，由进行中转为待验收；等待用户确认，不代表已验收。 |
| 涉及文件 | `docs/基础优化/ODM演示版PRD.md`；`AGENTS.md`。 |
| 对应 PR | [PR #10](https://github.com/pzoey/mysys-all/pull/10)；目标分支 6.X，待合并，本次不直接合并。 |
| 验证结果 | 2026-11-11，验证人：AI；本地文档检查，基线 `e3e5a3038`，实现提交 `aa92eb595`，PR 中包含地址/状态回填的后续文档提交亦需复查。预期：原分析不丢失、台账/规则一致且仅两文件变更；实际：D01～D16 原四列逐字段全文保留，第 1/2/3/5 节逐字保留，第 6 节八场景和第 7 节待确认事项保留；D01～D17 连续唯一、每项 12 字段齐全、类型及状态合法、引用一致；AGENTS 十条规则一致、相对链接有效；Git 差异仅授权两文件，开发规范逐字未变，`git diff --check` 通过。限制：只验证文档完整性与一致性，没有业务代码修改、业务运行测试或用户验收。 |
| 验收记录 | 尚无用户明确确认测试通过。2026-11-11：文档交付后等待用户检查 PR #10 与本项验收标准；用户“已经合并，请开始”指 PR #9 合并和本任务开始，不是 D17 测试通过确认。用户确认、失败及复验记录后续追加于此。 |


#### D18 MCP 公网入口 API Key 鉴权

| 字段 | 内容 |
|---|---|
| 需求编号 | D18 |
| 优先级 | P0 |
| 需求类型 | 修复 |
| 需求描述 | 修复公网 /mcp 匿名客户端能够初始化会话并读取工具列表的问题，先为钉钉智能体接入增加入口 API Key 校验。 |
| 业务规则 | 仅拦截 /mcp 及其子路径，不影响普通 Web API；从部署环境变量 MCP_API_KEY 读取密钥，客户端在 X-API-Key 请求头携带；未配置密钥时拒绝访问（503），缺失或错误密钥返回 401；当前仅认证调用应用，不推断钉钉员工身份，也不替代后续业务权限。 |
| 验收标准 | 未配置密钥拒绝访问；无密钥或错误密钥无法初始化、列出或调用工具；正确密钥可正常完成 MCP initialize、tools/list；普通 Web API 不受影响；密钥不写入仓库。 |
| 当前状态 | 待验收 |
| 实现说明 | 2026-11-11：根据匿名 initialize 200 和 tools/list 200 的实际响应确认入口风险。新增独立 Servlet Filter，覆盖 MCP 入口全部 HTTP 方法，使用常量时间字节比较，未配置时拒绝访问。增加 MCP_DEBUG_REQUEST=true 时记录请求头及路径的诊断日志，认证凭证等敏感头脱敏；未实现员工级身份映射、OAuth 或部署。 |
| 涉及文件 | `ruoyi-common/ruoyi-common-mcp/src/main/java/org/dromara/common/mcp/config/McpApiKeyFilterConfiguration.java`；`docs/基础优化/ODM演示版PRD.md`。 |
| 对应 PR | [PR #13](https://github.com/pzoey/mysys-all/pull/13)；目标分支 6.X，独立 Draft PR，不直接合并。 |
| 验证结果 | 本次仅静态核查实现与路径，未运行编译、单测、部署或携带密钥的 MCP 联调；待测试环境验证正确/错误/缺失密钥分支。 |
| 验收记录 | 尚无用户明确确认测试通过，不得标记已验收。 |

#### D19 ODM 客户消息中心（客户消息与消息沟通）

| 字段 | 内容 |
|---|---|
| 需求编号 | D19 |
| 优先级 | P1 |
| 需求类型 | 新增 |
| 需求描述 | 2026-11-12 用户明确授权：在 ODM 中建设客户消息与消息沟通，保存外部消息原文、线程、参与人和附件，关联客户、品牌、项目、线索任务，为 AR Agent 提供真实业务 MCP 工具。 |
| 业务规则 | 客户消息是外部原始信息入口，消息沟通是交互记录，项目和线索任务承载业务；单条消息至多一个客户，可关联多个业务对象；沟通可关联多条消息；外部消息按账户及外部 ID 幂等；原文与 AI 摘要分离，AI 建议不自动成为正式事实；人工确认记录真实登录身份，不信任请求 operatorId；沿用现有用户、角色、数据权限、OSS/ODM 文件关联、通知及 Workflow；禁止 AI 自动对外发信，不开展生产部署、真实邮箱接入、SR/FR 工作流、Agent 调度、RAG、通用消息中台或规则引擎。必要新表及字段由本次任务明确授权，使用独立增量 SQL，不执行迁移。 |
| 验收标准 | 数据模型、字段/索引/关联/约束说明齐全；原文、线程、参与人、附件可保存查询；支持消息搜索、关联、去重、处理状态及审计；沟通历史按客户及业务对象分页；支持 AI 分析保存、人工修正确认及转业务跟进；实现邮件账户、适配、同步游标/日志/失败重试基础能力；提供用户要求的 15 项 MCP 业务方法及输入/返回 Schema，执行身份、功能和行级权限及业务校验；客户、项目、任务页面可查沟通；文档、PRD、基本编译验证及独立 PR 完整，目标 6.X，待验收，不自行合并。未接真实邮箱不声称同步成功。 |
| 当前状态 | 待验收 |
| 实现说明 | 2026-11-12：完成全部本次开发范围，PR #15进入待验收；修复附件元数据与展示VO同名的编译错误，新增无Servlet数据权限作用域及测试，账户按负责人/部门应用既有角色数据范围。消息详情提供受权限约束的客户、历史项目和关联任务上下文；列表不装载原文大字段。<br> 2026-11-12 用户澄清：直接在现有分支继续；MCP传钉钉员工ID，复用业务系统记录；AI结果由外部审批流程确认后通过MCP写入，系统承担记录和沉淀；需要客户联系人表。已按此更新实现：12张物理表、共享Service、15项真实MCP工具、IMAPS接收/游标/日志/任务、联系人与沟通页面及客户/项目/任务详情集成。员工映射复用sys_social.access_code，不另建员工绑定；审批来源/编号及确认内容单独归档，不重复发起审批。原始邮件不可编辑，HTML按文本显示。数据库及菜单脚本仅编写，尚未执行。<br>前序检查历史保留： 2026-11-12：创建独立分支 codex/odm-customer-message-center；已读取根 AGENTS、PRD、开发规范及编码规范入口，检查仓库目录、现有 MCP API Key Filter、MCP 模拟工具、客户实体与客户列表。发现：现有 MCP 只验证应用 API Key，演示 callerUserId 明确未经身份验证；客户无独立详情页；ODM 客户实体无 email/contactId，仓库目录未发现联系人模块。关键待明确：真实 MCP 调用身份采用受限服务账号还是员工身份；人工确认是否限定 Web 登录人员；contactId 是否本期新增轻量客户联系人。页面方案：列表复制现有 ODM Grid 页面；消息/沟通详情复制项目详情卡片/Tab；文件复用 OdmFilePanel/现有 OSS；客户入口在现有列表增量集成或按确认增加详情。命令行 git ls-remote 因缺少 GitHub 凭据失败，GitHub 连接可读取及写入；尚未具备本地编译条件。业务代码尚未实施，待关键模型澄清。 |
| 涉及文件 | 实际变更详见同PR差异；新后端主要为ruoyi-odm的OdmMessageCenterController、IOdmMessageCenterService/OdmMessageCenterServiceImpl、OdmMessageSyncService、message适配包、mcp/OdmMessageToolsConfiguration、12组Entity/Mapper/VO、请求BO；ruoyi-api新增DingTalkIdentityService/BusinessFileIngress，ruoyi-system实现复用绑定及文件上传；LoginHelper增加受控服务端身份作用域；前端messageCenter API、消息/沟通/账户/客户详情及3个业务面板，项目/任务/客户列表增量集成，OdmFilePanel及OdmBizFileServiceImpl增量权限保护。数据库变更：script/sql/update/update_odm_customer_message_center.sql（12张新表）及update_odm_customer_message_menu.sql（菜单/权限，不自动全授角色）。文档：客户消息中心设计与实现说明.md、客户消息中心_MCP_API_List.json（15项输入及返回Schema）。<br>前序记录： 本次实际修改：docs/基础优化/ODM演示版PRD.md。已核查参考：ruoyi-common/ruoyi-common-mcp/src/main/java/org/dromara/common/mcp/config/McpApiKeyFilterConfiguration.java、OdmMcpDemoToolsConfiguration.java；ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmCustomer.java；plus-ui-6.X-Vue/src/views/odm/customer/index.vue。数据库变更及 MCP 方法实现：尚未编写。 |
| 对应 PR | [PR #15](https://github.com/pzoey/mysys-all/pull/15)，目标6.X，现有分支codex/odm-customer-message-center；2026-11-12用户明确授权合并至6.X，合并结果以该PR页面为准，需求仍待验收。 |
| 数据库变更 | 独立增量DDL与菜单脚本：`script/sql/update/update_odm_customer_message_center.sql`、`script/sql/update/update_odm_customer_message_menu.sql`，12张新表，未执行。原始消息幂等、联系人邮箱检索、消息线程、业务关系唯一、沟通请求幂等、审批来源唯一及处理/同步历史索引已编写。 |
| MCP接口清单 | `searchCustomerMessages`、`getCustomerMessageDetail`、`getMessageThread`、`getMessageAttachments`、`getCustomerCommunicationHistory`、`getBusinessCommunicationHistory`、`createCustomerCommunication`、`updateCustomerMessageStatus`、`linkCustomerMessage`、`unlinkCustomerMessage`、`saveMessageAiAnalysis`、`confirmMessageAnalysis`、`getMessageProcessingInbox`、`createLeadTaskFromMessage`、`getMessageSyncStatus`；真实业务工具，共15项，合同见同目录《客户消息中心_MCP_API_List.json》。 |
| 验证结果 | 2026-11-12，AI验证，代码提交 `1881afac63602c1c0e18ecb3f8bb5109a5954a30`，GitHub Actions [CI #30](https://github.com/pzoey/mysys-all/actions/runs/43141071785)：`mvn -B -ntp -pl ruoyi-admin -am test -DskipTests=false`、`mvn -B -ntp -pl ruoyi-admin -am package -DskipTests`、前端 `pnpm install --frozen-lockfile` / `pnpm build` 均成功，前后端构建产物上传成功。新增测试实际执行6项：LoginHelperServiceUserTest 2项、DataPermissionServiceContextTest 1项、ImapMessageChannelAdapterTest 2项、OdmMessageThreadTest 1项，均0失败/0错误/0跳过。此前CI #27在附件VO构造器处编译失败，已修复并由本轮完整复验通过；中间提交触发的旧流水线被新提交自动取消，不作为通过证据。另有本地ODM125份Java语法解析、25份Vue SFC脚本/模板编译、15项Schema完整性检查、基线24份SQL新增菜单ID无冲突检查。未执行数据库迁移、真实邮箱同步、MCP业务联调或页面业务验收；这些未验证项不冒充通过。后续仅更新本项文档和Schema的空值/日期说明，不改本次通过CI的业务代码，不重复运行全工程构建。<br>前序验证历史保留： 2026-11-12：Java编译器语法解析覆盖ODM124份源码（含新增测试）及服务身份相关源码，无语法错误；Vue compiler-sfc覆盖25份ODM页面/组件的script setup及模板编译，错误0；15项工具Schema名称唯一且包含input/outputSchema。限制：本地只取得任务相关源码，未完成全工程依赖编译；MIME/线程/身份作用域JUnit已编写，尚未执行。正在通过独立Draft PR触发仓库现有CI；未执行SQL/真实邮箱/页面验收。不把语法解析当作完整编译或业务实测。<br>前序记录： 2026-11-12：完成上述静态核查；需求编号按当前分支最大 D18 递增为 D19，保留原台账。未运行编译、单测、SQL、真实邮箱同步、MCP 业务联调或页面验收。 |
| 验收记录 | 尚无用户明确确认测试通过。2026-11-12：用户明确回复“合并”，授权PR #15合并至6.X；此指令仅为合并授权，不作为测试通过或已验收确认，需求继续保持待验收。 |


<details>
<summary>D19 本次实际变更文件（91项）</summary>

```text
docs/基础优化/ODM演示版PRD.md
docs/基础优化/客户消息中心_MCP_API_List.json
docs/基础优化/客户消息中心设计与实现说明.md
plus-ui-6.X-Vue/src/api/odm/messageCenter/index.ts
plus-ui-6.X-Vue/src/api/odm/messageCenter/types.ts
plus-ui-6.X-Vue/src/views/odm/communication/detail.vue
plus-ui-6.X-Vue/src/views/odm/communication/index.vue
plus-ui-6.X-Vue/src/views/odm/components/OdmCommunicationPanel.vue
plus-ui-6.X-Vue/src/views/odm/components/OdmContactPanel.vue
plus-ui-6.X-Vue/src/views/odm/components/OdmFilePanel.vue
plus-ui-6.X-Vue/src/views/odm/components/OdmMessageRelationsForm.vue
plus-ui-6.X-Vue/src/views/odm/customer-message/detail.vue
plus-ui-6.X-Vue/src/views/odm/customer-message/index.vue
plus-ui-6.X-Vue/src/views/odm/customer/detail.vue
plus-ui-6.X-Vue/src/views/odm/customer/index.vue
plus-ui-6.X-Vue/src/views/odm/message-account/index.vue
plus-ui-6.X-Vue/src/views/odm/project/detail.vue
plus-ui-6.X-Vue/src/views/odm/task/detail.vue
ruoyi-api/src/main/java/org/dromara/system/api/BusinessFileIngress.java
ruoyi-api/src/main/java/org/dromara/system/api/DingTalkIdentityService.java
ruoyi-common/ruoyi-common-mybatis/src/main/java/org/dromara/common/mybatis/helper/DataPermissionHelper.java
ruoyi-common/ruoyi-common-mybatis/src/test/java/org/dromara/common/mybatis/helper/DataPermissionServiceContextTest.java
ruoyi-common/ruoyi-common-satoken/src/main/java/org/dromara/common/satoken/utils/LoginHelper.java
ruoyi-common/ruoyi-common-satoken/src/test/java/org/dromara/common/satoken/utils/LoginHelperServiceUserTest.java
ruoyi-modules/ruoyi-odm/pom.xml
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/controller/OdmMessageCenterController.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmCommunicationMessage.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmCustomerCommunication.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmCustomerContact.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmCustomerMessage.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageAccount.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageAnalysis.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageAttachment.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageParticipant.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageProcessing.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageRelation.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageSync.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/OdmMessageThread.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmCustomerCommunicationBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmCustomerContactBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmMessageAccountBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmMessageAnalysisBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmMessageConfirmationBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmMessageLeadTaskBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmMessageQueryBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmMessageRelationBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmMessageStatusBo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmCommunicationDetailVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmCommunicationMessageVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmCustomerCommunicationVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmCustomerContactVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmCustomerMessageVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageAccountVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageAnalysisVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageAttachmentVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageBusinessContextVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageDetailVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageFileVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageParticipantVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageProcessingVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageRelationVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageSyncVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/vo/OdmMessageThreadVo.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/job/OdmMessageSyncJob.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmCommunicationMessageMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmCustomerCommunicationMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmCustomerContactMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmCustomerMessageMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageAccessMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageAccountMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageAnalysisMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageAttachmentMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageParticipantMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageProcessingMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageRelationMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageSyncMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mapper/OdmMessageThreadMapper.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/mcp/OdmMessageToolsConfiguration.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/message/ImapMessageChannelAdapter.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/message/MessageChannelAdapter.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/IOdmMessageCenterService.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmBizFileServiceImpl.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmMessageCaller.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmMessageCenterServiceImpl.java
ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmMessageSyncService.java
ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/message/ImapMessageChannelAdapterTest.java
ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/service/impl/OdmMessageThreadTest.java
ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/BusinessFileIngressImpl.java
ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/DingTalkIdentityServiceImpl.java
script/sql/update/update_odm_customer_message_center.sql
script/sql/update/update_odm_customer_message_menu.sql
```

</details>

## 5. 页面一致性与复用清单

八个对象普通列表已统一为 `plus-ui-6.X-Vue/src/components/BizDataGrid/index.vue`，不能继续列为“六个列表未迁移”。组件负责表头筛选、标签、排序、分页、列显隐、主题/密度；`src/hooks/table/useGridQuery.ts` 负责查询状态/过期请求；页面负责 Query 适配。项目/国家支持 contains/eq，其他页面多为 contains 与单枚举，不能展示服务端未实现的操作符。

详情沿用现有卡片、表单、页签、内嵌 el-table，不为外观统一强迁移。项目/任务子表最多 200 条且无完整分页，本周小样本可演示，禁止称为全部汇总明细。人员面板已有 UserSelect 用例；附件面板已有 FileUpload；流程记录复用 `plus-ui-6.X-Vue/src/components/Process/approvalRecord.vue`。具体复制源、差异和禁止照抄缺陷见同目录《AI程序员开发规范》。

页面主要不一致：列表与详情的字段/枚举重复，任务日期不同名；完整 VO 直接回写；详情业务字段仍出现 `design_type/sample_type` 等技术占位文字；商品/订单单据界面含较多实现说明；按钮显隐只覆盖功能权限，未完全覆盖冻结状态和真实办理人。只在本期页面修正，不扩展到全站。

## 6. 演示验收场景与放行标准

以下均为待执行验收，不是本次已执行结果。所有 P0、P1 均已验收且本节相应演示场景经用户明确确认测试通过后，才能宣称完整业务演示可用；P2 未完成需逐项说明影响，不自动纳入开发。

1. **主数据到任务**：普通业务账号建立国家、客户、品牌、项目和任务；品牌跨客户选择被拒；项目已有任务不能改客户；任务日期、主责、验收人刷新保持。对应 D01/D04。
2. **阶段矩阵**：阶段 1 无普通开单，2/3/4/5 分别允许方案/打样/报价/订单评审，6/7 普通和提前都禁止；翻单未填调整不能方案/打样，提前必填原因且需专用权限。依据 `OdmFollowMatrix`，不新设计流程。
3. **双账号验收**：A 执行、B 验收；A 首页进入、开始、提交；B 首页进入、驳回；A 再提交；B 通过；跟进状态、日期、流程记录一致。第三账号不能冒办；取消另用一条数据验证。对应 D02/D05/D12。
4. **商品与定价**：销售单位“个”，MOQ 100，构成用量 2 × 单价 1.2345 得构成小计 2.4690；阶梯 `[100,200)` 单价 5，`[200,∞)` 单价 4；数量 99 拒绝，100 命中 5，200 命中 4，订单金额 800.00。构成四位、订单金额两位，HALF_UP，以服务端为准。
5. **版本不漂移**：订单引用 V1 后复制商品到 V2，V1 订单再次保存仍引用 V1；新订单用 V2；报价仅引用当前有效版本（原引用可保留）；报价对照不自动改确认价/客户确认。多行历史需求不得丢行。对应 D03/D15。
6. **暂停及引用保护**：暂停/恢复项目或任务，新增跟进、阶段修改、普通编辑按统一冻结规则执行；子对象引用删除被拒；无效详情显示明确空态。对应 D05/D08/D09。
7. **导航、缓存与表格**：新页和已打开页都从国家连续切客户/品牌/项目/任务/跟进/商品/订单；A/B 两对象不串数据；筛选、排序、翻页后切换/F5 保留查询；关闭后重开重置；第 21 页签被提示；登出换账号无前账号查询残留。对应 D06/D07。
8. **附件与协同**：上传/重新打开/下载/删除关联，移除再添加协同，改派待办与人员一致；无权限按钮不展示且直接 API 被拒。对应 D10/D11。

验收记录至少含场景编号、基线 commit、环境标识、账号角色、业务 ID、预期/实际、截图或请求响应、通过/失败、失败问题号。不得把历史 PR 单测、接口 200、空列表等同于业务验收通过。

## 7. 待确认事项

- 演示站 URL、隔离库及已有脚本执行清单、当前部署 commit、A/B/第三账号角色；当前只有源码可证明，无法证明库和站点状态。
- 任务主责、跟进执行与验收人默认归属；是否允许同一人执行验收；修改人员的业务权限。既有字段和流程支持承载，不新加表字段。
- 暂停/终止状态下取消是否允许；客户确认是否仍允许修改；商品/订单写入冻结政策；已被评审引用的需求是否冻结。
- 无效但未引用商品版本能否编辑；历史多行需求的数量及先只读保护是否足够；不得未经确认扩展多行录入。
- 项目与任务重叠暂停的计时口径；项目汇总与任务列表已完成任务逾期展示差异是否需要本周处理。
- 是否明确要求 Excel 导入、日历、钉钉真实通知；当前不计入本周必交。角色 SQL 的执行不能由文档存在推定。
- 业务数据量是否可能超过详情固定 200 条；若会影响现场，先确认演示数据与分页范围。

以上未确认项保持未确认，不以猜测补齐。涉及的澄清结论及用户答复必须回填第 4.3 节对应需求；确属新需求先分配新编号，不在本节另行维护进度或验收状态。本文没有部署、初始化、发布或真实消息发送授权。

