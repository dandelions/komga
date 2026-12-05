<template>
  <div class="k2-reflowed-page" :class="{'k2-reflowed-page-dark': $vuetify.theme.dark || nightDisplay}">
    <div
      ref="k2Controls"
      class="k2-controls"
      :class="{'k2-controls-collapsed': controlsCollapsed}"
      :style="k2ControlsStyle"
      @click.stop
      @touchstart.stop
      @touchmove.stop
      @touchend.stop
      @touchcancel.stop
      @pointerdown.stop
      @pointermove.stop
      @pointerup.stop
      @pointercancel.stop
    >
      <button
        v-if="controlsCollapsed"
        type="button"
        class="k2-side-tab"
        title="显示重排工具栏"
        aria-label="显示重排工具栏"
        @pointerdown.stop="startControlsDrag"
        @click="expandControls"
      >
        <v-icon small>{{ controlsSide === 'left' ? 'mdi-chevron-right' : 'mdi-chevron-left' }}</v-icon>
      </button>
      <template v-else>
        <div class="k2-top-controls">
          <button
            type="button"
            class="k2-action k2-drag-handle"
            title="拖动重排工具栏"
            aria-label="拖动重排工具栏"
            @pointerdown.stop="startControlsDrag"
          >
            <v-icon small>mdi-drag</v-icon>
          </button>
          <button type="button" class="k2-action k2-compact-action" title="返回" aria-label="返回" @click="$emit('back-to-book')">
            <v-icon small>mdi-arrow-left</v-icon>
          </button>
          <button type="button" class="k2-action k2-collapse-action" title="隐藏重排设置" aria-label="隐藏重排设置" @click="collapseControls">
            <v-icon small>mdi-chevron-double-up</v-icon>
          </button>
          <button type="button" class="k2-action" title="目录" aria-label="目录" @click="$emit('show-pdf-toc')">
            <v-icon small>mdi-menu</v-icon>
          </button>
          <button
            type="button"
            class="k2-action"
            :title="nightDisplay ? '白天模式' : '黑夜模式'"
            :aria-label="nightDisplay ? '白天模式' : '黑夜模式'"
            @click="$emit('toggle-night-display')"
          >
            <v-icon small>{{ nightDisplay ? 'mdi-white-balance-sunny' : 'mdi-weather-night' }}</v-icon>
          </button>
          <button
            type="button"
            class="k2-action"
            :class="{'k2-magnifier-active': magnifierActive}"
            :title="magnifierActive ? '关闭局部放大镜' : '选择放大镜直径'"
            :aria-label="magnifierActive ? '关闭局部放大镜' : '选择放大镜直径'"
            @click="handleMagnifierClick"
            @pointerdown.stop="startMagnifierPress"
            @pointerup.stop="finishMagnifierPress"
            @pointercancel.stop="cancelMagnifierPress"
            @pointerleave.stop="cancelMagnifierPress"
            @contextmenu.prevent
          >
            <v-icon small>{{ magnifierActive ? 'mdi-magnify-close' : 'mdi-magnify-plus-outline' }}</v-icon>
          </button>
          <button type="button" class="k2-action k2-apply-action" @click="applyK2Reflow">
            <v-icon small>mdi-refresh</v-icon>
            <span>重排</span>
          </button>
        </div>
        <div class="k2-tab-bar" role="tablist">
          <button
            type="button"
            class="k2-tab-btn"
            :class="{'k2-tab-active': k2ControlsTab === 'layout'}"
            role="tab"
            :aria-selected="k2ControlsTab === 'layout'"
            @click="setK2ControlsTab('layout')"
          >
            排版
          </button>
          <button
            type="button"
            class="k2-tab-btn"
            :class="{'k2-tab-active': k2ControlsTab === 'display'}"
            role="tab"
            :aria-selected="k2ControlsTab === 'display'"
            @click="setK2ControlsTab('display')"
          >
            画面
          </button>
          <button
            type="button"
            class="k2-tab-btn"
            :class="{'k2-tab-active': k2ControlsTab === 'crop'}"
            role="tab"
            :aria-selected="k2ControlsTab === 'crop'"
            @click="setK2ControlsTab('crop')"
          >
            裁切
          </button>
        </div>
        <div class="k2-tab-content">
          <div v-show="k2ControlsTab === 'layout'" class="k2-tab-panel">
            <label class="k2-control k2-wide-control">
              <span>文字大小</span>
              <button type="button" @click="adjustTextScale(-5)">-</button>
              <input type="range" min="20" max="160" step="5" :value="textScalePercent" @input="setTextScale"/>
              <button type="button" @click="adjustTextScale(5)">+</button>
              <span class="k2-value">{{ textScalePercent }}%</span>
            </label>
            <label class="k2-control k2-compact">
              <span>Columns</span>
              <select :value="maxColumns" @change="setMaxColumns">
                <option value="1">1</option>
                <option value="2">2</option>
                <option value="3">3</option>
                <option value="4">4</option>
              </select>
            </label>
            <label class="k2-control k2-compact">
              <span>旋转</span>
              <select :value="normalizedRotation(rotation)" @change="setRotation">
                <option value="-90">-90°</option>
                <option value="0">0°</option>
                <option value="90">+90°</option>
                <option value="180">180°</option>
              </select>
            </label>
            <label class="k2-control k2-compact">
              <span>Word gap</span>
              <input type="number" min="1" max="30" step="1" :value="wordGap" @input="setWordGap"/>
            </label>
            <label class="k2-control k2-compact">
              <span>Padding</span>
              <input type="number" min="0" max="48" step="1" :value="outputPadding" @input="setOutputPadding"/>
            </label>
            <label class="k2-control k2-compact k2-checkbox-control">
              <span>公式保护</span>
              <input type="checkbox" :checked="formulaProtection" @change="setFormulaProtection"/>
            </label>
          </div>
          <div v-show="k2ControlsTab === 'display'" class="k2-tab-panel">
            <label class="k2-control k2-compact k2-checkbox-control">
              <span>高对比度增强</span>
              <input type="checkbox" :checked="contrastEnhancement" @change="setContrastEnhancement"/>
            </label>
            <label class="k2-control k2-compact k2-checkbox-control">
              <span>背景</span>
              <input type="checkbox" :checked="matchBackground" @change="setMatchBackground"/>
            </label>
            <label class="k2-control k2-compact">
              <span>文字显示</span>
              <select :value="matchBackgroundMode" @change="setMatchBackgroundMode">
                <option value="original">原图</option>
                <option value="grayscale">灰阶</option>
                <option value="monochrome">黑白</option>
              </select>
            </label>
            <label class="k2-control k2-compact">
              <span>优化背景</span>
              <select :value="optimizeBackground" @change="setOptimizeBackground">
                <option value="none">关闭</option>
                <option value="normalize">自适应去噪</option>
                <option value="clean">激进纯化</option>
              </select>
            </label>
            <label class="k2-control k2-compact">
              <span>去除水印</span>
              <select :value="removeWatermark" @change="setRemoveWatermark">
                <option value="none">关闭</option>
                <option value="light">浅色抑制</option>
                <option value="color">彩色抑制</option>
              </select>
            </label>
            <label class="k2-control k2-compact">
              <span>Threshold</span>
              <input type="range" min="50" max="230" step="1" :value="threshold" @input="setThreshold"/>
              <span class="k2-value">{{ threshold }}</span>
            </label>
            <label class="k2-control k2-compact">
              <span>Stroke</span>
              <button type="button" @click="adjustStrokeStrength(-0.1)">-</button>
              <input type="range" min="0" max="3" step="0.1" :value="strokeStrength" @input="setStrokeStrength"/>
              <button type="button" @click="adjustStrokeStrength(0.1)">+</button>
              <span class="k2-value">{{ strokeStrength }}</span>
            </label>
          </div>
          <div v-show="k2ControlsTab === 'crop'" class="k2-tab-panel">
            <div class="k2-action-controls">
              <button type="button" class="k2-action" @click="toggleCropMode">{{ selectAreaLabel }}</button>
              <button type="button" class="k2-action" :disabled="!cropRoi && !cropMode" @click="resetCrop">
                Reset {{ pageParityLabel }} area
              </button>
              <button type="button" class="k2-action" @click="exitK2Reflow">Exit K2</button>
            </div>
          </div>
        </div>
      </template>
    </div>

    <div
      v-if="cropMode"
      class="k2-crop-panel"
      @click.stop
      @contextmenu.prevent
      @selectstart.prevent
    >
      <div
        class="k2-crop-stage"
        @pointerdown.stop="startCrop"
        @pointermove.stop="moveCrop"
        @pointerup.stop="finishCrop"
        @pointercancel.stop="cancelDraftCrop"
      >
        <img
          v-if="objectUrl"
          ref="cropImage"
          :src="objectUrl"
          class="k2-crop-image"
          alt=""
          draggable="false"
          @dragstart.prevent
        />
        <div
          v-if="activeRoi"
          class="k2-crop-rect"
          :style="cropRectStyle"
        />
      </div>
    </div>
    <div v-else-if="loading" class="k2-status" @click="collapseControls">K2 reflowing...</div>
    <div v-else-if="error" class="k2-status" @click="collapseControls">
      <div>Unable to K2 reflow this page</div>
      <div class="k2-error">{{ errorMessage }}</div>
    </div>
    <div v-else class="k2-output" :style="k2OutputStyle" @click="collapseControls">
      <div v-if="items.length === 0" class="k2-status">No text blocks detected</div>
      <template v-for="(item, index) in visibleItems">
        <span v-if="item.type === 'break'" :key="`break-${index}`" class="k2-break"/>
        <span
          v-else-if="item.type === 'indent'"
          :key="`indent-${index}`"
          class="k2-indent"
          :style="`width: ${item.width}px`"
        />
        <img
          v-else-if="item.type === 'word'"
          :key="`word-${index}`"
          :src="item.src"
          class="k2-word"
          :style="{width: `${item.width}px`, height: `${item.height}px`}"
          alt=""
        />
        <img
          v-else-if="item.type === 'image'"
          :key="`image-${index}`"
          :src="item.src"
          class="k2-image"
          data-reader-magnifiable="true"
          :style="{width: `${item.width}px`, height: `${item.height}px`}"
          alt=""
        />
      </template>
    </div>
    <div
      v-if="items.length > 0"
      ref="k2MeasureOutput"
      class="k2-measure-output"
      :style="k2MeasureStyle"
      aria-hidden="true"
    >
      <template v-for="(item, index) in items">
        <span v-if="item.type === 'break'" :key="`measure-break-${index}`" class="k2-break"/>
        <span
          v-else-if="item.type === 'indent'"
          :key="`measure-indent-${index}`"
          class="k2-indent"
          :style="`width: ${item.width}px`"
        />
        <img
          v-else-if="item.type === 'word'"
          :key="`measure-word-${index}`"
          :src="item.src"
          class="k2-word"
          :style="{width: `${item.width}px`, height: `${item.height}px`}"
          alt=""
        />
        <img
          v-else-if="item.type === 'image'"
          :key="`measure-image-${index}`"
          :src="item.src"
          class="k2-image"
          :style="{width: `${item.width}px`, height: `${item.height}px`}"
          alt=""
        />
      </template>
    </div>
  </div>
</template>

<script lang="ts">
import Vue from 'vue'
import {PageDtoWithUrl} from '@/types/komga-books'
import {
  DocumentOptimizeBackgroundMode,
  DocumentRemoveBackgroundMode,
  DocumentRemoveWatermarkMode,
  enhanceTextContrast,
  enhanceTextContrastData,
  preprocessDocumentCanvas,
} from '@/functions/image-enhancement'
import {canonicalPageImageUrl, loadCachedPageImageWithStats} from '@/functions/page-image-cache'
import {isStickyMobileReaderActive} from '@/functions/mobile-reader'
import {createK2SliceWorker} from '@/functions/reflow-analysis-worker-factory'
import {FilterWorkerPool} from '@/functions/worker-pool'

type Roi = { x: number, y: number, w: number, h: number }
type PageParity = 'odd' | 'even'
type Column = { start: number, end: number, roi: Roi }
type TextRow = { start: number, end: number, rowInk: number[] }
type WordBlock = { x: number, y: number, w: number, h: number }
type ImageRegion = Roi
type WordLine = { column: Column, row: TextRow, words: WordBlock[] }
type BreakItem = { type: 'break' }
type IndentItem = { type: 'indent', width: number, sourceWidth: number }
type WordItem = { type: 'word', src: string, sourceWidth: number, sourceHeight: number, width: number, height: number }
type ImageItem = { type: 'image', src: string, sourceWidth: number, sourceHeight: number, width: number, height: number }
type K2Item = BreakItem | IndentItem | WordItem | ImageItem
type K2Settings = {
  textScale: number,
  maxColumns: number,
  threshold: number,
  strokeStrength: number,
  contrastEnhancement: boolean,
  matchBackground: boolean,
  matchBackgroundMode: MatchBackgroundMode,
  optimizeBackground?: DocumentOptimizeBackgroundMode,
  removeBackground?: DocumentRemoveBackgroundMode,
  removeWatermark?: DocumentRemoveWatermarkMode,
  wordGap: number,
  outputPadding: number,
  formulaProtection?: boolean,
}
type MatchBackgroundMode = 'original' | 'monochrome' | 'grayscale'
type DetectionCanvasSource = { canvas: HTMLCanvasElement, scale: number }

const DEFAULT_THRESHOLD = 185
const DEFAULT_TEXT_SCALE = 80
const DEFAULT_OUTPUT_PADDING = 16
const DEFAULT_WORD_GAP = 3
const MIN_CROP_SIZE = 15
const OUTPUT_PADDING = 16
const DETECTION_MAX_SIDE = 1800
const DETECTION_MAX_PIXELS = 2000000
const DETECTION_MIN_SCALE = 0.28
const K2_SLICE_MIME = 'image/jpeg'
const K2_SLICE_QUALITY = 0.92
const K2_YIELD_EVERY_WORDS = 24
const K2_PAGE_WIDE_EFFECTS_MAX_PIXELS = 12_000_000

let k2SliceWorkerPool: FilterWorkerPool | undefined

function k2SlicePool(): FilterWorkerPool {
  if (!k2SliceWorkerPool) k2SliceWorkerPool = new FilterWorkerPool(createK2SliceWorker)
  return k2SliceWorkerPool
}

