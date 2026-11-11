# AI 程序员开发规范（ODM 演示版）

## 1. 适用范围和强制边界

仓库级必守规则及自动读取入口统一维护在 [根目录 AGENTS.md](../../AGENTS.md)。本文维护 ODM 的详细参考路径、组件契约和复制步骤，作为 AGENTS.md 要求读取的配套规范；无需用户在每次任务中重复指定。本文的基线和“本次未执行”描述属于编制时记录，不限制用户后续明确授权的开发任务。

本规范以 `pzoey/mysys-all` 的 `6.X`、`2c8e9bf26` 为依据，日期 2026-11-11。适用于后续 ODM 演示修复，配套《ODM演示版PRD.md》。本次只编制文档，不代表已授权执行下述业务代码或 SQL 变更。

遵循根目录 `AGENTS.md` 及 `.codex/skills/ruoyi-plus-ai-coding/SKILL.md`，已对照该技能的 `references/backend.md`、`references/frontend.md`。优先级为用户范围约束 → 同模块最近似业务代码 → 仓库公共基础约定 → generator 模板 → 通用经验。技能中的通用建议不能覆盖本仓库 ODM 的实际返回结构、Grid 和业务规则。

禁止扩展 Meta/Metabiz、元数据配置器、新 SOP 配置器，禁止重构全项目、替换 UI 框架、重复实现公共组件、擅增业务表字段、无关优化。生产阶段不扩展成制造管理；跟进验收不自动推进任务阶段或客户确认。

**新增页面禁止从空白文件开始编写。必须先检索，找到最接近的现有页面或组件，复制现有文件再修改。** 不允许用另一个 UI 库、临时 HTML 或自创布局替代。没有合适模板时，提交“检索范围、候选路径、不适用原因、可复用部分、仍缺能力”的说明并标记待确认；不得自行创造一套新页面结构。可继续做不依赖新结构的修复。

修改已有页面直接在原文件增量修复，不为“统一”复制出平行页面。

## 2. 开始任务前必须完成的检索

从仓库根目录执行；以下命令是后续工作示例，本次没有借此修改业务代码：

```bash
git status --short
git log -20 --oneline
rg --files -g AGENTS.md
rg --files plus-ui-6.X-Vue/src/views/odm plus-ui-6.X-Vue/src/components plus-ui-6.X-Vue/src/hooks
rg -n 'BizDataGrid|useGridRequest|UserSelect|OdmFilePanel|approval-record' plus-ui-6.X-Vue/src
rg -n 'availableTypes|changeStage|assertNotFrozen|startForFollow|priceLines' ruoyi-modules/ruoyi-odm
rg -n '转换|日期|分页|MapstructUtils|BaseMapperPlus' ruoyi-common ruoyi-modules/ruoyi-odm
```

检索能力类别而不只搜拟新增类名；读取调用示例与实现，再检查 `ruoyi-modules/ruoyi-odm/pom.xml` 的实际依赖。该模块已有 ruoyi-api、common-core/mybatis/translation/log/excel/security/web/redis 及 ruoyi-workflow。根 POM 有版本管理，不代表 ODM 可直接调用任意模块。

动手前写明：PRD 问题编号、目标文件、复制源/参考方法、API/字段/权限对应、保留规则、已知缺陷、验证范围。不得以文档写了“已完成”代替检查当前实现。近期 PR #2 的 15 页签、旧六个列表迁移缺口已经过时；当前常量 20，八个普通对象列表均用 BizDataGrid。

## 3. Java 分层与真实参考对象

以下完整目录为 `ruoyi-modules/ruoyi-odm/src/main/java/org/dromara/odm/`；表格中的路径均从此目录起，复制时保留相同包分层。

