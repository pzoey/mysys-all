# 美源 ODM 系统优化与交付事项清单 V1.1 开发评估

> 评估日期：2026-11-11（Asia/Shanghai）  
> 仓库：`pzoey/mysys-all`，默认分支 `6.X`，提交 `695dbcca6f63f6694910d6b5b4197daa86ee24e9`（2026-11-11 11:05，Asia/Shanghai）  
> 对照基线：`docs/基础优化/美源ODM系统优化与交付事项清单-V1.1.md`  
> 方法：只读核对 `6.X` 现有代码、SQL、菜单与页面；未改代码、未 clone、未在测试环境联调。GitHub `search_code` 对该新建私有库尚未建立索引，路径均来自 `get_git_tree` 与文件原文。  
> 人天：熟悉本栈的 1 名开发，含权限、异常与回归；区间不是承诺工期。

## 一、总体结论

26 项中，按验收口径完整落地的为 **0 项**。代码层可给出核查结论的 **4 项**（05、18、21、24，授权与联调仍需测试环境实测）。**部分已有 15 项**（01、02、06、07、10、11、13、14、15、16、17、19、20、22、26）。**缺失 7 项**（03、04、08、09、12、23、25）。

仓库已有可复用底座，但本清单多数事项还没有按验收标准交付：

- 后端是 RuoYi-Vue-Plus 6.X（Java 21）+ Warm-Flow；前端是 `plus-ui-6.X-Vue`。业务模块在 `ruoyi-modules/ruoyi-odm`，另有 `ruoyi-workflow`、`ruoyi-metabiz`、`ruoyi-system`、`ruoyi-base`、`ruoyi-ai`。
- ODM 主数据、项目、线索任务、跟进、销售商品、订单需求的 Java 服务、物理表和详情关联已经存在；跟进已编码接入 Warm-Flow（`odm_task_follow`），但流程定义必须在设计器发布，仓库内没有可执行的流程节点 SQL，完成报告写明尚未做端到端联调。
- 平台已有工作流「我的待办/已办」、顶部消息盒子、OSS 上传下载、Excel 导入导出框架、钉钉组织人员同步、页签缓存（上限 **15**）、VXE `BizDataGrid`。首页仍是 RuoYi 产品介绍页，没有待办、通知清单、日历，也没有按角色分配首页。
- 销售易同步在代码、表字段和文档中都未找到。国家/客户/品牌实体没有外部 ID。项目控制器没有导入接口。
- 钉钉工作通知不是工作流官方通道：`MessageTypeEnum` 只有站内信、邮箱、短信。ODM 逾期通知是骨架实现，接收人直接传系统 `userId`，未走 `sys_social` 钉钉 userid。`odm.notify.public-base-url` 为空则不带跳转。
- 开放 PR 仅有草稿 `#1`（`setup/codespaces-test-deploy`，2026-11-10 18:13 Asia/Shanghai），内容是 Codespaces 与测试部署基础，**未合并进 `6.X`**，不能当作测试环境已就绪。
- 同目录 `03-SOP与MetaBiz-Workflow集成技术设计-V1.1.md` 主张新建 `ruoyi-sop`、15+ 张 SOP 表和 Meta 绑定。这与清单「暂缓通用 SOP 配置器、动态元数据驱动器和平台抽象」「用现有 Java 服务、物理表字段和明确业务规则」直接冲突。本期不得按 03 号设计开工。

**第一批剩余工作量（含 08 销售易且授权已确认）：约 25–48 人天。** 若销售易授权和字段映射本周确认不了，08、09 应移出第一批，其余约为 **14–28 人天**。一名开发不可能在一周内做完整份第一批。

**主要阻塞：** 销售易接口授权与字段映射未确认；钉钉 userid 映射与工作通知权限未实测；`odm_task_follow` 未在测试环境发布并跑通；测试环境部署方案还在未合并的 PR 里；导入去重、PDF 布局、列配置粒度仍未拍板。

**下周演示可落地范围：** 在测试环境展示已有 ODM 对象链（项目→任务→跟进→销售商品/订单需求）、页签缓存（可将上限改为 20）、列表 Grid，以及——若流程已发布——跟进从发起到办结进入「我的待办」。AI 演示可走已有 `views/ai/chat` 或 MetaBiz AI 草稿接口，但要先有可用的测试环境和模型配置。不要把销售易同步、PDF、在线 Office、首页日历、岗位角色初始化放进下周必演清单。

