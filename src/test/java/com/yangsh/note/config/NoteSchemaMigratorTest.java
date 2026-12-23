package com.yangsh.note.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteSchemaMigratorTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private NoteSchemaMigrator migrator;

    @Test
    void addsColumnsAndIndexWhenMissing() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class))).thenReturn(0);

        migrator.migrate();

        verify(jdbcTemplate, times(3)).execute(anyString());
    }

    @Test
    void skipsMigrationWhenSchemaIsUpToDate() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Integer.class))).thenReturn(1);

        migrator.migrate();

        verify(jdbcTemplate, never()).execute(anyString());
    }
}
