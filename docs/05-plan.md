# 05 开发计划与验收标准

> 项目：基于 Spring Boot 与 Vue 的高校 Python 编程作业智能评阅系统
> 版本：v1.0（步骤 0 基线）
> 日期：2026-12-01
> 说明：本文档把开发总清单拆成可执行步骤。**每次只做一步，验收通过并提交后再进入下一步。**

---

## 1. 执行原则

1. 每开一个新对话，先阅读 `docs/` 与现有代码，不假设文件不存在。
2. 明确告诉 AI：只做当前步骤，不提前实现后续步骤。
3. 每步开始前 `git pull`，结束后 `git add` / `commit` / `push`。
4. 需求有变化时，**先改 docs，再改代码**。
5. 每步结束必须满足：后端能启动 + 前端能启动 + 本步验收通过 + 提交推送成功。
6. 提交信息统一：`feat(step-N): ...`、`docs: ...`、`fix: ...`、`chore: ...`。

---

## 2. 步骤总览

| 步骤 | 名称 | 核心产出 | 状态 |
|---|---|---|---|
| 0 | 仓库初始化与设计文档 | Git 仓库、README、5 份设计文档 | 已完成 |
| 1 | 前后端工程骨架 | Spring Boot + Vue 可启动，健康检查连通 | 已完成 |
| 2 | 数据库表结构与演示数据 | 13 张表、实体/Mapper、分页验证 | 已完成 |
| 3 | 登录认证与角色权限 | JWT + Spring Security，双端登录 | 已完成 |
| 4 | 课程与班级管理 | 课程/班级 CRUD、绑定、学生管理 | 已完成 |
| 5 | 作业、评分点与测试用例 | 作业发布、评分配置、学生可见 | 已完成 |
| 6 | 代码提交与 Docker 判题 | 提交、沙箱运行、功能分 | 已完成 |
| 7 | DeepSeek AI 辅助评阅 | 结构化评价、token 记录、风险分 | 已完成 |
| 8 | 教师复核与成绩闭环 | 复核队列、复核详情、成绩发布 | 已完成 |
| 9 | 统计、测试与交付 | 首页统计、测试、README、演示脚本 | 已完成 |
| 10 | 学生个人代码仓库 | 第 14 张表、片段 CRUD、首页同级菜单 | 待开始（v1.4） |

---

## 3. 步骤详情

### 步骤 0：仓库初始化与设计文档

**目标**：把范围和设计固定下来，作为后续所有对话的依据。

**前置**：无。

**任务**：

1. 在 `code/` 初始化 Git，绑定远程仓库 `https://github.com/wangzijian66/code-review-system`。
2. 创建 `.gitignore`、`README.md`。
3. 创建 `docs/` 下 5 份文档：
   - `01-requirements.md`：P0/P1 功能清单、角色权限矩阵
   - `02-pages.md`：页面、路由、角色可见性
   - `03-api.md`：接口清单（方法、路径、入参、出参、权限）
   - `04-er.md`：13 张表、关系、状态流转
   - `05-plan.md`：步骤 0-9 的任务分解与验收标准
4. 首次提交并推送。

**验收**：

- 5 份文档齐全，内容与开发总清单一致。
- `git remote -v` 能看到仓库地址。
- GitHub 上能看到首次提交。
- 仓库不包含 Java/Vue 业务代码。

**提交信息**：

```bash
git add .
git commit -m "docs: 初始化项目范围、页面、接口与数据库设计"
git push -u origin main
```

> **首次推送注意**：远程仓库已有 GitHub 生成的 `Initial commit`（仅含 README）。本地初始化后先执行 `git fetch origin`，再 `git reset origin/main` 对齐远程，然后 `git add .` / `commit` / `push -u origin main`，避免 non-fast-forward 被拒绝。

**不要做**：不写 Java/Vue 代码。

---

### 步骤 1：前后端工程骨架

**目标**：后端 8080、前端 5173 都能启动，前端能调通后端健康检查。

**前置**：步骤 0 已完成。

**后端任务**：

1. 创建 `backend/`：Spring Boot 4.1.2 + Maven，JDK 17。
2. 引入依赖：Web、Validation、MyBatis-Plus、MySQL Driver、Lombok。
3. 建包：`controller / service / mapper / entity / dto / config / common`。
4. 实现：
   - `Result<T>` 统一返回体
   - `ResultCode` 错误码
   - `GlobalExceptionHandler`
   - `CorsConfig`
   - `MybatisPlusConfig`（分页插件）