## 二、分项评估

### 01 首页 Workflow 待办（P0）— 部分已有

平台待办在工作流模块，不在首页。`plus-ui-6.X-Vue/src/views/index.vue` 是「RuoYi-Vue-Plus 控制台」产品介绍，没有待办组件。待办页面为 `plus-ui-6.X-Vue/src/views/workflow/task/taskWaiting.vue`、`taskFinish.vue`，接口 `GET /workflow/task/pageByTaskWait`、`/pageByTaskFinish`（`FlwTaskController`）。ODM「我的待办」已下线：`script/sql/update/update_odm_todo_menu_offline.sql`，当前树中已无 `OdmTodoController` 和 `views/odm/todo`。跟进详情可接收 `route.params.followId`、`query.id`、`query.followId`（`views/odm/follow/detail.vue`），表单路径约定为 `/odm/follow-detail/:followId`。

剩余：在首页增加当前用户可处理任务列表，点击进入任务或业务单据，处理后刷新；权限与工作流待办一致，不要重建已下线的 ODM 待办中心。  
人天：2–4。依赖 17 在测试环境跑通。

### 02 首页通知清单（P1）— 部分已有

首页没有通知清单。顶部消息栏已有分类盒子，见 05。`sys_message` 可存消息，但表和 `SysMessageController`（仅 `GET /resource/message/box`）没有已读字段或已读接口；已读写在浏览器本地 `message_read_ids:{userId}`（`plus-ui-6.X-Vue/src/utils/message-read.ts`）。换设备或清缓存会丢失。

剩余：首页独立通知区，与待办区分；若验收要求服务端已读，需补表和接口。  
人天：1.5–3。可与 01、05 并行。

### 03 首页日历（P1）— 缺失

`6.X` 文件树中没有日历、日程、agenda、FullCalendar 等页面或服务。清单写「复用已有日程能力」，但代码中未找到可复用的业务日程数据源。

剩余：先确认数据源，再做月/周视图；不能虚构业务日程。若没有日程表，需要先定是复用跟进计划日期，还是新建日程，否则不能开工。  
人天：有现成数据源 3–5；从零建日程另计。  
风险：需求前提不成立。

### 04 首页按用户/角色分配（P1）— 缺失

没有首页方案表、分配表、按角色切换首页的路由或配置。登录后默认进入 `views/index.vue`。

剩余：库表维护方案与适用角色/用户，未配置回退默认首页；页面用固定组件，不要做动态元数据首页。  
人天：2–3。可与 01–03 一起设计，避免多次改首页。

### 05 顶部消息栏核查（核查）— 核查完成（代码层）

已有实现：

- 入口：`plus-ui-6.X-Vue/src/layout/components/Navbar.vue` 消息铃铛，未读数来自 `useNoticeStore().unreadCount`。
- 盒子：`layout/components/notice/index.vue`，页签「系统 / 通知 / 工作」，点击可 `router.push(path)`，支持全部已读。
- 分类：`utils/push-message.ts` 的 `NOTICE_GROUP`；后端 `SysMessageServiceImpl` 按 type/source 写入 `system/notice/workflow`，工作流来源为 `PushSourceEnum.WORKFLOW`。
- 工作流跳转：`FlwCommonServiceImpl#sendMessage` 待办走 `PATH_TASK_WAITING`，结果通知走 `PATH_MY_DOCUMENT`。
- 推送：`ruoyi-common-push`（SSE/WebSocket）+ `sys_message` 落库，盒子查 30 天内最多 100 条。

缺口：已读只在本地；没有服务端已读；首页不展示该清单；工作流消息跳的是「我的待办」列表，不是直接进跟进详情（跟进详情本身已兼容 `query.id`）。钉钉不经过该消息栏。测试环境是否真正弹出、跳转是否越权，需要实测。

剩余：测试环境验证三类消息、已读、工作消息跳转；把缺口写入验收，避免重复开发。  
人天：0.5–1（实测）。不必重做消息栏。

### 06 收敛定制化 LTC 方案（P0）— 部分已有

