# 统一数据列表 Grid 表头筛选改造操作说明

> 版本：V1.0  
> 日期：2026-11-10  
> 适用工程：pzoey/mysys-all / plus-ui-6.X-Vue  
> 目标分支：6.X  
> 文档性质：可直接交由 AI 编程工具或前端工程师执行的实施说明

## 1. 改造目标

将当前传统“页面顶部 Form 搜索区 + 下方 Table”的列表交互，统一改造为以数据 Grid 为中心的企业业务工作台。

目标交互：

- 不再在列表上方单独放置一整块搜索 Form。
- 用户直接在 Grid 表头对字段进行筛选、排序。
- 筛选条件集中展示在 Grid 上方 Toolbar，以条件标签（Filter Chips）呈现。
- 每个筛选条件可以单独删除、修改；支持清空全部筛选。
- 支持多个字段组合筛选。
- 保留全局文本搜索、刷新、列显隐、分页、批量操作、权限控制等能力。
- 筛选和排序由前端统一管理，后端仍执行服务端过滤、排序、分页。
- 形成全局通用的 BizDataGrid 组件，先以 ODM 项目列表验证，再逐步推广到其他业务列表。

本次是全局 UI 基础能力建设，不是仅把某个页面的搜索表单挪到表格上。

## 2. 当前工程核查结果

已核查 6.X 分支以下内容：

| 文件 | 当前情况 |
|---|---|
| src/views/odm/project/index.vue | 顶部 el-card + el-form 搜索区；下方 el-card + el-table；筛选字段为项目编号、项目名称、客户、管理状态 |
| src/views/odm/country/index.vue | 同样使用顶部 el-form 搜索区和 el-table |
| src/components/RightToolbar/index.vue | 已有搜索区显示/隐藏、刷新、列显隐能力；需要重新定义为 Grid Toolbar，而不是继续围绕传统 Form 搜索 |
| src/hooks/table/useTableSortQuery.ts | 当前封装面向 ElTableInstance，不能直接假定与 VXE Table API 兼容 |
| src/components/Pagination | 已有统一分页组件，可评估复用；需保证 Grid 分页状态与请求参数一致 |
| src/main.ts | 已注册 VxeUIPlugin 与 VxeTablePlugin，并导入 vxe-pc-ui、vxe-table 样式 |
| package.json | 已安装 vxe-table 4.23.4、vxe-pc-ui 4.20.18，无需为本次试点新增表格依赖 |

### 2.1 表格技术选型结论

本工程同时存在 Element Plus Table 和已安装、已全局注册的 VXE Table。

本次建议：
- 新建统一 BizDataGrid 时，以现有 VXE Table 作为优先实现基础，重点验证其表头筛选、排序、列配置、固定列、服务端分页和自定义筛选弹层能力。
- 不新增第二套表格依赖。
- 不要求一次性把全工程旧 el-table 全部替换。
- ODM 项目列表作为第一张迁移页面；试点通过后形成统一规范，再按业务优先级迁移其他列表。
- 如果 VXE Table 的某项交互经验证无法满足要求，可在 BizDataGrid 内封装自定义表头和筛选弹层；业务页面不得直接各自实现一套。

这不是 MetaBiz 方案。BizDataGrid 是普通 Vue 组件，配置由页面代码明确传入，不读取 MetaBiz 元数据，不依赖对象设计器。

## 3. 目标页面结构

统一列表页由四个区域组成：

1. 页面标题与主操作区；
2. Grid Toolbar；
3. DataGrid 表格；
4. 分页区。

### 3.1 页面标题与主操作区

左侧：
- 页面标题，例如“全部 ODM 项目”；
- 可选的视图名称或视图切换入口（本次不强制实现视图管理）。

右侧：
- 新增；
- 导入（页面有导入能力时显示）；
- 导出（页面有导出能力时显示）；
- 其他业务操作。

批量操作应结合选中行状态展示，不要把所有操作按钮堆到表头。

### 3.2 Grid Toolbar

建议组成：
- 全局文本搜索输入框；
- 当前筛选条件标签；
- 清除全部筛选；
- 刷新；
- 列显示/隐藏；
- 密度/行高（可选，本次不是必须）；
- 更多操作入口（可选）。

筛选标签示例：

- 客户：DemoCustomer ×
- 管理状态：待启动 ×
- 创建日期：2026-11-01 至 2026-11-10 ×

要求：
- 标签展示用户可读的字段名称和筛选值，不直接暴露 API 字段名。
- 点击单个标签的删除按钮，只删除该条件并重新查询。
- 点击标签主体可以重新打开该字段的筛选弹层并修改条件。
- 清除全部筛选时保留全局搜索框是否清空，应有统一行为；本项目建议清空所有筛选及全局搜索，但保留当前 pageSize。
- 筛选条件变更后 pageNum 重置为 1。
- 刷新按钮重新请求当前条件的数据，不清空筛选。