export default Vue.extend({
  name: 'K2ReflowedPage',
  props: {
    page: {
      type: Object as () => PageDtoWithUrl,
      required: true,
    },
    targetWidth: {
      type: Number,
      required: true,
    },
    rotation: {
      type: Number,
      default: 0,
    },
    startAtEnd: {
      type: Boolean,
      default: false,
    },
    cropRoisByParity: {
      type: Object as () => Partial<Record<PageParity, Roi | null | undefined>>,
      default: () => ({}),
    },
    settings: {
      type: Object as () => Partial<K2Settings>,
      default: () => ({}),
    },
    nightDisplay: {
      type: Boolean,
      default: false,
    },
    magnifierActive: {
      type: Boolean,
      default: false,
    },
    controlsTopOffset: {
      type: Number,
      default: 0,
    },
    controlsBottomOffset: {
      type: Number,
      default: 0,
    },
  },
  data: () => ({
    loading: false,
    error: false,
    errorMessage: '',
    items: [] as K2Item[],
    pages: [] as K2Item[][],
    virtualPageIndex: 0,
    viewportWidth: 0,
    viewportHeight: 0,
    pageBackground: '#fff',
    imageSize: {w: 0, h: 0},
    requestId: 0,
    reflowRunning: false,
    reflowPending: false,
    objectUrl: '',
    objectUrlSource: '',
    controlsCollapsed: true,
    k2ControlsTab: 'layout' as 'layout' | 'display' | 'crop',
    controlsPosition: {x: 0, y: 0},
    controlsDragStart: {x: 0, y: 0},
    controlsDragOrigin: {x: 0, y: 0},
    controlsDragPointerId: undefined as number | undefined,
    controlsDragging: false,
    controlsDragMoved: false,
    controlsPositionInitialized: false,
    controlsSide: 'right' as 'left' | 'right',
    cropMode: false,
    drawingCrop: false,
    cropStart: {x: 0, y: 0},
    localCropRoisByParity: {odd: undefined, even: undefined} as Record<PageParity, Roi | undefined>,
    explicitCropRoisByParity: {odd: false, even: false} as Record<PageParity, boolean>,
    draftRoi: undefined as Roi | undefined,
    textScalePercent: DEFAULT_TEXT_SCALE,
    maxColumns: 2,
    threshold: DEFAULT_THRESHOLD,
    strokeStrength: 0.8,
    contrastEnhancement: true,
    matchBackground: false,
    matchBackgroundMode: 'grayscale' as MatchBackgroundMode,
    optimizeBackground: 'none' as DocumentOptimizeBackgroundMode,
    removeBackground: 'none' as DocumentRemoveBackgroundMode,
    removeWatermark: 'none' as DocumentRemoveWatermarkMode,
    wordGap: DEFAULT_WORD_GAP,
    outputPadding: DEFAULT_OUTPUT_PADDING,
    formulaProtection: false,
    pageSliceEffectsApplied: false,
    k2SliceRequestId: 0,
    magnifierPressTimer: undefined as number | undefined,
    magnifierLongPressTriggered: false,
  }),
  watch: {
    page: {
      handler() {
        this.syncSettingsFromProps()
        this.syncCropRoisFromProps()
        this.cropMode = false
        this.drawingCrop = false
        this.draftRoi = undefined
        this.$emit('crop-mode-change', false)
        this.reflow()
      },
      immediate: true,
    },
    targetWidth() {
      this.updateViewportMetrics()
      this.reflow()
    },
    rotation() {
      this.draftRoi = undefined
      this.drawingCrop = false
      this.revokeObjectUrl()
      if (this.cropMode) {
        this.ensureCropImage()
        return
      }
      this.reflow()
    },
    startAtEnd() {
      this.setInitialVirtualPage()
    },
    cropRoisByParity: {
      handler() {
        this.syncCropRoisFromProps()
      },
      deep: true,
    },
    darkDisplay() {
      if (this.cropMode) return
      this.reflow()
    },
    controlsCollapsed(collapsed) {
      this.$nextTick(() => {
        if (collapsed) this.snapControlsToSide()
        else this.positionExpandedControls()
        this.updateViewportMetrics()
        this.repaginate(false)
      })
    },
    controlsTopOffset() {
      this.$nextTick(this.constrainControlsPosition)
    },
    settings: {
      handler(newVal, oldVal) {
        this.syncSettingsFromProps()
        if (oldVal && !this.cropMode) {
          this.reflow()
        }
      },
      deep: true,
      immediate: true,
    },
  },
  computed: {
    k2ControlsStyle(): object {
      const viewport = this.controlsViewportSize()
      return {
        left: `${this.controlsPosition.x}px`,
        top: `${this.controlsPosition.y}px`,
        maxHeight: `${Math.max(64, viewport.height - this.controlsPosition.y - 8)}px`,
      }
    },
    visibleItems(): K2Item[] {
      return this.pages[this.virtualPageIndex] || this.items
    },
    k2OutputStyle(): object {
      return {
        height: `${this.pageContentHeight()}px`,
        minHeight: `${this.pageContentHeight()}px`,
        backgroundColor: this.wordOutputBackground(),
      }
    },
    darkDisplay(): boolean {
      return this.nightDisplay
    },
    k2MeasureStyle(): object {
      return {
        width: `${this.pageContentWidth()}px`,
      }
    },
    pageParity(): PageParity {
      return this.page.number % 2 === 0 ? 'even' : 'odd'
    },
    pageParityLabel(): string {
      return this.pageParity === 'even' ? 'even' : 'odd'
    },
    selectAreaLabel(): string {
      return this.cropMode ? 'Done' : `Select ${this.pageParityLabel} area`
    },
    cropRoi(): Roi | undefined {
      return this.effectiveCropRoi(this.pageParity)
    },
    activeRoi(): Roi | undefined {
      return this.draftRoi || this.cropRoi
    },
    cropRectStyle(): object {
      const roi = this.activeRoi
      if (!roi || !this.imageSize.w || !this.imageSize.h) return {}
      return {
        left: `${roi.x / this.imageSize.w * 100}%`,
        top: `${roi.y / this.imageSize.h * 100}%`,
        width: `${roi.w / this.imageSize.w * 100}%`,
        height: `${roi.h / this.imageSize.h * 100}%`,
      }
    },
  },
  mounted() {
    this.updateViewportMetrics()
    window.addEventListener('resize', this.handleResize)
    window.visualViewport?.addEventListener('resize', this.handleResize)
    this.$nextTick(() => {
      this.initializeControlsPosition()
      this.updateViewportMetrics()
      this.repaginate(false)
    })
  },
  destroyed() {
    window.removeEventListener('resize', this.handleResize)
    window.visualViewport?.removeEventListener('resize', this.handleResize)
    this.removeControlsDragListeners()
    this.revokeObjectUrl()
  },
  methods: {
    startMagnifierPress() {
      this.finishMagnifierPress()
      this.magnifierLongPressTriggered = false
      this.magnifierPressTimer = window.setTimeout(() => {
        this.magnifierLongPressTriggered = true
        this.$emit('configure-magnifier')
      }, 550)
    },
    finishMagnifierPress() {
      if (this.magnifierPressTimer !== undefined) {
        window.clearTimeout(this.magnifierPressTimer)
        this.magnifierPressTimer = undefined
      }
    },
    cancelMagnifierPress() {
      this.finishMagnifierPress()
    },
    handleMagnifierClick() {
      if (this.magnifierLongPressTriggered) {
        this.magnifierLongPressTriggered = false
        return
      }
      this.$emit('toggle-magnifier')
    },
    initializeControlsPosition() {
      if (this.controlsPositionInitialized) return
      const viewport = this.controlsViewportSize()
      this.controlsPosition = {
        x: this.controlsPosition.x,
        y: Math.max(Math.round(this.controlsTopOffset), Math.round(viewport.height * 0.35)),
      }
      this.controlsPositionInitialized = true
      if (this.controlsCollapsed) this.snapControlsToSide()
      else this.positionExpandedControls()
    },
    expandControls() {
      if (this.controlsDragMoved) {
        this.controlsDragMoved = false
        return
      }
      if (!this.controlsCollapsed) return
      this.controlsCollapsed = false
    },
    setK2ControlsTab(tab: 'layout' | 'display' | 'crop') {
      this.k2ControlsTab = tab
      this.$nextTick(this.constrainControlsPosition)
    },
    collapseControls(): boolean {
      if (this.controlsCollapsed || this.cropMode) return false
      this.updateControlsSide()
      this.controlsCollapsed = true
      return true
    },
    startControlsDrag(event: PointerEvent) {
      if (this.controlsDragging) return
      // Prevent default on touch pointerdown to avoid browser gestures
      if (event.pointerType === 'touch' && event.cancelable) event.preventDefault()
      this.controlsDragging = true
      this.controlsDragMoved = false
      this.controlsDragPointerId = event.pointerId
      this.controlsDragStart = {x: event.clientX, y: event.clientY}
      this.controlsDragOrigin = {...this.controlsPosition}
      const target = event.currentTarget as HTMLElement | null
      target?.setPointerCapture?.(event.pointerId)
      window.addEventListener('pointermove', this.moveControlsDrag, true)
      window.addEventListener('pointerup', this.finishControlsDrag, true)
      window.addEventListener('pointercancel', this.finishControlsDrag, true)
    },
    moveControlsDrag(event: PointerEvent) {
      if (!this.controlsDragging || event.pointerId !== this.controlsDragPointerId) return
      event.preventDefault()
      const deltaX = event.clientX - this.controlsDragStart.x
      const deltaY = event.clientY - this.controlsDragStart.y
      if (Math.abs(deltaX) + Math.abs(deltaY) >= 4) this.controlsDragMoved = true
      this.controlsPosition = this.clampControlsPosition(
        this.controlsDragOrigin.x + deltaX,
        this.controlsDragOrigin.y + deltaY,
      )
    },
    finishControlsDrag(event: PointerEvent) {
      if (!this.controlsDragging || event.pointerId !== this.controlsDragPointerId) return
      const target = event.currentTarget as HTMLElement | null
      if (target?.hasPointerCapture?.(event.pointerId)) target.releasePointerCapture(event.pointerId)
      this.controlsDragging = false
      this.controlsDragPointerId = undefined
      this.updateControlsSide()
      if (this.controlsCollapsed) this.snapControlsToSide()
      this.removeControlsDragListeners()
    },
    removeControlsDragListeners() {
      window.removeEventListener('pointermove', this.moveControlsDrag, true)
      window.removeEventListener('pointerup', this.finishControlsDrag, true)
      window.removeEventListener('pointercancel', this.finishControlsDrag, true)
    },
    isLandscapeFrame(): boolean {
      if (typeof document === 'undefined' || !this.$el) return false
      return Boolean(this.$el?.closest?.('.reader-frame-landscape'))
    },
    controlsViewportSize(): {width: number, height: number} {
      const vv = typeof window !== 'undefined' ? window.visualViewport : undefined
      const vvScale = vv?.scale && vv.scale > 1.01 ? vv.scale : 1
      const clientWidth = (vv?.width ? vv.width * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerWidth : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientWidth)
        || this.targetWidth
        || 320
      const clientHeight = (vv?.height ? vv.height * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerHeight : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientHeight)
        || 720
      if (this.isLandscapeFrame()) {
        return {
          width: Math.floor(clientHeight),
          height: Math.floor(clientWidth),
        }
      }
      return {
        width: Math.floor(clientWidth),
        height: Math.floor(clientHeight),
      }
    },
    clampControlsPosition(x: number, y: number): {x: number, y: number} {
      const viewport = this.controlsViewportSize()
      const controls = this.$refs.k2Controls as HTMLElement | undefined
      const fallbackWidth = this.controlsCollapsed ? 22 : Math.min(300, Math.max(22, viewport.width - 24))
      const fallbackHeight = this.controlsCollapsed ? 52 : Math.min(360, Math.max(52, viewport.height - 24))
      const width = controls?.offsetWidth || fallbackWidth
      const height = controls?.offsetHeight || fallbackHeight
      const minY = Math.max(0, Math.round(this.controlsTopOffset))
      return {
        x: Math.max(0, Math.min(Math.max(0, viewport.width - width), Math.round(x))),
        y: Math.max(minY, Math.min(Math.max(minY, viewport.height - height), Math.round(y))),
      }
    },
    constrainControlsPosition() {
      if (!this.controlsPositionInitialized) return
      if (this.controlsCollapsed) this.snapControlsToSide()
      else this.controlsPosition = this.clampControlsPosition(this.controlsPosition.x, this.controlsPosition.y)
    },
    updateControlsSide() {
      const viewport = this.controlsViewportSize()
      const controls = this.$refs.k2Controls as HTMLElement | undefined
      const center = this.controlsPosition.x + (controls?.offsetWidth || 0) / 2
      this.controlsSide = center < viewport.width / 2 ? 'left' : 'right'
    },
    snapControlsToSide() {
      const viewport = this.controlsViewportSize()
      const controls = this.$refs.k2Controls as HTMLElement | undefined
      const width = controls?.offsetWidth || 22
      this.controlsPosition = this.clampControlsPosition(
        this.controlsSide === 'left' ? 0 : viewport.width - width,
        this.controlsPositionInitialized ? this.controlsPosition.y : Math.round(viewport.height * 0.35),
      )
    },
    positionExpandedControls() {
      const viewport = this.controlsViewportSize()
      const controls = this.$refs.k2Controls as HTMLElement | undefined
      const width = controls?.offsetWidth || Math.min(300, Math.max(22, viewport.width - 24))
      const sideInset = viewport.width > width + 16 ? 8 : 0
      const x = this.controlsSide === 'left' ? sideInset : viewport.width - width - sideInset
      this.controlsPosition = this.clampControlsPosition(x, this.controlsPosition.y || Math.round(viewport.height * 0.2))
    },
    syncSettingsFromProps() {
      this.textScalePercent = this.clampNumber(Number(this.settings.textScale), 20, 160, DEFAULT_TEXT_SCALE)
      this.maxColumns = Math.round(this.clampNumber(Number(this.settings.maxColumns), 1, 4, 2))
      this.threshold = this.clampNumber(Number(this.settings.threshold), 50, 230, DEFAULT_THRESHOLD)
      this.strokeStrength = Math.round(this.clampNumber(Number(this.settings.strokeStrength), 0, 3, 0.8) * 10) / 10
      this.contrastEnhancement = this.settings.contrastEnhancement !== false
      this.matchBackground = this.settings.matchBackground === true
      this.matchBackgroundMode = this.settings.matchBackgroundMode === 'original'
        ? 'original'
        : this.settings.matchBackgroundMode === 'monochrome' ? 'monochrome' : 'grayscale'
      const bgMode = this.settings.optimizeBackground || this.settings.removeBackground
      const mode = bgMode === 'clean' || bgMode === 'normalize'
        ? bgMode
        : 'none'
      this.optimizeBackground = mode
      this.removeBackground = mode
      this.removeWatermark = this.settings.removeWatermark === 'light' || this.settings.removeWatermark === 'color'
        ? this.settings.removeWatermark
        : 'none'
      this.wordGap = Math.round(this.clampNumber(Number(this.settings.wordGap), 1, 30, DEFAULT_WORD_GAP))
      this.outputPadding = Math.round(this.clampNumber(Number(this.settings.outputPadding), 0, 48, DEFAULT_OUTPUT_PADDING))
      this.formulaProtection = this.settings.formulaProtection === true
    },
    emitSettingsChange() {
      this.$emit('settings-change', {
        textScale: this.textScalePercent,
        maxColumns: this.maxColumns,
        threshold: this.threshold,
        strokeStrength: this.strokeStrength,
        contrastEnhancement: this.contrastEnhancement,
        matchBackground: this.matchBackground,
        matchBackgroundMode: this.matchBackgroundMode,
        optimizeBackground: this.optimizeBackground,
        removeBackground: this.removeBackground,
        removeWatermark: this.removeWatermark,
        wordGap: this.wordGap,
        outputPadding: this.outputPadding,
        formulaProtection: this.formulaProtection,
      } as K2Settings)
    },
    async reflow() {
      if (this.reflowRunning) {
        this.reflowPending = true
        this.requestId += 1
        return
      }

      this.reflowRunning = true
      try {
        do {
          this.reflowPending = false
          await this.runReflow()
        } while (this.reflowPending)
      } finally {
        this.reflowRunning = false
      }
    },
    async runReflow() {
      const requestId = this.requestId + 1
      this.requestId = requestId
      this.loading = true
      this.error = false
      this.errorMessage = ''
      this.items = []

      try {
        const image = await this.loadPageImage(this.page.url, requestId)
        if (requestId !== this.requestId) return
        this.imageSize = {w: image.naturalWidth, h: image.naturalHeight}

        const canvas = document.createElement('canvas')
        canvas.width = image.naturalWidth
        canvas.height = image.naturalHeight
        const context = this.canvasContext(canvas, true)
        if (!context) throw new Error('Canvas is unavailable')
        context.drawImage(image, 0, 0)
        this.pageBackground = this.detectPageBackground(context, canvas.width, canvas.height)
        this.preprocessSourceCanvas(context, canvas.width, canvas.height)
        this.enhanceSourceCanvas(context, canvas.width, canvas.height)

        const detectionSource = this.detectionCanvasSource(canvas)
        const detectionContext = this.canvasContext(detectionSource.canvas, true)
        if (!detectionContext) throw new Error('Canvas is unavailable')
        const imageData = detectionContext.getImageData(0, 0, detectionSource.canvas.width, detectionSource.canvas.height)
        const rawInk = this.buildInkMap(imageData, detectionSource.canvas.width, detectionSource.canvas.height)
        const initialRoi = this.detectRoi(rawInk, detectionSource.canvas.width, detectionSource.canvas.height, detectionSource.scale)
        const imageRegions = this.detectImageRegions(imageData.data, detectionSource.canvas.width, detectionSource.canvas.height, initialRoi, this.clampNumber(this.threshold, 50, 230, DEFAULT_THRESHOLD))
        const ink = this.clearImageRegions(rawInk, detectionSource.canvas.width, detectionSource.canvas.height, imageRegions)
        const roi = this.detectRoi(ink, detectionSource.canvas.width, detectionSource.canvas.height, detectionSource.scale)
        const columns = this.detectColumns(ink, detectionSource.canvas.width, detectionSource.canvas.height, roi)
        const detectedLines = this.detectWordLines(ink, detectionSource.canvas.width, detectionSource.canvas.height, columns)
        const lines = this.scaleWordLines(this.normalizeHorizontalTextColumns(detectedLines), detectionSource.scale, canvas.width, canvas.height)
        const scaledImageRegions = this.scaleImageRegions(imageRegions, detectionSource.scale, canvas.width, canvas.height)
        if (requestId !== this.requestId) return

        const canUsePageWideEffects = scaledImageRegions.length === 0
          && canvas.width * canvas.height <= K2_PAGE_WIDE_EFFECTS_MAX_PIXELS
          && this.needsWordSliceEffects()
        if (canUsePageWideEffects) {
          this.applyPageSliceEffects(context, canvas.width, canvas.height)
        }
        this.pageSliceEffectsApplied = canUsePageWideEffects
        this.items = await this.renderK2Items(canvas, lines, scaledImageRegions)
        if (this.items.length === 0 && canvas.width >= 2 && canvas.height >= 2) {
          const sliceCanvas = document.createElement('canvas')
          const sliceContext = this.canvasContext(sliceCanvas, true)
          if (sliceContext) {
            const fallback = this.renderFallbackImageItem(canvas, sliceCanvas, sliceContext, roi)
            if (fallback) this.items = [fallback]
          }
        }
        this.repaginate()
      } catch (e) {
        if (requestId !== this.requestId) return
        this.error = true
        this.errorMessage = e instanceof Error ? e.message : String(e)
      } finally {
        if (requestId === this.requestId) this.loading = false
      }
    },
    handleResize() {
      this.updateViewportMetrics()
      this.$nextTick(this.constrainControlsPosition)
      this.repaginate(false)
    },
    updateViewportMetrics() {
      const vv = typeof window !== 'undefined' ? window.visualViewport : undefined
      const vvScale = vv?.scale && vv.scale > 1.01 ? vv.scale : 1
      const clientWidth = (vv?.width ? vv.width * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerWidth : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientWidth)
        || 0
      const clientHeight = (vv?.height ? vv.height * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerHeight : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientHeight)
        || 720
      if (this.isLandscapeFrame()) {
        this.viewportWidth = Math.floor(clientHeight)
        this.viewportHeight = Math.floor(clientWidth || 720)
      } else {
        this.viewportWidth = Math.floor(clientWidth)
        this.viewportHeight = Math.floor(clientHeight)
      }
    },
    pageContentWidth(): number {
      if (this.viewportWidth) return Math.max(120, this.viewportWidth)
      return Math.max(120, Math.floor(this.targetWidth || 320))
    },
    pageContentHeight(): number {
      const bottomInset = this.controlsBottomOffset > 0 ? this.controlsBottomOffset : 0
      if (this.viewportHeight) return Math.max(240, this.viewportHeight - bottomInset)
      const vv = typeof window !== 'undefined' ? window.visualViewport : undefined
      const vvScale = vv?.scale && vv.scale > 1.01 ? vv.scale : 1
      const clientWidth = (vv?.width ? vv.width * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerWidth : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientWidth)
        || 0
      const clientHeight = (vv?.height ? vv.height * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerHeight : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientHeight)
        || 720
      const height = this.isLandscapeFrame() ? (clientWidth || 720) : clientHeight
      return Math.max(240, Math.floor(height))
    },
    async ensureCropImage() {
      if (this.objectUrl && this.imageSize.w && this.imageSize.h) return
      const requestId = this.requestId + 1
      this.requestId = requestId
      this.loading = true
      try {
        const image = await this.loadPageImage(this.page.url, requestId)
        if (requestId !== this.requestId) return
        this.imageSize = {w: image.naturalWidth, h: image.naturalHeight}
      } finally {
        if (requestId === this.requestId) this.loading = false
      }
    },
    async loadPageImage(url: string, requestId?: number): Promise<HTMLImageElement> {
      const sourceUrl = this.pageImageUrl(url)
      const rotation = this.normalizedRotation(this.rotation)
      const sourceKey = `${sourceUrl}#rotation=${rotation}`
      if (this.objectUrl && this.objectUrlSource === sourceKey) return this.decodeImageUrl(this.objectUrl)

      const pageImage = await loadCachedPageImageWithStats(sourceUrl)
      const blob = pageImage.blob
      if (pageImage.requestId && pageImage.transferBytes > 0) {
        this.$emit('page-image-transfer', {
          pageNumber: this.page.number,
          requestId: pageImage.requestId,
          requestUrl: pageImage.requestUrl,
          transferBytes: pageImage.transferBytes,
        })
      }
      const rawObjectUrl = URL.createObjectURL(blob)
      let nextObjectUrl = rawObjectUrl
      try {
        let image = await this.decodeImageUrl(rawObjectUrl)
        if (rotation) {
          const rotatedUrl = await this.canvasObjectUrl(this.rotatedImageCanvas(image, rotation))
          URL.revokeObjectURL(rawObjectUrl)
          nextObjectUrl = rotatedUrl
          image = await this.decodeImageUrl(nextObjectUrl)
        }
        const sourceChanged = url !== this.page.url || rotation !== this.normalizedRotation(this.rotation)
        if (sourceChanged || (requestId !== undefined && requestId !== this.requestId)) {
          URL.revokeObjectURL(nextObjectUrl)
          return image
        }
        const previousObjectUrl = this.objectUrl
        this.objectUrl = nextObjectUrl
        this.objectUrlSource = sourceKey
        if (previousObjectUrl && previousObjectUrl !== nextObjectUrl) URL.revokeObjectURL(previousObjectUrl)
        return image
      } catch (e) {
        URL.revokeObjectURL(nextObjectUrl)
        throw e
      }
    },
    decodeImageUrl(url: string): Promise<HTMLImageElement> {
      return new Promise((resolve, reject) => {
        const image = new Image()
        image.onload = () => image.naturalWidth && image.naturalHeight ? resolve(image) : reject(new Error('Decoded image is empty'))
        image.onerror = () => reject(new Error('Unable to decode page image'))
        image.src = url
      })
    },
    canvasObjectUrl(canvas: HTMLCanvasElement): Promise<string> {
      return new Promise((resolve, reject) => {
        canvas.toBlob(blob => {
          if (blob) resolve(URL.createObjectURL(blob))
          else reject(new Error('Unable to encode rotated page image'))
        }, 'image/jpeg', 0.95)
      })
    },
    pageImageUrl(url: string): string {
      return canonicalPageImageUrl(url)
    },
    rotatedImageCanvas(image: HTMLImageElement, degrees: number): HTMLCanvasElement {
      const rotation = this.normalizedRotation(degrees)
      const quarterTurn = Math.abs(rotation) === 90
      const canvas = document.createElement('canvas')
      canvas.width = quarterTurn ? image.naturalHeight : image.naturalWidth
      canvas.height = quarterTurn ? image.naturalWidth : image.naturalHeight
      const context = this.canvasContext(canvas, true)
      if (!context) return canvas
      context.fillStyle = this.pageBackground || '#fff'
      context.fillRect(0, 0, canvas.width, canvas.height)
      context.translate(canvas.width / 2, canvas.height / 2)
      context.rotate(rotation * Math.PI / 180)
      context.drawImage(image, -image.naturalWidth / 2, -image.naturalHeight / 2)
      return canvas
    },
    normalizedRotation(value: number): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 0
      const rounded = Math.round(numberValue / 90) * 90
      const normalized = ((rounded % 360) + 360) % 360
      if (normalized === 90) return 90
      if (normalized === 180) return 180
      if (normalized === 270) return -90
      return 0
    },
    canvasContext(canvas: HTMLCanvasElement, willReadFrequently: boolean = true): CanvasRenderingContext2D | null {
      if (willReadFrequently) return canvas.getContext('2d', {willReadFrequently: true})
      return canvas.getContext('2d')
    },
    wordOutputBackground(): string {
      return this.darkDisplay ? '#000' : '#fff'
    },
    fillWordSliceBackground(context: CanvasRenderingContext2D, width: number, height: number) {
      context.fillStyle = this.wordOutputBackground()
      context.fillRect(0, 0, width, height)
    },
    preprocessSourceCanvas(context: CanvasRenderingContext2D, width: number, height: number) {
      const bgMode = this.optimizeBackground || this.removeBackground
      if (bgMode === 'none' && this.removeWatermark === 'none') return
      const sourceDark = this.sourceBackgroundLuma() < 128
      preprocessDocumentCanvas(context, width, height, {
        optimizeBackground: bgMode,
        removeBackground: bgMode,
        removeWatermark: this.removeWatermark,
        targetDark: sourceDark,
      })
      if (bgMode !== 'none') {
        this.pageBackground = sourceDark ? '#000' : '#fff'
      }
    },
    enhanceSourceCanvas(context: CanvasRenderingContext2D, width: number, height: number) {
      if (!this.contrastEnhancement || this.darkDisplay || this.matchBackgroundMode === 'original') return
      enhanceTextContrast(context, width, height, {
        enabled: this.contrastEnhancement,
        nightDisplay: false,
        matchBackground: false,
      })
      this.pageBackground = '#fff'
    },
    async fillPendingWordSlices(
      sourceCanvas: HTMLCanvasElement,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      pendingWords: Array<{itemIndex: number, word: WordBlock}>,
      items: K2Item[],
    ) {
      if (pendingWords.length === 0) return

      const sourceContext = this.canvasContext(sourceCanvas)
      if (sourceContext) {
        const pageData = sourceContext.getImageData(0, 0, sourceCanvas.width, sourceCanvas.height)
        const slices = await this.sliceWordsInWorker(
          pageData.data,
          pageData.width,
          pageData.height,
          pendingWords.map(pending => ({x: pending.word.x, y: pending.word.y, w: pending.word.w, h: pending.word.h})),
          this.wordOutputBackground(),
        )
        if (slices && slices.length === pendingWords.length) {
          slices.forEach((slice, index) => {
            items[pendingWords[index].itemIndex].src = slice
          })
          return
        }
      }

      let rendered = 0
      for (const pending of pendingWords) {
        const word = pending.word
        sliceCanvas.width = word.w
        sliceCanvas.height = word.h
        this.fillWordSliceBackground(sliceContext, word.w, word.h)
        sliceContext.drawImage(sourceCanvas, word.x, word.y, word.w, word.h, 0, 0, word.w, word.h)
        if (!this.pageSliceEffectsApplied) this.applyWordSliceEffects(sliceContext, word.w, word.h)
        items[pending.itemIndex].src = sliceCanvas.toDataURL(K2_SLICE_MIME, K2_SLICE_QUALITY)
        rendered++
        if (rendered % K2_YIELD_EVERY_WORDS === 0) await this.yieldToBrowser()
      }
    },
    supportsK2SliceWorker(): boolean {
      return typeof Worker !== 'undefined'
        && typeof (globalThis as any).OffscreenCanvas !== 'undefined'
        && typeof (globalThis as any).FileReaderSync !== 'undefined'
    },
    async sliceWordsInWorker(
      pixels: Uint8ClampedArray,
      width: number,
      height: number,
      words: Array<{x: number, y: number, w: number, h: number}>,
      background: string,
    ): Promise<string[] | undefined> {
      if (words.length === 0 || !this.supportsK2SliceWorker()) return undefined
      let worker: Worker | undefined
      try {
        worker = k2SlicePool().acquire()
        if (!worker) return undefined
        const activeWorker = worker
        const requestId = ++this.k2SliceRequestId
        return await new Promise<string[] | undefined>(resolve => {
          activeWorker.onmessage = (event: MessageEvent<any>) => {
            const response = event.data
            if (!response || response.requestId !== requestId) return
            resolve(response.type === 'sliced' && Array.isArray(response.slices) ? response.slices : undefined)
          }
          activeWorker.onerror = () => resolve(undefined)
          activeWorker.postMessage({
            type: 'slice',
            requestId,
            pixels,
            width,
            height,
            words,
            mimeType: K2_SLICE_MIME,
            quality: K2_SLICE_QUALITY,
            background,
          }, [pixels.buffer])
        })
      } catch (e) {
        return undefined
      } finally {
        if (worker) k2SlicePool().release(worker)
      }
    },
    needsWordSliceEffects(): boolean {
      const textModeEnabled = this.matchBackgroundMode !== 'original'
      const originalDarkMode = this.matchBackgroundMode === 'original' && this.darkDisplay
      const needsStroke = this.strokeStrength > 0 && textModeEnabled
      const needsContrast = this.contrastEnhancement || this.matchBackground || textModeEnabled || originalDarkMode
      return needsStroke || needsContrast
    },
    applyPageSliceEffects(context: CanvasRenderingContext2D, width: number, height: number) {
      if (width <= 0 || height <= 0) return
      const textModeEnabled = this.matchBackgroundMode !== 'original'
      const originalDarkMode = this.matchBackgroundMode === 'original' && this.darkDisplay
      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      if (this.strokeStrength > 0 && textModeEnabled) this.strengthenInkData(data, width, height)
      if (this.contrastEnhancement || this.matchBackground || textModeEnabled || originalDarkMode) {
        enhanceTextContrastData(data, width, height, {
          enabled: this.contrastEnhancement,
          nightDisplay: this.darkDisplay,
          matchBackground: this.matchBackground,
          matchBackgroundMode: this.matchBackgroundMode,
          backgroundLuma: this.sourceBackgroundLuma(),
        })
      }
      context.putImageData(imageData, 0, 0)
    },
    async yieldToBrowser() {
      await new Promise<void>(resolve => {
        let settled = false
        const finish = () => {
          if (settled) return
          settled = true
          resolve()
        }
        if (typeof requestAnimationFrame === 'function') requestAnimationFrame(finish)
        setTimeout(finish, 32)
      })
    },
    applyWordSliceEffects(context: CanvasRenderingContext2D, width: number, height: number) {
      const textModeEnabled = this.matchBackgroundMode !== 'original'
      const originalDarkMode = this.matchBackgroundMode === 'original' && this.darkDisplay
      const needsStroke = this.strokeStrength > 0 && this.matchBackgroundMode !== 'original'
      const needsContrast = this.contrastEnhancement || this.matchBackground || textModeEnabled || originalDarkMode
      if (!needsStroke && !needsContrast) return

      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      if (needsStroke) this.strengthenInkData(data, width, height)
      if (needsContrast) {
        enhanceTextContrastData(data, width, height, {
          enabled: this.contrastEnhancement,
          nightDisplay: this.darkDisplay,
          matchBackground: this.matchBackground,
          matchBackgroundMode: this.matchBackgroundMode,
          backgroundLuma: this.sourceBackgroundLuma(),
        })
      }
      context.putImageData(imageData, 0, 0)
    },
    finishWordSlice(context: CanvasRenderingContext2D, width: number, height: number) {
      const textModeEnabled = this.matchBackgroundMode !== 'original'
      const originalDarkMode = this.matchBackgroundMode === 'original' && this.darkDisplay
      if (this.contrastEnhancement || this.matchBackground || textModeEnabled || originalDarkMode) {
        enhanceTextContrast(context, width, height, {
          enabled: this.contrastEnhancement,
          nightDisplay: this.darkDisplay,
          matchBackground: this.matchBackground,
          matchBackgroundMode: this.matchBackgroundMode,
          backgroundLuma: this.sourceBackgroundLuma(),
        })
        return
      }
      if (!this.darkDisplay) return

      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      const threshold = Math.min(245, this.clampNumber(this.threshold, 50, 230, DEFAULT_THRESHOLD) + 18)
      const sourceDark = this.sourceBackgroundLuma() < 128
      const edgeRows = this.lineLikeEdgeRows(data, width, height, threshold, sourceDark)
      const edgeColumns = this.lineLikeEdgeColumns(data, width, height, threshold, sourceDark)

      for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
          const offset = (y * width + x) * 4
          if (edgeRows.has(y) || edgeColumns.has(x) || data[offset + 3] === 0) {
            this.setDarkBackgroundPixel(data, offset)
            continue
          }

          const luma = this.pixelLuma(data, offset)
          const foreground = this.darkForegroundAmount(luma, threshold, sourceDark)
          const value = Math.round(255 * foreground)
          data[offset] = value
          data[offset + 1] = value
          data[offset + 2] = value
          data[offset + 3] = 255
        }
      }

      context.putImageData(imageData, 0, 0)
    },
    lineLikeEdgeRows(data: Uint8ClampedArray, width: number, height: number, threshold: number, sourceDark: boolean): Set<number> {
      const rows = new Set<number>()
      if (width < 8 || height < 8) return rows
      const edgeBand = Math.min(2, Math.floor(height / 4))
      for (let i = 0; i < edgeBand; i++) {
        if (this.isLineLikeEdge(data, width, height, i, true, threshold, sourceDark)) rows.add(i)
        const bottom = height - 1 - i
        if (this.isLineLikeEdge(data, width, height, bottom, true, threshold, sourceDark)) rows.add(bottom)
      }
      return rows
    },
    lineLikeEdgeColumns(data: Uint8ClampedArray, width: number, height: number, threshold: number, sourceDark: boolean): Set<number> {
      const columns = new Set<number>()
      if (width < 8 || height < 8) return columns
      const edgeBand = Math.min(2, Math.floor(width / 4))
      for (let i = 0; i < edgeBand; i++) {
        if (this.isLineLikeEdge(data, width, height, i, false, threshold, sourceDark)) columns.add(i)
        const right = width - 1 - i
        if (this.isLineLikeEdge(data, width, height, right, false, threshold, sourceDark)) columns.add(right)
      }
      return columns
    },
    isLineLikeEdge(data: Uint8ClampedArray, width: number, height: number, index: number, horizontal: boolean, threshold: number, sourceDark: boolean): boolean {
      const length = horizontal ? width : height
      let count = 0
      let run = 0
      let longestRun = 0
      for (let i = 0; i < length; i++) {
        const x = horizontal ? i : index
        const y = horizontal ? index : i
        const offset = (y * width + x) * 4
        if (this.isForegroundPixel(data, offset, threshold, sourceDark)) {
          count++
          run++
          longestRun = Math.max(longestRun, run)
        } else {
          run = 0
        }
      }
      return longestRun >= Math.max(8, Math.floor(length * 0.7)) || count >= Math.floor(length * 0.8)
    },
    isForegroundPixel(data: Uint8ClampedArray, offset: number, threshold: number, sourceDark: boolean): boolean {
      if (data[offset + 3] === 0) return false
      const luma = this.pixelLuma(data, offset)
      return sourceDark ? luma > threshold : luma < threshold
    },
    pixelLuma(data: Uint8ClampedArray, offset: number): number {
      return 0.299 * data[offset] + 0.587 * data[offset + 1] + 0.114 * data[offset + 2]
    },
    darkForegroundAmount(luma: number, threshold: number, sourceDark: boolean): number {
      if (sourceDark) {
        if (luma <= threshold) return 0
        return Math.pow((luma - threshold) / Math.max(1, 255 - threshold), 0.7)
      }
      if (luma >= threshold) return 0
      return Math.pow((threshold - luma) / Math.max(1, threshold), 0.7)
    },
    setDarkBackgroundPixel(data: Uint8ClampedArray, offset: number) {
      data[offset] = 0
      data[offset + 1] = 0
      data[offset + 2] = 0
      data[offset + 3] = 255
    },
    sourceBackgroundLuma(): number {
      const color = this.parseColor(this.pageBackground)
      if (!color) return 255
      return 0.299 * color.r + 0.587 * color.g + 0.114 * color.b
    },
    parseColor(color: string): {r: number, g: number, b: number} | undefined {
      const normalized = (color || '').trim().toLowerCase()
      if (normalized === 'white') return {r: 255, g: 255, b: 255}
      if (normalized === 'black') return {r: 0, g: 0, b: 0}
      const rgbMatch = normalized.match(/^rgba?\((\d+),\s*(\d+),\s*(\d+)/)
      if (rgbMatch) return {r: Number(rgbMatch[1]), g: Number(rgbMatch[2]), b: Number(rgbMatch[3])}
      const hexMatch = normalized.match(/^#([0-9a-f]{3}|[0-9a-f]{6})$/)
      if (!hexMatch) return undefined
      const hex = hexMatch[1]
      if (hex.length === 3) {
        return {
          r: parseInt(hex[0] + hex[0], 16),
          g: parseInt(hex[1] + hex[1], 16),
          b: parseInt(hex[2] + hex[2], 16),
        }
      }
      return {
        r: parseInt(hex.slice(0, 2), 16),
        g: parseInt(hex.slice(2, 4), 16),
        b: parseInt(hex.slice(4, 6), 16),
      }
    },
    detectionCanvasSource(sourceCanvas: HTMLCanvasElement): DetectionCanvasSource {
      const scale = this.detectionScale(sourceCanvas.width, sourceCanvas.height)
      if (scale >= 0.995) return {canvas: sourceCanvas, scale: 1}

      const canvas = document.createElement('canvas')
      canvas.width = Math.max(1, Math.round(sourceCanvas.width * scale))
      canvas.height = Math.max(1, Math.round(sourceCanvas.height * scale))
      const context = this.canvasContext(canvas, true)
      if (!context) return {canvas: sourceCanvas, scale: 1}
      context.imageSmoothingEnabled = true
      context.imageSmoothingQuality = 'high'
      context.fillStyle = this.pageBackground || '#fff'
      context.fillRect(0, 0, canvas.width, canvas.height)
      context.drawImage(sourceCanvas, 0, 0, sourceCanvas.width, sourceCanvas.height, 0, 0, canvas.width, canvas.height)
      return {canvas, scale}
    },
    detectionScale(width: number, height: number): number {
      const maxSideScale = DETECTION_MAX_SIDE / Math.max(width, height)
      const maxPixelScale = Math.sqrt(DETECTION_MAX_PIXELS / Math.max(1, width * height))
      return Math.min(1, Math.max(DETECTION_MIN_SCALE, Math.min(maxSideScale, maxPixelScale)))
    },
    scaleRoi(roi: Roi, scale: number, width: number, height: number): Roi {
      if (scale === 1) return this.clampRoi(roi, width, height)
      const x = Math.floor(roi.x * scale)
      const y = Math.floor(roi.y * scale)
      const right = Math.ceil((roi.x + roi.w) * scale)
      const bottom = Math.ceil((roi.y + roi.h) * scale)
      return this.clampRoi({x, y, w: right - x, h: bottom - y}, width, height)
    },
    scaleWordLines(lines: WordLine[], scale: number, width: number, height: number): WordLine[] {
      if (scale === 1) return lines
      return lines.map(line => ({
        column: this.scaleColumn(line.column, scale, width, height),
        row: {
          start: this.clampNumber(Math.floor(line.row.start / scale), 0, Math.max(0, height - 1), 0),
          end: this.clampNumber(Math.ceil(line.row.end / scale), 1, height, height),
          rowInk: [],
        },
        words: line.words.map(word => this.scaleWordBlock(word, scale, width, height)),
      }))
    },
    scaleImageRegions(regions: ImageRegion[], scale: number, width: number, height: number): ImageRegion[] {
      if (scale === 1) return regions.map(region => this.clampRoi(region, width, height))
      return regions.map(region => this.scaleWordBlock(region, scale, width, height))
    },
    scaleColumn(column: Column, scale: number, width: number, height: number): Column {
      return {
        start: this.clampNumber(Math.floor(column.start / scale), 0, Math.max(0, width - 1), 0),
        end: this.clampNumber(Math.ceil(column.end / scale), 1, width, width),
        roi: this.scaleWordBlock(column.roi, scale, width, height),
      }
    },
    scaleWordBlock(block: WordBlock, scale: number, width: number, height: number): WordBlock {
      const x = this.clampNumber(Math.floor(block.x / scale), 0, Math.max(0, width - 1), 0)
      const y = this.clampNumber(Math.floor(block.y / scale), 0, Math.max(0, height - 1), 0)
      const right = this.clampNumber(Math.ceil((block.x + block.w) / scale), x + 1, width, width)
      const bottom = this.clampNumber(Math.ceil((block.y + block.h) / scale), y + 1, height, height)
      return {x, y, w: right - x, h: bottom - y}
    },
    revokeObjectUrl() {
      if (this.objectUrl) URL.revokeObjectURL(this.objectUrl)
      this.objectUrl = ''
      this.objectUrlSource = ''
      this.imageSize = {w: 0, h: 0}
    },
    buildInkMap(imageData: ImageData, width: number, height: number): Uint8Array {
      const pixels = imageData.data
      const ink = new Uint8Array(width * height)
      const threshold = this.clampNumber(this.threshold, 50, 230, DEFAULT_THRESHOLD)
      const isDark = this.pageBackground ? this.isDarkPageBackground(this.pageBackground) : false
      const effectiveThreshold = isDark ? Math.max(30, 255 - threshold) : threshold

      for (let i = 0; i < width * height; i++) {
        const offset = i * 4
        if (pixels[offset + 3] === 0) continue
        const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
        if (isDark ? luma > effectiveThreshold : luma < effectiveThreshold) ink[i] = 1
      }

      return ink
    },
    isDarkPageBackground(color: string): boolean {
      const match = color.match(/\d+/g)
      if (match && match.length >= 3) {
        const r = parseInt(match[0], 10)
        const g = parseInt(match[1], 10)
        const b = parseInt(match[2], 10)
        return (0.299 * r + 0.587 * g + 0.114 * b) < 128
      }
      return false
    },
    detectImageRegions(pixels: Uint8ClampedArray, width: number, height: number, roi: Roi, threshold: number): ImageRegion[] {
      const tileSize = Math.max(12, Math.min(28, Math.round(Math.min(roi.w, roi.h) / 64)))
      const tileColumns = Math.ceil(roi.w / tileSize)
      const tileRows = Math.ceil(roi.h / tileSize)
      const tileCount = tileColumns * tileRows
      const candidates = new Uint8Array(tileCount)
      const coloredTiles = new Uint8Array(tileCount)
      const denseTiles = new Uint8Array(tileCount)
      const texturedTiles = new Uint8Array(tileCount)

      for (let tileY = 0; tileY < tileRows; tileY++) {
        for (let tileX = 0; tileX < tileColumns; tileX++) {
          const xStart = roi.x + tileX * tileSize
          const yStart = roi.y + tileY * tileSize
          const xEnd = Math.min(roi.x + roi.w, xStart + tileSize)
          const yEnd = Math.min(roi.y + roi.h, yStart + tileSize)
          const metrics = this.imageTileMetrics(pixels, width, xStart, yStart, xEnd, yEnd, threshold)
          const index = tileY * tileColumns + tileX
          const colored = metrics.coloredRatio >= 0.055
          const dense = metrics.inkRatio >= 0.24 && metrics.coveredRatio >= 0.20
          const textured = metrics.inkRatio >= 0.08 && metrics.coveredRatio >= 0.18 && metrics.lumaStdDev >= 38

          if (colored || dense || textured) candidates[index] = 1
          if (colored) coloredTiles[index] = 1
          if (dense) denseTiles[index] = 1
          if (textured) texturedTiles[index] = 1
        }
      }

      const regions = this.collectImageRegions(candidates, coloredTiles, denseTiles, texturedTiles, tileColumns, tileRows, tileSize, roi)
        .flatMap(region => this.splitImageRegion(pixels, width, region, threshold))
      return this.expandImageRegions(regions, Math.max(2, Math.round(tileSize * 0.6)), roi, width, height)
    },
    imageTileMetrics(
      pixels: Uint8ClampedArray,
      width: number,
      xStart: number,
      yStart: number,
      xEnd: number,
      yEnd: number,
      threshold: number,
    ): {inkRatio: number, coloredRatio: number, coveredRatio: number, lumaStdDev: number} {
      let pixelsCount = 0
      let inkPixels = 0
      let coloredPixels = 0
      let coveredPixels = 0
      let lumaSum = 0
      let lumaSquareSum = 0
      const coverageThreshold = Math.min(248, threshold + 42)

      for (let y = yStart; y < yEnd; y++) {
        for (let x = xStart; x < xEnd; x++) {
          const offset = (y * width + x) * 4
          const alpha = pixels[offset + 3]
          if (alpha === 0) continue
          const r = pixels[offset]
          const g = pixels[offset + 1]
          const b = pixels[offset + 2]
          const max = Math.max(r, g, b)
          const min = Math.min(r, g, b)
          const luma = 0.299 * r + 0.587 * g + 0.114 * b
          pixelsCount++
          lumaSum += luma
          lumaSquareSum += luma * luma
          if (luma < threshold) inkPixels++
          if (luma < coverageThreshold) coveredPixels++
          if (max - min >= 28 && max > 36) coloredPixels++
        }
      }

      if (pixelsCount === 0) return {inkRatio: 0, coloredRatio: 0, coveredRatio: 0, lumaStdDev: 0}
      const mean = lumaSum / pixelsCount
      const variance = Math.max(0, lumaSquareSum / pixelsCount - mean * mean)
      return {
        inkRatio: inkPixels / pixelsCount,
        coloredRatio: coloredPixels / pixelsCount,
        coveredRatio: coveredPixels / pixelsCount,
        lumaStdDev: Math.sqrt(variance),
      }
    },
    collectImageRegions(
      candidates: Uint8Array,
      coloredTiles: Uint8Array,
      denseTiles: Uint8Array,
      texturedTiles: Uint8Array,
      tileColumns: number,
      tileRows: number,
      tileSize: number,
      roi: Roi,
    ): ImageRegion[] {
      const visited = new Uint8Array(candidates.length)
      const regions = [] as ImageRegion[]

      for (let start = 0; start < candidates.length; start++) {
        if (!candidates[start] || visited[start]) continue
        const queue = [start]
        visited[start] = 1
        let minTileX = tileColumns
        let minTileY = tileRows
        let maxTileX = 0
        let maxTileY = 0
        let componentTiles = 0
        let componentColoredTiles = 0
        let componentDenseTiles = 0
        let componentTexturedTiles = 0

        for (let cursor = 0; cursor < queue.length; cursor++) {
          const index = queue[cursor]
          const tileX = index % tileColumns
          const tileY = Math.floor(index / tileColumns)
          minTileX = Math.min(minTileX, tileX)
          minTileY = Math.min(minTileY, tileY)
          maxTileX = Math.max(maxTileX, tileX)
          maxTileY = Math.max(maxTileY, tileY)
          componentTiles++
          if (coloredTiles[index]) componentColoredTiles++
          if (denseTiles[index]) componentDenseTiles++
          if (texturedTiles[index]) componentTexturedTiles++

          this.neighborImageTiles(tileX, tileY, tileColumns, tileRows).forEach(next => {
            if (!candidates[next] || visited[next]) return
            visited[next] = 1
            queue.push(next)
          })
        }

        const region = this.imageRegionFromTiles(minTileX, minTileY, maxTileX, maxTileY, tileSize, roi)
        if (this.isLikelyImageRegion(region, roi, componentTiles, componentColoredTiles, componentDenseTiles, componentTexturedTiles, minTileX, minTileY, maxTileX, maxTileY)) {
          regions.push(region)
        }
      }

      return this.mergeImageRegions(regions)
    },
    neighborImageTiles(tileX: number, tileY: number, tileColumns: number, tileRows: number): number[] {
      const neighbors = [] as number[]
      if (tileX > 0) neighbors.push(tileY * tileColumns + tileX - 1)
      if (tileX < tileColumns - 1) neighbors.push(tileY * tileColumns + tileX + 1)
      if (tileY > 0) neighbors.push((tileY - 1) * tileColumns + tileX)
      if (tileY < tileRows - 1) neighbors.push((tileY + 1) * tileColumns + tileX)
      return neighbors
    },
    imageRegionFromTiles(minTileX: number, minTileY: number, maxTileX: number, maxTileY: number, tileSize: number, roi: Roi): ImageRegion {
      const x = roi.x + minTileX * tileSize
      const y = roi.y + minTileY * tileSize
      const right = Math.min(roi.x + roi.w, roi.x + (maxTileX + 1) * tileSize)
      const bottom = Math.min(roi.y + roi.h, roi.y + (maxTileY + 1) * tileSize)
      return {x, y, w: right - x, h: bottom - y}
    },
    isLikelyImageRegion(
      region: ImageRegion,
      roi: Roi,
      componentTiles: number,
      componentColoredTiles: number,
      componentDenseTiles: number,
      componentTexturedTiles: number,
      minTileX: number,
      minTileY: number,
      maxTileX: number,
      maxTileY: number,
    ): boolean {
      const rectTiles = Math.max(1, (maxTileX - minTileX + 1) * (maxTileY - minTileY + 1))
      const fillRatio = componentTiles / rectTiles
      const coloredRatio = componentColoredTiles / Math.max(1, componentTiles)
      const denseRatio = componentDenseTiles / Math.max(1, componentTiles)
      const texturedRatio = componentTexturedTiles / Math.max(1, componentTiles)
      const roiArea = Math.max(1, roi.w * roi.h)
      const areaRatio = region.w * region.h / roiArea
      const minWidth = Math.max(44, roi.w * 0.08)
      const minHeight = Math.max(36, roi.h * 0.04)
      const spansTextColumn = region.w >= minWidth && region.h >= minHeight
      const colorImage = coloredRatio >= 0.22 && areaRatio >= 0.008 && fillRatio >= 0.16
      const denseGraphic = denseRatio >= 0.34 && areaRatio >= 0.016 && fillRatio >= 0.20
      const texturedGraphic = texturedRatio >= 0.42 && areaRatio >= 0.018 && fillRatio >= 0.22

      return spansTextColumn && (colorImage || denseGraphic || texturedGraphic)
    },
    splitColorImageRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion): ImageRegion[] {
      if (region.w < 80 || region.h < 60) return [region]
      const right = region.x + region.w
      const bottom = region.y + region.h
      const stepX = Math.max(1, Math.round(region.w / 700))
      const rowColorCounts = new Array(region.h).fill(0)
      let sampledColoredPixels = 0

      for (let y = region.y; y < bottom; y++) {
        let count = 0
        for (let x = region.x; x < right; x += stepX) {
          const offset = (y * width + x) * 4
          if (!this.isColoredPixel(pixels, offset)) continue
          count++
        }
        rowColorCounts[y - region.y] = count
        sampledColoredPixels += count
      }

      if (sampledColoredPixels < 16) return [region]

      const minimumRowColor = Math.max(3, Math.round((region.w / stepX) * 0.018))
      const maxGap = Math.max(6, Math.round(region.h * 0.025))
      const bands = [] as Array<{start: number, end: number}>
      let start = -1
      let lastColor = -1
      rowColorCounts.forEach((count, index) => {
        if (count >= minimumRowColor) {
          if (start < 0) start = index
          lastColor = index
        } else if (start >= 0 && index - lastColor > maxGap) {
          bands.push({start: region.y + start, end: region.y + lastColor + 1})
          start = -1
        }
      })
      if (start >= 0) bands.push({start: region.y + start, end: region.y + lastColor + 1})

      const paddingX = Math.max(8, Math.round(region.w * 0.025))
      const paddingY = Math.max(8, Math.round(region.h * 0.025))
      return bands
        .map(band => this.colorBoundsInBand(pixels, width, region, band, stepX, paddingX, paddingY))
        .filter((colorRegion): colorRegion is ImageRegion =>
          !!colorRegion &&
          colorRegion.w >= Math.max(72, region.w * 0.20) &&
          colorRegion.h >= Math.max(36, region.h * 0.08) &&
          colorRegion.w * colorRegion.h >= region.w * region.h * 0.025 &&
          this.colorCoverage(pixels, width, colorRegion, stepX) >= 0.22,
        )
    },
    splitImageRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): ImageRegion[] {
      const colorRegions = this.splitColorImageRegion(pixels, width, region)
      if (colorRegions.length === 0) return []
      if (colorRegions.length !== 1 || !this.sameImageRegion(colorRegions[0], region)) return colorRegions
      return this.splitDenseImageRegion(pixels, width, region, threshold)
    },
    splitDenseImageRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): ImageRegion[] {
      if (region.w < 80 || region.h < 60) return [region]
      const right = region.x + region.w
      const bottom = region.y + region.h
      const columnInk = new Array(region.w).fill(0)

      for (let x = region.x; x < right; x++) {
        let count = 0
        for (let y = region.y; y < bottom; y++) {
          if (this.pixelIsInk(pixels, width, x, y, threshold)) count++
        }
        columnInk[x - region.x] = count
      }

      const minimumColumnInk = Math.max(8, Math.round(region.h * 0.16))
      const maxGap = Math.max(4, Math.round(region.w * 0.018))
      const bands = [] as Array<{start: number, end: number}>
      let start = -1
      let lastInk = -1
      columnInk.forEach((count, index) => {
        if (count >= minimumColumnInk) {
          if (start < 0) start = index
          lastInk = index
        } else if (start >= 0 && index - lastInk > maxGap) {
          bands.push({start: region.x + start, end: region.x + lastInk + 1})
          start = -1
        }
      })
      if (start >= 0) bands.push({start: region.x + start, end: region.x + lastInk + 1})

      const paddingX = Math.max(8, Math.round(region.w * 0.025))
      const paddingY = Math.max(8, Math.round(region.h * 0.025))
      const denseRegions = bands
        .map(band => this.denseBoundsInColumnBand(pixels, width, region, band, threshold, paddingX, paddingY))
        .filter((denseRegion): denseRegion is ImageRegion =>
          !!denseRegion &&
          denseRegion.w >= Math.max(44, region.w * 0.08) &&
          denseRegion.h >= Math.max(36, region.h * 0.08) &&
          denseRegion.w * denseRegion.h >= region.w * region.h * 0.012 &&
          this.denseInkCoverage(pixels, width, denseRegion, threshold) >= 0.10,
        )

      return denseRegions.length > 0 ? denseRegions : [region]
    },
    denseBoundsInColumnBand(
      pixels: Uint8ClampedArray,
      width: number,
      region: ImageRegion,
      band: {start: number, end: number},
      threshold: number,
      paddingX: number,
      paddingY: number,
    ): ImageRegion | undefined {
      let left = band.end
      let top = region.y + region.h
      let denseRight = band.start - 1
      let denseBottom = region.y - 1

      for (let x = band.start; x < band.end; x++) {
        for (let y = region.y; y < region.y + region.h; y++) {
          if (!this.pixelIsInk(pixels, width, x, y, threshold)) continue
          left = Math.min(left, x)
          top = Math.min(top, y)
          denseRight = Math.max(denseRight, x)
          denseBottom = Math.max(denseBottom, y)
        }
      }

      if (denseRight < left || denseBottom < top) return undefined
      const x = Math.max(region.x, left - paddingX)
      const y = Math.max(region.y, top - paddingY)
      const tightenedRight = Math.min(region.x + region.w, denseRight + paddingX + 1)
      const tightenedBottom = Math.min(region.y + region.h, denseBottom + paddingY + 1)
      return {x, y, w: Math.max(1, tightenedRight - x), h: Math.max(1, tightenedBottom - y)}
    },
    denseInkCoverage(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): number {
      const step = Math.max(1, Math.round(Math.sqrt(Math.max(1, region.w * region.h) / 40000)))
      let sampled = 0
      let ink = 0
      for (let y = region.y; y < region.y + region.h; y += step) {
        for (let x = region.x; x < region.x + region.w; x += step) {
          sampled++
          if (this.pixelIsInk(pixels, width, x, y, threshold)) ink++
        }
      }
      return sampled === 0 ? 0 : ink / sampled
    },
    sameImageRegion(a: ImageRegion, b: ImageRegion): boolean {
      return a.x === b.x && a.y === b.y && a.w === b.w && a.h === b.h
    },
    colorBoundsInBand(
      pixels: Uint8ClampedArray,
      width: number,
      region: ImageRegion,
      band: {start: number, end: number},
      stepX: number,
      paddingX: number,
      paddingY: number,
    ): ImageRegion | undefined {
      const right = region.x + region.w
      let left = right
      let top = band.end
      let colorRight = region.x - 1
      let colorBottom = band.start - 1

      for (let y = band.start; y < band.end; y++) {
        for (let x = region.x; x < right; x += stepX) {
          const offset = (y * width + x) * 4
          if (!this.isColoredPixel(pixels, offset)) continue
          left = Math.min(left, x)
          top = Math.min(top, y)
          colorRight = Math.max(colorRight, x)
          colorBottom = Math.max(colorBottom, y)
        }
      }

      if (colorRight < left || colorBottom < top) return undefined
      const x = Math.max(region.x, left - paddingX)
      const y = Math.max(region.y, top - paddingY)
      const tightenedRight = Math.min(region.x + region.w, colorRight + paddingX + stepX)
      const tightenedBottom = Math.min(region.y + region.h, colorBottom + paddingY + 1)
      return {x, y, w: Math.max(1, tightenedRight - x), h: Math.max(1, tightenedBottom - y)}
    },
    colorCoverage(pixels: Uint8ClampedArray, width: number, region: ImageRegion, stepX: number): number {
      let sampled = 0
      let colored = 0
      const stepY = Math.max(1, Math.round(region.h / 700))

      for (let y = region.y; y < region.y + region.h; y += stepY) {
        for (let x = region.x; x < region.x + region.w; x += stepX) {
          sampled++
          if (this.isColoredPixel(pixels, (y * width + x) * 4)) colored++
        }
      }

      return sampled === 0 ? 0 : colored / sampled
    },
    isColoredPixel(pixels: Uint8ClampedArray, offset: number): boolean {
      if (pixels[offset + 3] === 0) return false
      const max = Math.max(pixels[offset], pixels[offset + 1], pixels[offset + 2])
      const min = Math.min(pixels[offset], pixels[offset + 1], pixels[offset + 2])
      return max - min >= 28 && max > 36
    },
    pixelIsInk(pixels: Uint8ClampedArray, width: number, x: number, y: number, threshold: number): boolean {
      const offset = (y * width + x) * 4
      const alpha = pixels[offset + 3]
      const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
      return alpha !== 0 && luma < threshold
    },
    mergeImageRegions(regions: ImageRegion[]): ImageRegion[] {
      if (regions.length <= 1) return regions
      const merged = [] as ImageRegion[]

      regions
        .slice()
        .sort((a, b) => a.y - b.y || a.x - b.x)
        .forEach(region => {
          const target = merged.find(existing => this.imageRegionsTouch(existing, region))
          if (target) {
            const left = Math.min(target.x, region.x)
            const top = Math.min(target.y, region.y)
            const right = Math.max(target.x + target.w, region.x + region.w)
            const bottom = Math.max(target.y + target.h, region.y + region.h)
            target.x = left
            target.y = top
            target.w = right - left
            target.h = bottom - top
          } else {
            merged.push({...region})
          }
        })

      return merged
    },
    imageRegionsTouch(a: ImageRegion, b: ImageRegion): boolean {
      const gap = 4
      return a.x <= b.x + b.w + gap &&
        a.x + a.w + gap >= b.x &&
        a.y <= b.y + b.h + gap &&
        a.y + a.h + gap >= b.y
    },
    expandImageRegions(regions: ImageRegion[], padding: number, roi: Roi, width: number, height: number): ImageRegion[] {
      if (regions.length === 0) return regions
      const rightLimit = Math.min(width, roi.x + roi.w)
      const bottomLimit = Math.min(height, roi.y + roi.h)
      const expanded = regions.map(region => {
        const x = Math.max(roi.x, Math.floor(region.x - padding))
        const y = Math.max(roi.y, Math.floor(region.y - padding))
        const right = Math.min(rightLimit, Math.ceil(region.x + region.w + padding))
        const bottom = Math.min(bottomLimit, Math.ceil(region.y + region.h + padding))
        return {x, y, w: Math.max(1, right - x), h: Math.max(1, bottom - y)}
      })
      return this.mergeImageRegions(expanded)
    },
    clearImageRegions(ink: Uint8Array, width: number, height: number, regions: ImageRegion[]): Uint8Array {
      if (regions.length === 0) return ink
      const cleared = new Uint8Array(ink)
      regions.forEach(region => {
        const left = this.clampNumber(Math.floor(region.x), 0, width - 1, 0)
        const top = this.clampNumber(Math.floor(region.y), 0, height - 1, 0)
        const right = this.clampNumber(Math.ceil(region.x + region.w), left + 1, width, width)
        const bottom = this.clampNumber(Math.ceil(region.y + region.h), top + 1, height, height)
        for (let y = top; y < bottom; y++) {
          cleared.fill(0, y * width + left, y * width + right)
        }
      })
      return cleared
    },
    detectPageBackground(context: CanvasRenderingContext2D, width: number, height: number): string {
      const sampleSize = Math.max(2, Math.min(8, Math.floor(Math.min(width, height) * 0.01)))
      const marginX = Math.max(0, Math.min(width - sampleSize, Math.floor(width * 0.03)))
      const marginY = Math.max(0, Math.min(height - sampleSize, Math.floor(height * 0.03)))
      const positions = [
        {x: marginX, y: marginY},
        {x: Math.max(0, width - marginX - sampleSize), y: marginY},
        {x: marginX, y: Math.max(0, height - marginY - sampleSize)},
        {x: Math.max(0, width - marginX - sampleSize), y: Math.max(0, height - marginY - sampleSize)},
      ]
      let r = 0
      let g = 0
      let b = 0
      let count = 0

      positions.forEach(position => {
        const data = context.getImageData(position.x, position.y, sampleSize, sampleSize).data
        for (let i = 0; i < data.length; i += 4) {
          r += data[i]
          g += data[i + 1]
          b += data[i + 2]
          count++
        }
      })

      if (count === 0) return '#fff'
      return `rgb(${Math.round(r / count)}, ${Math.round(g / count)}, ${Math.round(b / count)})`
    },
    hasInk(ink: Uint8Array, width: number, height: number, x: number, y: number): boolean {
      return x >= 0 && x < width && y >= 0 && y < height && ink[y * width + x] === 1
    },
    detectRoi(ink: Uint8Array, width: number, height: number, coordinateScale: number = 1): Roi {
      if (this.cropRoi) return this.scaleRoi(this.cropRoi, coordinateScale, width, height)
      return this.detectContentRoi(ink, width, height)
    },
    syncCropRoisFromProps() {
      const odd = this.normalizedStoredRoi(this.cropRoisByParity.odd)
      const even = this.normalizedStoredRoi(this.cropRoisByParity.even)
      const explicit = (this.cropRoisByParity as any).explicit || {}
      this.$set(this.localCropRoisByParity, 'odd', odd)
      this.$set(this.localCropRoisByParity, 'even', even)
      this.$set(this.explicitCropRoisByParity, 'odd', odd ? explicit.odd !== false : false)
      this.$set(this.explicitCropRoisByParity, 'even', even ? explicit.even !== false : false)
    },
    effectiveCropRoi(parity: PageParity): Roi | undefined {
      if (this.explicitCropRoisByParity[parity]) {
        return this.localCropRoisByParity[parity]
      }
      const otherParity: PageParity = parity === 'odd' ? 'even' : 'odd'
      if (this.explicitCropRoisByParity[otherParity]) {
        return this.localCropRoisByParity[otherParity]
      }
      return this.localCropRoisByParity[parity]
    },
    normalizedStoredRoi(value: Roi | null | undefined): Roi | undefined {
      if (!value) return undefined
      const x = Number(value.x)
      const y = Number(value.y)
      const w = Number(value.w)
      const h = Number(value.h)
      if (![x, y, w, h].every(Number.isFinite) || w <= MIN_CROP_SIZE || h <= MIN_CROP_SIZE) return undefined
      return {x, y, w, h}
    },
    cropRoisPayload(): Record<PageParity, Roi | null> {
      const odd = this.localCropRoisByParity.odd || this.effectiveCropRoi('odd')
      const even = this.localCropRoisByParity.even || this.effectiveCropRoi('even')
      const hasAny = this.explicitCropRoisByParity.odd || this.explicitCropRoisByParity.even
      return {
        odd: hasAny && odd ? {...odd} : null,
        even: hasAny && even ? {...even} : null,
        explicit: {
          odd: this.explicitCropRoisByParity.odd,
          even: this.explicitCropRoisByParity.even,
        },
      } as Record<PageParity, Roi | null>
    },
    clampRoi(roi: Roi, width: number, height: number): Roi {
      const x = this.clampNumber(Math.floor(roi.x), 0, width - 1, 0)
      const y = this.clampNumber(Math.floor(roi.y), 0, height - 1, 0)
      const right = this.clampNumber(Math.ceil(roi.x + roi.w), x + 1, width, width)
      const bottom = this.clampNumber(Math.ceil(roi.y + roi.h), y + 1, height, height)
      return {x, y, w: right - x, h: bottom - y}
    },
    detectContentRoi(ink: Uint8Array, width: number, height: number): Roi {
      const rowInk = new Array(height).fill(0)
      const colInk = new Array(width).fill(0)

      for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
          if (!this.hasInk(ink, width, height, x, y)) continue
          rowInk[y]++
          colInk[x]++
        }
      }

      let top = 0
      let bottom = height - 1
      let left = 0
      let right = width - 1
      const rowMin = Math.max(2, Math.floor(width * 0.002))
      const colMin = Math.max(2, Math.floor(height * 0.002))

      while (top < bottom && rowInk[top] <= rowMin) top++
      while (bottom > top && rowInk[bottom] <= rowMin) bottom--
      while (left < right && colInk[left] <= colMin) left++
      while (right > left && colInk[right] <= colMin) right--

      const marginX = Math.max(2, Math.round(width * 0.01))
      const marginY = Math.max(2, Math.round(height * 0.01))
      left = Math.max(0, left - marginX)
      right = Math.min(width - 1, right + marginX)
      top = Math.max(0, top - marginY)
      bottom = Math.min(height - 1, bottom + marginY)

      if (right - left < 10 || bottom - top < 10) return {x: 0, y: 0, w: width, h: height}
      return {x: left, y: top, w: right - left + 1, h: bottom - top + 1}
    },
    detectColumns(ink: Uint8Array, width: number, height: number, roi: Roi): Column[] {
      if (this.maxColumns <= 1) return [{start: roi.x, end: roi.x + roi.w, roi}]

      const colInk = new Array(width).fill(0)
      for (let x = roi.x; x < roi.x + roi.w; x++) {
        for (let y = roi.y; y < roi.y + roi.h; y++) {
          if (this.hasInk(ink, width, height, x, y)) colInk[x]++
        }
      }

      const boundaries = [roi.x]
      for (let i = 1; i < this.maxColumns; i++) {
        const target = roi.x + Math.floor(roi.w * i / this.maxColumns)
        const split = this.detectColumnSplit(colInk, roi, target)
        if (split > boundaries[boundaries.length - 1] + 8) boundaries.push(split)
      }
      boundaries.push(roi.x + roi.w)

      const columns = boundaries
        .slice(0, -1)
        .map((start, index) => this.trimColumn(ink, width, height, {start, end: boundaries[index + 1], roi}))
        .filter(column => column.end - column.start >= 8)
      return columns.length > 0 ? columns : [{start: roi.x, end: roi.x + roi.w, roi}]
    },
    detectColumnSplit(colInk: number[], roi: Roi, target: number): number {
      const center = this.clampNumber(target, roi.x + 8, roi.x + roi.w - 8, roi.x + roi.w / 2)
      const searchRadius = Math.max(1, Math.floor(roi.w * 0.12))
      const searchLeft = Math.max(roi.x + 8, Math.floor(center - searchRadius))
      const searchRight = Math.min(roi.x + roi.w - 8, Math.ceil(center + searchRadius))
      const minGap = Math.max(8, Math.floor(roi.w * 0.02))
      let bestStart = -1
      let bestEnd = -1
      let bestScore = Number.MAX_SAFE_INTEGER

      let x = searchLeft
      while (x < searchRight) {
        while (x < searchRight && colInk[x] > Math.max(1, roi.h * 0.003)) x++
        const start = x
        while (x < searchRight && colInk[x] <= Math.max(1, roi.h * 0.003)) x++
        const end = x
        const gap = end - start
        if (gap >= minGap) {
          const mid = (start + end) / 2
          const score = Math.abs(mid - center) - gap * 0.5
          if (score < bestScore) {
            bestScore = score
            bestStart = start
            bestEnd = end
          }
        }
      }

      if (bestStart < 0) return Math.round(center)
      return Math.floor((bestStart + bestEnd) / 2)
    },
    trimColumn(ink: Uint8Array, width: number, height: number, column: Column): Column {
      let start = column.start
      let end = column.end
      for (let x = column.start; x < column.end; x++) {
        if (this.columnHasInk(ink, width, height, x, column.roi)) {
          start = x
          break
        }
      }
      for (let x = column.end - 1; x >= column.start; x--) {
        if (this.columnHasInk(ink, width, height, x, column.roi)) {
          end = x + 1
          break
        }
      }
      return {...column, start, end}
    },
    columnHasInk(ink: Uint8Array, width: number, height: number, x: number, roi: Roi): boolean {
      for (let y = roi.y; y < roi.y + roi.h; y++) {
        if (this.hasInk(ink, width, height, x, y)) return true
      }
      return false
    },
    detectWordLines(ink: Uint8Array, width: number, height: number, columns: Column[]): WordLine[] {
      const wordLines = [] as WordLine[]

      columns.forEach(column => {
        const rows = this.detectRows(ink, width, height, column)
        rows.forEach(row => {
          const words = this.detectWords(ink, width, height, column, row)
          if (words.length > 0) wordLines.push({column, row, words})
        })
      })

      return wordLines
    },
    normalizeHorizontalTextColumns(lines: WordLine[]): WordLine[] {
      if (lines.length === 0) return lines
      const boundsByColumn = new Map<string, Column>()

      lines.forEach(line => {
        const key = `${line.column.start}:${line.column.end}`
        line.words
          .filter(word => word.w >= 2 && word.h >= 2)
          .forEach(word => {
            const left = word.x
            const right = word.x + word.w
            const bounds = boundsByColumn.get(key)
            boundsByColumn.set(key, bounds
              ? {start: Math.min(bounds.start, left), end: Math.max(bounds.end, right)}
              : {start: left, end: right})
          })
      })

      return lines.map(line => {
        const bounds = boundsByColumn.get(`${line.column.start}:${line.column.end}`)
        return bounds ? {...line, column: {...line.column, start: bounds.start, end: bounds.end}} : line
      })
    },
    detectRows(ink: Uint8Array, width: number, height: number, column: Column): TextRow[] {
      const roi = column.roi
      const rowInk = new Array(roi.y + roi.h).fill(0)
      const threshold = Math.max(2, Math.floor((column.end - column.start) * 0.006))

      for (let y = roi.y; y < roi.y + roi.h; y++) {
        for (let x = column.start; x < column.end; x++) {
          if (this.hasInk(ink, width, height, x, y)) rowInk[y]++
        }
      }

      const rows = [] as TextRow[]
      let inRow = false
      let start = roi.y
      let blankRun = 0
      const maxInternalBlank = 1

      for (let y = roi.y; y < roi.y + roi.h; y++) {
        if (!inRow && rowInk[y] > threshold) {
          inRow = true
          start = y
          blankRun = 0
        } else if (inRow) {
          if (rowInk[y] <= threshold) blankRun++
          else blankRun = 0

          if (blankRun > maxInternalBlank) {
            const end = y - blankRun + 1
            if (this.validRow(rowInk, start, end, column)) rows.push({start, end, rowInk})
            inRow = false
            blankRun = 0
          }
        }
      }

      if (inRow && this.validRow(rowInk, start, roi.y + roi.h, column)) rows.push({start, end: roi.y + roi.h, rowInk})
      if (rows.length <= 1) return rows

      const formulaProtection = this.formulaProtection === true
      if (!formulaProtection) return rows

      const heights = rows.map(r => r.end - r.start).filter(h => h >= 16)
      const avgHeight = heights.length > 0 ? heights.reduce((a, b) => a + b, 0) / heights.length : 36
      const maxFormulaGap = Math.max(12, Math.round(avgHeight * 0.22))

      const mergedRows = [] as TextRow[]
      let cur = rows[0]
      for (let i = 1; i < rows.length; i++) {
        const next = rows[i]
        const gap = next.start - cur.end
        const curH = cur.end - cur.start
        const nextH = next.end - next.start
        const isThinBar = curH <= 8 || nextH <= 8

        if (gap <= maxFormulaGap && (isThinBar || gap <= 8)) {
          cur = {start: cur.start, end: next.end, rowInk: cur.rowInk}
        } else {
          mergedRows.push(cur)
          cur = next
        }
      }
      mergedRows.push(cur)
      return mergedRows
    },
    validRow(rowInk: number[], start: number, end: number, column: Column): boolean {
      const height = end - start
      if (height < 3) return false
      if (height > column.roi.h * 0.12) return false

      let total = 0
      for (let y = start; y < end; y++) total += rowInk[y] || 0
      return total >= Math.max(8, (column.end - column.start) * 0.04)
    },
    detectWords(ink: Uint8Array, width: number, height: number, column: Column, row: TextRow): WordBlock[] {
      const columnWidth = column.end - column.start
      const wordInk = new Array(columnWidth).fill(0)
      const lineHeight = row.end - row.start
      const rowBounds = this.tightRowBounds(ink, width, height, column, row)
      if (!rowBounds) return []
      const gapTolerance = Math.max(0, Math.floor(lineHeight * 0.03))
      const minGap = Math.max(1, Math.round(this.clampNumber(this.wordGap, 1, 30, DEFAULT_WORD_GAP)))

      for (let sx = 0; sx < columnWidth; sx++) {
        const x = column.start + sx
        for (let y = row.start; y < row.end; y++) {
          if (this.hasInk(ink, width, height, x, y)) wordInk[sx]++
        }
      }

      const words = [] as WordBlock[]
      let inWord = false
      let wordStart = 0
      for (let sx = 0; sx < columnWidth; sx++) {
        if (!inWord && wordInk[sx] > gapTolerance) {
          inWord = true
          wordStart = sx
        } else if (inWord && wordInk[sx] <= gapTolerance && this.hasWordGap(wordInk, sx, minGap, gapTolerance)) {
          inWord = false
          const word = this.tightWord(ink, width, height, column.start + wordStart, sx - wordStart, row, rowBounds)
          if (word) words.push(word)
        }
      }

      if (inWord) {
        const word = this.tightWord(ink, width, height, column.start + wordStart, columnWidth - wordStart, row, rowBounds)
        if (word) words.push(word)
      }

      return this.mergeHorizontalGlyphFragments(words, rowBounds, ink, width, height)
    },
    mergeHorizontalGlyphFragments(
      words: WordBlock[],
      rowBounds: {top: number, bottom: number},
      ink: Uint8Array,
      width: number,
      height: number,
    ): WordBlock[] {
      if (words.length <= 1) return words
      const glyphHeight = Math.max(1, rowBounds.bottom - rowBounds.top + 1)
      const sorted = words.slice().sort((a, b) => a.x - b.x)
      const merged = [] as WordBlock[]
      let current = {...sorted[0]}

      for (let i = 1; i < sorted.length; i++) {
        const next = sorted[i]
        if (this.shouldMergeHorizontalGlyphFragments(current, next, glyphHeight, rowBounds, ink, width, height)) {
          current = this.unionWordBlocks(current, next)
          continue
        }
        merged.push(current)
        current = {...next}
      }

      merged.push(current)
      return merged
    },
    shouldMergeHorizontalGlyphFragments(
      left: WordBlock,
      right: WordBlock,
      glyphHeight: number,
      rowBounds: {top: number, bottom: number},
      ink: Uint8Array,
      width: number,
      height: number,
    ): boolean {
      const gap = right.x - (left.x + left.w)
      const maxInternalGap = Math.max(3, Math.min(glyphHeight * 0.42, this.clampNumber(this.wordGap, 1, 30, DEFAULT_WORD_GAP) * 3.5))
      if (gap < 0 || gap > maxInternalGap) return false

      const union = this.unionWordBlocks(left, right)
      const overlap = this.verticalOverlap(left, right)
      const minHeight = Math.max(1, Math.min(left.h, right.h))
      const leftCenter = left.y + left.h / 2
      const rightCenter = right.y + right.h / 2
      const centerGap = Math.abs(leftCenter - rightCenter)
      const hasSmallFragment = left.h < glyphHeight * 0.58 || right.h < glyphHeight * 0.58 || left.w < glyphHeight * 0.42 || right.w < glyphHeight * 0.42
      const singleGlyphWidthLimit = glyphHeight * (hasSmallFragment ? 1.85 : 1.42)
      if (union.w > singleGlyphWidthLimit) return false

      const aligned = overlap >= minHeight * 0.2 || centerGap <= glyphHeight * 0.52 || hasSmallFragment
      if (!aligned) return false

      const strictGapLimit = Math.max(3, Math.min(glyphHeight * 0.24, this.clampNumber(this.wordGap, 1, 30, DEFAULT_WORD_GAP) * 2.2))
      if (gap <= strictGapLimit) return true
      return this.horizontalFragmentSidesHaveInk(left, right, rowBounds, glyphHeight, ink, width, height)
    },
    horizontalFragmentSidesHaveInk(
      left: WordBlock,
      right: WordBlock,
      rowBounds: {top: number, bottom: number},
      glyphHeight: number,
      ink: Uint8Array,
      width: number,
      height: number,
    ): boolean {
      const search = Math.max(3, Math.min(10, Math.round(glyphHeight * 0.25)))
      const yStart = Math.max(0, rowBounds.top)
      const yEnd = rowBounds.bottom + 1
      const leftInk = this.countInkInRect(ink, width, height, Math.max(left.x, left.x + left.w - search), left.x + left.w, yStart, yEnd)
      if (leftInk <= 0) return false
      return this.countInkInRect(ink, width, height, right.x, Math.min(right.x + right.w, right.x + search), yStart, yEnd) > 0
    },
    tightRowBounds(
      ink: Uint8Array,
      width: number,
      height: number,
      column: Column,
      row: TextRow,
    ): {top: number, bottom: number} | undefined {
      let minY = row.end
      let maxY = row.start

      for (let yy = row.start; yy < row.end; yy++) {
        for (let xx = column.start; xx < column.end; xx++) {
          if (!this.hasInk(ink, width, height, xx, yy)) continue
          minY = Math.min(minY, yy)
          maxY = Math.max(maxY, yy)
        }
      }

      if (maxY < minY) return undefined
      return {
        top: Math.max(0, minY - 1),
        bottom: Math.min(height - 1, maxY + 1),
      }
    },
    hasWordGap(wordInk: number[], start: number, minGap: number, gapTolerance: number): boolean {
      for (let i = start; i < Math.min(wordInk.length, start + minGap); i++) {
        if (wordInk[i] > gapTolerance) return false
      }
      return true
    },
    tightWord(
      ink: Uint8Array,
      width: number,
      height: number,
      x: number,
      w: number,
      row: TextRow,
      rowBounds: {top: number, bottom: number},
    ): WordBlock | undefined {
      let minX = x + w
      let maxX = x

      for (let yy = row.start; yy < row.end; yy++) {
        for (let xx = x; xx < x + w; xx++) {
          if (!this.hasInk(ink, width, height, xx, yy)) continue
          minX = Math.min(minX, xx)
          maxX = Math.max(maxX, xx)
        }
      }

      if (maxX < minX) return undefined
      const top = rowBounds.top
      const bottom = rowBounds.bottom
      return {
        x: Math.max(0, minX - 1),
        y: top,
        w: Math.min(width - minX, maxX - minX + 3),
        h: bottom - top + 1,
      }
    },
    async renderK2Items(sourceCanvas: HTMLCanvasElement, lines: WordLine[], imageRegions: ImageRegion[]): Promise<K2Item[]> {
      const sourceContext = this.canvasContext(sourceCanvas)
      if (!sourceContext) return []
      const sliceCanvas = document.createElement('canvas')
      const sliceContext = this.canvasContext(sliceCanvas, true)
      if (!sliceContext) return []

      const scale = this.textScalePercent / 100
      const wordGap = Math.round(this.clampNumber(this.wordGap, 1, 30, DEFAULT_WORD_GAP))
      const outputPadding = Math.round(this.clampNumber(this.outputPadding, 0, 48, DEFAULT_OUTPUT_PADDING))
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const maxLineWidth = Math.max(80, targetWidth - outputPadding * 2)
      let lineWidth = 0
      const items = [] as K2Item[]
      const pendingWords: Array<{itemIndex: number, word: WordBlock}> = []
      const imageSlots = this.horizontalImageSlots(imageRegions, lines)

      let renderedWords = 0
      for (let index = 0; index < lines.length; index++) {
        const line = lines[index]
        if (this.appendK2ImageItems(items, sourceCanvas, sliceCanvas, sliceContext, imageSlots[index])) lineWidth = 0
        const previousLine = lines[index - 1]
        const glyphHeight = line.words[0]?.h || line.row.end - line.row.start
        const previousBlankCue = previousLine ? this.hasHorizontalParagraphBlankCue(previousLine, glyphHeight) : false
        const startParagraph = this.isParagraphStart(line, previousLine) || previousBlankCue
        if (items.length > 0 && startParagraph) {
          this.appendK2BreakIfNeeded(items)
          lineWidth = 0
        }
        let indent = 0
        if (startParagraph) {
          const lineIndent = this.lineIndentSourceWidth(line)
          indent = lineIndent > 0 ? lineIndent : (previousBlankCue ? this.horizontalParagraphIndentSourceWidth(line, glyphHeight) : 0)
        }
        if (indent > 0) {
          const indentWidth = this.scaledIndentWidth(indent)
          items.push({type: 'indent', sourceWidth: indent, width: indentWidth})
          lineWidth = indentWidth + wordGap
        }

        for (const word of line.words) {
          const scaledWidth = Math.max(1, Math.round(word.w * scale))
          const scaledHeight = Math.max(1, Math.round(word.h * scale))
          if (lineWidth > 0 && lineWidth + scaledWidth + wordGap > maxLineWidth) {
            items.push({type: 'break'})
            lineWidth = 0
          }

          pendingWords.push({itemIndex: items.length, word})
          items.push({
            type: 'word',
            src: '',
            sourceWidth: word.w,
            sourceHeight: word.h,
            width: scaledWidth,
            height: scaledHeight,
          })
          lineWidth += scaledWidth + wordGap
          renderedWords++
          if (renderedWords % K2_YIELD_EVERY_WORDS === 0) await this.yieldToBrowser()
        }
      }
      await this.fillPendingWordSlices(sourceCanvas, sliceCanvas, sliceContext, pendingWords, items)
      this.appendK2ImageItems(items, sourceCanvas, sliceCanvas, sliceContext, imageSlots[lines.length])

      return items
    },
    renderFallbackImageItem(
      sourceCanvas: HTMLCanvasElement,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      roi?: Roi,
    ): K2Item | undefined {
      const source = roi && roi.w >= 2 && roi.h >= 2
        ? this.clampRoi(roi, sourceCanvas.width, sourceCanvas.height)
        : {x: 0, y: 0, w: sourceCanvas.width, h: sourceCanvas.height}
      if (source.w < 2 || source.h < 2) return undefined

      const maxDim = 2048
      const scale = Math.min(1, maxDim / Math.max(source.w, source.h))
      const outW = Math.max(1, Math.round(source.w * scale))
      const outH = Math.max(1, Math.round(source.h * scale))

      sliceCanvas.width = outW
      sliceCanvas.height = outH
      sliceContext.drawImage(
        sourceCanvas,
        source.x,
        source.y,
        source.w,
        source.h,
        0,
        0,
        outW,
        outH,
      )
      const dataUrl = sliceCanvas.toDataURL(K2_SLICE_MIME, K2_SLICE_QUALITY)
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const displayScale = Math.min(1, targetWidth / Math.max(1, outW))
      return {
        type: 'image',
        src: dataUrl,
        x: source.x,
        y: source.y,
        w: source.w,
        h: source.h,
        width: Math.max(1, Math.round(outW * displayScale)),
        height: Math.max(1, Math.round(outH * displayScale)),
      }
    },
    horizontalImageSlots(imageRegions: ImageRegion[], lines: WordLine[]): ImageRegion[][] {
      const slots = Array.from({length: lines.length + 1}, () => [] as ImageRegion[])
      imageRegions.forEach(region => {
        slots[this.horizontalImageSlot(region, lines)].push(region)
      })
      return slots.map(regions => regions.sort((a, b) => a.y - b.y || a.x - b.x))
    },
    horizontalImageSlot(region: ImageRegion, lines: WordLine[]): number {
      if (lines.length === 0) return 0
      const centerY = region.y + region.h / 2
      let fallback = lines.length

      for (let index = 0; index < lines.length; index++) {
        const line = lines[index]
        if (!this.imageOverlapsLineColumn(region, line)) continue
        const lineCenterY = (line.row.start + line.row.end) / 2
        if (centerY <= lineCenterY) return index
        fallback = index + 1
      }

      for (let index = 0; index < lines.length; index++) {
        const lineCenterY = (lines[index].row.start + lines[index].row.end) / 2
        if (centerY <= lineCenterY) return index
      }

      return fallback
    },
    imageOverlapsLineColumn(region: ImageRegion, line: WordLine): boolean {
      const overlap = Math.max(0, Math.min(region.x + region.w, line.column.end) - Math.max(region.x, line.column.start))
      return overlap >= Math.min(region.w, line.column.end - line.column.start) * 0.25
    },
    appendK2ImageItems(
      items: K2Item[],
      sourceCanvas: HTMLCanvasElement,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      imageRegions: ImageRegion[] = [],
    ): boolean {
      let appended = false
      imageRegions.forEach(region => {
        const image = this.renderK2ImageBlock(sourceCanvas, sliceCanvas, sliceContext, region)
        if (!image) return
        this.appendK2BreakIfNeeded(items)
        items.push(image, {type: 'break'})
        appended = true
      })
      return appended
    },
    appendK2BreakIfNeeded(items: K2Item[]) {
      if (items.length > 0 && items[items.length - 1].type !== 'break') items.push({type: 'break'})
    },
    renderK2ImageBlock(
      sourceCanvas: HTMLCanvasElement,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      region: ImageRegion,
    ): ImageItem | undefined {
      const source = this.clampRoi(region, sourceCanvas.width, sourceCanvas.height)
      if (source.w < 2 || source.h < 2) return undefined

      sliceCanvas.width = source.w
      sliceCanvas.height = source.h
      sliceContext.imageSmoothingEnabled = true
      sliceContext.imageSmoothingQuality = 'high'
      this.fillWordSliceBackground(sliceContext, source.w, source.h)
      sliceContext.drawImage(sourceCanvas, source.x, source.y, source.w, source.h, 0, 0, source.w, source.h)
      if (this.darkDisplay && this.matchBackgroundMode !== 'original') this.normalizeImageSliceForDarkDisplay(sliceContext, source.w, source.h)
      return {
        type: 'image',
        src: sliceCanvas.toDataURL(K2_SLICE_MIME, K2_SLICE_QUALITY),
        sourceWidth: source.w,
        sourceHeight: source.h,
        ...this.scaledImageDimensions(source.w, source.h),
      }
    },
    scaledImageDimensions(sourceWidth: number, sourceHeight: number): {width: number, height: number} {
      const width = Math.max(1, sourceWidth)
      const height = Math.max(1, sourceHeight)
      const outputPadding = Math.round(this.clampNumber(this.outputPadding, 0, 48, DEFAULT_OUTPUT_PADDING))
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const maxWidth = Math.max(1, targetWidth - outputPadding * 2)
      const maxHeight = Math.max(80, this.pageContentHeight() - outputPadding * 2)
      const scale = Math.max(0.01, Math.min(this.textScalePercent / 100, maxWidth / width, maxHeight / height))
      return {
        width: Math.max(1, Math.round(width * scale)),
        height: Math.max(1, Math.round(height * scale)),
      }
    },
    normalizeImageSliceForDarkDisplay(context: CanvasRenderingContext2D, width: number, height: number) {
      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      const background = this.edgeLightBackgroundMask(data, width, height)
      const foreground = new Uint8Array(width * height)
      const threshold = Math.min(120, Math.floor(this.clampNumber(this.threshold, 50, 230, DEFAULT_THRESHOLD) / 2))

      for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
          const index = y * width + x
          if (background[index]) continue
          const offset = index * 4
          if (this.isDarkNeutralImagePixel(data, offset, threshold) && this.hasMaskedNeighbor(background, width, height, x, y, 2)) foreground[index] = 1
        }
      }

      for (let i = 0; i < width * height; i++) {
        const offset = i * 4
        if (background[i]) {
          data[offset] = 0
          data[offset + 1] = 0
          data[offset + 2] = 0
          data[offset + 3] = 255
        } else if (foreground[i]) {
          data[offset] = 255
          data[offset + 1] = 255
          data[offset + 2] = 255
          data[offset + 3] = 255
        }
      }

      context.putImageData(imageData, 0, 0)
    },
    edgeLightBackgroundMask(data: Uint8ClampedArray, width: number, height: number): Uint8Array {
      const mask = new Uint8Array(width * height)
      const queue = [] as number[]
      const enqueue = (x: number, y: number) => {
        if (x < 0 || x >= width || y < 0 || y >= height) return
        const index = y * width + x
        if (mask[index] || !this.isLightNeutralImagePixel(data, index * 4)) return
        mask[index] = 1
        queue.push(index)
      }

      for (let x = 0; x < width; x++) {
        enqueue(x, 0)
        enqueue(x, height - 1)
      }
      for (let y = 1; y < height - 1; y++) {
        enqueue(0, y)
        enqueue(width - 1, y)
      }

      for (let cursor = 0; cursor < queue.length; cursor++) {
        const index = queue[cursor]
        const x = index % width
        const y = Math.floor(index / width)
        enqueue(x - 1, y)
        enqueue(x + 1, y)
        enqueue(x, y - 1)
        enqueue(x, y + 1)
      }

      return mask
    },
    hasMaskedNeighbor(mask: Uint8Array, width: number, height: number, x: number, y: number, radius: number): boolean {
      for (let yy = Math.max(0, y - radius); yy <= Math.min(height - 1, y + radius); yy++) {
        for (let xx = Math.max(0, x - radius); xx <= Math.min(width - 1, x + radius); xx++) {
          if (mask[yy * width + xx]) return true
        }
      }
      return false
    },
    isLightNeutralImagePixel(data: Uint8ClampedArray, offset: number): boolean {
      if (data[offset + 3] === 0) return false
      const max = Math.max(data[offset], data[offset + 1], data[offset + 2])
      const min = Math.min(data[offset], data[offset + 1], data[offset + 2])
      return max - min <= 24 && this.pixelLuma(data, offset) >= 214
    },
    isDarkNeutralImagePixel(data: Uint8ClampedArray, offset: number, threshold: number): boolean {
      if (data[offset + 3] === 0) return false
      const max = Math.max(data[offset], data[offset + 1], data[offset + 2])
      const min = Math.min(data[offset], data[offset + 1], data[offset + 2])
      return max - min <= 32 && this.pixelLuma(data, offset) <= threshold
    },
    isParagraphStart(line: WordLine, previousLine: WordLine | undefined): boolean {
      if (!previousLine) return true

      const gap = line.row.start - previousLine.row.end
      const currentHeight = line.words[0]?.h || line.row.end - line.row.start
      const previousHeight = previousLine.words[0]?.h || previousLine.row.end - previousLine.row.start
      if (gap > Math.max(currentHeight, previousHeight) * 1.2) return true

      const indent = this.rawLineIndent(line)
      const previousIndent = this.rawLineIndent(previousLine)
      const indentThreshold = Math.max(8, currentHeight * 0.6)
      return indent > previousIndent + indentThreshold
    },
    rawLineIndent(line: WordLine): number {
      const firstWord = line.words[0]
      if (!firstWord) return 0
      return Math.max(0, firstWord.x - line.column.start)
    },
    lineIndentSourceWidth(line: WordLine): number {
      const firstWord = line.words[0]
      if (!firstWord) return 0
      const rawIndent = this.rawLineIndent(line)
      const indentThreshold = Math.max(8, firstWord.h * 0.3)
      if (rawIndent < indentThreshold) return 0
      return rawIndent
    },
    horizontalParagraphIndentSourceWidth(line: WordLine, glyphHeight: number): number {
      const glyphWidth = Math.max(8, this.horizontalCharacterSourceWidth(line.words) || glyphHeight)
      return Math.round(glyphWidth * 2)
    },
    horizontalCharacterSourceWidth(words: WordBlock[]): number {
      const widths = words
        .filter(word => word.w >= 2 && word.h >= 2)
        .map(word => Math.min(word.w, Math.max(word.h * 1.8, word.h + 4)))
      if (widths.length === 0) return 0

      const sorted = widths.slice().sort((a, b) => a - b)
      const middle = Math.floor(sorted.length / 2)
      const median = sorted.length % 2 === 1 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2
      return Math.max(8, median)
    },
    hasHorizontalParagraphBlankCue(line: WordLine, glyphHeight: number): boolean {
      const words = line.words
        .filter(word => word.w >= 2 && word.h >= 2)
        .slice()
        .sort((a, b) => a.x - b.x)
      if (words.length === 0) return false

      const glyphWidth = Math.max(8, this.horizontalCharacterSourceWidth(words) || glyphHeight)
      const blankThreshold = Math.max(12, glyphWidth * 2)
      const lastWord = words[words.length - 1]
      const trailingBlank = line.column.end - (lastWord.x + lastWord.w)
      if (trailingBlank >= blankThreshold) return true

      return words.some((word, index) => {
        const nextWord = words[index + 1]
        return nextWord ? nextWord.x - (word.x + word.w) >= blankThreshold : false
      })
    },
    scaledIndentWidth(sourceWidth: number): number {
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const maxIndent = Math.max(0, (targetWidth - OUTPUT_PADDING * 2) * 0.45)
      return Math.min(maxIndent, sourceWidth * this.textScalePercent / 100)
    },
    repaginate(resetPage: boolean = true) {
      this.updateViewportMetrics()
      const estimatedPages = this.paginateItems(this.items)
      this.pages = estimatedPages
      if (resetPage) {
        this.setInitialVirtualPage()
      } else {
        this.virtualPageIndex = this.clampNumber(this.virtualPageIndex, 0, Math.max(0, this.pages.length - 1), 0)
      }

      this.$nextTick(() => {
        const measuredPages = this.paginateItemsFromDom()
        if (!measuredPages) return
        if (measuredPages.length <= 1 && estimatedPages.length > 1) return
        this.pages = measuredPages
        if (resetPage) {
          this.setInitialVirtualPage()
        } else {
          this.virtualPageIndex = this.clampNumber(this.virtualPageIndex, 0, Math.max(0, this.pages.length - 1), 0)
        }
      })
    },
    setInitialVirtualPage() {
      if (this.pages.length === 0) {
        this.virtualPageIndex = 0
        return
      }
      this.virtualPageIndex = this.startAtEnd ? this.pages.length - 1 : 0
    },
    paginateItems(items: K2Item[]): K2Item[][] {
      if (items.length === 0) return []

      const pageHeight = Math.max(120, this.pageContentHeight() - OUTPUT_PADDING * 2)
      const pageGap = 5
      const pages = [] as K2Item[][]
      let currentPage = [] as K2Item[]
      let currentPageHeight = 0
      let currentLine = [] as K2Item[]
      let currentLineHeight = 0

      const pushLine = () => {
        if (currentLine.length === 0) return
        const lineHeight = Math.max(1, currentLineHeight)
        if (currentPage.length > 0 && currentPageHeight + lineHeight + pageGap > pageHeight) {
          pages.push(currentPage)
          currentPage = []
          currentPageHeight = 0
        }
        currentPage.push(...currentLine, {type: 'break'})
        currentPageHeight += lineHeight + pageGap
        currentLine = []
        currentLineHeight = 0
      }

      items.forEach(item => {
        if (item.type === 'break') {
          pushLine()
          return
        }
        currentLine.push(item)
        currentLineHeight = Math.max(currentLineHeight, item.type === 'indent' ? 1 : item.height)
      })

      pushLine()
      if (currentPage.length > 0) pages.push(currentPage)
      return pages
    },
    paginateItemsFromDom(): K2Item[][] | undefined {
      const measureOutput = this.$refs.k2MeasureOutput as HTMLElement | undefined
      if (!measureOutput || measureOutput.children.length !== this.items.length) return undefined

      const pageHeight = Math.max(120, this.pageContentHeight() - OUTPUT_PADDING * 2)
      const rows = [] as Array<{indexes: number[], top: number, bottom: number}>
      let currentIndexes = [] as number[]
      let currentTop = 0
      let currentBottom = 0

      const pushRow = () => {
        if (currentIndexes.length === 0) return
        rows.push({indexes: currentIndexes, top: currentTop, bottom: currentBottom})
        currentIndexes = []
        currentTop = 0
        currentBottom = 0
      }

      Array.from(measureOutput.children).forEach((child, index) => {
        const item = this.items[index]
        const element = child as HTMLElement
        const top = element.offsetTop
        const bottom = element.offsetTop + element.offsetHeight

        if (item.type === 'break') {
          pushRow()
          rows.push({indexes: [index], top, bottom})
          return
        }

        if (currentIndexes.length === 0) {
          currentIndexes = [index]
          currentTop = top
          currentBottom = bottom
          return
        }

        if (Math.abs(bottom - currentBottom) > 2) {
          pushRow()
          currentIndexes = [index]
          currentTop = top
          currentBottom = bottom
          return
        }

        currentIndexes.push(index)
        currentTop = Math.min(currentTop, top)
        currentBottom = Math.max(currentBottom, bottom)
      })
      pushRow()

      const pages = [] as K2Item[][]
      let currentPage = [] as K2Item[]
      let pageStartTop = rows[0]?.top || 0

      rows.forEach(row => {
        if (currentPage.length > 0 && row.bottom - pageStartTop > pageHeight) {
          pages.push(currentPage)
          currentPage = []
          pageStartTop = row.top
        }
        row.indexes.forEach(index => currentPage.push(this.items[index]))
      })

      if (currentPage.length > 0) pages.push(currentPage)
      return pages
    },
    nextPage() {
      if (this.virtualPageIndex < this.pages.length - 1) {
        this.virtualPageIndex++
        this.scrollToTop()
        return
      }
      this.$emit('source-next')
    },
    previousPage() {
      if (this.virtualPageIndex > 0) {
        this.virtualPageIndex--
        this.scrollToTop()
        return
      }
      this.$emit('source-previous')
    },
    scrollToTop() {
      if (isStickyMobileReaderActive()) return
      this.$nextTick(() => window.scrollTo({top: 0, left: 0, behavior: 'auto'}))
    },
    strengthenInk(context: CanvasRenderingContext2D, width: number, height: number) {
      const imageData = context.getImageData(0, 0, width, height)
      this.strengthenInkData(imageData.data, width, height)
      context.putImageData(imageData, 0, 0)
    },
    strengthenInkData(data: Uint8ClampedArray, width: number, height: number) {
      const source = new Uint8ClampedArray(data)
      const threshold = Math.min(245, this.threshold + 18)
      const strength = this.clampNumber(this.strokeStrength, 0, 3, 0)
      const passes = Math.floor(strength)
      const fractional = strength - passes

      for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
          const i = y * width + x
          const offset = i * 4
          const luma = 0.299 * source[offset] + 0.587 * source[offset + 1] + 0.114 * source[offset + 2]
          if (source[offset + 3] === 0 || luma >= threshold) continue
          const maxC = Math.max(source[offset], source[offset + 1], source[offset + 2])
          const minC = Math.min(source[offset], source[offset + 1], source[offset + 2])
          if (maxC - minC >= 20 && maxC > 30) continue

          for (let dy = -passes; dy <= passes; dy++) {
            const ny = y + dy
            if (ny < 0 || ny >= height) continue
            for (let dx = -passes; dx <= passes; dx++) {
              const nx = x + dx
              if (nx < 0 || nx >= width) continue
              const target = (ny * width + nx) * 4
              data[target] = 0
              data[target + 1] = 0
              data[target + 2] = 0
              data[target + 3] = 255
            }
          }

          if (fractional > 0) {
            for (let dy = -1; dy <= 1; dy++) {
              const ny = y + dy
              if (ny < 0 || ny >= height) continue
              for (let dx = -1; dx <= 1; dx++) {
                const nx = x + dx
                if (nx < 0 || nx >= width) continue
                const influence = fractional * (Math.abs(dx) + Math.abs(dy) === 0 ? 1 : Math.abs(dx) + Math.abs(dy) === 1 ? 0.7 : 0.45)
                this.darkenPixel(data, (ny * width + nx) * 4, influence)
              }
            }
          }
        }
      }
    },
    darkenPixel(data: Uint8ClampedArray, offset: number, influence: number) {
      const clampedInfluence = Math.max(0, Math.min(1, influence))
      data[offset] = Math.round(data[offset] * (1 - clampedInfluence))
      data[offset + 1] = Math.round(data[offset + 1] * (1 - clampedInfluence))
      data[offset + 2] = Math.round(data[offset + 2] * (1 - clampedInfluence))
      data[offset + 3] = Math.max(data[offset + 3], Math.round(255 * clampedInfluence))
    },
    setTextScale(event: Event) {
      const target = event.target as HTMLInputElement
      const previousTextScale = this.textScalePercent
      this.textScalePercent = this.clampNumber(Number(target.value), 20, 160, DEFAULT_TEXT_SCALE)
      this.emitSettingsChange()
      this.rescaleTextItems(previousTextScale)
    },
    adjustTextScale(delta: number) {
      const previousTextScale = this.textScalePercent
      this.textScalePercent = this.clampNumber(this.textScalePercent + delta, 20, 160, DEFAULT_TEXT_SCALE)
      this.emitSettingsChange()
      this.rescaleTextItems(previousTextScale)
    },
    setMaxColumns(event: Event) {
      const target = event.target as HTMLSelectElement
      this.maxColumns = Math.round(this.clampNumber(Number(target.value), 1, 4, 2))
      this.emitSettingsChange()
    },
    setRotation(event: Event) {
      const target = event.target as HTMLSelectElement
      this.$emit('rotation-change', this.normalizedRotation(Number(target.value)))
    },
    setThreshold(event: Event) {
      const target = event.target as HTMLInputElement
      this.threshold = this.clampNumber(Number(target.value), 50, 230, DEFAULT_THRESHOLD)
      this.emitSettingsChange()
    },
    setStrokeStrength(event: Event) {
      const target = event.target as HTMLInputElement
      this.strokeStrength = Math.round(this.clampNumber(Number(target.value), 0, 3, 0.8) * 10) / 10
      this.emitSettingsChange()
    },
    adjustStrokeStrength(delta: number) {
      this.strokeStrength = Math.round(this.clampNumber(this.strokeStrength + delta, 0, 3, 0.8) * 10) / 10
      this.emitSettingsChange()
    },
    setFormulaProtection(event: Event) {
      const target = event.target as HTMLInputElement
      this.formulaProtection = target.checked
      this.emitSettingsChange()
    },
    setContrastEnhancement(event: Event) {
      const target = event.target as HTMLInputElement
      this.contrastEnhancement = target.checked
      this.emitSettingsChange()
    },
    setMatchBackground(event: Event) {
      const target = event.target as HTMLInputElement
      this.matchBackground = target.checked
      this.emitSettingsChange()
    },
    setMatchBackgroundMode(event: Event) {
      const target = event.target as HTMLSelectElement
      this.matchBackgroundMode = target.value === 'original'
        ? 'original'
        : target.value === 'monochrome' ? 'monochrome' : 'grayscale'
      this.emitSettingsChange()
    },
    setOptimizeBackground(event: Event) {
      const target = event.target as HTMLSelectElement
      const mode = target.value === 'clean' || target.value === 'normalize'
        ? target.value
        : 'none'
      this.optimizeBackground = mode
      this.removeBackground = mode
      this.emitSettingsChange()
      this.reflow()
    },
    setRemoveBackground(event: Event) {
      this.setOptimizeBackground(event)
    },
    setRemoveWatermark(event: Event) {
      const target = event.target as HTMLSelectElement
      this.removeWatermark = target.value === 'light' || target.value === 'color'
        ? target.value
        : 'none'
      this.emitSettingsChange()
      this.reflow()
    },
    setWordGap(event: Event) {
      const target = event.target as HTMLInputElement
      this.wordGap = Math.round(this.clampNumber(Number(target.value), 1, 30, DEFAULT_WORD_GAP))
      this.emitSettingsChange()
    },
    setOutputPadding(event: Event) {
      const target = event.target as HTMLInputElement
      this.outputPadding = Math.round(this.clampNumber(Number(target.value), 0, 48, DEFAULT_OUTPUT_PADDING))
      this.emitSettingsChange()
    },
    rescaleTextItems(previousTextScale: number) {
      if (this.items.length === 0 || previousTextScale <= 0) {
        this.reflow()
        return
      }
      const scale = this.textScalePercent / 100
      const previousScale = previousTextScale / 100
      this.items = this.items.map(item => {
        if (item.type === 'word') {
          const sourceWidth = item.sourceWidth || Math.max(1, item.width / previousScale)
          const sourceHeight = item.sourceHeight || Math.max(1, item.height / previousScale)
          return {
            ...item,
            sourceWidth,
            sourceHeight,
            width: Math.max(1, Math.round(sourceWidth * scale)),
            height: Math.max(1, Math.round(sourceHeight * scale)),
          }
        }
        if (item.type === 'image') return {...item, ...this.scaledImageDimensions(item.sourceWidth, item.sourceHeight)}
        if (item.type === 'indent') return {...item, width: this.scaledIndentWidth(item.sourceWidth)}
        return item
      })
      this.repaginate(false)
    },
    applyK2Reflow() {
      this.emitSettingsChange()
      this.reflow()
    },
    exitK2Reflow() {
      this.controlsCollapsed = true
      this.$emit('exit-k2-reflow')
    },
    async toggleCropMode() {
      this.controlsCollapsed = true
      this.draftRoi = undefined
      this.drawingCrop = false
      if (this.cropMode) {
        this.cropMode = false
        this.$emit('crop-mode-change', false)
        return
      }

      try {
        await this.ensureCropImage()
        this.cropMode = true
        this.$emit('crop-mode-change', true)
      } catch (e) {
        this.error = true
        this.errorMessage = e instanceof Error ? e.message : String(e)
      }
    },
    resetCrop() {
      this.controlsCollapsed = true
      this.setCurrentCropRoi(undefined)
      this.draftRoi = undefined
      this.drawingCrop = false
      this.cropMode = false
      this.$emit('crop-mode-change', false)
    },
    startCrop(event: PointerEvent) {
      if (!this.cropMode || !this.imageSize.w || !this.imageSize.h) return
      const target = event.currentTarget as HTMLElement
      target.setPointerCapture(event.pointerId)
      this.drawingCrop = true
      this.cropStart = this.cropPoint(event)
      this.draftRoi = {x: this.cropStart.x, y: this.cropStart.y, w: 1, h: 1}
      event.preventDefault()
    },
    moveCrop(event: PointerEvent) {
      if (!this.drawingCrop) return
      this.draftRoi = this.normalizedRoi(this.cropStart, this.cropPoint(event))
      event.preventDefault()
    },
    finishCrop(event: PointerEvent) {
      if (!this.drawingCrop) return
      this.drawingCrop = false
      const roi = this.normalizedRoi(this.cropStart, this.cropPoint(event))
      this.draftRoi = undefined
      if (roi.w > MIN_CROP_SIZE && roi.h > MIN_CROP_SIZE) {
        this.setCurrentCropRoi(roi)
        this.cropMode = false
        this.$emit('crop-mode-change', false)
      }
      event.preventDefault()
    },
    cancelDraftCrop() {
      this.drawingCrop = false
      this.draftRoi = undefined
    },
    cropPoint(event: PointerEvent): {x: number, y: number} {
      const image = this.$refs.cropImage as HTMLImageElement | undefined
      const rect = image?.getBoundingClientRect()
      if (!rect || !this.imageSize.w || !this.imageSize.h) return {x: 0, y: 0}
      return {
        x: this.clampNumber((event.clientX - rect.left) * this.imageSize.w / (rect.width || 1), 0, this.imageSize.w, 0),
        y: this.clampNumber((event.clientY - rect.top) * this.imageSize.h / (rect.height || 1), 0, this.imageSize.h, 0),
      }
    },
    normalizedRoi(start: {x: number, y: number}, end: {x: number, y: number}): Roi {
      const x = Math.min(start.x, end.x)
      const y = Math.min(start.y, end.y)
      return {
        x,
        y,
        w: Math.abs(end.x - start.x),
        h: Math.abs(end.y - start.y),
      }
    },
    setCurrentCropRoi(roi: Roi | undefined) {
      const otherParity: PageParity = this.pageParity === 'odd' ? 'even' : 'odd'
      this.$set(this.localCropRoisByParity, this.pageParity, roi)
      this.$set(this.explicitCropRoisByParity, this.pageParity, !!roi)

      if (roi && !this.explicitCropRoisByParity[otherParity]) {
        this.$set(this.localCropRoisByParity, otherParity, {...roi})
      } else if (!roi && !this.explicitCropRoisByParity[otherParity]) {
        this.$set(this.localCropRoisByParity, otherParity, undefined)
      }
      this.$emit('crop-rois-change', this.cropRoisPayload())
    },
    countInkInRect(ink: Uint8Array, width: number, height: number, xStart: number, xEnd: number, yStart: number, yEnd: number): number {
      const left = Math.max(0, Math.floor(xStart))
      const right = Math.min(width, Math.ceil(xEnd))
      const top = Math.max(0, Math.floor(yStart))
      const bottom = Math.min(height, Math.ceil(yEnd))
      let count = 0
      for (let y = top; y < bottom; y++) {
        for (let x = left; x < right; x++) {
          if (this.hasInk(ink, width, height, x, y)) count++
        }
      }
      return count
    },
    unionWordBlocks(a: WordBlock, b: WordBlock): WordBlock {
      const left = Math.min(a.x, b.x)
      const top = Math.min(a.y, b.y)
      const right = Math.max(a.x + a.w, b.x + b.w)
      const bottom = Math.max(a.y + a.h, b.y + b.h)
      return {x: left, y: top, w: right - left, h: bottom - top}
    },
    verticalOverlap(a: WordBlock, b: WordBlock): number {
      return Math.max(0, Math.min(a.y + a.h, b.y + b.h) - Math.max(a.y, b.y))
    },
    clampNumber(value: number, min: number, max: number, fallback: number): number {
      return Number.isFinite(value) ? Math.max(min, Math.min(max, value)) : fallback
    },
  },
})
</script>

