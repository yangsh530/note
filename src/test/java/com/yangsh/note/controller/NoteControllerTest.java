package com.yangsh.note.controller;

import com.yangsh.note.model.Note;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.MarkdownRenderService;
import com.yangsh.note.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.servlet.http.Cookie;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.is;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.anyLong;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = NoteController.class)
@Import(RecentNoteCookie.class)
class NoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NoteService noteService;

    @MockBean
    private CategoryService categoryService;

    @MockBean
    private MarkdownRenderService markdownRenderService;

    private Note note(long id, String title, String content) {
        Note note = new Note();
        note.setId(id);
        note.setCategoryId(1L);
        note.setTitle(title);
        note.setContent(content);
        return note;
    }

    @Test
    void newNotePageShowsForm() throws Exception {
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/notes/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("note-edit"))
                .andExpect(model().attributeExists("noteForm", "categories", "actionUrl", "pageTitle"));
    }

    @Test
    void editPageLoadsNoteIntoForm() throws Exception {
        when(noteService.get(1L)).thenReturn(note(1L, "标题", "# 内容"));
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/notes/1/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("note-edit"))
                .andExpect(model().attribute("noteForm", hasProperty("title", is("标题"))));
    }

    @Test
    void createValidNoteRedirectsToList() throws Exception {
        mockMvc.perform(post("/notes")
                        .param("title", "新笔记")
                        .param("categoryId", "1")
                        .param("content", "内容"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"));

        verify(noteService).create(1L, "新笔记", "内容");
    }

    @Test
    void createRejectsBlankTitleWithValidationErrors() throws Exception {
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(post("/notes")
                        .param("title", "")
                        .param("categoryId", "1")
                        .param("content", "内容"))
                .andExpect(status().isOk())
                .andExpect(view().name("note-edit"))
                .andExpect(model().attributeHasFieldErrors("noteForm", "title"));

        verify(noteService, never()).create(anyLong(), any(), any());
    }

    @Test
    void updateValidNoteRedirectsToView() throws Exception {
        mockMvc.perform(post("/notes/1")
                        .param("title", "改后标题")
                        .param("categoryId", "2")
                        .param("content", "正文"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notes/1"));

        verify(noteService).update(1L, 2L, "改后标题", "正文");
    }

    @Test
    void viewPageRendersMarkdown() throws Exception {
        when(noteService.get(1L)).thenReturn(note(1L, "标题", "# 内容"));
        when(markdownRenderService.render("# 内容")).thenReturn("<h1>内容</h1>");

        mockMvc.perform(get("/notes/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("note-view"))
                .andExpect(model().attribute("renderedHtml", "<h1>内容</h1>"));
    }

    @Test
    void viewRecordsNoteInRecentCookie() throws Exception {
        when(noteService.get(1L)).thenReturn(note(1L, "标题", "# 内容"));
        when(markdownRenderService.render("# 内容")).thenReturn("<h1>内容</h1>");

        mockMvc.perform(get("/notes/1"))
                .andExpect(status().isOk())
                .andExpect(cookie().value("recentNotes", "1"));
    }

    @Test
    void viewMovesRepeatedNoteToHead() throws Exception {
        when(noteService.get(2L)).thenReturn(note(2L, "标题", "# 内容"));
        when(markdownRenderService.render("# 内容")).thenReturn("<h1>内容</h1>");

        mockMvc.perform(get("/notes/2").cookie(new Cookie("recentNotes", "1-2")))
                .andExpect(status().isOk())
                .andExpect(cookie().value("recentNotes", "2-1"));
    }

    @Test
    void viewKeepsAtMostFiveRecentNotes() throws Exception {
        when(noteService.get(6L)).thenReturn(note(6L, "标题", "# 内容"));
        when(markdownRenderService.render("# 内容")).thenReturn("<h1>内容</h1>");

        mockMvc.perform(get("/notes/6")
                        .cookie(new Cookie("recentNotes", "1-2-3-4-5")))
                .andExpect(status().isOk())
                .andExpect(cookie().value("recentNotes", "6-1-2-3-4"));
    }

    @Test
    void editPageDoesNotRecordRecentNote() throws Exception {
        when(noteService.get(1L)).thenReturn(note(1L, "标题", "# 内容"));
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/notes/1/edit").cookie(new Cookie("recentNotes", "5")))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("recentNotes"));
    }

    @Test
    void deleteRemovesNoteFromRecentCookie() throws Exception {
        mockMvc.perform(post("/notes/1/delete").cookie(new Cookie("recentNotes", "1-2-3")))
                .andExpect(status().is3xxRedirection())
                .andExpect(cookie().value("recentNotes", "2-3"));

        verify(noteService).delete(1L);
    }

    @Test
    void purgeRemovesNoteFromRecentCookie() throws Exception {
        mockMvc.perform(post("/notes/1/purge").cookie(new Cookie("recentNotes", "1-2-3")))
                .andExpect(status().is3xxRedirection())
                .andExpect(cookie().value("recentNotes", "2-3"));

        verify(noteService).deletePermanently(1L);
    }

    @Test
    void restoreDoesNotChangeRecentCookie() throws Exception {
        mockMvc.perform(post("/notes/1/restore").cookie(new Cookie("recentNotes", "2-3")))
                .andExpect(status().is3xxRedirection())
                .andExpect(cookie().doesNotExist("recentNotes"));

        verify(noteService).restore(1L);
    }

    @Test
    void downloadSetsAttachmentHeaderAndBody() throws Exception {
        Note note = note(1L, "测试 笔记", "hello 内容");
        when(noteService.get(1L)).thenReturn(note);
        when(noteService.downloadFileName(note)).thenReturn("测试_笔记.md");

        mockMvc.perform(get("/notes/1/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_OCTET_STREAM))
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("filename*=UTF-8''")))
                .andExpect(header().string("Content-Disposition",
                        containsString(URLEncoder.encode("测试_笔记.md", "UTF-8"))))
                .andExpect(content().bytes("hello 内容".getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void exportAllReturnsZipAttachment() throws Exception {
        MvcResult mvcResult = mockMvc.perform(get("/notes/export"))
                .andExpect(request().asyncStarted())
                .andExpect(header().string("Content-Disposition", containsString("notes-export.zip")))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_OCTET_STREAM))
                .andReturn();

        mockMvc.perform(asyncDispatch(mvcResult))
                .andExpect(status().isOk());
    }

    @Test
    void deleteRedirectsToList() throws Exception {
        mockMvc.perform(post("/notes/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("success", "笔记已移入回收站"));

        verify(noteService).delete(1L);
    }

    @Test
    void recycleBinPageListsDeletedNotes() throws Exception {
        Note deleted = note(1L, "已删除笔记", "# 内容");
        when(noteService.listDeleted()).thenReturn(Collections.singletonList(deleted));

        mockMvc.perform(get("/notes/recycle-bin"))
                .andExpect(status().isOk())
                .andExpect(view().name("recycle-bin"))
                .andExpect(model().attribute("deletedNotes", Collections.singletonList(deleted)))
                .andExpect(content().string(containsString("已删除笔记")))
                .andExpect(content().string(containsString("彻底删除")));
    }

    @Test
    void recycleBinPageShowsEmptyState() throws Exception {
        when(noteService.listDeleted()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/notes/recycle-bin"))
                .andExpect(status().isOk())
                .andExpect(view().name("recycle-bin"))
                .andExpect(content().string(containsString("回收站是空的")));
    }

    @Test
    void restoreRedirectsToRecycleBin() throws Exception {
        mockMvc.perform(post("/notes/1/restore"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notes/recycle-bin"))
                .andExpect(flash().attribute("success", "笔记已恢复"));

        verify(noteService).restore(1L);
    }

    @Test
    void purgeRedirectsToRecycleBin() throws Exception {
        mockMvc.perform(post("/notes/1/purge"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/notes/recycle-bin"))
                .andExpect(flash().attribute("success", "笔记已彻底删除"));

        verify(noteService).deletePermanently(1L);
    }
}
