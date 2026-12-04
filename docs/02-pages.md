# 02 页面与路由设计

> 项目：基于 Spring Boot 与 Vue 的高校 Python 编程作业智能评阅系统
> 版本：v1.0（步骤 0 基线）
> 说明：本文档定义前端页面、路由、角色可见性和页面级交互。所有路由使用 `history` 模式，接口统一走 `/api/v1`。

---

## 1. 总体结构

前端采用 **Vue 3 + Vite + Element Plus + Vue Router + Pinia + Axios**，按角色划分三套布局：

| 布局 | 适用路由 | 说明 |
|---|---|---|
| `BlankLayout` | `/login`、`/403`、`/404` | 无侧边栏，仅展示内容 |
| `TeacherLayout` | `/teacher/**` | 左侧菜单 + 顶部用户信息 |
| `StudentLayout` | `/student/**` | 左侧菜单 + 顶部用户信息 |

### 1.1 目录建议

```text
frontend/src/
├─ api/            # 按模块封装的 Axios 接口
├─ router/         # 路由与守卫
├─ stores/         # Pinia：user、app
├─ layouts/        # TeacherLayout、StudentLayout、BlankLayout
├─ components/     # 通用组件
├─ views/
│  ├─ login/
│  ├─ teacher/
│  ├─ student/
│  └─ error/
├─ utils/          # request.js、auth.js、format.js
├─ App.vue
└─ main.js
```

---

## 2. 路由总表

| 路由 | 路由名 | 页面 | 角色可见性 | 说明 |
|---|---|---|---|---|
| `/login` | `Login` | 登录页 | 匿名 / 全部 | 已登录用户访问时按角色跳转首页 |
| `/teacher/dashboard` | `TeacherDashboard` | 教师首页 | TEACHER | 统计卡片与待办 |
| `/teacher/courses` | `TeacherCourses` | 课程管理 | TEACHER | 课程 CRUD、绑定班级 |
| `/teacher/classes` | `TeacherClasses` | 班级管理 | TEACHER | 班级 CRUD、学生管理 |
| `/teacher/assignments` | `TeacherAssignments` | 作业列表 | TEACHER | 筛选、发布、批量发布、编辑入口 |
| `/teacher/assignments/edit/:id?` | `TeacherAssignmentEdit` | 作业编辑 | TEACHER | 基本信息、评分点、测试用例 |
| `/teacher/reviews` | `TeacherReviews` | 复核队列 | TEACHER | 高风险与必审提交 |
| `/teacher/reviews/:submissionId` | `TeacherReviewDetail` | 复核详情 | TEACHER | 源码、测试结果、AI 评价、打分 |
| `/teacher/grades` | `TeacherGrades` | 成绩列表 | TEACHER | 按作业筛选、发布成绩 |
| `/student/dashboard` | `StudentDashboard` | 学生首页 | STUDENT | 统计卡片与最近作业 |
| `/student/assignments` | `StudentAssignments` | 作业列表 | STUDENT | 本班已发布作业 |
| `/student/assignments/:id` | `StudentAssignmentDetail` | 作业详情/提交 | STUDENT | 题目、评分点、代码编辑、提交、结果 |
| `/student/submissions` | `StudentSubmissions` | 我的提交 | STUDENT | 提交历史与判题状态 |
| `/student/grades` | `StudentGrades` | 我的成绩 | STUDENT | 已发布成绩与 AI 建议 |
| `/403` | `Forbidden` | 无权限 | 全部 | 角色不匹配或后端返回 403 |
| `/404` | `NotFound` | 页面不存在 | 全部 | 兜底路由 |
| `/` | — | 重定向 | 全部 | 未登录 → `/login`；教师 → `/teacher/dashboard`；学生 → `/student/dashboard` |

### 2.1 路由元信息

```js
meta: {
  requiresAuth: true,
  roles: ['TEACHER'],   // 或 ['STUDENT']
  title: '课程管理',
  menu: 'teacher-courses' // 用于菜单高亮，可选
}
```

### 2.2 路由守卫规则

1. 目标路由 `requiresAuth !== true`：直接放行（登录页、403、404）。
2. 无 Token：跳转 `/login?redirect=<目标地址>`。
3. 有 Token 但用户信息未加载：调用 `GET /auth/me` 恢复登录态；失败则清除 Token 并跳登录。
4. `meta.roles` 不包含当前角色：跳转 `/403`。
5. 已登录访问 `/login`：教师跳 `/teacher/dashboard`，学生跳 `/student/dashboard`。

