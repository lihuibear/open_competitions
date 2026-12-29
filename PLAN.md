# 竞赛收录平台 · 完善方案

> 一个聚合各类竞赛信息的平台：官方录入 + 用户众包提交（审核制），面向学生、家长、教师提供准确、分类清晰的竞赛信息检索服务。

---

## 1. 整体定位与角色

| 角色 | 权限 |
|------|------|
| 游客 | 浏览/搜索/筛选竞赛，查看详情与评论；不能提交、评论、纠错 |
| 注册用户 | 游客全部权限 + 提交新竞赛（经查重与审核）、评论（经智能审核）、提交纠错建议、举报 |
| 管理员 | 全部权限 + 竞赛 CRUD、三大审核队列、用户管理、分类管理、敏感词库管理、操作日志 |

登录后才能使用的功能统一在按钮层做引导（点击后弹出登录/注册），而不是隐藏入口。

---

## 2. 账号体系（含临时邮箱拦截）

### 2.1 注册要求
- 必填：手机号、邮箱、密码、昵称
- 手机号需短信验证码验证（阿里云/腾讯云 SMS）
- 邮箱需点击验证邮件激活（SMTP：Resend / 阿里云邮件推送）
- 手机号、邮箱全局唯一

### 2.2 临时邮箱拦截（三层防线）
1. **域名黑名单**：内置一次性邮箱域名列表（可直接引入开源的 `disposable-email-domains` 列表，约数千个域名），存数据库 `email_blocklist` 表，后台可增删。注册时先查黑名单。
2. **白名单加速通道**：QQ、163、126、gmail、outlook、edu 教育邮箱等主流域名直接放行，减少误伤。
3. **兜底校验**：非白名单且不在黑名单的域名，做 **MX 记录 DNS 查询**——无 MX 记录的域名基本可判定为临时域名，直接拒绝。
- 最终以"点击邮件激活链接"为准，未激活账号只能游客浏览。

### 2.3 登录与安全
- 登录方式：手机号+密码 或 邮箱+密码
- 密码用 bcrypt/argon2 哈希存储
- 登录失败 5 次锁定 10 分钟（Redis 计数）
- 会话：JWT（Access + Refresh 双 token）
- 手机号在页面展示时脱敏（138****5678），仅管理员可见完整号码

---

## 3. 竞赛数据模型与分类体系

### 3.1 核心字段
| 字段 | 说明 |
|------|------|
| 名称 / 缩写 | 如 "全国青少年信息学奥林匹克联赛" / "NOIP"，缩写用于查重与搜索 |
| 主办方 | 组织机构名 |
| 官网链接、报名链接 | 用于查重的主键之一 |
| 学段分类 | **多选**：小学 / 初中 / 高中 / 大学 / 跨学段 / 社会人员 |
| 学科分类 | **多选**：数学、物理、化学、信息学、英语、作文、科创、机器人、艺术、体育等（后台可动态增删） |
| 级别 | 国际 / 国家级 / 省级 / 市级 / 校级 |
| 报名时间 | 开始 ~ 截止 |
| 比赛时间 | 初赛 / 复赛 / 决赛各阶段时间 |
| 参赛对象 | 文本描述 |
| 赛制说明 | 富文本（Markdown） |
| 奖项设置 | 文本 |
| 费用 | 免费 / 收费（+金额） |
| 封面图 / 附件 | 对象存储 |
| 来源 | 官方录入 / 用户提交（记录提交人） |
| 状态 | 未开始报名 / 报名中 / 进行中 / 已结束（按时间自动计算 + 手动覆盖） |
| 上下架 | 已发布 / 已下架 |

### 3.2 分类体系（两级）
```
一级：学段（小学、初中、高中、大学、跨学段、社会）
二级：学科（每学段下可见范围可配置，也可全局共享）
```
- 分类后台可管理（增删改、排序、显隐）
- 前台筛选支持"学段 × 学科 × 级别 × 状态 × 时间范围"组合查询
- 另加**标签**（自由维度，如"白名单赛事"、"教育部认可"）作为补充

---

