package com.yangsh.note.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarkdownRenderServiceTest {

    private final MarkdownRenderService service = new MarkdownRenderService();

    @Test
    void rendersHeading() {
        assertThat(service.render("# 标题")).contains("<h1>标题</h1>");
    }

    @Test
    void rendersList() {
        String html = service.render("- 苹果\n- 香蕉");
        assertThat(html).contains("<ul>").contains("<li>苹果</li>").contains("<li>香蕉</li>");
    }

    @Test
    void rendersGfmTable() {
        String html = service.render("| 主题 | 状态 |\n| --- | --- |\n| Java | 进行中 |");
        assertThat(html).contains("<table>").contains("<th>").contains("<td>Java</td>").contains("<td>进行中</td>");
    }

    @Test
    void rendersFencedCodeBlock() {
        String html = service.render("```java\nint a = 1;\n```");
        assertThat(html).contains("<pre><code").contains("int a = 1;");
    }

    @Test
    void rendersFencedCodeBlockWithLanguageClass() {
        String html = service.render("```bash\ngit add .\n```");
        assertThat(html).contains("<pre><code class=\"language-bash\">").contains("git add .");
    }

    @Test
    void rendersGroovyCodeBlockWithLanguageClass() {
        String html = service.render("```groovy\ndef name = 'Groovy'\n```");
        assertThat(html).contains("<pre><code class=\"language-groovy\">").contains("def name");
    }

    @Test
    void rendersSafeColorSpan() {
        String html = service.render("<span style=\"color:red\">红色文字</span>");
        assertThat(html).contains("<span style=\"color:red\">红色文字</span>");
    }

    @Test
    void rendersColorSpanWithMarkdownContent() {
        String html = service.render("<span style=\"color:#FF0000\">**加粗文字**</span>");
        assertThat(html).contains("<span style=\"color:#ff0000\"><strong>加粗文字</strong></span>");
    }

    @Test
    void doesNotRenderUnsafeColorSpan() {
        String html = service.render("<span style=\"color:red; background:url(x)\">文字</span>");
        assertThat(html).doesNotContain("<span style=");
        assertThat(html).contains("&lt;span style=");
    }

    @Test
    void doesNotRenderColorSpanInsideCode() {
        String html = service.render("```html\n<span style=\"color:red\">文字</span>\n```");
        assertThat(html).contains("&lt;span style=");
        assertThat(html).doesNotContain("<span style=\"color:red\">");
    }

    @Test
    void rendersSingleNewlineAsLineBreak() {
        String html = service.render("第一行\n第二行");
        assertThat(html).contains("第一行<br />");
        assertThat(html).contains("第二行");
    }

    @Test
    void escapesRawHtmlToPreventXss() {
        String html = service.render("<script>alert(1)</script>");
        assertThat(html).doesNotContain("<script>");
        assertThat(html).contains("&lt;script&gt;");
    }
}
