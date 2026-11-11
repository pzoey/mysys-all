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

| ID / 优先级 / 类型 | 用户操作与触发证据 | 业务规则及预期结果 | 具体验收标准 |
|---|---|---|---|
| D01 / P0 / 补充 | 从页面新建任务再新建跟进；`plus-ui-6.X-Vue/src/views/odm/task/index.vue`、`plus-ui-6.X-Vue/src/views/odm/follow/index.vue` 无人员控件；`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/service/impl/OdmTaskServiceImpl.java#insertByBo` 不补 owner；Helper 拒绝 mainUserId 空 | 复用 UserSelect 维护既有 owner/main/accept 字段；责任关系与流程一致；不以手改库作为客户操作。缺失时保存前明确提示；默认归属需业务确认 | 全新项目下任务经页面选 A 主责、B 验收；新跟进成功且执行待办归 A，提交后归 B；刷新仍显示正确人员；party 单独加人不能伪装流程已改派 |
| D02 / P0 / 待验与必要修复 | 新建跟进依赖已发布图及 wf 列；BootstrapRunner 异常不阻启动 | 核验已有 SQL 和定义，不新建流程引擎；无定义时给业务可理解错误，不能假成功 | 隔离库核对 wf 字段、已发布图和 formPath；连续初始化不重复发布；新建、提交、驳回、再提交、通过、取消分别走通；失败整单回滚 |
| D03 / P0 / 修复 | 多行历史需求打开仅 `data.lines?.[0]`，保存 `lines:[line]`；Service 删除旧行后全量插入 | 本期单行 UI 保留；多行历史记录必须完整保留，最小可先明确只读，不能静默截断 | 含 2 行需求打开和尝试保存后行数/版本/总金额不变；单行需求创建、改量、刷新正常；不得为本项扩展多行编辑业务 |
| D04 / P1 / 修复 | 任务弹窗/API 类型为 planCompleteDate，BO/Service 为 planEndDate；`plus-ui-6.X-Vue/src/views/odm/task/index.vue`、`plus-ui-6.X-Vue/src/api/odm/task/types.ts`、`ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/domain/bo/OdmTaskBo.java` | 计划结束沿用既有 planEndDate；不新增同义字段 | 弹窗填日期后请求携带 planEndDate，详情与库回显相同，逾期计算使用该值；再次编辑不丢日期 |
| D05 / P1 / 修复 | 普通任务 updateByBo 不调用 changeStage 的冻结校验；跟进编辑弹窗可改 execStatus，updateByBo 未调用 assertNotFrozen | 对已有冻结/流程规则补齐普通更新入口；执行状态只能通过已有业务动作改变；完整 VO 回传不能覆盖流程派生字段 | 暂停项目下用弹窗/详情/API 均不能改任务阶段或跟进业务内容；普通 PUT 改 execStatus/wf 字段被拒或忽略；正常编辑备注不倒退流程；冻结下取消是否允许保留为待确认规则 |
| D06 / P1 / 修复 | 对象链接给缓存列表传 query；`plus-ui-6.X-Vue/src/views/odm/*/index.vue` 只 onMounted 读取；AppMain 缓存 key 为 path | 复用既有 Grid 外部条件接口处理每次对象定位；普通切换保留查询，明确跳转覆盖相应关联条件 | 先打开客户列表，再从国家 A/B 连续进入，结果分别仅 A/B；任务→跟进 openAdd 在已有页签也弹出且任务正确；不会重复弹窗或污染别的缓存页 |
| D07 / P1 / 修复 | `plus-ui-6.X-Vue/src/views/odm/task/index.vue#toTaskQuery` 传 brandId，`OdmTaskServiceImpl#buildQueryWrapper` 不使用 | 有条件标签必须有真实服务端过滤，不做前端伪过滤 | 建两个品牌同客户的任务，从品牌进入任务列表只返回目标品牌；清除标签恢复全部；请求与返回证据一致 |
| D08 / P1 / 修复 | 客户/品牌/项目/任务删除直接 deleteByIds；跟进删除不处置实例 | 沿用已存在的引用保护语义补删除校验，不做级联删除；存量关联不能成为孤儿 | 有品牌的客户、有任务的项目、有跟进/商品/需求的任务、未结流程跟进禁止误删并提示；无引用对象删除正常；不出现首页残留不可打开待办 |
| D09 / P1 / 修复 | 品牌/任务/跟进 queryById 把可能 null 的 VO 放入 List.of | 无记录时返回项目统一业务提示/空态，不能 NPE | 删除记录后用旧链接访问 3 类详情，均无 500 堆栈、无上一条数据残留；回列表仍可用 |
| D10 / P1 / 补充与修复 | party 面板可添加 executor/acceptor，但只写关系表；人员改动仅 upsert 新 party | 区分“协同关系”与真实主责/办理人；维护来源字段时同步现有 WorkflowService；禁止靠新增关系伪装改派 | 改派 A→C 后执行待办只归 C，旧 A 不再以当前执行人出现；协同移除再添加不报唯一键；保留业务操作审计；不造第二套责任人表 |
| D11 / P1 / 补充与修复 | `OdmFilePanel.vue` 已关联表无下载；上传不按 add 权限隐藏 | 复用既有 OSS 下载能力和权限；只删业务关联 | 上传后刷新可见原文件名，点击可取回原文件；无新增权限不出现上传入口；删除关联不误删其他业务共享 OSS；超限/失败不提示成功 |
| D12 / P1 / 待验与必要修复 | 跟进详情无条件请求 byTask 商品/需求接口，普通执行人可能缺相关 list 权限 | 最小演示角色能加载所需数据，非报价/评审不应被无关接口失败阻断；不得一律授超级管理员 | A/B 普通角色打开方案跟进无 403；报价/评审能按必要授权打开引用对象；第三账号不能办理别人的流程；隐藏详情路由可达 |
| D13 / P2 / 修复 | 项目/任务详情 execOptions 只有 1–5，跟进有 6；页面重复定义阶段/状态数组 | 本期只统一 ODM 展示文案与既有枚举值，不建设元数据字典系统 | 取消跟进在列表、项目、任务、跟进详情均显示“已取消”，不裸露 6；三类任务名称一致 |
| D14 / P2 / 修复 | 订单新建切换任务，onTaskChange 无有效商品分支不清 line；旧行显示可能残留 | 切换任务清空旧商品/档价/金额，无商品时不可提交 | 选有商品任务再切到无商品任务，不显示旧版本，不携带旧 productId；返回有商品任务可正常创建 |
| D15 / P2 / 待确认后修复 | 商品 UI readonly 无效或被引用，后端只拒被引用；需求被引用仍可改；商品/需求未冻结校验 | 先确认无效版本、引用需求、暂停任务的编辑政策；不把未知业务规则自行落地 | 确认后前后端同一拒绝/放行行为，旧订单版本和金额不得因新商品生效自动改变 |
| D16 / P2 / 待确认 | `OdmOverdueUtils.mergePause` 累加项目/任务暂停；日批钉钉映射及 dedupe 存缺口 | 演示只承诺已验过的单层暂停及站内路径；重叠暂停和钉钉通知未验不宣称完成 | 用重叠/不重叠日期核对业务口径；钉钉若不在本周范围不补集成、不安排真实发送 |