现有的是硬编码 ODM 阶段和跟进矩阵，不是 LTC 方案文档，也不是 SOP 引擎。仓库没有 `ruoyi-sop` 模块。已有：`OdmProject.projectStage/manageStatus`、`OdmTask` 阶段与管理状态接口 `PUT /odm/task/{id}/stage|manageStatus`、`OdmFollowMatrix` 与 `GET /odm/follow/availableTypes`、跟进状态机、`docs/odm-项目管理完善方案-V1.2.md` 及 V1–V3 交付说明。

03 号设计要求新建 SOP 表、`sop_binding_def`、Meta 字段绑定和 `/sop/**` API，与本项及清单交付原则冲突。本项交付物应是「阶段事项 ↔ 现有对象/字段/状态/异常」映射，并据此拆任务，而不是按 03 号建引擎。

剩余：输出映射与规则（含异常、权限），标出已有和缺口；不要开发通用 SOP 配置器。  
人天：2–4（设计与核对）。是 07、17 的前置。

### 07 串联 ODM 业务对象（P0）— 部分已有

对象和关联已经贯通到代码层：

| 对象 | 表/实体 | 接口前缀 | 页面 |
|---|---|---|---|
| 国家 | `odm_country` / `OdmCountry` | `/odm/country` | `views/odm/country/index.vue` |
| 客户 | `odm_customer`，含 `countryId` | `/odm/customer` | `views/odm/customer/index.vue` |
| 品牌 | `odm_brand`，含 `customerId` | `/odm/brand`，`optionselect?customerId=` | `views/odm/brand/index.vue` |
| 项目 | `odm_project`，含客户/品牌/销售国家及快照 | `/odm/project` | `views/odm/project/index.vue`、`detail.vue` |
| 线索任务 | `odm_task` | `/odm/task` | `views/odm/task/index.vue`、`detail.vue` |
| 跟进 | `odm_task_follow` | `/odm/follow` | `views/odm/follow/index.vue`、`detail.vue` |
| 销售商品 | `odm_sales_product` 及明细/阶梯 | `/odm/salesProduct`，`GET /byTask/{taskId}` | `views/odm/sales-product/*` |
| 订单需求 | `odm_order_demand` 及行 | `/odm/orderDemand`，`GET /byTask/{taskId}` | `views/odm/order-demand/*` |

跟进详情可跳转所属任务、项目；报价/评审跟进可引用本任务商品和订单需求；任务详情有销售商品、订单需求页签（见 `docs/odm-销售商品订单需求与跟进工作流-开发完成报告.md`）。权限字为 `odm:*`。

剩余：按验收准备完整样例，核对该链导航、快照和权限；补清单认为不足的入口。未在测试环境走通样例。  
人天：3–6。依赖 06 的对象映射。

### 08 销售易基础数据同步（P0）— 缺失

在 `6.X` 全部 1722 个文件中，未找到销售易、xiaoshouyi、xsy 同步客户端、任务或文档。`OdmCountry`、`OdmCustomer`、`OdmBrand` 没有外部 ID 字段。国家目前靠 `update_odm_project_phase2_master.sql` 种子。清单已指出授权、字段映射、去重策略需先确认，代码侧仍全部空缺。

剩余：确认授权和映射后再加外部 ID、同步服务、去重与失败日志。未确认前不应排进演示。  
人天：8–15，授权不清会继续上浮。这是第一批最大阻塞。

### 09 项目数据导入（P0）— 缺失

`OdmProjectController` 只有 list/optionselect/get/add/edit/remove，没有模板、导入、错误报告接口。前端项目页未见导入入口。客户、负责人关联需要先有主数据。

剩余：模板、字段校验、错误行报告、重复数据处理规则（清单要求开工前确认）。  
人天：3–5。依赖模板和去重规则；若项目必须带销售易客户，则依赖 08。

### 10 Excel 批量导入（P1）— 部分已有

平台能力已有：`ruoyi-common/ruoyi-common-excel`（`ExcelBuilder`、校验注解、`DefaultExcelListener`）。范例：`SysUserController` 的 `POST /system/user/importTemplate`、`/importData`、`SysUserImportListener`（支持 `updateSupport`），以及 `ruoyi-demo` 的 `TestExcelController`。ODM 各国、客户、品牌、项目、任务、跟进、销售商品、订单需求控制器均无导入接口。

剩余：按对象复用 Excel 框架补模板、校验、权限和错误报告；先做 09 再推广。  
人天：在 09 之后，每类对象约 1–2，首批若含国家/客户/品牌/项目约 4–8。