---

## 3. 菜单结构

### 3.1 教师端菜单

| 菜单 | 路由 | 图标建议 | 说明 |
|---|---|---|---|
| 首页 | `/teacher/dashboard` | HomeFilled | 统计与待办 |
| 课程管理 | `/teacher/courses` | Reading | 课程 CRUD |
| 班级管理 | `/teacher/classes` | School | 班级与学生 |
| 作业管理 | `/teacher/assignments` | Document | 作业发布与配置 |
| 复核队列 | `/teacher/reviews` | Warning | 高风险/必审提交 |
| 成绩管理 | `/teacher/grades` | Medal | 成绩查看与发布 |

### 3.2 学生端菜单

| 菜单 | 路由 | 图标建议 | 说明 |
|---|---|---|---|
| 首页 | `/student/dashboard` | HomeFilled | 统计与待办 |
| 我的作业 | `/student/assignments` | Document | 已发布作业 |
| 我的提交 | `/student/submissions` | Upload | 提交历史与结果 |
| 我的成绩 | `/student/grades` | Medal | 已发布成绩与建议 |

### 3.3 顶部区域

- 左侧：折叠按钮 + 面包屑（模块名 / 页面名）
- 右侧：当前用户姓名 + 角色标签 + 下拉菜单（退出登录）

---

## 4. 页面详细设计

### 4.1 登录页 `/login`

**角色**：匿名、教师、学生

**页面元素**：

- 系统名称与副标题
- 用户名输入框（必填）
- 密码输入框（必填、可切换显示）
- 登录按钮（回车提交、加载态）
- 错误提示区

**交互流程**：

1. 提交 `POST /auth/login`。
2. 成功后保存 Token 与用户信息到 Pinia + localStorage。
3. 按角色跳转：教师 → `/teacher/dashboard`；学生 → `/student/dashboard`。
4. 若存在 `redirect` 参数且角色匹配，优先跳转目标地址。
5. 失败提示“用户名或密码错误”，不清空用户名。

**异常处理**：

- 401：提示账号或密码错误。
- 账号禁用：提示“账号已禁用，请联系教师”。
- 网络异常：提示“服务不可用，请稍后重试”。

---

### 4.2 教师首页 `/teacher/dashboard`

**角色**：TEACHER

**页面元素**：

- 4 个统计卡片：我的课程数、进行中作业数、待复核数、平均分
- 待复核列表（最近 5 条，点击进入复核详情）
- 最近作业列表（最近 5 条，点击进入作业编辑）
- 快捷入口：新建课程、新建作业

**接口**：

- `GET /stats/teacher`
- `GET /reviews/queue?page=1&size=5`

**状态**：

- 加载中：骨架屏或 `v-loading`
- 无数据：空状态提示
- 接口失败：卡片显示 `--`，不阻塞页面

---

### 4.3 课程管理 `/teacher/courses`

**角色**：TEACHER

**页面元素**：

| 区域 | 内容 |
|---|---|
| 顶部工具栏 | 关键字搜索、状态筛选、重置、新增课程 |
| 表格列 | 课程编码、课程名称、描述、状态、绑定班级数、创建时间、操作 |
| 操作列 | 编辑、绑定班级、删除 |
| 分页 | 页码、每页条数（10/20/50） |

**弹窗**：

- 新增/编辑课程：课程编码、课程名称、描述、状态（启用/停用）
- 绑定班级：多选班级列表，保存后调用课程-班级绑定接口
- 删除确认：提示“删除后不可恢复，且存在作业时不允许删除”

**接口**：

- `GET /courses?page&size&keyword`
- `POST /courses`
- `PUT /courses/{id}`
- `DELETE /courses/{id}`
- `GET /courses/{id}/classes`
- `POST /courses/{id}/classes`
- `DELETE /courses/{id}/classes/{classId}`

---

### 4.4 班级管理 `/teacher/classes`

**角色**：TEACHER

**页面元素**：

