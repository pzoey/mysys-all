# ODM 关键能力概要设计 V1.2

日期：2026-11-11。范围是列配置、首页布局、详情布局、Excel 导入、PDF 和首页日历。包名和页面路径按当前 `6.X` 代码。这些能力都还没有实现，本文是开工说明。

布局和列配置都落在物理表上。ODM 页面继续用现有 Vue 文件，不把项目、任务、跟进注册进 `meta_object`，也不读 `meta_view`。

## 列配置

`BizDataGrid` 已经用在八个 ODM 列表上，`column-storage-key` 分别是 `odm-country`、`odm-customer`、`odm-brand`、`odm-project`、`odm-task`、`odm-follow`、`odm-sales-product`、`odm-order-demand`。列显隐写在 `localStorage`，键为 `biz-grid-columns:` 加上这个 key，值是隐藏列的 field 数组。`GridToolbar.vue` 是一个勾选弹层。`toggleColumn` 在只剩一列时不再隐藏。筛选和分页在 `sessionStorage`，本次不入库。

选定改法：工具栏的设置按钮打开双栏窗口。左侧是当前列表声明的全部列，右侧是已选列，顺序即表格顺序。左右移动改变显隐，右侧可上下调整顺序。带 `required: true` 的列固定留在右侧，不能移走。保存后表格立刻按新顺序重排。配置按登录用户和 `grid_key` 存在 `sys_grid_column`。下次登录先读库，没有记录时用页面默认列，并继续用「至少保留一列」作为兜底。

必需列按列表写死在前端常量里，保存接口再核对照同一份清单，避免只靠浏览器：

| grid_key | 不能移出的 field |
|---|---|
| odm-country | countryCode、countryName |
| odm-customer | customerCode、customerName |
| odm-brand | brandName |
| odm-project | projectCode、projectName |
| odm-task | taskCode、taskName |
| odm-follow | followTitle |
| odm-sales-product | productCode |
| odm-order-demand | demandCode |

表放在系统模块，因为组件在 `plus-ui` 而不是某个 ODM 页面里。

```text
sys_grid_column
  id            bigint       主键
  user_id       bigint       非空，当前登录用户
  grid_key      varchar(64)  非空，即 columnStorageKey
  columns_json  text         非空，有序数组：field、visible
  create_time   datetime
  update_time   datetime
  唯一键 (user_id, grid_key)
```

`columns_json` 只存显隐和顺序，不存筛选条件。宽度仍由列定义上的 `width` 决定。

接口放在 `org.dromara.system.controller.system.SysGridColumnController`，前缀 `/system/gridColumn`。只处理当前登录用户，请求体里的 `userId` 忽略。

| 方法 | 路径 | 权限 | 行为 |
|---|---|---|---|
| GET | `/system/gridColumn/{gridKey}` | 登录即可 | 返回该用户该列表的 JSON；没有记录时 data 为空 |
| PUT | `/system/gridColumn/{gridKey}` | 登录即可 | 覆盖保存。gridKey 只允许字母、数字和中划线，最长 64 |

异常：`gridKey` 不在八个 ODM 键里时拒绝，避免任意键把表写满。JSON 里的 field 必须属于该列表的列清单，清单由前端随请求提交，服务端只接受本次声明过的 field，并检查必需 field 都在且 `visible = true`。可见列为空时返回「至少保留一列」。用户之间靠 `user_id` 隔离，列表之间靠 `grid_key` 隔离。

页面改 `plus-ui-6.X-Vue/src/components/BizDataGrid/components/GridToolbar.vue` 和 `index.vue`。进入列表时请求 GET，成功后用返回顺序排列 `columns`；请求失败时用本地默认列并提示「列配置加载失败，已使用默认列」，不阻断列表数据。保存用 PUT，失败时提示并不改已经显示的列。原来的 `localStorage` 键不再读写。

验收：用两个账号分别打开国家列表，A 去掉英文名并调整顺序，B 的列表不变。A 刷新、重新登录后顺序仍在。把编码从右侧移走时按钮不可用，直接调 PUT 去掉 `countryCode` 时接口返回错误。客户列表的配置不出现在国家列表。

## 首页布局