### 11 列表 Excel 导出（P1）— 部分已有

同样可复用 `ExcelBuilder`。范例：`POST /system/user/export`。ODM 各列表控制器没有 export 接口，也没有按筛选与权限导出的实现。

剩余：各列表按当前筛选和数据权限导出，字段格式与列表一致。  
人天：2–4（视对象数量）。可与 10 并行，但应共用字段定义。

### 12 详情 PDF 导出（P1）— 缺失

树中没有 iText、OpenPDF、Jasper、wkhtml 等库或导出接口，只有 `plus-ui-6.X-Vue/src/assets/icons/svg/pdf.svg`。布局分配规则未确认。

剩余：选定 PDF 组件后，按指定布局或默认布局导出，并做权限控制。  
人天：4–8。依赖 13 的布局规则；不要放进下周演示。

### 13 业务对象多布局（P1）— 部分已有

MetaBiz 已有多布局：`script/sql/update/update_metabiz_multi_layout.sql`（`meta_view.is_default`、`meta_view_assign`，按角色和 `list/form/detail` 分配，未分配回退默认），提交说明为「业务对象多布局（list/form/detail + 角色分配）」，前端有 `MetaFormLayout.vue`、`MetaLayoutDesigner.vue`。ODM 详情是硬编码 Vue 页，没有走 Meta 布局。清单允许复用现有布局管理，但「暂缓动态元数据驱动器」——若要把 ODM 对象注册进 MetaBiz，需先确认这不算违规。

剩余：先决定 ODM 是接入 Meta 布局，还是只做 ODM 自己的布局配置；再实现默认及其他布局、无配置回退。  
人天：3–6。规则未定时不要开工。

### 14 VXE 双栏列设置（P1）— 部分已有

`plus-ui-6.X-Vue/src/components/BizDataGrid` 已用 VXE 做表头筛选、排序、列显隐。列设置是 `GridToolbar.vue` 里的勾选弹出层，不是「左可选、右已选、可排序」双栏。隐藏到只剩一列时会阻止继续隐藏。近期已合并到 `6.X`：`cursor/tags-cache-and-biz-grid-804a`、`grid-theme-filter-sort-persist-e115`、`grid-size-tags-odm-lists-3692`（最后合并于 2026-11-11 08:29 Asia/Shanghai）。

剩余：改成双栏，支持添加、删除、排序，并保护必需列。  
人天：1–2。与 15 一起做更合适。

### 15 个人列配置持久化（P1）— 部分已有

列显隐写入浏览器 `localStorage`，键为 `biz-grid-columns:{columnStorageKey}`（`BizDataGrid/index.vue` 的 `cache.local`），不是数据库，服务端不能按用户隔离。筛选、分页、滚动写入 `sessionStorage`（`utils/gridWorkspace.ts`），关页签或关浏览器会话会丢。清单要求按用户及业务对象/列表标识存库，刷新和重新登录不丢失，用户之间、列表之间不串。

剩余：建表和 API，按 userId + 列表标识存列设置；确认是否包含顺序、宽度、筛选。粒度未拍板。  
人天：2–4。

### 16 常驻页面上限 20（P0）— 部分已有

机制已在，数值仍是 15。`plus-ui-6.X-Vue/src/utils/tagsViewCache.ts`：`export const TAGS_VIEW_MAX = 15`，提示「当前常驻页签已达到上限，请先关闭不需要的页签」。`tagsView.ts` 的 `willAccept` 达到上限拒绝新开；`AppMain.vue` 的 `KeepAlive` 使用同一常量。这与 01 号操作说明「建议上限 15」一致，与本清单「疑似 15 改到 20」不一致。

剩余：把常量改为 20，回归开关、刷新、超过上限提示。  
人天：0.3–0.5。无外部依赖，可立刻做。

### 17 现有 Workflow 跑通（P0）— 部分已有

跟进接入代码已写完，不能等同于已在测试环境跑通。要点：