| 区域 | 内容 |
|---|---|
| 顶部工具栏 | 关键字搜索、新增班级 |
| 表格列 | 班级编码、班级名称、年级、学生数、创建时间、操作 |
| 操作列 | 编辑、学生管理、删除 |
| 分页 | 页码、每页条数 |

**学生管理抽屉**：

- 班级学生表格：学号、姓名、用户名、状态
- 添加学生：从本教师可管理的学生中选择（多选）
- 移出学生：二次确认
- 支持按学号/姓名搜索

**接口**：

- `GET /classes?page&size&keyword`
- `POST /classes`
- `PUT /classes/{id}`
- `DELETE /classes/{id}`
- `GET /classes/{id}/students?page&size&keyword`
- `POST /classes/{id}/students`
- `DELETE /classes/{id}/students/{studentId}`
- `GET /students?page&size&keyword&classId`

---

### 4.5 作业列表 `/teacher/assignments`

**角色**：TEACHER

**页面元素**：

| 区域 | 内容 |
|---|---|
| 筛选区 | 关键字、课程下拉、状态下拉（草稿/已发布/已关闭）、重置 |
| 工具栏 | 新建作业、批量发布（需勾选草稿） |
| 表格列 | 勾选框、作业标题、课程、班级、截止时间、总分、状态、提交数、操作 |
| 操作列 | 编辑、发布/关闭、查看复核、删除（仅草稿） |
| 分页 | 页码、每页条数 |

**交互规则**：

- 发布前二次确认。
- 批量发布仅允许选择 `DRAFT` 作业。
- 已发布作业的“删除”按钮禁用，提示“已发布作业只能关闭”。
- 状态标签：草稿（info）、已发布（success）、已关闭（warning）。

**接口**：

- `GET /assignments?page&size&keyword&courseId&status`
- `POST /assignments/{id}/publish`
- `POST /assignments/batch-publish`
- `DELETE /assignments/{id}`
- `PUT /assignments/{id}`（关闭状态）

---

### 4.6 作业编辑 `/teacher/assignments/edit/:id?`

**角色**：TEACHER

**模式**：

- `id` 不存在：新建作业
- `id` 存在：编辑作业

**页面结构**：顶部步骤条或 Tab 页：

1. **基本信息**
   - 作业标题（必填）
   - 所属课程（必填，仅本人课程）
   - 目标班级（必填，仅该课程已绑定班级）
   - 截止时间（必填，需晚于当前时间）
   - 作业总分（必填，> 0）
   - 题目描述（富文本或 textarea，必填）
   - 保存草稿 / 保存并发布

2. **评分点**
   - 可编辑表格：名称、类型（FUNCTION/AI/MANUAL）、分值、说明、排序
   - 支持增删行、上移下移
   - 实时显示分值合计与作业总分对比；不等于时显示差额并禁用保存
   - 校验：评分点分值合计必须等于作业总分（允许误差 ±0.01）；权重字段已废弃，页面不再提供权重输入

3. **测试用例**
   - 可编辑表格：名称、输入、期望输出、分值、是否隐藏、排序
   - 支持增删行
   - 实时显示功能分合计
   - 校验：功能分合计不得超过作业总分；至少 1 条用例

4. **AI 辅助生成（v1.1 T5）**
   - 页面顶部按钮「AI 辅助生成」；题目描述少于 20 字或未填写有效总分时禁用并提示原因
   - 弹窗流程：生成中 → 预览 → 二次确认 → 应用到表单
   - 预览内容：评分点表（勾选、名称、类型、分值、说明可编辑）与测试用例表（勾选、名称、输入、期望输出、分值、隐藏可编辑），并展示 AI 的假设/提示 warnings
   - 应用校验：勾选评分点合计必须等于作业总分；勾选测试用例合计不得超过 FUNCTION 评分点合计；至少勾选 1 个评分点和 1 条用例
   - 「应用到表单」二次确认后覆盖当前未保存的评分点/测试用例，只填充表单，不自动保存；直接关闭弹窗不产生任何数据变化

**底部操作**：

- 保存（保存基本信息 + 评分点 + 测试用例）
- 保存并发布
- 返回列表

**接口**：