<style scoped>
.k2-reflowed-page {
  width: 100%;
  min-height: 100%;
}

.k2-controls {
  position: fixed;
  z-index: 110;
  display: flex;
  flex-direction: column;
  flex-wrap: nowrap;
  align-items: stretch;
  justify-content: flex-start;
  gap: 6px;
  width: min(300px, calc(100vw - 24px));
  width: min(300px, calc(100dvw - 24px));
  min-height: 0;
  max-height: calc(100vh - 24px);
  max-height: calc(100dvh - 24px);
  padding: 8px;
  box-sizing: border-box;
  background: rgba(250, 250, 250, 0.42);
  border: 1px solid rgba(0, 0, 0, 0.16);
  border-radius: 6px;
  box-shadow: 0 5px 18px rgba(0, 0, 0, 0.22);
  -webkit-backdrop-filter: blur(6px);
  backdrop-filter: blur(6px);
  overflow-x: hidden;
  overflow-y: auto;
  pointer-events: auto;
}

.k2-controls-collapsed {
  width: 22px;
  height: 52px;
  min-height: 52px;
  padding: 0;
  background: transparent;
  border: 0;
  border-radius: 0;
  box-shadow: none;
  overflow: visible;
  pointer-events: auto;
}

.k2-control {
  flex: 0 0 auto;
  width: 100%;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #212121;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.k2-wide-control {
  flex-basis: auto;
  min-width: 0;
}

