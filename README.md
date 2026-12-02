# 基于 Spring Boot 与 Vue 的高校 Python 编程作业智能评阅系统

本科毕业设计项目：面向高校 Python 基础编程课程，提供课程管理、班级管理、作业发布、代码提交、Docker 自动判题、DeepSeek 辅助评阅、教师复核与成绩反馈。

> 当前进度：**步骤 0（仓库初始化与设计文档）**
> 本阶段只创建文档与仓库配置，尚未开始 Java / Vue 编码。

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

---

## 2. 技术栈

| 层次 | 技术 |
|---|---|
| 后端 | JDK 17、Spring Boot 4.1.2、Maven 3.9 |
| 持久层 | MyBatis-Plus 3.5.18（mybatis-plus-spring-boot4-starter） |
| 数据库 | MySQL 8.4 LTS |
| 认证 | Spring Security + JWT + BCrypt |
| 前端 | Vue 3、Vite、Element Plus、Axios、Pinia、Vue Router（JavaScript） |
| 代码执行 | Python 3.13 + Docker（python:3.13-slim） |
| 智能评阅 | DeepSeek API（deepseek-flash，可配置为 deepseek-chat） |
| 开发工具 | IntelliJ IDEA（后端）、Visual Studio Code（前端） |

---

## 3. 目录结构

```text
code/
├─ backend/                 # Spring Boot 后端（步骤 1 创建）
│  ├─ pom.xml
│  └─ src/main/java/com/wzj/pythonreview/
│     ├─ controller/
│     ├─ service/
│     ├─ mapper/
│     ├─ entity/
│     ├─ dto/
│     ├─ config/
│     ├─ common/
│     └─ PythonReviewApplication.java
├─ frontend/                # Vue 3 前端（步骤 1 创建）
│  ├─ package.json
│  ├─ vite.config.js
│  └─ src/
│     ├─ api/
│     ├─ router/
│     ├─ stores/
│     ├─ layouts/
│     └─ views/
├─ sql/                     # schema.sql、data.sql（步骤 2 创建）
├─ docs/                    # 设计文档
├─ .gitignore
└─ README.md
```

---

## 4. 文档导航

| 文档 | 内容 |
|---|---|
| [01-requirements.md](docs/01-requirements.md) | P0/P1 功能清单、角色权限矩阵、业务规则、评分口径 |
| [02-pages.md](docs/02-pages.md) | 页面、路由、角色可见性、页面交互 |
| [03-api.md](docs/03-api.md) | 接口清单（方法、路径、入参、出参、权限） |
| [04-er.md](docs/04-er.md) | 13 张表、关系、索引、状态流转 |
| [05-plan.md](docs/05-plan.md) | 步骤 0-9 的任务分解与验收标准 |

开发总清单（本地参考）：`C:\Users\wangzijian\Desktop\高校Python作业智能评阅系统-开发总清单.txt`

---

## 5. 功能范围

### 5.1 P0 必做

- 教师/学生登录与角色权限
- 课程管理、班级管理
- 作业发布、评分点、测试用例
- 学生提交 Python 代码
- Docker 隔离运行与自动判题
- DeepSeek AI 辅助评阅
- 风险分与教师复核
- 成绩查看与发布
- 分页与演示数据

### 5.2 P1 暂不做

- 管理员端
- 学生批量导入
- 成绩导出 Excel
- 代码查重
- 消息通知
- 多轮 AI 对话

详细规则见 [01-requirements.md](docs/01-requirements.md)。

---

## 6. 环境要求

| 软件 | 版本 | 用途 |
|---|---|---|
| JDK | 17 | 后端运行 |
| Maven | 3.9+ | 后端构建 |
| Node.js | 24 LTS | 前端构建 |
| MySQL | 8.4 LTS | 数据存储 |
| Docker Desktop | 最新稳定版 | 代码沙箱判题 |
| Python | 3.13 | 判题容器运行时（镜像内） |
| Git | 2.x | 版本管理 |

---

## 7. 快速开始

> 以下命令在步骤 1 / 步骤 2 完成后才可执行，当前仅作规划。

### 7.1 初始化数据库

```sql
CREATE DATABASE python_review
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

```bash
mysql -u root -p python_review < sql/schema.sql
mysql -u root -p python_review < sql/data.sql
```

### 7.2 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端地址：`http://localhost:8080`
健康检查：`http://localhost:8080/api/v1/health`

### 7.3 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端地址：`http://localhost:5173`

### 7.4 环境变量

```bash
# DeepSeek（步骤 7 使用）
DEEPSEEK_API_KEY=your-api-key

# 数据库（本地开发可用 application-local.yml，不提交）
DB_URL=jdbc:mysql://localhost:3306/python_review?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
DB_USERNAME=root
DB_PASSWORD=your-password
```

### 7.5 Docker 镜像

```bash
docker pull python:3.13-slim
```

---

## 8. 演示账号

| 角色 | 用户名 | 密码 | 说明 |
|---|---|---|---|
| 教师 | teacher01 | 123456 | 主演示教师 |
| 教师 | teacher02 | 123456 | 第二教师，用于数据隔离验证 |
| 学生 | student01 ~ student10 | 123456 | 演示学生 |

> 账号数据将在步骤 2 写入 `sql/data.sql`，步骤 3 生成 BCrypt 密码后回填。

---

## 9. 开发流程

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

约定：

- 每次只做一个步骤，不提前实现后续功能。
- 需求变更先改 `docs/`，再改代码。
- 不提交 `target/`、`node_modules/`、`.idea/`、`.env`。
- 提交信息使用 `feat(step-N): ...` / `docs: ...` / `fix: ...` / `chore: ...`。

---

## 10. 当前状态

| 步骤 | 状态 | 产出 |
|---|---|---|
| 0 | 进行中 | Git 仓库、README、.gitignore、5 份设计文档 |
| 1 | 未开始 | Spring Boot + Vue 骨架 |
| 2 | 未开始 | 数据库与演示数据 |
| 3 | 未开始 | 登录与权限 |
| 4 | 未开始 | 课程与班级 |
| 5 | 未开始 | 作业与评分配置 |
| 6 | 未开始 | 提交与判题 |
| 7 | 未开始 | AI 评阅 |
| 8 | 未开始 | 复核与成绩 |
| 9 | 未开始 | 统计、测试与交付 |

---

## 11. 说明

- 本项目仅用于本科毕业设计学习与演示。
- 代码执行必须在隔离容器中运行，禁止在宿主机直接执行学生代码。
- AI 评阅结果仅作为教师参考，最终成绩以教师复核为准。