| 层 / 场景 | 真实参考文件 | 应复制或保留的部分 | 不得照抄的缺陷 |
|---|---|---|---|
| 简单主数据 Controller | `controller/OdmCountryController.java` | BaseController、R、PageResult、分组校验、权限、日志、防重、CRUD 和 optionselect | 没有导入导出接口，不能由 excel 依赖推断已有业务导入 |
| 常规单据 Controller | `controller/OdmSalesProductController.java` | 增删改查与 copy 业务动作、注解顺序 | 不把业务编排塞入 Controller |
| 状态动作 Controller | `controller/OdmTaskFollowController.java`、`controller/OdmTaskController.java` | 独立状态动作、OdmAudit 日志模式 | 普通 edit 不能绕过 stage/confirm 等专用权限；原代码需要修复，不是安全模板 |
| Service 接口 | `service/IOdmProjectService.java` | queryById/queryPageList/queryList/insertByBo/updateByBo/deleteWithValidByIds 的返回语义 | 不另造 Repository/Manager 分层 |
| 查询与快照 Service | `service/impl/OdmProjectServiceImpl.java` | LambdaQueryWrapper、编号唯一、客户/品牌/国家快照、排序白名单、PageResult | deleteWithValidByIds 尚无引用保护；复制前按 PRD 补齐 |
| 主从单据 Service | `service/impl/OdmSalesProductServiceImpl.java` | 事务、锁任务、有效版本互斥、构成/阶梯持久化、引用保护 | 不复制其仅按引用判断可编辑的逻辑为“所有历史版本已冻结” |
| 订单定价 Service | `service/impl/OdmOrderDemandServiceImpl.java` | priceLines 服务端定价、原行版本固定、全量行写入事务 | 全量替换必须拿到完整行集，前端首行不能作为完整输入 |
| Mapper | `mapper/OdmProjectMapper.java` | `BaseMapperPlus<OdmProject, OdmProjectVo>`，简单查询复用 selectVo* | 不为 CRUD 再手写 XML/转换工具；需要数据范围不能只凭方法名假设已有过滤 |
| Entity | `domain/OdmProject.java` | BaseEntity、@Data、@EqualsAndHashCode、@TableName、@TableId、@TableLogic、Serial | 禁止复制主键/表名不改，禁止放展示汇总字段 |
| BO / 请求 DTO | `domain/bo/OdmProjectBo.java` | Serializable、@AutoMapper(reverseConvertGenerate=false)、AddGroup/EditGroup、查询字段 | 查询字段不可误加成数据库列；不将客户端 pause/wf 等可信写入 |
| VO | `domain/vo/OdmProjectVo.java` | Serializable、@AutoMapper、详情汇总、快照/展示字段 | 不把 hasTasks/overdueDays/引用名称回写 Entity |
| 业务工具 | `util/OdmFollowMatrix.java`、`util/OdmSalesPriceRules.java`、`util/OdmOverdueUtils.java` | 已有阶段矩阵、金额精度和逾期入口 | mergePause 当前直接相加，不可标称重叠暂停已做时间并集 |
| Workflow | `workflow/OdmFollowWorkflowHelper.java`、`OdmFollowWorkflowListener.java`、`OdmFollowFlowBootstrap.java` | WorkflowService API、事件回写、定义导入/发布 | 禁止直接插改 flow_* 运行表；普通 BO 不能代替流程事件改状态 |

本期以已有类增量修改为主。若后续批准新增与现有对象直接相关的 Java 文件，先复制上表同层最近似文件，再改包名/类名/泛型/实体映射/注入字段/接口前缀/主键/权限；删除不适用业务分支，逐一核对，不做全仓库机械替换。没有批准的新表，不得凭复制类创建新业务对象。

只有同模块确无合适对象时才读：

- `ruoyi-modules/ruoyi-gen/src/main/resources/fm/java/controller.java.ftl`
- 同目录 `domain.java.ftl`、`bo.java.ftl`、`vo.java.ftl`、`mapper.java.ftl`、`service.java.ftl`、`serviceImpl.java.ftl`
- `ruoyi-modules/ruoyi-gen/src/main/resources/fm/xml/mapper.xml.ftl`

generator 是结构参考，不能生成一个没有阶段限制/引用保护/权限的裸 CRUD 覆盖原业务。

### 3.1 Controller 与 DTO/BO/VO

