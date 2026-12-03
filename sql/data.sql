-- ============================================================
-- 高校 Python 编程作业智能评阅系统
-- 演示数据（MySQL 8.4，utf8mb4）
-- 执行方式：mysql -u root -p python_review < sql/data.sql
-- 说明：演示账号密码均为 123456（BCrypt 存储）。
-- ============================================================

USE python_review;
SET NAMES utf8mb4;

-- 1. 角色
INSERT INTO sys_role (id, code, name) VALUES
(1, 'TEACHER', '教师'),
(2, 'STUDENT', '学生');

-- 2. 教师（学生稍后插入，以满足班级外键顺序）
INSERT INTO sys_user
(id, username, password_hash, real_name, student_no, role_id, clazz_id, status) VALUES
(1, 'teacher01', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '张明', NULL, 1, NULL, 'ENABLED'),
(2, 'teacher02', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '李伟', NULL, 1, NULL, 'ENABLED');

-- 3. 班级
INSERT INTO clazz (id, code, name, grade, teacher_id) VALUES
(1, 'CS2301', '计算机2301班', '2023', 1),
(2, 'CS2302', '计算机2302班', '2023', 2);

-- 4. 学生（student01 ~ student10）
INSERT INTO sys_user
(id, username, password_hash, real_name, student_no, role_id, clazz_id, status) VALUES
(3,  'student01', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '王小明', '23001010201', 2, 1, 'ENABLED'),
(4,  'student02', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '李静',   '23001010202', 2, 1, 'ENABLED'),
(5,  'student03', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '赵磊',   '23001010203', 2, 1, 'ENABLED'),
(6,  'student04', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '陈晨',   '23001010204', 2, 1, 'ENABLED'),
(7,  'student05', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '刘洋',   '23001010205', 2, 1, 'ENABLED'),
(8,  'student06', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '孙悦',   '23001020201', 2, 2, 'ENABLED'),
(9,  'student07', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '周航',   '23001020202', 2, 2, 'ENABLED'),
(10, 'student08', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '吴敏',   '23001020203', 2, 2, 'ENABLED'),
(11, 'student09', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '郑凯',   '23001020204', 2, 2, 'ENABLED'),
(12, 'student10', '$2a$10$TcXU5FkGPXWkWjaeGSFhL.2zkL.jipAggo4eDSQg3Co.KnT/N202y', '冯雪',   '23001020205', 2, 2, 'ENABLED');

-- 5. 课程
INSERT INTO course (id, code, name, teacher_id, description, status) VALUES
(1, 'PY101', 'Python 程序设计', 1, '面向大一学生的 Python 基础课程，覆盖语法、流程控制、函数与常用数据结构。', 'ACTIVE'),
(2, 'PY102', '程序设计基础', 2, '程序设计入门课程，侧重问题分解、算法思维与综合项目实践。', 'ACTIVE');

-- 6. 课程-班级绑定
INSERT INTO course_class (id, course_id, clazz_id) VALUES
(1, 1, 1),
(2, 1, 2),
(3, 2, 1),
(4, 2, 2);

