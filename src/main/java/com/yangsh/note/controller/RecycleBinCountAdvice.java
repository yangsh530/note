package com.yangsh.note.controller;

import com.yangsh.note.service.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 为所有页面注入回收站笔记数量，供顶部导航菜单展示。
 */
@ControllerAdvice
@RequiredArgsConstructor
public class RecycleBinCountAdvice {

    private final NoteService noteService;

    @ModelAttribute("recycleBinCount")
    public long recycleBinCount() {
        return noteService.countDeleted();
    }
}