- 类继承 BaseController，沿用 @Validated/@RequiredArgsConstructor/@RestController/@RequestMapping；写接口保留 @Log、已有 @RepeatSubmit 和 AddGroup/EditGroup。ID/ID 数组做非空校验。
- ODM 列表实际返回 `R<PageResult<Vo>>`，不是裸 PageResult，也不是旧式 TableDataInfo。详情返回 `R<Vo>`，写入一般 `toAjax`。不因通用模板示例改变响应封装。
- 实际 ODM 入参使用 **BO**，没有必要另造一套 XxxDTO 与 XxxBo 重复承载同字段。Workflow 跨模块边界已有 `StartProcessDTO/CompleteTaskDTO`，直接复用 `ruoyi-api` 中已有 API，不复制到 ODM。
- Map/LinkedHashMap 是部分现有状态动作的实际入参。增量改动需校验 action/targetStatus 的合法值，不能让未知 action 默认等同驳回；不开展全模块 DTO 重构。
- Entity 映射数据库；BO 承载表单与查询；VO 承载展示派生值。后端金额 BigDecimal，日期 LocalDate/LocalDateTime；不擅改序列化为前端自己猜的格式。
- 返回 VO 不等于允许全字段写入。状态、流程实例、完成/验收时间、冗余快照、金额、版本号、有效标记由 Service/事件控制；显式写入白名单或服务端保留原值。任务阶段与客户确认须遵守已有专用接口权限。
- `OdmTaskServiceImpl`、`OdmBrandServiceImpl`、`OdmTaskFollowServiceImpl` 的详情有 `List.of(vo)` 空值隐患。新逻辑必须先判空，用统一业务错误/空态，不复制成规范。

### 3.2 Service、Mapper、事务与数据范围

沿用具体业务 Mapper 注入字段、MapstructUtils.convert、Wrappers.lambdaQuery、selectVoPage(pageQuery.build(), wrapper) 和 PageResult.build。常规查询不新增 XML；跨表写入、版本复制、主从替换与流程启动使用现有 `@Transactional(rollbackFor = Exception.class)` 模式，失败必须整单回滚。

`deleteWithValidByIds(..., true)` 的名字不证明有校验。项目、任务、客户等现实现直接删除；修复时必须检索关联对象与流程实例，不能只复制方法签名。禁止用级联硬删掩盖孤儿数据。

业务失败使用 ServiceException。多记录补名称优先已有批量查询模式，不新增逐行远程查用户。通用工具优先检查：

- `ruoyi-common/ruoyi-common-core/src/main/java/org/dromara/common/core/utils/MapstructUtils.java`
- `ruoyi-common/ruoyi-common-mybatis/src/main/java/org/dromara/common/mybatis/core/mapper/BaseMapperPlus.java`
- `ruoyi-common/ruoyi-common-mybatis/src/main/java/org/dromara/common/mybatis/core/page/PageQuery.java`
- `ruoyi-common/ruoyi-common-core/src/main/java/org/dromara/common/core/domain/R.java`、`PageResult.java`

查询条件/排序必须与页面适配器逐项一致。项目/国家的 applySort 会白名单映射并清理 PageQuery 通用排序；其他列表目前主要靠页面 sortFields 限制，不能把前端白名单当服务端安全保证。修复时只允许真实表字段，派生列不得直接拼成 SQL。SQL 片段只能使用既有参数绑定，不接受客户端传列名表达式或 WHERE。

功能权限 `@SaCheckPermission` 与行级数据范围不同；`mineScope` 是筛选，不是全模块数据权限。不能宣称有 party 就自动限制项目/任务列表可见范围。需要变更范围必须先确认业务要求，复用公共数据权限能力，不自行建权限系统。

## 4. Vue 复制源与具体修改方法

前端根目录：`plus-ui-6.X-Vue/src/`。本期使用 Vue 3 + TypeScript + Element Plus 和现有 BizDataGrid/VXE，不引入 React 或新 UI 库。

