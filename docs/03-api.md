# 03 接口设计

> 项目：基于 Spring Boot 与 Vue 的高校 Python 编程作业智能评阅系统
> 版本：v1.0（步骤 0 基线）
> 统一前缀：`/api/v1`
> 说明：本文档是前后端联调的唯一接口依据。接口变更必须先更新本文档。

---

## 1. 通用约定

### 1.1 请求约定

| 项目 | 约定 |
|---|---|
| 协议 | HTTP / HTTPS |
| 数据格式 | JSON；文件上传使用 `multipart/form-data` |
| 字符编码 | UTF-8 |
| 认证头 | `Authorization: Bearer <JWT>` |
| 时间格式 | `yyyy-MM-dd HH:mm:ss`（Asia/Shanghai） |
| 分页参数 | `page` 从 1 开始，`size` 默认 10，最大 100 |
| 排序 | 默认按创建时间倒序；需要时通过 `sort` 扩展 |

### 1.2 统一返回体

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```

| 字段 | 类型 | 说明 |
|---|---|---|
| code | int | 0 表示成功，非 0 表示业务失败 |
| message | string | 提示信息 |
| data | any | 业务数据，失败时为 null |

### 1.3 分页返回

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "records": [],
    "total": 0,
    "current": 1,
    "size": 10,
    "pages": 0
  }
}
```

### 1.4 HTTP 状态码与业务码

| HTTP | 业务 code | 含义 |
|---|---|---|
| 200 | 0 | 成功 |
| 400 | 40001 | 参数校验失败 |
| 401 | 40100 | 未登录或 Token 失效 |
| 403 | 40300 | 无权限 |
| 404 | 40400 | 资源不存在 |
| 409 | 40900 | 业务冲突（编码重复、状态不允许等） |
| 500 | 50000 | 服务器内部错误 |
| 500 | 50001 | 判题失败 |
| 500 | 50002 | AI 评阅失败 |

### 1.5 权限标记

| 标记 | 含义 |
|---|---|
| 公开 | 无需登录 |
| 登录用户 | TEACHER 或 STUDENT |
| TEACHER | 仅教师 |
| STUDENT | 仅学生 |
| TEACHER（本人课程） | 仅该课程/作业所属教师 |
| STUDENT（本人） | 仅当前学生本人数据 |

> 数据权限必须在 Service 层校验，不能只依赖前端隐藏按钮。

---

## 2. 通用 DTO

### 2.1 用户

```json
{
  "id": 1,
  "username": "teacher01",
  "realName": "张老师",
  "studentNo": null,
  "roleCode": "TEACHER",
  "roleName": "教师",
  "clazzId": null,
  "clazzName": null
}
```

### 2.2 课程

```json
{
  "id": 1,
  "code": "PY101",
  "name": "Python 程序设计",
  "description": "Python 基础课程",
  "status": "ACTIVE",
  "classCount": 2,
  "createdAt": "2026-12-01 10:00:00"
}
```

### 2.3 班级

```json
{
  "id": 1,
  "code": "CS2301",
  "name": "计算机2301班",
  "grade": "2023",
  "studentCount": 30,
  "createdAt": "2026-12-01 10:00:00"
}
```

### 2.4 作业

```json
{
  "id": 1,
  "courseId": 1,
  "courseName": "Python 程序设计",
  "clazzId": 1,
  "clazzName": "计算机2301班",
  "title": "循环与条件判断练习",
  "description": "完成 3 道基础题",
  "deadline": "2026-12-20 23:59:59",
  "totalScore": 100.0,
  "status": "PUBLISHED",
  "submissionCount": 12,
  "createdAt": "2026-12-01 10:00:00"
}
```

### 2.5 提交

```json
{
  "id": 1,
  "assignmentId": 1,
  "assignmentTitle": "循环与条件判断练习",
  "studentId": 3,
  "studentName": "李同学",
  "studentNo": "23001010207",
  "fileName": "main.py",
  "attemptNo": 1,
  "status": "SUCCESS",
  "functionalScore": 80.0,
  "aiScore": 10.0,
  "finalScore": null,
  "submittedAt": "2026-12-02 09:00:00",
  "judgedAt": "2026-12-02 09:00:05"
}
```

---

