package com.yangsh.note.config;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;

/**
 * 为已存在的笔记表补充回收站字段。
 * 新库由 schema.sql 直接建出，此组件检测到字段缺失时才执行 ALTER，保证幂等。
 */
@Component
@RequiredArgsConstructor
public class NoteSchemaMigrator {

    private final JdbcTemplate jdbcTemplate;

    @PostConstruct
    void migrate() {
        addDeletedColumnIfMissing();
        addDeletedAtColumnIfMissing();
        addDeletedIndexIfMissing();
    }

    private void addDeletedColumnIfMissing() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'note' AND COLUMN_NAME = 'deleted'",
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE note "
                    + "ADD COLUMN deleted TINYINT(1) NOT NULL DEFAULT 0");
        }
    }

    private void addDeletedAtColumnIfMissing() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'note' AND COLUMN_NAME = 'deleted_at'",
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE note ADD COLUMN deleted_at DATETIME NULL");
        }
    }

    private void addDeletedIndexIfMissing() {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.STATISTICS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'note' AND INDEX_NAME = 'idx_note_deleted'",
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("ALTER TABLE note ADD KEY idx_note_deleted (deleted)");
        }
    }
}