| 目标形态 | 必须先读取/复制的现有文件 | 修改步骤 |
|---|---|---|
| 简单主数据列表+弹窗 | `views/odm/country/index.vue`，并读 `api/odm/country/index.ts`、`types.ts` | 复制整个页面；改 SFC name、标题、API、VO/Form/Query、主键、columns、状态和校验；改独立 columnStorageKey；保留 Grid 事件、弹窗重置、权限和刷新模式 |
| 带关联选项的列表+弹窗 | `views/odm/project/index.vue` | 复制客户/品牌 option 加载、联动清空、Grid 查询适配、提交刷新模式；只保留目标对象实际字段，不保留无效示例请求 |
| 已有任务/跟进列表 | `views/odm/task/index.vue`、`views/odm/follow/index.vue` | 直接修改原文件；保留 pendingPromote/mineScope/businessStage 外部过滤；补 cached query 处理，禁止另写搜索表格；日期与状态缺陷先修再引用 |
| 单对象详情+关联页签 | `views/odm/project/detail.vue`、`views/odm/task/detail.vue` | 复制标题/返回/保存、卡片表单、页签与路由绑定模式；替换业务 ID 和 API；字段与权限按真实对象；子表分页范围明确 |
| 有执行/验收的详情 | `views/odm/follow/detail.vue` | 保留已有业务动作与 ApprovalRecord，补只读/冻结与表单白名单；不得复制另一个审批按钮体系 |
| 主从编辑/阶梯价格 | `views/odm/sales-product/detail.vue` | 复制构成/阶梯行及服务端保存结构、版本只读、引用保护；不将本地 preview 当最终定价 |
| 单行订单需求 | `views/odm/order-demand/detail.vue` | 直接修复原页；保留单行演示范围；已有多行只读保护，不能复制 lines[0] + 全量保存模式到新页 |
| 待办首页 | `views/odm/home/default.vue` | 在原页按需修复加载/刷新/权限；复用 pageByTaskWait 和 workflowCommon.routerJump，不新增待办表或新查询服务 |
| 责任/附件页签 | `views/odm/components/OdmPartyPanel.vue`、`OdmFilePanel.vue` | 直接引用组件，传正确 bizType/bizId；新需求先修改该公共 ODM 面板，不复制整套人员或附件表格到其他页 |

假设后续批准一个同类页面，实际复制动作应类似以下步骤；占位文件仅为操作说明，本次未创建：

```bash
cp plus-ui-6.X-Vue/src/views/odm/country/index.vue plus-ui-6.X-Vue/src/views/odm/<已批准目录>/index.vue
cp plus-ui-6.X-Vue/src/api/odm/country/index.ts plus-ui-6.X-Vue/src/api/odm/<已批准目录>/index.ts
cp plus-ui-6.X-Vue/src/api/odm/country/types.ts plus-ui-6.X-Vue/src/api/odm/<已批准目录>/types.ts
```

先确保目标目录、业务和 API 已获批准，再复制；不能执行占位命令。复制后检索旧业务名和权限串，逐项确认哪些仍合法；检查 `git diff --no-index <源> <目标>` 说明只改了哪些业务差异。不要把源文件的全部查询能力默认带过去，例如只有 LIKE 的 Service 不显示“等于”。

`ruoyi-modules/ruoyi-gen/src/main/resources/fm/vue/index.vue.ftl`、`api.ts.ftl`、`types.ts.ftl` 可辅助核对 API 类型和表单，但本仓库已有 ODM Grid 模板，禁止绕开现有页面直接从 FTL 自创第二套列表。

### 4.1 列表页复用契约

真实入口：`components/BizDataGrid/index.vue`、`types.ts`；`hooks/table/useGridQuery.ts` 的 useGridQuery/useGridRequest。