.k2-control input[type="range"] {
  flex: 1;
  min-width: 0;
}

.k2-compact {
  flex: 0 0 auto;
  min-width: auto;
}

.k2-compact input,
.k2-compact select {
  width: 72px;
}

.k2-compact input[type="range"] {
  width: auto;
  min-width: 0;
}

.k2-action-controls {
  display: flex;
  width: 100%;
  flex: 0 0 auto;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 6px;
}

.k2-control button,
.k2-action {
  flex: 0 0 auto;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.58);
  color: #212121;
  min-height: 28px;
  padding: 4px 7px;
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.k2-action:disabled {
  color: #9e9e9e;
}

.k2-magnifier-active {
  border-color: #2563eb;
  background: #dbeafe;
  color: #1e40af;
}

.k2-side-tab {
  display: inline-flex;
  width: 22px;
  height: 52px;
  align-items: center;
  justify-content: center;
  padding: 0;
  border: 1px solid rgba(0, 0, 0, 0.24);
  border-radius: 4px;
  background: rgba(250, 250, 250, 0.24);
  color: #212121;
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.2);
  pointer-events: auto;
  cursor: grab;
  touch-action: none;
}

.k2-side-tab:active {
  cursor: grabbing;
}

.k2-controls:not(.k2-controls-collapsed) > .k2-action {
  align-self: flex-start;
}

