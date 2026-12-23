package com.yangsh.note.controller;

import com.yangsh.note.model.ImportResult;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class ImportController {

    private final NoteService noteService;
    private final CategoryService categoryService;

    @GetMapping("/import")
    public String page(Model model) {
        model.addAttribute("categories", categoryService.flatTree());
        return "import";
    }

    @PostMapping("/import")
    public String doImport(@RequestParam("files") List<MultipartFile> files,
                           @RequestParam Long categoryId,
                           RedirectAttributes redirectAttributes) {
        try {
            ImportResult result = noteService.importFiles(files, categoryId);
            redirectAttributes.addFlashAttribute("importResult", result);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/import";
    }
}
