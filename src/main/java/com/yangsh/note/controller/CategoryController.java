package com.yangsh.note.controller;

import com.yangsh.note.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping("/categories")
    public String manager(@RequestParam(required = false) String keyword, Model model) {
        String trimmedKeyword = keyword == null ? "" : keyword.trim();
        model.addAttribute("categoryTree", categoryService.managerTree(trimmedKeyword));
        model.addAttribute("categoryFlat", categoryService.flatTree());
        model.addAttribute("keyword", trimmedKeyword);
        return "category-manager";
    }

    @PostMapping("/categories")
    public String create(@RequestParam String name,
                         @RequestParam(required = false) Long parentId,
                         @RequestParam(required = false) String keyword,
                         RedirectAttributes redirectAttributes) {
        try {
            categoryService.create(name, parentId);
            redirectAttributes.addFlashAttribute("success", "分类创建成功");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return managerRedirect(keyword, redirectAttributes);
    }

    @PostMapping("/categories/{id}/move")
    public String move(@PathVariable Long id,
                       @RequestParam String direction,
                       @RequestParam(required = false) String keyword,
                       RedirectAttributes redirectAttributes) {
        try {
            categoryService.move(id, direction);
            redirectAttributes.addFlashAttribute("success", "分类顺序已更新");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return managerRedirect(keyword, redirectAttributes);
    }

    @PostMapping("/categories/{id}/color")
    public String color(@PathVariable Long id,
                        @RequestParam String color,
                        @RequestParam(required = false) String keyword,
                        RedirectAttributes redirectAttributes) {
        try {
            categoryService.updateColor(id, color);
            redirectAttributes.addFlashAttribute("success", "分类颜色已更新");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return managerRedirect(keyword, redirectAttributes);
    }

    @PostMapping("/categories/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam(required = false) String keyword,
                         RedirectAttributes redirectAttributes) {
        try {
            categoryService.delete(id);
            redirectAttributes.addFlashAttribute("success", "分类删除成功");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return managerRedirect(keyword, redirectAttributes);
    }

    private String managerRedirect(String keyword, RedirectAttributes redirectAttributes) {
        String trimmedKeyword = keyword == null ? "" : keyword.trim();
        if (!trimmedKeyword.isEmpty()) {
            redirectAttributes.addAttribute("keyword", trimmedKeyword);
        }
        return "redirect:/categories";
    }
}