登录后的静态路由是 `/index`，组件 `plus-ui-6.X-Vue/src/views/index.vue`，现在是产品介绍。动态菜单来自 `GET /system/menu/getRouters`。首页不走菜单组件字符串，避免没配菜单的用户打不开 `/index`。

选定做法：`/index` 仍是唯一首页地址。`index.vue` 改成按布局编码加载固定组件。默认组件是 `plus-ui-6.X-Vue/src/views/odm/home/default.vue`，里面放待办列表，日历做好后也放在这一页。另有需要时再增加同目录下的其他 `.vue`，在布局表里登记编码和组件路径。组件路径必须落在 `views/odm/home/` 下，解析时做前缀校验，不能填任意字符串去动态加载别的模块。

```text
odm_home_layout
  layout_id     bigint
  layout_code   varchar(64)   唯一
  layout_name   varchar(50)
  component     varchar(200)  例如 odm/home/default
  is_default    char(1)       全表只允许一条为 1
  status        char(1)       0 正常 1 停用
  remark        varchar(500)
  审计字段同 BaseEntity

odm_home_layout_assign
  assign_id       bigint
  layout_code     varchar(64)
  assign_type     varchar(8)    user 或 role
  assign_key      bigint        用户 ID 或角色 ID
  唯一键 (assign_type, assign_key)
```

一个人或一个角色只对应一个首页。解析顺序：当前用户的 user 分配；否则取该用户角色里 `role_sort` 最小的那条 role 分配；否则 `is_default = 1` 且 status 为 0 的布局；再否则加载 `odm/home/default`。停用布局在解析时跳过，相当于没配。

种子数据插入一条 `layout_code = default`，`component = odm/home/default`，`is_default = 1`。

接口在 `org.dromara.odm.controller.OdmHomeLayoutController`。

| 方法 | 路径 | 权限 | 行为 |
|---|---|---|---|
| GET | `/odm/home/current` | 登录即可 | 返回当前用户应使用的 layoutCode 和 component |
| GET | `/odm/home/layout/list` | `odm:homeLayout:list` | 布局和分配的维护列表 |
| POST / PUT | `/odm/home/layout` | `odm:homeLayout:edit` | 新增或修改布局。component 前缀不对则拒绝 |
| PUT | `/odm/home/layout/assign` | `odm:homeLayout:edit` | 按用户或角色保存一条分配，覆盖旧分配 |
| DELETE | `/odm/home/layout/assign/{assignId}` | `odm:homeLayout:edit` | 删除分配，该用户或角色回到下一级解析 |

异常：把唯一的默认布局停用或删掉时拒绝，保证总有回退页。分配到不存在的用户、角色或布局时返回具体原因。`/odm/home/current` 只按登录身份计算，不能传别人的 userId。

维护页放在 `views/odm/home/layout.vue`，菜单挂在 ODM 目录下，普通业务角色不授这个菜单。`index.vue` 调用 current 后，用一张编码到 `import()` 的表加载组件。返回的 component 不在这张表里时用默认首页，并在页上提示「首页布局未注册，已打开默认首页」。

验收：用户甲分配到另一个已注册首页，用户乙不分配。甲登录看到指定页，乙看到默认首页里的待办。删掉甲的分配后，甲重新进入 `/index` 变为默认首页。停用默认布局时保存失败。

## 详情布局

项目、线索任务、跟进、销售商品、订单需求今天各有一个详情页，路由已经在菜单里：

| 对象 | 现有路由 | 菜单 |
|---|---|---|
| project | `/odm/project-detail/:projectId` | 1761600000000000160 |
| task | `/odm/task-detail/:taskId` | 1761600000000000161 |
| follow | `/odm/follow-detail/:followId` | 1761600000000000162 |
| salesProduct | `/odm/sales-product-detail/:productId` | 1761600000000000206 |
| orderDemand | `/odm/order-demand-detail/:demandId` | 1761600000000000215 |

选定做法：一个对象可以登记多个详情布局，每个布局对应一个物理 Vue 和一个路由。列表上的「打开」先请求解析接口，再 `router.push` 返回的路径。未分配、布局停用或路由未注册时，使用该对象 `is_default = 1` 的详情；默认也没有时，使用上表这条现有路由。

