# 基于 Spring Boot 与 Vue 的高校 Python 编程作业智能评阅系统

本科毕业设计项目：面向高校 Python 基础编程课程，提供课程管理、班级管理、作业发布、代码提交、Docker 隔离判题、DeepSeek 辅助评阅、教师复核与成绩反馈。

> 当前进度：**步骤 0 ~ 步骤 9 已完成**，P0 功能闭环可演示。
> 角色只有 `TEACHER`（教师）和 `STUDENT`（学生），接口统一前缀 `/api/v1`。

---

## 1. 项目信息

| 项目 | 内容 |
|---|---|
| 项目名称 | 基于 Spring Boot 与 Vue 的高校 Python 编程作业智能评阅系统 |
| 项目类型 | 本科毕业设计 |
| 远程仓库 | https://github.com/wangzijian66/code-review-system |
| 开发方式 | 前后端分离，按步骤迭代 |
| 接口前缀 | `/api/v1` |
| 统一返回 | `{ code, message, data }` |
| 分页返回 | `{ records, total, current, size }` |
| 数据库 | 13 张业务表，`utf8mb4`，逻辑删除字段 `deleted` |

---

## 2. 技术栈

| 层次 | 技术 |
|---|---|
| 后端 | JDK 17、Spring Boot 4.1.2、Maven 3.9 |
| 持久层 | MyBatis-Plus 3.5.18（mybatis-plus-spring-boot4-starter） |
| 数据库 | MySQL 8.4 LTS |
| 认证 | Spring Security + JWT + BCrypt |
| 前端 | Vue 3、Vite、Element Plus、Axios、Pinia、Vue Router（JavaScript，不使用 TypeScript） |
| 代码执行 | Python 3.13 + Docker（`python:3.13-slim`） |
| 智能评阅 | DeepSeek API（默认 `deepseek-flash`，可通过配置切换） |
| 测试 | JUnit 5、Spring Boot Test、MockMvc、Mockito |

---

## 3. 目录结构

```text
code/
├─ backend/                          # Spring Boot 后端
│  ├─ pom.xml
│  ├─ application-local.example.yml  # 本地配置示例（复制为 application-local.yml）
│  └─ src/main/java/com/wzj/pythonreview/
│     ├─ controller/                 # 登录、课程、班级、作业、提交、复核、成绩、统计
│     ├─ service/                    # 业务、判题、AI 评阅、风险分、统计
│     ├─ mapper/                     # MyBatis-Plus Mapper
│     ├─ entity/                     # 13 张表实体
│     ├─ dto/                        # 请求/响应对象
│     ├─ config/                     # Security、CORS、分页、Docker、DeepSeek
│     ├─ common/                     # Result、异常、错误码
│     └─ PythonReviewApplication.java
├─ frontend/                         # Vue 3 前端
│  ├─ package.json
│  ├─ vite.config.js
│  └─ src/
│     ├─ api/                        # Axios 接口封装
│     ├─ router/                     # 路由与角色守卫
│     ├─ stores/                     # Pinia 登录态
│     ├─ layouts/                    # 教师/学生布局
│     └─ views/                      # 登录、教师端、学生端页面
├─ sql/
│  ├─ schema.sql                     # 建库 + 13 张表
│  └─ data.sql                       # 演示数据（主要列表均 ≥ 10 条）
├─ docs/
│  ├─ 01-requirements.md ~ 05-plan.md
│  ├─ 09-demo.md                     # 5 分钟答辩演示脚本
│  ├─ postman/                       # Apifox/Postman 接口集合
│  └─ screenshots/                   # 演示截图
├─ .gitignore
└─ README.md
```

---

## 4. 环境要求

| 软件 | 版本 | 用途 |
|---|---|---|
| JDK | 17 | 后端编译与运行 |
| Maven | 3.9+ | 后端依赖与构建 |
| Node.js | 20+ / 24 LTS | 前端构建 |
| npm | 10+ | 前端依赖 |
| MySQL | 8.4 LTS | 数据存储 |
| Docker Desktop | 最新稳定版 | Python 代码沙箱判题 |
| Python | 3.13 | 判题容器内运行时 |
| Git | 2.x | 版本管理 |

> 说明：开发阶段若 Docker 不可用，可将 `judge.runner` 设为 `local` 做流程联调；正式演示和验收应使用 `docker`，保证学生代码不在宿主机直接执行。

---

## 5. 快速开始

### 5.1 初始化数据库

`schema.sql` 会自动创建 `python_review` 数据库，因此无需手工建库。

```powershell
cd C:\Users\wangzijian\Desktop\毕业设计\code

# PowerShell 不支持 < 输入重定向，交给 cmd 执行
cmd /c "mysql -u root -p --default-character-set=utf8mb4 < sql\schema.sql"
cmd /c "mysql -u root -p --default-character-set=utf8mb4 < sql\data.sql"
```

如果 MySQL 不在 3306 端口，请在命令中加 `-h 127.0.0.1 -P <端口>`，例如本机使用 3308：

