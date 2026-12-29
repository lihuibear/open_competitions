# 赛集 CompetitionHub · 竞赛收录平台

后端在 `apps/api-java`，使用 Java 21、Spring Boot 3.4、Spring Data JPA 和 MySQL 8.4。前端在 `apps/web`，使用 Vue 3、TypeScript、Vite 和 Element Plus。Node.js 和 pnpm 只用于前端开发、打包和运行仓库快捷命令。

## 本地开发

准备 JDK 21、Node.js 22、pnpm 11 和 Docker Compose。项目自带 Maven Wrapper，首次运行时需要联网下载 Maven 和依赖。

```bash
docker compose up -d --wait
pnpm install --frozen-lockfile
pnpm dev:api
```

在另一个终端运行 `pnpm dev:web`，打开 http://localhost:5173 。前端把 `/api` 转发到 http://localhost:3000/api 。只启动后端时，在 `apps/api-java` 下运行 `./mvnw spring-boot:run`（Windows 使用 `.\mvnw.cmd spring-boot:run`）。

本地 MySQL 默认监听 3307 端口。首次创建空数据卷会自动执行 [建表脚本](apps/api-java/db/01-schema.sql) 和 [初始数据脚本](apps/api-java/db/02-seed.sql)。已有数据卷不会重新导入。使用已有数据库时可设置 `DATABASE_URL_JDBC`、`DB_USER` 和 `DB_PASS`。

新库没有预设账号。先注册自己的账号，开发模式未配置 SMTP 时可从验证码接口响应的 `devCode` 取码。按 [部署手册](DEPLOY.md#首个管理员) 授予管理员权限。

## 构建和部署

- `pnpm build` 依次构建 Java 后端和 Vue 前端。
- `pnpm build:api` 单独生成 `apps/api-java/target/saiji-api-1.0.0.jar`。
- `pnpm --filter web build` 单独生成 `apps/web/dist/`。

参阅 [部署手册](DEPLOY.md)、[宝塔部署指南](deploy-bt/宝塔部署指南.md)、[产品方案](PLAN.md) 和 [交互原型](prototype/index.html)。
