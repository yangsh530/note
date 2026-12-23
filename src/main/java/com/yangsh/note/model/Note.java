package com.yangsh.note.model;

import lombok.Data;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Data
public class Note {

    private static final DateTimeFormatter DISPLAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String title;
    private String content;
    private boolean deleted;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public String getUpdatedAtText() {
        return updatedAt == null ? "" : updatedAt.format(DISPLAY_FORMATTER);
    }

    public String getDeletedAtText() {
        return deletedAt == null ? "" : deletedAt.format(DISPLAY_FORMATTER);
    }
}