## 4. 用户提交竞赛 · 查重流程

```
用户填写（名称/缩写/链接/分类/时间...）
        │
        ▼
  ① 触发实时查重（失焦或点"检查重复"时）
        │
        ├─ 链接匹配：URL 规范化后精确比对
        │   （统一协议/大小写、去尾斜杠、去 utm 等 tracking 参数）
        │
        ├─ 名称匹配：
        │   a) 缩写/别名精确命中
        │   b) 名称编辑距离相似度 > 阈值
        │   c) 分词后 Jaccard 相似度 > 阈值（中文按 2-gram 分词即可）
        │
        ▼
  ② 展示"可能已存在"的相似竞赛列表
        │
        ├─ 用户点"就是这个比赛" → 跳到该条目，
        │   已填信息不浪费：转为对该比赛的【纠错/补充建议】提交
        │
        └─ 用户点"确认是新比赛" → 正式提交
                │
                ▼
        ③ 进入待审核队列（status = pending）
                │
                ▼
        ④ 管理员审核时系统【再跑一次查重】兜底
                │
        ┌───────┴───────┐
        ▼               ▼
      通过 → 发布     驳回 → 必填驳回理由，通知提交者
```

要点：
- 查重阈值做成后台可配置（如编辑距离 ≥ 0.85 判相似）
- URL 规范化规则集中在后端一处实现，查重与管理员录入共用
- 用户提交不直接写主表，写入 `submissions` 表，审核通过才落 `competitions`

---

## 5. 评论系统 · 无模型智能审核

### 5.1 四层审核管道（纯规则，无 AI）

**第 1 层 · 敏感词 DFA 匹配（核心）**
- 词库分 5 类：涉政、辱骂、色情、广告引流、诈骗
- 每个词有级别：`block`（直接屏蔽）/ `replace`（打码为 \*）/ `review`（进人工队列）
- 用 **DFA（确定有限自动机）** 算法做多模式匹配，万级词库毫秒级
- **变体对抗预处理**（发评论前对文本做归一化）：
  - 全角→半角、大写→小写
  - 繁体→简体（内置映射表）
  - 去除间隔符号（`微.信`、`微 信`、`微*信` → `微信`）
  - 重复字符折叠（`傻傻逼` → `傻逼`）
  - 常见谐音映射表（`微信`/`V信`/`vx`/`weixin` 统一归一）
  - 拼音首字母单独词表（如 `nm` `sl` 等高频辱骂缩写）

**第 2 层 · 正则规则**
- URL 检测：非竞赛官网白名单域名的外链 → `review` 或 `block`（防导流）
- 联系方式模式：手机号、QQ 号、微信号格式（`vx:` / `加我` + 数字）→ `review`
- 刷屏检测：单条超长重复字符、全特殊符号

**第 3 层 · 统计与行为规则**
- 频率限制：同一用户 1 分钟 ≤ 3 条、每天 ≤ 20 条（Redis 滑动窗口）
- 重复内容：10 分钟内发相同/高相似内容 → 拦截
- 新用户策略：注册未满 24h 或首条评论 → 一律先审后发
- 信誉联动：被屏蔽 ≥ 3 次的用户自动降级为"先审后发"，≥ 10 次禁言

**第 4 层 · 用户举报**
- 每条评论可举报（理由：广告/辱骂/色情/其他）
- 举报数 ≥ 3 自动隐藏（状态 `flagged`）+ 进人工队列复核
- 恶意举报（复核全部不成立）也计入举报者信誉

### 5.2 处置状态机
```
发布评论 → 机审
  ├─ 全部规则通过          → 直接展示（approved）
  ├─ 命中 replace 级词     → 打码后展示
  ├─ 命中 review 级规则    → 人工队列，通过前不展示
  └─ 命中 block 级词/频率  → 拒绝并提示用户修改
```

### 5.3 敏感词库管理（后台）
- 增删改查、按分类与级别筛选、批量导入导出（CSV）
- 词库变更记录操作日志（防止管理员误操作/滥权）
- 提供"测试框"：输入一段文字实时预览命中结果，方便调规则

---

