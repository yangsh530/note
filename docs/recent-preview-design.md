# 最近预览笔记入口方案设计

> 状态：已实现  
> 更新日期：2026-12-23

## 1. 背景与目标

在学习笔记主页增加“最近预览”入口，方便快速回到刚看过的笔记。

目标：

- 主页侧边栏顶部展示最近预览的笔记。
- 最多保留 5 条，最新预览的排第一，超过 5 条淘汰最旧的。
- 支持清空操作：点击【清空】后清空全部最近预览记录。
- 点击条目跳转到笔记查看页。
- 只有进入笔记查看页才记录预览，其它页面和接口不记录。
- 笔记被删除后，从最近预览记录中移除。

## 2. 需求范围

### 2.1 记录范围

仅以下入口记录最近预览：

- 笔记查看页 `GET /notes/{id}`

以下入口不记录：

- 首页 `GET /`
- 新建页 `GET /notes/new`
- 编辑页 `GET /notes/{id}/edit`
- 实时预览接口 `POST /api/preview`
- 回收站页面及恢复、彻底删除操作
- 下载、导出

### 2.2 展示规则

- 位置：主页侧边栏顶部，位于“分类”列表之前。
- 数量：最多 5 条。
- 顺序：最新预览的笔记排第一。
- 内容：每条只显示笔记标题和分类名称，不显示预览时间。
- 空状态：没有最近预览记录时，隐藏整个“最近预览”区块。
- 跳转：点击条目进入 `GET /notes/{id}`。

### 2.3 删除规则

- 笔记被移入回收站（软删除）时，从最近预览记录中移除。
- 笔记被彻底删除时，从最近预览记录中移除。
- 恢复笔记不会自动重新加入最近预览，需再次进入查看页后重新记录。

## 3. 方案选型

| 方案 | 存储位置 | 结论 |
|---|---|---|
| localStorage | 浏览器本地 | 标题/分类可能过期，删除后记录易残留，依赖 JS，不采用 |
| Cookie + 服务端渲染 | Cookie 保存 5 个笔记 ID | 服务端渲染、数据实时、自动过滤已删除笔记、无需改表，采用 |
| 数据库表 | MySQL | 当前无用户体系，历史会变成全局数据，且需建表/迁移，不采用 |

最终采用 **Cookie + 服务端渲染**。

## 4. 详细设计

### 4.1 Cookie 设计

- Cookie 名：`recentNotes`
- Cookie 值：笔记 ID 使用 `-` 拼接，最新在前，例如 `12-7-3`
- 数量上限：5 个
- 生命周期：**仅当前会话**，不设置 `Max-Age`，浏览器关闭后失效
- 属性：
  - `Path=/`
  - `HttpOnly`
  - `SameSite=Lax`
- 解析规则：
  - 忽略非法值、空值、重复 ID
  - 超过 5 个时只保留前 5 个
  - Cookie 不存在时按空列表处理

### 4.2 记录流程

进入笔记查看页时：

1. 查询笔记并确认笔记未删除；
2. 渲染 `note-view` 页面；
3. 读取 `recentNotes` Cookie；
4. 移除当前笔记 ID（避免重复）；
5. 将当前笔记 ID 插入列表头部；
6. 截断为最多 5 条；
7. 将新的 ID 列表写回响应 Cookie。

### 4.3 删除时移除

- `POST /notes/{id}/delete`（软删除）：
  1. 执行软删除；
  2. 从 Cookie 中移除该笔记 ID；
  3. 写回 Cookie；
  4. 重定向首页。
- `POST /notes/{id}/purge`（彻底删除）：
  1. 执行彻底删除；
  2. 从 Cookie 中移除该笔记 ID；
  3. 写回 Cookie；
  4. 重定向回收站。
- `POST /notes/{id}/restore`（恢复）：
  - 不主动加入最近预览；
  - 后续再次进入查看页时按正常流程记录。

### 4.4 首页展示

`HomeController.list` 处理流程：

