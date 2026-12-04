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



-- ============================================================
-- 步骤 9 扩展演示数据（保证各主要列表分页 >= 10 条）
-- 补充班级/课程各 10 条/教师、作业 10+ 条/教师，
-- student01 提交与已发布成绩各 10 条，并补充 AI 评阅/复核/成绩数据。
-- ============================================================
SET NAMES utf8mb4;

-- A. 班级补齐：teacher01 共 10 个，teacher02 共 10 个
INSERT INTO clazz (id, code, name, grade, teacher_id) VALUES
(3, 'CS2303', '计算机2303班', '2023', 1),
(4, 'CS2304', '计算机2304班', '2023', 1),
(5, 'CS2305', '计算机2305班', '2023', 1),
(6, 'CS2306', '计算机2306班', '2023', 1),
(7, 'CS2307', '计算机2307班', '2023', 1),
(8, 'CS2308', '计算机2308班', '2023', 1),
(9, 'CS2309', '计算机2309班', '2023', 1),
(10, 'CS2310', '计算机2310班', '2023', 1),
(11, 'CS2311', '计算机2311班', '2023', 1),
(12, 'CS2312', '计算机2312班', '2023', 2),
(13, 'CS2313', '计算机2313班', '2023', 2),
(14, 'CS2314', '计算机2314班', '2023', 2),
(15, 'CS2315', '计算机2315班', '2023', 2),
(16, 'CS2316', '计算机2316班', '2023', 2),
(17, 'CS2317', '计算机2317班', '2023', 2),
(18, 'CS2318', '计算机2318班', '2023', 2),
(19, 'CS2319', '计算机2319班', '2023', 2),
(20, 'CS2320', '计算机2320班', '2023', 2);

-- B. 课程补齐：teacher01 共 10 门，teacher02 共 10 门
INSERT INTO course (id, code, name, teacher_id, description, status) VALUES
(3, 'PY103', '数据结构与算法', 1, '数据结构与算法课程，用于演示分页与课程管理。', 'ACTIVE'),
(4, 'PY104', 'Web 开发基础', 1, 'Web 开发基础课程，用于演示分页与课程管理。', 'ACTIVE'),
(5, 'PY105', '数据库原理', 1, '数据库原理课程，用于演示分页与课程管理。', 'ACTIVE'),
(6, 'PY106', '操作系统', 1, '操作系统课程，用于演示分页与课程管理。', 'ACTIVE'),
(7, 'PY107', '计算机网络', 1, '计算机网络课程，用于演示分页与课程管理。', 'ACTIVE'),
(8, 'PY108', '软件工程', 1, '软件工程课程，用于演示分页与课程管理。', 'ACTIVE'),
(9, 'PY109', '人工智能导论', 1, '人工智能导论课程，用于演示分页与课程管理。', 'ACTIVE'),
(10, 'PY110', '机器学习基础', 1, '机器学习基础课程，用于演示分页与课程管理。', 'ACTIVE'),
(11, 'PY111', '毕业设计指导', 1, '毕业设计指导课程，用于演示分页与课程管理。', 'ACTIVE'),
(12, 'PY112', '数据结构与算法', 2, '数据结构与算法课程，用于演示分页与课程管理。', 'ACTIVE'),
(13, 'PY113', '面向对象程序设计', 2, '面向对象程序设计课程，用于演示分页与课程管理。', 'ACTIVE'),
(14, 'PY114', '算法设计与分析', 2, '算法设计与分析课程，用于演示分页与课程管理。', 'ACTIVE'),
(15, 'PY115', '编译原理', 2, '编译原理课程，用于演示分页与课程管理。', 'ACTIVE'),
(16, 'PY116', '计算机图形学', 2, '计算机图形学课程，用于演示分页与课程管理。', 'ACTIVE'),
(17, 'PY117', '信息安全基础', 2, '信息安全基础课程，用于演示分页与课程管理。', 'ACTIVE'),
(18, 'PY118', '云计算基础', 2, '云计算基础课程，用于演示分页与课程管理。', 'ACTIVE'),
(19, 'PY119', '大数据技术', 2, '大数据技术课程，用于演示分页与课程管理。', 'ACTIVE'),
(20, 'PY120', '移动应用开发', 2, '移动应用开发课程，用于演示分页与课程管理。', 'ACTIVE');