### 3.3 Grid 表头

每个支持筛选的字段，在表头提供明确的筛选入口。筛选入口不能与排序图标混淆。

字段表头可以提供：
- 字段名称；
- 排序状态；
- 筛选状态；
- 列菜单（如冻结/列设置，非本次强制）。

表头筛选完成后，Toolbar 必须同步展示筛选条件。

### 3.4 视觉规范

参考销售易截图中的交互理念，但不照搬其品牌视觉：

- 表格成为页面主体，减少传统 Form Card 占用的纵向空间。
- 页面采用浅色工作区，表格行背景和边界轻量化。
- 表头与数据行层次清晰，筛选图标状态明显。
- 筛选弹层宽度适中，支持搜索和多选，不遮挡关键表格区域。
- Toolbar 条件标签紧凑，可横向换行；过多时允许折叠或横向滚动。
- 保持现有侧边导航、顶部导航、权限按钮和全局主题能力，不在本次改造中重做整个 Layout。
- 不允许把筛选弹层设计成另一个大型 Form 页面。

## 4. 字段筛选交互规范

筛选器按字段数据类型选择交互，不为所有字段提供同一种输入框。

| 字段类型 | 基础操作 |
|---|---|
| 文本 | 包含、等于、不包含、为空、不为空 |
| 数字/金额 | 等于、大于、大于等于、小于、小于等于、区间、为空 |
| 日期/时间 | 等于、早于、晚于、区间、今天、最近7天（按业务需要） |
| 字典/枚举 | 单选、多选、为空、不为空 |
| 布尔 | 是、否 |
| 关联对象 | 远程搜索、单选或多选；展示关联记录名称 |
| 状态字段 | 单选或多选 |

首期不要求一次实现全部复杂操作符。ODM 项目试点至少完成：
- 项目编号：文本包含/等于；
- 项目名称：文本包含/等于；
- 客户：关联客户选择；
- 管理状态：枚举多选；
- 全局文本搜索：覆盖当前页面明确支持的文本字段。

未得到后端支持的筛选条件不得只在前端假装生效。

## 5. 通用组件设计

建议新增以下普通前端组件，不与 MetaBiz 耦合：

建议目录：
- src/components/BizDataGrid/index.vue
- src/components/BizDataGrid/types.ts
- src/components/BizDataGrid/filterTypes.ts
- src/components/BizDataGrid/components/GridToolbar.vue
- src/components/BizDataGrid/components/GridFilterPopover.vue
- src/components/BizDataGrid/components/GridFilterChip.vue
- src/hooks/table/useGridQuery.ts

最终目录可按工程规范调整，但职责必须清晰，避免把所有逻辑堆在一个巨大 Vue 文件中。

### 5.1 BizDataGrid 职责

BizDataGrid 负责：
- 表格渲染；
- 列定义与列显示；
- 表头筛选入口；
- 筛选弹层；
- 筛选条件状态；
- Toolbar 条件标签；
- 排序状态；
- 分页状态；
- 行选择；
- 加载状态；
- 空状态；
- 刷新事件；
- 将标准查询条件交给页面查询适配器。

BizDataGrid 不负责：
- 业务 API 请求；
- ODM 业务规则；
- 新增/编辑表单；
- 业务权限判断的最终决策；
- 拼接 SQL；
- MetaBiz 元数据读取。

业务页面继续负责 API 调用、权限指令和业务动作，通过 props / emits 与 BizDataGrid 交互。

### 5.2 建议的筛选条件模型

前端统一使用结构化筛选条件，不要将多个条件拼成字符串。

建议结构：

    interface GridFilterCondition {
      id: string;
      field: string;
      fieldLabel: string;
      operator: string;
      value: unknown;
      displayValue: string;
    }

    interface GridQueryState {
      pageNum: number;
      pageSize: number;
      keyword?: string;
      filters: GridFilterCondition[];
      sort?: {
        field: string;
        order: 'asc' | 'desc';
      };
    }

要求：
- id 用于精确删除某一条筛选条件；
- field 是页面定义的字段标识，不是可直接拼接到 SQL 的字段片段；
- fieldLabel 和 displayValue 用于 Toolbar 展示；
- operator 必须属于前端字段配置允许的操作符；
- 同一字段是否允许多条件，由页面配置明确规定；
- 多个不同字段条件默认 AND 关系；
- 同一字段多选值由该字段筛选器表达，不要随意生成大量重复条件。

### 5.3 字段列配置

由页面明确提供列定义，至少包括：
- field / prop；
- title；
- width / minWidth；
- 是否可排序；
- 是否可筛选；
- filterType；
- 允许的 operators；
- 值到展示文本的转换；
- 单元格自定义渲染。

不得根据接口返回的任意字段自动生成筛选器。