PDF 使用同一张表的 `layout_kind = pdf`。pdf 行的 `component` 存模板文件名，不存 Vue 路由。导出时优先取该对象被指定的 pdf 布局，没有则取 `is_default = 1` 的 pdf 行。PDF 布局和用户正在看的详情页可以不是同一条。

```text
odm_biz_layout
  layout_id     bigint
  layout_code   varchar(64)
  layout_name   varchar(50)
  biz_object    varchar(32)    project、task、follow、salesProduct、orderDemand
  layout_kind   varchar(16)    detail 或 pdf
  route_path    varchar(200)   detail 时必填，pdf 时为空
  component     varchar(200)   detail 为 views 下的路径，pdf 为模板名
  is_default    char(1)
  status        char(1)
  唯一键 (biz_object, layout_kind, layout_code)
  同一 biz_object + layout_kind 只允许一条 is_default = 1

odm_biz_layout_assign
  assign_id      bigint
  biz_object     varchar(32)
  layout_kind    varchar(16)
  assign_type    varchar(8)     user 或 role
  assign_key     bigint
  layout_code    varchar(64)
  唯一键 (biz_object, layout_kind, assign_type, assign_key)
```

解析顺序和首页相同：用户分配，然后 `role_sort` 最小的角色分配，然后默认布局，然后上表的硬编码路由。detail 的 `route_path` 必须是已经在 `sys_menu` 里注册过的 ODM 详情路径，否则保存拒绝。这样不会出现解析成功但路由 404。

接口 `org.dromara.odm.controller.OdmBizLayoutController`，前缀 `/odm/layout`。

| 方法 | 路径 | 权限 | 行为 |
|---|---|---|---|
| GET | `/odm/layout/resolve` | 登录即可，另外校验该对象的 query 权限 | 参数 bizObject、layoutKind。返回 routePath 或 pdf 模板名 |
| GET | `/odm/layout/list` | `odm:bizLayout:list` | 维护列表 |
| POST / PUT | `/odm/layout` | `odm:bizLayout:edit` | 保存布局 |
| PUT | `/odm/layout/assign` | `odm:bizLayout:edit` | 按用户或角色指定布局 |
| DELETE | `/odm/layout/assign/{assignId}` | `odm:bizLayout:edit` | 取消分配 |

`resolve` 的对象和权限字对应关系：project 看 `odm:project:query`，task 看 `odm:task:query`，follow 看 `odm:follow:query`，salesProduct 看 `odm:salesProduct:query`，orderDemand 看 `odm:orderDemand:query`。没有查询权限时返回 403，不泄露对方被分配了哪一页。

列表页改动限于现有的 `goDetail`：`views/odm/project/index.vue`、`task/index.vue`、`follow/index.vue`，以及销售商品、订单需求列表里打开详情的位置。解析失败时退回现有路径，并提示一次。维护页 `views/odm/layout/index.vue` 只给实施人员角色。

验收：跟进登记两个 detail 布局，默认是现有 `follow/detail.vue`，另一个是新建的物理页。把用户甲分配到新页，用户乙不分配。甲从列表进入新页，乙进入现有详情。去掉甲的分配后再进，回到现有详情。无 `odm:follow:query` 的账号调用 resolve 被拒绝。pdf 布局另指定一条时，导出用那条模板，浏览器里仍是甲正在看的详情页。

## Excel 导入

框架在 `ruoyi-common-excel`。`ExcelBuilder.read` 配合 `ExcelListener`，用户导入的参照是 `SysUserController.importData` 和 `SysUserImportListener`：不存在则新增，`updateSupport` 为真且已存在则更新。ODM 四个对象目前都没有导入接口。国家、客户、品牌、项目的唯一键已经是 `country_code`、`customer_code`、`brand_code`、`project_code`。

选定匹配顺序，同一文件里主键重复的行直接算错误，不在文件内静默覆盖：

国家：有 `xsy_id` 则按它找到 `odm_country`；否则按 `country_code`。都空则该行失败。命中则更新名称、英文名、区号、排序、状态；未命中则新增。