- `OdmFollowWorkflowHelper.FLOW_CODE = "odm_task_follow"`，节点 `odmFollowExecute`、`odmFollowAccept`；创建跟进时 `WorkflowService.startWorkFlow`，提交验收/通过/驳回/取消走引擎；`updateAssignee` 校准办理人。
- 监听：`OdmFollowWorkflowListener`，条件 `flowCode eq 'odm_task_follow'`。
- 迁移：`POST /odm/follow/migrateWorkflow`，权限 `odm:follow:migrate`。
- 发布约定：`script/sql/update/odm_task_follow-流程发布说明.md`、`update_odm_follow_workflow.sql`。脚本不插入 `flow_definition`/`flow_node`。
- 完成报告（2026-11-10 11:04 Asia/Shanghai）写明：未执行升级 SQL，未做跟进流程端到端联调；未发布前新建跟进会因启动失败整单回滚。

剩余：在测试库执行 SQL，设计器发布流程，迁移历史，用真实单据走发起→办理→办结，核对待办与 `wf_status`。这是配置和联调，不是再写一套引擎。  
人天：2–4（含缺陷修复）。阻塞演示中的流程部分。

### 18 钉钉通知现状核查（核查）— 核查完成（代码层）

工作流通知（`FlwCommonServiceImpl#sendMessageByType`）：

- 支持类型只有 `MessageTypeEnum`：`1` 站内信、`2` 邮箱、`3` 短信（短信是 TODO 日志）。
- **没有钉钉分支。** 待办站内信会带 `PATH_TASK_WAITING`。

ODM 通知（`OdmNotifyServiceImpl`）：

- `notifyUsers`：站内 `MessageService.publishMessage` + 钉钉 `asyncsend_v2` 骨架；去重键写入 `odm_notify_log`。
- 凭证来自 `dingtalk.*` 或 `justauth.type.dingtalk.*`；缺凭证记状态 `2` 并跳过。
- `userid_list` 使用 `String.valueOf(userId)`，代码注释写明应映射钉钉 userid。存在 `DingTalkSocials`，ODM 发送路径未调用。
- `odm.notify.public-base-url` 为空则只发文本。
- 稳定调用点是逾期日批 `OdmOverdueNotifyJob`（cron `0 10 9 * * ?`）。跟进状态机默认不调 `notifyUsers`（与既有评估一致）。

组织同步是另一条线：`DingTalkClient` + `DingTalkOrgSyncServiceImpl`，菜单 `system/dingtalk`，见 24。不要和待办推送混成一套新系统。测试环境能否真正发到钉钉，代码无法证明。

剩余：在测试环境用真实凭证验证 token、工作通知权限、userid 映射；补充调用点清单。  
人天：0.5–1（实测）。19、20 必须等这次结论，避免重复建设。

### 19 待办推送钉钉（P0）— 部分已有

ODM 有发送骨架和失败日志，但接收人映射不正确，工作流待办不会走钉钉。新待办主要产生在 Warm-Flow 任务创建时，当前只发站内信（若流程配置了消息类型）。

剩余：打通系统用户到钉钉 userid；在任务创建/指派时推送，控制重复，保留失败日志。优先扩展现有 `FlwCommonServiceImpl` 或复用 `OdmNotifyServiceImpl`，不要再写第三套。  
人天：3–6。依赖 18 和 `sys_social` 数据质量。

### 20 钉钉 URL 回跳（P1）— 部分已有

路径已预留：逾期通知为 `/odm/task-detail/{id}`、`/odm/follow-detail/{id}`；工作流站内信为待办页。跟进详情已兼容 `query.id`。钉钉消息在配置了 `public-base-url` 后只是把 URL 拼进文本，不是工作通知链接卡片。未登录跳转依赖系统登录页的 `redirect`（`Navbar.vue` 退出逻辑可见），深链权限要靠业务接口鉴权，未见钉钉入口的额外校验。公网域名仍待配置。

剩余：配置测试环境公网地址，验证点击后登录并进入正确单据，越权被拒绝。  
人天：1–2。依赖 19 和域名。

### 21 若依文件能力核查（核查）— 核查完成（代码层）

已有：

