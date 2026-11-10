# ODM 项目管理 V2/V3 交付说明

> 基线：`docs/odm-项目管理完善方案-V1.2.md`  
> 工程：`mysys`（`ruoyi-odm` + `plus-ui-6.X-Vue`）  
> 约束：硬编码；不 Meta；不工作流；不 V4 大分析。  
> 更新时间：2026-11-10（Asia/Shanghai）

## 0. 前置 A/B（本轮前已落地）

| 项 | 说明 |
|----|------|
| A 国家乱码 | `update_odm_project_phase2_country_fix_charset.sql` + utf8mb4 导入 |
| B SBU | 前端任务详情/表单改用数据字典 `sbu` |

## 1. 本轮完成项

### V2 余量

1. **干系人 `odm_biz_party`**
   - 后端 CRUD：`/odm/party/**`（list / add / replace collaborators / remove）
   - 线索任务详情、跟进详情 **责任/协同 Tab** 接 `OdmPartyPanel`
2. **跟进差异化表单（按 follow_type）**
   - 1 方案 → `designType`
   - 2 报价 → `finalPrice / realCost / actCost / targetGrossRate / preOrderQty`
   - 3 打样 → `sampleType`
   - 4 订单评审 → `orderPoNum / orderQty / orderDate / requestDeliveryDate / preOrderQty`
   - 列表新增弹窗 + 详情「差异字段」Tab
3. **特权提前开单**
   - 权限 `odm:follow:advance`；后端原因必填；生产/完结拒绝（矩阵）
   - 翻单方案/打样仍看 `adjust_config`
   - 前端入口：任务详情按钮 + 跟进列表「特权提前开单」

### V3

4. **全局待办** `odm/todo/index`
   - Tab：待我执行（可筛 `task_pending` / `follow_exec`）、待我验收、我发起、我协同、已逾期
   - API：`GET /odm/todo/summary`、`GET /odm/todo/list`
5. **站内消息 path**
   - `OdmNotifyServiceImpl` → `PushPayloadDTO.of(..., path)`；公网域名未配不影响站内
6. **钉钉工作通知骨架**
   - agent-id / app-key 取登录应用配置；`odm.notify.public-base-url` 空则只发文本
   - 发送日志落 `odm_notify_log`（含 dedupe）
7. **附件** `odm_biz_file` + 现有 `sys_oss`；项目/任务/跟进详情附件 Tab（`OdmFilePanel`）
8. **关键操作 `@Log`**
   - title 统一 `ODM-对象-动作`；跟进状态机/验收接口 `oper_param` 填充 `bizType/bizId/action/before/after`
9. **逾期钉钉日批**
   - `OdmOverdueNotifyJob` `@Scheduled(cron = "0 10 9 * * ?")` 每日一次
   - 排除完成/取消/暂停；按人+单据+日去重

## 2. SQL 脚本

| 脚本 | 用途 |
|------|------|
| `script/sql/update/update_odm_project_phase3_v2.sql` | party 表 + advance/confirm/stage 权限 |
| `script/sql/update/update_odm_project_phase3_v3.sql` | file / notify_log 表 + 待办/干系人/附件菜单权限 |

导入示例：

```bash
mysql --default-character-set=utf8mb4 -uroot -p ry-vue < script/sql/update/update_odm_project_phase3_v2.sql
mysql --default-character-set=utf8mb4 -uroot -p ry-vue < script/sql/update/update_odm_project_phase3_v3.sql
```

## 3. 配置

`application.yml`：

```yaml
odm:
  notify:
    public-base-url:   # Tom 提供公网域名后填写；空则钉钉无跳转
```

钉钉凭证沿用现有 `dingtalk.*` / `justauth.type.dingtalk.*`。

## 4. 编译与重启

- JDK 21；`mvn -pl ruoyi-modules/ruoyi-odm,ruoyi-admin -am package -DskipTests`
- 后端 jar 已重启：`ruoyi-admin/target/ruoyi-admin.jar`，监听 **8080**
- 前端 vite 开发服若已在跑（5777）热更新即可；新菜单需重新登录或刷新权限缓存

## 5. 建议手测清单

1. 任务详情 → 责任/协同：添加协同人、替换协同人  
2. 跟进新增：切换类型看字段组变化；保存后详情差异 Tab 一致  
3. 特权提前：无原因应拒；阶段 6/7 无可用类型；有权限按钮可见  
4. 我的待办：各 Tab 计数与列表；跳转详情 path  
5. 附件：上传 OSS 后关联 `odm_biz_file`，可删关联  
6. 跟进提交验收/通过/驳回：`sys_oper_log` title 含 `ODM-`，oper_param 含 bizType/bizId  
7. （可选）调 `IOdmNotifyService#sendOverdueDingTalkDaily` 或等 09:10 日批；未配钉钉凭证时日志为跳过

## 6. 未完成 / 已知弱项

| 项 | 说明 |
|----|------|
| 钉钉 userid 映射 | 骨架暂用系统 userId；生产需绑 `sys_social` 钉钉 userid |
| 公网跳转 | `odm.notify.public-base-url` 未配则钉钉纯文本 |
| 操作记录 Tab | V3 约定后台封装查询；本轮未做详情页「操作记录」Tab UI |
| （已补）新建跟进自动写 party | createInternal 已 upsert initiator/owner/executor/acceptor；协同人仍手动 |
| V4 分析看板 | 明确不做 |
| submitAccept 审计 | 需请求体 `{}`（前端已传）；空 body 会 400 |

## 7. 主要新增/改动路径（摘）

- 后端：`OdmBizParty*`、`OdmBizFile*`、`OdmNotify*`、`OdmTodo*`、`OdmOverdueNotifyJob`、`OdmAudit`
- 前端：`views/odm/todo`、`components/OdmPartyPanel|OdmFilePanel`、跟进/任务详情与列表
- 文档：本文件；基线仍以 V1.2 为准