```powershell
cmd /c "mysql -u root -p -h 127.0.0.1 -P 3308 --default-character-set=utf8mb4 < sql\schema.sql"
cmd /c "mysql -u root -p -h 127.0.0.1 -P 3308 --default-character-set=utf8mb4 < sql\data.sql"
```

> MySQL 客户端通常已加入 PATH；若提示找不到 `mysql`，请使用完整路径，例如 `"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"`。

验证数据量：

```sql
USE python_review;
SELECT teacher_id, COUNT(*) FROM clazz GROUP BY teacher_id;
SELECT teacher_id, COUNT(*) FROM course GROUP BY teacher_id;
SELECT student_id, COUNT(*) FROM submission GROUP BY student_id;
SELECT student_id, COUNT(*) FROM grade WHERE published = 1 GROUP BY student_id;
```

### 5.2 配置后端

复制示例配置并按本机环境修改：

```powershell
cd backend
Copy-Item application-local.example.yml application-local.yml
```

`application-local.yml` 已被 `.gitignore` 忽略，**不要提交真实数据库密码或 DeepSeek Key**。也可以使用环境变量：

| 变量 | 说明 | 默认值 |
|---|---|---|
| `DB_URL` | JDBC 连接串 | `jdbc:mysql://localhost:3306/python_review?...` |
| `DB_USERNAME` | 数据库用户名 | `root` |
| `DB_PASSWORD` | 数据库密码 | 空 |
| `JWT_SECRET` | JWT 签名密钥 | 开发用默认值，生产必须替换 |
| `JUDGE_RUNNER` | 判题运行器：`docker` / `local` | `local` |
| `DOCKER_COMMAND` | Docker 命令 | `docker` |
| `JUDGE_DOCKER_IMAGE` | 判题镜像 | `python:3.13-slim` |
| `DEEPSEEK_API_KEY` | DeepSeek API Key | 空 |
| `DEEPSEEK_MODEL` | DeepSeek 模型 | `deepseek-flash` |

### 5.3 准备 Docker 判题镜像

确保 Docker Desktop 已启动，然后执行：

```bash
docker pull python:3.13-slim
docker run --rm python:3.13-slim python --version
```

后端配置中设置：

```yaml
judge:
  runner: docker
  docker-image: python:3.13-slim
  timeout-seconds: 5
```

### 5.4 启动后端

```powershell
cd backend
mvn spring-boot:run
```

后端地址：`http://localhost:8080`
健康检查：`http://localhost:8080/api/v1/health`

### 5.5 启动前端

```powershell
cd frontend
npm install
npm run dev
```

前端地址：`http://localhost:5173`
Vite 会把 `/api` 代理到 `http://localhost:8080`（可用 `VITE_PROXY_TARGET` 覆盖）。

### 5.6 登录验证

浏览器打开 `http://localhost:5173`，使用下方演示账号登录。教师登录后进入 `/teacher/dashboard`，学生登录后进入 `/student/dashboard`。

---

## 6. 演示账号

| 角色 | 用户名 | 密码 | 说明 |
|---|---|---|---|
| 教师 | `teacher01` | `123456` | 主演示教师，拥有 10 门课程、10 个班级、13 份作业 |
| 教师 | `teacher02` | `123456` | 第二教师，用于验证数据隔离 |
| 学生 | `student01` ~ `student10` | `123456` | `student01` 有 10 次提交、10 条已发布成绩 |

演示数据覆盖：

- 每名教师 10 门课程、10 个班级、10+ 份作业；
- `student01` 提交记录 10 条、已发布成绩 10 条；
- 教师复核队列 ≥ 10 条（高风险、执行异常、AI 冲突）；
- 判题结果覆盖 `PASSED / FAILED / TIMEOUT / ERROR`；
- AI 评阅覆盖 `SUCCESS / FAILED`，复核覆盖 `APPROVED / MODIFIED`。

---

## 7. DeepSeek 配置

没有 Key 时系统仍可启动，AI 评阅会记录失败并进入教师复核队列，不影响课程、作业、提交、判题、复核与成绩主流程。

有 Key 时在 `backend/application-local.yml` 中配置：

```yaml
deepseek:
  api-key: sk-your-deepseek-key
  base-url: https://api.deepseek.com
  model: deepseek-flash
  connect-timeout-seconds: 10
  read-timeout-seconds: 60
```

或使用环境变量：

```powershell
$env:DEEPSEEK_API_KEY = "sk-your-deepseek-key"
```

AI 结果只作为教师参考，最终成绩以教师复核为准。

---

## 8. 测试与构建

### 8.1 后端测试

```powershell
cd backend
mvn test
```

当前测试覆盖：

- 功能分计算（封顶、无 FUNCTION 评分点、空分数）；
- 风险分计算（执行异常、超时、AI 冲突、证据缺失、低置信度）；
- JWT 登录与密码校验；
- 提交、判题状态与结果组装；
- 统计接口角色权限（教师/学生/匿名）。

### 8.2 后端打包

```powershell
cd backend
mvn -DskipTests package
java -jar target/python-review-0.0.1-SNAPSHOT.jar
```

### 8.3 前端构建