5. 提供 `GET /api/v1/health`，返回：

```json
{ "code": 0, "message": "ok", "data": { "status": "UP" } }
```

6. `application.yml` 配置端口 8080、数据源占位、日志。

**前端任务**：

1. 创建 `frontend/`：Vue 3 + Vite。
2. 安装 `vue-router`、`pinia`、`axios`、`element-plus`。
3. 配置 `vite.config.js`：端口 5173，`/api` 代理到 `http://localhost:8080`。
4. 建目录：`api / router / stores / layouts / views`。
5. 首页调用 `/api/v1/health` 并显示结果。

**验收**：

- IDEA 启动后端无报错。
- VSCode 终端 `npm run dev` 启动前端。
- 浏览器打开 `http://localhost:5173`，页面显示后端 `UP`。
- 浏览器 Network 中请求地址是 `/api/v1/health`，由 Vite 代理。

**提交信息**：

```bash
git add backend frontend
git commit -m "feat(step-1): 搭建 Spring Boot 与 Vue 前后端骨架"
```

**不要做**：登录、业务表、业务页面。

**兼容性备注**：若 `mybatis-plus-spring-boot4-starter:3.5.18` 无法解析或启动失败，降级到 Spring Boot 3.5.x + `mybatis-plus-spring-boot3-starter`，并在本文档记录原因，不阻塞步骤 1。

---

### 步骤 2：数据库表结构与演示数据

**目标**：13 张表建好，主要列表预置不少于 10 条数据，分页接口可用。

**前置**：步骤 1 已完成。

**数据库任务**：

1. 编写 `sql/schema.sql`：13 张表、主外键、索引、`utf8mb4`。
2. 编写 `sql/data.sql`：
   - 2 个教师、10 个学生
   - 2 门课程、2 个班级
   - 10 条以上作业
   - 10 条以上提交
   - 其余表配套演示数据
3. 密码字段先写占位，步骤 3 生成 BCrypt 后回填。

**后端任务**：

1. 创建 13 个实体类，字段与表对应。
2. 创建对应 Mapper（继承 `BaseMapper`）。
3. 配置 MyBatis-Plus 分页插件。
4. 提供临时验证接口 `GET /api/v1/demo/assignments?page=1&size=10`。

**前端任务**：

1. 做一个临时页面或组件，用 Element Plus 表格展示分页数据。
2. 验证 `records / total / current / size` 结构。

**验收**：

- `schema.sql`、`data.sql` 在 MySQL 8.4 中执行无错误。
- 每张主要业务表至少 10 条数据。
- 分页接口返回正确总数和当前页数据。
- 前端表格能翻页。

**提交信息**：

```bash
git add sql backend frontend
git commit -m "feat(step-2): 完成数据库表结构、实体与演示数据"
```

**不要做**：课程/班级正式 CRUD 页面。

---

### 步骤 3：登录认证与角色权限

**目标**：教师、学生都能登录，不同角色进入不同端。

**前置**：步骤 2 已完成。

**后端任务**：

1. 引入 Spring Security + JWT 依赖。
2. 实现：
   - `POST /api/v1/auth/login`
   - `GET /api/v1/auth/me`
   - BCrypt 密码校验
   - JWT 生成与解析
   - `UserDetailsService`
   - 角色权限 `TEACHER` / `STUDENT`
3. 统一 401/403 返回。
4. 把演示账号密码统一设为 `123456`，生成 BCrypt 后更新 `data.sql`。

**前端任务**：

1. 登录页 `/login`：用户名、密码、登录按钮。
2. Axios 请求拦截器自动带 `Authorization: Bearer <token>`。
3. 响应拦截器处理 401：清除 Token，跳登录。
4. Pinia 保存用户信息和角色。
5. 路由守卫：未登录跳 `/login`；角色不匹配跳 `/403`。
6. 教师/学生两套 Layout 和菜单。
7. 退出登录。

**验收**：

- 教师登录后进入 `/teacher/dashboard`。
- 学生登录后进入 `/student/assignments`。
- 未登录访问业务页跳登录。
- 学生调用教师接口返回 403。
- 刷新页面登录状态不丢失。

**提交信息**：

```bash
git add backend frontend sql
git commit -m "feat(step-3): 实现 JWT 登录认证与角色权限"
```

