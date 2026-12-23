package com.yangsh.note.service;

import com.yangsh.note.mapper.CategoryMapper;
import com.yangsh.note.mapper.NoteMapper;
import com.yangsh.note.model.Category;
import com.yangsh.note.model.ImportResult;
import com.yangsh.note.model.Note;
import com.yangsh.note.model.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Arrays;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock
    private NoteMapper noteMapper;

    @Mock
    private CategoryMapper categoryMapper;

    private NoteService noteService;

    @BeforeEach
    void setUp() {
        noteService = new NoteService(noteMapper, categoryMapper, new MarkdownRenderService());
    }

    private Category category(long id) {
        return category(id, null, "分类" + id);
    }

    private Category category(long id, Long parentId, String name) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        return category;
    }

    private Note note(long id, String title, String content) {
        return note(id, 1L, title, content);
    }

    private Note note(long id, Long categoryId, String title, String content) {
        Note note = new Note();
        note.setId(id);
        note.setCategoryId(categoryId);
        note.setTitle(title);
        note.setContent(content);
        return note;
    }

    private void stubInsertAssignsId(long generatedId) {
        doAnswer(invocation -> {
            invocation.getArgument(0, Note.class).setId(generatedId);
            return 1;
        }).when(noteMapper).insert(any(Note.class));
    }

    @Test
    void createReturnsGeneratedIdAndTrimsTitle() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        stubInsertAssignsId(100L);

        Long id = noteService.create(1L, "  Java 基础  ", "# Java");

        assertEquals(100L, id.longValue());
        ArgumentCaptor<Note> captor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper).insert(captor.capture());
        assertEquals("Java 基础", captor.getValue().getTitle());
        assertEquals("# Java", captor.getValue().getContent());
        assertEquals(1L, captor.getValue().getCategoryId().longValue());
    }

    @Test
    void createRejectsBlankTitle() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> noteService.create(1L, "   ", "内容"));
        assertEquals("标题不能为空", e.getMessage());
        verify(noteMapper, never()).insert(any(Note.class));
    }

    @Test
    void createRejectsOverlongTitle() {
        String longTitle = repeat('标', 201);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> noteService.create(1L, longTitle, "内容"));
        assertEquals("标题最长 200 字", e.getMessage());
    }

    @Test
    void createRejectsBlankContent() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> noteService.create(1L, "标题", "   "));
        assertEquals("内容不能为空", e.getMessage());
    }

    @Test
    void createRejectsMissingCategory() {
        when(categoryMapper.findById(9L)).thenReturn(null);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> noteService.create(9L, "标题", "内容"));
        assertEquals("分类不存在：9", e.getMessage());
    }

    @Test
    void getThrowsWhenNoteMissing() {
        when(noteMapper.findById(9L)).thenReturn(null);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> noteService.get(9L));
        assertEquals("笔记不存在：9", e.getMessage());
    }

    @Test
    void updateAppliesChanges() {
        Note existing = note(5L, "旧标题", "旧内容");
        when(noteMapper.findById(5L)).thenReturn(existing);
        when(categoryMapper.findById(2L)).thenReturn(category(2L));

        noteService.update(5L, 2L, "新标题", "新内容");

        verify(noteMapper).update(existing);
        assertEquals("新标题", existing.getTitle());
        assertEquals(2L, existing.getCategoryId().longValue());
        assertEquals("新内容", existing.getContent());
    }

    @Test
    void searchTrimsBlankKeywordAndReturnsFirstPage() {
        when(noteMapper.countSearch(isNull(), isNull())).thenReturn(21L);
        when(noteMapper.searchPage(isNull(), isNull(), eq(0), eq(20))).thenReturn(Collections.emptyList());

        PageResult<Note> result = noteService.search("   ", null, 1);

        assertThat(result.getItems()).isEmpty();
        assertEquals(21L, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(20, result.getSize());
        assertEquals(2, result.getTotalPages());
        verify(noteMapper).searchPage(null, null, 0, 20);
    }

    @Test
    void searchNormalizesInvalidPageToFirstPage() {
        when(noteMapper.countSearch("Java", null)).thenReturn(3L);
        when(noteMapper.searchPage("Java", null, 0, 20)).thenReturn(Collections.emptyList());

        PageResult<Note> result = noteService.search(" Java ", null, -1);

        assertEquals(1, result.getPage());
        assertEquals(3L, result.getTotal());
        verify(noteMapper).searchPage("Java", null, 0, 20);
    }

    @Test
    void searchUsesTwentyItemPages() {
        when(noteMapper.countSearch(null, 2L)).thenReturn(25L);
        when(noteMapper.searchPage(null, 2L, 20, 20)).thenReturn(Collections.emptyList());

        PageResult<Note> result = noteService.search(null, 2L, 2);

        assertEquals(25L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.hasPrevious());
        assertFalse(result.hasNext());
        verify(noteMapper).searchPage(null, 2L, 20, 20);
    }

    @Test
    void deleteMovesExistingNoteToRecycleBin() {
        when(noteMapper.findById(3L)).thenReturn(note(3L, "t", "c"));

        noteService.delete(3L);

        verify(noteMapper).softDelete(3L);
        verify(noteMapper, never()).deleteById(any(Long.class));
    }

    @Test
    void deleteRejectsNoteAlreadyInRecycleBin() {
        Note deleted = note(3L, "t", "c");
        deleted.setDeleted(true);
        when(noteMapper.findById(3L)).thenReturn(deleted);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> noteService.delete(3L));

        assertEquals("笔记已在回收站中，请先恢复：3", e.getMessage());
        verify(noteMapper, never()).softDelete(any(Long.class));
    }

    @Test
    void listDeletedReturnsDeletedNotes() {
        when(noteMapper.findDeleted()).thenReturn(Collections.emptyList());

        noteService.listDeleted();

        verify(noteMapper).findDeleted();
    }

    @Test
    void countDeletedReturnsMapperCount() {
        when(noteMapper.countDeleted()).thenReturn(4L);

        assertEquals(4L, noteService.countDeleted());

        verify(noteMapper).countDeleted();
    }

    @Test
    void findRecentByIdsReturnsEmptyForEmptyInput() {
        assertThat(noteService.findRecentByIds(Collections.emptyList())).isEmpty();

        verify(noteMapper, never()).findByIds(any());
    }

    @Test
    void findRecentByIdsLimitsInputToFive() {
        List<Long> ids = Arrays.asList(1L, 2L, 3L, 4L, 5L, 6L);
        when(noteMapper.findByIds(Arrays.asList(1L, 2L, 3L, 4L, 5L)))
                .thenReturn(Collections.emptyList());

        noteService.findRecentByIds(ids);

        verify(noteMapper).findByIds(Arrays.asList(1L, 2L, 3L, 4L, 5L));
    }

    @Test
    void findRecentByIdsPreservesCookieOrder() {
        Note first = note(1L, "第一篇", "内容");
        Note second = note(2L, "第二篇", "内容");
        when(noteMapper.findByIds(Arrays.asList(1L, 2L))).thenReturn(Arrays.asList(second, first));

        List<Note> result = noteService.findRecentByIds(Arrays.asList(1L, 2L));

        assertThat(result).containsExactly(first, second);
    }

    @Test
    void findRecentByIdsFiltersMissingNotes() {
        Note first = note(1L, "第一篇", "内容");
        when(noteMapper.findByIds(Arrays.asList(1L, 2L))).thenReturn(Collections.singletonList(first));

        assertThat(noteService.findRecentByIds(Arrays.asList(1L, 2L))).containsExactly(first);
    }

    @Test
    void restoreReturnsDeletedNote() {
        Note deleted = note(3L, "t", "c");
        deleted.setDeleted(true);
        when(noteMapper.findById(3L)).thenReturn(deleted);

        noteService.restore(3L);

        verify(noteMapper).restore(3L);
    }

    @Test
    void restoreRejectsActiveNote() {
        when(noteMapper.findById(3L)).thenReturn(note(3L, "t", "c"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> noteService.restore(3L));

        assertEquals("笔记不在回收站中：3", e.getMessage());
        verify(noteMapper, never()).restore(any(Long.class));
    }

    @Test
    void deletePermanentlyRemovesDeletedNote() {
        Note deleted = note(3L, "t", "c");
        deleted.setDeleted(true);
        when(noteMapper.findById(3L)).thenReturn(deleted);

        noteService.deletePermanently(3L);

        verify(noteMapper).deleteById(3L);
    }

    @Test
    void deletePermanentlyRejectsActiveNote() {
        when(noteMapper.findById(3L)).thenReturn(note(3L, "t", "c"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> noteService.deletePermanently(3L));

        assertEquals("笔记不在回收站中：3", e.getMessage());
        verify(noteMapper, never()).deleteById(any(Long.class));
    }

    @Test
    void importMarkdownFileCreatesNoteWithFilenameTitle() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        stubInsertAssignsId(7L);
        MockMultipartFile file = new MockMultipartFile("files", "Java 基础.md", "text/plain",
                "# Java".getBytes(StandardCharsets.UTF_8));

        ImportResult result = noteService.importFiles(Collections.singletonList(file), 1L);

        assertEquals(1, result.getImported());
        assertEquals(0, result.getSkipped());
        ArgumentCaptor<Note> captor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper).insert(captor.capture());
        assertEquals("Java 基础", captor.getValue().getTitle());
        assertEquals("# Java", captor.getValue().getContent());
    }

    @Test
    void importTxtUsesFilenameAsTitle() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        stubInsertAssignsId(1L);
        MockMultipartFile file = new MockMultipartFile("files", "study-notes.txt", "text/plain",
                "hello".getBytes(StandardCharsets.UTF_8));

        ImportResult result = noteService.importFiles(Collections.singletonList(file), 1L);

        assertEquals(1, result.getImported());
        ArgumentCaptor<Note> captor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper).insert(captor.capture());
        assertEquals("study-notes", captor.getValue().getTitle());
    }

    @Test
    void importUsesPathBasenameAsTitle() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        stubInsertAssignsId(1L);
        MockMultipartFile file = new MockMultipartFile("files", "C:\\docs\\a.md", "text/plain",
                "body".getBytes(StandardCharsets.UTF_8));

        ImportResult result = noteService.importFiles(Collections.singletonList(file), 1L);

        assertEquals(1, result.getImported());
        ArgumentCaptor<Note> captor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper).insert(captor.capture());
        assertEquals("a", captor.getValue().getTitle());
    }

    @Test
    void importSkipsUnsupportedExtension() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        MockMultipartFile file = new MockMultipartFile("files", "doc.pdf", "application/pdf",
                "x".getBytes(StandardCharsets.UTF_8));

        ImportResult result = noteService.importFiles(Collections.singletonList(file), 1L);

        assertEquals(0, result.getImported());
        assertEquals(1, result.getSkipped());
        verify(noteMapper, never()).insert(any(Note.class));
    }

    @Test
    void importSkipsEmptyFile() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        MockMultipartFile file = new MockMultipartFile("files", "empty.md", "text/plain", new byte[0]);

        ImportResult result = noteService.importFiles(Collections.singletonList(file), 1L);

        assertEquals(1, result.getSkipped());
        verify(noteMapper, never()).insert(any(Note.class));
    }

    @Test
    void importSkipsBlankContentFile() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        MockMultipartFile file = new MockMultipartFile("files", "blank.md", "text/plain",
                "   ".getBytes(StandardCharsets.UTF_8));

        ImportResult result = noteService.importFiles(Collections.singletonList(file), 1L);

        assertEquals(1, result.getSkipped());
        verify(noteMapper, never()).insert(any(Note.class));
    }

    @Test
    void importTruncatesOverlongTitle() {
        when(categoryMapper.findById(1L)).thenReturn(category(1L));
        stubInsertAssignsId(1L);
        String longName = repeat('a', 260) + ".md";
        MockMultipartFile file = new MockMultipartFile("files", longName, "text/plain",
                "body".getBytes(StandardCharsets.UTF_8));

        ImportResult result = noteService.importFiles(Collections.singletonList(file), 1L);

        assertEquals(1, result.getImported());
        ArgumentCaptor<Note> captor = ArgumentCaptor.forClass(Note.class);
        verify(noteMapper).insert(captor.capture());
        assertEquals(200, captor.getValue().getTitle().length());
    }

    @Test
    void exportZipWritesAllNotesWithSanitizedNames() throws Exception {
        when(noteMapper.search(null, null)).thenReturn(Arrays.asList(
                note(1L, "Java/并发", "first content"),
                note(2L, "中文 笔记", "second content")));
        when(categoryMapper.findAll()).thenReturn(Collections.singletonList(category(1L)));
        ByteArrayOutputStream bos = new ByteArrayOutputStream();

        noteService.exportZip(bos);

        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bos.toByteArray()), StandardCharsets.UTF_8)) {
            ZipEntry first = zis.getNextEntry();
            assertEquals("分类1/1_Java_并发.md", first.getName());
            assertEquals("first content", readAll(zis));
            ZipEntry second = zis.getNextEntry();
            assertEquals("分类1/2_中文 笔记.md", second.getName());
            assertEquals("second content", readAll(zis));
            assertNull(zis.getNextEntry());
        }
    }

    @Test
    void exportZipUsesNestedCategoryFolders() throws Exception {
        when(noteMapper.search(null, null)).thenReturn(Collections.singletonList(
                note(9L, 3L, "Java 笔记", "content")));
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(
                category(2L, null, "Java"),
                category(3L, 2L, "并发")));
        ByteArrayOutputStream bos = new ByteArrayOutputStream();

        noteService.exportZip(bos);

        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bos.toByteArray()), StandardCharsets.UTF_8)) {
            ZipEntry entry = zis.getNextEntry();
            assertEquals("Java/并发/9_Java 笔记.md", entry.getName());
            assertEquals("content", readAll(zis));
            assertNull(zis.getNextEntry());
        }
    }

    @Test
    void sanitizeFilenameReplacesIllegalChars() {
        assertEquals("a_b_c", NoteService.sanitizeFilename("a/b\\c"));
        assertEquals("a_b", NoteService.sanitizeFilename("a\tb"));
        assertEquals("note", NoteService.sanitizeFilename("note..."));
        assertEquals("untitled", NoteService.sanitizeFilename(""));
        assertEquals("untitled", NoteService.sanitizeFilename(null));
    }

    private static String repeat(char c, int count) {
        StringBuilder sb = new StringBuilder(count);
        for (int i = 0; i < count; i++) {
            sb.append(c);
        }
        return sb.toString();
    }

    private String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = in.read(buffer)) != -1) {
            out.write(buffer, 0, n);
        }
        return out.toString("UTF-8");
    }
}
