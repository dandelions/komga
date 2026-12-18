<template>
  <v-container fluid class="markdown-reader-shell" :class="{'markdown-reader-night': nightMode}">
    <v-toolbar dense elevation="1" class="markdown-reader-toolbar">
      <v-btn icon :aria-label="$t('common.back')" @click="closeBook"><v-icon>mdi-arrow-left</v-icon></v-btn>
      <v-toolbar-title class="text-truncate">{{ title }}</v-toolbar-title>
      <v-spacer />
      <v-btn icon :aria-label="nightMode ? $t('theme.light') : $t('theme.dark')" @click="nightMode = !nightMode">
        <v-icon>{{ nightMode ? 'mdi-white-balance-sunny' : 'mdi-weather-night' }}</v-icon>
      </v-btn>
    </v-toolbar>

    <v-progress-linear v-if="loading" indeterminate color="primary" />
    <v-alert v-else-if="error" type="error" text class="ma-4">{{ error }}</v-alert>
    <article v-else class="markdown-reader-content" v-html="renderedContent" />
  </v-container>
</template>

<script lang="ts">
import Vue from 'vue'
import {marked} from 'marked'
import {BookDto} from '@/types/komga-books'
import {getBookTitleCompact} from '@/functions/book-title'
import {renderMarkdownDocument} from '@/functions/markdown'

export default Vue.extend({
  name: 'MarkdownReader',
  props: {
    bookId: {type: String, required: true},
  },
  data: () => ({
    book: undefined as BookDto | undefined,
    source: '',
    loading: true,
    error: '',
    nightMode: false,
    requestId: 0,
  }),
  computed: {
    title(): string {
      return this.book ? getBookTitleCompact(this.book.metadata.title, this.book.seriesTitle, this.book.oneshot ? undefined : this.book.metadata.number) : ''
    },
    renderedContent(): string {
      return renderMarkdownDocument(this.source)
    },
  },
  watch: {
    bookId: {
      immediate: true,
      handler(bookId: string) {
        void this.loadBook(bookId)
      },
    },
  },
  methods: {
    async loadBook(bookId: string) {
      const requestId = ++this.requestId
      this.loading = true
      this.error = ''
      this.source = ''
      try {
        this.book = await this.$komgaBooks.getBook(bookId)
        const source = await this.$komgaBooks.getMarkdownBookSource(bookId)
        if (requestId !== this.requestId) return
        this.source = source
        document.title = `Komga - ${this.title}`
      } catch (error) {
        if (requestId !== this.requestId) return
        this.error = error instanceof Error ? error.message : String(error)
      } finally {
        if (requestId === this.requestId) this.loading = false
      }
    },
    closeBook() {
      this.$router.push({name: this.book?.oneshot ? 'browse-oneshot' : 'browse-book', params: {bookId: this.bookId}})
    },
  },
})
</script>

<style scoped>
.markdown-reader-shell {
  min-height: 100vh;
  padding: 0;
  background: #fff;
  color: #292524;
}

.markdown-reader-night {
  background: #171717;
  color: #e7e5e4;
}

.markdown-reader-toolbar {
  position: sticky;
  top: 0;
  z-index: 2;
}

.markdown-reader-content {
  box-sizing: border-box;
  width: min(100%, 900px);
  min-height: calc(100vh - 56px);
  margin: 0 auto;
  padding: 32px 28px 64px;
  line-height: 1.7;
  overflow-wrap: anywhere;
}

.markdown-reader-content img {
  max-width: 100%;
  height: auto;
}

.markdown-reader-content pre {
  overflow-x: auto;
  padding: 12px;
  border-radius: 6px;
  background: rgba(127, 127, 127, 0.12);
}

.markdown-reader-content table {
  display: block;
  overflow-x: auto;
  border-collapse: collapse;
}

.markdown-reader-content th,
.markdown-reader-content td {
  padding: 6px 10px;
  border: 1px solid rgba(127, 127, 127, 0.35);
}
</style>