- Grid props：columns/data/loading/total/rowKey/columnStorageKey；根据页面需求设置关键字提示、actions 列。`@query` 返回分页、keyword、filters、sort 和 requestId；`@selection-change` 管理选中项。
- columns 使用 field/title/width/minWidth/sortable/sortField/filterable/filterField/filterType/operators/options/slot。展示客户名而按客户 ID 查询时设置 filterField；排序若按快照名，设置 sortField。
- 参考 `views/odm/project/index.vue#toProjectQuery` 的适配模式，不把 GridFilterCondition 原样交给数据库。项目/国家 text contains→like、eq→eq；其余 LIKE 列只 contains；后端仅 eq 的枚举设 multiple:false。后端支持 IN 才能多选。
- 使用组件已有工具栏/筛选/条件标签/排序/分页/列显隐；不另加平行的顶部搜索体系，不复制 GridFilterPopover 到业务页面。
- 页面使用 useGridRequest，刷新调用 gridRef.refresh()；过期请求由已有 hook 丢弃，失败不能清掉查询。失败后旧结果是否残留要在相应修复中明确处理，不能看着旧数据说查询成功。
- 列显隐现存 localStorage 键为 `biz-grid-columns:{columnStorageKey}`；查询/滚动在 `utils/gridWorkspace.ts` 用 sessionStorage、route.path + columnStorageKey。没有已实现的 sys_grid_column 云同步，不得按方案宣称已有。
- 列设置键必须业务唯一。避免同页复制残留 key 导致列表互相污染。不擅自增加持久化表或替换存储体系。

### 4.2 详情、弹窗和表单

沿用 `<script setup lang="ts">`、当前页面的 ref/reactive/ElFormInstance；弹窗沿用 el-dialog + append-to-body/destroy-on-close、表单校验、初始值重置、成功后当前条件刷新。已有页面用手写 dialog 时增量保持；需要共用 hook 可直接使用 `hooks/dialog/useFormDialog.ts`，不为本次修复强制迁移全部页面。

新增/编辑必须先清旧表单与校验，详情加载失败清掉旧对象，保存加 loading/finally，防重复提交；金额/日期表单校验和后端一致。禁止把整个 VO 无差别提交：参考销售商品详情的显式 payload，只传业务可编辑字段；订单不得丢其他行。

日期以实际 Java 字段为准：任务是 planStartDate/planEndDate/actualStartDate/actualEndDate。当前 `api/odm/task/types.ts` 与任务弹窗的 planCompleteDate 是缺陷，不得复制为新接口规范。date-picker 沿用 `value-format="YYYY-MM-DD"`。

当前详情菜单 is_cache=N，不能声称详情已实现多实例常驻缓存。沿用现有 bound*Path 防跨页加载方式，但仍需 A/B 记录回归；不要移除路由边界使缓存页跟随全局 route 重载。

## 5. 公共组件必须直接复用

| 能力 | 真实路径 | 使用方式与注意事项 |
|---|---|---|
| 用户选择 | `plus-ui-6.X-Vue/src/components/UserSelect/index.vue` | 用法看 OdmPartyPanel：ref、multiple、`@confirm-call-back`、`ref.open()`；结果含 userId/nickName/userName。绑定既有 ownerUserId/mainUserId/acceptUserId，不手输 ID，不另写选人表格 |
| ODM 责任面板 | `plus-ui-6.X-Vue/src/views/odm/components/OdmPartyPanel.vue` | `<OdmPartyPanel biz-type="task" :biz-id="form.taskId" />`；follow 用 follow。party 添加执行角色当前不等于流程改派，必须同步来源字段和 WorkflowService 才能称为改派 |
| 上传与业务附件 | `plus-ui-6.X-Vue/src/components/FileUpload/index.vue`、`views/odm/components/OdmFilePanel.vue` | 面板传 bizType/bizId；FileUpload v-model 为 OSS ID 串，上传成功后关联。已有用例限 5 个、20MB；勿把上传 OSS 与关联成功混为一谈 |
| OSS 读取/下载 | `plus-ui-6.X-Vue/src/api/system/oss/index.ts`、`plugins/download.ts` | 先查 listByIds 与既有 oss 下载调用，再补附件列表操作；权限沿用 resource/oss 与 odm/file；删除业务关联不能调用 delOss 误删共享文件 |
| 流程图/记录 | `plus-ui-6.X-Vue/src/components/Process/approvalRecord.vue` | 参考跟进详情：ref.init({businessId:followId, instanceId:wfInstanceId})；不自写审批历史表 |
| 字典与分页 | `plus-ui-6.X-Vue/src/components/DictTag/index.vue`、`Pagination/index.vue`、`utils/dict.ts` | `useDict('odm_unit')` / sbu / wf_business_status，展示 DictTag；Grid 已含分页的列表不再外加第二分页 |
| 缓存/页签 | `plus-ui-6.X-Vue/src/layout/components/AppMain.vue`、`store/modules/tagsView.ts`、`utils/tagsViewCache.ts`、`plugins/tab.ts` | 复用现有 route.name 和 path key、20 上限、单标签刷新；不新造 KeepAlive 或持久化令牌/表单业务数据 |

