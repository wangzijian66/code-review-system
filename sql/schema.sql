-- ============================================================
-- 高校 Python 编程作业智能评阅系统
-- 数据库表结构（MySQL 8.4，utf8mb4）
-- 执行方式：mysql -u root -p < sql/schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS python_review
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE python_review;
SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS grade;
DROP TABLE IF EXISTS review_record;
DROP TABLE IF EXISTS ai_review;
DROP TABLE IF EXISTS run_result;
DROP TABLE IF EXISTS submission;
DROP TABLE IF EXISTS test_case;
DROP TABLE IF EXISTS rubric_item;
DROP TABLE IF EXISTS assignment;
DROP TABLE IF EXISTS course_class;
DROP TABLE IF EXISTS clazz;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS sys_user;
DROP TABLE IF EXISTS sys_role;
SET FOREIGN_KEY_CHECKS = 1;

-- 1. 角色表
CREATE TABLE sys_role (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(32)  NOT NULL COMMENT '角色编码：TEACHER / STUDENT',
    name        VARCHAR(64)  NOT NULL COMMENT '角色名称',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '角色表';

-- 2. 用户表（clazz_id 外键在 clazz 建表后补充）
CREATE TABLE sys_user (
    id             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username       VARCHAR(64)  NOT NULL COMMENT '登录名',
    password_hash  VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
    real_name      VARCHAR(64)  NOT NULL COMMENT '真实姓名',
    student_no     VARCHAR(32)  DEFAULT NULL COMMENT '学号；教师为空',
    role_id        BIGINT       NOT NULL COMMENT '角色 ID',
    clazz_id       BIGINT       DEFAULT NULL COMMENT '学生所属班级；教师为空',
    status         VARCHAR(16)  NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED / DISABLED',
    deleted        TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 正常、1 已删除',
    created_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_student_no (student_no),
    KEY idx_user_role (role_id),
    KEY idx_user_clazz (clazz_id),
    CONSTRAINT fk_user_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '用户表';

-- 3. 课程表
CREATE TABLE course (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    code         VARCHAR(32)   NOT NULL COMMENT '课程编码',
    name         VARCHAR(100)  NOT NULL COMMENT '课程名称',
    teacher_id   BIGINT        NOT NULL COMMENT '授课教师',
    description  VARCHAR(1000) DEFAULT NULL COMMENT '课程描述',
    status       VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / ARCHIVED',
    deleted      TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_code (code),
    KEY idx_course_teacher (teacher_id),
    CONSTRAINT fk_course_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '课程表';

-- 4. 班级表
CREATE TABLE clazz (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(32)  NOT NULL COMMENT '班级编码',
    name        VARCHAR(100) NOT NULL COMMENT '班级名称',
    grade       VARCHAR(16)  DEFAULT NULL COMMENT '年级，如 2023',
    teacher_id  BIGINT       NOT NULL COMMENT '负责教师',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_clazz_code (code),
    KEY idx_clazz_teacher (teacher_id),
    CONSTRAINT fk_clazz_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '班级表';

ALTER TABLE sys_user
    ADD CONSTRAINT fk_user_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
        ON DELETE RESTRICT ON UPDATE CASCADE;

-- 5. 课程-班级关联表
CREATE TABLE course_class (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    course_id   BIGINT   NOT NULL COMMENT '课程 ID',
    clazz_id    BIGINT   NOT NULL COMMENT '班级 ID',
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_course_class (course_id, clazz_id),
    KEY idx_course_class_clazz (clazz_id),
    CONSTRAINT fk_course_class_course FOREIGN KEY (course_id) REFERENCES course (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_course_class_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '课程-班级关联表';

-- 6. 作业表
CREATE TABLE assignment (
    id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    course_id    BIGINT        NOT NULL COMMENT '课程 ID',
    clazz_id     BIGINT        NOT NULL COMMENT '目标班级 ID',
    title        VARCHAR(200)  NOT NULL COMMENT '作业标题',
    description  TEXT          DEFAULT NULL COMMENT '题目描述',
    deadline     DATETIME      NOT NULL COMMENT '截止时间',
    total_score  DECIMAL(6, 2) NOT NULL COMMENT '作业总分',
    status       VARCHAR(16)   NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT / PUBLISHED / CLOSED',
    deleted      TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_assignment_course_status (course_id, status),
    KEY idx_assignment_clazz (clazz_id),
    KEY idx_assignment_deadline (deadline),
    KEY idx_assignment_created (created_at),
    CONSTRAINT fk_assignment_course FOREIGN KEY (course_id) REFERENCES course (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_assignment_clazz FOREIGN KEY (clazz_id) REFERENCES clazz (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '作业表';

-- 7. 评分点表
CREATE TABLE rubric_item (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    assignment_id  BIGINT        NOT NULL COMMENT '作业 ID',
    name           VARCHAR(100)  NOT NULL COMMENT '评分点名称',
    description    VARCHAR(500)  DEFAULT NULL COMMENT '评分说明',
    type           VARCHAR(16)   NOT NULL COMMENT 'FUNCTION / AI / MANUAL',
    score          DECIMAL(6, 2) NOT NULL COMMENT '分值',
    weight         DECIMAL(5, 4) NOT NULL DEFAULT 1.0000 COMMENT '已废弃，不参与计算',
    sort_order     INT           NOT NULL DEFAULT 0 COMMENT '排序',
    deleted        TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_rubric_assignment_sort (assignment_id, sort_order),
    CONSTRAINT fk_rubric_assignment FOREIGN KEY (assignment_id) REFERENCES assignment (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '评分点表';

-- 8. 测试用例表
CREATE TABLE test_case (
    id               BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    assignment_id    BIGINT        NOT NULL COMMENT '作业 ID',
    name             VARCHAR(100)  NOT NULL COMMENT '用例名称',
    input_data       TEXT          DEFAULT NULL COMMENT '标准输入',
    expected_output  TEXT          NOT NULL COMMENT '期望输出',
    score            DECIMAL(6, 2) NOT NULL COMMENT '用例分值',
    hidden           TINYINT       NOT NULL DEFAULT 0 COMMENT '是否隐藏：1 是、0 否',
    sort_order       INT           NOT NULL DEFAULT 0 COMMENT '排序',
    deleted          TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_test_case_assignment_sort (assignment_id, sort_order),
    CONSTRAINT fk_test_case_assignment FOREIGN KEY (assignment_id) REFERENCES assignment (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '测试用例表';

-- 9. 提交表
CREATE TABLE submission (
    id                BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    assignment_id     BIGINT        NOT NULL COMMENT '作业 ID',
    student_id        BIGINT        NOT NULL COMMENT '学生 ID',
    file_name         VARCHAR(255)  DEFAULT NULL COMMENT '文件名',
    source_code       MEDIUMTEXT    NOT NULL COMMENT '源码',
    attempt_no        INT           NOT NULL DEFAULT 1 COMMENT '第几次提交',
    status            VARCHAR(16)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / RUNNING / SUCCESS / FAILED',
    functional_score  DECIMAL(6, 2) DEFAULT NULL COMMENT '功能分',
    ai_score          DECIMAL(6, 2) DEFAULT NULL COMMENT 'AI 分',
    final_score       DECIMAL(6, 2) DEFAULT NULL COMMENT '最终分（复核后）',
    submitted_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
    judged_at         DATETIME      DEFAULT NULL COMMENT '判题完成时间',
    deleted           TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_submission_attempt (assignment_id, student_id, attempt_no),
    KEY idx_submission_student_time (student_id, submitted_at),
    KEY idx_submission_assignment_status (assignment_id, status),
    CONSTRAINT fk_submission_assignment FOREIGN KEY (assignment_id) REFERENCES assignment (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_submission_student FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '代码提交表';

-- 10. 单用例判题结果表
CREATE TABLE run_result (
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    submission_id  BIGINT      NOT NULL COMMENT '提交 ID',
    test_case_id   BIGINT      NOT NULL COMMENT '测试用例 ID',
    status         VARCHAR(16) NOT NULL COMMENT 'PASSED / FAILED / TIMEOUT / ERROR',
    actual_output  TEXT        DEFAULT NULL COMMENT '实际输出',
    error_message  TEXT        DEFAULT NULL COMMENT '错误信息',
    time_ms        INT         DEFAULT NULL COMMENT '耗时毫秒',
    memory_kb      INT         DEFAULT NULL COMMENT '内存峰值 KB',
    created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_run_result_submission (submission_id),
    KEY idx_run_result_test_case (test_case_id),
    CONSTRAINT fk_run_result_submission FOREIGN KEY (submission_id) REFERENCES submission (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_run_result_test_case FOREIGN KEY (test_case_id) REFERENCES test_case (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '单用例判题结果表';

-- 11. AI 评阅表
CREATE TABLE ai_review (
    id                 BIGINT         NOT NULL AUTO_INCREMENT COMMENT '主键',
    submission_id      BIGINT         NOT NULL COMMENT '提交 ID',
    model              VARCHAR(64)    NOT NULL COMMENT '模型名',
    prompt_tokens      INT            DEFAULT 0 COMMENT '输入 token',
    completion_tokens  INT            DEFAULT 0 COMMENT '输出 token',
    cost               DECIMAL(10, 6) DEFAULT 0 COMMENT '费用（元）',
    result_json        JSON           DEFAULT NULL COMMENT '结构化结果',
    confidence         DECIMAL(4, 3)  DEFAULT NULL COMMENT '置信度 0~1',
    risk_score         DECIMAL(4, 3)  DEFAULT NULL COMMENT '风险分 0~1',
    status             VARCHAR(16)    NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING / RUNNING / SUCCESS / FAILED',
    error_message      TEXT           DEFAULT NULL COMMENT '失败原因',
    created_at         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at         DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_ai_review_submission (submission_id),
    KEY idx_ai_review_status (status),
    KEY idx_ai_review_risk (risk_score),
    CONSTRAINT fk_ai_review_submission FOREIGN KEY (submission_id) REFERENCES submission (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = 'AI 评阅表';

-- 12. 教师复核表
CREATE TABLE review_record (
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    submission_id      BIGINT        NOT NULL COMMENT '提交 ID',
    teacher_id         BIGINT        NOT NULL COMMENT '复核教师',
    ai_score_snapshot  DECIMAL(6, 2) DEFAULT NULL COMMENT '复核时 AI 分快照',
    score_detail_json  JSON          DEFAULT NULL COMMENT '各评分点最终分数',
    final_score        DECIMAL(6, 2) NOT NULL COMMENT '最终总分',
    comment            TEXT          DEFAULT NULL COMMENT '教师评语',
    decision           VARCHAR(16)   NOT NULL COMMENT 'APPROVED / MODIFIED',
    created_at         DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '复核时间',
    PRIMARY KEY (id),
    KEY idx_review_submission_time (submission_id, created_at),
    KEY idx_review_teacher (teacher_id),
    CONSTRAINT fk_review_submission FOREIGN KEY (submission_id) REFERENCES submission (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_review_teacher FOREIGN KEY (teacher_id) REFERENCES sys_user (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '教师复核表';

-- 13. 成绩表
CREATE TABLE grade (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    assignment_id  BIGINT        NOT NULL COMMENT '作业 ID',
    student_id     BIGINT        NOT NULL COMMENT '学生 ID',
    submission_id  BIGINT        NOT NULL COMMENT '最终采用的提交 ID',
    score          DECIMAL(6, 2) NOT NULL COMMENT '最终成绩',
    published      TINYINT       NOT NULL DEFAULT 0 COMMENT '是否发布：0 否、1 是',
    published_at   DATETIME      DEFAULT NULL COMMENT '发布时间',
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_grade_assignment_student (assignment_id, student_id),
    KEY idx_grade_submission (submission_id),
    KEY idx_grade_published (published),
    CONSTRAINT fk_grade_assignment FOREIGN KEY (assignment_id) REFERENCES assignment (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_grade_student FOREIGN KEY (student_id) REFERENCES sys_user (id)
        ON DELETE RESTRICT ON UPDATE CASCADE,
    CONSTRAINT fk_grade_submission FOREIGN KEY (submission_id) REFERENCES submission (id)
        ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci COMMENT = '成绩表';