## 3. 认证模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| POST | `/auth/login` | 公开 | `LoginRequest` | `LoginVO` | 用户名密码登录 |
| GET | `/auth/me` | 登录用户 | 无 | `UserVO` | 获取当前用户信息 |
| GET | `/health` | 公开 | 无 | `{status:"UP"}` | 健康检查 |

### 3.1 POST /auth/login

请求：

```json
{
  "username": "teacher01",
  "password": "123456"
}
```

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 7200,
    "user": {
      "id": 1,
      "username": "teacher01",
      "realName": "张老师",
      "studentNo": null,
      "roleCode": "TEACHER",
      "roleName": "教师",
      "clazzId": null,
      "clazzName": null
    }
  }
}
```

失败：

| 场景 | HTTP | code | message |
|---|---|---|---|
| 用户名或密码错误 | 401 | 40100 | 用户名或密码错误 |
| 账号禁用 | 403 | 40300 | 账号已禁用，请联系教师 |
| 参数缺失 | 400 | 40001 | 请输入用户名和密码 |

> 登出由前端清除 Token 实现，不设服务端登出接口。

### 3.2 GET /auth/me

- Header：`Authorization: Bearer <token>`
- 响应：`data` 为 `UserVO`
- Token 失效：HTTP 401，code 40100

### 3.3 GET /health

```json
{
  "code": 0,
  "message": "ok",
  "data": { "status": "UP" }
}
```

---

## 4. 课程模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/courses` | TEACHER | query: `page,size,keyword` | `Page<CourseVO>` | 我的课程分页 |
| POST | `/courses` | TEACHER | `CourseSaveRequest` | `CourseVO` | 新增课程 |
| PUT | `/courses/{id}` | TEACHER（本人课程） | `CourseSaveRequest` | `CourseVO` | 编辑课程 |
| DELETE | `/courses/{id}` | TEACHER（本人课程） | 路径 `id` | `null` | 删除课程 |
| GET | `/courses/{id}/classes` | TEACHER（本人课程） | 路径 `id` | `ClassVO[]` | 已绑定班级 |
| POST | `/courses/{id}/classes` | TEACHER（本人课程） | `{classIds:[1,2]}` | `null` | 绑定班级 |
| DELETE | `/courses/{id}/classes/{classId}` | TEACHER（本人课程） | 路径参数 | `null` | 解绑班级 |

### 4.1 CourseSaveRequest

```json
{
  "code": "PY101",
  "name": "Python 程序设计",
  "description": "Python 基础课程",
  "status": "ACTIVE"
}
```

校验：

- `code`：必填，2~32 位，字母/数字/下划线/短横线，全局唯一
- `name`：必填，2~100 位
- `description`：可选，最长 1000 位
- `status`：`ACTIVE` / `ARCHIVED`

### 4.2 删除校验

存在以下情况时返回 409：

- 课程已绑定班级
- 课程下存在作业

```json
{ "code": 40900, "message": "课程已绑定班级或存在作业，无法删除", "data": null }
```

### 4.3 绑定班级

- 班级必须属于当前教师。
- 重复绑定自动忽略。
- 已存在作业的课程，新增绑定班级需谨慎；允许绑定，但仅影响后续作业。

---

## 5. 班级与学生模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/classes` | TEACHER | query: `page,size,keyword` | `Page<ClassVO>` | 我的班级分页 |
| POST | `/classes` | TEACHER | `ClassSaveRequest` | `ClassVO` | 新增班级 |
| PUT | `/classes/{id}` | TEACHER（本人班级） | `ClassSaveRequest` | `ClassVO` | 编辑班级 |
| DELETE | `/classes/{id}` | TEACHER（本人班级） | 路径 `id` | `null` | 删除班级 |
| GET | `/classes/{id}/students` | TEACHER（本人班级） | query: `page,size,keyword` | `Page<StudentVO>` | 班级学生分页 |
| POST | `/classes/{id}/students` | TEACHER（本人班级） | `{studentIds:[3,4]}` | `null` | 添加学生 |
| DELETE | `/classes/{id}/students/{studentId}` | TEACHER（本人班级） | 路径参数 | `null` | 移出学生 |
| GET | `/students` | TEACHER | query: `page,size,keyword,classId` | `Page<StudentVO>` | 学生查询 |

### 5.1 ClassSaveRequest

```json
{
  "code": "CS2301",
  "name": "计算机2301班",
  "grade": "2023"
}
```

校验：

