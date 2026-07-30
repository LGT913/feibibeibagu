# 菲比学Java

> 面向 Java 后端秋招八股背诵的刷题网站，前后端不分离（Thymeleaf），可快速部署到公网。

## 一、项目介绍

「菲比学Java」是一个轻量级 Java 后端面试八股刷题工具，支持分类刷题、错题集回顾、管理员后台管理题目、上传文件调用 DeepSeek 大模型自动生成面试题。

- **游客**：免登录浏览题库、刷题，错题集保存在浏览器 Cookie
- **管理员**：登录后管理题目/分类、上传图片素材、调用 AI 生成题目，错题集存入数据库

## 二、技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2.5 / Java 17 |
| 持久层 | MyBatis-Plus 3.5.5 / MySQL 8 |
| 模板引擎 | Thymeleaf（前后端不分离） |
| 安全 | Spring Security 6（BCrypt + CSRF + 权限控制） |
| 校验 | Jakarta Validation |
| HTML 清洗 | Jsoup（防 XSS） |
| 构建 | Maven |

## 三、项目结构

```
bagutiku/
├── pom.xml                          # Maven 依赖
├── sql/
│   └── init.sql                     # 数据库初始化脚本（含默认管理员）
├── 部署文档.md                       # Windows/Linux 部署教程
├── README.md
└── src/main/
    ├── java/com/feibi/java/
    │   ├── FeibiJavaApplication.java        # 启动类
    │   ├── config/                          # 配置类
    │   │   ├── SecurityConfig.java          # Spring Security
    │   │   ├── WebMvcConfig.java            # 静态资源映射
    │   │   ├── MybatisPlusConfig.java       # 分页插件
    │   │   ├── CorsConfig.java              # 跨域
    │   │   └── DataInitializer.java         # 默认管理员初始化
    │   ├── controller/                      # 控制器
    │   │   ├── IndexController.java         # 首页
    │   │   ├── QuizController.java          # 刷题
    │   │   ├── WrongBookController.java     # 错题集
    │   │   ├── LoginController.java         # 登录页
    │   │   ├── AdminController.java         # 后台页面
    │   │   ├── QuestionController.java      # 题目CRUD API
    │   │   ├── CategoryController.java      # 分类CRUD API
    │   │   ├── FileUploadController.java    # 文件上传 API
    │   │   └── AiGenerateController.java    # AI生成 API
    │   ├── service/                         # 业务层（接口+impl）
    │   ├── mapper/                          # MyBatis-Plus Mapper
    │   ├── entity/                          # 实体
    │   ├── dto/                             # 数据传输对象
    │   ├── common/                          # Result / Constants
    │   ├── exception/                       # 全局异常处理
    │   ├── security/                        # 安全用户/登录处理器
    │   └── util/                            # DeepSeek/Cookie/XSS 工具
    └── resources/
        ├── application.yml                  # 配置文件
        ├── logback-spring.xml               # 日志配置
        ├── static/css/style.css             # 样式
        ├── static/js/main.js                # 前端脚本
        └── templates/                       # Thymeleaf 模板
            ├── index.html / quiz.html / wrong-book.html / login.html / error.html
            ├── fragments/                   # 公共片段
            └── admin/                       # 后台页面
```

## 四、核心功能

1. **分类刷题**：三大基础分类（Java概念题、场景面试题、项目深挖题），项目深挖题下含 bug修复/项目设计/代码编写 三类细分
2. **刷题流程**：展示题目 → 【知道】直接下一题 / 【不知道】加入错题集后下一题
3. **错题集**：游客存 Cookie，管理员存数据库，支持移除、清空、错题刷题
4. **管理员后台**：题目增删改查（分页+关键词搜索）、分类树管理
5. **AI 生成题目**：上传 txt/md 文件 → DeepSeek 分析 → 自动生成结构化面试题入库
6. **图片素材**：图片上传，用于题目配图

## 五、快速启动

### 1. 准备环境
- JDK 17+
- Maven 3.6+
- MySQL 8.0+

### 2. 初始化数据库
```bash
mysql -u root -p < sql/init.sql
```

### 3. 修改配置
编辑 `src/main/resources/application.yml`，修改数据库连接：
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/feibi_java?...
    username: root
    password: your_password
```
并按需修改 `feibi.upload-path`（上传文件存储目录）。

### 4. （可选）配置 AI 功能
设置环境变量 `DEEPSEEK_API_KEY`（不配置则 AI 功能自动隐藏，不影响其他功能）。

### 5. 启动
```bash
mvn clean package
java -jar target/feibi-java.jar
```
访问 http://localhost:8080

### 6. 默认管理员
- 用户名：`admin`
- 密码：`lgt0913`
- 管理员密码已用 BCrypt 加密存储在 SQL 中。

## 六、安全说明

- 所有 `/admin/**` 与 `/api/admin/**` 接口强制要求 ADMIN 角色
- 密码 BCrypt 加密存储，CSRF 防护开启
- 文件上传：扩展名白名单 + 大小限制 + 文件名重命名 + 目录隔离
- 用户输入 Jsoup 清洗防 XSS，MyBatis-Plus 参数化防 SQL 注入
- 所有列表接口分页，单页最大 100 条
- DeepSeek 密钥仅从环境变量读取，绝不硬编码

## 七、部署

详见 [部署文档.md](部署文档.md)。

## 八、后续维护

- 新增题目：后台「题目管理」→ 新增；或上传文档用 AI 批量生成
- 新增分类：后台「分类管理」→ 新增（支持多级）
- 修改默认管理员密码：登录后台后通过数据库或后续扩展的修改密码接口
