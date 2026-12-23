# 个人学习管理系统 MVP 实施方案

## 概要
构建一个本机运行的 Spring Boot Web 应用，用于个人学习笔记的 Markdown 管理。
第一版范围：笔记 CRUD、分类筛选、标题/正文搜索、分栏实时预览、`.md/.txt` 批量导入、
单篇下载与全量 ZIP 导出。单用户、无登录，数据落 MySQL。

## 技术方案与数据模型
- 技术栈：Java 8 + Spring Boot 2.7.18 + Maven 单模块；Thymeleaf 服务端渲染 + 原生 JS/CSS（无前端构建）；MyBatis 2.3.2（XML Mapper）；MySQL Connector/J 9.5.0；Markdown 渲染用 flexmark 0.62.2（GFM 表格/围栏代码）。
- 配置：监听 127.0.0.1:7070；数据源从环境变量读取（DB_USERNAME 默认 root、DB_PASSWORD 默认空，密码不落代码）；启动时执行 sql/schema.sql（CREATE TABLE IF NOT EXISTS + INSERT IGNORE 默认分类「未分类」）；上传限制单文件 20MB。
- 表结构（utf8mb4）：
  - category：id、name（唯一）、sort_order、created_at
  - note：id、category_id、title（≤200）、content（MEDIUMTEXT）、created_at、updated_at；索引 category_id、updated_at
- 分层：com.yangsh.note 下 controller / service / mapper，模板放 templates/，静态资源放 static/。

## 功能与接口
- 列表页 GET /：keyword + categoryId 可组合筛选，按 updated_at 倒序；展示标题、分类、更新时间及操作（查看/编辑/下载/删除）；含「新建笔记」「导入」「导出 ZIP」「新建分类」入口。
- 新建/编辑：GET /notes/new、GET /notes/{id}/edit、POST /notes、POST /notes/{id}；标题必填 ≤200、内容必填；保存后跳转。
- 实时预览：编辑页左编辑右预览，输入防抖 300ms 调 POST /api/preview（text/plain 入参，返回渲染 HTML 片段）；详情页 GET /notes/{id} 复用同一渲染器；渲染开启原始 HTML 转义防 XSS。
- 导入：GET /import + POST /import（multipart 多文件 + 目标分类）；仅接受 .md/.markdown/.txt，UTF-8 读取，标题取文件名去扩展名；返回成功/跳过数量与原因。
- 下载：GET /notes/{id}/download 输出 {title}.md（文件名非法字符替换为 _，UTF-8 filename*）；GET /notes/export 以 ZipOutputStream 打包全部笔记，条目名 {id}_{title}.md。
- 删除：POST /notes/{id}/delete，前端二次确认，物理删除。
- 分类：MVP 仅支持创建，不支持重命名/删除。

## 测试计划
- 单元测试（mvn test）：
  - 渲染服务：标题/列表/表格/代码块/中文、原始 HTML 被转义
  - NoteService（Mockito）：创建、更新、搜索条件、导入标题生成、ZIP 条目名清洗
  - Controller（MockMvc）：列表筛选、保存校验、预览接口、下载响应头、导入 multipart、删除
- 构建与冒烟：mvn -DskipTests package 通过；mvn spring-boot:run 启动后用 curl/浏览器完成端到端冒烟。
- 验收清单：新建分类与笔记 → 编辑页实时预览 → 导入多文件及非法扩展名拦截 → 单篇下载（文件名/编码正确）→ 全量 ZIP 含全部笔记 → 搜索与分类筛选 → 删除生效 → 重启后数据仍在。

## 假设与默认
- 单用户本机使用，无登录与权限控制，仅绑定 127.0.0.1。
- 需提前创建数据库：CREATE DATABASE IF NOT EXISTS note DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
- 数据库连接信息由用户直接配置在 application.yml（用户选择的方式）；如需更安全可改用环境变量 DB_USERNAME/DB_PASSWORD 注入。
- MVP 不含分页、标签、附件、版本历史、回收站、全文索引；笔记全量按更新时间倒序展示。

## 运行方式
1. 创建数据库（如尚未创建）：
   mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS note DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
2. 配置数据库账号：直接在 src/main/resources/application.yml 中填写 username/password（当前项目即采用此方式）；也可通过环境变量 DB_USERNAME/DB_PASSWORD 覆盖。
3. 启动：
   mvn spring-boot:run
4. 浏览器访问 http://127.0.0.1:7070
5. 测试与打包：
   mvn test
   mvn -DskipTests package