- `POST /assignments` 或 `PUT /assignments/{id}`
- `PUT /assignments/{id}/rubrics`
- `PUT /assignments/{id}/test-cases`
- `POST /assignments/{id}/publish`
- `POST /assignments/ai-suggest`（AI 生成草稿，不落库；未配置 Key 返回 503，AI 输出格式异常返回 502）
- `GET /assignments/{id}`（编辑回显）
- `GET /assignments/{id}/rubrics`
- `GET /assignments/{id}/test-cases`

**离开保护**：

- 表单有未保存修改时，路由离开前弹出确认。

---

### 4.7 复核队列 `/teacher/reviews`

**角色**：TEACHER

**页面元素**：

| 区域 | 内容 |
|---|---|
| 筛选区 | 作业、风险等级（高/中/低）、复核状态、重置 |
| 表格列 | 提交 ID、学生、学号、作业、功能分、AI 分、风险分、触发原因、提交时间、操作 |
| 操作列 | 去复核 |
| 分页 | 页码、每页条数 |

**规则**：

- 默认只展示待复核数据。
- 风险分 ≥ 0.6 显示红色标签；执行异常/结论冲突显示“必审”。
- 支持按风险分降序排列。

**接口**：

- `GET /reviews/queue?page&size`

---

### 4.8 复核详情 `/teacher/reviews/:submissionId`

**角色**：TEACHER

**页面布局**：三栏

| 栏位 | 内容 |
|---|---|
| 左栏（35%） | 学生信息、作业信息、源码（只读、行号、语法高亮） |
| 中栏（30%） | 测试用例结果列表：状态、耗时、内存、期望/实际输出（隐藏用例仍对教师可见） |
| 右栏（35%） | AI 摘要、分项评价、问题列表、置信度、风险分、打分表单 |

**打分表单**：

- 按评分点逐项输入分数（默认带出 AI 建议分）
- 总分由评分点合计自动得出（只读）；必须填写全部评分点
- 最终评语 textarea
- 决策：通过 / 修改
- 按钮：保存复核、保存并发布成绩

**接口**：

- `GET /reviews/{submissionId}`
- `POST /reviews/{submissionId}`
- `POST /grades/{id}/publish`

---

### 4.9 教师成绩列表 `/teacher/grades`

**角色**：TEACHER

**页面元素**：

| 区域 | 内容 |
|---|---|
| 筛选区 | 作业下拉、发布状态、关键字（学号/姓名）、重置 |
| 表格列 | 学号、姓名、作业、提交次数、功能分、AI 分、最终分、发布状态、操作 |
| 操作列 | 查看详情、发布 |
| 批量操作 | 批量发布选中成绩 |
| 分页 | 页码、每页条数 |

**接口**：

- `GET /grades?assignmentId&page&size`
- `POST /grades/{id}/publish`

---

### 4.10 学生首页 `/student/dashboard`

**角色**：STUDENT

**页面元素**：

- 3 个统计卡片：待完成作业、已提交作业、平均分
- 最近作业列表（最近 5 条，点击进入作业详情）
- 快捷入口：去写作业、查看成绩

**接口**：

- `GET /stats/student`
- `GET /student/assignments?page=1&size=5`

**状态**：

- 加载中：`v-loading`
- 无数据：卡片显示 0，最近作业显示空状态
- 接口失败：卡片显示 `--`，不阻塞页面

---

### 4.11 学生作业列表 `/student/assignments`

**角色**：STUDENT

**页面元素**：

| 区域 | 内容 |
|---|---|
| 筛选区 | 状态（未提交/已提交/已截止）、关键字 |
| 列表 | 卡片或表格：作业标题、课程、截止时间、总分、状态、我的最高分 |
| 操作 | 去完成 / 查看详情 |
| 分页 | 页码、每页条数 |

**状态规则**：

- 未提交且未截止：显示“去完成”
- 已提交未截止：显示“继续提交”
- 已截止：显示“已截止”，只读
- 已发布成绩：显示分数

**接口**：

- `GET /student/assignments?page&size&status`

---

### 4.12 学生作业详情/提交 `/student/assignments/:id`

**角色**：STUDENT

**页面元素**：

| 区域 | 内容 |
|---|---|
| 顶部 | 作业标题、课程、截止时间、状态、剩余时间 |
| 题目区 | 题目描述、评分点及分值、非隐藏测试用例示例 |
| 代码区 | 文件上传（.py）+ 代码编辑器（textarea 起步，后续可换 Monaco） |
| 操作区 | 提交按钮、重置、查看历史 |
| 结果区 | 当前提交状态、功能分、各用例通过情况（隐藏用例只显示通过/失败） |

