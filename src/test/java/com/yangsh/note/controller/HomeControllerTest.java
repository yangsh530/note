package com.yangsh.note.controller;

import com.yangsh.note.model.PageResult;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(controllers = HomeController.class)
class HomeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NoteService noteService;

    @MockBean
    private CategoryService categoryService;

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