## 6. 纠错建议流程（信息修正闭环）

```
竞赛详情页 → 点【信息有误？建议修改】
        │
        ▼
选择要修正的字段（下拉列出可改字段）
逐项填写：当前错误值 → 建议正确值 + 依据说明
（依据必填：来源链接 / 截图上传，否则不受理）
        │
        ▼
写入 corrections 表（status = pending）
        │
        ▼
管理员后台审核：diff 视图并排对比 原值 | 建议值 | 依据
        │
   ┌────┴─────┬──────────┐
   ▼          ▼          ▼
 全部采纳   部分采纳     驳回（必填理由）
   │          │          │
   └────┬─────┘          ▼
       ▼              通知提交者
 更新主表 + 写入版本历史（competition_versions）
       │                │
       ▼                ▼
   通知提交者"已采纳"   提交者可查看处理结果
```

要点：
- **版本历史表**：每次采纳纠错记录变更前快照，支持回滚（防恶意/误采纳）
- 同一字段多人重复纠错：队列里聚合提示"该字段已有 N 条待审建议"，管理员处理后其余自动标记"已被处理"
- 采纳后给提交者加信誉分（见 §8）

---

## 7. 后台管理模块

| 模块 | 内容 |
|------|------|
| 仪表盘 | 待审核数（三类）、今日新增竞赛/用户、热门竞赛 Top10、近 7 日评论量与拦截率 |
| 竞赛管理 | 列表（搜索/多条件筛选）、新增（表单+Markdown 编辑器）、编辑、上下架、删除（软删） |
| 审核中心 | 三个队列：新竞赛提交 / 纠错建议 / 评论与举报；支持批量通过/驳回 |
| 用户管理 | 搜索、详情、封禁/解封、禁言/解禁、角色调整；查看某用户的提交/评论/违规历史 |
| 分类管理 | 学段、学科、标签的增删改排序 |
| 敏感词库 | 见 §5.3 |
| 通知管理 | 站内通知发送（全员/定向） |
| 操作日志 | 所有后台写操作留痕（管理员、时间、动作、变更前后值） |

---

## 8. 用户激励与信誉（可选，建议 V4 做）

- **信誉分**：初始 60 分；提交被采纳 +5、纠错被采纳 +3、评论被屏蔽 -5、恶意举报 -10
- 信誉 ≥ 80：评论免先审（仅机审）、提交进快速通道
- 信誉 < 40：全部先审后发、禁止提交
- 积分/徽章体系可后续扩展，不建议首期做

---

## 9. 数据库设计（核心表）

```sql
users              -- id, phone(unique), email(unique), password_hash, nickname,
                   -- role(user/admin), status(normal/banned/muted),
                   -- email_verified, phone_verified, credit_score, created_at

email_blocklist    -- domain(unique), note, created_at

competitions       -- id, name, abbreviation, organizer, official_url, signup_url,
                   -- level, enroll_start, enroll_end, fee, fee_amount,
                   -- content(md), cover, source(admin/user), submitter_id,
                   -- status(published/offline), created_at, updated_at
                   -- 索引: name, official_url; 全文索引: name+abbreviation

categories         -- id, parent_id, type(stage/subject/tag), name, sort, visible

competition_category -- competition_id, category_id  (多对多)

competition_versions -- id, competition_id, field, old_value, new_value,
                     -- operator_id, source(admin/correction), correction_id, created_at

submissions        -- id, submitter_id, payload(json), duplicate_check_result(json),
                   -- status(pending/approved/rejected), reject_reason, reviewer_id, created_at

corrections        -- id, competition_id, submitter_id, field,
                   -- old_value, new_value, evidence_url, evidence_img,
                   -- status(pending/adopted/partially_adopted/rejected),
                   -- reject_reason, reviewer_id, created_at

comments           -- id, competition_id, user_id, content, filtered_content,
                   -- status(approved/pending/blocked/flagged),
                   -- block_reason(machine_rule), created_at

sensitive_words    -- id, word(unique), category, level(block/replace/review), enabled

reports            -- id, comment_id, reporter_id, reason, status, handled_by, created_at

notifications      -- id, user_id, type, title, body, related_id, is_read, created_at

audit_logs         -- id, admin_id, action, target_type, target_id,
                   -- before(json), after(json), ip, created_at
```