**不要做**：课程、班级业务功能。

---

### 步骤 4：课程与班级管理

**目标**：教师能建课、建班、绑定班级，学生能归属班级。

**前置**：步骤 3 已完成。

**后端接口**：

```text
GET    /api/v1/courses?page&size&keyword
POST   /api/v1/courses
PUT    /api/v1/courses/{id}
DELETE /api/v1/courses/{id}

GET    /api/v1/courses/{id}/classes
POST   /api/v1/courses/{id}/classes
DELETE /api/v1/courses/{id}/classes/{classId}

GET    /api/v1/classes?page&size&keyword
POST   /api/v1/classes
PUT    /api/v1/classes/{id}
DELETE /api/v1/classes/{id}

POST   /api/v1/classes/{id}/students
GET    /api/v1/classes/{id}/students
DELETE /api/v1/classes/{id}/students/{studentId}
GET    /api/v1/students?page&size&keyword&classId
```

**后端任务**：

1. 课程 CRUD + 分页 + 关键字搜索。
2. 班级 CRUD + 分页。
3. 课程-班级绑定/解绑。
4. 学生加入/移出班级。
5. 教师只能操作自己的课程和班级。
6. 参数校验、唯一性校验、删除前关联校验。

**前端任务**：

1. 课程管理页：表格、搜索、分页、新增/编辑弹窗、删除确认、绑定班级。
2. 班级管理页：同上。
3. 班级学生列表：查看、添加、移出。
4. 表单校验。

**验收**：

- 教师能完成“建课 → 建班 → 绑定 → 加学生”。
- 搜索、分页、编辑、删除正常。
- 教师看不到其他教师的课程。
- 学生只能看到自己班级的信息。

**提交信息**：

```bash
git add backend frontend
git commit -m "feat(step-4): 实现课程与班级管理"
```

**不要做**：作业和评分功能。

---

### 步骤 5：作业、评分点与测试用例

**目标**：教师发布一份可评阅的作业，学生能看到。

**前置**：步骤 4 已完成。

**后端接口**：

```text
GET    /api/v1/assignments?page&size&keyword&courseId&status
POST   /api/v1/assignments
GET    /api/v1/assignments/{id}
PUT    /api/v1/assignments/{id}
DELETE /api/v1/assignments/{id}
POST   /api/v1/assignments/{id}/publish
POST   /api/v1/assignments/batch-publish

GET    /api/v1/assignments/{id}/rubrics
PUT    /api/v1/assignments/{id}/rubrics
GET    /api/v1/assignments/{id}/test-cases
PUT    /api/v1/assignments/{id}/test-cases

GET    /api/v1/student/assignments?page&size&status
GET    /api/v1/student/assignments/{id}
```

**后端任务**：

1. 作业 CRUD：标题、描述、课程、班级、截止时间、总分、状态。
2. 状态：`DRAFT`、`PUBLISHED`、`CLOSED`。
3. 单个发布、批量发布。
4. 评分点批量保存：
   - 名称、说明、类型（FUNCTION/AI/MANUAL）、分值、排序（权重字段已废弃）
   - 校验评分点分值合计必须等于作业总分（±0.01），保存与发布时均校验
5. 测试用例批量保存：
   - 名称、输入、期望输出、分值、是否隐藏、排序
   - 校验功能分合计
6. 学生端只返回已发布、且属于自己班级的作业。
7. 截止时间校验。
8. （v1.1 T5）`POST /api/v1/assignments/ai-suggest`：按题目描述生成评分点与测试用例草稿，只返回不落库；评分点 3-6 个且合计等于总分，测试用例 5-10 条且至少 2 条隐藏；题目描述按数据处理防提示词注入；解析失败重试 1 次，仍失败 502，未配置 Key 503。

**前端任务**：

1. 教师作业列表：筛选、分页、发布、批量发布。
2. 作业编辑页：
   - 基本信息表单
   - 评分点可编辑表格（增删行）
   - 测试用例可编辑表格（增删行）
   - 保存与发布
3. 学生作业列表 + 详情页。
4. 截止时间倒计时/状态标签。
5. （v1.1 T5）作业编辑页「AI 辅助生成」按钮与预览弹窗：生成 → 预览（可编辑、可勾选）→ 二次确认 → 应用到表单；只填充表单，不自动保存。

**验收**：

