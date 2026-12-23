package com.yangsh.note;

import org.junit.jupiter.api.Test;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class HighlightLanguageTest {

    @Test
    void groovyLanguageIsVendoredAndRegistered() throws IOException {
        String groovy = read("/static/vendor/highlight/languages/groovy.min.js");

        assertThat(groovy).contains("hljs.registerLanguage(\"groovy\"");
    }

    @Test
    void groovyLanguageIsLoadedOnNotePages() throws IOException {
        assertThat(read("/templates/note-view.html"))
                .contains("/vendor/highlight/languages/groovy.min.js");
        assertThat(read("/templates/note-edit.html"))
                .contains("/vendor/highlight/languages/groovy.min.js");
    }

    private String read(String path) throws IOException {
        try (InputStream in = getClass().getResourceAsStream(path)) {
            assertThat(in).as(path).isNotNull();
            return StreamUtils.copyToString(in, StandardCharsets.UTF_8);
        }
    }
}