Redis 用途：短信/邮箱验证码（TTL）、登录失败计数、评论频率限制、热门竞赛缓存。

---

## 10. 技术选型

- 前台和后台使用 Vue 3 + TypeScript + Vite + Element Plus
- 后端使用 Java 21、Spring Boot 3.4 和 Spring Data JPA
- 数据库：MySQL 8（utf8mb4）+ Redis 7
- 搜索：初期 MySQL 全文索引即可；数据过万后切 MeiliSearch（比 ES 轻，中文友好）
- 对象存储：MinIO（自部署）或阿里云 OSS
- 生产环境用 Docker Compose 启动 Nginx、Java API 和 MySQL

---

## 11. API 概览（REST）

```
POST /api/auth/register            注册（含临时邮箱校验）
POST /api/auth/verify-email        邮箱激活
POST /api/auth/send-sms            发短信验证码（频率限制）
POST /api/auth/login               登录
POST /api/auth/refresh             刷新 token

GET  /api/competitions             列表：分页 + 学段/学科/级别/状态/关键词筛选
GET  /api/competitions/:id         详情（含评论分页）
GET  /api/categories               分类树

POST /api/submissions/check-dup    提交前查重，返回相似竞赛列表
POST /api/submissions              提交新竞赛
GET  /api/competitions/:id/comments
POST /api/competitions/:id/comments   发评论（过四层审核管道）
POST /api/comments/:id/report      举报评论
POST /api/competitions/:id/corrections 提交纠错建议

-- 以下需管理员权限 --
POST/PUT/DELETE /api/admin/competitions...
GET  /api/admin/review/submissions|corrections|comments   审核队列
PUT  /api/admin/review/:type/:id                          审核操作
CRUD /api/admin/users /api/admin/categories /api/admin/sensitive-words
GET  /api/admin/dashboard /api/admin/audit-logs
```

---

## 12. 安全与非功能需求

- **鉴权**：JWT + RBAC 中间件，管理员接口独立前缀 `/api/admin/*` 并二次校验角色
- **注入/XSS**：ORM 参数化查询；评论按纯文本存储、输出时转义；富文本入库前白名单过滤标签
- **频率限制**：注册/验证码/登录/评论/提交 全部限流（Redis 滑动窗口）
- **上传安全**：图片仅限 jpg/png/webp、≤ 2MB、随机重命名、存对象存储而非 Web 目录
- **审计**：后台所有写操作记录 before/after 快照
- **隐私合规**：手机号脱敏展示、密码不可逆存储、提供账号注销功能
- **性能目标**：列表接口 P95 < 300ms（分类筛选字段建联合索引；状态字段可用定时任务每 5 分钟批量刷新而非实时计算）

---

## 13. 开发里程碑

| 阶段 | 周期 | 交付内容 |
|------|------|----------|
| V1 · MVP | 1~2 周 | 账号体系（含临时邮箱三层拦截）、游客浏览/筛选/搜索、管理员录入竞赛、分类管理 |
| V2 | 1~2 周 | 用户提交 + 查重 + 提交审核队列、通知 |
| V3 | 1~2 周 | 评论 + 四层智能审核管道 + 敏感词库后台 + 举报 |
| V4 | 1 周 | 纠错建议 + diff 审核 + 版本历史 |
| V5 | 持续 | 信誉体系、搜索优化（MeiliSearch）、数据统计报表 |

---

## 14. 待确认的开放问题

1. 短信服务预算：无预算时可改为"仅邮箱注册 + 手机号格式校验"，后续再补短信验证（有被虚报手机号的风险）
2. 评论策略默认值：建议"机审通过即展示、疑似进人工"，若平台定位偏严肃可改"全部先审后发"
3. 是否需要竞赛"收藏/订阅报名截止提醒"功能（用户价值高，建议 V4/V5 加入）
4. 学科分类的初始清单需要你确认一份完整列表