- 教师新建作业 → 配置评分点和测试用例 → 发布。
- 对应班级学生能看到该作业。
- 未发布作业学生看不到。
- 评分点/测试用例保存后回显正确。
- 分值校验生效（评分点合计不等于总分时保存/发布失败并提示差额）。
- 复核最终分由评分点合计得出，伪造 `finalScore` 被拒绝。

**提交信息**：

```bash
git add backend frontend
git commit -m "feat(step-5): 实现作业发布、评分点与测试用例"
```

**不要做**：代码提交和判题。

---

### 步骤 6：代码提交与 Docker 判题

**目标**：学生提交 `.py` 文件，系统自动运行测试用例并给出功能得分。

**前置**：步骤 5 已完成。

**后端接口**：

```text
POST /api/v1/submissions                 # multipart 文件或 JSON 源码
GET  /api/v1/submissions/{id}
GET  /api/v1/submissions/{id}/status
GET  /api/v1/submissions/{id}/results
GET  /api/v1/submissions?assignmentId&studentId&page&size
GET  /api/v1/student/submissions?page&size&assignmentId
POST /api/v1/submissions/{id}/rejudge    # 教师重判，可选
```

**后端任务**：

1. 提交校验：作业已发布、未截止、学生属于该班级。
2. 支持上传 `.py` 文件或粘贴源码，限制大小（1 MB）。
3. 保存提交记录，计算 `attempt_no`。
4. 定义 `CodeRunner` 接口。
5. 实现 `DockerCodeRunner`：
   - 镜像 `python:3.13-slim`
   - 临时目录挂载源码
   - `--network none`
   - `--cpus 0.5`
   - `--memory 128m`
   - `--pids-limit 64`
   - 单次执行超时 5 秒
   - stdin 输入，捕获 stdout/stderr
   - 逐条测试用例运行，保存 `run_result`
   - 容器用完即删
6. 实现 `LocalRunner` 作为开发降级方案（接口不变）。
7. 异步判题：`@Async` + 线程池。
8. 功能分 = 通过的测试用例分值之和。
9. 状态：`PENDING`、`RUNNING`、`SUCCESS`、`FAILED`。

**前端任务**：

1. 学生作业详情页加入代码编辑区（textarea 或 Monaco）。
2. 提交按钮、文件上传。
3. 提交后轮询 `/status`。
4. 展示每条测试用例结果：
   - 隐藏用例只显示通过/失败。
   - 非隐藏用例显示期望输出与实际输出。
5. 我的提交列表。

**验收**：

- 正确代码全部通过。
- 错误代码部分通过，得分正确。
- 超时、运行异常、语法错误都能捕获。
- 容器执行后自动清理。
- 宿主机不受影响。
- 重复提交的 `attempt_no` 正确。

**提交信息**：

```bash
git add backend frontend
git commit -m "feat(step-6): 实现代码提交与 Docker 沙箱判题"
```

**准备**：提前执行 `docker pull python:3.13-slim`。

**不要做**：AI 评阅。

---

### 步骤 7：DeepSeek AI 辅助评阅

**目标**：对提交生成结构化分项评价，计算风险分。

**前置**：步骤 6 已完成。

**后端接口**：

```text
POST /api/v1/submissions/{id}/ai-review
GET  /api/v1/submissions/{id}/ai-review
GET  /api/v1/ai-reviews?status&page&size
```

**后端任务**：

1. 配置：
   - `deepseek.api-key` 从环境变量读取
   - `deepseek.base-url=https://api.deepseek.com`
   - `deepseek.model` 配置化，默认按开题写 `deepseek-flash`
   - 若账号不可用，改 `deepseek-chat` 并在文档记录
2. Prompt 包含：
   - 题目要求
   - 评分点
   - 学生源码
   - 测试用例结果
3. 要求模型输出 JSON：
   - `summary`
   - `dimensions[]`：评分点名、得分、满分、理由、证据
   - `problems[]`：行号、严重程度、问题、建议
   - `confidence`：0~1
4. JSON 解析与必填校验，失败重试 1 次。
5. 记录 `prompt_tokens` / `completion_tokens` 与费用。
6. 计算风险分：
   - E：执行异常为 1
   - C：AI 结论与测试结果冲突为 1
   - G：证据缺失比例
   - U：1 - confidence
   - `R = 0.35E + 0.30C + 0.20G + 0.15U`
7. 保存 `ai_review`，状态 `PENDING/RUNNING/SUCCESS/FAILED`。
8. 异步执行，不阻塞判题。

