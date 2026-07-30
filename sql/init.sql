-- ============================================================
-- 菲比学Java - 数据库初始化脚本
-- 数据库：MySQL 8.0+
-- 说明：本脚本创建数据库、表结构，并初始化默认分类与默认管理员账号
-- 默认管理员：用户名 admin / 密码 lgt0913（BCrypt 加密）
-- ============================================================

DROP DATABASE IF EXISTS feibi_java;
CREATE DATABASE feibi_java DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE feibi_java;

-- ------------------------------------------------------------
-- 1. 分类表 category
--    parent_id=0 表示顶级分类；项目深挖题下的三个子分类 parent_id 指向项目深挖题
-- ------------------------------------------------------------
CREATE TABLE category (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    name        VARCHAR(64)  NOT NULL COMMENT '分类名称',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父分类ID，0表示顶级',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删 1已删',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_parent (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目分类表';

-- ------------------------------------------------------------
-- 2. 题目表 question
-- ------------------------------------------------------------
CREATE TABLE question (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '题目ID',
    category_id BIGINT        NOT NULL COMMENT '所属分类ID',
    title       VARCHAR(512)  NOT NULL COMMENT '题目内容',
    answer      TEXT          NULL COMMENT '参考答案（可选）',
    image_url   VARCHAR(255)  NULL COMMENT '题目配图URL（可选）',
    deleted     TINYINT       NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删 1已删',
    create_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题目表';

-- ------------------------------------------------------------
-- 3. 管理员表 admin_user
--    password 存放 BCrypt 加密结果
-- ------------------------------------------------------------
CREATE TABLE admin_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '管理员ID',
    username    VARCHAR(64)  NOT NULL COMMENT '登录用户名',
    password    VARCHAR(100) NOT NULL COMMENT '密码（BCrypt加密）',
    real_name   VARCHAR(64)  NULL COMMENT '真实姓名',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删 1已删',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员表';

-- ------------------------------------------------------------
-- 4. 管理员错题表 wrong_book
--    仅管理员错题集存数据库
-- ------------------------------------------------------------
CREATE TABLE wrong_book (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    admin_id    BIGINT   NOT NULL COMMENT '管理员ID',
    question_id BIGINT   NOT NULL COMMENT '题目ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_question (admin_id, question_id),
    KEY idx_admin (admin_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='管理员错题集';

-- ------------------------------------------------------------
-- 5. 游客错题表 wrong_book_guest
--    每位游客通过浏览器生成的 UUID 标识，数据存入数据库
--    超过 7 天无访问的游客错题由定时任务自动清理
-- ------------------------------------------------------------
CREATE TABLE wrong_book_guest (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    guest_uuid  VARCHAR(64)  NOT NULL COMMENT '游客唯一标识(UUID)',
    question_id BIGINT       NOT NULL COMMENT '题目ID',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    PRIMARY KEY (id),
    KEY idx_guest_uuid (guest_uuid),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='游客错题集';

-- ============================================================
-- 初始化数据：分类
-- 三大基础分类 + 项目深挖题的三个子分类
-- ============================================================
INSERT INTO category (id, name, parent_id, sort) VALUES
    (1, 'Java概念题',       0, 1),
    (2, '场景面试题',       0, 2),
    (3, '项目深挖题',       0, 3),
    (4, 'bug修复提问',      3, 1),
    (5, '项目设计思路提问', 3, 2),
    (6, '代码编写类面试题', 3, 3);

-- ============================================================
-- 初始化数据：示例题目（便于首次体验）
-- ============================================================
INSERT INTO question (category_id, title, answer) VALUES
    (1, '请说明 JVM 的运行时数据区域包含哪些部分？', '堆、方法区、虚拟机栈、本地方法栈、程序计数器。'),
    (1, 'HashMap 在 JDK1.8 中的底层实现是什么？', '数组 + 链表 + 红黑树，链表长度超过8且数组长度超过64时转红黑树。'),
    (2, '线上接口响应突然变慢，你会如何排查？', '查看监控、排查GC、数据库慢SQL、线程阻塞、依赖服务、网络等。'),
    (4, '某接口偶发 NullPointerException，如何定位？', '结合日志堆栈、空指针出现位置、数据流，增加空值校验与边界处理。'),
    (5, '请描述你项目中用户登录鉴权的整体设计思路。', '用户名密码校验通过后生成Token，后续请求携带Token进行鉴权。'),
    (6, '手写一个简单的双检锁单例模式。', 'private static volatile Singleton instance; 双重判断后创建实例。');

-- ============================================================
-- 初始化数据：默认管理员账号
-- 用户名：admin
-- 密码：lgt0913（BCrypt 加密，启动时自动验证）
-- ============================================================
INSERT INTO admin_user (id, username, password, real_name, status) VALUES
    (1, 'admin', '$2b$10$bJBnXCrtwt9gh5NYhvl78O0clW8fiZmduH1tNH65bU/O/8P/PuRzu', '超级管理员', 1);
