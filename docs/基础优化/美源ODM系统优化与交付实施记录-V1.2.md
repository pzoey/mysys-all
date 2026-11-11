# 美源 ODM 系统优化与交付实施记录 V1.2

日期：2026-11-11。分支 `cursor/odm-v12-batch1-demo-0093`，基线 `6.X` `e5f0f122d`。只记录第一批。原方案文件没有改。

状态只用这四档：已编码、已构建、已本地验证、未实测不可验收。没有测试库的项不写验收通过。

## 16 常驻页签上限 20

- 状态：已本地验证
- 提交：`01b21a736`
- 改动：`plus-ui-6.X-Vue/src/utils/tagsViewCache.ts` 的 `TAGS_VIEW_MAX` 从 15 改为 20。页签数量、拒绝新开和 KeepAlive 的 `max` 本来就读这个常量。
- 验证：`pnpm test`，`tagsViewCache.spec.ts` 通过。打开、关闭、刷新、第 21 个页签提示仍是原来的 `TAGS_VIEW_LIMIT_MESSAGE`，这次没有在浏览器里点。
- 手工路径：登录后连续打开页面到 20 个，第 21 个应提示「当前常驻页签已达到上限，请先关闭不需要的页签」；关闭一个后再开，刷新后已打开的页签还在。

## 06 阶段与对象映射

- 状态：已本地验证
- 提交：`bfe7f7c0c`
- 改动：`org.dromara.odm.ltc.OdmLtcObjectMap`。没有新表，没有 SOP 引擎。
- 验证：`OdmLtcObjectMapTest` 3 个用例通过。`./mvnw -pl ruoyi-modules/ruoyi-odm -am test` 成功，ODM 模块合计 12 个测试，0 失败。

对照关系：

| 含义 | 表.字段 | 编码 | 接口或异常 |
|---|---|---|---|
| 项目阶段 | `odm_project.project_stage` | 1 需求沟通，2 方案，3 打样，4 报价，5 下单，6 生产，7 完结 | 项目保存走现有 `PUT /odm/project` |
| 任务阶段 | `odm_task.business_stage` | 与项目阶段同一套编码 | 两列各自保存，改项目阶段不会改任务阶段 |
| 管理状态 | `odm_project.manage_status`、`odm_task.manage_status` | 1 待启动，2 进行中，3 已暂停，4 已完成，5 已终止 | 3 和 5 在 `OdmFollowMatrix` 里禁止新建跟进 |
| 任务类型 | `odm_task.task_type` | 1 新产品开发，2 产品升级更新，3 翻单 | 翻单开方案或打样时，矩阵要求 `adjust_config` |
| 跟进类型 | `odm_task_follow.follow_type` | 1 方案设计，2 产品报价，3 产品打样，4 订单需求评审 | `GET /odm/follow/availableTypes`；不允许时 `ServiceException`：当前阶段/任务类型不允许发起该跟进 |
| 普通可开跟进 | 由任务 `business_stage` 决定 | 2→方案设计，3→产品打样，4→产品报价，5→订单需求评审；1、6、7 不开 | 与 `OdmFollowMatrix.normalTypes` 相同 |
| 执行状态 | `odm_task_follow.exec_status` | 1 待执行，2 执行中，3 待验收，4 验收中，5 已完成，6 已取消 | 提交验收、验收、取消走现有跟进接口，状态由 `OdmFollowWorkflowListener` 回写 |
| 跟进流程 | `flow_code=odm_task_follow` | 节点 `odmFollowExecute`、`odmFollowAccept`；表单 `/odm/follow-detail/:followId`；图版本 `odm-follow-graph:v1` | 见 17 |

对象：

| 编码 | 表 | 列表 | 详情 | 列表权限 | 查询权限 | 上游 |
|---|---|---|---|---|---|---|
| country | `odm_country` | `/odm/country` | 无独立详情 | `odm:country:list` | `odm:country:query` | 无 |
| customer | `odm_customer` | `/odm/customer` | 无独立详情 | `odm:customer:list` | `odm:customer:query` | `country_id` |
| brand | `odm_brand` | `/odm/brand` | 无独立详情 | `odm:brand:list` | `odm:brand:query` | `customer_id` |
| project | `odm_project` | `/odm/project` | `/odm/project-detail/:projectId` | `odm:project:list` | `odm:project:query` | 客户、品牌、`sales_country_id` |
| task | `odm_task` | `/odm/task` | `/odm/task-detail/:taskId` | `odm:task:list` | `odm:task:query` | 项目、客户、品牌 |
| follow | `odm_task_follow` | `/odm/follow` | `/odm/follow-detail/:followId` | `odm:follow:list` | `odm:follow:query` | 任务、项目、客户、销售商品、订单需求 |
| salesProduct | `odm_sales_product` | `/odm/sales-product` | `/odm/sales-product-detail/:productId` | `odm:salesProduct:list` | `odm:salesProduct:query` | `task_id` |
| orderDemand | `odm_order_demand` | `/odm/order-demand` | `/odm/order-demand-detail/:demandId` | `odm:orderDemand:list` | `odm:orderDemand:query` | 任务、销售商品版本 |

待业务确认，没有因此停工：

- 任务类型 3：建表注释和映射写「翻单」，任务页选项写「翻单任务」。
- `exec_status=6` 已取消已经在跟进代码里使用。`update_odm_project_phase1.sql` 的列注释只写到 5。
- 阶段 2 的字段名称是「方案」，跟进类型 1 的名称是「方案设计」。
- 这些编码没有对应的 `sys_dict`。页面选项和建表注释是现有来源。

## 17 跟进流程自动初始化并发布

