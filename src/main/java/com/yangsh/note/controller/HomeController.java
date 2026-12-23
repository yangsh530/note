package com.yangsh.note.controller;

import com.yangsh.note.model.Note;
import com.yangsh.note.model.PageResult;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final NoteService noteService;
    private final CategoryService categoryService;

    @GetMapping("/")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(defaultValue = "1") int page,
                       Model model) {
        PageResult<Note> notePage = noteService.search(keyword, categoryId, page);
        model.addAttribute("notes", notePage.getItems());
        model.addAttribute("page", notePage);
        model.addAttribute("categoryTree", categoryService.tree());
        model.addAttribute("categoryFlat", categoryService.flatTree());
        model.addAttribute("keyword", keyword == null ? "" : keyword.trim());
        model.addAttribute("selectedCategoryId", categoryId);
        return "list";
    }
}
