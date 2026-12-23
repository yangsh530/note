package com.yangsh.note.form;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class NoteForm {

    private Long id;

    @NotBlank(message = "标题不能为空")
    @Size(max = 200, message = "标题最长 200 字")
    private String title;

    @NotNull(message = "请选择分类")
    private Long categoryId;

    @NotBlank(message = "内容不能为空")
    private String content;
}
