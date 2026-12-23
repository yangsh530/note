package com.yangsh.note.controller;

import com.yangsh.note.form.NoteForm;
import com.yangsh.note.model.Note;
import com.yangsh.note.service.CategoryService;
import com.yangsh.note.service.MarkdownRenderService;
import com.yangsh.note.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.validation.Valid;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Controller
@RequestMapping("/notes")
@RequiredArgsConstructor
public class NoteController {

    private final NoteService noteService;
    private final CategoryService categoryService;
    private final MarkdownRenderService markdownRenderService;
    private final RecentNoteCookie recentNoteCookie;

    @GetMapping("/new")
    public String newNote(Model model) {
        addEditModel(model, new NoteForm(), "/notes", "新建笔记", "/");
        return "note-edit";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        Note note = noteService.get(id);
        NoteForm form = new NoteForm();
        form.setId(note.getId());
        form.setCategoryId(note.getCategoryId());
        form.setTitle(note.getTitle());
        form.setContent(note.getContent());
        addEditModel(model, form, "/notes/" + id, "编辑笔记", "/notes/" + id);
        return "note-edit";
    }

    @PostMapping
    public String create(@Valid NoteForm form, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            addEditModel(model, form, "/notes", "新建笔记", "/");
            return "note-edit";
        }
        noteService.create(form.getCategoryId(), form.getTitle(), form.getContent());
        return "redirect:/";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid NoteForm form, BindingResult bindingResult, Model model) {
        if (bindingResult.hasErrors()) {
            addEditModel(model, form, "/notes/" + id, "编辑笔记", "/notes/" + id);
            return "note-edit";
        }
        noteService.update(id, form.getCategoryId(), form.getTitle(), form.getContent());
        return "redirect:/notes/" + id;
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, Model model,
                       HttpServletRequest request, HttpServletResponse response) {
        Note note = noteService.get(id);
        model.addAttribute("note", note);
        model.addAttribute("renderedHtml", markdownRenderService.render(note.getContent()));
        recentNoteCookie.write(response, recentNoteCookie.push(recentNoteCookie.read(request), id));
        return "note-view";
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        Note note = noteService.get(id);
        String filename = noteService.downloadFileName(note);
        byte[] body = note.getContent().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(filename))
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(body.length)
                .body(body);
    }

    @GetMapping("/export")
    public ResponseEntity<StreamingResponseBody> exportAll() {
        StreamingResponseBody body = noteService::exportZip;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition("notes-export.zip"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(body);
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes,
                         HttpServletRequest request, HttpServletResponse response) {
        noteService.delete(id);
        removeFromRecent(request, response, id);
        redirectAttributes.addFlashAttribute("success", "笔记已移入回收站");
        return "redirect:/";
    }

    @GetMapping("/recycle-bin")
    public String recycleBin(Model model) {
        model.addAttribute("deletedNotes", noteService.listDeleted());
        return "recycle-bin";
    }

    @PostMapping("/{id}/restore")
    public String restore(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        noteService.restore(id);
        redirectAttributes.addFlashAttribute("success", "笔记已恢复");
        return "redirect:/notes/recycle-bin";
    }

    @PostMapping("/{id}/purge")
    public String purge(@PathVariable Long id, RedirectAttributes redirectAttributes,
                        HttpServletRequest request, HttpServletResponse response) {
        noteService.deletePermanently(id);
        removeFromRecent(request, response, id);
        redirectAttributes.addFlashAttribute("success", "笔记已彻底删除");
        return "redirect:/notes/recycle-bin";
    }

    private void removeFromRecent(HttpServletRequest request, HttpServletResponse response, Long id) {
        List<Long> recentIds = recentNoteCookie.read(request);
        List<Long> updatedIds = recentNoteCookie.remove(recentIds, id);
        if (!updatedIds.equals(recentIds)) {
            recentNoteCookie.write(response, updatedIds);
        }
    }

    private void addEditModel(Model model, NoteForm form, String actionUrl, String pageTitle, String backUrl) {
        model.addAttribute("noteForm", form);
        model.addAttribute("categories", categoryService.flatTree());
        model.addAttribute("actionUrl", actionUrl);
        model.addAttribute("backUrl", backUrl);
        model.addAttribute("pageTitle", pageTitle);
    }

    private String contentDisposition(String filename) {
        try {
            String encoded = URLEncoder.encode(filename, "UTF-8").replace("+", "%20");
            String fallback = filename.matches("\\A[\\x20-\\x7e]+\\z") ? filename : "note.md";
            return "attachment; filename=\"" + fallback + "\"; filename*=UTF-8''" + encoded;
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