-- C. 课程-班级绑定（course_class 共 22+ 条）
INSERT INTO course_class (id, course_id, clazz_id) VALUES
(5, 3, 1),
(6, 4, 1),
(7, 5, 1),
(8, 6, 1),
(9, 7, 1),
(10, 8, 1),
(11, 9, 1),
(12, 10, 1),
(13, 11, 1),
(14, 1, 3),
(15, 1, 4),
(16, 1, 5),
(17, 1, 6),
(18, 1, 7),
(19, 1, 8),
(20, 1, 9),
(21, 1, 10),
(22, 1, 11),
(23, 12, 2),
(24, 13, 2),
(25, 14, 2),
(26, 15, 2),
(27, 16, 2),
(28, 17, 2),
(29, 18, 2),
(30, 19, 2),
(31, 20, 2),
(32, 2, 12),
(33, 2, 13),
(34, 2, 14),
(35, 2, 15),
(36, 2, 16),
(37, 2, 17),
(38, 2, 18),
(39, 2, 19),
(40, 2, 20);

-- D. 作业补齐：teacher01 共 13 条，teacher02 共 10 条
INSERT INTO assignment
(id, course_id, clazz_id, title, description, deadline, total_score, status, created_at) VALUES
(13, 3, 1, '函数与模块练习', '定义函数并拆分模块，完成简单计算并输出结果。', '2026-12-26 23:59:59', 100.00, 'PUBLISHED', '2026-11-10 09:00:00'),
(14, 4, 1, '文件与目录操作', '读取文件内容并统计行数，练习文件读写。', '2026-12-27 23:59:59', 100.00, 'PUBLISHED', '2026-11-11 09:00:00'),
(15, 5, 1, '类与对象练习', '定义类并实现加法与乘法方法，体会面向对象封装。', '2026-12-28 23:59:59', 100.00, 'PUBLISHED', '2026-11-12 09:00:00'),
(16, 6, 1, '排序算法实现', '实现冒泡排序并输出升序结果，比较算法复杂度。', '2026-12-29 23:59:59', 100.00, 'PUBLISHED', '2026-11-13 09:00:00'),
(17, 7, 1, '字符串匹配练习', '判断子串是否出现并返回首次下标，练习字符串处理。', '2026-12-30 23:59:59', 100.00, 'PUBLISHED', '2026-11-14 09:00:00'),
(18, 12, 2, '递归与回溯练习', '使用递归求全排列，理解回溯思想。', '2027-01-02 23:59:59', 100.00, 'PUBLISHED', '2026-11-15 09:00:00'),
(19, 13, 2, '动态规划入门', '使用动态规划求斐波那契数列第 n 项。', '2027-01-03 23:59:59', 100.00, 'PUBLISHED', '2026-11-16 09:00:00'),
(20, 14, 2, '图的最短路径', '实现 Dijkstra 算法求单源最短路径。', '2027-01-04 23:59:59', 100.00, 'PUBLISHED', '2026-11-17 09:00:00'),
(21, 15, 2, '正则表达式练习', '使用正则表达式提取字符串中的所有数字。', '2027-01-05 23:59:59', 100.00, 'PUBLISHED', '2026-11-18 09:00:00'),
(22, 8, 1, 'JSON 数据处理', '解析 JSON 字符串并输出指定字段，练习数据结构处理。', '2027-01-06 23:59:59', 100.00, 'PUBLISHED', '2026-11-19 09:00:00'),
(23, 9, 1, '单元测试入门', '为简单函数编写单元测试并覆盖边界情况。', '2027-01-07 23:59:59', 100.00, 'PUBLISHED', '2026-11-20 09:00:00');

