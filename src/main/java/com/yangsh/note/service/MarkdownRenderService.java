package com.yangsh.note.service;

import com.vladsch.flexmark.ext.autolink.AutolinkExtension;
import com.vladsch.flexmark.ext.gfm.strikethrough.StrikethroughExtension;
import com.vladsch.flexmark.ext.gfm.tasklist.TaskListExtension;
import com.vladsch.flexmark.ext.tables.TablesExtension;
import com.vladsch.flexmark.html.HtmlRenderer;
import com.vladsch.flexmark.parser.Parser;
import com.vladsch.flexmark.util.ast.Node;
import com.vladsch.flexmark.util.data.MutableDataSet;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MarkdownRenderService {

    private static final Pattern CODE_ELEMENT = Pattern.compile(
            "<(pre|code)(?:\\s[^>]*)?>.*?</\\1>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
    private static final Pattern SAFE_COLOR_SPAN = Pattern.compile(
            "&lt;span\\s+style\\s*=\\s*(&quot;|&#39;)\\s*color\\s*:\\s*"
                    + "(#[0-9a-fA-F]{3,8}|[a-zA-Z]+|rgb\\(\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*,\\s*\\d{1,3}\\s*\\))"
                    + "\\s*;?\\1\\s*&gt;(.*?)&lt;/span&gt;",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private final Parser parser;
    private final HtmlRenderer htmlRenderer;

    public MarkdownRenderService() {
        MutableDataSet options = new MutableDataSet();
        options.set(Parser.EXTENSIONS, Arrays.asList(
                AutolinkExtension.create(),
                StrikethroughExtension.create(),
                TablesExtension.create(),
                TaskListExtension.create()));
        // 单个换行渲染为 <br>（笔记场景下回车即换行，符合直觉）
        options.set(HtmlRenderer.SOFT_BREAK, "<br />\n");
        this.parser = Parser.builder(options).build();
        // 转义 Markdown 中的原始 HTML，避免 XSS
        this.htmlRenderer = HtmlRenderer.builder(options).escapeHtml(true).build();
    }

    public String render(String markdown) {
        if (markdown == null || markdown.isEmpty()) {
            return "";
        }
        Node document = parser.parse(markdown);
        return renderSafeColorSpans(htmlRenderer.render(document));
    }

    /**
     * 渲染安全的颜色文字。Markdown 中的原始 HTML 默认全部转义，这里只还原
     * <span style="color:...">，防止脚本、事件或其他 CSS 属性注入。
     */
    private String renderSafeColorSpans(String html) {
        StringBuffer result = new StringBuffer(html.length());
        Matcher code = CODE_ELEMENT.matcher(html);
        int lastEnd = 0;
        while (code.find()) {
            appendColorSpans(result, html.substring(lastEnd, code.start()));
            result.append(code.group());
            lastEnd = code.end();
        }
        appendColorSpans(result, html.substring(lastEnd));
        return result.toString();
    }

    private void appendColorSpans(StringBuffer result, String html) {
        Matcher span = SAFE_COLOR_SPAN.matcher(html);
        while (span.find()) {
            String color = span.group(2).toLowerCase();
            String replacement = "<span style=\"color:" + color + "\">"
                    + span.group(3) + "</span>";
            span.appendReplacement(result, Matcher.quoteReplacement(replacement));
        }
        span.appendTail(result);
    }
}