.k2-controls:not(.k2-controls-collapsed) > .k2-drag-handle {
  width: 30px;
  align-self: flex-start;
  cursor: grab;
  touch-action: none;
}

.k2-drag-handle:active {
  cursor: grabbing;
}

.k2-value {
  min-width: 44px;
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.k2-page-indicator {
  color: #374151;
  font-size: 13px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  padding: 0 4px;
}

.k2-reflowed-page-dark .k2-controls {
  background: rgba(30, 30, 30, 0.42);
  border-bottom-color: rgba(255, 255, 255, 0.14);
}

.k2-reflowed-page-dark .k2-tab-bar {
  background: rgba(255, 255, 255, 0.08);
}

.k2-reflowed-page-dark .k2-tab-btn {
  color: #bbbbbb;
}

.k2-reflowed-page-dark .k2-tab-btn:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #ffffff;
}

.k2-reflowed-page-dark .k2-tab-btn.k2-tab-active {
  background: #2a2d34;
  color: #90caf9;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.35);
}

.k2-reflowed-page-dark .k2-controls::-webkit-scrollbar-thumb,
.k2-reflowed-page-dark .k2-tab-content::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.2);
}
.k2-top-controls {
  flex: 0 0 auto;
  width: 100%;
  min-width: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-start;
  gap: 6px;
  overflow: visible;
}