- 存储：`ruoyi-common-oss` S3 兼容客户端（`OssClient`、`OssFactory`、`SysOssController` `/resource/oss/upload|download|list|listByIds|{ossIds}`），权限 `system:oss:*`。`OssConstant.CLOUD_SERVICE` 为 aliyun/qcloud/qiniu/obs。**代码中没有名为 MinIO 的模块**；若运行配置指向 MinIO 端点，属于 S3 兼容用法，需查运行库 `sys_oss_config`，本次未连库。
- 预览：`OssConstant.PEREVIEW_LIST_RESOURCE_KEY`（`sys.oss.previewListResource`）；前端只有 `components/ImagePreview/index.vue`。`FileUpload` 对 doc/docx/xls/xlsx/ppt/pptx/txt/pdf 用 `file.url` 新窗口打开，不是应用内预览。
- 分享：未找到分享、外链、过期链接等 API 或页面。
- 编辑：未找到 ONLYOFFICE、Collabora、KKFile 等集成。
- ODM 附件：`odm_biz_file` + `OdmBizFileController` + `OdmFilePanel.vue`，只有上传关联和删除关联，没有预览/分享按钮。

权限：上传下载删除有 `@SaCheckPermission`；直接打开 `oss.url` 是否可绕过权限，取决于存储桶策略和 URL 是否签名，必须在测试环境用直链验证。

剩余：在测试环境实测格式、直链权限和当前配置的存储供应商，形成缺口清单。  
人天：0.5–1。

### 22 常见文件预览分享（P1）— 部分已有

上传、权限下载、图片预览、新窗口打开 URL 已有。缺少 PDF/Word/Excel/TXT 的应用内预览、分享和「不支持格式」的统一提示；`OdmFilePanel` 未接这些能力。直链权限未证实。

剩余：在权限控制下预览和分享上述格式，无权限不能靠直链访问，不支持格式要提示。  
人天：4–8。依赖 21 的实测结论。不作为演示阻塞。

### 23 开源 Office 编辑调研（评估）— 缺失

仓库中没有 ONLYOFFICE、Collabora 的调研文档或集成代码。本项是评估，不是实施；清单写明不作为本期阻塞。

剩余：给出许可证、部署、兼容性、成本和是否本期实施的结论。  
人天：1–2（调研）。第三批再决定是否实施。

### 24 钉钉岗位接口核查（核查）— 核查完成（代码层）

`DingTalkClient` 只调用通讯录：`/gettoken`、`/topapi/v2/department/get`、`/listsub`、`/topapi/v2/user/list`。没有独立岗位/职位管理 API。`DingTalkModels.DingEmployee` 有 `title`（职位）和 `jobNumber`（工号），来自用户列表。`DingTalkOrgSyncServiceImpl` 把 `title` 写入 `SysUser.remark`（截断 500），**不写入 `sys_post`，不建立 `sys_user_post`**。新用户只授予配置项 `defaultRoleId`。本地岗位模块仍在：`SysPostController`、`views/system/post/index.vue`。接口授权、返回样本和频控必须用测试应用实测，代码无法代替。

剩余：用测试应用拉一条用户样本，确认 `title` 是否就是业务要的岗位，以及应用权限是否足够。  
人天：0.5–1（实测）。

### 25 岗位角色初始化（P1）— 缺失

没有钉钉职位到系统岗位、岗位到角色的映射表或初始化任务。重复执行去重和权限人工审核也未做。

剩余：等 24 确认字段可用后，再做映射、幂等初始化和人工审核步骤。  
人天：2–4。依赖 24。不要放进下周演示。

### 26 AI 快速迭代演示（P0）— 部分已有

已有 AI 模块：`ruoyi-modules/ruoyi-ai`（`SnailAiController`）、`plus-ui-6.X-Vue/src/views/ai/chat/index.vue`、`ruoyi-metabiz/.../integration/ai/MetaAiController`（改 meta 草稿骨架）。测试环境部署没有进默认分支：唯一开放 PR `#1` 仍是草稿，增加 Codespaces、CI、环境变量注入和部署指南，明确未配置 ECS 自动部署、未执行数据库升级 SQL、未改运行环境。`6.X` 没有 `.github` 工作流文件。

剩余：先有隔离的测试环境并冻结版本；再彩排「小需求确认 → AI 改码 → 测试 → 发布 → 验收」，准备失败回退，不影响正式环境。  
人天：2–5（含环境）。这是演示前置，不是业务功能本身。

## 三、批次建议

清单原建议大体合理：先核查和主链路，再首页/导入导出/文件，Office 放最后。需要调整的是范围和节奏，不是方向。

