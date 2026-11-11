# ODM LTC MCP 演示接入 V1.0（开发阶段）

## 范围
统一入口 `/mcp`，继续使用 `X-API-Key` 校验接入应用。本次先提供 11 个模拟工具：身份映射演示 1 个、LTC 只读查询演示 10 个。全部返回 mock=true，不访问真实业务数据，也不执行业务写入。

## 身份认证单独设计
钉钉流程将平台提供的当前对话员工 ID 映射到工具参数 `callerUserId`。目前 `odmDemoResolveIdentity` **仅回显模拟映射状态**，`identityVerified=false`，不换取真实 RuoYi Token、不查询用户绑定表、不赋予任何员工级权限。**这不是已完成的身份换取。** 后续必须校验钉钉可信身份来源，建立钉钉 userId 到 RuoYi userId 的真实绑定，再复用角色和数据权限。不可把工具参数中的员工 ID 当作认证结果。

## 演示工具
- `odmDemoResolveIdentity`：身份映射演示
- `odmDemoMyTodos`：我的待办
- `odmDemoTaskList`：线索任务列表
- `odmDemoTaskDetail`：线索任务详情
- `odmDemoTaskProgress`：任务阶段
- `odmDemoBom`：方案 BOM
- `odmDemoSample`：打样进度
- `odmDemoQuotation`：报价记录
- `odmDemoOrderReview`：订单评审
- `odmDemoDelivery`：完工交付
- `odmDemoPayment`：收款跟进

## 钉钉联调
部署后刷新钉钉 MCP 工具列表，配置流程变量“当前对话员工 ID”到 `callerUserId`，选择 `odmDemoMyTodos` 触发。预期返回 `mock=true`、`identityVerified=false` 和模拟待办文案。身份参数缺失时返回 `CALLER_REQUIRED`。本次未在部署环境实际执行上述验证。

## LTC 长期规划
后续能力域包括客户与商机、线索任务、方案 BOM、打样研发、报价成本、订单评审、采购物料、生产交付、仓储发货、收款管理、SOP 待办、文件与经营分析。此清单是规划而非已实现能力。业务规则继续放在 Java Service 层。

## 状态与验证
状态：**待验收**（仅演示桩，非真实身份认证完成）。
涉及文件：`ruoyi-common/ruoyi-common-mcp/src/main/java/org/dromara/common/mcp/config/OdmMcpDemoToolsConfiguration.java`、本文。
实际验证：已提交 GitHub 源码；尚未运行 Maven 编译、tools/list、tools/call 或钉钉实际联调。不得标记“已验收”。
