package com.yangsh.note.controller;

import com.yangsh.note.model.Note;
import com.yangsh.note.model.PageResult;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final NoteService noteService;
    private final CategoryService categoryService;
    private final RecentNoteCookie recentNoteCookie;

    @GetMapping("/")
    public String list(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Long categoryId,
                       @RequestParam(defaultValue = "1") int page,
                       HttpServletRequest request,
                       HttpServletResponse response,
                       Model model) {
        PageResult<Note> notePage = noteService.search(keyword, categoryId, page);
        model.addAttribute("notes", notePage.getItems());
        model.addAttribute("page", notePage);
        model.addAttribute("categoryTree", categoryService.tree());
        model.addAttribute("categoryFlat", categoryService.flatTree());
        model.addAttribute("keyword", keyword == null ? "" : keyword.trim());
        model.addAttribute("selectedCategoryId", categoryId);

        List<Long> recentIds = recentNoteCookie.read(request);
        List<Note> recentNotes = noteService.findRecentByIds(recentIds);
        model.addAttribute("recentNotes", recentNotes);
        if (recentIds.size() != recentNotes.size()) {
            List<Long> validIds = new ArrayList<>();
            for (Note note : recentNotes) {
                validIds.add(note.getId());
            }
            recentNoteCookie.write(response, validIds);
        }
        return "list";
    }

    @PostMapping("/recent-notes/clear")
    public String clearRecentNotes(HttpServletResponse response, RedirectAttributes redirectAttributes) {
        recentNoteCookie.clear(response);
        redirectAttributes.addFlashAttribute("success", "最近预览已清空");
        return "redirect:/";
    }
}