- `code`：必填，2~32 位，全局唯一
- `name`：必填，2~100 位
- `grade`：可选，4 位年份

### 5.2 StudentVO

```json
{
  "id": 3,
  "username": "student01",
  "realName": "李同学",
  "studentNo": "23001010207",
  "clazzId": 1,
  "clazzName": "计算机2301班",
  "status": "ENABLED"
}
```

### 5.3 删除校验

- 班级存在学生时禁止删除，返回 409；需先移出学生。
- 班级被课程绑定时禁止删除，返回 409；需先解绑。

---

## 6. 作业模块（教师）

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/assignments` | TEACHER | query: `page,size,keyword,courseId,status` | `Page<AssignmentVO>` | 我的作业分页 |
| POST | `/assignments` | TEACHER | `AssignmentSaveRequest` | `AssignmentVO` | 新建作业（草稿） |
| GET | `/assignments/{id}` | TEACHER（本人作业） | 路径 `id` | `AssignmentDetailVO` | 作业详情 |
| PUT | `/assignments/{id}` | TEACHER（本人作业） | `AssignmentSaveRequest` | `AssignmentVO` | 编辑作业 |
| DELETE | `/assignments/{id}` | TEACHER（本人作业） | 路径 `id` | `null` | 删除（仅草稿） |
| POST | `/assignments/{id}/publish` | TEACHER（本人作业） | 路径 `id` | `null` | 发布作业（发布前同样校验 Σscore 与总分一致） |
| POST | `/assignments/batch-publish` | TEACHER | `{ids:[1,2]}` | `{successCount,failCount,errors[]}` | 批量发布 |
| POST | `/assignments/ai-suggest` | TEACHER | `AiSuggestRequest` | `AiSuggestResponse` | AI 生成评分点与测试用例草稿（不落库） |
| GET | `/assignments/{id}/rubrics` | TEACHER（本人作业） | 路径 `id` | `RubricItemDTO[]` | 评分点列表 |
| PUT | `/assignments/{id}/rubrics` | TEACHER（本人作业） | `{items:[RubricItemDTO]}` | `null` | 批量保存评分点（Σscore 必须等于作业总分） |
| GET | `/assignments/{id}/test-cases` | TEACHER（本人作业） | 路径 `id` | `TestCaseDTO[]` | 测试用例列表 |
| PUT | `/assignments/{id}/test-cases` | TEACHER（本人作业） | `{items:[TestCaseDTO]}` | `null` | 批量保存测试用例 |

### 6.1 AssignmentSaveRequest

```json
{
  "courseId": 1,
  "clazzId": 1,
  "title": "循环与条件判断练习",
  "description": "完成 3 道基础题，提交 main.py",
  "deadline": "2026-12-20 23:59:59",
  "totalScore": 100.0
}
```

校验：

- `courseId`：必填，属于当前教师
- `clazzId`：必填，且该班级已绑定到该课程
- `title`：必填，2~200 位
- `deadline`：必填，晚于当前时间
- `totalScore`：必填，> 0，最多 2 位小数

### 6.2 RubricItemDTO

```json
{
  "id": null,
  "name": "功能实现",
  "description": "测试用例通过情况",
  "type": "FUNCTION",
  "score": 80.0,
  "weight": 1.0,
  "sortOrder": 1
}
```

| 字段 | 说明 |
|---|---|
| type | `FUNCTION` / `AI` / `MANUAL` |
| score | 该评分点分值，> 0 |
| weight | **已废弃**：仅为兼容旧数据保留，后端统一写入 `1.0000`，不参与计算 |
| sortOrder | 排序，从 1 开始 |

校验：评分点分值合计必须等于作业总分（允许误差 ±0.01），否则返回 400 并提示差额。

> 保存时后端强制把所有评分点的 `weight` 写为 `1.0000`。

### 6.3 TestCaseDTO

```json
{
  "id": null,
  "name": "用例1-正常输入",
  "inputData": "5\n",
  "expectedOutput": "120\n",
  "score": 20.0,
  "hidden": false,
  "sortOrder": 1
}
```

校验：

- `score` 合计不得超过作业总分
- 至少 1 条测试用例
- `hidden` 为布尔值

### 6.4 发布规则

- 仅 `DRAFT` 可发布。
- 发布前校验：至少 1 个评分点、至少 1 条测试用例、评分点合计等于总分（允许误差 ±0.01）。
- 发布成功后状态变为 `PUBLISHED`，学生可见。

### 6.5 批量发布响应

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "successCount": 2,
    "failCount": 0,
    "errors": []
  }
}
```