**前端任务**：

1. 教师复核详情页展示：
   - 左侧源码
   - 中间测试结果
   - 右侧 AI 分项评价、问题列表、风险分
2. 学生端在教师发布后展示改进建议。

**验收**：

- 一条提交能真实调用 DeepSeek 并保存结构化结果。
- API 失败时有失败状态，不影响判题结果。
- token 与费用有记录。
- 风险分计算正确，`R ≥ 0.6` 能标记。

**提交信息**：

```bash
git add backend frontend
git commit -m "feat(step-7): 接入 DeepSeek AI 辅助评阅与风险分"
```

**安全**：API Key 只放环境变量或本地未提交配置，不提交。

**不要做**：教师复核与成绩发布。

---

### 步骤 8：教师复核与成绩闭环

**目标**：教师确认最终成绩，学生能查看。

**前置**：步骤 7 已完成。

**后端接口**：

```text
GET  /api/v1/reviews/queue?page&size
GET  /api/v1/reviews/{submissionId}
POST /api/v1/reviews/{submissionId}
GET  /api/v1/grades?assignmentId&page&size
GET  /api/v1/grades/my?page&size
POST /api/v1/grades/{id}/publish
```

**后端任务**：

1. 复核队列：
   - `R ≥ 0.6`
   - 执行异常
   - 测试与 AI 结论冲突
2. 复核详情聚合接口：提交、源码、测试结果、AI 评阅。
3. 教师提交复核：
   - 调整各评分点分数
   - 最终总分
   - 评语
   - 决策：通过/修改
4. 保存 `review_record`。
5. 更新 `grade`，默认不发布。
6. 发布成绩后学生可见。
7. 已发布成绩再次修改需记录留痕。

**前端任务**：

1. 教师复核队列页。
2. 复核详情页：三栏布局 + 打分表单。
3. 教师成绩列表：筛选、分页、发布。
4. 学生“我的成绩”页：分数、评语、AI 建议。

**验收**：

- 从提交 → 判题 → AI → 复核 → 发布 → 学生查看，全链路走通。
- 风险分高的提交进入队列。
- 教师修改后成绩以教师为准。
- 学生只能看到已发布成绩。

**提交信息**：

```bash
git add backend frontend
git commit -m "feat(step-8): 实现教师复核与成绩发布"
```

**不要做**：统计与交付收尾。

---

### 步骤 9：统计、测试与交付

**目标**：项目可演示、可交付。

**前置**：步骤 8 已完成。

**后端接口**：

```text
GET /api/v1/stats/teacher
GET /api/v1/stats/student
```

**任务**：

1. 教师首页：课程数、作业数、待复核数、平均分。
2. 学生首页：待完成作业、已提交、平均分。
3. 单元测试：
   - 功能分计算
   - 风险分计算
   - 权限校验
4. 集成测试：
   - 登录
   - 提交
   - 判题
5. Postman/Apifox 接口集合。
6. README：
   - 环境要求
   - 建库步骤
   - 启动步骤
   - 演示账号
   - Docker 镜像准备
   - DeepSeek Key 配置
7. 演示脚本与截图。

**验收**：

- 新机器按 README 能跑起来。
- 演示数据满足每张列表 ≥ 10 条。
- 完整演示流程 5 分钟内完成。
- 所有测试通过。

**提交信息**：

```bash
git add .
git commit -m "chore: 完成统计、测试与项目交付文档"
```

---

## 4. 每步收尾检查表

每完成一步，逐项确认：

- [ ] 后端能启动，无报错
- [ ] 前端能启动，无报错
- [ ] 本步接口用 Postman/curl 验证通过
- [ ] 本步验收标准全部满足
- [ ] `git status` 没有 `target/`、`node_modules/`、`.idea/`、`.env`
- [ ] 提交信息符合 `feat(step-N): ...`
- [ ] `git push` 成功
- [ ] 如有设计变更，已同步更新 `docs/`

---

## 5. 风险与应对