```powershell
cd frontend
npm run build
```

构建产物在 `frontend/dist/`，可用 `npm run preview` 本地预览。

---

## 9. 主要接口

| 模块 | 接口 |
|---|---|
| 认证 | `POST /api/v1/auth/login`、`GET /api/v1/auth/me` |
| 课程 | `GET/POST /api/v1/courses`、`PUT/DELETE /api/v1/courses/{id}` |
| 班级 | `GET/POST /api/v1/classes`、`PUT/DELETE /api/v1/classes/{id}` |
| 作业 | `GET/POST /api/v1/assignments`、`POST /api/v1/assignments/{id}/publish` |
| 学生作业 | `GET /api/v1/student/assignments`、`GET /api/v1/student/assignments/{id}` |
| 提交判题 | `POST /api/v1/submissions`、`GET /api/v1/submissions/{id}/status` |
| AI 评阅 | `POST /api/v1/submissions/{id}/ai-review`、`GET /api/v1/submissions/{id}/ai-review` |
| 教师复核 | `GET /api/v1/reviews/queue`、`POST /api/v1/reviews/{submissionId}` |
| 成绩 | `GET /api/v1/grades`、`GET /api/v1/grades/my`、`POST /api/v1/grades/{id}/publish` |
| 统计 | `GET /api/v1/stats/teacher`、`GET /api/v1/stats/student` |

完整入参、出参与权限见 [docs/03-api.md](docs/03-api.md)。接口集合见 `docs/postman/python-review.postman_collection.json`。

---

## 10. 演示与交付

- 5 分钟演示脚本：[docs/09-demo.md](docs/09-demo.md)
- 演示截图：`docs/screenshots/`
- 接口集合：`docs/postman/python-review.postman_collection.json`
- 开发计划与验收：`docs/05-plan.md`
- v1 之后变更计划（v1.1 - v1.4）：`docs/06-v1.1-change-plan.md`

演示主流程：

1. 教师登录，查看首页统计；
2. 查看课程、班级、作业列表；
3. 学生登录，查看待完成作业；
4. 学生提交代码并查看判题状态；
5. 教师查看 AI 评阅、风险分并复核；
6. 教师发布成绩；
7. 学生查看成绩与教师评语。

---

## 11. 常见问题

| 问题 | 排查方向 |
|---|---|
| 后端启动报数据库连接失败 | 检查 MySQL 是否启动、端口是否为 3306、`application-local.yml` 中账号密码是否正确 |
| 登录返回 401 | 确认已执行 `data.sql`，密码为 `123456`；注意用户名大小写 |
| 前端 404 / 接口 502 | 确认后端 8080 已启动，Vite 代理目标是否正确 |
| 判题一直 PENDING | 检查后端日志与 `judge.runner`；Docker 模式下确认 Docker Desktop 已启动且镜像已拉取 |
| Docker 判题报权限错误 | Linux 下确认当前用户可执行 `docker ps`；Windows 下确认 Docker Desktop 正在运行 |
| AI 评阅 FAILED | 未配置 `DEEPSEEK_API_KEY`、Key 失效或网络不可达；失败提交会进入教师复核队列 |
| 学生看不到作业 | 确认作业为 `PUBLISHED`、未截止，且学生班级与作业目标班级一致 |
| 成绩发布失败 | 必须先完成教师复核，再调用 `POST /grades/{id}/publish` |

---

## 12. 开发约定

```bash
# 1. 开始前拉取
git pull

# 2. 只做当前步骤（见 docs/05-plan.md）

# 3. 本地验证：后端启动 + 前端启动 + 接口验收

# 4. 提交
git add .
git commit -m "feat(step-N): 本步说明"

# 5. 推送
git push
```

- 每次只做一个步骤，不提前实现后续功能。
- 需求变更先改 `docs/`，再改代码。
- 不提交 `target/`、`node_modules/`、`.idea/`、`.env`、`application-local.yml`。
- 提交信息使用 `feat(step-N): ...` / `docs: ...` / `fix: ...` / `chore: ...`。

---

## 13. 当前状态

| 步骤 | 状态 | 产出 |
|---|---|---|
| 0 | 已完成 | Git 仓库、README、.gitignore、5 份设计文档 |
| 1 | 已完成 | Spring Boot + Vue 骨架、健康检查 |
| 2 | 已完成 | 13 张表、实体/Mapper、演示数据 |
| 3 | 已完成 | JWT 登录与角色权限 |
| 4 | 已完成 | 课程与班级管理 |
| 5 | 已完成 | 作业、评分点与测试用例 |
| 6 | 已完成 | 提交与 Docker 判题 |
| 7 | 已完成 | DeepSeek AI 评阅与风险分 |
| 8 | 已完成 | 教师复核与成绩发布 |
| 9 | 已完成 | 首页统计、测试、README、接口集合、演示脚本 |

---

## 14. 说明

- 本项目仅用于本科毕业设计学习与演示。
- 代码执行必须在隔离容器中运行，禁止在宿主机直接执行学生代码。
- AI 评阅结果仅作为教师参考，最终成绩以教师复核为准。