1. **08、09 不要和「下周演示」绑在一起。** 销售易授权、字段映射、去重规则未确认前，08 不能真实开工；09 若依赖销售易客户同样被卡住。第一批可先做 09 的模板草案，但不要承诺同步结果上演示。
2. **16 可以立刻做**，工作量很小，且与演示体验直接相关。
3. **17 必须进第一批，但要按「发布 + 联调」排期**，不要当成已完成开发。
4. **19 等 18 的实测结论。** 工作流没有钉钉通道，应扩展现有通知，而不是新建一套。
5. **不要按 03 号 SOP 设计启动建表或 `ruoyi-sop`。** 06 只出映射文档。
6. **26 的前置是测试环境。** PR `#1` 未合并、未对接 ECS，应单独作为演示准备项，不要假定环境已在。
7. 第二批保持首页（01–04）、Excel/PDF、布局与列设置、文件预览、岗位初始化；其中 03 要先确认日程数据源，12、13 要先确认布局规则。
8. 第三批仍只做 Office 调研结论，通过后再实施。

建议的第一批（可平行）：05/18/21/24 测试环境补测、16、06、07、17、26 环境与彩排；18 结论出来后排 19；08/09 仅在授权和规则确认后进入，否则改到第二批。

分批人天（1 人，区间）：

| 批次 | 内容 | 人天 |
|---|---|---|
| 第一批（建议调整后，不含未确认的 08/09） | 核查实测、16、06、07、17、19、26 | 14–28 |
| 第一批（若 08/09 授权与规则已确认并纳入） | 上项 + 08 + 09 | 25–48 |
| 第二批 | 01–04、10–15、20、22、25 | 22–40 |
| 第三批 | 23 调研；实施另估 | 调研 1–2 |

06 与 16 可并行；07 依赖 06；17 依赖流程发布和测试库；19 依赖 18；08 独立但被外部授权阻塞；09 依赖主数据和去重规则；01 依赖 17 的待办数据。

## 四、开工前必须确认

1. 销售易：接口授权、环境、国家/客户/品牌字段映射、主数据去重和更新策略。未确认则 08 不能开工。
2. 钉钉：工作通知权限、userid 与 `sys_social` 映射是否已有数据、`odm.notify.public-base-url` 测试域名。未确认则 19、20 不能按生产标准验收。
3. 在测试环境发布 `odm_task_follow`，执行 ODM 相关升级 SQL，做一次历史迁移，并用两个账号跑通发起到办结。
4. 项目/Excel 导入的重复数据处理规则（跳过、更新、报错）。
5. PDF 是否必须按 Meta 或其它布局导出；没有规则不要做 12。
6. 列配置存哪些字段（显隐、顺序、宽度、筛选），键的粒度到对象还是到具体列表页。
7. 03 项「已有日程」若确认不存在，要改数据源或改期。
8. ODM 多布局是否允许接入 MetaBiz 布局管理，避免与「暂缓元数据驱动」打架。
9. 测试环境负责人、访问地址、是否允许 AI 改码发布；演示版本冻结点。PR `#1` 是否合并、凭证是否已从 Git 历史轮换（该 PR 说明历史中仍有旧凭证）。

## 五、需求问题

1. **03 号 SOP 设计与清单冲突。** 清单明确暂缓通用 SOP 和元数据驱动；03 号设计要新建 SOP 模块和一批表，且写明「未授权建表或实施」。评估与排期以清单为准，03 号文档应标为缓议，避免被当成实施说明。
2. **03 项日历的前提不成立。** 「复用已有日程能力」在代码中找不到对象。
3. **09 与 10 重叠。** 09 是项目导入，10 是通用导入，应先做 09 作为样板，避免两套模板和校验。
4. **01 不要复活已下线的 ODM 待办中心。** 待办已收口到工作流「我的任务」，首页应复用 `pageByTaskWait`。
5. **17 的验收依赖运行配置，不是再写代码就能关闭。** 把「代码已接入」写成「已跑通」会误导演示范围。
6. **08 作为 P0 进入第一批，但授权和映射都未确认**，和「先核查再补缺」不一致，应按阻塞项管理。
7. **已读状态若按「重新登录不丢失」来验收，当前顶部消息栏也不达标**（只存在本地）。02、05 需统一口径。
8. **历史文档口径不一。** `docs/odm-实现评估.md` 基于 V1.2「不工作流、不销售易」，之后跟进已接入 Warm-Flow，且本清单重新提出销售易。新评估以 `6.X` 现码和本清单为准。