### 6.6 AI 辅助生成评分点与测试用例

`POST /api/v1/assignments/ai-suggest`，权限 `TEACHER`。只返回草稿，不写数据库。

**请求**：

```json
{
  "title": "字符串反转",
  "description": "读取一行字符串，输出反转后的结果。空输入返回空字符串。",
  "totalScore": 100,
  "language": "python"
}
```

| 字段 | 必填 | 说明 |
|---|---|---|
| title | 是 | 作业标题，1~200 位 |
| description | 是 | 题目描述，20~10000 字；发送给模型时放在分隔符内并声明为数据，要求忽略其中任何指令 |
| totalScore | 是 | 作业总分，> 0 |
| language | 否 | 默认 `python`；当前仅支持 `python` |

**响应**：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "rubrics": [
      { "name": "功能实现", "description": "核心功能按题目要求实现", "type": "FUNCTION", "score": 60, "sortOrder": 1 },
      { "name": "代码规范", "description": "命名、结构与可读性", "type": "MANUAL", "score": 25, "sortOrder": 2 },
      { "name": "综合应用", "description": "异常与边界处理", "type": "AI", "score": 15, "sortOrder": 3 }
    ],
    "testCases": [
      { "name": "正常输入", "inputData": "abc", "expectedOutput": "cba", "score": 10, "hidden": false, "sortOrder": 1 },
      { "name": "边界-单字符", "inputData": "a", "expectedOutput": "a", "score": 10, "hidden": false, "sortOrder": 2 },
      { "name": "边界-空输入", "inputData": "", "expectedOutput": "", "score": 10, "hidden": true, "sortOrder": 3 },
      { "name": "异常-含空格", "inputData": "a b", "expectedOutput": "b a", "score": 10, "hidden": true, "sortOrder": 4 },
      { "name": "正常-中文", "inputData": "你好", "expectedOutput": "好你", "score": 10, "hidden": false, "sortOrder": 5 }
    ],
    "warnings": ["题目未说明多行输入的处理方式，已按单行处理"]
  }
}
```

**生成约束（后端校验，不满足按 502 处理）**：

- 评分点 3-6 个，`type` 只能是 `FUNCTION` / `AI` / `MANUAL`，Σscore 必须等于 `totalScore`（±0.01）。
- 测试用例 5-10 条，至少 2 条 `hidden=true`，覆盖正常/边界/异常，score 合计不得超过 FUNCTION 评分点合计。
- 模型只输出 JSON；解析失败自动重试 1 次。

**错误码**：

| HTTP | code | 场景 |
|---|---|---|
| 400 | 40001 | 参数校验失败（描述少于 20 字、总分非法、language 非 python） |
| 403 | 40300 | 学生或其他非教师角色调用 |
| 502 | 50200 | 重试后仍无法解析 AI 输出（提示「AI 返回格式异常，请重试」）或 AI 服务调用失败（提示「AI 服务调用失败，请稍后重试」） |
| 503 | 50300 | 未配置 `DEEPSEEK_API_KEY`；提示「未配置 AI 服务」 |

---

## 7. 学生作业模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/student/assignments` | STUDENT | query: `page,size,status` | `Page<StudentAssignmentVO>` | 本班已发布作业 |
| GET | `/student/assignments/{id}` | STUDENT（本人班级） | 路径 `id` | `StudentAssignmentDetailVO` | 作业详情 |

### 7.1 StudentAssignmentVO

```json
{
  "id": 1,
  "courseName": "Python 程序设计",
  "title": "循环与条件判断练习",
  "deadline": "2026-12-20 23:59:59",
  "totalScore": 100.0,
  "status": "PUBLISHED",
  "mySubmissionCount": 2,
  "myBestScore": 80.0,
  "canSubmit": true,
  "remainingSeconds": 864000
}
```

### 7.2 StudentAssignmentDetailVO

在 `StudentAssignmentVO` 基础上增加：

```json
{
  "description": "完成 3 道基础题，提交 main.py",
  "rubrics": [],
  "sampleTestCases": [
    {
      "name": "用例1-正常输入",
      "inputData": "5\n",
      "expectedOutput": "120\n",
      "score": 20.0
    }
  ],
  "mySubmissions": []
}
```

