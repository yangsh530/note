package com.yangsh.note.controller;

import com.yangsh.note.model.Category;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.NoteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CategoryController.class)
class CategoryControllerTest {

    @MockBean
    private CategoryService categoryService;

    @MockBean
    private NoteService noteService;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void managerShowsFilteredTree() throws Exception {
        when(categoryService.managerTree("java")).thenReturn(Collections.singletonList(new Category()));
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/categories").param("keyword", "java"))
                .andExpect(status().isOk())
                .andExpect(view().name("category-manager"))
                .andExpect(model().attributeExists("categoryTree", "categoryFlat", "keyword"));

        verify(categoryService).managerTree("java");
    }

    @Test
    void managerDefaultsToEmptyKeyword() throws Exception {
        when(categoryService.managerTree("")).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(view().name("category-manager"));

        verify(categoryService).managerTree("");
    }

    @Test
    void managerRendersTopLevelOptionWithEmptyValue() throws Exception {
        when(categoryService.managerTree("")).thenReturn(Collections.emptyList());
        when(categoryService.flatTree()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/categories"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("顶级分类")))
                .andExpect(content().string(containsString("data-value=\"\"")));
    }

    @Test
    void createTopLevelWithEmptyParentId() throws Exception {
        mockMvc.perform(post("/categories")
                        .param("name", "编程相关")
                        .param("parentId", ""))
                .andExpect(status().is3xxRedirection());

        verify(categoryService).create("编程相关", null);
    }

    @Test
    void createTopLevelWithoutParentId() throws Exception {
        mockMvc.perform(post("/categories").param("name", "编程相关"))
                .andExpect(status().is3xxRedirection());

        verify(categoryService).create("编程相关", null);
    }

    @Test
    void createWithParentRedirectsToList() throws Exception {
        mockMvc.perform(post("/categories").param("name", "并发").param("parentId", "2"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/categories"))
                .andExpect(flash().attribute("success", "分类创建成功"));

        verify(categoryService).create("并发", 2L);
    }

    @Test
    void createDuplicateShowsFlashError() throws Exception {
        doThrow(new IllegalArgumentException("分类已存在：Java")).when(categoryService).create("Java", null);

        mockMvc.perform(post("/categories").param("name", "Java"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "分类已存在：Java"));
    }

    @Test
    void moveUpRedirectsToList() throws Exception {
        mockMvc.perform(post("/categories/3/move").param("direction", "up"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/categories"))
                .andExpect(flash().attribute("success", "分类顺序已更新"));

        verify(categoryService).move(3L, "up");
    }

    @Test
    void moveInvalidShowsFlashError() throws Exception {
        doThrow(new IllegalArgumentException("已经在最前面")).when(categoryService).move(3L, "up");

        mockMvc.perform(post("/categories/3/move").param("direction", "up"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "已经在最前面"));
    }

    @Test
    void colorUpdatesRedirectsToList() throws Exception {
        mockMvc.perform(post("/categories/3/color").param("color", "#123456"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/categories"))
                .andExpect(flash().attribute("success", "分类颜色已更新"));

        verify(categoryService).updateColor(3L, "#123456");
    }

    @Test
    void colorInvalidShowsFlashError() throws Exception {
        doThrow(new IllegalArgumentException("颜色格式不正确，请使用 #RRGGBB"))
                .when(categoryService).updateColor(3L, "red");

        mockMvc.perform(post("/categories/3/color").param("color", "red"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "颜色格式不正确，请使用 #RRGGBB"));
    }

    @Test
    void deleteRedirectsToList() throws Exception {
        mockMvc.perform(post("/categories/3/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/categories"))
                .andExpect(flash().attribute("success", "分类删除成功"));

        verify(categoryService).delete(3L);
    }

    @Test
    void deleteReferencedShowsFlashError() throws Exception {
        doThrow(new IllegalArgumentException("分类「Java」下仍有笔记，无法删除")).when(categoryService).delete(3L);

        mockMvc.perform(post("/categories/3/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("error", "分类「Java」下仍有笔记，无法删除"));
    }
}