-- 7. 作业（12 条，覆盖 DRAFT / PUBLISHED / CLOSED）
INSERT INTO assignment
(id, course_id, clazz_id, title, description, deadline, total_score, status, created_at) VALUES
(1,  1, 1, '变量与数据类型练习', '掌握整数、浮点数、字符串与基本输入输出，完成两数相加。', '2026-12-10 23:59:59', 100.00, 'PUBLISHED', '2026-11-01 09:00:00'),
(2,  1, 1, '条件判断练习',       '使用 if-elif-else 判断并输出两个整数中的最大值。', '2026-12-12 23:59:59', 100.00, 'PUBLISHED', '2026-11-02 09:00:00'),
(3,  1, 2, '循环结构练习',       '使用 for 或 while 循环计算 1 到 n 的整数和。', '2026-12-15 23:59:59', 100.00, 'PUBLISHED', '2026-11-03 09:00:00'),
(4,  1, 2, '列表与元组练习',     '读取一组整数，计算列表元素的平均值。', '2026-12-18 23:59:59', 100.00, 'PUBLISHED', '2026-11-04 09:00:00'),
(5,  1, 1, '字符串处理练习',     '使用字符串切片或循环实现字符串反转。', '2026-12-20 23:59:59', 100.00, 'PUBLISHED', '2026-11-05 09:00:00'),
(6,  1, 2, '函数与参数练习',     '定义递归函数计算 n 的阶乘，并处理 n = 0 的情况。', '2026-11-20 23:59:59', 100.00, 'CLOSED',    '2026-11-06 09:00:00'),
(7,  2, 1, '字典与集合练习',     '统计一行英文单词的出现次数，并按单词首次出现顺序输出。', '2026-11-25 23:59:59', 100.00, 'CLOSED',    '2026-11-07 09:00:00'),
(8,  2, 2, '文件读写基础',       '读取多行整数并输出它们的总和，练习文件与标准输入处理。', '2026-12-25 23:59:59', 100.00, 'PUBLISHED', '2026-11-08 09:00:00'),
(9,  2, 1, '异常处理练习',       '实现安全除法，除数为 0 时输出友好提示而不是抛出异常。', '2026-12-28 23:59:59', 100.00, 'PUBLISHED', '2026-11-09 09:00:00'),
(10, 2, 2, '综合项目：成绩统计', '读取学生成绩，计算平均分并保留一位小数。', '2027-01-05 23:59:59', 100.00, 'PUBLISHED', '2026-11-10 09:00:00'),
(11, 2, 1, '递归与分治练习',     '使用递归计算斐波那契数列第 n 项。', '2027-01-10 23:59:59', 100.00, 'DRAFT',     '2026-11-11 09:00:00'),
(12, 2, 2, '面向对象基础',       '定义矩形类，包含宽、高属性与面积计算方法。', '2027-01-15 23:59:59', 100.00, 'DRAFT',     '2026-11-12 09:00:00');