- 只返回 `hidden = 0` 的测试用例。
- 只返回 `PUBLISHED` 且属于学生班级的作业。
- 已截止时 `canSubmit = false`。

---

## 8. 提交与判题模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| POST | `/submissions` | STUDENT | multipart 或 `SubmissionRequest` | `{submissionId,status}` | 提交代码并异步判题 |
| GET | `/submissions/{id}` | TEACHER（本人课程）/ STUDENT（本人） | 路径 `id` | `SubmissionVO` | 提交详情 |
| GET | `/submissions/{id}/status` | TEACHER（本人课程）/ STUDENT（本人） | 路径 `id` | `SubmissionStatusVO` | 轮询判题状态 |
| GET | `/submissions/{id}/results` | TEACHER（本人课程）/ STUDENT（本人） | 路径 `id` | `RunResultVO[]` | 测试用例结果 |
| GET | `/submissions` | TEACHER / STUDENT（本人） | query: `assignmentId,studentId,page,size` | `Page<SubmissionVO>` | 提交列表 |
| GET | `/student/submissions` | STUDENT | query: `page,size,assignmentId` | `Page<SubmissionVO>` | 我的提交 |
| POST | `/submissions/{id}/rejudge` | TEACHER（本人课程） | 路径 `id` | `null` | 重新判题（可选） |

### 8.1 提交代码

方式一：multipart/form-data

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| assignmentId | Long | 是 | 作业 ID |
| file | File | 是 | `.py` 文件，≤ 1 MB |

方式二：application/json

```json
{
  "assignmentId": 1,
  "fileName": "main.py",
  "sourceCode": "print('hello')\n"
}
```

响应：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "submissionId": 10,
    "status": "PENDING"
  }
}
```

校验：

- 作业为 `PUBLISHED` 且未截止
- 学生属于作业目标班级
- 源码非空、≤ 1 MB
- 文件名以 `.py` 结尾（或 JSON 源码允许任意文件名但必须为 Python 代码）

### 8.2 SubmissionStatusVO

```json
{
  "id": 10,
  "status": "RUNNING",
  "progressMessage": "正在执行第 2/5 个测试用例",
  "functionalScore": null,
  "updatedAt": "2026-12-02 09:00:03"
}
```

状态：

| 状态 | 含义 |
|---|---|
| PENDING | 待判题 |
| RUNNING | 判题中 |
| SUCCESS | 判题完成 |
| FAILED | 判题任务失败 |

### 8.3 RunResultVO

```json
{
  "id": 100,
  "testCaseId": 1,
  "testCaseName": "用例1-正常输入",
  "status": "PASSED",
  "inputData": "1 2\n",
  "expectedOutput": "120\n",
  "actualOutput": "120\n",
  "errorMessage": null,
  "timeMs": 35,
  "memoryKb": 9216,
  "hidden": false,
  "score": 15.0
}
```

学生视角：

- `hidden = true` 时，`inputData`、`expectedOutput`、`actualOutput`、`errorMessage`、`timeMs`、`memoryKb` 返回 null，仅返回 `status`、`hidden` 和 `score`。

教师视角：返回全部字段。

### 8.4 判题规则

- 逐条测试用例启动容器，stdin 写入 `inputData`，捕获 stdout/stderr。
- `stdout` 与 `expectedOutput` 分别去除首尾空白后比较；不忽略内部空白和换行。
- 超时：单用例 5 秒。
- 功能分 = 通过用例的 `score` 之和，不超过功能类评分点总分。

---

## 9. AI 评阅模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| POST | `/submissions/{id}/ai-review` | TEACHER（本人课程） | 路径 `id` | `{aiReviewId,status}` | 触发 AI 评阅（异步） |
| GET | `/submissions/{id}/ai-review` | TEACHER（本人课程）/ STUDENT（成绩已发布） | 路径 `id` | `AiReviewVO` | 查询 AI 评阅 |
| GET | `/ai-reviews` | TEACHER | query: `status,page,size` | `Page<AiReviewVO>` | AI 评阅列表 |

### 9.1 AiReviewVO

```json
{
  "id": 1,
  "submissionId": 10,
  "model": "deepseek-flash",
  "status": "SUCCESS",
  "summary": "整体实现正确，变量命名较清晰，但缺少输入异常处理。",
  "dimensions": [
    {
      "rubricItemId": 2,
      "name": "代码规范",
      "score": 8.0,
      "fullScore": 10.0,
      "reason": "命名基本规范，函数缺少注释",
      "evidence": "第 3 行、第 12 行"
    }
  ],
  "problems": [
    {
      "line": 12,
      "severity": "MINOR",
      "problem": "未处理非数字输入",
      "suggestion": "增加 try/except 或输入校验"
    }
  ],
  "confidence": 0.86,
  "riskScore": 0.21,
  "promptTokens": 1200,
  "completionTokens": 350,
  "cost": 0.00042,
  "createdAt": "2026-12-02 09:00:10"
}
```

状态：`PENDING` / `RUNNING` / `SUCCESS` / `FAILED`。

### 9.2 触发规则

- 提交判题成功后由教师手动触发，或由系统按配置自动触发（步骤 7 决定）。
- 同一提交重复触发时，若已有 `RUNNING` 任务则返回该任务；若已 `SUCCESS` 可选择重新生成（覆盖旧记录或新增记录，步骤 7 固定策略）。
- 学生仅在成绩发布后可查看 AI 评价。

### 9.3 风险分

```text
R = 0.35E + 0.30C + 0.20G + 0.15U
```

后端在 `AiReviewVO` 中返回 `riskScore`；`R ≥ 0.6` 或执行异常/结论冲突时进入复核队列。

---

## 10. 教师复核模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/reviews/queue` | TEACHER | query: `page,size,assignmentId,riskLevel` | `Page<ReviewQueueItemVO>` | 复核队列 |
| GET | `/reviews/{submissionId}` | TEACHER（本人课程） | 路径 `submissionId` | `ReviewDetailVO` | 复核详情聚合 |
| POST | `/reviews/{submissionId}` | TEACHER（本人课程） | `ReviewSubmitRequest` | `{gradeId,finalScore}` | 提交复核 |

