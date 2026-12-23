package com.yangsh.note.config;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/**
 * 为已存在的分类表补充新字段。
 * 新库由 schema.sql 直接建出，此组件检测到字段缺失时才执行 ALTER，保证幂等。
 */
@Component
@RequiredArgsConstructor
public class CategorySchemaMigrator {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    void migrate() {
        addParentIdColumnIfMissing();
        addColorColumnIfMissing();
    }

    private void addParentIdColumnIfMissing() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'category' AND COLUMN_NAME = 'parent_id'",
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE category "
                    + "ADD COLUMN parent_id BIGINT NULL AFTER id, "
                    + "ADD KEY idx_category_parent (parent_id)");
        }
    }

    private void addColorColumnIfMissing() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'category' AND COLUMN_NAME = 'color'",
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE category "
                    + "ADD COLUMN color VARCHAR(20) NOT NULL DEFAULT '#6366f1' AFTER name");
            // 存量分类按当前 6 色调色板回填，保持现有视觉初始值
            jdbcTemplate.execute(
                    "UPDATE category SET color = CASE "
                            + "WHEN MOD(id, 6) = 1 THEN '#6366f1' "
                            + "WHEN MOD(id, 6) = 2 THEN '#06b6d4' "
                            + "WHEN MOD(id, 6) = 3 THEN '#10b981' "
                            + "WHEN MOD(id, 6) = 4 THEN '#f59e0b' "
                            + "WHEN MOD(id, 6) = 5 THEN '#ec4899' "
                            + "ELSE '#8b5cf6' END "
                            + "WHERE color = '#6366f1' OR color IS NULL");
        }
    }
}