.k2-compact-action {
  width: 30px;
  height: 30px;
  padding: 0;
}

.k2-tab-bar {
  display: flex;
  width: 100%;
  flex: 0 0 auto;
  gap: 4px;
  padding: 3px;
  background: rgba(0, 0, 0, 0.06);
  border-radius: 6px;
  box-sizing: border-box;
}

.k2-tab-btn {
  flex: 1 1 0;
  min-width: 0;
  height: 28px;
  padding: 0 4px;
  border: 0;
  border-radius: 4px;
  background: transparent;
  color: #555555;
  font-size: 12px;
  font-weight: 600;
  line-height: 28px;
  text-align: center;
  cursor: pointer;
  transition: all 0.15s ease-in-out;
  user-select: none;
  white-space: nowrap;
}

.k2-tab-btn:hover {
  background: rgba(255, 255, 255, 0.5);
  color: #111111;
}

.k2-tab-btn.k2-tab-active {
  background: #ffffff;
  color: #1976d2;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
  font-weight: 700;
}

.k2-tab-content {
  display: flex;
  flex-direction: column;
  width: 100%;
  min-height: 0;
  flex: 1 1 auto;
  gap: 6px;
  max-height: calc(100vh - 160px);
  max-height: calc(100dvh - 160px);
  overflow-y: auto;
  overflow-x: hidden;
  padding-right: 2px;
}