## 5. 页面一致性与复用清单

八个对象普通列表已统一为 `plus-ui-6.X-Vue/src/components/BizDataGrid/index.vue`，不能继续列为“六个列表未迁移”。组件负责表头筛选、标签、排序、分页、列显隐、主题/密度；`src/hooks/table/useGridQuery.ts` 负责查询状态/过期请求；页面负责 Query 适配。项目/国家支持 contains/eq，其他页面多为 contains 与单枚举，不能展示服务端未实现的操作符。

详情沿用现有卡片、表单、页签、内嵌 el-table，不为外观统一强迁移。项目/任务子表最多 200 条且无完整分页，本周小样本可演示，禁止称为全部汇总明细。人员面板已有 UserSelect 用例；附件面板已有 FileUpload；流程记录复用 `plus-ui-6.X-Vue/src/components/Process/approvalRecord.vue`。具体复制源、差异和禁止照抄缺陷见同目录《AI程序员开发规范》。

页面主要不一致：列表与详情的字段/枚举重复，任务日期不同名；完整 VO 直接回写；详情业务字段仍出现 `design_type/sample_type` 等技术占位文字；商品/订单单据界面含较多实现说明；按钮显隐只覆盖功能权限，未完全覆盖冻结状态和真实办理人。只在本期页面修正，不扩展到全站。

## 6. 演示验收场景与放行标准

以下均为待执行验收，不是本次已执行结果。所有 P0、P1 关闭后才能宣称完整业务演示可用；P2 未完成需逐项说明影响，不自动纳入开发。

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

以上未确认项保持未确认，不以猜测补齐。本文没有部署、初始化、发布或真实消息发送授权。