1. 读取 `recentNotes` Cookie；
2. 调用 `noteService.findRecentByIds(ids)` 批量查询；
3. 查询条件包含 `deleted = 0`，自动过滤回收站笔记；
4. 按 Cookie 中的 ID 顺序重新排序（MyBatis `IN` 查询不保证返回顺序）；
5. 将结果放入模型属性 `recentNotes`；
6. 侧边栏渲染最近预览区块；
7. 若查询后发现存在失效 ID，用有效 ID 回写 Cookie，避免失效记录占用 5 个名额。

### 4.5 UI 设计

侧边栏结构：

```text
┌──────────────────────┐
│ 最近预览      5  清空 │
│ ┌──────────────────┐ │
│ │ 📄 Java 并发      │ │
│ │    Java           │ │
│ ├──────────────────┤ │
│ │ 📄 Spring 事务    │ │
│ │    框架           │ │
│ └──────────────────┘ │
├──────────────────────┤
│ 分类                 │
│ ...                  │
└──────────────────────┘
```

- 区块标题：`最近预览`，右侧显示数量徽标和【清空】按钮。
- 点击【清空】会弹出二次确认，确认后清空全部最近预览记录。
- 每条：
  - 文件图标
  - 标题（单行省略）
  - 分类名称（小字、弱化颜色）
- 鼠标悬停：使用品牌色背景，标题变品牌色。
- 最多 5 条，列表设置最大高度并允许纵向滚动，避免挤压分类区域。
- 移动端：侧边栏在内容上方堆叠，最近预览区块保持完整宽度。
- 空列表：整个区块不渲染。

### 4.6 清空操作

- 入口：侧边栏“最近预览”标题右侧的【清空】按钮。
- 请求：`POST /recent-notes/clear`。
- 行为：
  1. 前端弹出二次确认；
  2. 服务端将 `recentNotes` Cookie 设置为立即过期（`Max-Age=0`）；
  3. 重定向回首页；
  4. 首页提示“最近预览已清空”，区块因无记录而隐藏。
- 不影响笔记数据本身，只清空浏览记录。

### 4.7 代码改动点

- `NoteMapper`
  - 新增 `List<Note> findByIds(@Param("ids") List<Long> ids)`；
  - XML 使用 `<foreach>` 批量查询，条件包含 `deleted = 0`。
- `NoteService`
  - 新增 `List<Note> findRecentByIds(List<Long> ids)`；
  - 空列表保护；
  - 按传入 ID 顺序返回；
  - 过滤查询不到的笔记。
- 新增 `RecentNoteCookie` 组件
  - `List<Long> read(HttpServletRequest request)`
  - `void write(HttpServletResponse response, List<Long> ids)`
  - `List<Long> push(List<Long> ids, Long id)`：去重、置顶、截断
  - `List<Long> remove(List<Long> ids, Long id)`
- `NoteController`
  - `view`：记录当前笔记到 Cookie；
  - `delete`：从 Cookie 移除；
  - `purge`：从 Cookie 移除；
  - `restore`：不写入 Cookie。
- `RecentNoteCookie`
  - 新增 `clear`：将 Cookie 设置为立即过期；
  - `MAX_SIZE` 调整为 5。
- `HomeController`
  - `list`：读取 Cookie，查询最近笔记，填充 `recentNotes`；
  - 可选：回写有效 ID；
  - 新增 `POST /recent-notes/clear`：清空 Cookie 并重定向首页。
- `list.html`
  - 侧边栏顶部新增“最近预览”区块；
  - 空列表时隐藏区块；
  - 标题右侧新增【清空】按钮，带二次确认。
- `style.css`
  - 最近预览区块、列表项、数量徽标、滚动容器样式；
  - 新增【清空】按钮样式；
  - 复用现有侧边栏配色、圆角、动效；
  - 补充移动端适配。

### 4.8 边界与异常

- Cookie 不存在：按空列表处理，首页不展示区块。
- Cookie 格式错误：忽略非法片段，不影响页面。
- Cookie 被禁用：功能自动降级为不展示，不报错。
- 笔记被编辑：首页查询最新标题和分类，不显示旧标题。
- 笔记被删除：首页查询自动过滤；删除接口同步移除 Cookie 记录。
- 多标签页：共享同一会话 Cookie，以最后一次查看为准。
- 会话结束：Cookie 失效，最近预览记录清空。
- 隐私：Cookie 只保存笔记 ID，不保存正文；`HttpOnly` 防止 JS 读取。