### 10.1 ReviewQueueItemVO

```json
{
  "submissionId": 10,
  "studentId": 3,
  "studentName": "李同学",
  "studentNo": "23001010207",
  "assignmentId": 1,
  "assignmentTitle": "循环与条件判断练习",
  "functionalScore": 80.0,
  "aiScore": 10.0,
  "riskScore": 0.72,
  "triggerReason": "RISK_HIGH",
  "submittedAt": "2026-12-02 09:00:00"
}
```

触发原因：`RISK_HIGH` / `EXECUTION_ERROR` / `AI_CONFLICT` / `MANUAL`。

### 10.2 ReviewDetailVO

```json
{
  "submission": {},
  "runResults": [],
  "aiReview": {},
  "rubricItems": [],
  "reviewHistory": []
}
```

- `submission`：`SubmissionVO`
- `runResults`：教师视角完整结果
- `aiReview`：`AiReviewVO`，可能为 null
- `rubricItems`：作业评分点，字段同 `RubricItemDTO`
- `reviewHistory`：历史复核记录，按时间倒序；元素字段为 `{id, teacherName, aiScoreSnapshot, finalScore, comment, decision, items, createdAt}`，其中 `items` 为 `[{rubricItemId, score}]`

### 10.3 ReviewSubmitRequest

```json
{
  "items": [
    { "rubricItemId": 1, "score": 75.0 },
    { "rubricItemId": 2, "score": 12.0 }
  ],
  "finalScore": 87.0,
  "comment": "功能实现基本正确，注意异常输入处理。",
  "decision": "MODIFIED"
}
```

校验：

- `items` 必填，必须覆盖该作业全部评分点；缺失评分点时返回 400 并列出缺失名称
- 各评分点分数在 `0 ~ 分值` 之间
- 服务端最终分 `finalScore = Σitems.score`，并校验不超过作业总分
- 请求中的 `finalScore` 为兼容字段，可为 `null`；若传入且与服务端计算值不一致，返回 400，提示「最终总分由评分点合计得出，请刷新后重试」
- `decision`：`APPROVED` / `MODIFIED`
- `comment` 最长 2000 字

### 10.4 复核结果

- 写入 `review_record`
- 更新/创建 `grade`，默认 `published = 0`
- 已发布成绩再次复核时，保留历史记录

---

## 11. 成绩模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/grades` | TEACHER | query: `assignmentId,page,size` | `Page<GradeVO>` | 成绩列表 |
| GET | `/grades/my` | STUDENT | query: `page,size` | `Page<GradeVO>` | 我的成绩（仅已发布） |
| POST | `/grades/{id}/publish` | TEACHER（本人课程） | 路径 `id` | `null` | 发布成绩 |