| 风险 | 影响 | 应对 |
|---|---|---|
| Spring Boot 4.1.2 与 MyBatis-Plus starter 不兼容 | 步骤 1 阻塞 | 降级 Spring Boot 3.5.x + boot3 starter，记录到本文档 |
| Docker Desktop 未安装/未启动 | 步骤 6 阻塞 | 先用 `LocalRunner` 完成流程，接口不变，后续切 Docker |
| DeepSeek Key 缺失或网络受限 | 步骤 7 阻塞 | 先实现 `AiReviewService` Mock，再替换真实调用 |
| 判题与 API 耗时长 | 前端卡顿 | 异步任务 + 状态轮询 |
| 评分口径不一致 | 复核争议 | 本文档 + `01-requirements.md` 固定口径，变更先改文档 |
| 演示数据不足 | 验收不通过 | 步骤 2 按 04-er.md 第 7 节准备 ≥10 条 |

---

## 6. 当前进度记录

| 日期 | 步骤 | 说明 |
|---|---|---|
| 2026-12-01 | 步骤 0 | 创建 README、.gitignore、5 份设计文档；初始化 Git 并绑定远程仓库；首次提交并推送 |
| 2026-12-02 | 步骤 1 | 前后端工程骨架完成，健康检查连通 |
| 2026-12-02 | 步骤 2 | 13 张表、实体/Mapper 与演示数据完成 |
| 2026-12-03 | 步骤 3 | JWT + Spring Security 登录认证与双端角色权限完成 |
| 2026-12-03 | 步骤 4 | 课程与班级管理、学生绑定完成 |
| 2026-12-03 | 步骤 5 | 作业发布、评分点与测试用例完成 |
| 2026-12-03 | 步骤 6 | 代码提交与 Docker 沙箱判题完成 |
| 2026-12-03 | 步骤 7 | DeepSeek AI 辅助评阅、token 记录与风险分完成 |
| 2026-12-04 | 步骤 8 | 教师复核队列、复核详情与成绩发布完成 |
| 2026-12-04 | 步骤 9 | 完成首页统计、功能分/风险分/权限测试、演示数据补齐、README、Postman 集合和 5 分钟演示脚本 |
| 2026-12-04 | v1.1 T4 | 统一评分点合计口径：权重退出计算、评分点合计等于总分、复核总分服务端计算 |
| 2026-12-04 | v1.1 T5 | AI 辅助生成评分点与测试用例：独立接口与服务、防提示词注入、预览后手工应用 |

> 后续每完成一步，在此表追加一行，并更新“步骤总览”的状态列。

---

## 7. v1 之后：变更计划（v1.1 - v1.4）

> 基线：标签 `v1`（提交 `4f9868c`）。完整方案、根因、数据库变更、逐任务提示词见 **`docs/06-v1.1-change-plan.md`**。

### 7.1 任务与对话分配

| 顺序 | 编号 | 任务 | 所属对话 | 状态 |
|---|---|---|---|---|
| 1 | T4 | 统一评分点合计口径 | 步骤 5 对话 | 已完成 |
| 2 | T5 | AI 辅助生成评分点与测试用例 | 步骤 5 对话 | 已完成 |
| 3 | T6 | AI 评阅确定性与置信度稳定 | 步骤 7 对话 | 待开始 |
| 4 | T1 | 自动/手动评阅开关 | 步骤 7 对话 | 待开始 |
| 5 | T2 | AI 评阅列表搜索筛选、隐藏调用信息 | 步骤 7 对话 | 待开始 |
| 6 | T3 | 全量人工复核与批量复核/批量发布 | 步骤 8 对话 | 待开始 |
| 7 | S1 | 学生端课程工作台 | 步骤 9 对话 | 待开始 |
| 8 | S2 | 学生个人代码仓库（步骤 10） | 新步骤 10 对话 | 待开始 |

### 7.2 执行规则

1. **串行执行**，顺序固定为 T4 → T5 → T6 → T1 → T2 → T3 → S1 → S2。
2. 一个任务一次提交；提交后推送 `main`。
3. **不移动、不删除、不重写 `v1` 标签**；后续用 `v1.1` / `v1.2` / `v1.3` / `v1.4` 标记阶段。
4. 每完成一个任务，同步更新本文件 7.1 状态列与 `06-v1.1-change-plan.md` 第 9 章。
5. 新对话开场先 `git pull`，确认 `git describe --tags`，再按 `06` 对应章节执行。

### 7.3 阶段标签

| 阶段 | 任务 | 标签 |
|---|---|---|
| 评分配置完善 | T4、T5 | `v1.1` |
| AI 评阅完善 | T6、T1、T2 | `v1.2` |
| 复核闭环完善 | T3 | `v1.3` |
| 学生端重构 | S1、S2 | `v1.4` |
