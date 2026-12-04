# 09 答辩演示脚本（5 分钟）

> 目标：在 5 分钟内完整演示“教师建课布作业 → 学生提交 → 自动判题 → AI 评阅 → 教师复核 → 成绩发布 → 学生查看”的 P0 闭环。
>
> 演示前请确认：后端 8080、前端 5173 已启动，`sql/schema.sql` 与 `sql/data.sql` 已导入，Docker Desktop 已启动并已拉取 `python:3.13-slim`（若现场无法使用 Docker，见文末“降级演示”）。

---

## 1. 演示准备

| 检查项 | 命令 / 操作 | 期望 |
|---|---|---|
| 后端健康 | 浏览器打开 `http://localhost:8080/api/v1/health` | `{"code":0,"message":"ok","data":{"status":"UP"}}` |
| 前端可访问 | 浏览器打开 `http://localhost:5173` | 显示登录页 |
| 数据库 | `mysql -u root -p python_review` | 能查询到 10 门课程/教师、10 个班级/教师、10+ 份作业 |
| 判题镜像 | `docker images python:3.13-slim` | 镜像存在 |
| DeepSeek | `backend/application-local.yml` 已配置 `deepseek.api-key` | AI 评阅可返回结构化结果 |

演示账号：

| 角色 | 用户名 | 密码 | 用途 |
|---|---|---|---|
| 教师 | `teacher01` | `123456` | 主演示教师 |
| 教师 | `teacher02` | `123456` | 数据隔离对比 |
| 学生 | `student01` | `123456` | 提交与成绩演示 |

---

## 2. 时间分配（总计约 5 分钟）

| 时间 | 环节 | 页面 / 操作 | 讲解要点 |
|---|---|---|---|
| 0:00–0:30 | 项目介绍 | 登录页 | 课题背景、技术栈、P0 范围 |
| 0:30–1:10 | 教师首页 | `/teacher/dashboard` | 课程数、作业数、待复核数、平均分 |
| 1:10–1:50 | 课程/班级/作业 | `/teacher/courses`、`/teacher/classes`、`/teacher/assignments` | 分页、搜索、教师数据隔离 |
| 1:50–2:30 | 学生首页 | `/student/dashboard` | 待完成作业、已提交、平均分 |
| 2:30–3:20 | 学生提交 | `/student/assignments` → 作业详情 | 代码编辑、提交、判题状态轮询 |
| 3:20–4:00 | AI 评阅与风险分 | 提交详情 / 教师复核队列 | 结构化评价、风险触发原因 |
| 4:00–4:40 | 教师复核与发布 | `/teacher/reviews/:submissionId` → 成绩列表 | 评分点打分、复核记录、发布成绩 |
| 4:40–5:00 | 学生查看成绩 | `/student/grades` | 已发布成绩、教师评语、AI 建议 |

---

## 3. 逐步操作

### 3.1 教师登录（0:00–0:30）

1. 打开 `http://localhost:5173/login`。
2. 输入 `teacher01 / 123456`，点击“登录”。
3. 预期：进入 `/teacher/dashboard`，右上角显示教师姓名“张明”。

讲解：系统使用 JWT + Spring Security + BCrypt，教师与学生进入不同工作台。

截图：`docs/screenshots/login.png`

### 3.2 教师首页统计（0:30–1:10）

1. 观察 4 个统计卡片：课程数、作业数、待复核数、平均分。
2. 说明统计接口 `GET /api/v1/stats/teacher`，只返回当前登录教师的数据。

预期：课程数 10、作业数 ≥ 10、待复核数 ≥ 10、平均分保留 1 位小数。

截图：`docs/screenshots/teacher-dashboard.png`

### 3.3 课程、班级与作业（1:10–1:50）

1. 进入“课程管理”，展示 10 门课程与分页。
2. 进入“班级管理”，展示 10 个班级。
3. 进入“作业管理”，展示 10+ 份作业，按状态筛选 `PUBLISHED`。
4. 用 `teacher02` 登录（可另开无痕窗口），说明教师只能看到自己的数据。

截图：`docs/screenshots/course-list.png`、`docs/screenshots/assignment-list.png`

### 3.4 学生首页（1:50–2:30）

1. 退出教师账号，使用 `student01 / 123456` 登录。
2. 预期：进入 `/student/dashboard`。
3. 观察：待完成作业、已提交 10 条、平均分；下方显示最近 5 条作业。