## 5. 测试方案

### 5.1 单元测试

- `RecentNoteCookieTest`
  - 正常解析 `12-7-3`
  - 忽略非法值、空值
  - 去重
  - 超过 5 个截断
  - `push` 置顶
  - `remove` 移除指定 ID
  - `clear` 将 Cookie 设置为 `Max-Age=0`
  - 写出的 Cookie 为会话级、`HttpOnly`、`SameSite=Lax`、`Path=/`
- `NoteServiceTest`
  - `findRecentByIds` 空列表返回空
  - 按传入顺序返回
  - 输入超过 5 个 ID 时只查询前 5 个
  - 查询不到的 ID 被过滤
  - 回收站笔记被过滤

### 5.2 Controller 测试

- `NoteControllerTest`
  - `GET /notes/1` 后 Cookie 为 `1`
  - 依次访问 `1 → 2 → 1`，Cookie 为 `1-2`
  - 访问 6 篇不同笔记，只保留最新 5 篇
  - `GET /notes/1/edit` 不更新 Cookie
  - `POST /notes/1/delete` 从 Cookie 移除 `1`
  - `POST /notes/1/purge` 从 Cookie 移除 `1`
  - `POST /notes/1/restore` 不写入 Cookie
- `HomeControllerTest`
  - Cookie 为 `2-1` 时，模型 `recentNotes` 顺序为 2、1
  - Cookie 超过 5 个时只展示 5 条
  - 已删除笔记不展示
  - Cookie 不存在时模型为空列表
  - Cookie 非法时模型为空列表
  - 首页模板在空列表时不渲染“最近预览”区块
  - `POST /recent-notes/clear` 将 Cookie 设为过期、重定向首页并提示成功

### 5.3 构建与冒烟

- `mvn test`
- `mvn -DskipTests package`
- 手工冒烟：
  1. 进入笔记查看页，返回首页，确认出现在“最近预览”顶部；
  2. 再次进入同一笔记，确认置顶且不重复；
  3. 连续查看 6 篇笔记，确认只保留最新 5 篇；
  4. 进入编辑页、回收站、实时预览，确认不记录；
  5. 删除笔记，确认从最近预览移除；
  6. 关闭并重新打开浏览器，确认会话 Cookie 已清空；
  7. 移动端检查侧边栏布局。

## 6. 验收标准

1. 笔记查看页是唯一记录入口。
2. 最近预览最多 5 条，最新在前。
3. 点击【清空】后，最近预览记录全部移除，区块隐藏。
4. 重复查看同一笔记只保留一条并置顶。
5. 点击最近预览条目能跳转到对应笔记查看页。
6. 笔记删除后不再出现在最近预览中。
7. 标题和分类始终展示最新数据。
8. 无记录时区块隐藏。
9. 侧边栏在桌面端和移动端均保持现有视觉风格。
10. Cookie 仅当前会话有效。
11. `mvn test` 与 `mvn package` 通过。

## 7. 实施步骤

1. 新增 `RecentNoteCookie` 组件及单元测试。
2. 新增 `NoteMapper.findByIds` 与 `NoteService.findRecentByIds`，补充服务层测试。
3. 修改 `NoteController` 的 `view`、`delete`、`purge`，补充 Controller 测试。
4. 修改 `HomeController.list`，新增 `POST /recent-notes/clear`，补充首页模型测试。
5. 修改 `list.html` 侧边栏（含【清空】按钮）和 `style.css` 样式。
6. 执行 `mvn test`、`mvn package`。
7. 按第 5.3 节完成手工冒烟。

## 8. 已确认决策

- 存储方案：Cookie + 服务端渲染。
- UI 位置：侧边栏顶部。
- 删除处理：删除后从最近预览记录中移除。
- 展示内容：仅标题 + 分类。
- 数量上限：5 条。
- Cookie 生命周期：仅当前会话。
- 清空操作：支持，清空前二次确认。