客户：先 `xsy_id`，再 `customer_code`。国家用文件里的国家外部 ID 或国家编码去找 `odm_country`，写入 `country_id` 和 `country_name`。国家找不到则该行失败，不插入悬空客户。负责人用 `sys_user.user_name` 填 `owner_user_id`，账号不存在则该行失败。

品牌：先 `xsy_id`，再非空的 `brand_code`。编码为空时按 `customer_id + brand_name` 命中已有行。客户用客户外部 ID 或客户编码查找，必须已存在。`brand_code` 的唯一索引允许多个空值，空编码不能当成「同一条」。

项目：只按 `project_code`。客户、品牌、销售目的地国家、`owner_user_id` 以及 `ar_user_id`、`sr_user_id`、`fr_user_id` 都要在库里找到。品牌必须属于该客户。命中则更新，未命中则新增。

三张主数据表各增加一列：

```text
odm_country.xsy_id   varchar(64)  可空
odm_customer.xsy_id  varchar(64)  可空
odm_brand.xsy_id     varchar(64)  可空
唯一索引 uk_odm_country_xsy (xsy_id)、uk_odm_customer_xsy、uk_odm_brand_xsy
```

MySQL 唯一索引允许多个 NULL，没有外部 ID 的旧数据不受影响。

导入类放在 `org.dromara.odm.listener`，分别是 `OdmCountryImportListener`、`OdmCustomerImportListener`、`OdmBrandImportListener`、`OdmProjectImportListener`。VO 使用 `@ExcelProperty`。模板下载用空列表加同一个 VO 调用 `ExcelBuilder`，和 `SysUserController.importTemplate` 一样。

接口加在现有控制器上：

| 对象 | 模板 | 导入 | 权限 |
|---|---|---|---|
| 国家 | POST `/odm/country/importTemplate` | POST `/odm/country/importData` | `odm:country:import` |
| 客户 | POST `/odm/customer/importTemplate` | POST `/odm/customer/importData` | `odm:customer:import` |
| 品牌 | POST `/odm/brand/importTemplate` | POST `/odm/brand/importData` | `odm:brand:import` |
| 项目 | POST `/odm/project/importTemplate` | POST `/odm/project/importData` | `odm:project:import` |

返回体用 `ExcelResult` 的错误列表组装 `{successCount, failureCount, errors:[{row, message}]}`。`row` 是 Excel 行号。单行失败不回滚已经成功的行，和用户导入一致；调用方看到失败明细后改文件再导。文件打不开、表头对不上时整单失败，不插入任何行。

没有 `odm:*:import` 权限时接口 403。导入不提供「导入别人的全部数据再改负责人」之外的旁路：客户和项目上的负责人必须是系统里存在的用户，国家范围不做额外的数据权限过滤，因为主数据导入本来就是实施动作，菜单只授给负责初始化的角色。

页面在 `views/odm/country/index.vue`、`customer/index.vue`、`brand/index.vue`、`project/index.vue` 的工具栏增加「下载模板」和「导入」。导入结果用对话框列出失败行。按钮用 `v-hasPermi` 绑上面的权限字，并在 `sys_menu` 增加对应按钮，挂在各自列表菜单下。

任务、跟进、销售商品、订单需求沿用同一监听器结构，唯一键分别用现有业务编码。那四套不和主数据导入绑在一次上线里。

验收：准备三份文件。国家导入两次，第二次只改名称，`country_code` 和 `xsy_id` 都只有一条。客户文件里的国家编码写错时，该行出现在 errors 里且客户表没有新行。品牌的客户编码能对上已导入客户，`customer_id` 正确。把同一份客户文件再导一次，行数不增加。没有导入权限的账号看不到按钮，直接 POST 被拒绝。项目文件在客户尚未导入时，错误原因写明找不到客户编码。

## PDF

仓库的 pom 没有 iText、OpenPDF 或 Flying Saucer。选定在 `ruoyi-odm` 增加 `com.openhtmltopdf:openhtmltopdf-pdfbox`，用 HTML 模板生成 PDF。模板放在 `ruoyi-modules/ruoyi-odm/src/main/resources/pdf/{bizObject}/{templateName}.html`。模板名来自详情布局一节里 `layout_kind = pdf` 的 `component` 字段，只允许字母、数字和中划线，读取前校验路径仍在该对象的目录下。

导出接口：

