(function () {
    if (!window.hljs || !window.hljs.getLanguage) {
        return;
    }
    var bash = window.hljs.getLanguage('bash');
    if (bash && bash.keywords && Array.isArray(bash.keywords.built_in) &&
            bash.keywords.built_in.indexOf('git') === -1) {
        bash.keywords.built_in.push('git');
    }
    var markdown = window.hljs.getLanguage('markdown');
    if (markdown && Array.isArray(markdown.contains)) {
        // Markdown 代码块开头的 YAML front matter（--- 包裹）会被误判为 Setext 标题，
        // 导致 description 等字段单独变成标题色。这里按 YAML 高亮，保持各字段颜色一致。
        markdown.contains.unshift({
            begin: '^---\\s*$',
            end: '^---\\s*$',
            excludeBegin: true,
            excludeEnd: true,
            subLanguage: 'yaml',
            'on:begin': function (match, response) {
                // 仅匹配代码块开头的 front matter，避免正文中的 --- 分隔线被误判
                if (match.index !== 0) {
                    response.ignoreMatch();
                }
            }
        });
    }
})();
