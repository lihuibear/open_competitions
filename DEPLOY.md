# 赛集部署手册

Java 21 运行 Spring Boot API，Nginx 托管 Vue 静态文件并代理 `/api`。运行预构建的 JAR 和静态文件无需安装 Node.js。

## Docker Compose

1. 复制 `apps/api-java/.env.example` 为 `apps/api-java/.env.prod`，设置独立的 `MYSQL_ROOT_PASSWORD` 和 `JWT_SECRET`。可用 `openssl rand -hex 32` 生成随机值。已有 MySQL 数据卷请沿用实际数据库密码。
2. 设置 `WEB_PORT`（默认 80）和 `CORS_ORIGIN`（如 `https://example.com`，多个来源以逗号分隔）。生产模式下注册需要邮件验证码，新库请先配置 `SMTP_HOST`、`SMTP_PORT`、`SMTP_USER`、`SMTP_PASS` 和 `SMTP_FROM`。后台保存的邮件设置优先。
3. 在仓库根目录运行以下命令。

```bash
docker compose -f docker-compose.prod.yml --env-file apps/api-java/.env.prod up -d --build
docker compose -f docker-compose.prod.yml --env-file apps/api-java/.env.prod logs -f api
```

访问站点的 `/api/categories` 确认返回分类列表。生产环境请配置 HTTPS，只公开网站端口。

## 数据库初始化

MySQL 8.4 首次启动空数据卷时按名称顺序执行 `apps/api-java/db/` 下的 SQL，创建 15 张业务表，导入竞赛、分类、敏感词和邮箱黑名单。部分赛事日期按往届推算，上线前请核对。已有数据卷不会重新执行，升级前请备份数据库，后续表结构变更需单独执行增量 SQL。

自行安装 MySQL 时，先创建 utf8mb4 编码的空库 `saiji`，再从仓库根目录进入 MySQL 客户端执行以下语句。已有业务数据请跳过。

```sql
USE saiji;
SOURCE apps/api-java/db/01-schema.sql
SOURCE apps/api-java/db/02-seed.sql
```

## 首个管理员

新库不创建默认账号。通过网站注册并验证自己的邮箱后，在 MySQL 客户端选中 `saiji` 库，将下方邮箱改为自己的已验证邮箱。已有管理员的数据库可跳过。

```sql
UPDATE `User` SET `role` = 'ADMIN' WHERE `email` = 'your-email@example.com' AND `emailVerified` = 1;
```

确认更新了 1 行，退出后重新登录，访问 `/admin`。

## 直接部署

在构建机运行 `pnpm install --frozen-lockfile` 和 `pnpm build`。将 `apps/web/dist/` 内的文件部署到网站根目录，上传 `apps/api-java/target/saiji-api-1.0.0.jar` 到应用目录。

在应用环境中设置 `SAIJI_PROD=true`、`JWT_SECRET`、`DB_USER`、`DB_PASS` 和 `DATABASE_URL_JDBC`（如 `jdbc:mysql://127.0.0.1:3306/saiji?serverTimezone=Asia/Shanghai`）。按上文配置邮件和网站来源。使用 JDK 21 运行 `java -jar saiji-api-1.0.0.jar`，默认端口 3000。将 Nginx 的 `/api/` 代理到 `http://127.0.0.1:3000`，保留请求路径，前端路由回退到 `/index.html`。

使用已有宝塔整包时请参阅 [宝塔部署指南](deploy-bt/宝塔部署指南.md)。整包 SQL 包含历史数据和账号，仅用于整库恢复，不能与空库初始化脚本混用。
