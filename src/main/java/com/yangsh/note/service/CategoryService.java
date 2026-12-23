package com.yangsh.note.service;

import com.yangsh.note.mapper.CategoryMapper;
import com.yangsh.note.mapper.NoteMapper;
import com.yangsh.note.model.Category;
import com.yangsh.note.model.PageResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private static final int MAX_NAME_LENGTH = 50;
    private static final int PAGE_SIZE = 20;
    private static final String DEFAULT_COLOR = "#6366f1";
    private static final String[] PALETTE = {
            DEFAULT_COLOR, "#06b6d4", "#10b981", "#f59e0b", "#ec4899", "#8b5cf6"
    };

    private final CategoryMapper categoryMapper;
    private final NoteMapper noteMapper;

    public Long create(String name, Long parentId) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("分类名称不能为空");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("分类名称最长 50 字");
        }
        if (parentId != null && categoryMapper.findById(parentId) == null) {
            throw new IllegalArgumentException("父分类不存在：" + parentId);
        }
        List<Category> all = categoryMapper.findAll();
        boolean exists = all.stream().anyMatch(c -> trimmed.equals(c.getName()));
        if (exists) {
            throw new IllegalArgumentException("分类已存在：" + trimmed);
        }
        Category category = new Category();
        category.setName(trimmed);
        category.setParentId(parentId);
        category.setSortOrder(nextSortOrder(all, parentId));
        category.setColor(PALETTE[Math.floorMod(all.size(), PALETTE.length)]);
        categoryMapper.insert(category);
        return category.getId();
    }

    public void delete(Long id) {
        Category category = categoryMapper.findById(id);
        if (category == null) {
            throw new IllegalArgumentException("分类不存在：" + id);
        }
        if (noteMapper.countByCategoryId(id) > 0) {
            throw new IllegalArgumentException("分类「" + category.getName() + "」下仍有笔记，无法删除");
        }
        if (categoryMapper.countByParentId(id) > 0) {
            throw new IllegalArgumentException("分类「" + category.getName() + "」存在子分类，请先删除子分类");
        }
        categoryMapper.deleteById(id);
    }

    /** 分类管理树形列表：按名称过滤，并保留匹配节点的祖先层级。 */
    public List<Category> managerTree(String keyword) {
        List<Category> roots = buildRoots();
        String trimmed = keyword == null ? "" : keyword.trim();
        if (trimmed.isEmpty()) {
            return roots;
        }
        return filterTree(roots, trimmed.toLowerCase(Locale.ROOT));
    }

    /** 分类管理列表：按名称模糊搜索，每页 20 条（保留给分页场景）。 */
    public PageResult<Category> search(String keyword, int page) {
        String trimmed = keyword == null ? null : keyword.trim();
        if (trimmed != null && trimmed.isEmpty()) {
            trimmed = null;
        }
        int currentPage = Math.max(page, 1);
        long total = categoryMapper.countSearch(trimmed);
        List<Category> items = categoryMapper.searchPage(trimmed, (currentPage - 1) * PAGE_SIZE, PAGE_SIZE);
        for (Category category : items) {
            category.setNoteCount(noteMapper.countActiveByCategoryId(category.getId()));
            category.setDeletable(noteMapper.countByCategoryId(category.getId()) == 0
                    && categoryMapper.countByParentId(category.getId()) == 0);
        }
        return new PageResult<>(items, total, currentPage, PAGE_SIZE);
    }

    /** 嵌套分类树（根节点列表），并计算每个分类是否可删除。 */
    public List<Category> tree() {
        return buildRoots();
    }

    /** 同级分类上移 / 下移。 */
    public void move(Long id, String direction) {
        Category target = categoryMapper.findById(id);
        if (target == null) {
            throw new IllegalArgumentException("分类不存在：" + id);
        }
        String normalized = direction == null ? "" : direction.trim().toLowerCase(Locale.ROOT);
        if (!"up".equals(normalized) && !"down".equals(normalized)) {
            throw new IllegalArgumentException("排序方向无效");
        }

        List<Category> siblings = categoryMapper.findAll().stream()
                .filter(c -> Objects.equals(target.getParentId(), c.getParentId()))
                .sorted(Comparator.comparingInt(this::sortOrder).thenComparing(Category::getId))
                .collect(Collectors.toList());
        int index = -1;
        for (int i = 0; i < siblings.size(); i++) {
            if (id.equals(siblings.get(i).getId())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new IllegalArgumentException("分类不存在：" + id);
        }

        int newIndex = "up".equals(normalized) ? index - 1 : index + 1;
        if (newIndex < 0 || newIndex >= siblings.size()) {
            throw new IllegalArgumentException("up".equals(normalized) ? "已经在最前面" : "已经在最后面");
        }

        Collections.swap(siblings, index, newIndex);
        for (int i = 0; i < siblings.size(); i++) {
            categoryMapper.updateSortOrder(siblings.get(i).getId(), i);
        }
    }

    /** 更新分类圆点颜色。 */
    public void updateColor(Long id, String color) {
        if (categoryMapper.findById(id) == null) {
            throw new IllegalArgumentException("分类不存在：" + id);
        }
        categoryMapper.updateColor(id, normalizeColor(color));
    }

    /** 扁平化树（深度优先），displayName 带层级缩进，供下拉框使用 */
    public List<Category> flatTree() {
        List<Category> flat = new ArrayList<>();
        for (Category root : tree()) {
            flatten(root, 0, flat);
        }
        return flat;
    }

    public List<Category> findAll() {
        return categoryMapper.findAll();
    }

    public boolean exists(Long id) {
        return id != null && categoryMapper.findById(id) != null;
    }

    private List<Category> buildRoots() {
        List<Category> all = categoryMapper.findAll();
        Map<Long, List<Category>> childrenByParent = all.stream()
                .filter(c -> c.getParentId() != null)
                .collect(Collectors.groupingBy(Category::getParentId));
        for (Category c : all) {
            List<Category> children = childrenByParent.getOrDefault(c.getId(), new ArrayList<>());
            children.sort(Comparator.comparingInt(this::sortOrder).thenComparing(Category::getId));
            setMoveFlags(children);
            c.setChildren(children);
            c.setNoteCount(noteMapper.countActiveByCategoryId(c.getId()));
            c.setDeletable(children.isEmpty() && noteMapper.countByCategoryId(c.getId()) == 0);
        }
        List<Category> roots = all.stream()
                .filter(c -> c.getParentId() == null || !containsId(all, c.getParentId()))
                .sorted(Comparator.comparingInt(this::sortOrder).thenComparing(Category::getId))
                .collect(Collectors.toList());
        setMoveFlags(roots);
        return roots;
    }

    private void setMoveFlags(List<Category> siblings) {
        for (int i = 0; i < siblings.size(); i++) {
            siblings.get(i).setCanMoveUp(i > 0);
            siblings.get(i).setCanMoveDown(i < siblings.size() - 1);
        }
    }

    private int sortOrder(Category category) {
        return category.getSortOrder() == null ? 0 : category.getSortOrder();
    }

    private int nextSortOrder(List<Category> all, Long parentId) {
        return all.stream()
                .filter(c -> Objects.equals(parentId, c.getParentId()))
                .mapToInt(this::sortOrder)
                .max()
                .orElse(-1) + 1;
    }

    private List<Category> filterTree(List<Category> nodes, String keyword) {
        List<Category> result = new ArrayList<>();
        for (Category node : nodes) {
            List<Category> filteredChildren = filterTree(node.getChildren(), keyword);
            boolean matches = node.getName() != null
                    && node.getName().toLowerCase(Locale.ROOT).contains(keyword);
            if (matches) {
                result.add(node);
            } else if (!filteredChildren.isEmpty()) {
                node.setChildren(filteredChildren);
                result.add(node);
            }
        }
        return result;
    }

    private void flatten(Category node, int depth, List<Category> out) {
        node.setDisplayName(depth == 0 ? node.getName() : indent(depth) + node.getName());
        out.add(node);
        for (Category child : node.getChildren()) {
            flatten(child, depth + 1, out);
        }
    }

    private String indent(int depth) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < depth; i++) {
            sb.append('　');
        }
        return sb.toString();
    }

    private boolean containsId(List<Category> all, Long id) {
        return all.stream().anyMatch(c -> id.equals(c.getId()));
    }

    private String normalizeColor(String color) {
        if (color == null || !color.trim().matches("^#[0-9a-fA-F]{6}$")) {
            throw new IllegalArgumentException("颜色格式不正确，请使用 #RRGGBB");
        }
        return color.trim().toLowerCase(Locale.ROOT);
    }
}