**交互流程**：

1. 选择文件或粘贴源码。
2. 点击提交，调用 `POST /submissions`。
3. 返回 `submissionId` 后开始轮询 `GET /submissions/{id}/status`（2 秒一次，最多 2 分钟）。
4. 状态为 `SUCCESS` / `FAILED` 后停止轮询，加载 `GET /submissions/{id}/results`。
5. 展示功能分、用例结果、AI 评阅状态（如已触发）。

**校验**：

- 文件必须为 `.py`，大小 ≤ 1 MB
- 源码不能为空
- 截止后提交按钮禁用

**接口**：

- `GET /student/assignments/{id}`
- `POST /submissions`
- `GET /submissions/{id}/status`
- `GET /submissions/{id}/results`
- `GET /submissions/{id}/ai-review`（成绩发布后）

---

### 4.13 我的提交 `/student/submissions`

**角色**：STUDENT

**页面元素**：

| 区域 | 内容 |
|---|---|
| 筛选区 | 作业、提交状态、重置 |
| 表格列 | 提交 ID、作业、第几次提交、状态、功能分、AI 分、提交时间、操作 |
| 操作列 | 查看详情 |
| 分页 | 页码、每页条数 |

**接口**：

- `GET /student/submissions?page&size&assignmentId`

---

### 4.14 我的成绩 `/student/grades`

**角色**：STUDENT

**页面元素**：

| 区域 | 内容 |
|---|---|
| 统计卡片 | 已发布作业数、平均分、最高分 |
| 表格列 | 作业、课程、最终成绩、功能分、AI 分、发布时间、操作 |
| 操作列 | 查看反馈 |
| 分页 | 页码、每页条数 |

**反馈抽屉/弹窗**：

- 最终成绩与教师评语
- AI 分项评价与改进建议
- 测试用例通过情况（隐藏用例只显示通过/失败）

**接口**：

- `GET /grades/my?page&size`
- `GET /submissions/{id}/results`
- `GET /submissions/{id}/ai-review`

---

### 4.15 异常页

| 页面 | 路由 | 内容 |
|---|---|---|
| 403 | `/403` | “无权访问该页面”，按钮返回角色首页 |
| 404 | `/404` | “页面不存在”，按钮返回角色首页 |

---

## 5. 通用组件与交互规范

### 5.1 通用组件

| 组件 | 用途 |
|---|---|
| `PageTable` | 统一分页表格：加载态、空状态、分页器 |
| `SearchBar` | 关键字 + 下拉筛选 + 查询/重置 |
| `StatusTag` | 作业/提交/成绩状态标签 |
| `CodeViewer` | 源码只读展示（行号、等宽字体） |
| `CodeEditor` | 学生代码编辑（textarea 起步） |
| `RiskTag` | 风险分与风险等级 |
| `ConfirmButton` | 二次确认按钮 |

### 5.2 交互规范

- 所有删除、发布、复核、成绩发布操作必须二次确认。
- 所有表单提交按钮必须有 loading 状态，防止重复提交。
- 列表加载使用 `v-loading`；空数据使用 `el-empty`。
- 接口错误统一由 Axios 响应拦截器提示；401 清除登录态并跳登录。
- 时间统一格式化为 `yyyy-MM-dd HH:mm`，后端返回标准时间字符串。
- 分数统一保留 1 位小数（如 85.0），风险分保留 3 位小数。

### 5.3 状态文案

| 枚举 | 中文 |
|---|---|
| DRAFT | 草稿 |
| PUBLISHED | 已发布 |
| CLOSED | 已关闭 |
| PENDING | 待处理 |
| RUNNING | 处理中 |
| SUCCESS | 已完成 |
| FAILED | 失败 |
| PASSED | 通过 |
| TIMEOUT | 超时 |
| ERROR | 运行错误 |

---

## 6. 响应式与浏览器要求

- 目标分辨率：1366×768 及以上；教师复核详情页建议 1440 宽以上。
- 支持 Chrome / Edge 最新两个大版本。
- 不做移动端适配（P1）。
- 表格在窄屏下允许横向滚动，不强行压缩列宽。