- 状态：已本地验证自动测试；创建、提交验收、通过、驳回、取消未实测，不可验收
- 提交：`aa3e4da8c`
- 改动：`OdmFollowFlowBootstrap`、`OdmFollowFlowBootstrapRunner`、`POST /odm/follow/bootstrapFlow`。`ruoyi-odm` 依赖 `ruoyi-workflow`。没有新的流程表 SQL，也没有手写 `flow_instance`。
- 行为：已发布且 `ext=odm-follow-graph:v1`、节点含 `odmFollowExecute` 和 `odmFollowAccept` 时直接返回。图不一致时默认抛错，不覆盖。`upgrade=true` 才 `importDef` 新版本再 `FlwDefinitionServiceImpl.publish`。验收节点 `permission_flag` 为 `${acceptor}`。启动失败只打错误日志，应用继续起来。
- 验证：`OdmFollowFlowBootstrapTest` 4 个用例通过，覆盖重复调用不去重失败、已发布图短路、版本不一致拒绝覆盖、发布异常有日志且不阻止启动。日志原文包含「ODM跟进流程自动初始化失败，应用继续启动」。
- 未实测：没有测试库，没有启动后端，没有发布到 `flow_definition`。

测试库就绪后按这个顺序，未做完之前不能标验收通过：

1. 确认目标是 `ry-vue-test` 一类隔离库。执行已有的 `update_odm_sales_order_ddl.sql`、`update_odm_sales_order_menu.sql`、`update_odm_follow_workflow.sql`。
2. 用带 `DB_*`、`REDIS_*` 的 dev 配置启动。日志应出现初始化完成，或调用 `POST /odm/follow/bootstrapFlow`。再调用一次，`action` 应为 `SKIPPED`，同 `flow_code` 只有一条 `is_publish=1`。
3. 执行人账号新建跟进。待办出现在执行节点，办理人是 `main_user_id`。提交验收后验收人待办出现，`exec_status=3`。
4. 验收人通过后流程结束，`exec_status=5`，有 `accept_time`。另准备一条做驳回，应回到 `odmFollowExecute`，`exec_status=2`。再准备一条取消，`exec_status=6`。
5. 历史数据仍用 `POST /odm/follow/migrateWorkflow`。

## 07 对象串联

- 状态：已构建。页面跳转已编码。没有样例数据走通，不可验收
- 提交：`1672a1960`
- 改动：详情和列表补了国家、客户、品牌、项目、任务、跟进、销售商品、订单需求的入口，权限沿用原查询或列表权限。国家、客户、品牌仍是列表弹窗，没有新做详情页。列表增加按 `countryId`、`customerId`、`brandId`、`salesCountryId`、`projectId` 筛选。
- 验证：前端 `objectNav.spec.ts` 通过；`oxlint` 检查了改过的 ODM 页面，无输出。后端查询条件随 `ruoyi-admin -am compile` 编译通过。没有浏览器点击，没有样例单据。
- 测试环境走法：准备一条国家 → 客户 → 品牌 → 项目 → 线索任务 → 跟进，任务下再有一条销售商品和一条订单需求。用有查询权限的账号从项目详情点到任务、跟进、商品、订单需求，再点回客户、品牌、国家。用没有对应权限的账号确认按钮不可见，直接改地址应被原权限拦住。

## 01 首页待办

- 状态：已本地验证路径替换。首页列表未联调，不可验收
- 提交：`6f05aa0c1`
- 改动：`/index` 改为 `views/odm/home/default.vue`，调用现有 `GET /workflow/task/pageByTaskWait`。没有新待办表。`resolveWorkflowFormPath` 把 `/odm/follow-detail/:followId` 换成业务主键，我的待办和首页办理共用。
- 验证：`formPath.spec.ts` 通过。没有两个账号登录，没有已发布流程。
- 预期：流程未发布或当前用户没有可办理任务时列表为空，不填假数据。不同账号只能看到 `flow_user.processed_by` 等于自己的待办，因为查询用的是登录用户，不接受别人的 userId。
- 未实测：依赖 17 在测试库发布成功后，用执行人和验收人分别打开首页。

## 26 测试环境与发布通路

- 状态：已编码。环境未就绪，不可验收
- 提交：`4b51ac24f`
- 改动：从草稿 PR `#1` 拿入 `.devcontainer/` 和 CI，并加上 `cursor/**` 推送触发。没有合并 PR `#1`。`application-dev.yml` 的数据库和 Redis 曾改为环境变量。该文件随后已移出版本库，测试机保留本地副本，发布不要让 git 覆盖或删除它。`application-prod.yml` 没改。新增 `script/docker/docker-compose.odm-test.yml`、`script/deploy/odm-test.env.example`、`.github/workflows/test-deploy.yml`。说明见 `docs/基础优化/测试环境与发布通路-V1.2.md`。
- 验证：没有启动 Docker，没有连接任何数据库，没有跑发布工作流。`test-deploy` 默认只构建；`TEST_DEPLOY_ENABLED` 不是 `true` 时不连接机器。
- 阻塞：没有隔离测试库、ECS、SSH 密钥或 Codespaces secrets。本环境不能把小需求发布到一台真实测试机再回退。

## 构建

- 前端：`pnpm test`，3 个文件、3 个用例通过。
- 后端：`./mvnw -pl ruoyi-modules/ruoyi-odm -am test` 成功。依赖模块测试一并通过，ODM 为 12 个用例。
- 管理端：`./mvnw -pl ruoyi-admin -am compile -DskipTests` 成功，包含 `ruoyi-odm` 和 `ruoyi-workflow`。
