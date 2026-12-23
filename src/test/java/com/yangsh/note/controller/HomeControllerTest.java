package com.yangsh.note.controller;

import com.yangsh.note.model.Note;
import com.yangsh.note.model.PageResult;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import javax.servlet.http.Cookie;
import java.util.Arrays;
import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = HomeController.class)
@Import(RecentNoteCookie.class)
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NoteService noteService;

    @MockBean
    private CategoryService categoryService;

    private Note note(long id, String title, String categoryName) {
        Note note = new Note();
        note.setId(id);
        note.setTitle(title);
        note.setCategoryName(categoryName);
        return note;
    }

    @Test
    void listPageShowsAllNotes() throws Exception {
        when(noteService.search(isNull(), isNull(), eq(1)))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("list"))
                .andExpect(model().attributeExists("notes", "page", "keyword", "categoryTree", "categoryFlat"))
                .andExpect(model().attributeDoesNotExist("selectedCategoryId"));

        verify(noteService).search(null, null, 1);
    }

    @Test
    void listPageShowsRecycleBinCountInNav() throws Exception {
        when(noteService.search(isNull(), isNull(), eq(1)))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(noteService.countDeleted()).thenReturn(3L);
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("recycleBinCount", 3L))
                .andExpect(content().string(containsString("page-menu-count")))
                .andExpect(content().string(containsString(">3</span>")));

        verify(noteService).countDeleted();
    }

    @Test
    void listPageShowsRecentNotesInCookieOrder() throws Exception {
        Note first = note(2L, "第二篇", "Java");
        Note second = note(1L, "第一篇", "框架");
        when(noteService.search(isNull(), isNull(), eq(1)))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());
        when(noteService.findRecentByIds(Arrays.asList(2L, 1L)))
                .thenReturn(Arrays.asList(first, second));

        mockMvc.perform(get("/").cookie(new Cookie("recentNotes", "2-1")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("recentNotes", hasSize(2)))
                .andExpect(content().string(containsString("最近预览")))
                .andExpect(content().string(containsString("第二篇")))
                .andExpect(content().string(containsString("/notes/2")));
    }

    @Test
    void listPageShowsAtMostFiveRecentNotes() throws Exception {
        when(noteService.search(isNull(), isNull(), eq(1)))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());
        when(noteService.findRecentByIds(Arrays.asList(1L, 2L, 3L, 4L, 5L)))
                .thenReturn(Arrays.asList(
                        note(1L, "笔记1", "分类"),
                        note(2L, "笔记2", "分类"),
                        note(3L, "笔记3", "分类"),
                        note(4L, "笔记4", "分类"),
                        note(5L, "笔记5", "分类")));

        mockMvc.perform(get("/").cookie(new Cookie("recentNotes", "1-2-3-4-5-6")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("recentNotes", hasSize(5)));
    }

    @Test
    void clearRecentNotesExpiresCookieAndRedirectsHome() throws Exception {
        mockMvc.perform(post("/recent-notes/clear").cookie(new Cookie("recentNotes", "1-2-3")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("success", "最近预览已清空"))
                .andExpect(header().string("Set-Cookie", containsString("recentNotes=")))
                .andExpect(header().string("Set-Cookie", containsString("Max-Age=0")));
    }

    @Test
    void listPageHidesRecentSectionWhenEmpty() throws Exception {
        when(noteService.search(isNull(), isNull(), eq(1)))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());
        when(noteService.findRecentByIds(Collections.emptyList())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("最近预览"))));
    }

    @Test
    void listPageRewritesCookieWithoutInvalidNotes() throws Exception {
        when(noteService.search(isNull(), isNull(), eq(1)))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());
        when(noteService.findRecentByIds(Arrays.asList(3L, 1L)))
                .thenReturn(Collections.singletonList(note(1L, "有效", "Java")));

        mockMvc.perform(get("/").cookie(new Cookie("recentNotes", "3-1")))
                .andExpect(status().isOk())
                .andExpect(cookie().value("recentNotes", "1"));
    }

    @Test
    void listPageDoesNotRewriteCookieWhenAllNotesValid() throws Exception {
        when(noteService.search(isNull(), isNull(), eq(1)))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());
        when(noteService.findRecentByIds(Collections.singletonList(1L)))
                .thenReturn(Collections.singletonList(note(1L, "有效", "Java")));

        mockMvc.perform(get("/").cookie(new Cookie("recentNotes", "1")))
                .andExpect(status().isOk())
                .andExpect(cookie().doesNotExist("recentNotes"));
    }

    @Test
    void listPassesKeywordAndCategoryToService() throws Exception {
        when(noteService.search("java", 2L, 1))
                .thenReturn(new PageResult<>(Collections.emptyList(), 0L, 1, 20));
        when(categoryService.tree()).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/").param("keyword", "java").param("categoryId", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("selectedCategoryId", 2L));

        verify(noteService).search("java", 2L, 1);
    }
}
