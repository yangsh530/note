package com.yangsh.note.service;

import com.yangsh.note.mapper.CategoryMapper;
import com.yangsh.note.mapper.NoteMapper;
import com.yangsh.note.model.Category;
import com.yangsh.note.model.ImportResult;
import com.yangsh.note.model.Note;
import com.yangsh.note.model.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class NoteService {

    private static final int MAX_TITLE_LENGTH = 200;
    private static final long MAX_IMPORT_FILE_SIZE = 20L * 1024 * 1024;
    private static final int PAGE_SIZE = 20;
    private static final int MAX_RECENT_NOTES = 5;

    private final NoteMapper noteMapper;
    private final CategoryMapper categoryMapper;
    private final MarkdownRenderService markdownRenderService;

    public Long create(Long categoryId, String title, String content) {
        validate(categoryId, title, content);
        requireCategory(categoryId);
        Note note = new Note();
        note.setCategoryId(categoryId);
        note.setTitle(title.trim());
        note.setContent(content);
        noteMapper.insert(note);
        return note.getId();
    }

    public void update(Long id, Long categoryId, String title, String content) {
        Note existing = getRequired(id);
        validate(categoryId, title, content);
        requireCategory(categoryId);
        existing.setCategoryId(categoryId);
        existing.setTitle(title.trim());
        existing.setContent(content);
        noteMapper.update(existing);
    }

    public Note get(Long id) {
        return getRequired(id);
    }

    public PageResult<Note> search(String keyword, Long categoryId, int page) {
        String trimmed = keyword == null ? null : keyword.trim();
        if (trimmed != null && trimmed.isEmpty()) {
            trimmed = null;
        }
        int currentPage = Math.max(page, 1);
        long total = noteMapper.countSearch(trimmed, categoryId);
        List<Note> notes = noteMapper.searchPage(
                trimmed, categoryId, (currentPage - 1) * PAGE_SIZE, PAGE_SIZE);
        return new PageResult<>(notes, total, currentPage, PAGE_SIZE);
    }

    public void delete(Long id) {
        getRequired(id);
        noteMapper.softDelete(id);
    }

    public List<Note> listDeleted() {
        return noteMapper.findDeleted();
    }

    public long countDeleted() {
        return noteMapper.countDeleted();
    }

    /** 按 Cookie 中的顺序返回最近预览笔记，自动过滤不存在或已删除的笔记。 */
    public List<Note> findRecentByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new ArrayList<>();
        }
        LinkedHashSet<Long> distinctIds = new LinkedHashSet<>();
        for (Long id : ids) {
            if (id != null) {
                distinctIds.add(id);
            }
        }
        List<Long> orderedIds = new ArrayList<>(distinctIds);
        if (orderedIds.size() > MAX_RECENT_NOTES) {
            orderedIds = orderedIds.subList(0, MAX_RECENT_NOTES);
        }
        if (orderedIds.isEmpty()) {
            return new ArrayList<>();
        }

        List<Note> notes = noteMapper.findByIds(orderedIds);
        Map<Long, Note> notesById = new HashMap<>();
        for (Note note : notes) {
            notesById.put(note.getId(), note);
        }
        List<Note> result = new ArrayList<>();
        for (Long id : orderedIds) {
            Note note = notesById.get(id);
            if (note != null) {
                result.add(note);
            }
        }
        return result;
    }

    public void restore(Long id) {
        getDeletedRequired(id);
        noteMapper.restore(id);
    }

    public void deletePermanently(Long id) {
        getDeletedRequired(id);
        noteMapper.deleteById(id);
    }

    public ImportResult importFiles(List<MultipartFile> files, Long categoryId) {
        requireCategory(categoryId);
        ImportResult result = new ImportResult();
        if (files == null || files.isEmpty()) {
            result.skipped("未选择文件");
            return result;
        }
        for (MultipartFile file : files) {
            String filename = file == null ? null : file.getOriginalFilename();
            if (file == null || file.isEmpty()) {
                result.skipped(displayName(filename) + "：文件为空");
                continue;
            }
            if (!isSupportedImport(filename)) {
                result.skipped(displayName(filename) + "：仅支持 .md/.markdown/.txt");
                continue;
            }
            if (file.getSize() > MAX_IMPORT_FILE_SIZE) {
                result.skipped(displayName(filename) + "：文件超过 20MB");
                continue;
            }
            try {
                String content = new String(file.getBytes(), StandardCharsets.UTF_8);
                create(categoryId, extractImportTitle(filename), content);
                result.imported();
            } catch (IOException e) {
                result.skipped(displayName(filename) + "：文件读取失败");
            } catch (IllegalArgumentException e) {
                result.skipped(displayName(filename) + "：" + e.getMessage());
            }
        }
        return result;
    }

    public void exportZip(OutputStream out) {
        List<Note> notes = noteMapper.search(null, null);
        Map<Long, String> categoryPaths = categoryPaths();
        try (ZipOutputStream zip = new ZipOutputStream(out, StandardCharsets.UTF_8)) {
            for (Note note : notes) {
                zip.putNextEntry(new ZipEntry(zipEntryName(note, categoryPaths)));
                zip.write(note.getContent().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        } catch (IOException e) {
            throw new UncheckedIOException("导出 ZIP 失败", e);
        }
    }

    public String downloadFileName(Note note) {
        return sanitizeFilename(note.getTitle()) + ".md";
    }

    public String zipEntryName(Note note) {
        return zipEntryName(note, Collections.emptyMap());
    }

    private String zipEntryName(Note note, Map<Long, String> categoryPaths) {
        String categoryPath = categoryPaths.getOrDefault(note.getCategoryId(), "未分类");
        return categoryPath + "/" + note.getId() + "_" + sanitizeFilename(note.getTitle()) + ".md";
    }

    private Map<Long, String> categoryPaths() {
        Map<Long, Category> categoriesById = new HashMap<>();
        for (Category category : categoryMapper.findAll()) {
            categoriesById.put(category.getId(), category);
        }

        Map<Long, String> paths = new HashMap<>();
        for (Category category : categoriesById.values()) {
            Deque<String> pathSegments = new ArrayDeque<>();
            Set<Long> visited = new HashSet<>();
            Category current = category;
            while (current != null && visited.add(current.getId())) {
                pathSegments.addFirst(sanitizeFilename(current.getName()));
                current = current.getParentId() == null ? null : categoriesById.get(current.getParentId());
            }
            paths.put(category.getId(), String.join("/", pathSegments));
        }
        return paths;
    }

    public static String sanitizeFilename(String raw) {
        String cleaned = raw == null ? "" : raw.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        while (cleaned.endsWith(".") || cleaned.endsWith(" ")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1);
        }
        if (cleaned.length() > 100) {
            cleaned = cleaned.substring(0, 100);
        }
        return cleaned.isEmpty() ? "untitled" : cleaned;
    }

    private void validate(Long categoryId, String title, String content) {
        if (categoryId == null) {
            throw new IllegalArgumentException("请选择分类");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("标题不能为空");
        }
        if (title.trim().length() > MAX_TITLE_LENGTH) {
            throw new IllegalArgumentException("标题最长 200 字");
        }
        if (content == null || content.trim().isEmpty()) {
            throw new IllegalArgumentException("内容不能为空");
        }
    }

    private void requireCategory(Long categoryId) {
        Category category = categoryId == null ? null : categoryMapper.findById(categoryId);
        if (category == null) {
            throw new IllegalArgumentException("分类不存在：" + categoryId);
        }
    }

    private Note getRequired(Long id) {
        Note note = findNote(id);
        if (note.isDeleted()) {
            throw new IllegalArgumentException("笔记已在回收站中，请先恢复：" + id);
        }
        return note;
    }

    private Note getDeletedRequired(Long id) {
        Note note = findNote(id);
        if (!note.isDeleted()) {
            throw new IllegalArgumentException("笔记不在回收站中：" + id);
        }
        return note;
    }

    private Note findNote(Long id) {
        Note note = noteMapper.findById(id);
        if (note == null) {
            throw new IllegalArgumentException("笔记不存在：" + id);
        }
        return note;
    }

    private boolean isSupportedImport(String filename) {
        if (filename == null) {
            return false;
        }
        String lower = filename.toLowerCase(Locale.ROOT);
        return lower.endsWith(".md") || lower.endsWith(".markdown") || lower.endsWith(".txt");
    }

    private String extractImportTitle(String filename) {
        String name = filename == null ? "" : filename;
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            name = name.substring(0, dot);
        }
        String title = name.trim();
        if (title.isEmpty()) {
            title = "未命名笔记";
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            title = title.substring(0, MAX_TITLE_LENGTH);
        }
        return title;
    }

    private String displayName(String filename) {
        return filename == null || filename.isEmpty() ? "未知文件" : filename;
    }
}