.k2-tab-panel {
  display: flex;
  flex-direction: column;
  gap: 6px;
  width: 100%;
}

.k2-controls::-webkit-scrollbar,
.k2-tab-content::-webkit-scrollbar {
  width: 4px;
}

.k2-controls::-webkit-scrollbar-thumb,
.k2-tab-content::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.2);
  border-radius: 4px;
}


.k2-reflowed-page-dark .k2-controls-collapsed {
  background: transparent;
  border: 0;
}

.k2-reflowed-page-dark .k2-side-tab {
  border-color: rgba(255, 255, 255, 0.3);
  background: rgba(30, 30, 30, 0.24);
  color: #eeeeee;
}

.k2-reflowed-page-dark .k2-control,
.k2-reflowed-page-dark .k2-page-indicator {
  color: #eeeeee;
}

.k2-reflowed-page-dark .k2-control input,
.k2-reflowed-page-dark .k2-control select,
.k2-reflowed-page-dark .k2-control button,
.k2-reflowed-page-dark .k2-action {
  border-color: rgba(255, 255, 255, 0.22);
  background: rgba(48, 48, 48, 0.58);
  color: #eeeeee;
}

.k2-reflowed-page-dark .k2-control input[type="range"] {
  background: transparent;
}

.k2-reflowed-page-dark .k2-action:disabled {
  color: #9e9e9e;
}