-- E. 新作业评分点（每份 3 条）
INSERT INTO rubric_item
(id, assignment_id, name, description, type, score, weight, sort_order) VALUES
(37, 13, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(38, 13, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(39, 13, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(40, 14, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(41, 14, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(42, 14, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(43, 15, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(44, 15, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(45, 15, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(46, 16, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(47, 16, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(48, 16, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(49, 17, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(50, 17, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(51, 17, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(52, 18, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(53, 18, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(54, 18, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(55, 19, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(56, 19, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(57, 19, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(58, 20, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(59, 20, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(60, 20, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(61, 21, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(62, 21, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(63, 21, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(64, 22, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(65, 22, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(66, 22, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3),
(67, 23, '功能测试', '功能用例全部通过得 60 分', 'FUNCTION', 60.00, 1.0000, 1),
(68, 23, 'AI 代码质量', '代码结构、命名与可读性', 'AI', 25.00, 1.0000, 2),
(69, 23, '教师复核', '教师根据整体完成情况评分', 'MANUAL', 15.00, 1.0000, 3);

-- F. 新作业测试用例（每份 2 条，含 1 条隐藏）
INSERT INTO test_case
(id, assignment_id, name, input_data, expected_output, score, hidden, sort_order) VALUES
(49, 13, '函数与模块练习-公开1', '1\n', '1\n', 15.00, 0, 1),
(50, 13, '函数与模块练习-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(51, 14, '文件与目录操作-公开1', '1\n', '1\n', 15.00, 0, 1),
(52, 14, '文件与目录操作-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(53, 15, '类与对象练习-公开1', '1\n', '1\n', 15.00, 0, 1),
(54, 15, '类与对象练习-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(55, 16, '排序算法实现-公开1', '1\n', '1\n', 15.00, 0, 1),
(56, 16, '排序算法实现-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(57, 17, '字符串匹配练习-公开1', '1\n', '1\n', 15.00, 0, 1),
(58, 17, '字符串匹配练习-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(59, 18, '递归与回溯练习-公开1', '1\n', '1\n', 15.00, 0, 1),
(60, 18, '递归与回溯练习-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(61, 19, '动态规划入门-公开1', '1\n', '1\n', 15.00, 0, 1),
(62, 19, '动态规划入门-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(63, 20, '图的最短路径-公开1', '1\n', '1\n', 15.00, 0, 1),
(64, 20, '图的最短路径-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(65, 21, '正则表达式练习-公开1', '1\n', '1\n', 15.00, 0, 1),
(66, 21, '正则表达式练习-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(67, 22, 'JSON 数据处理-公开1', '1\n', '1\n', 15.00, 0, 1),
(68, 22, 'JSON 数据处理-隐藏1', '2\n', '2\n', 15.00, 1, 2),
(69, 23, '单元测试入门-公开1', '1\n', '1\n', 15.00, 0, 1),
(70, 23, '单元测试入门-隐藏1', '2\n', '2\n', 15.00, 1, 2);

-- G. 提交（student01 共 10 次不同作业提交 + 复核队列 + teacher02 成绩样本）
INSERT INTO submission
(id, assignment_id, student_id, file_name, source_code, attempt_no, status,
 functional_score, ai_score, final_score, submitted_at, judged_at) VALUES
(16, 2, 3, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 85.00, '2026-12-05 09:00:00', '2026-12-05 09:00:05'),
(17, 9, 3, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 85.00, '2026-12-05 10:00:00', '2026-12-05 10:00:05'),
(18, 13, 3, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 85.00, '2026-12-05 11:00:00', '2026-12-05 11:00:05'),
(19, 14, 3, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 85.00, '2026-12-05 12:00:00', '2026-12-05 12:00:05'),
(20, 15, 3, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 85.00, '2026-12-05 13:00:00', '2026-12-05 13:00:05'),
(21, 16, 3, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 85.00, '2026-12-05 14:00:00', '2026-12-05 14:00:05'),
(22, 17, 3, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 85.00, '2026-12-05 15:00:00', '2026-12-05 15:00:05'),
(23, 1, 5, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 11:00:00', '2026-12-06 11:00:05'),
(24, 1, 6, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 12:00:00', '2026-12-06 12:00:05'),
(25, 1, 7, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 13:00:00', '2026-12-06 13:00:05'),
(26, 2, 4, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 14:00:00', '2026-12-06 14:00:05'),
(27, 2, 7, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 15:00:00', '2026-12-06 15:00:05'),
(28, 5, 4, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 16:00:00', '2026-12-06 16:00:05'),
(29, 5, 5, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 17:00:00', '2026-12-06 17:00:05'),
(30, 5, 6, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 08:00:00', '2026-12-06 08:00:05'),
(31, 13, 4, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 09:00:00', '2026-12-06 09:00:05'),
(32, 13, 5, 'main.py', 'print(1)\n', 1, 'SUCCESS', 45.00, 15.00, NULL, '2026-12-06 10:00:00', '2026-12-06 10:00:05'),
(33, 8, 9, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 82.00, '2026-12-05 16:00:00', '2026-12-05 16:00:05'),
(34, 8, 10, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 82.00, '2026-12-05 17:00:00', '2026-12-05 17:00:05'),
(35, 10, 8, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 82.00, '2026-12-05 18:00:00', '2026-12-05 18:00:05'),
(36, 18, 8, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 82.00, '2026-12-05 13:00:00', '2026-12-05 13:00:05'),
(37, 18, 9, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 82.00, '2026-12-05 14:00:00', '2026-12-05 14:00:05'),
(38, 19, 8, 'main.py', 'print(1)\n', 1, 'SUCCESS', 60.00, 20.00, 82.00, '2026-12-05 15:00:00', '2026-12-05 15:00:05');

-- H. 单用例判题结果（新提交均通过两个样例用例）
INSERT INTO run_result
(submission_id, test_case_id, status, actual_output, error_message, time_ms, memory_kb) VALUES
(16, 5, 'PASSED', 'ok\n', NULL, 40, 9216),
(16, 6, 'PASSED', 'ok\n', NULL, 41, 9216),
(17, 33, 'PASSED', 'ok\n', NULL, 40, 9216),
(17, 34, 'PASSED', 'ok\n', NULL, 41, 9216),
(18, 49, 'PASSED', 'ok\n', NULL, 40, 9216),
(18, 50, 'PASSED', 'ok\n', NULL, 41, 9216),
(19, 51, 'PASSED', 'ok\n', NULL, 40, 9216),
(19, 52, 'PASSED', 'ok\n', NULL, 41, 9216),
(20, 53, 'PASSED', 'ok\n', NULL, 40, 9216),
(20, 54, 'PASSED', 'ok\n', NULL, 41, 9216),
(21, 55, 'PASSED', 'ok\n', NULL, 40, 9216),
(21, 56, 'PASSED', 'ok\n', NULL, 41, 9216),
(22, 57, 'PASSED', 'ok\n', NULL, 40, 9216),
(22, 58, 'PASSED', 'ok\n', NULL, 41, 9216),
(23, 1, 'PASSED', 'ok\n', NULL, 40, 9216),
(23, 2, 'PASSED', 'ok\n', NULL, 41, 9216),
(24, 1, 'PASSED', 'ok\n', NULL, 40, 9216),
(24, 2, 'PASSED', 'ok\n', NULL, 41, 9216),
(25, 1, 'PASSED', 'ok\n', NULL, 40, 9216),
(25, 2, 'PASSED', 'ok\n', NULL, 41, 9216),
(26, 5, 'PASSED', 'ok\n', NULL, 40, 9216),
(26, 6, 'PASSED', 'ok\n', NULL, 41, 9216),
(27, 5, 'PASSED', 'ok\n', NULL, 40, 9216),
(27, 6, 'PASSED', 'ok\n', NULL, 41, 9216),
(28, 17, 'PASSED', 'ok\n', NULL, 40, 9216),
(28, 18, 'PASSED', 'ok\n', NULL, 41, 9216),
(29, 17, 'PASSED', 'ok\n', NULL, 40, 9216),
(29, 18, 'PASSED', 'ok\n', NULL, 41, 9216),
(30, 17, 'PASSED', 'ok\n', NULL, 40, 9216),
(30, 18, 'PASSED', 'ok\n', NULL, 41, 9216),
(31, 49, 'PASSED', 'ok\n', NULL, 40, 9216),
(31, 50, 'PASSED', 'ok\n', NULL, 41, 9216),
(32, 49, 'PASSED', 'ok\n', NULL, 40, 9216),
(32, 50, 'PASSED', 'ok\n', NULL, 41, 9216),
(33, 29, 'PASSED', 'ok\n', NULL, 40, 9216),
(33, 30, 'PASSED', 'ok\n', NULL, 41, 9216),
(34, 29, 'PASSED', 'ok\n', NULL, 40, 9216),
(34, 30, 'PASSED', 'ok\n', NULL, 41, 9216),
(35, 37, 'PASSED', 'ok\n', NULL, 40, 9216),
(35, 38, 'PASSED', 'ok\n', NULL, 41, 9216),
(36, 59, 'PASSED', 'ok\n', NULL, 40, 9216),
(36, 60, 'PASSED', 'ok\n', NULL, 41, 9216),
(37, 59, 'PASSED', 'ok\n', NULL, 40, 9216),
(37, 60, 'PASSED', 'ok\n', NULL, 41, 9216),
(38, 61, 'PASSED', 'ok\n', NULL, 40, 9216),
(38, 62, 'PASSED', 'ok\n', NULL, 41, 9216);

-- I. AI 评阅（student01 通过样本 + 高风险待复核样本 + teacher02 样本）
INSERT INTO ai_review
(submission_id, model, prompt_tokens, completion_tokens, cost, result_json, confidence, risk_score, status, error_message) VALUES
(16, 'deepseek-flash', 840, 205, 0.001230, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.050, 'SUCCESS', NULL),
(17, 'deepseek-flash', 840, 205, 0.001230, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.050, 'SUCCESS', NULL),
(18, 'deepseek-flash', 840, 205, 0.001230, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.050, 'SUCCESS', NULL),
(19, 'deepseek-flash', 840, 205, 0.001230, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.050, 'SUCCESS', NULL),
(20, 'deepseek-flash', 840, 205, 0.001230, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.050, 'SUCCESS', NULL),
(21, 'deepseek-flash', 840, 205, 0.001230, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.050, 'SUCCESS', NULL),
(22, 'deepseek-flash', 840, 205, 0.001230, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.050, 'SUCCESS', NULL),
(23, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(24, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(25, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(26, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(27, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(28, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(29, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(30, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(31, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(32, 'deepseek-flash', 850, 210, 0.001260, '{"summary": "测试通过但代码存在健壮性与边界风险，需要教师复核。", "dimensions": [{"name": "健壮性", "score": 12, "maxScore": 25, "reason": "缺少边界处理", "evidence": "未校验输入范围"}], "problems": [{"type": "BOUNDARY", "message": "未处理空输入或非法输入"}], "confidence": 0.62}', 0.620, 0.780, 'SUCCESS', NULL),
(33, 'deepseek-flash', 830, 200, 0.001210, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.060, 'SUCCESS', NULL),
(34, 'deepseek-flash', 830, 200, 0.001210, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.060, 'SUCCESS', NULL),
(35, 'deepseek-flash', 830, 200, 0.001210, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.060, 'SUCCESS', NULL),
(36, 'deepseek-flash', 830, 200, 0.001210, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.060, 'SUCCESS', NULL),
(37, 'deepseek-flash', 830, 200, 0.001210, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.060, 'SUCCESS', NULL),
(38, 'deepseek-flash', 830, 200, 0.001210, '{"summary": "实现基本正确，代码结构清晰。", "dimensions": [{"name": "功能正确性", "score": 20, "maxScore": 25, "reason": "主要逻辑完整", "evidence": "示例用例通过"}], "problems": [], "confidence": 0.9}', 0.900, 0.060, 'SUCCESS', NULL);

-- J. 教师复核记录（student01 通过样本 + teacher02 样本）
INSERT INTO review_record
(submission_id, teacher_id, ai_score_snapshot, score_detail_json, final_score, comment, decision, created_at) VALUES
(16, 1, 20.00, '{"items": [{"rubricItemId": 4, "score": 60.0}, {"rubricItemId": 5, "score": 20.0}, {"rubricItemId": 6, "score": 5.0}]}', 85.00, '功能实现正确，同意 AI 评阅结论。', 'APPROVED', '2026-12-05 20:16:00'),
(17, 2, 20.00, '{"items": [{"rubricItemId": 25, "score": 60.0}, {"rubricItemId": 26, "score": 20.0}, {"rubricItemId": 27, "score": 5.0}]}', 85.00, '功能实现正确，同意 AI 评阅结论。', 'APPROVED', '2026-12-05 20:17:00'),
(18, 1, 20.00, '{"items": [{"rubricItemId": 37, "score": 60.0}, {"rubricItemId": 38, "score": 20.0}, {"rubricItemId": 39, "score": 5.0}]}', 85.00, '功能实现正确，同意 AI 评阅结论。', 'APPROVED', '2026-12-05 20:18:00'),
(19, 1, 20.00, '{"items": [{"rubricItemId": 40, "score": 60.0}, {"rubricItemId": 41, "score": 20.0}, {"rubricItemId": 42, "score": 5.0}]}', 85.00, '功能实现正确，同意 AI 评阅结论。', 'APPROVED', '2026-12-05 20:19:00'),
(20, 1, 20.00, '{"items": [{"rubricItemId": 43, "score": 60.0}, {"rubricItemId": 44, "score": 20.0}, {"rubricItemId": 45, "score": 5.0}]}', 85.00, '功能实现正确，同意 AI 评阅结论。', 'APPROVED', '2026-12-05 20:20:00'),
(21, 1, 20.00, '{"items": [{"rubricItemId": 46, "score": 60.0}, {"rubricItemId": 47, "score": 20.0}, {"rubricItemId": 48, "score": 5.0}]}', 85.00, '功能实现正确，同意 AI 评阅结论。', 'APPROVED', '2026-12-05 20:21:00'),
(22, 1, 20.00, '{"items": [{"rubricItemId": 49, "score": 60.0}, {"rubricItemId": 50, "score": 20.0}, {"rubricItemId": 51, "score": 5.0}]}', 85.00, '功能实现正确，同意 AI 评阅结论。', 'APPROVED', '2026-12-05 20:22:00'),
(33, 2, 20.00, '{"items": [{"rubricItemId": 22, "score": 60.0}, {"rubricItemId": 23, "score": 18.0}, {"rubricItemId": 24, "score": 4.0}]}', 82.00, '完成度良好，同意发布成绩。', 'APPROVED', '2026-12-05 21:33:00'),
(34, 2, 20.00, '{"items": [{"rubricItemId": 22, "score": 60.0}, {"rubricItemId": 23, "score": 18.0}, {"rubricItemId": 24, "score": 4.0}]}', 82.00, '完成度良好，同意发布成绩。', 'APPROVED', '2026-12-05 21:34:00'),
(35, 2, 20.00, '{"items": [{"rubricItemId": 28, "score": 60.0}, {"rubricItemId": 29, "score": 18.0}, {"rubricItemId": 30, "score": 4.0}]}', 82.00, '完成度良好，同意发布成绩。', 'APPROVED', '2026-12-05 21:35:00'),
(36, 2, 20.00, '{"items": [{"rubricItemId": 52, "score": 60.0}, {"rubricItemId": 53, "score": 18.0}, {"rubricItemId": 54, "score": 4.0}]}', 82.00, '完成度良好，同意发布成绩。', 'APPROVED', '2026-12-05 21:36:00'),
(37, 2, 20.00, '{"items": [{"rubricItemId": 52, "score": 60.0}, {"rubricItemId": 53, "score": 18.0}, {"rubricItemId": 54, "score": 4.0}]}', 82.00, '完成度良好，同意发布成绩。', 'APPROVED', '2026-12-05 21:37:00'),
(38, 2, 20.00, '{"items": [{"rubricItemId": 55, "score": 60.0}, {"rubricItemId": 56, "score": 18.0}, {"rubricItemId": 57, "score": 4.0}]}', 82.00, '完成度良好，同意发布成绩。', 'APPROVED', '2026-12-05 21:38:00');

-- K. 成绩（student01 已发布 10 条 + teacher02 样本）
INSERT INTO grade
(assignment_id, student_id, submission_id, score, published, published_at) VALUES
(2, 3, 16, 85.00, 1, '2026-12-05 21:30:00'),
(9, 3, 17, 85.00, 1, '2026-12-05 21:30:00'),
(13, 3, 18, 85.00, 1, '2026-12-05 21:30:00'),
(14, 3, 19, 85.00, 1, '2026-12-05 21:30:00'),
(15, 3, 20, 85.00, 1, '2026-12-05 21:30:00'),
(16, 3, 21, 85.00, 1, '2026-12-05 21:30:00'),
(17, 3, 22, 85.00, 1, '2026-12-05 21:30:00'),
(8, 9, 33, 82.00, 1, '2026-12-05 21:40:00'),
(8, 10, 34, 82.00, 1, '2026-12-05 21:40:00'),
(10, 8, 35, 82.00, 1, '2026-12-05 21:40:00'),
(18, 8, 36, 82.00, 1, '2026-12-05 21:40:00'),
(18, 9, 37, 82.00, 1, '2026-12-05 21:40:00'),
(19, 8, 38, 82.00, 1, '2026-12-05 21:40:00');

-- 将 student01 在作业 7 的历史成绩标记为已发布，使其已发布成绩达到 10 条
UPDATE grade SET published = 1, published_at = '2026-12-05 21:50:00'
WHERE assignment_id = 7 AND student_id = 3;


