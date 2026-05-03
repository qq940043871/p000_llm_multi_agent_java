<template>
  <div class="markdown-body" v-html="rendered" />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import MarkdownIt from 'markdown-it'
import hljs from 'highlight.js'

const props = defineProps<{
  content: string
}>()

const md = new MarkdownIt({
  html: false,
  linkify: true,
  typographer: true,
  breaks: true,
  highlight(str: string, lang: string): string {
    if (lang && hljs.getLanguage(lang)) {
      try {
        return '<div class="code-block-wrapper"><pre class="hljs"><code>' +
          hljs.highlight(str, { language: lang, ignoreIllegals: true }).value +
          '</code></pre><div class="code-block-lang">' + lang + '</div></div>'
      } catch {
        // fallback
      }
    }
    return '<div class="code-block-wrapper"><pre class="hljs"><code>' + md.utils.escapeHtml(str) + '</code></pre></div>'
  },
})

const rendered = computed(() => {
  if (!props.content || props.content.trim() === '') return ''
  try {
    return md.render(props.content)
  } catch (err) {
    console.error('Markdown render error:', err)
    return md.utils.escapeHtml(props.content)
  }
})
</script>

<style>
@import 'highlight.js/styles/github-dark.css';

.markdown-body {
  font-size: 14px;
  line-height: 1.8;
  color: #e2e8f0;
  word-break: break-word;
}

.markdown-body h1,
.markdown-body h2,
.markdown-body h3,
.markdown-body h4,
.markdown-body h5,
.markdown-body h6 {
  margin-top: 18px;
  margin-bottom: 10px;
  font-weight: 700;
  color: #fff;
}

.markdown-body h1 { font-size: 1.75em; border-bottom: 1px solid rgba(255,255,255,0.1); padding-bottom: 8px; }
.markdown-body h2 { font-size: 1.5em; border-bottom: 1px solid rgba(255,255,255,0.08); padding-bottom: 6px; }
.markdown-body h3 { font-size: 1.25em; }
.markdown-body h4 { font-size: 1.1em; }

.markdown-body p {
  margin: 8px 0;
}

.markdown-body ul,
.markdown-body ol {
  padding-left: 24px;
  margin: 8px 0;
}

.markdown-body li {
  margin: 4px 0;
}

.markdown-body code {
  background: rgba(0, 240, 255, 0.15);
  color: #00f0ff;
  padding: 2px 6px;
  border-radius: 4px;
  font-size: 0.9em;
  font-family: 'Fira Code', 'Consolas', 'Monaco', monospace;
}

.markdown-body pre {
  margin: 10px 0;
  border-radius: 8px;
  overflow-x: auto;
}

.markdown-body pre code {
  background: none;
  color: inherit;
  padding: 0;
  font-size: 0.9em;
  line-height: 1.6;
}

.markdown-body pre.hljs {
  background: rgba(15, 23, 42, 0.95);
  padding: 16px;
  border: 1px solid rgba(255,255,255,0.08);
}

.code-block-wrapper {
  position: relative;
}

.code-block-lang {
  position: absolute;
  top: 8px;
  right: 12px;
  font-size: 11px;
  color: rgba(226, 232, 240, 0.5);
  text-transform: uppercase;
  font-family: 'Fira Code', 'Consolas', monospace;
}

.markdown-body blockquote {
  border-left: 3px solid var(--color-primary-500, #00f0ff);
  margin: 10px 0;
  padding: 8px 16px;
  color: rgba(226, 232, 240, 0.75);
  background: rgba(0, 240, 255, 0.05);
  border-radius: 0 6px 6px 0;
}

.markdown-body table {
  border-collapse: collapse;
  margin: 10px 0;
  width: 100%;
  font-size: 0.95em;
}

.markdown-body th,
.markdown-body td {
  border: 1px solid rgba(255,255,255,0.12);
  padding: 8px 12px;
  text-align: left;
}

.markdown-body th {
  background: rgba(0, 240, 255, 0.08);
  font-weight: 700;
}

.markdown-body a {
  color: #00f0ff;
  text-decoration: none;
}

.markdown-body a:hover {
  text-decoration: underline;
}

.markdown-body hr {
  border: none;
  border-top: 1px solid rgba(255,255,255,0.12);
  margin: 16px 0;
}

.markdown-body img {
  max-width: 100%;
  border-radius: 8px;
}

.markdown-body strong {
  color: #fff;
  font-weight: 700;
}

.markdown-body em {
  color: rgba(226, 232, 240, 0.9);
}
</style>