只有发现复用对象确实无法满足当前已批准需求时，说明差异并先尝试在原组件添加兼容能力；不得以“更灵活”为由平行实现新组件。

## 6. API、权限、菜单与路由

API 参考 `plus-ui-6.X-Vue/src/api/odm/project/index.ts`、`types.ts`：使用 `@/utils/request`、AxiosPromise、PageResult；列表读取 `resp.data.rows/total`。ID 用 string | number，保留长整型字符串，不统一 Number(id)。VO/Form/Query 分开；Query 继承 PageQuery，金额可编辑输入遵从现有 number|string，再由后端 BigDecimal 校验。

实际前后端路径并不完全同名，严禁自动转换：

| 页面 | API 前缀 | 权限前缀 |
|---|---|---|
| `/odm/project` | `/odm/project` | `odm:project` |
| `/odm/task` | `/odm/task` | `odm:task` |
| `/odm/follow` | `/odm/follow` | `odm:follow` |
| `/odm/sales-product` | `/odm/salesProduct` | `odm:salesProduct` |
| `/odm/order-demand` | `/odm/orderDemand` | `odm:orderDemand` |

国家/客户/品牌同样对照对应 Controller 和 api 目录。标准 CRUD 为 GET list、GET ID、POST、PUT、DELETE IDs；已有 optionselect/byTask/copy/submitAccept 等动作保持原路径，不改 REST 风格造成兼容问题。

权限三处核对：Controller @SaCheckPermission、页面 v-hasPermi、sys_menu.perms/sys_role_menu。功能按钮隐藏不能代替服务端权限和状态校验。已存在专用权限 `odm:task:stage/confirm`、`odm:follow:advance/migrate` 不被普通 edit 绕过；流程初始化 bootstrapFlow 使用 migrate。列表读取还依赖 optionselect、附件/干系人/基础物料及必要的流程记录权限，按真实接口补最小角色权限，不能用全管理员验收替代普通账号。

菜单与路由沿用动态体系：

- `script/sql/update/update_odm_project_phase2_menu.sql` 给出国家/客户/品牌及项目任务跟进隐藏详情；`update_odm_sales_order_menu.sql` 给出商品/订单菜单。
- 例如商品列表 path=`sales-product`，component=`odm/sales-product/index`，is_cache=Y；隐藏详情 path=`sales-product-detail/:productId`，component=`odm/sales-product/detail`，visible=1、is_cache=N、active_menu=`/odm/sales-product`。SQL 字段位置必须对照真实 sys_menu 表，不能按记忆插值。
- `plus-ui-6.X-Vue/src/store/modules/permission.ts` 用 import.meta.glob/loadView/createCustomNameComponent 加载页面；缓存组件名取动态 route.name，不能只靠 SFC name 猜。
- 对象链接优先 `views/odm/objectNav.ts` 中 odmNav/odmPerm；国家/客户/品牌通过 query ID 定位列表，不虚构独立详情路由。
- 已打开列表跨对象 query 变化须处理，不能只抄 onMounted。复用 Grid upsertExternalFilter/removeExternalFilter，进入新关联对象时替换相应条件，普通切换则保留工作区。openAdd 消费需避免重复打开。
- 工作流表单占位使用 `api/workflow/workflowCommon/formPath.ts` 和 routerJump，保留 followId 替换；不要在每个页面复制占位解析。
- 旧 `/odm/todo` 无页面，最终菜单应符合 `script/sql/update/update_odm_todo_menu_offline.sql`；不得恢复旧入口。

## 7. 数据库和 SQL 规范

本期默认 **零新增业务表/字段**。需求先对照 Entity、BO、SQL 和真实库；字段缺失可能是既有迁移未执行，不是让 AI 再建一个同义字段的理由。无法确认库状态时标注待确认，不连生产库试错。