## 6. 后端查询适配原则

本次不建设通用 SQL DSL，也不引入 MetaBiz。

采用“前端通用交互 + 页面级 API 参数适配”的方式：

- BizDataGrid 输出标准 filters、keyword、sort、pageNum、pageSize；
- 业务页面的 useGridQuery 或 queryAdapter 将其转换为现有业务 API 所需的 Query DTO；
- 后端仍使用当前明确的 Query DTO、Service、Mapper 查询逻辑；
- 不支持的字段不开放筛选入口；
- 如果某个业务筛选确实需要后端增加参数，应在该业务模块内单独增加明确字段和 SQL 条件。

安全要求：
- 不允许前端传入 SQL 片段、表名、列名或 ORDER BY 原文；
- 后端只接受明确白名单字段和操作符；
- 排序字段必须后端白名单校验；
- 关联对象筛选使用 ID，不以展示名称作为唯一查询键；
- 分页继续由服务端执行，禁止为了筛选而将全量数据加载到浏览器再过滤。

### 6.1 ODM 项目页首期字段映射

当前 src/views/odm/project/index.vue 的搜索字段为：

| 页面字段 | 当前查询字段 | 首期筛选方式 |
|---|---|---|
| 编号 | projectCode | 文本包含/等于 |
| 名称 | projectName | 文本包含/等于 |
| 客户 | customerId | 客户选择，提交 ID |
| 管理状态 | manageStatus | 单选/多选，需确认后端 Query DTO 是否支持多值 |
| 全局搜索 | 新增前端 keyword 概念 | 仅映射到后端明确支持的文本字段，不可假定后端已支持 |

现有 API 调用为 listOdmProject(queryParams)，页面使用 pageNum、pageSize。迁移时保持 API 契约兼容，不能因为换 Grid 就改变业务数据结构。

## 7. 表格引擎与现有依赖

当前 package.json 已有：
- vxe-table 4.23.4
- vxe-pc-ui 4.20.18

当前 main.ts 已注册 VxeUIPlugin、VxeTablePlugin，并导入对应样式。

因此：
1. 首先基于现有 VXE Table 版本完成一个最小验证页；
2. 验证表头筛选、服务端排序、固定操作列、行选择、分页、列显隐、弹层定位；
3. 通过后在 BizDataGrid 内统一封装；
4. 旧页面暂时可以继续使用 el-table，逐步迁移；
5. 不允许在单个业务页面直接散落 VXE Table 的复杂筛选状态逻辑。

如果最终因 VXE Table 某项能力不适用而保留 Element Plus Table，也必须把表头筛选、筛选条件标签、查询状态等封装在 BizDataGrid 中，业务页面不直接复制实现。

## 8. ODM 项目列表试点改造

修改位置：
- plus-ui-6.X-Vue/src/views/odm/project/index.vue
- 新增 BizDataGrid 相关组件和 hook

改造要求：

1. 删除顶部独立搜索 Form Card。
2. 保留页面标题“ODM 项目”和新增、删除等业务操作。
3. 在 Grid Toolbar 展示全局搜索、筛选标签、清除筛选、刷新、列设置。
4. 编号、名称、客户、管理状态提供表头筛选入口。
5. 多个筛选条件可以同时生效。
6. 筛选条件标签可单独删除和修改。
7. 保留多选、批量删除、行详情、编辑、删除操作。
8. 保留 v-hasPermi 权限控制，不能因为抽取组件而丢失权限限制。
9. 保留现有新增/编辑 Dialog、校验规则、客户品牌联动逻辑。
10. 保留现有分页能力，筛选条件变化后回到第一页。
11. API 仍由 listOdmProject 调用，页面适配器负责生成当前 Query DTO。
12. 列表数据、合计数、加载状态、错误提示与原功能一致。

国家列表 src/views/odm/country/index.vue 作为第二个回归页面，待项目列表试点稳定后迁移，不要求与项目页同时开发。

## 9. 排序、分页和刷新规则

### 9.1 排序

- 点击表头排序入口，按升序/降序/取消排序循环。
- 排序状态在 Grid 与 Toolbar（如需要）保持一致。
- 排序变化后 pageNum 重置为 1。
- 使用后端支持的字段名映射，不把展示列标题作为排序字段。
- 现有 useTableSortQuery 面向 ElTableInstance，不得直接复用其 tableRef 调用到 VXE Table；可以提取与表格实例无关的查询状态逻辑，或新建 useGridQuery。

### 9.2 分页

- pageNum、pageSize 与现有业务 API 一致。
- 翻页不清空筛选条件。
- 修改筛选条件后回到第一页。
- 修改 pageSize 后回到第一页。
- Toolbar 删除单个条件后保留其他条件。

### 9.3 刷新

