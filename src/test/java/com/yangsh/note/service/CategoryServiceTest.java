package com.yangsh.note.service;

import com.yangsh.note.mapper.CategoryMapper;
import com.yangsh.note.mapper.NoteMapper;
import com.yangsh.note.model.Category;
import com.yangsh.note.model.PageResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryMapper categoryMapper;

    @Mock
    private NoteMapper noteMapper;

    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryMapper, noteMapper);
    }

    private Category category(long id, Long parentId, String name) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName(name);
        category.setSortOrder(0);
        return category;
    }

    @Test
    void searchUsesPageSize20AndTrimsKeyword() {
        when(categoryMapper.countSearch("Java")).thenReturn(21L);
        when(categoryMapper.searchPage("Java", 20, 20)).thenReturn(Collections.emptyList());

        PageResult<Category> result = categoryService.search("  Java  ", 2);

        assertEquals(21L, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(20, result.getSize());
        verify(categoryMapper).searchPage("Java", 20, 20);
    }

    @Test
    void searchMarksEmptyCategoryDeletable() {
        Category category = category(3L, 1L, "Java");
        when(categoryMapper.countSearch(isNull())).thenReturn(1L);
        when(categoryMapper.searchPage(isNull(), eq(0), eq(20))).thenReturn(Collections.singletonList(category));
        when(noteMapper.countByCategoryId(3L)).thenReturn(0L);
        when(categoryMapper.countByParentId(3L)).thenReturn(0L);

        PageResult<Category> result = categoryService.search(null, 1);

        assertEquals(1, result.getItems().size());
        assertTrue(result.getItems().get(0).getDeletable());
        assertEquals(0L, result.getItems().get(0).getNoteCount().longValue());
    }

    @Test
    void searchMarksReferencedCategoryNotDeletable() {
        Category category = category(3L, 1L, "Java");
        when(categoryMapper.countSearch(isNull())).thenReturn(1L);
        when(categoryMapper.searchPage(isNull(), eq(0), eq(20))).thenReturn(Collections.singletonList(category));
        when(noteMapper.countByCategoryId(3L)).thenReturn(2L);

        PageResult<Category> result = categoryService.search("", 1);

        assertFalse(result.getItems().get(0).getDeletable());
    }

    @Test
    void createTrimsNameAndInsertsWithParent() {
        when(categoryMapper.findById(5L)).thenReturn(category(5L, null, "Java"));
        when(categoryMapper.findAll()).thenReturn(Collections.emptyList());
        doAnswer(invocation -> {
            invocation.getArgument(0, Category.class).setId(10L);
            return 1;
        }).when(categoryMapper).insert(any(Category.class));

        Long id = categoryService.create("  并发  ", 5L);

        assertEquals(10L, id.longValue());
        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryMapper).insert(captor.capture());
        assertEquals("并发", captor.getValue().getName());
        assertEquals(5L, captor.getValue().getParentId().longValue());
        assertEquals(0, captor.getValue().getSortOrder().intValue());
        assertEquals("#6366f1", captor.getValue().getColor());
    }

    @Test
    void createAssignsNextSortOrderAndPaletteColor() {
        Category sibling = category(2L, null, "已有");
        sibling.setSortOrder(5);
        when(categoryMapper.findAll()).thenReturn(Collections.singletonList(sibling));
        doAnswer(invocation -> {
            invocation.getArgument(0, Category.class).setId(10L);
            return 1;
        }).when(categoryMapper).insert(any(Category.class));

        categoryService.create("新分类", null);

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryMapper).insert(captor.capture());
        assertEquals(6, captor.getValue().getSortOrder().intValue());
        assertEquals("#06b6d4", captor.getValue().getColor());
    }

    @Test
    void createRejectsMissingParent() {
        when(categoryMapper.findById(9L)).thenReturn(null);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.create("子分类", 9L));
        assertEquals("父分类不存在：9", e.getMessage());
    }

    @Test
    void createRejectsDuplicateName() {
        Category existing = new Category();
        existing.setName("Java");
        when(categoryMapper.findAll()).thenReturn(Collections.singletonList(existing));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.create("Java", null));
        assertEquals("分类已存在：Java", e.getMessage());
    }

    @Test
    void createRejectsBlankName() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.create("   ", null));
        assertEquals("分类名称不能为空", e.getMessage());
    }

    @Test
    void treeBuildsNestedStructureWithDeletableFlags() {
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(
                category(2, null, "Java"),
                category(3, 2L, "并发"),
                category(4, null, "DB")));
        when(noteMapper.countByCategoryId(anyLong())).thenReturn(0L);

        List<Category> roots = categoryService.tree();

        assertEquals(2, roots.size());
        assertEquals("Java", roots.get(0).getName());
        assertEquals(1, roots.get(0).getChildren().size());
        assertEquals("并发", roots.get(0).getChildren().get(0).getName());
        assertEquals("DB", roots.get(1).getName());
        assertFalse(roots.get(0).getDeletable());
        assertTrue(roots.get(0).getChildren().get(0).getDeletable());
        assertTrue(roots.get(1).getDeletable());
    }

    @Test
    void treeSortsBySortOrderAndSetsMoveFlags() {
        Category c = category(1, null, "C");
        c.setSortOrder(2);
        Category a = category(2, null, "A");
        a.setSortOrder(0);
        Category b = category(3, null, "B");
        b.setSortOrder(1);
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(c, a, b));
        when(noteMapper.countByCategoryId(anyLong())).thenReturn(0L);

        List<Category> roots = categoryService.tree();

        assertEquals("A", roots.get(0).getName());
        assertEquals("B", roots.get(1).getName());
        assertEquals("C", roots.get(2).getName());
        assertFalse(roots.get(0).isCanMoveUp());
        assertTrue(roots.get(0).isCanMoveDown());
        assertFalse(roots.get(2).isCanMoveDown());
    }

    @Test
    void managerTreeFiltersAndKeepsAncestors() {
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(
                category(1, null, "Java"),
                category(2, 1L, "并发"),
                category(3, null, "DB")));
        when(noteMapper.countByCategoryId(anyLong())).thenReturn(0L);

        List<Category> roots = categoryService.managerTree("并发");

        assertEquals(1, roots.size());
        assertEquals("Java", roots.get(0).getName());
        assertEquals(1, roots.get(0).getChildren().size());
        assertEquals("并发", roots.get(0).getChildren().get(0).getName());
    }

    @Test
    void managerTreeKeepsChildrenWhenParentMatches() {
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(
                category(1, null, "Java"),
                category(2, 1L, "并发")));
        when(noteMapper.countByCategoryId(anyLong())).thenReturn(0L);

        List<Category> roots = categoryService.managerTree("Java");

        assertEquals(1, roots.size());
        assertEquals(1, roots.get(0).getChildren().size());
    }

    @Test
    void treeMarksReferencedCategoryAsNotDeletable() {
        when(categoryMapper.findAll()).thenReturn(Collections.singletonList(category(2, null, "Java")));
        when(noteMapper.countByCategoryId(2L)).thenReturn(1L);
        when(noteMapper.countActiveByCategoryId(2L)).thenReturn(1L);

        List<Category> roots = categoryService.tree();

        assertFalse(roots.get(0).getDeletable());
        assertEquals(1L, roots.get(0).getNoteCount());
    }

    @Test
    void treeCountsOnlyActiveNotesForDisplay() {
        when(categoryMapper.findAll()).thenReturn(Collections.singletonList(category(2, null, "Java")));
        when(noteMapper.countByCategoryId(2L)).thenReturn(3L);
        when(noteMapper.countActiveByCategoryId(2L)).thenReturn(2L);

        List<Category> roots = categoryService.tree();

        assertEquals(2L, roots.get(0).getNoteCount());
        assertFalse(roots.get(0).getDeletable());
    }

    @Test
    void searchCountsOnlyActiveNotesForDisplay() {
        Category category = category(3L, 1L, "Java");
        when(categoryMapper.countSearch(isNull())).thenReturn(1L);
        when(categoryMapper.searchPage(isNull(), eq(0), eq(20))).thenReturn(Collections.singletonList(category));
        when(noteMapper.countByCategoryId(3L)).thenReturn(3L);
        when(noteMapper.countActiveByCategoryId(3L)).thenReturn(2L);

        PageResult<Category> result = categoryService.search(null, 1);

        assertEquals(2L, result.getItems().get(0).getNoteCount());
        assertFalse(result.getItems().get(0).getDeletable());
    }

    @Test
    void treeDoesNotExposeZeroNoteCountsForDeletionDisplay() {
        when(categoryMapper.findAll()).thenReturn(Collections.singletonList(category(2, null, "Java")));
        when(noteMapper.countByCategoryId(2L)).thenReturn(0L);

        List<Category> roots = categoryService.tree();

        assertTrue(roots.get(0).getDeletable());
        assertEquals(0L, roots.get(0).getNoteCount());
    }

    @Test
    void treeTreatsOrphanAsRoot() {
        when(categoryMapper.findAll()).thenReturn(Collections.singletonList(category(3, 99L, "孤儿")));
        when(noteMapper.countByCategoryId(anyLong())).thenReturn(0L);

        List<Category> roots = categoryService.tree();

        assertEquals(1, roots.size());
        assertEquals("孤儿", roots.get(0).getName());
    }

    @Test
    void flatTreeRendersIndentedDisplayNamesInDfsOrder() {
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(
                category(2, null, "Java"),
                category(3, 2L, "并发"),
                category(5, 3L, "线程池"),
                category(4, null, "DB")));
        when(noteMapper.countByCategoryId(anyLong())).thenReturn(0L);

        List<Category> flat = categoryService.flatTree();

        assertEquals("Java", flat.get(0).getDisplayName());
        assertEquals("　并发", flat.get(1).getDisplayName());
        assertEquals("　　线程池", flat.get(2).getDisplayName());
        assertEquals("DB", flat.get(3).getDisplayName());
    }

    @Test
    void moveUpSwapsSiblingsAndPersistsOrder() {
        when(categoryMapper.findById(3L)).thenReturn(category(3, null, "B"));
        Category a = category(2, null, "A");
        a.setSortOrder(0);
        Category b = category(3, null, "B");
        b.setSortOrder(1);
        Category c = category(4, null, "C");
        c.setSortOrder(2);
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(a, b, c));

        categoryService.move(3L, "up");

        verify(categoryMapper).updateSortOrder(3L, 0);
        verify(categoryMapper).updateSortOrder(2L, 1);
        verify(categoryMapper).updateSortOrder(4L, 2);
    }

    @Test
    void moveRejectsFirstSibling() {
        when(categoryMapper.findById(2L)).thenReturn(category(2, null, "A"));
        Category a = category(2, null, "A");
        a.setSortOrder(0);
        Category b = category(3, null, "B");
        b.setSortOrder(1);
        when(categoryMapper.findAll()).thenReturn(Arrays.asList(a, b));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.move(2L, "up"));

        assertEquals("已经在最前面", e.getMessage());
        verify(categoryMapper, never()).updateSortOrder(anyLong(), anyInt());
    }

    @Test
    void updateColorNormalizesHex() {
        when(categoryMapper.findById(3L)).thenReturn(category(3, null, "Java"));

        categoryService.updateColor(3L, "#ABCDEF");

        verify(categoryMapper).updateColor(3L, "#abcdef");
    }

    @Test
    void updateColorRejectsInvalidValue() {
        when(categoryMapper.findById(3L)).thenReturn(category(3, null, "Java"));

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.updateColor(3L, "red"));

        assertEquals("颜色格式不正确，请使用 #RRGGBB", e.getMessage());
        verify(categoryMapper, never()).updateColor(anyLong(), any());
    }

    @Test
    void deleteRemovesUnreferencedCategory() {
        when(categoryMapper.findById(3L)).thenReturn(category(3, null, "临时"));
        when(noteMapper.countByCategoryId(3L)).thenReturn(0L);
        when(categoryMapper.countByParentId(3L)).thenReturn(0L);

        categoryService.delete(3L);

        verify(categoryMapper).deleteById(3L);
    }

    @Test
    void deleteRejectsWhenNotesExist() {
        when(categoryMapper.findById(2L)).thenReturn(category(2, null, "Java"));
        when(noteMapper.countByCategoryId(2L)).thenReturn(1L);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.delete(2L));
        assertEquals("分类「Java」下仍有笔记，无法删除", e.getMessage());
        verify(categoryMapper, org.mockito.Mockito.never()).deleteById(2L);
    }

    @Test
    void deleteRejectsWhenChildrenExist() {
        when(categoryMapper.findById(2L)).thenReturn(category(2, null, "Java"));
        when(noteMapper.countByCategoryId(2L)).thenReturn(0L);
        when(categoryMapper.countByParentId(2L)).thenReturn(1L);

        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.delete(2L));
        assertEquals("分类「Java」存在子分类，请先删除子分类", e.getMessage());
    }

    @Test
    void deleteRejectsMissingCategory() {
        when(categoryMapper.findById(9L)).thenReturn(null);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> categoryService.delete(9L));
        assertEquals("分类不存在：9", e.getMessage());
    }
}