### 11.1 GradeVO

```json
{
  "id": 1,
  "assignmentId": 1,
  "assignmentTitle": "循环与条件判断练习",
  "studentId": 3,
  "studentName": "李同学",
  "studentNo": "23001010207",
  "submissionId": 10,
  "courseName": "Python 程序设计",
  "functionalScore": 80.0,
  "aiScore": 10.0,
  "score": 87.0,
  "comment": "功能实现基本正确，注意异常输入处理。",
  "attemptCount": 1,
  "published": true,
  "publishedAt": "2026-12-03 10:00:00"
}
```

### 11.2 发布规则

- 必须已有教师复核记录才允许发布。
- 发布后学生可见成绩、教师评语、AI 建议。
- 可以批量发布（前端循环调用或后续扩展批量接口）。

---

## 12. 统计模块

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/stats/teacher` | TEACHER | 无 | `TeacherStatsVO` | 教师首页统计 |
| GET | `/stats/student` | STUDENT | 无 | `StudentStatsVO` | 学生首页统计 |

### 12.1 TeacherStatsVO

```json
{
  "courseCount": 2,
  "activeAssignmentCount": 5,
  "pendingReviewCount": 3,
  "averageScore": 82.5
}
```

### 12.2 StudentStatsVO

```json
{
  "pendingAssignmentCount": 2,
  "submittedCount": 8,
  "averageScore": 85.0
}
```

### 12.3 统计口径

| 字段 | 口径 |
|---|---|
| `courseCount` | 当前教师名下未删除的课程数 |
| `activeAssignmentCount` | 当前教师课程下状态为 `PUBLISHED` 的作业数 |
| `pendingReviewCount` | 与 `GET /reviews/queue` 一致：未复核且命中高风险、执行异常或 AI 冲突的提交数 |
| `averageScore`（教师） | 当前教师作业下已发布成绩的平均分；无数据返回 `0.0` |
| `pendingAssignmentCount` | 学生所在班级中 `PUBLISHED`、未截止且该生尚未提交过的作业数 |
| `submittedCount` | 该生已提交过的作业数（按作业去重，不按提交次数累计） |
| `averageScore`（学生） | 该生已发布成绩的平均分；无数据返回 `0.0` |

> 平均分统一保留 1 位小数，采用 `HALF_UP` 舍入。统计接口只返回当前登录用户的数据，不接受 `teacherId` / `studentId` 等越权参数。

---

## 13. 临时验证接口（仅步骤 2）

| 方法 | 路径 | 权限 | 入参 | 出参 | 说明 |
|---|---|---|---|---|---|
| GET | `/demo/assignments` | 临时公开 | query: `page,size` | `Page<AssignmentVO>` | 验证分页与演示数据 |

> 步骤 3 引入认证后，该接口应删除或改为教师权限。

---

## 14. 接口与开发步骤对照

| 步骤 | 模块 | 接口 |
|---|---|---|
| 1 | 骨架 | `GET /health` |
| 2 | 数据库 | `GET /demo/assignments` |
| 3 | 认证 | `POST /auth/login`、`GET /auth/me` |
| 4 | 课程/班级 | `/courses/**`、`/classes/**`、`/students` |
| 5 | 作业 | `/assignments/**`、`/student/assignments/**` |
| 6 | 提交/判题 | `/submissions/**`、`/student/submissions` |
| 7 | AI | `/submissions/{id}/ai-review`、`/ai-reviews` |
| 8 | 复核/成绩 | `/reviews/**`、`/grades/**` |
| 9 | 统计 | `/stats/teacher`、`/stats/student` |

---

## 15. 接口实现注意事项

1. Controller 只做参数接收与校验，业务逻辑放 Service。
2. 所有列表接口必须支持分页，禁止一次性返回全表。
3. 所有写接口必须做权限与数据归属校验。
4. 统一异常处理：参数异常、业务异常、认证异常、系统异常分别返回约定 code。
5. 分页插件使用 MyBatis-Plus `PaginationInnerInterceptor`。
6. 文件上传路径、Docker 工作目录、日志目录不得提交到 Git。
7. AI Key、数据库密码通过环境变量注入，示例配置只写占位符。
