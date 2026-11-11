# Codespaces 开发与测试环境部署指南

## 当前目标

- 开发环境：GitHub Codespaces，Java 21、Node.js 22、pnpm 10.34.5。
- 源码分支：`setup/codespaces-test-deploy`。
- 测试部署：GitHub Actions 构建，后续通过 SSH 部署到阿里云 ECS。
- 数据服务：阿里云 RDS MySQL、Redis；凭证不得写入仓库。

## Codespaces 使用

1. 打开仓库 GitHub 页面，切换到 `setup/codespaces-test-deploy`。
2. 点击 Code -> Codespaces -> Create codespace on setup/codespaces-test-deploy。
3. 等待容器初始化完成。
4. 在仓库或个人 Codespaces Secrets 中配置：
   - `DB_URL`：完整 JDBC URL，例如 jdbc:mysql://<RDS内网地址>:3306/<测试库名>?useUnicode=true&characterEncoding=utf8&useSSL=true&serverTimezone=Asia/Shanghai
   - `DB_USERNAME`
   - `DB_PASSWORD`
   - `REDIS_HOST`
   - `REDIS_PORT`（通常 6379）
   - `REDIS_PASSWORD`
5. Codespaces secrets 变更后需重启 Codespace 才会注入新环境变量。

启动后端：
```bash
cd /workspaces/$(basename "$PWD")
SPRING_PROFILES_ACTIVE=dev mvn -pl ruoyi-admin -am spring-boot:run
```

启动前端：
```bash
cd plus-ui-6.X-Vue
pnpm dev --host 0.0.0.0
```

> RDS/Redis 必须允许 Codespaces 的出口访问，或采用 SSH 隧道/VPN/专用网络。不要为了方便把数据库白名单放开到全网。Codespaces 公网出口地址可能变化，不建议长期用固定 IP 白名单作为安全边界。

## CI

`.github/workflows/ci.yml` 在 setup/**、feature/** 分支推送和针对 6.X 的 PR 时运行：
- Java 21 后端测试与打包；
- Node 22 + pnpm 前端构建；
- 上传 JAR 与前端 dist 构建产物。

## ECS 测试部署的前置条件

尚未配置自动部署，避免在没有核实服务器路径和运行方式时误覆盖现有服务。确认以下事项后再增加受控的手动部署工作流：

1. ECS 公网 IP/域名及 SSH 端口。
2. SSH 登录用户及专用部署公钥授权（私钥只放 GitHub Actions Secret）。
3. 测试应用部署目录，例如 `/opt/mysys-test`。
4. systemd 服务名及启动方式；建议 `mysys-test.service`。
5. Nginx 前端根目录及站点配置。
6. ECS 到 RDS/Redis 的网络连通性与安全组/白名单。
7. ECS 上的环境文件（例如 `/etc/mysys-test.env`），至少包含 DB_URL、DB_USERNAME、DB_PASSWORD、REDIS_HOST、REDIS_PORT、REDIS_PASSWORD、JWT_SECRET_KEY。

GitHub Actions Secret 规划：
- `TEST_ECS_HOST`
- `TEST_ECS_PORT`
- `TEST_ECS_USER`
- `TEST_ECS_SSH_KEY`
- `TEST_ECS_DEPLOY_DIR`
- `TEST_ECS_WEB_ROOT)

服务器上的数据库密码等运行时凭证应保存在 ECS 的权限受限环境文件中，不应传入前端构建，也不应写入 GitHub 仓库。

## 安全检查

- 之前提交到仓库的 RDS/Redis 凭证必须在阿里云轮换；仅修改当前文件无法清除 Git 历史中的旧凭证。
- 同时检查并轮换其他曾提交的敏感凭证（JWT、对象存储、短信、邮件、OAuth/第三方登录等）。
- 不要在 Issue、PR、日志或聊天中粘贴密码、私钥、完整连接串。
- 测试环境使用独立数据库和 Redis key 前缀/实例，不能直接连生产业务库。
- 执行任何 ODM SQL 升级脚本前，先确认目标库并完成备份。