| 对象 | 路径 | 权限 |
|---|---|---|
| 项目 | GET `/odm/project/{projectId}/pdf` | `odm:project:query` |
| 线索任务 | GET `/odm/task/{taskId}/pdf` | `odm:task:query` |
| 跟进 | GET `/odm/follow/{followId}/pdf` | `odm:follow:query` |

可选查询参数 `layoutCode`。传入时必须是该对象的 pdf 布局且 status 为 0，否则 400，原因写明布局不存在或已停用。不传时走 `resolve` 的 pdf 结果：用户或角色分配、默认 pdf、都没有则 409，提示尚未配置 PDF 布局。单据不存在返回 404。生成失败记日志并返回 500，不把模板路径抛到前端。

详情页加「导出 PDF」按钮，调用上述 GET，按当前对象是否另有 pdf 分配决定模板。按钮权限与查询相同。无权限用户不能通过改 ID 下载，接口使用和详情一样的权限字。

验收：给跟进配一条默认 pdf 模板和一条指定模板。不带 `layoutCode` 时导出默认模板中的跟进编号和标题。带指定 `layoutCode` 时用另一套版式，页面上打开的仍是详情布局。把 ID 换成不存在的值得到 404。去掉查询权限后导出被拒绝。

## 首页日历

待办接口 `GET /workflow/task/pageByTaskWait` 由 `FlwTaskMapper.getListRunTask` 查询。关联的是 `flow_task`、`flow_user`、`flow_definition`、`flow_instance`、`flow_instance_biz_ext`。选出的时间只有任务的 `create_time` 和 `update_time`。办理人条件是 `flow_user.processed_by` 等于当前用户，`type` 为 1、2、3，节点类型为中间节点，实例状态为待审。

计划时间在业务表上，不在流程表上。`odm_task_follow` 有 `plan_start_date`、`plan_complete_date`。`odm_task` 有 `plan_start_date`、`plan_end_date`。`odm_project` 有 `plan_complete_date`，但项目本身没有挂在这条待办查询上。日历不新增日期列。

新接口 `GET /workflow/task/calendar`，参数 `beginDate`、`endDate`，权限与待办列表相同：登录即可，范围用同一套 `flow_user` 条件，不能传 userId 看别人的待办。实现放在 `FlwTaskServiceImpl`，先取出当前用户的待办，再按 `flow_code` 补日期：

`odm_task_follow`：用 `business_id` 对应 `follow_id` 读取计划开始和计划完成。两个都有则作为区间；只有一个则起止都用这一天；两个都空则用 `flow_task.create_time` 的日期，起止同一天。

`flow_code` 不是跟进的待办：起止都用 `flow_task.create_time` 的日期。线索任务目前没有单独的流程编码，任务上的计划日期先不进日历，直到该对象真的产生待办。

返回字段：`taskId`、`flowCode`、`businessId`、`businessCode`、`businessTitle`、`nodeName`、`formPath`、`startDate`、`endDate`。区间与请求的 begin、end 有交集才返回。`business_id` 对不上跟进记录时，该条退回 `create_time`，不把整月查询打成失败。

前端在 `views/odm/home/default.vue` 使用月视图和周视图。点击一条时走 `workflowCommon.routerJump`。现有实现把 `formPath` 原样当作 `path`，并把 `businessId` 放进 `query.id`。跟进定义上的路径是 `/odm/follow-detail/:followId`，菜单路由也是这个模式。跳转前要把路径中的 `:followId` 换成 `businessId`，详情页才能命中 `route.params.followId`。`query.id` 仍然带上，跟进详情已经同时认这两个值。其他流程的 `formPath` 若不含冒号占位，保持现在的跳转。

空日期正常画出格子，不补假数据。切换月、周只改本地区间并重新请求。待办办理完成后回到首页，日历按最新待办重新查询，已办不再出现。

验收：执行人的跟进计划完成日在本月，验收人的计划日在另一天。执行人打开日历只看到自己节点上的那条，点进去是这条跟进。验收人在提交验收之前看不到它，提交之后看得到。把计划日期改成与单据一致的另一天，刷新日历后位置跟着变。没有任何待办的周仍显示七天。用户甲不能通过改参数看到用户乙的待办。