.k2-output {
  width: 100%;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  align-content: flex-start;
  gap: 5px 3px;
  background: transparent;
  overflow: hidden;
}

.k2-measure-output {
  position: fixed;
  left: -10000px;
  top: 0;
  z-index: -1;
  min-height: 0;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  align-content: flex-start;
  gap: 5px 3px;
  visibility: hidden;
  pointer-events: none;
}

.k2-word {
  display: inline-block;
  max-width: 100%;
  object-fit: contain;
}

.k2-image {
  display: block;
  flex: 0 0 auto;
  max-width: 100%;
  object-fit: contain;
  align-self: center;
}

.k2-indent {
  flex: 0 0 auto;
  height: 1px;
}

.k2-break {
  flex: 0 0 100%;
  width: 100%;
  height: 0;
  overflow: hidden;
}

.k2-status {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
  justify-content: center;
  color: #9e9e9e;
  width: 100%;
}

.k2-error {
  max-width: 90%;
  color: #ef5350;
  font-size: 12px;
  text-align: center;
  word-break: break-word;
}

.k2-crop-panel {
  min-height: 100vh;
  min-height: 100dvh;
  padding: 8px;
  box-sizing: border-box;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  user-select: none;
  -webkit-user-select: none;
  -webkit-touch-callout: none;
}

.k2-crop-stage {
  position: relative;
  display: inline-block;
  max-width: 100%;
  cursor: crosshair;
  touch-action: none;
  user-select: none;
}

.k2-crop-image {
  position: relative;
  z-index: 1;
  display: block;
  max-width: 100%;
  height: auto;
}

.k2-crop-rect {
  position: absolute;
  border: 2px dashed #f97316;
  background: rgba(249, 115, 22, 0.12);
  box-sizing: border-box;
  z-index: 2;
  pointer-events: none;
}
</style>