截图：`docs/screenshots/student-dashboard.png`

### 3.5 学生提交代码（2:30–3:20）

1. 进入“我的作业”，选择一份已发布且未截止的作业。
2. 在代码编辑区输入示例代码，例如：

```python
a, b = map(int, input().split())
print(a + b)
```

3. 点击“提交”，观察状态从 `PENDING` → `RUNNING` → `SUCCESS`。
4. 打开“我的提交”，查看功能分、AI 分、最终分与判题结果。

截图：`docs/screenshots/student-submit.png`

> 若现场 Docker 不可用，跳过“新建提交”，直接打开演示数据中的提交记录（如提交 ID 1），说明预置了完整判题结果。

### 3.6 AI 评阅与风险分（3:20–4:00）

1. 切换回教师账号。
2. 进入“复核队列”，说明队列按风险分倒序排列。
3. 打开一条高风险记录，查看：
   - 学生源码；
   - 每个测试用例的 `PASSED / FAILED / TIMEOUT / ERROR`；
   - AI 结构化评价（summary、dimensions、problems、confidence）；
   - 风险分与触发原因（`RISK_HIGH` / `EXECUTION_ERROR` / `AI_CONFLICT`）。

截图：`docs/screenshots/review-detail.png`

### 3.7 教师复核与发布成绩（4:00–4:40）

1. 在复核详情页按评分点填写分数。
2. 填写评语，选择 `APPROVED` 或 `MODIFIED`，提交复核。
3. 进入“成绩管理”，找到该条成绩，点击“发布”。
4. 说明发布规则：必须先有教师复核记录，发布后学生才可见。

### 3.8 学生查看成绩（4:40–5:00）

1. 切换回 `student01`。
2. 进入“我的成绩”。
3. 预期：看到 10 条已发布成绩、教师评语与 AI 建议。

截图：`docs/screenshots/student-grades.png`

---

## 4. 截图清单

| 文件 | 页面 | 说明 |
|---|---|---|
| `login.png` | `/login` | 登录页 |
| `teacher-dashboard.png` | `/teacher/dashboard` | 教师统计卡片 |
| `course-list.png` | `/teacher/courses` | 课程分页列表 |
| `assignment-list.png` | `/teacher/assignments` | 作业分页列表 |
| `review-detail.png` | `/teacher/reviews/:submissionId` | 源码、判题、AI、风险分 |
| `student-dashboard.png` | `/student/dashboard` | 学生统计与最近作业 |
| `student-submit.png` | `/student/assignments/:id` | 代码提交与判题状态 |
| `student-grades.png` | `/student/grades` | 已发布成绩 |

截图要求：

- 浏览器窗口宽度建议 1440px；
- 不要截入真实 DeepSeek Key、数据库密码；
- 图片格式 PNG，单张不超过 1 MB；
- 若页面数据为空，先确认 `sql/data.sql` 已导入。

---

## 5. 降级演示（Docker 不可用）

如果答辩现场 Docker Desktop 无法启动：

1. 保留预置判题结果（`run_result` 表已覆盖 `PASSED / FAILED / TIMEOUT / ERROR`）。
2. 直接打开提交 ID 1、4、6 的详情，讲解判题与风险分逻辑。
3. 不现场新建提交，避免出现长期 `PENDING`。
4. 在讲解中说明：正式环境通过 `judge.runner=docker` + `python:3.13-slim` 隔离运行，开发环境可临时使用 `local` 联调。

---

## 6. 常见演示问题

| 现象 | 处理 |
|---|---|
| 登录后空白 | 打开浏览器控制台，确认 `/auth/me` 返回 200；检查后端是否启动 |
| 统计卡片显示 `--` | 检查 `/stats/teacher` 或 `/stats/student` 是否 401/403 |
| 复核队列为空 | 确认 `data.sql` 已重新导入；队列只显示“未复核且高风险/执行异常/AI 冲突”的提交 |
| 提交后一直 PENDING | 检查 Docker 是否运行、镜像是否拉取、后端日志是否有判题异常 |
| AI 评阅 FAILED | 检查 DeepSeek Key 与网络；失败记录仍可进入人工复核 |
| 发布成绩失败 | 先完成教师复核；成绩必须关联提交 |