- 刷新只重新请求当前筛选、排序和分页条件。
- 刷新不清空筛选标签。
- 刷新不重置列显隐设置。
- 新增、编辑、删除成功后刷新当前 Grid 数据。

## 10. 交互细节与异常处理

- 筛选弹层点击取消，不修改已生效条件。
- 点击确定，应用条件并请求数据。
- 多选筛选支持搜索选项。
- 关联客户选项较多时使用远程搜索或现有 option API，不一次性加载不必要的大量数据。
- 空值筛选要区分“为空”和“未设置筛选”。
- 选项被停用或历史数据中已不存在时，Toolbar 仍能展示可理解的历史值。
- 快速连续操作时取消或忽略过期请求，避免旧请求覆盖新筛选结果。
- 请求失败时保留用户筛选条件，显示错误提示，不自动清空。
- 表格 loading 不应造成整个页面闪烁。
- 固定列、横向滚动、窄屏布局必须回归测试。
- 不能让筛选弹层被表格容器 overflow 裁切。

## 11. 建议实施顺序

1. 检查现有 VXE Table 版本与全局注册状态。
2. 创建一个临时最小验证页面，验证表头筛选与自定义弹层。
3. 确定 BizDataGrid 的 props、events 和 GridFilterCondition 类型。
4. 实现 GridToolbar、GridFilterPopover、GridFilterChip。
5. 实现 useGridQuery，统一筛选、排序、分页状态。
6. 先迁移 ODM 项目列表。
7. 验证现有新增、编辑、删除、详情和权限逻辑没有退化。
8. 将国家列表作为第二个迁移样本。
9. 形成后续列表迁移规范，不要求本次一次性迁移所有旧列表。

## 12. 验收标准

| 编号 | 场景 | 预期结果 |
|---|---|---|
| G01 | 打开 ODM 项目列表 | 页面没有独立 Form 搜索卡片，Grid 为主体 |
| G02 | 点击编号表头筛选 | 显示文本筛选器，可确定/取消 |
| G03 | 筛选客户 | 可搜索客户并按 customerId 查询 |
| G04 | 筛选管理状态 | 可按状态选择并正确查询 |
| G05 | 同时筛选客户和管理状态 | 两个条件 AND 组合生效 |
| G06 | Toolbar 显示筛选条件 | 显示用户可读字段名和值 |
| G07 | 删除一个筛选标签 | 仅删除该条件，其他条件保留并重新查询 |
| G08 | 点击筛选标签主体 | 可重新编辑该筛选条件 |
| G09 | 清除全部筛选 | 清空全部条件并恢复默认列表 |
| G10 | 排序 | 升降序与后端返回结果一致 |
| G11 | 翻页 | 筛选条件和排序条件保持 |
| G12 | 修改筛选条件 | 自动回到第一页 |
| G13 | 刷新 | 保留筛选、排序、分页，重新请求 |
| G14 | 列显隐 | 正常工作，刷新后按现有策略保留配置 |
| G15 | 新增/编辑/删除 | 原业务功能、校验和数据刷新正常 |
| G16 | 权限不足 | 对应按钮不显示或不可操作，权限控制不丢失 |
| G17 | 快速连续筛选 | 不出现旧请求覆盖新结果 |
| G18 | 筛选条件无结果 | 显示正常空状态，不报错 |
| G19 | 横向滚动和固定操作列 | 筛选弹层与表格布局正常 |
| G20 | 国家列表回归 | 第二个列表可按统一组件规范迁移 |

## 13. 约束与禁止事项

- 本次不引入 MetaBiz。
- 不使用元数据自动生成列、筛选器或查询条件。
- 不建设通用 SQL DSL。
- 不改变 ODM 业务对象和后端业务模型。
- 不新增表格依赖，优先使用仓库已经安装的 VXE Table。
- 不要求一次性替换全工程所有 el-table。
- 不允许筛选只在前端本地执行并假装是服务端查询。
- 不允许前端拼接 SQL。
- 不允许丢失 v-hasPermi 权限控制。
- 不允许把新增/编辑 Dialog 一并重写。
- 不允许每个业务列表各自实现一套筛选状态和 Toolbar。

## 14. 交付要求

开发完成后提交：
1. BizDataGrid 组件结构和 API 说明；
2. VXE Table 能力验证结果及最终选型说明；
3. ODM 项目页迁移前后文件清单；
4. 筛选条件模型和页面级 Query Adapter 示例；
5. G01-G20 测试结果；
6. pnpm lint 与 pnpm build 的执行结果；
7. 明确说明哪些旧页面尚未迁移，不得宣称全工程列表已完成改造。

## 15. 参考资料

- VXE Table 项目：https://github.com/x-extends/vxe-table
- Vue 3 官方文档：https://vuejs.org/
- 当前工程依赖与注册入口：plus-ui-6.X-Vue/package.json、plus-ui-6.X-Vue/src/main.ts