-- 8. 评分点（每份作业 3 条：功能 60 + AI 25 + 教师复核 15）
INSERT INTO rubric_item
(id, assignment_id, name, description, type, score, weight, sort_order) VALUES
(1,  1,  '功能测试', '公开与隐藏用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(2,  1,  'AI 代码质量', '变量命名、可读性与边界处理', 'AI', 25.00, 1.0000, 2),
(3,  1,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(4,  2,  '功能测试', '条件分支正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(5,  2,  'AI 代码质量', '逻辑清晰、无明显冗余', 'AI', 25.00, 1.0000, 2),
(6,  2,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(7,  3,  '功能测试', '循环结果正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(8,  3,  'AI 代码质量', '循环终止条件与复杂度合理', 'AI', 25.00, 1.0000, 2),
(9,  3,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(10, 4,  '功能测试', '平均值计算正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(11, 4,  'AI 代码质量', '列表遍历与空列表处理', 'AI', 25.00, 1.0000, 2),
(12, 4,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(13, 5,  '功能测试', '字符串反转结果正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(14, 5,  'AI 代码质量', '切片使用恰当、命名清晰', 'AI', 25.00, 1.0000, 2),
(15, 5,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(16, 6,  '功能测试', '阶乘结果正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(17, 6,  'AI 代码质量', '递归边界与函数职责清晰', 'AI', 25.00, 1.0000, 2),
(18, 6,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(19, 7,  '功能测试', '词频统计结果正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(20, 7,  'AI 代码质量', '字典使用合理、输出顺序正确', 'AI', 25.00, 1.0000, 2),
(21, 7,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(22, 8,  '功能测试', '输入求和结果正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(23, 8,  'AI 代码质量', '输入解析稳健、资源处理规范', 'AI', 25.00, 1.0000, 2),
(24, 8,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(25, 9,  '功能测试', '正常与异常输入均处理正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(26, 9,  'AI 代码质量', '异常捕获范围合理', 'AI', 25.00, 1.0000, 2),
(27, 9,  '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(28, 10, '功能测试', '平均分计算正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(29, 10, 'AI 代码质量', '聚合逻辑清晰、格式化正确', 'AI', 25.00, 1.0000, 2),
(30, 10, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(31, 11, '功能测试', '斐波那契结果正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(32, 11, 'AI 代码质量', '递归实现与复杂度说明', 'AI', 25.00, 1.0000, 2),
(33, 11, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(34, 12, '功能测试', '矩形面积计算正确得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(35, 12, 'AI 代码质量', '类结构与封装合理', 'AI', 25.00, 1.0000, 2),
(36, 12, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3);

-- 9. 测试用例（每份作业 4 条，2 条隐藏，每条 15 分）
INSERT INTO test_case
(id, assignment_id, name, input_data, expected_output, score, hidden, sort_order) VALUES
(1,  1,  '两整数相加-公开1', '1 2\n', '3\n', 15.00, 0, 1),
(2,  1,  '两整数相加-公开2', '10 20\n', '30\n', 15.00, 0, 2),
(3,  1,  '两整数相加-隐藏1', '100 200\n', '300\n', 15.00, 1, 3),
(4,  1,  '两整数相加-隐藏2', '-1 1\n', '0\n', 15.00, 1, 4),
(5,  2,  '最大值-公开1', '3 8\n', '8\n', 15.00, 0, 1),
(6,  2,  '最大值-公开2', '10 10\n', '10\n', 15.00, 0, 2),
(7,  2,  '最大值-隐藏1', '0 99\n', '99\n', 15.00, 1, 3),
(8,  2,  '最大值-隐藏2', '-5 -2\n', '-2\n', 15.00, 1, 4),
(9,  3,  '1到n求和-公开1', '5\n', '15\n', 15.00, 0, 1),
(10, 3,  '1到n求和-公开2', '10\n', '55\n', 15.00, 0, 2),
(11, 3,  '1到n求和-隐藏1', '100\n', '5050\n', 15.00, 1, 3),
(12, 3,  '1到n求和-隐藏2', '0\n', '0\n', 15.00, 1, 4),
(13, 4,  '列表平均值-公开1', '3\n1 2 3\n', '2.0\n', 15.00, 0, 1),
(14, 4,  '列表平均值-公开2', '4\n10 20 30 40\n', '25.0\n', 15.00, 0, 2),
(15, 4,  '列表平均值-隐藏1', '1\n100\n', '100.0\n', 15.00, 1, 3),
(16, 4,  '列表平均值-隐藏2', '2\n0 0\n', '0.0\n', 15.00, 1, 4),
(17, 5,  '字符串反转-公开1', 'hello\n', 'olleh\n', 15.00, 0, 1),
(18, 5,  '字符串反转-公开2', 'Python\n', 'nohtyP\n', 15.00, 0, 2),
(19, 5,  '字符串反转-隐藏1', 'abc123\n', '321cba\n', 15.00, 1, 3),
(20, 5,  '字符串反转-隐藏2', 'A\n', 'A\n', 15.00, 1, 4),
(21, 6,  '阶乘-公开1', '5\n', '120\n', 15.00, 0, 1),
(22, 6,  '阶乘-公开2', '0\n', '1\n', 15.00, 0, 2),
(23, 6,  '阶乘-隐藏1', '10\n', '3628800\n', 15.00, 1, 3),
(24, 6,  '阶乘-隐藏2', '3\n', '6\n', 15.00, 1, 4),
(25, 7,  '词频统计-公开1', 'a b a\n', 'a:2\nb:1\n', 15.00, 0, 1),
(26, 7,  '词频统计-公开2', 'x x x\n', 'x:3\n', 15.00, 0, 2),
(27, 7,  '词频统计-隐藏1', 'python java python\n', 'python:2\njava:1\n', 15.00, 1, 3),
(28, 7,  '词频统计-隐藏2', 'one\n', 'one:1\n', 15.00, 1, 4),
(29, 8,  '输入求和-公开1', '3\n1\n2\n3\n', '6\n', 15.00, 0, 1),
(30, 8,  '输入求和-公开2', '2\n10\n20\n', '30\n', 15.00, 0, 2),
(31, 8,  '输入求和-隐藏1', '4\n1\n1\n1\n1\n', '4\n', 15.00, 1, 3),
(32, 8,  '输入求和-隐藏2', '1\n99\n', '99\n', 15.00, 1, 4),
(33, 9,  '安全除法-公开1', '10 2\n', '5.0\n', 15.00, 0, 1),
(34, 9,  '安全除法-公开2', '9 3\n', '3.0\n', 15.00, 0, 2),
(35, 9,  '安全除法-隐藏1', '1 0\n', '除数不能为0\n', 15.00, 1, 3),
(36, 9,  '安全除法-隐藏2', '7 2\n', '3.5\n', 15.00, 1, 4),
(37, 10, '成绩统计-公开1', '3\n80 90 100\n', '90.0\n', 15.00, 0, 1),
(38, 10, '成绩统计-公开2', '2\n60 80\n', '70.0\n', 15.00, 0, 2),
(39, 10, '成绩统计-隐藏1', '1\n100\n', '100.0\n', 15.00, 1, 3),
(40, 10, '成绩统计-隐藏2', '5\n50 60 70 80 90\n', '70.0\n', 15.00, 1, 4),
(41, 11, '斐波那契-公开1', '10\n', '55\n', 15.00, 0, 1),
(42, 11, '斐波那契-公开2', '1\n', '1\n', 15.00, 0, 2),
(43, 11, '斐波那契-隐藏1', '20\n', '6765\n', 15.00, 1, 3),
(44, 11, '斐波那契-隐藏2', '0\n', '0\n', 15.00, 1, 4),
(45, 12, '矩形面积-公开1', '3 4\n', '12\n', 15.00, 0, 1),
(46, 12, '矩形面积-公开2', '5 6\n', '30\n', 15.00, 0, 2),
(47, 12, '矩形面积-隐藏1', '1 100\n', '100\n', 15.00, 1, 3);

INSERT INTO test_case
(id, assignment_id, name, input_data, expected_output, score, hidden, sort_order) VALUES
(48, 12, '矩形面积-隐藏2', '0 9\n', '0\n', 15.00, 1, 4);

-- 10. 提交（15 条，覆盖 PENDING / RUNNING / SUCCESS / FAILED）
INSERT INTO submission
(id, assignment_id, student_id, file_name, source_code, attempt_no, status,
 functional_score, ai_score, final_score, submitted_at, judged_at) VALUES
(1, 1, 3, 'main.py',
 'def add(a, b):\n    return a + b\n\n\nif __name__ == "__main__":\n    a, b = map(int, input().split())\n    print(add(a, b))\n',
 1, 'SUCCESS', 60.00, 20.00, 88.00, '2026-12-03 09:00:00', '2026-12-03 09:00:05'),
(2, 1, 4, 'main.py',
 'def add(a, b):\n    return a - b\n\n\nif __name__ == "__main__":\n    a, b = map(int, input().split())\n    print(add(a, b))\n',
 1, 'SUCCESS', 45.00, 18.00, 75.00, '2026-12-03 09:10:00', '2026-12-03 09:10:05'),
(3, 2, 5, 'main.py',
 'a, b = map(int, input().split())\nif a >= b:\n    print(a)\nelse:\n    print(b)\n',
 1, 'SUCCESS', 60.00, 22.00, 90.00, '2026-12-03 10:00:00', '2026-12-03 10:00:05'),
(4, 2, 6, 'main.py',
 'def main(:\n    a, b = map(int, input().split())\n    print(max(a, b))\n',
 1, 'FAILED', 0.00, NULL, NULL, '2026-12-03 10:10:00', '2026-12-03 10:10:04'),
(5, 3, 8, 'main.py',
 'n = int(input())\ntotal = 0\nfor i in range(1, n + 1):\n    total += i\nprint(total)\n',
 1, 'SUCCESS', 60.00, 21.00, 90.00, '2026-12-03 11:00:00', '2026-12-03 11:00:05'),
(6, 3, 9, 'main.py',
 'n = int(input())\nprint(sum(range(1, n + 1)))\n',
 1, 'SUCCESS', 45.00, 19.00, 78.00, '2026-12-03 11:10:00', '2026-12-03 11:10:05'),
(7, 4, 10, 'main.py',
 'n = int(input())\nnums = list(map(int, input().split()))\nprint(sum(nums) / n)\n',
 1, 'SUCCESS', 60.00, 23.00, 90.00, '2026-12-03 12:00:00', '2026-12-03 12:00:05'),
(8, 5, 3, 'main.py',
 'text = input()\nprint(text[::-1])\n',
 1, 'SUCCESS', 60.00, 20.00, 88.00, '2026-12-04 09:00:00', '2026-12-04 09:00:05'),
(9, 6, 8, 'main.py',
 'def factorial(n):\n    if n <= 0:\n        return 1\n    return n * factorial(n - 1)\n\nprint(factorial(int(input())))\n',
 1, 'SUCCESS', 45.00, 18.00, 76.00, '2026-12-04 10:00:00', '2026-12-04 10:00:05'),
(10, 7, 3, 'main.py',
 'words = input().split()\ncounts = {}\nfor word in words:\n    counts[word] = counts.get(word, 0) + 1\nfor word, count in counts.items():\n    print(f"{word}:{count}")\n',
 1, 'SUCCESS', 60.00, 22.00, 90.00, '2026-12-04 11:00:00', '2026-12-04 11:00:05'),
(11, 8, 8, 'main.py',
 'n = int(input())\ntotal = 0\nfor _ in range(n):\n    total += int(input())\nprint(total)\n',
 1, 'SUCCESS', 30.00, 15.00, 60.00, '2026-12-04 12:00:00', '2026-12-04 12:00:05'),
(12, 9, 4, 'main.py',
 'a, b = map(int, input().split())\ntry:\n    print(a / b)\nexcept ZeroDivisionError:\n    print("除数不能为0")\n',
 1, 'PENDING', NULL, NULL, NULL, '2026-12-06 11:00:00', NULL),
(13, 10, 9, 'main.py',
 'n = int(input())\nscores = list(map(int, input().split()))\nprint(round(sum(scores) / n, 1))\n',
 1, 'SUCCESS', 60.00, 24.00, 95.00, '2026-12-05 09:00:00', '2026-12-05 09:00:05'),
(14, 11, 5, 'main.py',
 'def fib(n):\n    if n <= 1:\n        return n\n    return fib(n - 1) + fib(n - 2)\n\nprint(fib(int(input())))\n',
 1, 'RUNNING', NULL, NULL, NULL, '2026-12-06 11:05:00', NULL),
(15, 12, 10, 'main.py',
 'class Rectangle:\n    def __init__(self, width, height)\n        self.width = width\n        self.height = height\n\nrect = Rectangle(3, 4)\nprint(rect.width * rect.height)\n',
 1, 'FAILED', 0.00, NULL, NULL, '2026-12-05 10:00:00', '2026-12-05 10:00:04');

-- 11. 单用例判题结果（52 条，覆盖 PASSED / FAILED / TIMEOUT / ERROR）
INSERT INTO run_result
(submission_id, test_case_id, status, actual_output, error_message, time_ms, memory_kb) VALUES
(1, 1, 'PASSED', '3\n', NULL, 42, 9216),
(1, 2, 'PASSED', '30\n', NULL, 38, 9216),
(1, 3, 'PASSED', '300\n', NULL, 40, 9216),
(1, 4, 'PASSED', '0\n', NULL, 39, 9216),
(2, 1, 'PASSED', '3\n', NULL, 44, 9216),
(2, 2, 'PASSED', '30\n', NULL, 41, 9216),
(2, 3, 'PASSED', '300\n', NULL, 43, 9216),
(2, 4, 'FAILED', '-2\n', NULL, 40, 9216),
(3, 5, 'PASSED', '8\n', NULL, 35, 9216),
(3, 6, 'PASSED', '10\n', NULL, 36, 9216),
(3, 7, 'PASSED', '99\n', NULL, 34, 9216),
(3, 8, 'PASSED', '-2\n', NULL, 35, 9216),
(4, 5, 'ERROR', NULL, 'SyntaxError: invalid syntax', 18, 8704),
(4, 6, 'ERROR', NULL, 'SyntaxError: invalid syntax', 17, 8704),
(4, 7, 'ERROR', NULL, 'SyntaxError: invalid syntax', 19, 8704),
(4, 8, 'ERROR', NULL, 'SyntaxError: invalid syntax', 18, 8704),
(5, 9, 'PASSED', '15\n', NULL, 45, 9216),
(5, 10, 'PASSED', '55\n', NULL, 47, 9216),
(5, 11, 'PASSED', '5050\n', NULL, 52, 9216),
(5, 12, 'PASSED', '0\n', NULL, 44, 9216),
(6, 9, 'PASSED', '15\n', NULL, 50, 9216),
(6, 10, 'PASSED', '55\n', NULL, 51, 9216),
(6, 11, 'PASSED', '5050\n', NULL, 49, 9216),
(6, 12, 'TIMEOUT', NULL, '执行超时（5秒）', 5000, 9216),
(7, 13, 'PASSED', '2.0\n', NULL, 61, 10240),
(7, 14, 'PASSED', '25.0\n', NULL, 63, 10240),
(7, 15, 'PASSED', '100.0\n', NULL, 60, 10240),
(7, 16, 'PASSED', '0.0\n', NULL, 62, 10240),
(8, 17, 'PASSED', 'olleh\n', NULL, 38, 9216),
(8, 18, 'PASSED', 'nohtyP\n', NULL, 37, 9216),
(8, 19, 'PASSED', '321cba\n', NULL, 39, 9216),
(8, 20, 'PASSED', 'A\n', NULL, 36, 9216),
(9, 21, 'PASSED', '120\n', NULL, 48, 9216),
(9, 22, 'PASSED', '1\n', NULL, 44, 9216),
(9, 23, 'PASSED', '3628800\n', NULL, 55, 9216),
(9, 24, 'FAILED', '9\n', NULL, 46, 9216),
(10, 25, 'PASSED', 'a:2\nb:1\n', NULL, 57, 10240),
(10, 26, 'PASSED', 'x:3\n', NULL, 55, 10240),
(10, 27, 'PASSED', 'python:2\njava:1\n', NULL, 58, 10240),
(10, 28, 'PASSED', 'one:1\n', NULL, 54, 10240),
(11, 29, 'PASSED', '6\n', NULL, 66, 10240),
(11, 30, 'PASSED', '30\n', NULL, 64, 10240),
(11, 31, 'FAILED', '3\n', NULL, 65, 10240),
(11, 32, 'FAILED', '0\n', NULL, 63, 10240),
(13, 37, 'PASSED', '90.0\n', NULL, 71, 11264),
(13, 38, 'PASSED', '70.0\n', NULL, 69, 11264),
(13, 39, 'PASSED', '100.0\n', NULL, 68, 11264),
(13, 40, 'PASSED', '70.0\n', NULL, 70, 11264),
(15, 45, 'ERROR', NULL, 'SyntaxError: expected colon', 16, 8704),
(15, 46, 'ERROR', NULL, 'SyntaxError: expected colon', 15, 8704),
(15, 47, 'ERROR', NULL, 'SyntaxError: expected colon', 17, 8704),
(15, 48, 'ERROR', NULL, 'SyntaxError: expected colon', 16, 8704);

-- 12. AI 评阅（11 条，覆盖 SUCCESS / FAILED，含高风险样例）
INSERT INTO ai_review
(submission_id, model, prompt_tokens, completion_tokens, cost, result_json, confidence, risk_score, status, error_message) VALUES
(1, 'deepseek-flash', 860, 210, 0.001260, '{"summary":"实现正确，代码结构清晰。","dimensions":[{"name":"功能正确性","score":20,"maxScore":25,"reason":"主要逻辑完整","evidence":"add 函数"}],"problems":[],"confidence":0.91}', 0.910, 0.040, 'SUCCESS', NULL),
(2, 'deepseek-flash', 840, 205, 0.001230, '{"summary":"运算符使用错误，导致减法替代加法。","dimensions":[{"name":"功能正确性","score":15,"maxScore":25,"reason":"边界用例失败","evidence":"return a - b"}],"problems":[{"type":"LOGIC","message":"应使用加法"}],"confidence":0.780}', 0.780, 0.180, 'SUCCESS', NULL),
(3, 'deepseek-flash', 910, 220, 0.001380, '{"summary":"条件判断完整，覆盖相等情况。","dimensions":[{"name":"功能正确性","score":22,"maxScore":25,"reason":"全部用例通过","evidence":"if a >= b"}],"problems":[],"confidence":0.940}', 0.940, 0.020, 'SUCCESS', NULL),
(5, 'deepseek-flash', 880, 215, 0.001320, '{"summary":"循环实现正确，变量命名清晰。","dimensions":[{"name":"功能正确性","score":21,"maxScore":25,"reason":"结果正确","evidence":"for 循环"}],"problems":[],"confidence":0.890}', 0.890, 0.070, 'SUCCESS', NULL),
(6, 'deepseek-flash', 790, 190, 0.001140, '{"summary":"公式解法正确，但存在超时风险。","dimensions":[{"name":"健壮性","score":12,"maxScore":25,"reason":"边界用例超时","evidence":"sum(range(...))"}],"problems":[{"type":"TIMEOUT","message":"n=0 时执行异常"}],"confidence":0.690}', 0.690, 0.680, 'SUCCESS', NULL),
(7, 'deepseek-flash', 900, 225, 0.001410, '{"summary":"平均值计算正确，代码简洁。","dimensions":[{"name":"功能正确性","score":23,"maxScore":25,"reason":"全部用例通过","evidence":"sum(nums) / n"}],"problems":[],"confidence":0.930}', 0.930, 0.030, 'SUCCESS', NULL),
(8, 'deepseek-flash', 820, 200, 0.001200, '{"summary":"切片反转简洁有效。","dimensions":[{"name":"代码质量","score":20,"maxScore":25,"reason":"可读性好","evidence":"text[::-1]"}],"problems":[],"confidence":0.870}', 0.870, 0.110, 'SUCCESS', NULL),
(9, 'deepseek-flash', 870, 205, 0.001260, '{"summary":"递归实现基本正确，但缺少参数校验。","dimensions":[{"name":"健壮性","score":14,"maxScore":25,"reason":"负数输入未处理","evidence":"factorial 函数"}],"problems":[{"type":"BOUNDARY","message":"未校验负数输入"}],"confidence":0.660}', 0.660, 0.720, 'SUCCESS', NULL),
(10, 'deepseek-flash', 850, 0, 0.000850, NULL, NULL, NULL, 'FAILED', 'DeepSeek API 请求超时'),
(11, 'deepseek-flash', 780, 185, 0.001110, '{"summary":"输入循环存在边界错误。","dimensions":[{"name":"功能正确性","score":15,"maxScore":25,"reason":"隐藏用例失败","evidence":"range(n)"}],"problems":[{"type":"BOUNDARY","message":"读取行数处理不完整"}],"confidence":0.640}', 0.640, 0.720, 'SUCCESS', NULL),
(13, 'deepseek-flash', 930, 230, 0.001470, '{"summary":"综合项目实现完整，格式正确。","dimensions":[{"name":"功能正确性","score":24,"maxScore":25,"reason":"全部用例通过","evidence":"round(..., 1)"}],"problems":[],"confidence":0.950}', 0.950, 0.050, 'SUCCESS', NULL);

-- 13. 教师复核记录（10 条，覆盖 APPROVED / MODIFIED）
INSERT INTO review_record
(submission_id, teacher_id, ai_score_snapshot, score_detail_json, final_score, comment, decision, created_at) VALUES
(1, 1, 20.00, '{"items":[{"rubricItemId":1,"score":60.00},{"rubricItemId":2,"score":20.00},{"rubricItemId":3,"score":8.00}]}', 88.00, '实现正确，代码简洁，建议补充输入校验。', 'APPROVED', '2026-12-03 14:00:00'),
(2, 1, 18.00, '{"items":[{"rubricItemId":1,"score":45.00},{"rubricItemId":2,"score":18.00},{"rubricItemId":3,"score":12.00}]}', 75.00, '存在运算错误，已按实际功能调整分数。', 'MODIFIED', '2026-12-03 14:10:00'),
(3, 1, 22.00, '{"items":[{"rubricItemId":4,"score":60.00},{"rubricItemId":5,"score":22.00},{"rubricItemId":6,"score":8.00}]}', 90.00, '条件判断完整，同意 AI 评阅结论。', 'APPROVED', '2026-12-03 15:00:00'),
(5, 1, 21.00, '{"items":[{"rubricItemId":7,"score":60.00},{"rubricItemId":8,"score":21.00},{"rubricItemId":9,"score":9.00}]}', 90.00, '循环结构使用规范。', 'APPROVED', '2026-12-03 16:00:00'),
(6, 1, 19.00, '{"items":[{"rubricItemId":7,"score":45.00},{"rubricItemId":8,"score":19.00},{"rubricItemId":9,"score":14.00}]}', 78.00, '存在超时用例，功能分已扣减。', 'MODIFIED', '2026-12-03 16:10:00'),
(7, 1, 23.00, '{"items":[{"rubricItemId":10,"score":60.00},{"rubricItemId":11,"score":23.00},{"rubricItemId":12,"score":7.00}]}', 90.00, '平均值计算正确。', 'APPROVED', '2026-12-03 17:00:00'),
(8, 1, 20.00, '{"items":[{"rubricItemId":13,"score":60.00},{"rubricItemId":14,"score":20.00},{"rubricItemId":15,"score":8.00}]}', 88.00, '切片实现简洁。', 'APPROVED', '2026-12-04 13:00:00'),
(9, 1, 18.00, '{"items":[{"rubricItemId":16,"score":45.00},{"rubricItemId":17,"score":18.00},{"rubricItemId":18,"score":13.00}]}', 76.00, '递归边界处理不完整。', 'MODIFIED', '2026-12-04 14:00:00'),
(10, 2, 22.00, '{"items":[{"rubricItemId":19,"score":60.00},{"rubricItemId":20,"score":22.00},{"rubricItemId":21,"score":8.00}]}', 90.00, 'AI 调用失败，已由教师手动复核。', 'MODIFIED', '2026-12-04 15:00:00'),
(11, 2, 15.00, '{"items":[{"rubricItemId":22,"score":30.00},{"rubricItemId":23,"score":15.00},{"rubricItemId":24,"score":15.00}]}', 60.00, '输入行数处理有误，按功能分调整。', 'MODIFIED', '2026-12-04 16:00:00');

-- 14. 成绩（12 条，覆盖已发布 / 未发布）
INSERT INTO grade
(assignment_id, student_id, submission_id, score, published, published_at) VALUES
(1, 3, 1, 88.00, 1, '2026-12-03 18:00:00'),
(1, 4, 2, 75.00, 1, '2026-12-03 18:00:00'),
(2, 5, 3, 90.00, 1, '2026-12-03 18:05:00'),
(3, 8, 5, 90.00, 1, '2026-12-03 18:10:00'),
(3, 9, 6, 78.00, 1, '2026-12-03 18:10:00'),
(4, 10, 7, 90.00, 1, '2026-12-03 18:15:00'),
(5, 3, 8, 88.00, 1, '2026-12-04 18:00:00'),
(6, 8, 9, 76.00, 1, '2026-12-04 18:00:00'),
(7, 3, 10, 90.00, 0, NULL),
(8, 8, 11, 60.00, 0, NULL),
(10, 9, 13, 95.00, 0, NULL),
(12, 10, 15, 0.00, 0, NULL);