现有 SQL 复制参考：

- `script/sql/update/update_odm_project_phase2_alter.sql`：information_schema 检查字段/索引，条件执行 ALTER。
- `script/sql/update/update_odm_sales_order_ddl.sql`：MySQL 8 主从结构、金额精度、生成列唯一约束、字典幂等插入。
- `script/sql/update/update_odm_sales_order_menu.sql`：菜单/隐藏详情/角色关联的 NOT EXISTS 防重复。
- `script/sql/update/update_odm_todo_menu_offline.sql`：小范围条件更新及授权清理。

若后续明确批准必要变更，在 `script/sql/update/` 新增独立增量脚本；历史脚本保持原样。说明适用基线、前置脚本、目的、影响表、执行顺序、幂等条件、验证查询、失败恢复/回滚及对既有数据影响。DDL 不假设可事务回滚；NOT EXISTS 只能防重复插入，不能自动修正已存在的错误结构。禁止把全部历史 SQL 无差别顺序重跑。

菜单 ID/字典 ID 必须先 rg 检查冲突，不能复制原 ID；role_menu 授权不能把旧脚本的“已有 ODM 角色全授”当默认最小权限。本期不新建权限体系。保留 UTF-8/LF、SQL 中 SET NAMES utf8mb4，金额沿原 decimal 精度，主键延续现有框架生成方式。

不得直接插改 flow_definition/flow_node/flow_task/flow_instance；定义调用已有 importDef/publish，运行由 WorkflowService 办理。不得恢复或提交 `ruoyi-admin/src/main/resources/application-dev.yml`，不得从 Git 历史复制凭证进文档；不修改生产 profile 或发布脚本来完成业务修复。

## 8. 交付自检与拒绝重复建设

后续每个修复 PR 必须说明具体触发问题、变更行为、参考源路径、复用对象、验证证据和未验限制，按 PRD 问题编号关联。只验证变更涉及范围，不为可逆文档修改运行全项目测试或格式化。

业务修复按需使用已有验证入口（以下为后续建议，本次未执行）：

```bash
./mvnw -pl ruoyi-modules/ruoyi-odm -am test
./mvnw -pl ruoyi-admin -am compile -DskipTests
```

前端在 `plus-ui-6.X-Vue` 下使用既有 pnpm scripts，检查目标文件 lint、必要的 `pnpm test` 与 `pnpm build`。已有测试可参考 `ruoyi-modules/ruoyi-odm/src/test/java/org/dromara/odm/util/OdmSalesPriceRulesTest.java`、`workflow/OdmFollowFlowBootstrapTest.java`、`ltc/OdmLtcObjectMapTest.java`、`plus-ui-6.X-Vue/src/views/odm/objectNav.spec.ts`、`src/api/workflow/workflowCommon/formPath.spec.ts`。有测试文件不等于本次测试已通过。

有数据损失、冻结、权限、版本行为的修复须验证失败分支；页面验收覆盖普通 A/B 账号、缓存已打开页、连续对象跳转、刷新、无权限、无记录、接口失败。金额以服务端结果为准；SQL 必须在隔离库验证重复执行和数据保护，但执行需另有授权。不得部署/发布来代替本地验证。

提交前核对：

1. 页面有真实复制源与差异说明；不是空白起步，没有新 UI 体系或重复公共组件。
2. API、BO、Query、Entity、SQL 字段和菜单权限闭环；没有复制旧日期/状态缺陷。
3. 无完整 VO 覆盖状态/流程/定价字段；普通编辑遵循冻结与专用权限；删除有实际关联检查。
4. 没有新待办表、新责任人表、新定价规则工具；复用 WorkflowService、party/file、OdmSalesPriceRules。
5. `git diff --check` 通过；`git diff --name-only` 仅包含批准范围；没有凭证、dev 配置、生成产物和无关格式化。
6. 明确标注“静态核对 / 编译单测 / 接口联调 / 页面验收”的实际完成层级；未验证的不能写正常可用。

本次文档交付仅检查路径、代码证据、文本差异和两份文档范围；不修改 Java、Vue、SQL，不启动应用，不执行迁移，不部署或发布。
