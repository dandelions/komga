<template>
  <div
    class="reflowed-page"
    :class="{
      'reflowed-page-dark': $vuetify.theme.dark || nightDisplay,
      'reflow-annotations-active': annotationsVisible && annotationEditMode,
      'reflow-annotations-visible': annotationsVisible,
    }"
  >
    <div
      v-if="!preload"
      ref="reflowControls"
      class="reflow-controls"
      :class="{'reflow-controls-collapsed': controlsCollapsed}"
      :style="reflowControlsStyle"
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
      <div
        v-if="controlsCollapsed"
        class="reflow-collapsed-controls"
      >
        <button
          type="button"
          class="reflow-side-tab"
          title="显示重排工具栏"
          aria-label="显示重排工具栏"
          @pointerdown.stop.prevent="startControlsDrag"
          @click="expandControls"
        >
          <v-icon small>{{ controlsSide === 'left' ? 'mdi-chevron-right' : 'mdi-chevron-left' }}</v-icon>
        </button>
      </div>
      <template v-else>
        <div class="reflow-top-controls">
          <div class="reflow-top-actions">
          <button
            type="button"
            class="reflow-control reflow-icon-control reflow-drag-handle"
            title="拖动重排工具栏"
            aria-label="拖动重排工具栏"
            @pointerdown.stop.prevent="startControlsDrag"
          >
            <v-icon small>mdi-drag</v-icon>
          </button>
          <button type="button" class="reflow-control reflow-icon-control reflow-compact-control" title="返回" aria-label="返回" @click="$emit('back-to-book')">
            <v-icon small>mdi-arrow-left</v-icon>
          </button>
          <button
            type="button"
            class="reflow-control reflow-icon-control reflow-collapse-control"
            title="隐藏重排设置"
            aria-label="隐藏重排设置"
            @click="collapseControls"
          >
            <v-icon small>mdi-chevron-double-up</v-icon>
          </button>
          <button
            type="button"
            class="reflow-control reflow-icon-control reflow-toc-control"
            title="目录"
            aria-label="目录"
            @click="$emit('show-pdf-toc')"
          >
            <v-icon small>mdi-menu</v-icon>
          </button>
          <button
            type="button"
            class="reflow-control reflow-icon-control"
            :class="{'reflow-night-active': nightDisplay}"
            :title="nightDisplay ? '白天模式' : '黑夜模式'"
            :aria-label="nightDisplay ? '白天模式' : '黑夜模式'"
            @click="$emit('toggle-night-display')"
          >
            <v-icon small>{{ nightDisplay ? 'mdi-white-balance-sunny' : 'mdi-weather-night' }}</v-icon>
          </button>
          <button
            type="button"
            class="reflow-control reflow-icon-control"
            :class="{'reflow-magnifier-active': magnifierActive}"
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
          <div class="reflow-navigation-controls">
            <button
              type="button"
              class="reflow-control reflow-icon-control"
              title="清理本书重排缓存"
              aria-label="清理本书重排缓存"
              @click="$emit('clear-reflow-cache')"
            >
              <v-icon small>mdi-broom</v-icon>
            </button>
            <button
              type="button"
              class="reflow-control reflow-icon-control reflow-exit-control"
              title="退出重排"
              aria-label="退出重排"
              @click="exitReflow"
            >
              <v-icon small>mdi-exit-to-app</v-icon>
            </button>
            <button
              type="button"
              class="reflow-control reflow-icon-control reflow-apply-control"
              title="应用设置并重排"
              aria-label="应用设置并重排"
              @click="applyReflowSettings"
            >
              <v-icon small>mdi-refresh</v-icon>
            </button>
            <button type="button" class="reflow-control reflow-crop-entry-control" @click="toggleCropMode">
              {{ selectAreaLabel }}
            </button>
          </div>
          </div>
          <label class="reflow-processing-control">
            <span>位置</span>
            <select :value="serverReflow ? 'server' : 'local'" @change="setProcessingMode">
              <option value="local">本地重排</option>
              <option value="server">服务端重排</option>
            </select>
          </label>
          <div v-if="transferStatsLabel" class="reflow-transfer-stats-scroll">
            <span class="reflow-transfer-stats">{{ transferStatsLabel }}</span>
          </div>
        </div>
        <div class="reflow-tab-bar" role="tablist">
          <button
            type="button"
            class="reflow-tab-btn"
            :class="{'reflow-tab-active': reflowControlsTab === 'layout'}"
            role="tab"
            :aria-selected="reflowControlsTab === 'layout'"
            @click="setReflowControlsTab('layout')"
          >
            排版
          </button>
          <button
            type="button"
            class="reflow-tab-btn"
            :class="{'reflow-tab-active': reflowControlsTab === 'display'}"
            role="tab"
            :aria-selected="reflowControlsTab === 'display'"
            @click="setReflowControlsTab('display')"
          >
            画面
          </button>
          <button
            type="button"
            class="reflow-tab-btn"
            :class="{'reflow-tab-active': reflowControlsTab === 'deskew'}"
            role="tab"
            :aria-selected="reflowControlsTab === 'deskew'"
            @click="setReflowControlsTab('deskew')"
          >
            纠斜
          </button>
          <button
            type="button"
            class="reflow-tab-btn"
            :class="{'reflow-tab-active': reflowControlsTab === 'annotations'}"
            role="tab"
            :aria-selected="reflowControlsTab === 'annotations'"
            @click="setReflowControlsTab('annotations')"
          >
            标注
          </button>
        </div>
        <div class="reflow-tab-content">
          <div v-show="reflowControlsTab === 'layout'" class="reflow-tab-panel">
            <label class="reflow-font-control reflow-wide-control">
              <span>文字大小</span>
              <button type="button" class="reflow-step-control" @click="adjustTextScale(-5)">-</button>
              <input
                type="range"
                min="10"
                max="140"
                step="5"
                :value="textScalePercent"
                @input="setTextScale"
              />
              <button type="button" class="reflow-step-control" @click="adjustTextScale(5)">+</button>
              <span class="reflow-font-value">{{ textScalePercent }}%</span>
            </label>
            <label class="reflow-column-control">
              <span>排列模式</span>
              <select :value="controlVerticalText ? 'vertical' : 'horizontal'" @change="setVerticalText">
                <option value="horizontal">横排</option>
                <option value="vertical">竖排</option>
              </select>
            </label>
            <label v-if="controlVerticalText" class="reflow-column-control">
              <span>方向</span>
              <select :value="controlVerticalDirection" @change="setVerticalDirection">
                <option value="rtl">右到左</option>
                <option value="ltr">左到右</option>
              </select>
            </label>
            <label v-if="!controlVerticalText" class="reflow-column-control">
              <span>分栏</span>
              <select :value="controlDisplayColumns" @change="setDisplayColumns">
                <option value="auto">自动</option>
                <option value="1">单栏</option>
                <option value="2">双栏</option>
              </select>
            </label>
            <label class="reflow-column-control">
              <span>列数</span>
              <select :value="controlColumnCount" @change="setColumnCount">
                <option value="1">1</option>
                <option value="2">2</option>
                <option value="3">3</option>
                <option value="4">4</option>
              </select>
            </label>
            <label class="reflow-column-control">
              <span>预重排页数</span>
              <select :value="String(prefetchAheadCount)" @change="setPrefetchAhead">
                <option v-for="count in 11" :key="`prefetch-${count}`" :value="String(count - 1)">{{ count - 1 }}</option>
              </select>
            </label>
            <label class="reflow-column-control">
              <span>旋转</span>
              <select :value="normalizedRotation(rotation)" @change="setRotation">
                <option value="-90">-90°</option>
                <option value="0">0°</option>
                <option value="90">+90°</option>
                <option value="180">180°</option>
              </select>
            </label>
            <label class="reflow-spacing-control">
              <span>字体间隔</span>
              <button type="button" class="reflow-step-control" @click="adjustBlockSpacing(-1)">-</button>
              <input
                type="range"
                min="0"
                max="24"
                step="1"
                :value="controlBlockSpacing"
                @input="setBlockSpacing"
              />
              <button type="button" class="reflow-step-control" @click="adjustBlockSpacing(1)">+</button>
              <span class="reflow-font-value">{{ controlBlockSpacing }}</span>
            </label>
            <label class="reflow-column-control reflow-checkbox-control">
              <span>公式保护与原位排版</span>
              <input type="checkbox" :checked="controlFormulaProtection" @change="setFormulaProtection"/>
            </label>
          </div>
          <div v-show="reflowControlsTab === 'display'" class="reflow-tab-panel">
            <label class="reflow-column-control reflow-checkbox-control">
              <span>高对比度漂白与字迹增强</span>
              <input type="checkbox" :checked="controlContrastEnhancement" @change="setContrastEnhancement"/>
            </label>
            <label class="reflow-column-control reflow-checkbox-control">
              <span>背景跟随底色</span>
              <input type="checkbox" :checked="controlMatchBackground" @change="setMatchBackground"/>
            </label>
            <label class="reflow-column-control">
              <span>优化背景</span>
              <select :value="controlOptimizeBackground" @change="setOptimizeBackground">
                <option value="none">关闭</option>
                <option value="normalize">自适应去噪</option>
                <option value="clean">激进纯化</option>
              </select>
            </label>
            <label class="reflow-column-control">
              <span>去除水印</span>
              <select :value="controlRemoveWatermark" @change="setRemoveWatermark">
                <option value="none">关闭</option>
                <option value="light">浅色水印抑制</option>
                <option value="color">彩色印章抑制</option>
              </select>
            </label>
            <label class="reflow-column-control">
              <span>文字显示</span>
              <select :value="controlMatchBackgroundMode" @change="setMatchBackgroundMode">
                <option value="original">原图</option>
                <option value="grayscale">灰阶</option>
                <option value="monochrome">黑白</option>
              </select>
            </label>
            <label class="reflow-column-control">
              <span>字块质量</span>
              <select :value="controlImageQuality" @change="setImageQuality">
                <option v-for="quality in imageQualityOptions" :key="quality" :value="quality">{{ quality }}%</option>
              </select>
            </label>
            <label class="reflow-column-control">
              <span>图片/文字算法</span>
              <select :value="reflowAlgorithmMode()" @change="setAlgorithmMode">
                <option value="original">原始算法</option>
                <option value="koreader">KOReader 风格优化</option>
              </select>
            </label>
            <label class="reflow-stroke-control">
              <span>字体宽度</span>
              <button type="button" class="reflow-step-control" @click="adjustStrokeStrength(-0.1)">-</button>
              <input
                type="range"
                min="0.1"
                max="3"
                step="0.1"
                :value="controlStrokeStrength"
                @input="setStrokeStrength"
              />
              <button type="button" class="reflow-step-control" @click="adjustStrokeStrength(0.1)">+</button>
              <span class="reflow-font-value">{{ controlStrokeStrength }}</span>
            </label>
          </div>
          <div v-show="reflowControlsTab === 'deskew'" class="reflow-tab-panel">
            <div class="reflow-action-controls">
              <span class="reflow-parity-label">{{ pageParityLabel }}</span>
              <label class="reflow-skew-control">
                <span>手动纠斜</span>
                <button type="button" class="reflow-step-control" @click="adjustSkewCorrection(-0.5)">-</button>
                <input
                  type="range"
                  min="-10"
                  max="10"
                  step="0.5"
                  :value="controlSkewCorrection"
                  @input="setSkewCorrection"
                />
                <button type="button" class="reflow-step-control" @click="adjustSkewCorrection(0.5)">+</button>
                <span class="reflow-font-value">{{ controlSkewCorrectionLabel }}</span>
              </label>
              <label class="reflow-column-control reflow-checkbox-control">
                <span>自动纠斜</span>
                <input type="checkbox" :checked="controlAutoSkewCorrection" @change="setAutoSkewCorrection"/>
              </label>
              <label class="reflow-column-control reflow-checkbox-control">
                <span>纠斜区域跟随单个截取区域</span>
                <input
                  type="checkbox"
                  :checked="controlDeskewUseCropRegion"
                  :disabled="cropRegionCount !== 1"
                  title="多个截取区域时必须单独设置纠斜区域"
                  @change="setDeskewUseCropRegion"
                />
              </label>
              <span v-if="cropRegionCount > 1" class="reflow-control-hint">多个截取区域请单独设置纠斜区域</span>
              <button
                type="button"
                class="reflow-control"
                :disabled="!controlAutoSkewCorrection || controlDeskewUseCropRegion"
                @click="toggleDeskewAnalysisRegionMode"
              >
                {{ deskewAnalysisAreaLabel }}
              </button>
            </div>
          </div>
          <div v-show="reflowControlsTab === 'annotations'" class="reflow-tab-panel reflow-annotation-settings-panel">
            <div class="reflow-annotation-settings-status">
              <span>批注显示</span>
              <strong>{{ annotationsVisible ? '已开启' : '已关闭' }}</strong>
            </div>
            <div class="reflow-annotation-settings-actions">
              <button type="button" class="reflow-control" @click="toggleAnnotationsVisible">
                {{ annotationsVisible ? '隐藏批注' : '显示批注' }}
              </button>
              <button v-if="annotationsVisible" type="button" class="reflow-control" @click="toggleAnnotationEditMode">
                {{ annotationEditMode ? '退出编辑' : '编辑批注' }}
              </button>
              <button v-if="annotationsVisible && !annotationListCollapsed" type="button" class="reflow-control" @click="collapseAnnotationList">折叠列表</button>
              <button v-if="annotationsVisible && annotationListCollapsed" type="button" class="reflow-control" @click="annotationListCollapsed = false">展开列表</button>
            </div>
            <div class="reflow-annotation-settings-summary">共 {{ allAnnotations.length }} 条批注</div>
          </div>
        </div>
      </template>
    </div>

    <div
      v-if="!preload && cropMode"
      class="crop-panel"
      @click.stop
    >
      <div class="crop-toolbar">
        <span class="crop-toolbar-label">{{ cropToolbarLabel }}</span>
        <div v-if="cropTarget !== 'deskew'" class="crop-region-selectors" role="group" aria-label="选择截取区域">
          <div class="crop-region-group">
            <label class="crop-region-count-control">
              <span>区域数</span>
              <select :value="cropRegionCount" @change="setCropRegionCount">
                <option v-for="count in cropRegionCountOptions" :key="count" :value="count">{{ count }}</option>
              </select>
            </label>
            <label class="crop-region-target-control">
              <span>截取区域</span>
              <select :value="activeCropRegion" aria-label="截取区域" @change="setActiveCropRegionFromEvent">
                <option v-for="region in cropRegionIndexes" :key="`crop-text-${region}`" :value="region">区域 {{ region + 1 }}</option>
              </select>
            </label>
          </div>
          <div class="crop-region-group crop-image-region-group">
            <label class="crop-region-count-control">
              <span>图片区</span>
              <select :value="manualImageRegionCount" @change="setManualImageRegionCount">
                <option v-for="count in manualImageRegionCountOptions" :key="count" :value="count">{{ count }}</option>
              </select>
            </label>
            <label class="crop-region-target-control">
              <span>截取图片</span>
              <select :value="activeManualImageRegion" aria-label="截取图片" @click="activateManualImageCropTarget" @change="setActiveManualImageRegionFromEvent">
                <option v-for="region in manualImageRegionIndexes" :key="`crop-image-${region}`" :value="region">图 {{ region + 1 }}</option>
              </select>
            </label>
            <button type="button" class="reflow-control crop-finish-control" @click="finishCropMode">完成</button>
          </div>
        </div>
        <button type="button" class="reflow-control crop-cancel-control" @click="cancelCropMode">取消</button>
        <button
          v-if="cropTarget === 'deskew'"
          type="button"
          class="reflow-control"
          :disabled="!deskewAnalysisRoi && !(cropMode && cropTarget === 'deskew')"
          @click="resetDeskewAnalysisRegion"
        >
          重置{{ pageParityShortLabel }}纠斜区
        </button>
        <button
          v-else-if="cropTarget === 'text'"
          type="button"
          class="reflow-control"
          :disabled="!cropRoi && !cropMode"
          @click="resetCrop"
        >
          重置{{ pageParityShortLabel }}区域{{ activeCropRegion + 1 }}
        </button>
        <button
          v-else
          type="button"
          class="reflow-control"
          :disabled="!manualImageRoi && !(cropMode && cropTarget === 'image')"
          @click="resetManualImageRegion"
        >
          重置图片区{{ activeManualImageRegion + 1 }}
        </button>
        <div class="crop-zoom-controls">
          <button
            type="button"
            class="reflow-control crop-zoom-button"
            :disabled="cropZoom <= 0.5"
            aria-label="缩小截取页面"
            @click="adjustCropZoom(-1)"
          >
            <v-icon small>mdi-minus</v-icon>
          </button>
          <select
            class="crop-zoom-select"
            :value="cropZoomPercent"
            aria-label="截取缩放比例"
            @change="setCropZoomFromEvent"
          >
            <option v-for="level in cropZoomPercentOptions" :key="level" :value="level">{{ level }}%</option>
          </select>
          <button
            type="button"
            class="reflow-control crop-zoom-button"
            :disabled="cropZoom >= 4"
            aria-label="放大截取页面"
            @click="adjustCropZoom(1)"
          >
            <v-icon small>mdi-plus</v-icon>
          </button>
          <button
            type="button"
            class="reflow-control"
            :class="{'reflow-region-active': !cropPanMode}"
            @click="setCropPanMode(false)"
          >框选</button>
          <button
            type="button"
            class="reflow-control"
            :class="{'reflow-region-active': cropPanMode}"
            @click="setCropPanMode(true)"
          >平移页面</button>
        </div>
        <label class="reflow-skew-control crop-skew-control">
          <span>手动纠斜</span>
          <button type="button" class="reflow-step-control" @click="adjustCropSkewCorrection(-0.5)">-</button>
          <input
            type="range"
            min="-10"
            max="10"
            step="0.5"
            :value="controlSkewCorrection"
            @input="setCropSkewCorrection"
          />
          <button type="button" class="reflow-step-control" @click="adjustCropSkewCorrection(0.5)">+</button>
          <span class="reflow-font-value">{{ controlSkewCorrectionLabel }}</span>
          <span v-if="controlAutoSkewCorrection" class="crop-auto-skew-label">自动 {{ detectedAutoSkewCorrectionLabel }}</span>
        </label>
        <label class="reflow-column-control reflow-checkbox-control crop-auto-skew-control">
          <span>自动纠斜</span>
          <input type="checkbox" :checked="controlAutoSkewCorrection" @change="setAutoSkewCorrection"/>
        </label>
      </div>
      <div v-if="cropWarning" class="crop-warning">{{ cropWarning }}</div>
      <div
        ref="cropViewport"
        class="crop-viewport"
        :class="{'crop-viewport-pan': cropPanMode}"
        @contextmenu.prevent
        @selectstart.prevent
      >
        <div
          class="crop-stage"
          :style="cropStageStyle"
          @pointerdown.stop="startCrop"
          @pointermove.stop="moveCrop"
          @pointerup.stop="finishCrop"
          @pointercancel.stop="cancelDraftCrop"
        >
          <img
            v-if="cropImageUrl"
            ref="cropImage"
            :src="cropImageUrl"
            class="crop-image"
            alt=""
            draggable="false"
            @load="cropImageLoaded"
            @dragstart.prevent
          />
          <div
            v-for="rect in cropRects"
            :key="rect.key"
            class="crop-rect"
            :class="{'crop-rect-active': rect.active, 'crop-rect-secondary': !rect.active}"
            :style="rect.style"
          />
          <div
            v-if="activeRoi"
            class="crop-selection-controls"
            :style="cropRectStyle(activeRoi)"
          >
            <button
              type="button"
              class="crop-move-handle"
              :class="{'crop-move-handle-active': cropAdjustMode === 'move'}"
              title="移动选区"
              aria-label="移动选区"
              @pointerdown.stop="startCropAdjustment($event, 'move')"
            >
              <v-icon x-small>mdi-cursor-move</v-icon>
            </button>
            <button
              v-for="edge in cropResizeEdges"
              :key="edge"
              type="button"
              class="crop-resize-handle"
              :class="[`crop-resize-${edge}`, {'crop-resize-handle-active': cropAdjustMode === edge}]"
              :title="cropResizeEdgeLabel(edge)"
              :aria-label="cropResizeEdgeLabel(edge)"
              @pointerdown.stop="startCropAdjustment($event, edge)"
            />
          </div>
        </div>
      </div>
    </div>
    <div v-if="loading" class="reflow-status" @click="collapseControls">Reflowing...</div>
    <div v-else-if="error" class="reflow-status" @click="collapseControls">
      <div>Unable to reflow this page</div>
      <div v-if="errorMessage" class="reflow-error">{{ errorMessage }}</div>
    </div>
    <div v-else-if="deferReflow" class="reflow-setup-preview" @click="collapseControls">
      <img
        :src="cropImageUrl"
        class="reflow-setup-image"
        alt=""
        draggable="false"
        @dragstart.prevent
      />
    </div>
    <div
      v-else
      ref="reflowWrapper"
      class="reflow-wrapper"
      :class="{
        'vertical-reflow-wrapper': verticalText,
        'reflow-two-columns-wrapper': isTwoColumns
      }"
      :style="reflowWrapperStyle"
      @pointerdown="startAnnotationGesture"
      @pointermove="moveAnnotationGesture"
      @pointerup="finishAnnotationGesture"
      @pointercancel="cancelAnnotationGesture"
      @touchstart="handleReflowTouch"
      @touchmove="handleReflowTouch"
      @touchend="handleReflowTouch"
      @touchcancel="handleReflowTouch"
      @click="handleReflowWrapperClick"
    >
      <div
        v-if="annotationsVisible && (visibleAnnotations.length > 0 || annotationDraft || annotationEditorVisible || (annotationEditMode && annotationTool === 'curve'))"
        class="reflow-annotation-layer"
        @pointerdown.stop
        @pointermove.stop
        @pointerup.stop
        @pointercancel.stop
        @touchstart.stop="handleReflowTouch"
        @touchmove.stop="handleReflowTouch"
        @touchend.stop="handleReflowTouch"
        @touchcancel.stop="handleReflowTouch"
        @click.stop
      >
        <canvas v-if="annotationEditMode && annotationTool === 'curve'" ref="annotationCurveCanvas" class="reflow-annotation-curve-canvas" />
        <svg v-if="visibleAnnotations.some(annotation => annotation.type === 'curve') || (annotationDraft && annotationDraft.type === 'curve')" class="reflow-annotation-curves" viewBox="0 0 1 1" preserveAspectRatio="none">
          <polyline v-for="annotation in visibleAnnotations.filter(annotation => annotation.type === 'curve')" :key="`curve-${annotation.id}`" :points="curvePoints(annotationDisplayPoints(annotation))" :class="{'reflow-annotation-curve-selected': selectedAnnotationId === annotation.id}" />
          <polyline v-if="annotationDraft && annotationDraft.type === 'curve'" :points="curvePoints(annotationDisplayPoints(annotationDraft))" class="reflow-annotation-curve-draft" />
        </svg>
        <button
          v-for="annotation in visibleAnnotations.filter(annotation => annotation.type !== 'curve')"
          :key="annotation.id"
          type="button"
          class="reflow-annotation-mark"
          :class="[`reflow-annotation-${annotation.type}`, {'reflow-annotation-vertical': verticalText, 'reflow-annotation-selected': selectedAnnotationId === annotation.id}]"
          :style="annotationStyle(annotation)"
          :title="annotation.type === 'text' ? '打开文本标注' : '删除标注'"
          @click.stop="handleAnnotationMarkClick(annotation)"
        >
          <v-icon v-if="annotation.type === 'text'" small class="reflow-annotation-text-icon">mdi-note-text-outline</v-icon>
        </button>
        <reflow-annotation-editor
          v-if="annotationEditorVisible"
          :value="annotationEditorAnnotation ? annotationEditorAnnotation.text || '' : annotationEditorText"
          :edit-mode="annotationEditMode"
          @click.stop
          @cancel="cancelAnnotationEditor"
          @save="saveAnnotationEditorText"
        />
        <div v-if="annotationDraft" class="reflow-annotation-draft" :class="[`reflow-annotation-${annotationDraft.type}`, {'reflow-annotation-vertical': verticalText}]" :style="annotationDraftStyle()" />
      </div>
      <div v-if="paginationItems.length === 0" class="reflow-status">No text blocks detected</div>
      <template v-else-if="isTwoColumns">
        <div class="reflow-column" :style="columnPaneStyle">
          <template v-for="(item, i) in displayColumnLeftItems">
            <span
              v-if="item.type === 'break'"
              :key="`l-break-${i}`"
              class="line-break"
            />
            <span
              v-else-if="item.type === 'indent'"
              :key="`l-indent-${i}`"
              class="line-indent"
              :style="indentStyle(item)"
            />
            <span
              v-else-if="item.type === 'word' && isSpriteWordItem(item)"
              :key="`l-word-${i}`"
              class="word-block word-block-sprite"
              :data-source-page="item.sourcePageNumber"
              :data-source-x="item.x"
              :data-source-y="item.y"
              :data-source-w="item.w"
              :data-source-h="item.h"
              :data-source-width="item.sourceWidth || item.workWidth"
              :data-source-height="item.sourceHeight || item.workHeight"
              :style="wordBlockStyle(item)"
              @click="handleAnnotationWordClick($event, item)"
            />
            <img
              v-else-if="item.type === 'word' && item.src"
              :key="`l-word-${i}`"
              :src="item.src"
              class="word-block"
              :data-source-page="item.sourcePageNumber"
              :data-source-x="item.x"
              :data-source-y="item.y"
              :data-source-w="item.w"
              :data-source-h="item.h"
              :data-source-width="item.sourceWidth || item.workWidth"
              :data-source-height="item.sourceHeight || item.workHeight"
              :style="wordBlockStyle(item)"
              alt=""
              @click="handleAnnotationWordClick($event, item)"
            />
            <span
              v-else-if="item.type === 'image' && item.src"
              :key="`l-image-${i}`"
              class="reflow-image-frame"
              :style="imageFrameStyle(item)"
            >
              <img
                :src="item.src"
                class="reflow-image-block"
                data-reader-magnifiable="true"
                alt=""
                @click.stop.prevent="handleReflowImageClick(item.src)"
              />
              <button
                type="button"
                class="reflow-image-view"
                title="查看图片"
                aria-label="查看图片"
                @click.stop.prevent="handleReflowImageClick(item.src)"
              ><v-icon small>mdi-magnify-plus-outline</v-icon></button>
            </span>
          </template>
        </div>
        <div class="reflow-column-divider" />
        <div class="reflow-column" :style="columnPaneStyle">
          <template v-for="(item, i) in displayColumnRightItems">
            <span
              v-if="item.type === 'break'"
              :key="`r-break-${i}`"
              class="line-break"
            />
            <span
              v-else-if="item.type === 'indent'"
              :key="`r-indent-${i}`"
              class="line-indent"
              :style="indentStyle(item)"
            />
            <span
              v-else-if="item.type === 'word' && isSpriteWordItem(item)"
              :key="`r-word-${i}`"
              class="word-block word-block-sprite"
              :data-source-page="item.sourcePageNumber"
              :data-source-x="item.x"
              :data-source-y="item.y"
              :data-source-w="item.w"
              :data-source-h="item.h"
              :data-source-width="item.sourceWidth || item.workWidth"
              :data-source-height="item.sourceHeight || item.workHeight"
              :style="wordBlockStyle(item)"
              @click="handleAnnotationWordClick($event, item)"
            />
            <img
              v-else-if="item.type === 'word' && item.src"
              :key="`r-word-${i}`"
              :src="item.src"
              class="word-block"
              :data-source-page="item.sourcePageNumber"
              :data-source-x="item.x"
              :data-source-y="item.y"
              :data-source-w="item.w"
              :data-source-h="item.h"
              :data-source-width="item.sourceWidth || item.workWidth"
              :data-source-height="item.sourceHeight || item.workHeight"
              :style="wordBlockStyle(item)"
              alt=""
              @click="handleAnnotationWordClick($event, item)"
            />
            <span
              v-else-if="item.type === 'image' && item.src"
              :key="`r-image-${i}`"
              class="reflow-image-frame"
              :style="imageFrameStyle(item)"
            >
              <img
                :src="item.src"
                class="reflow-image-block"
                data-reader-magnifiable="true"
                alt=""
                @click.stop.prevent="handleReflowImageClick(item.src)"
              />
              <button
                type="button"
                class="reflow-image-view"
                title="查看图片"
                aria-label="查看图片"
                @click.stop.prevent="handleReflowImageClick(item.src)"
              ><v-icon small>mdi-magnify-plus-outline</v-icon></button>
            </span>
          </template>
        </div>
      </template>
      <template v-else>
        <template v-for="(item, i) in visibleItems">
          <span
            v-if="item.type === 'break'"
            :key="`break-${i}`"
            class="line-break"
          />
          <span
            v-else-if="item.type === 'indent'"
            :key="`indent-${i}`"
            class="line-indent"
            :style="indentStyle(item)"
          />
          <span
            v-else-if="item.type === 'word' && isSpriteWordItem(item)"
            :key="`word-${i}`"
            class="word-block word-block-sprite"
            :data-source-page="item.sourcePageNumber"
            :data-source-x="item.x"
            :data-source-y="item.y"
            :data-source-w="item.w"
            :data-source-h="item.h"
            :style="wordBlockStyle(item)"
            @click="handleAnnotationWordClick($event, item)"
          />
          <img
            v-else-if="item.type === 'word' && item.src"
            :key="`word-${i}`"
            :src="item.src"
            class="word-block"
            :data-source-page="item.sourcePageNumber"
            :data-source-x="item.x"
            :data-source-y="item.y"
            :data-source-w="item.w"
            :data-source-h="item.h"
            :style="wordBlockStyle(item)"
            alt=""
            @click="handleAnnotationWordClick($event, item)"
          />
          <span
            v-else-if="item.type === 'image' && item.src"
            :key="`image-${i}`"
            class="reflow-image-frame"
            :style="imageFrameStyle(item)"
          >
            <img
              :src="item.src"
              class="reflow-image-block"
              data-reader-magnifiable="true"
              alt=""
              @click.stop.prevent="handleReflowImageClick(item.src)"
            />
            <button
              type="button"
              class="reflow-image-view"
              title="查看图片"
              aria-label="查看图片"
              @click.stop.prevent="handleReflowImageClick(item.src)"
            ><v-icon small>mdi-magnify-plus-outline</v-icon></button>
          </span>
        </template>
      </template>
    </div>
    <div
      v-if="!preload && annotationsVisible && annotationEditMode"
      class="reflow-annotation-toolbar"
      @click.stop
      @pointerdown.stop
      @touchstart.stop
    >
      <span class="reflow-annotation-toolbar-label">编辑标注</span>
      <button type="button" class="reflow-annotation-mode-toggle" @click="toggleAnnotationEditMode">退出编辑</button>
      <button v-if="annotationEditMode" type="button" :class="{'reflow-annotation-tool-active': annotationTool === 'line'}" @click="setAnnotationToolValue('line')">{{ verticalText ? '竖线' : '横线' }}</button>
      <button v-if="annotationEditMode" type="button" :class="{'reflow-annotation-tool-active': annotationTool === 'curve'}" @click="setAnnotationToolValue('curve')">曲线</button>
      <button v-if="annotationEditMode" type="button" :class="{'reflow-annotation-tool-active': annotationTool === 'wavy'}" @click="setAnnotationToolValue('wavy')">波浪线</button>
      <button v-if="annotationEditMode" type="button" :class="{'reflow-annotation-tool-active': annotationTool === 'text'}" @click="setAnnotationToolValue('text')">文本框</button>
      <button v-if="annotationEditMode" type="button" :class="{'reflow-annotation-tool-active': annotationTool === 'select'}" title="选择标注" @click="setAnnotationToolValue('select')">选择</button>
      <button v-if="annotationEditMode" type="button" :class="{'reflow-annotation-tool-active': annotationTool === 'eraser'}" title="擦除标注" @click="setAnnotationToolValue('eraser')">擦除</button>
      <button v-if="annotationEditMode" type="button" class="reflow-annotation-delete-selected" :disabled="!selectedAnnotationId" title="删除选中标注" @click="removeSelectedAnnotation">删除选中</button>
      <button type="button" class="reflow-annotation-toolbar-close" title="关闭标注" aria-label="关闭标注" @click="toggleAnnotationsVisible">×</button>
    </div>
    <button v-if="!preload && annotationsVisible && annotationListCollapsed" type="button" class="reflow-annotation-list-expand" title="展开标注列表" @click="annotationListCollapsed = false">标注</button>
    <aside v-if="!preload && annotationsVisible && !annotationListCollapsed" class="reflow-annotation-list-layer" @pointerdown.stop @click.stop>
      <div class="reflow-annotation-list-header"><span>标注列表</span><span>{{ allAnnotations.length }}</span><button type="button" title="编辑标注" @click.stop="toggleAnnotationEditMode">编辑</button><button type="button" title="折叠列表" @click.stop="collapseAnnotationList">−</button></div>
      <div v-if="allAnnotations.length === 0" class="reflow-annotation-list-empty">暂无标注</div>
      <div
        v-for="annotation in allAnnotations"
        :key="`annotation-list-${annotation.id}`"
        class="reflow-annotation-list-item"
        :class="{'reflow-annotation-list-item-selected': selectedAnnotationId === annotation.id}"
        role="button"
        tabindex="0"
        @click="selectAnnotationPage(annotation)"
      >
        <v-icon small>{{ annotation.type === 'text' ? 'mdi-note-text-outline' : annotation.type === 'curve' ? 'mdi-chart-bell-curve' : annotation.type === 'wavy' ? 'mdi-wave' : 'mdi-minus' }}</v-icon>
        <span>第 {{ annotation.sourcePageNumber }} 页 · {{ annotation.type === 'text' ? '文本' : annotation.type === 'wavy' ? '波浪线' : annotation.type === 'curve' ? '曲线' : '直线' }}</span>
        <button type="button" class="reflow-annotation-list-delete" title="删除标注" @click.stop="removeAnnotation(annotation.id)">×</button>
      </div>
    </aside>
    <div
      v-if="!preload && paginationItems.length > 0"
      ref="measureWrapper"
      class="reflow-measure-wrapper"
      :class="{'vertical-reflow-wrapper': verticalText}"
      :style="measureWrapperStyle"
      aria-hidden="true"
    >
      <template v-for="(item, i) in paginationItems">
        <span
          v-if="item.type === 'break'"
          :key="`measure-break-${i}`"
          class="line-break"
        />
        <span
          v-else-if="item.type === 'indent'"
          :key="`measure-indent-${i}`"
          class="line-indent"
          :style="indentStyle(item)"
        />
        <span
          v-else-if="item.type === 'word' && isSpriteWordItem(item)"
          :key="`measure-word-${i}`"
          class="word-block word-block-sprite"
          :style="wordBlockMeasureStyle(item)"
        />
        <img
          v-else-if="item.type === 'word' && item.src"
          :key="`measure-word-${i}`"
          :src="item.src"
          class="word-block"
          :style="wordBlockStyle(item)"
          alt=""
        />
        <img
          v-else-if="item.type === 'image' && item.src"
          :key="`measure-image-${i}`"
          :src="item.src"
          class="reflow-image-block"
          :style="imageBlockStyle(item)"
          alt=""
        />
      </template>
    </div>
  </div>
</template>

<script lang="ts">
import Vue from 'vue'
import ReflowAnnotationEditor from '@/components/readers/ReflowAnnotationEditor.vue'
import {PageDtoWithUrl} from '@/types/komga-books'
import {
  normalizeReflowAnnotationPoint,
  normalizeReflowAnnotationRect,
  normalizeReflowAnnotations,
  ReflowAnnotation,
  ReflowAnnotationRect,
  ReflowAnnotationType,
} from '@/functions/reflow-annotations'

type ReflowAnnotationTool = ReflowAnnotationType | 'select' | 'eraser'
import {
  DocumentRemoveBackgroundMode,
  DocumentRemoveWatermarkMode,
  enhanceTextContrast,
  preprocessDocumentCanvas,
} from '@/functions/image-enhancement'
import {detectAutoDeskewAngle} from '@/functions/auto-deskew'
import {isStickyMobileReaderActive} from '@/functions/mobile-reader'
import {
  canonicalPageImageUrl,
  loadCachedPageImageWithStats,
  PageImageLoadResult,
  PageImageLoadSource,
} from '@/functions/page-image-cache'
import {mergeVerticalColumnBands} from '@/functions/vertical-reflow'
import type {ReflowAnalysisWorkerResponse, ReflowWorkerRoi} from '@/functions/reflow-analysis-worker'
import {createReflowAnalysisWorker} from '@/functions/reflow-analysis-worker-factory'
import {FilterWorkerPool} from '@/functions/worker-pool'
import {getReflowResult, putReflowResult} from '@/functions/reflow-result-cache'
import {localReflowScale, repairInvertedGlyphComponents} from '@/functions/local-reflow-engine'
import type {LocalReflowOptions, LocalReflowResult} from '@/functions/local-reflow-engine'
import {
  contiguousReflowPageCount,
  fitReflowImageDimensions,
  hasVerticalParagraphBlankTail,
  mergeReflowContinuationItems,
  ReflowContinuationPage,
  reflowVirtualPageIndexForSource,
  verticalReflowLineIndent,
  visibleReflowSourcePageNumber,
} from '@/functions/reflow-stream'

type ReflowOptions = {
  algorithmMode?: ReflowAlgorithmMode,
  autoCropBorder: boolean,
  textScale: number,
  columnCount: number,
  skewCorrection: number,
  autoSkewCorrection: boolean,
  threshold: number,
  columnGap: number,
  wordGap: number,
  strokeStrength: number,
  contrastEnhancement: boolean,
  matchBackground: boolean,
  matchBackgroundMode: MatchBackgroundMode,
  optimizeBackground?: DocumentRemoveBackgroundMode,
  removeBackground?: DocumentRemoveBackgroundMode,
  removeWatermark?: DocumentRemoveWatermarkMode,
  imageQuality: number,
  blockSpacing: number,
  verticalText: boolean,
  verticalDirection: VerticalDirection,
  marginTop: number,
  marginRight: number,
  marginBottom: number,
  marginLeft: number,
  cropRoisByParity?: Partial<Record<PageParity, Roi | null | undefined>> & {
    regionCount?: number,
    regions?: Partial<Record<PageParity, Array<Roi | null | undefined>>>,
    explicit?: Partial<Record<PageParity, boolean>>,
    explicitRegions?: Partial<Record<PageParity, boolean[]>>,
  },
  manualImageRoisByPage?: {
    regionCount?: number,
    pages?: Record<string, Array<Roi | null | undefined>>,
  },
  deskewAnalysisRoisByParity?: Partial<Record<PageParity, Roi | null | undefined>>,
  deskewUseCropRegion?: boolean,
}

type Roi = {
  x: number,
  y: number,
  w: number,
  h: number,
}

type PageParity = 'odd' | 'even'
type MatchBackgroundMode = 'original' | 'monochrome' | 'grayscale'
type ReflowAlgorithmMode = 'original' | 'koreader'
type VerticalDirection = 'ltr' | 'rtl'
type CropRegionIndex = number
type CropTarget = 'text' | 'image' | 'deskew'
type CropAdjustMode = 'move' | 'top' | 'right' | 'bottom' | 'left'
type CropResizeEdge = Exclude<CropAdjustMode, 'move'>

type Column = {
  start: number,
  end: number,
}

type Line = {
  start: number,
  end: number,
}

type WordBlock = {
  x: number,
  y: number,
  w: number,
  h: number,
}

type BlockEdges = {
  left: boolean,
  right: boolean,
  top: boolean,
  bottom: boolean,
}

type EdgeAdjustedBlock = {
  block: WordBlock,
  dirtyEdges: BlockEdges,
}

type InkBlockMetrics = {
  bounds: WordBlock,
  inkCount: number,
}

type ImageRegion = Roi

type RenderedWordBlock = WordBlock & {
  type: 'word',
  src?: string,
  pageTextureUrl?: string,
  pageTextureBlob?: Blob,
  workWidth?: number,
  workHeight?: number,
  sourceWidth?: number,
  sourceHeight?: number,
  height: number,
  width?: number,
}

type RenderedImageBlock = ImageRegion & {
  type: 'image',
  src: string,
  sourceWidth: number,
  sourceHeight: number,
  width: number,
  height: number,
  isInline?: boolean,
}

type LineBreakItem = {
  type: 'break',
}

type LineIndentItem = {
  type: 'indent',
  width: number,
  sourceWidth: number,
}

type ReflowItem = (RenderedWordBlock | RenderedImageBlock | LineBreakItem | LineIndentItem) & {
  sourcePageNumber?: number,
}

type WordLine = {
  column: Column,
  line: Line,
  words: WordBlock[],
}

type DetectedReflowContent = {
  lines: WordLine[],
  imageRegions: ImageRegion[],
}

type CropRect = {
  key: string,
  active: boolean,
  style: object,
}

type ReflowCachePayload = {
  pageNumber: number,
  cacheKey: string,
  items: ReflowItem[],
  pageBackground: string,
  pageTextureUrl?: string,
  pageTextureBlob?: Blob,
  workWidth?: number,
  workHeight?: number,
  transferStats?: ReflowTransferStats,
  networkTransferBytes?: number,
}

type ReflowTransferStats = {
  originalImageBytes: number,
  transferBytes: number,
  originalImageSource?: PageImageLoadSource,
  encodedImageBytes?: number,
  processingTimeMs?: number,
  imageLoadMs?: number,
  canvasPrepareMs?: number,
  workerWaitMs?: number,
  workerAlgorithmMs?: number,
  workerEncodingMs?: number,
  workerTotalMs?: number,
  encodedSliceCount?: number,
  encodedSourceBytes?: number,
  encodedBlobBytes?: number,
  encodedDataUrlChars?: number,
  repaginateMs?: number,
  totalTimeMs?: number,
  timings?: {
    cacheLookupMs?: number,
    cacheHit?: boolean,
    queueWaitMs?: number,
    sourceLoadMs?: number,
    decodeMs?: number,
    transformMs?: number,
    analysisRenderMs?: number,
    responseBuildMs?: number,
    processingMs?: number,
  },
}

type ServerReflowResponse = {
  pageNumber: number,
  pageBackground: string,
  sourceWidth: number,
  sourceHeight: number,
  originalImageBytes: number,
  uploadedImageBytes?: number,
  transferBytes: number,
  encodedImageBytes?: number,
  processingTimeMs: number,
  timings?: ReflowTransferStats['timings'],
  items: ReflowItem[],
}

type ReflowRegionSource = {
  canvas: HTMLCanvasElement,
  detectionRoi?: Roi,
  sourceOffset?: Roi,
}

type DetectionCanvasSource = {
  canvas: HTMLCanvasElement,
  scale: number,
}

type ReflowOptionsSnapshot = {
  algorithmMode: ReflowAlgorithmMode,
  textScale: number,
  columnCount: number,
  skewCorrection: number,
  autoSkewCorrection: boolean,
  verticalText: boolean,
  verticalDirection: VerticalDirection,
  strokeStrength: number,
  contrastEnhancement: boolean,
  matchBackground: boolean,
  matchBackgroundMode: MatchBackgroundMode,
  optimizeBackground: DocumentRemoveBackgroundMode,
  removeBackground: DocumentRemoveBackgroundMode,
  removeWatermark: DocumentRemoveWatermarkMode,
  imageQuality: number,
  blockSpacing: number,
  cropRoisKey: string,
  manualImageRoisKey: string,
  deskewAnalysisRoisKey: string,
  deskewUseCropRegion: boolean,
  displayColumns?: string,
  formulaProtection?: boolean,
}

let reflowWorkerPool: FilterWorkerPool | undefined
let reflowWorkerWarmupRequestId = 0

function reflowPool(): FilterWorkerPool {
  if (!reflowWorkerPool) reflowWorkerPool = new FilterWorkerPool(createReflowAnalysisWorker)
  return reflowWorkerPool
}

const LOCAL_REFLOW_WORKER_TIMEOUT_MS = 15000
const THRESHOLD = 185
const COLUMN_GAP = 15
const WORD_GAP = 3
const BLOCK_PADDING = 1
const WORD_SCALE = 0.4
const MIN_CROP_SIZE = 15
const MAX_CROP_REGIONS = 8
const MIN_INDENT = 8
const EDGE_INK_THRESHOLD = 245
const MAX_EDGE_TRIM = 6
const MAX_EDGE_EXPANSION = 10
const DEFAULT_REFLOW_IMAGE_QUALITY = 80
const REFLOW_IMAGE_QUALITY_OPTIONS = [90, 80, 70, 60, 50, 40]
const SPLIT_GUARD_BAND = 5
const DETECTION_FULL_RES_MAX_PIXELS = 6000000
const DETECTION_MAX_SIDE = 2800
const DETECTION_MAX_PIXELS = 5000000
const DETECTION_MIN_SCALE = 0.4
const REFLOW_RESPONSE_VERSION = 19

export default Vue.extend({
  components: {ReflowAnnotationEditor},
  name: 'ReflowedPage',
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
    options: {
      type: Object as () => ReflowOptions,
      required: true,
    },
    cachedItems: {
      type: Array as () => ReflowItem[] | undefined,
      default: undefined,
    },
    cachedPageBackground: {
      type: String,
      default: '',
    },
    cachedPageTextureUrl: {
      type: String,
      default: '',
    },
    cachedPageTextureBlob: {
      type: Object as () => Blob | undefined,
      default: undefined,
    },
    cachedWorkWidth: {
      type: Number,
      default: undefined,
    },
    cachedWorkHeight: {
      type: Number,
      default: undefined,
    },
    cachedTransferStats: {
      type: Object as () => ReflowTransferStats | undefined,
      default: undefined,
    },
    sessionTransferBytes: {
      type: Number,
      default: undefined,
    },
    sessionReflowTransferBytes: {
      type: Number,
      default: undefined,
    },
    sessionOriginalTransferBytes: {
      type: Number,
      default: undefined,
    },
    continuationPages: {
      type: Array as () => Array<ReflowContinuationPage<ReflowItem>>,
      default: () => [],
    },
    cacheKey: {
      type: String,
      default: '',
    },
    nightDisplay: {
      type: Boolean,
      default: false,
    },
    magnifierActive: {
      type: Boolean,
      default: false,
    },
    prefetchAhead: {
      type: Number,
      default: 3,
    },
    serverReflow: {
      type: Boolean,
      default: false,
    },
    serverReflowUrl: {
      type: String,
      default: '',
    },
    controlsTopOffset: {
      type: Number,
      default: 0,
    },
    controlsBottomOffset: {
      type: Number,
      default: 0,
    },
    preload: {
      type: Boolean,
      default: false,
    },
    startAtEnd: {
      type: Boolean,
      default: false,
    },
    deferReflow: {
      type: Boolean,
      default: false,
    },
    annotations: {
      type: Array as () => ReflowAnnotation[],
      default: () => [],
    },
    annotationsVisible: {
      type: Boolean,
      default: false,
    },
    annotationTool: {
      type: String as () => ReflowAnnotationTool,
      default: 'line',
    },
    selectedAnnotationId: {
      type: String,
      default: '',
    },
    annotationEditMode: {
      type: Boolean,
      default: false,
    },
  },
  data: () => {
    return {
      loading: false,
      error: false,
      errorMessage: '',
      reflowItems: [] as ReflowItem[],
      pages: [] as ReflowItem[][],
      verticalPageColumnGaps: [] as number[],
      virtualPageIndex: 0,
      viewportWidth: 0,
      viewportHeight: 0,
      viewportResizeFrame: undefined as number | undefined,
      viewportResizeSettleTimer: undefined as number | undefined,
      viewportResizeObserver: undefined as ResizeObserver | undefined,
      viewportResizeUsesAnimationFrame: false,
      pageBackground: '#fff',
      lastDetectionKey: '',
      localPageTextureUrl: '',
      localPageTextureBlob: undefined as Blob | undefined,
      localPageTextureUrls: {} as Record<number, string>,
      localPageTextureBlobs: {} as Record<number, Blob>,
      localPageTextureDimensions: {} as Record<number, {width: number, height: number}>,
      localTextureWidth: 0,
      localTextureHeight: 0,
      objectUrl: '',
      objectUrlSource: '',
      objectUrlBytes: 0,
      objectUrlTransferBytes: 0,
      objectUrlLoadSource: undefined as PageImageLoadSource | undefined,
      decodedImage: undefined as HTMLImageElement | undefined,
      decodedImageSource: '',
      sourceImagePromise: undefined as Promise<HTMLImageElement> | undefined,
      sourceImagePromiseKey: '',
      cropObjectUrl: '',
      cropObjectUrlSkewCorrection: 0,
      cropObjectUrlSource: '',
      cropObjectUrlPreparationKey: '',
      cropSourceObjectUrl: '',
      cropSourceObjectUrlSource: '',
      cropPageNumber: 0,
      cropPageUrl: '',
      displayedSourcePageNumber: 0,
      displayedSourcePageUrl: '',
      cropImageSize: {w: 0, h: 0},
      cropImageRequestId: 0,
      cropImagePreparationTimer: undefined as number | undefined,
      serverRequestController: undefined as AbortController | undefined,
      localAnalysisWorker: undefined as Worker | undefined,
      requestId: 0,
      reflowTraceId: '',
      reflowRunning: false,
      reflowPending: false,
      controlsCollapsed: true,
      reflowControlsTab: 'layout' as 'layout' | 'display' | 'deskew' | 'annotations',
      controlsPosition: {x: 0, y: 0},
      controlsDragStart: {x: 0, y: 0},
      controlsDragOrigin: {x: 0, y: 0},
      controlsDragPointerId: undefined as number | undefined,
      controlsDragging: false,
      controlsDragMoved: false,
      magnifierPressTimer: undefined as number | undefined,
      magnifierLongPressTriggered: false,
      controlsPositionInitialized: false,
      controlsSide: 'right' as 'left' | 'right',
      imageSize: {w: 0, h: 0},
      transferStats: undefined as ReflowTransferStats | undefined,
      cropMode: false,
      cropTarget: 'text' as CropTarget,
      cropWarning: '',
      cropEntrySnapshot: '',
      cropDirty: false,
      activeCropRegion: 0 as CropRegionIndex,
      cropRegionCount: 2,
      activeManualImageRegion: 0 as CropRegionIndex,
      manualImageRegionCount: 2,
      drawingCrop: false,
      cropAdjustMode: undefined as CropAdjustMode | undefined,
      cropAdjustMoved: false,
      cropAdjustPointerActive: false,
      cropAdjustStartPoint: {x: 0, y: 0},
      cropAdjustStartRoi: undefined as Roi | undefined,
      cropZoom: 1,
      cropPanMode: false,
      cropStart: {x: 0, y: 0},
      cropPreviousRoi: undefined as Roi | undefined,
      cropRoisByParity: {
        odd: Array(MAX_CROP_REGIONS).fill(undefined),
        even: Array(MAX_CROP_REGIONS).fill(undefined),
      } as Record<PageParity, Array<Roi | undefined>>,
      explicitCropRoisByParity: {
        odd: Array(MAX_CROP_REGIONS).fill(false),
        even: Array(MAX_CROP_REGIONS).fill(false),
      } as Record<PageParity, boolean[]>,
      manualImageRoisByPage: {} as Record<string, Array<Roi | undefined>>,
      deskewAnalysisRoisByParity: {
        odd: undefined,
        even: undefined,
      } as Record<PageParity, Roi | undefined>,
      draftRoi: undefined as Roi | undefined,
      pendingColumnCount: 1,
      pendingSkewCorrection: 0,
      pendingAutoSkewCorrection: false,
      pendingDeskewUseCropRegion: false,
      detectedAutoSkewCorrection: 0,
      pendingVerticalText: false,
      pendingVerticalDirection: 'rtl' as VerticalDirection,
      pendingStrokeStrength: 0.1,
      pendingContrastEnhancement: true,
      pendingFormulaProtection: false,
      pendingMatchBackground: false,
      pendingMatchBackgroundMode: 'grayscale' as MatchBackgroundMode,
      pendingOptimizeBackground: 'none' as DocumentRemoveBackgroundMode,
      pendingRemoveBackground: 'none' as DocumentRemoveBackgroundMode,
      pendingRemoveWatermark: 'none' as DocumentRemoveWatermarkMode,
      pendingImageQuality: DEFAULT_REFLOW_IMAGE_QUALITY,
      pendingBlockSpacing: 6,
      pendingDisplayColumns: 'auto',
      optionsSnapshot: undefined as ReflowOptionsSnapshot | undefined,
      forceReflowOnce: false,
      reflowRetryBudget: 2,
      annotationGesture: undefined as {pointerId: number, startX: number, startY: number, displayStartX: number, displayStartY: number, rect: DOMRect, sourcePageNumber: number, points: Array<{x: number, y: number}>} | undefined,
      annotationCurveSourcePoints: [] as Array<{x: number, y: number}>,
      annotationCurveCanvas: undefined as HTMLCanvasElement | undefined,
      annotationCanvasContext: undefined as CanvasRenderingContext2D | null | undefined,
      annotationDraft: undefined as ReflowAnnotation | undefined,
      annotationEditorVisible: false,
      annotationEditorText: '',
      annotationEditorAnnotation: undefined as ReflowAnnotation | undefined,
      annotationListCollapsed: false,
    locallyRemovedAnnotationIds: [] as string[],
    }
  },
  computed: {
    displayColumns(): string {
      const val = this.options?.displayColumns
      if (val === '1' || val === 1) return '1'
      if (val === '2' || val === 2) return '2'
      return 'auto'
    },
    prefetchAheadCount(): number {
      const value = Number(this.prefetchAhead)
      if (!Number.isFinite(value)) return 0
      return Math.max(0, Math.min(10, Math.round(value)))
    },
    controlDisplayColumns(): string {
      const val = this.pendingDisplayColumns
      if (val === '1' || val === 1) return '1'
      if (val === '2' || val === 2) return '2'
      return 'auto'
    },
    hasOnlySingleFallbackImage(): boolean {
      const items = (this as any).reflowItems
      if (Array.isArray(items) && items.length === 1 && items[0]?.type === 'image') return true
      const pages = (this as any).pages
      if (Array.isArray(pages) && pages.length === 1 && pages[0]?.length === 1 && pages[0][0]?.type === 'image') return true
      return false
    },
    effectiveDisplayColumns(): number {
      if (this.verticalText) return 1
      if ((this as any).hasOnlySingleFallbackImage) return 1
      const setting = this.controlDisplayColumns || this.displayColumns
      if (setting === '1') return 1
      if (setting === '2') return 2
      const width = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth || 0
      return width >= 900 ? 2 : 1
    },
    isTwoColumns(): boolean {
      return this.effectiveDisplayColumns === 2
    },
    displayColumnLeftItems(): ReflowItem[] {
      return this.pages[this.virtualPageIndex] || []
    },
    displayColumnRightItems(): ReflowItem[] {
      return this.pages[this.virtualPageIndex + 1] || []
    },
    reflowColumnGap(): number {
      const totalWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth || 320
      return Math.max(16, Math.min(40, Math.round(totalWidth * 0.025)))
    },
    reflowInlineGap(): number {
      // Word slices already retain the source glyph positions. Reusing paragraph
      // spacing between every slice makes Chinese lines wrap several characters early.
      return Math.min(1, Math.max(0, this.blockSpacing * 0.2))
    },
    columnPaneStyle(): object {
      const width = this.columnContentWidth()
      return {
        width: `${width}px`,
        maxWidth: `${width}px`,
        flex: `0 0 ${width}px`,
        height: '100%',
        minHeight: `${this.pageContentHeight()}px`,
        display: 'flex',
        flexDirection: 'row',
        flexWrap: 'wrap',
        alignItems: 'flex-end',
        alignContent: 'flex-start',
        columnGap: `${this.reflowInlineGap}px`,
        rowGap: `${Math.round(this.blockSpacing * 1.5)}px`,
        boxSizing: 'border-box',
        overflow: 'hidden',
      }
    },
    visibleItems(): ReflowItem[] {
      return this.pages[this.virtualPageIndex] || this.paginationItems
    },
    allAnnotations(): ReflowAnnotation[] {
      const removed = new Set(this.locallyRemovedAnnotationIds)
      return normalizeReflowAnnotations(this.annotations).filter(annotation => !removed.has(annotation.id))
    },
    visibleAnnotations(): ReflowAnnotation[] {
      const sourcePages = new Set(this.visibleSourcePageNumbers)
      const current = this.allAnnotations.filter(annotation => sourcePages.has(annotation.sourcePageNumber))
      const selected = this.allAnnotations.find(annotation => annotation.id === this.selectedAnnotationId)
      return selected && !current.some(annotation => annotation.id === selected.id) ? [...current, selected] : current
    },
    visibleSourcePageNumbers(): number[] {
      const items = this.isTwoColumns
        ? [...(this.displayColumnLeftItems || []), ...(this.displayColumnRightItems || [])]
        : this.visibleItems
      const sourcePages = new Set<number>()
      items.forEach(item => {
        const sourcePage = Number(item.sourcePageNumber)
        if (Number.isFinite(sourcePage) && sourcePage > 0) sourcePages.add(Math.round(sourcePage))
      })
      sourcePages.add(this.page.number)
      sourcePages.add(this.activeVisibleSourcePageNumber)
      return Array.from(sourcePages).filter(page => Number.isFinite(page) && page > 0)
    },
    paginationItems(): ReflowItem[] {
      return mergeReflowContinuationItems(this.reflowItems, this.page.number, this.continuationPages)
    },
    streamPageCount(): number {
      return contiguousReflowPageCount(this.page.number, this.continuationPages)
    },
    textScalePercent(): number {
      return this.clampNumber(this.options.textScale, 10, 140, WORD_SCALE * 100)
    },
    columnCount(): number {
      return this.normalizedColumnCount()
    },
    skewCorrection(): number {
      return this.normalizedSkewCorrection(this.options.skewCorrection)
    },
    skewCorrectionLabel(): string {
      const prefix = this.skewCorrection > 0 ? '+' : ''
      return `${prefix}${this.skewCorrection.toFixed(1)}°`
    },
    verticalText(): boolean {
      return this.options.verticalText === true
    },
    verticalDirection(): VerticalDirection {
      return this.options.verticalDirection === 'ltr' ? 'ltr' : 'rtl'
    },
    darkDisplay(): boolean {
      return this.nightDisplay
    },
    strokeStrength(): number {
      return this.clampNumber(this.options.strokeStrength, 0.1, 3, 0.1)
    },
    imageQuality(): number {
      return this.normalizedImageQuality(this.options.imageQuality)
    },
    imageQualityOptions(): number[] {
      return REFLOW_IMAGE_QUALITY_OPTIONS
    },
    contrastEnhancement(): boolean {
      return this.options.contrastEnhancement !== false
    },
    matchBackground(): boolean {
      return this.options.matchBackground === true
    },
    matchBackgroundMode(): MatchBackgroundMode {
      if (this.options.matchBackgroundMode === 'original') return 'original'
      return this.options.matchBackgroundMode === 'monochrome' ? 'monochrome' : 'grayscale'
    },
    optimizeBackground(): DocumentRemoveBackgroundMode {
      const mode = this.options.optimizeBackground || this.options.removeBackground
      if (mode === 'clean' || mode === 'normalize') {
        return mode
      }
      return 'none'
    },
    removeBackground(): DocumentRemoveBackgroundMode {
      return this.optimizeBackground
    },
    removeWatermark(): DocumentRemoveWatermarkMode {
      if (this.options.removeWatermark === 'light' || this.options.removeWatermark === 'color') {
        return this.options.removeWatermark
      }
      return 'none'
    },
    blockSpacing(): number {
      return this.clampNumber(this.options.blockSpacing, 0, 24, 6)
    },
    controlColumnCount(): number {
      return Math.round(this.clampNumber(this.pendingColumnCount, 1, 4, 1))
    },
    controlSkewCorrection(): number {
      return this.normalizedSkewCorrection(this.pendingSkewCorrection)
    },
    controlSkewCorrectionLabel(): string {
      const prefix = this.controlSkewCorrection > 0 ? '+' : ''
      return `${prefix}${this.controlSkewCorrection.toFixed(1)}°`
    },
    autoSkewCorrection(): boolean {
      return this.options.autoSkewCorrection === true
    },
    controlAutoSkewCorrection(): boolean {
      return this.pendingAutoSkewCorrection === true
    },
    controlDeskewUseCropRegion(): boolean {
      return this.pendingDeskewUseCropRegion === true && this.cropRegionCount === 1
    },
    detectedAutoSkewCorrectionLabel(): string {
      const prefix = this.detectedAutoSkewCorrection > 0 ? '+' : ''
      return `${prefix}${this.detectedAutoSkewCorrection.toFixed(1)}°`
    },
    controlVerticalText(): boolean {
      return this.pendingVerticalText === true
    },
    controlVerticalDirection(): VerticalDirection {
      return this.pendingVerticalDirection === 'ltr' ? 'ltr' : 'rtl'
    },
    controlStrokeStrength(): number {
      return this.roundStrokeStrength(this.pendingStrokeStrength)
    },
    controlContrastEnhancement(): boolean {
      return this.pendingContrastEnhancement !== false
    },
    controlFormulaProtection(): boolean {
      return this.pendingFormulaProtection === true
    },
    controlMatchBackground(): boolean {
      return this.pendingMatchBackground === true
    },
    controlMatchBackgroundMode(): MatchBackgroundMode {
      if (this.pendingMatchBackgroundMode === 'original') return 'original'
      return this.pendingMatchBackgroundMode === 'monochrome' ? 'monochrome' : 'grayscale'
    },
    controlOptimizeBackground(): DocumentRemoveBackgroundMode {
      if (this.pendingOptimizeBackground === 'clean' || this.pendingOptimizeBackground === 'normalize') {
        return this.pendingOptimizeBackground
      }
      if (this.pendingRemoveBackground === 'clean' || this.pendingRemoveBackground === 'normalize') {
        return this.pendingRemoveBackground
      }
      return this.optimizeBackground
    },
    controlRemoveBackground(): DocumentRemoveBackgroundMode {
      return this.controlOptimizeBackground
    },
    controlRemoveWatermark(): DocumentRemoveWatermarkMode {
      if (this.pendingRemoveWatermark === 'light' || this.pendingRemoveWatermark === 'color') {
        return this.pendingRemoveWatermark
      }
      return 'none'
    },
    controlImageQuality(): number {
      return this.normalizedImageQuality(this.pendingImageQuality)
    },
    controlBlockSpacing(): number {
      return this.clampNumber(this.pendingBlockSpacing, 0, 24, 6)
    },
    reflowControlsStyle(): object {
      const viewport = this.controlsViewportSize()
      return {
        left: `${this.controlsPosition.x}px`,
        top: `${this.controlsPosition.y}px`,
        maxHeight: `${Math.max(64, viewport.height - this.controlsPosition.y - 8)}px`,
      }
    },
    reflowWrapperStyle(): object {
      const style = {
        columnGap: `${this.reflowInlineGap}px`,
        rowGap: `${Math.round(this.blockSpacing * 1.5)}px`,
        height: `${this.pageContentHeight()}px`,
        minHeight: `${this.pageContentHeight()}px`,
        maxHeight: `${this.pageContentHeight()}px`,
        backgroundColor: this.wordOutputBackground(),
      }
      const horizontalBottomPadding = this.horizontalReflowBottomPadding()
      if (this.isTwoColumns) {
        return {
          ...style,
          paddingBottom: `${horizontalBottomPadding}px`,
          display: 'flex',
          flexDirection: 'row',
          flexWrap: 'nowrap',
          justifyContent: 'center',
          alignItems: 'stretch',
          gap: `${this.reflowColumnGap}px`,
          paddingLeft: `${this.horizontalContentPadding()}px`,
          paddingRight: `${this.horizontalContentPadding()}px`,
          boxSizing: 'border-box',
        }
      }
      if (!this.verticalText) return {
        ...style,
        paddingBottom: `${horizontalBottomPadding}px`,
      }
      const baseGap = Math.max(4, Math.round(this.blockSpacing * 0.85))
      const pageGap = this.verticalPageColumnGaps?.[this.virtualPageIndex] ?? baseGap
      const cssColumnGap = Math.max(1, Math.round((pageGap / 2) * 10) / 10)
      return {
        ...style,
        flexDirection: 'column',
        flexWrap: this.verticalDirection === 'rtl' ? 'wrap-reverse' : 'wrap',
        alignItems: 'center',
        alignContent: 'flex-start',
        columnGap: `${cssColumnGap}px`,
        rowGap: `${this.reflowInlineGap}px`,
        paddingTop: '16px',
        paddingBottom: '24px',
        paddingLeft: `${this.horizontalContentPadding()}px`,
        paddingRight: `${this.horizontalContentPadding()}px`,
        boxSizing: 'border-box',
      }
    },
    measureWrapperStyle(): object {
      const measureWidth = this.isTwoColumns
        ? this.columnContentWidth() + this.horizontalContentPadding() * 2
        : this.pageContentWidth()
      const style = {
        width: `${measureWidth}px`,
        columnGap: `${this.reflowInlineGap}px`,
        rowGap: `${Math.round(this.blockSpacing * 1.5)}px`,
      }
      const horizontalBottomPadding = this.horizontalReflowBottomPadding()
      if (!this.verticalText) return {
        ...style,
        paddingBottom: `${horizontalBottomPadding}px`,
      }
      const baseGap = Math.max(4, Math.round(this.blockSpacing * 0.85))
      const cssColumnGap = Math.max(1, Math.round((baseGap / 2) * 10) / 10)
      return {
        ...style,
        height: `${this.pageContentHeight()}px`,
        maxHeight: `${this.pageContentHeight()}px`,
        minHeight: `${this.pageContentHeight()}px`,
        flexDirection: 'column',
        flexWrap: this.verticalDirection === 'rtl' ? 'wrap-reverse' : 'wrap',
        alignItems: 'center',
        alignContent: 'flex-start',
        columnGap: `${cssColumnGap}px`,
        rowGap: `${this.reflowInlineGap}px`,
        paddingTop: '16px',
        paddingBottom: '24px',
        paddingLeft: `${this.horizontalContentPadding()}px`,
        paddingRight: `${this.horizontalContentPadding()}px`,
        boxSizing: 'border-box',
      }
    },
    pageParity(): PageParity {
      return this.page.number % 2 === 0 ? 'even' : 'odd'
    },
    activeVisibleSourcePageNumber(): number {
      const items = this.isTwoColumns
        ? [...(this.displayColumnLeftItems || []), ...(this.displayColumnRightItems || [])]
        : this.visibleItems
      return visibleReflowSourcePageNumber(items, this.page.number)
    },
    activeVisibleSourcePageUrl(): string {
      if (this.activeVisibleSourcePageNumber === this.page.number) return this.page.url
      return this.continuationPages.find(page => page.pageNumber === this.activeVisibleSourcePageNumber)?.pageUrl || this.page.url
    },
    selectionPageNumber(): number {
      return this.cropPageNumber || this.displayedSourcePageNumber || this.page.number
    },
    selectionPageParity(): PageParity {
      return this.selectionPageNumber % 2 === 0 ? 'even' : 'odd'
    },
    pageParityLabel(): string {
      return this.selectionPageParity === 'even' ? '偶数页' : '奇数页'
    },
    pageParityShortLabel(): string {
      return this.selectionPageParity === 'even' ? '偶数' : '奇数'
    },
    cropRegionCountOptions(): number[] {
      return Array.from({length: MAX_CROP_REGIONS}, (_, index) => index + 1)
    },
    cropRegionIndexes(): CropRegionIndex[] {
      return Array.from({length: this.cropRegionCount}, (_, index) => index)
    },
    manualImageRegionCountOptions(): number[] {
      return Array.from({length: MAX_CROP_REGIONS}, (_, index) => index + 1)
    },
    manualImageRegionIndexes(): CropRegionIndex[] {
      return Array.from({length: this.manualImageRegionCount}, (_, index) => index)
    },
    cropZoomLevels(): number[] {
      return [0.5, 0.6, 0.7, 0.8, 0.9, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0]
    },
    cropZoomPercentOptions(): number[] {
      return [50, 60, 70, 80, 90, 100, 150, 200, 250, 300, 350, 400]
    },
    selectAreaLabel(): string {
      return this.cropMode ? '完成' : '截取区域'
    },
    deskewAnalysisAreaLabel(): string {
      return this.cropMode && this.cropTarget === 'deskew' ? '完成' : `设置${this.pageParityShortLabel}纠斜文字区`
    },
    cropToolbarLabel(): string {
      if (this.cropTarget === 'deskew') return `拖拽选择${this.pageParityShortLabel}纠斜文字分析区`
      return this.cropTarget === 'image'
        ? `拖拽选择图片区域${this.activeManualImageRegion + 1}`
        : `拖拽选择${this.pageParityShortLabel}区域${this.activeCropRegion + 1}`
    },
    cropZoomPercent(): number {
      return Math.round(this.cropZoom * 100)
    },
    cropResizeEdges(): CropResizeEdge[] {
      return ['top', 'right', 'bottom', 'left']
    },
    cropStageStyle(): object {
      return {
        width: `${this.cropZoomPercent}%`,
      }
    },
    cropRoi(): Roi | undefined {
      return this.effectiveCropRoi(this.selectionPageParity, this.activeCropRegion)
    },
    manualImagePageKey(): string {
      return String(this.page.number)
    },
    selectionManualImagePageKey(): string {
      return String(this.selectionPageNumber)
    },
    manualImageRoi(): Roi | undefined {
      return this.manualImageRoisByPage[this.selectionManualImagePageKey]?.[this.activeManualImageRegion]
    },
    deskewAnalysisRoi(): Roi | undefined {
      return this.deskewAnalysisRoisByParity[this.selectionPageParity]
    },
    cropImageUrl(): string {
      if (this.cropMode && this.cropPageUrl) {
        const sourceKey = this.pageImageSourceKey(this.cropPageUrl)
        if (this.cropImageNeedsPreparation(this.controlSkewCorrection)) {
          if (this.cropObjectUrl && this.cropObjectUrlSource === sourceKey) return this.cropObjectUrl
        } else {
          if (this.objectUrl && this.objectUrlSource === sourceKey) return this.objectUrl
          if (this.cropSourceObjectUrl && this.cropSourceObjectUrlSource === sourceKey) return this.cropSourceObjectUrl
        }
        return ''
      }
      return this.cropObjectUrl || this.objectUrl
    },
    cropDisplayImageSize(): {w: number, h: number} {
      return this.cropImageSize.w && this.cropImageSize.h ? this.cropImageSize : this.imageSize
    },
    transferStatsLabel(): string {
      if (!this.transferStats) return ''
      const processing = this.transferStats.processingTimeMs !== undefined ? ` / ${Math.round(this.transferStats.processingTimeMs)}ms` : ''
      const encodedImages = this.transferStats.encodedImageBytes !== undefined ? ` / 字块 ${this.formatBytes(this.transferStats.encodedImageBytes)}` : ''
      const source = this.transferStats.originalImageSource
        ? ` / 原图${this.pageImageLoadSourceLabel(this.transferStats.originalImageSource)}`
        : ''
      const sessionDetails = this.sessionTransferBytes !== undefined
        ? `（响应 ${this.formatBytes(this.sessionReflowTransferBytes || 0)} / 原图 ${this.formatBytes(this.sessionOriginalTransferBytes || 0)}）`
        : ''
      const session = this.sessionTransferBytes !== undefined
        ? ` / 本次总流量 ${this.formatBytes(this.sessionTransferBytes)}${sessionDetails}`
        : ''
      return `源页 ${this.formatBytes(this.transferStats.originalImageBytes)} / 本页流量 ${this.formatBytes(this.transferStats.transferBytes)}${source}${session}${encodedImages}${processing}`
    },
    activeRoi(): Roi | undefined {
      if (this.draftRoi) return this.draftRoi
      if (this.cropTarget === 'image') return this.manualImageRoi
      if (this.cropTarget === 'deskew') return this.deskewAnalysisRoi
      return this.cropRoi
    },
    cropRects(): CropRect[] {
      if (!this.cropDisplayImageSize.w || !this.cropDisplayImageSize.h) return []
      if (this.cropTarget === 'deskew') {
        return this.activeRoi
          ? [{key: `deskew-${this.selectionPageParity}`, active: true, style: this.cropRectStyle(this.activeRoi)}]
          : []
      }
      if (this.cropTarget === 'image') {
        const rois = Array.from(
          {length: this.manualImageRegionCount},
          (_, index) => this.manualImageRoisByPage[this.selectionManualImagePageKey]?.[index],
        )
        return this.manualImageRegionIndexes
          .map(region => {
            const roi = region === this.activeManualImageRegion ? this.activeRoi : rois[region]
            if (!roi) return undefined
            return {
              key: `image-${this.manualImagePageKey}-${region}`,
              active: region === this.activeManualImageRegion,
              style: this.cropRectStyle(roi),
            } as CropRect
          })
          .filter((rect): rect is CropRect => !!rect)
      }
      const rois = this.effectiveCropRois(this.selectionPageParity)
      return this.cropRegionIndexes
        .map(region => {
          const roi = region === this.activeCropRegion ? this.activeRoi : rois[region]
          if (!roi) return undefined
          return {
            key: `${this.selectionPageParity}-${region}`,
            active: region === this.activeCropRegion,
            style: this.cropRectStyle(roi),
          } as CropRect
        })
        .filter((rect): rect is CropRect => !!rect)
    },
  },
  watch: {
    page: {
      handler() {
        this.syncPendingOptionsFromProps(true)
        this.syncCropRoisFromOptions()
        this.syncManualImageRoisFromOptions()
        this.draftRoi = undefined
        this.drawingCrop = false
        this.clearCropAdjustment()
        this.cropMode = false
        this.cropPageNumber = 0
        this.cropPageUrl = ''
        this.displayedSourcePageNumber = this.page.number
        this.displayedSourcePageUrl = this.page.url
        this.reflowRetryBudget = 2
        this.cropImageSize = {w: 0, h: 0}
        this.$emit('crop-mode-change', false)
        this.revokeObjectUrl()
        if (this.deferReflow) {
          this.loading = false
          this.error = false
          this.errorMessage = ''
          this.reflowItems = []
          this.pages = []
          this.virtualPageIndex = 0
          this.ensureCropImage(this.controlSkewCorrection)
          return
        }
        this.reflow()
      },
      immediate: true,
    },
    options: {
      handler() {
        this.syncPendingOptionsFromProps()
        if (this.cropMode) this.ensureCropImage(this.controlSkewCorrection)
      },
      deep: true,
    },
    effectiveDisplayColumns() {
      if (this.reflowItems.length > 0) {
        this.rescaleReflowItems()
      }
      this.repaginate(false)
    },
    targetWidth() {
      this.updateViewportMetrics()
      if (this.deferReflow) return
      if (this.reflowItems.length > 0) {
        this.rescaleReflowItems()
        this.repaginate(false)
        return
      }
      this.reflow()
    },
    startAtEnd() {
      this.setInitialVirtualPage()
    },
    cacheKey() {
      if (this.deferReflow || this.cropMode) return
      this.reflow()
    },
    darkDisplay() {
      if (this.deferReflow || this.cropMode) return
      this.reflow()
    },
    rotation() {
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropWarning = ''
      this.revokeObjectUrl()
      if (this.cropMode || this.deferReflow) {
        this.ensureCropImage(this.controlSkewCorrection)
        return
      }
      this.reflow()
    },
    cachedItems: {
      handler() {
        if (this.deferReflow || this.cropMode) return
        this.reflow()
      },
    },
    annotations: {
      handler(annotations: ReflowAnnotation[]) {
        const incomingIds = new Set(normalizeReflowAnnotations(annotations).map(annotation => annotation.id))
        this.locallyRemovedAnnotationIds = this.locallyRemovedAnnotationIds.filter(id => incomingIds.has(id))
      },
    },
    continuationPages: {
      handler() {
        if (this.deferReflow || this.cropMode || this.preload) return
        this.repaginate(false)
      },
      deep: true,
    },
    textScalePercent() {
      if (this.deferReflow || this.cropMode || this.preload) return
      if (this.reflowItems.length > 0) {
        this.rescaleReflowItems()
        this.repaginate(false)
      }
    },
    deferReflow(defer) {
      if (defer) {
        this.controlsCollapsed = false
        this.loading = false
        this.error = false
        this.errorMessage = ''
        this.reflowItems = []
        this.pages = []
        this.virtualPageIndex = 0
        this.requestId += 1
        this.cancelServerReflowRequest()
        this.ensureCropImage(this.controlSkewCorrection)
        return
      }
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
    controlsBottomOffset() {
      this.$nextTick(() => {
        this.updateViewportMetrics()
        if (this.reflowItems.length > 0) this.repaginate(false)
      })
    },
  },
  mounted() {
    if (this.deferReflow) this.controlsCollapsed = false
    this.updateViewportMetrics()
    window.addEventListener('resize', this.handleResize)
    window.addEventListener('scroll', this.handleResize)
    window.visualViewport?.addEventListener('resize', this.handleResize)
    window.visualViewport?.addEventListener('scroll', this.handleResize)
    if (typeof ResizeObserver !== 'undefined') {
      const target = (this.$el as HTMLElement | undefined)?.closest?.('.reader-shell') || this.$el
      if (target instanceof Element) {
        this.viewportResizeObserver = new ResizeObserver(() => this.handleResize())
        this.viewportResizeObserver.observe(target)
      }
    }
    this.$nextTick(() => {
      this.initializeControlsPosition()
      this.updateViewportMetrics()
      this.repaginate(false)
      if (!this.deferReflow && !this.serverReflow) void this.prewarmReflowWorker()
    })
  },
  destroyed() {
    window.removeEventListener('resize', this.handleResize)
    window.removeEventListener('scroll', this.handleResize)
    window.visualViewport?.removeEventListener('resize', this.handleResize)
    window.visualViewport?.removeEventListener('scroll', this.handleResize)
    this.removeControlsDragListeners()
    if (this.viewportResizeFrame !== undefined) {
      window.cancelAnimationFrame(this.viewportResizeFrame)
      this.viewportResizeFrame = undefined
    }
    if (this.viewportResizeSettleTimer !== undefined) {
      window.clearTimeout(this.viewportResizeSettleTimer)
      this.viewportResizeSettleTimer = undefined
    }
    if (this.viewportResizeObserver) {
      this.viewportResizeObserver.disconnect()
      this.viewportResizeObserver = undefined
    }
    this.requestId += 1
    this.cancelServerReflowRequest()
    this.terminateLocalAnalysisWorker()
    this.clearCropImagePreparationTimer()
    this.revokeObjectUrl()
  },
  methods: {
    handleReflowImageClick(src: string) {
      if (!src) return
      this.$emit('image-preview', src)
    },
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
    setReflowControlsTab(tab: 'layout' | 'display' | 'deskew' | 'annotations') {
      this.reflowControlsTab = tab
      this.$nextTick(this.constrainControlsPosition)
    },
    toggleAnnotationEditMode() {
      this.$emit('annotation-edit-mode-change', !this.annotationEditMode)
    },
    collapseAnnotationList() {
      this.annotationListCollapsed = true
    },
    toggleAnnotationsVisible() {
      const nextVisible = !this.annotationsVisible
      if (nextVisible) {
        this.controlsCollapsed = false
        this.reflowControlsTab = 'annotations'
        this.annotationListCollapsed = false
      } else {
        this.$emit('annotation-select', '')
      }
      this.$emit('annotations-visible-change', nextVisible)
    },
    setAnnotationTool(event: Event) {
      const value = (event.target as HTMLSelectElement).value as ReflowAnnotationType
      this.setAnnotationToolValue(value)
    },
    setAnnotationToolValue(value: ReflowAnnotationTool) {
      if (value === 'line' || value === 'wavy' || value === 'curve' || value === 'text' || value === 'select' || value === 'eraser') this.$emit('annotation-tool-change', value)
    },
    selectAnnotation(id: string) {
      this.$emit('annotation-select', id)
    },
    selectAnnotationPage(annotation: ReflowAnnotation) {
      this.selectAnnotation(annotation.id)
      this.$emit('annotation-page-select', annotation.sourcePageNumber)
    },
    removeSelectedAnnotation() {
      if (this.selectedAnnotationId) this.removeAnnotation(this.selectedAnnotationId)
    },
    annotationStyle(annotation: ReflowAnnotation, displayCoordinates: boolean = false): Record<string, string> {
      const rect = displayCoordinates || typeof this.annotationRenderRect !== 'function'
        ? annotation.sourceRect
        : this.annotationRenderRect(annotation)
      if (annotation.type === 'line' || annotation.type === 'wavy') {
        const start = annotation.startPoint
        const end = annotation.endPoint
        const wrapper = this.$refs.reflowWrapper as HTMLElement | undefined
        const candidates = wrapper
          ? Array.from(wrapper.querySelectorAll<HTMLElement>('.word-block[data-source-page]'))
            .filter(element => Number(element.dataset.sourcePage) === annotation.sourcePageNumber)
          : []
        if (start && end && candidates.length > 0 && !displayCoordinates && typeof this.annotationDisplayPointFromSource === 'function') {
          const dimensions = this.annotationSourceDimensions(annotation.sourcePageNumber, candidates)
          const sourceWidth = dimensions.width
          const sourceHeight = dimensions.height
          const wrapperRect = wrapper!.getBoundingClientRect()
          const displayStart = this.annotationDisplayPointFromSource(start, candidates, wrapperRect, sourceWidth, sourceHeight)
          const displayEnd = this.annotationDisplayPointFromSource(end, candidates, wrapperRect, sourceWidth, sourceHeight)
          const x = Math.min(displayStart.x, displayEnd.x)
          const y = Math.min(displayStart.y, displayEnd.y)
          return {
            left: `${x * 100}%`,
            top: `${y * 100}%`,
            width: `${Math.max(0.001, Math.abs(displayEnd.x - displayStart.x)) * 100}%`,
            height: `${Math.max(0.001, Math.abs(displayEnd.y - displayStart.y)) * 100}%`,
            color: annotation.color || '#f59e0b',
          }
        }
      }
      if (annotation.type === 'text') {
        return {
          left: `${(rect.x + rect.w / 2) * 100}%`,
          top: `${(rect.y + rect.h / 2) * 100}%`,
          transform: 'translate(-50%, -50%)',
          color: annotation.color || '#f59e0b',
        }
      }
      return {
        left: `${rect.x * 100}%`,
        top: `${rect.y * 100}%`,
        width: `${rect.w * 100}%`,
        height: `${rect.h * 100}%`,
        color: annotation.color || '#f59e0b',
      }
    },
    annotationSourceItems(sourcePageNumber: number): Array<{x?: number, y?: number, w?: number, h?: number, sourceWidth?: number, sourceHeight?: number}> {
      const items = Array.isArray(this.paginationItems) ? this.paginationItems : []
      return items.filter(item => item.type === 'word' && Number(item.sourcePageNumber) === sourcePageNumber) as Array<{x?: number, y?: number, w?: number, h?: number, sourceWidth?: number, sourceHeight?: number}>
    },
    annotationSourceDimensions(sourcePageNumber: number, candidates: HTMLElement[]): {width: number, height: number} {
      const items = this.annotationSourceItems(sourcePageNumber)
      const itemWithDimensions = items.find(item => Number(item.sourceWidth) > 0 && Number(item.sourceHeight) > 0) as ({sourceWidth?: number, sourceHeight?: number} | undefined)
      if (itemWithDimensions) {
        return {
          width: Math.max(1, Number(itemWithDimensions.sourceWidth)),
          height: Math.max(1, Number(itemWithDimensions.sourceHeight)),
        }
      }
      const sourceWidth = Math.max(
        1,
        ...items.map(item => Number(item.x || 0) + Number(item.w || 0)),
        ...candidates.map(element => Number(element.dataset.sourceX || 0) + Number(element.dataset.sourceW || 0)),
      )
      const sourceHeight = Math.max(
        1,
        ...items.map(item => Number(item.y || 0) + Number(item.h || 0)),
        ...candidates.map(element => Number(element.dataset.sourceY || 0) + Number(element.dataset.sourceH || 0)),
      )
      return {width: sourceWidth, height: sourceHeight}
    },
    annotationDisplayPointFromSource(point: {x: number, y: number}, candidates: HTMLElement[], wrapperRect: DOMRect, sourceWidth: number, sourceHeight: number): {x: number, y: number} {
      const sourceX = point.x * sourceWidth
      const sourceY = point.y * sourceHeight
      const containing = candidates.find(element => {
        const x = Number(element.dataset.sourceX || 0)
        const y = Number(element.dataset.sourceY || 0)
        const w = Number(element.dataset.sourceW || 0)
        const h = Number(element.dataset.sourceH || 0)
        return sourceX >= x && sourceX <= x + w && sourceY >= y && sourceY <= y + h
      }) || candidates.reduce((nearest, candidate) => {
        const x = Number(candidate.dataset.sourceX || 0)
        const y = Number(candidate.dataset.sourceY || 0)
        const w = Number(candidate.dataset.sourceW || 0)
        const h = Number(candidate.dataset.sourceH || 0)
        const nearestX = Number(nearest.dataset.sourceX || 0)
        const nearestY = Number(nearest.dataset.sourceY || 0)
        const nearestW = Number(nearest.dataset.sourceW || 0)
        const nearestH = Number(nearest.dataset.sourceH || 0)
        const distance = Math.hypot(sourceX - (x + w / 2), sourceY - (y + h / 2))
        const nearestDistance = Math.hypot(sourceX - (nearestX + nearestW / 2), sourceY - (nearestY + nearestH / 2))
        return distance < nearestDistance ? candidate : nearest
      })
      const sourceX0 = Number(containing.dataset.sourceX || 0)
      const sourceY0 = Number(containing.dataset.sourceY || 0)
      const sourceW = Math.max(1, Number(containing.dataset.sourceW || 0))
      const sourceH = Math.max(1, Number(containing.dataset.sourceH || 0))
      const rect = containing.getBoundingClientRect()
      const localX = Math.max(0, Math.min(1, (sourceX - sourceX0) / sourceW))
      const localY = Math.max(0, Math.min(1, (sourceY - sourceY0) / sourceH))
      return {
        x: (rect.left - wrapperRect.left + localX * rect.width) / Math.max(1, wrapperRect.width),
        y: (rect.top - wrapperRect.top + localY * rect.height) / Math.max(1, wrapperRect.height),
      }
    },
    annotationRenderRect(annotation: ReflowAnnotation): ReflowAnnotationRect {
      const fallback = annotation.sourceRect
      const wrapper = this.$refs.reflowWrapper as HTMLElement | undefined
      if (!wrapper) return fallback
      const candidates = Array.from(wrapper.querySelectorAll<HTMLElement>('.word-block[data-source-page]'))
        .filter(element => Number(element.dataset.sourcePage) === annotation.sourcePageNumber)
      if (candidates.length === 0) return fallback
      const dimensions = this.annotationSourceDimensions(annotation.sourcePageNumber, candidates)
      const sourceWidth = dimensions.width
      const sourceHeight = dimensions.height
      const wrapperRect = wrapper.getBoundingClientRect()
      const points = [
        {x: fallback.x, y: fallback.y},
        {x: fallback.x + fallback.w, y: fallback.y},
        {x: fallback.x, y: fallback.y + fallback.h},
        {x: fallback.x + fallback.w, y: fallback.y + fallback.h},
      ].map(point => this.annotationDisplayPointFromSource(point, candidates, wrapperRect, sourceWidth, sourceHeight))
      const left = Math.min(...points.map(point => point.x))
      const top = Math.min(...points.map(point => point.y))
      const right = Math.max(...points.map(point => point.x))
      const bottom = Math.max(...points.map(point => point.y))
      return {
        x: Math.max(0, Math.min(1, left)),
        y: Math.max(0, Math.min(1, top)),
        w: Math.max(0.001, Math.min(1, right - left)),
        h: Math.max(0.001, Math.min(1, bottom - top)),
      }
    },
    annotationDraftStyle(): Record<string, string> {
      return this.annotationDraft ? this.annotationStyle(this.annotationDraft, true) : {}
    },
    curvePoints(points?: Array<{x: number, y: number}>): string {
      return (points || []).map(point => `${point.x},${point.y}`).join(' ')
    },
    annotationDisplayPoints(annotation: ReflowAnnotation): Array<{x: number, y: number}> {
      const points = annotation.points || []
      const wrapper = this.$refs.reflowWrapper as HTMLElement | undefined
      if (!wrapper || points.length === 0) return points
      const candidates = Array.from(wrapper.querySelectorAll<HTMLElement>('.word-block[data-source-page]'))
        .filter(element => Number(element.dataset.sourcePage) === annotation.sourcePageNumber)
      if (candidates.length === 0) return points
      const dimensions = this.annotationSourceDimensions(annotation.sourcePageNumber, candidates)
      const sourceWidth = dimensions.width
      const sourceHeight = dimensions.height
      const wrapperRect = wrapper.getBoundingClientRect()
      return points.map(point => this.annotationDisplayPointFromSource(point, candidates, wrapperRect, sourceWidth, sourceHeight))
    },
    annotationMarkdown(annotation: ReflowAnnotation): string {
      return marked.parse(annotation.text || '')
    },
    previewAnnotationText(annotation: ReflowAnnotation) {
      this.annotationEditorAnnotation = annotation
      this.annotationEditorText = annotation.text || ''
      this.annotationEditorVisible = true
    },
    handleAnnotationMarkClick(annotation: ReflowAnnotation) {
      if (this.annotationEditMode && this.annotationTool === 'eraser') {
        this.removeAnnotation(annotation.id)
        return
      }
      this.selectAnnotation(annotation.id)
      if (annotation.type !== 'text') return
      if (!this.annotationEditMode || this.annotationTool === 'select') {
        this.previewAnnotationText(annotation)
        return
      }
      if (annotation.type === 'text') {
        this.annotationEditorAnnotation = annotation
        this.annotationEditorText = annotation.text || ''
        this.annotationEditorVisible = true
      } else {
        this.removeAnnotation(annotation.id)
      }
    },
    cancelAnnotationEditor() {
      this.annotationEditorVisible = false
      this.annotationEditorAnnotation = undefined
      this.annotationEditorText = ''
    },
    saveAnnotationEditor() {
      const annotation = this.annotationEditorAnnotation
      if (!annotation) return
      const now = new Date().toISOString()
      this.$emit('annotation-add', {...annotation, text: this.annotationEditorText, updatedAt: now})
      this.cancelAnnotationEditor()
    },
    annotationPoint(event: PointerEvent, target: HTMLElement): {x: number, y: number} {
      const rect = target.getBoundingClientRect()
      return {
        x: Math.max(0, Math.min(1, (event.clientX - rect.left) / Math.max(1, rect.width))),
        y: Math.max(0, Math.min(1, (event.clientY - rect.top) / Math.max(1, rect.height))),
      }
    },
    annotationSourcePageNumber(event: PointerEvent): number {
      const eventTarget = event.target as Element | null
      const word = eventTarget?.closest?.('.word-block[data-source-page]') as HTMLElement | null
      const directPage = Number(word?.dataset.sourcePage)
      if (Number.isFinite(directPage) && directPage > 0) return Math.round(directPage)
      const wrapper = this.$refs.reflowWrapper as HTMLElement | undefined
      const candidates = wrapper ? Array.from(wrapper.querySelectorAll<HTMLElement>('.word-block[data-source-page]')) : []
      const hit = candidates.find(candidate => {
        const rect = candidate.getBoundingClientRect()
        return event.clientX >= rect.left && event.clientX <= rect.right && event.clientY >= rect.top && event.clientY <= rect.bottom
      })
      const hitPage = Number(hit?.dataset.sourcePage)
      return Number.isFinite(hitPage) && hitPage > 0 ? Math.round(hitPage) : this.activeVisibleSourcePageNumber
    },
    annotationSourcePoint(event: PointerEvent, target: HTMLElement, sourcePageNumber: number): {x: number, y: number} {
      const wrapper = this.$refs.reflowWrapper as HTMLElement | undefined
      if (!wrapper) return this.annotationPoint(event, target)
      const candidates = Array.from(wrapper.querySelectorAll<HTMLElement>('.word-block[data-source-page]'))
        .filter(element => Number(element.dataset.sourcePage) === sourcePageNumber)
      if (candidates.length === 0) return this.annotationPoint(event, target)
      const dimensions = this.annotationSourceDimensions(sourcePageNumber, candidates)
      const sourceWidth = dimensions.width
      const sourceHeight = dimensions.height
      const containing = candidates.find(candidate => {
        const rect = candidate.getBoundingClientRect()
        return event.clientX >= rect.left && event.clientX <= rect.right && event.clientY >= rect.top && event.clientY <= rect.bottom
      })
      const element = containing || candidates.reduce((nearest, candidate) => {
        const rect = candidate.getBoundingClientRect()
        const nearestRect = nearest.getBoundingClientRect()
        const distance = Math.hypot(event.clientX - (rect.left + rect.width / 2), event.clientY - (rect.top + rect.height / 2))
        const nearestDistance = Math.hypot(event.clientX - (nearestRect.left + nearestRect.width / 2), event.clientY - (nearestRect.top + nearestRect.height / 2))
        return distance < nearestDistance ? candidate : nearest
      })
      const rect = element.getBoundingClientRect()
      const localX = Math.max(0, Math.min(1, (event.clientX - rect.left) / Math.max(1, rect.width)))
      const localY = Math.max(0, Math.min(1, (event.clientY - rect.top) / Math.max(1, rect.height)))
      const sourceX = Number(element.dataset.sourceX || 0) + localX * Number(element.dataset.sourceW || 0)
      const sourceY = Number(element.dataset.sourceY || 0) + localY * Number(element.dataset.sourceH || 0)
      return {
        x: Math.max(0, Math.min(1, sourceX / sourceWidth)),
        y: Math.max(0, Math.min(1, sourceY / sourceHeight)),
      }
    },
    startAnnotationGesture(event: PointerEvent) {
      if (!this.annotationsVisible || !this.annotationEditMode || !this.annotationTool || this.annotationEditorVisible || this.annotationTool === 'select' || this.annotationTool === 'eraser') return
      const target = event.currentTarget as HTMLElement
      const displayPoint = this.annotationPoint(event, target)
      const sourcePageNumber = typeof this.annotationSourcePageNumber === 'function'
        ? this.annotationSourcePageNumber(event)
        : this.activeVisibleSourcePageNumber
      const point = typeof this.annotationSourcePoint === 'function'
        ? this.annotationSourcePoint(event, target, sourcePageNumber)
        : displayPoint
      const rect = target.getBoundingClientRect()
      this.annotationGesture = {pointerId: event.pointerId, startX: point.x, startY: point.y, displayStartX: displayPoint.x, displayStartY: displayPoint.y, rect, sourcePageNumber, points: [point]}
      target.setPointerCapture?.(event.pointerId)
      this.controlsCollapsed = true
      if (this.annotationTool === 'curve') {
        this.annotationCurveSourcePoints = [point]
        const canvas = this.$refs.annotationCurveCanvas as HTMLCanvasElement | undefined
        if (canvas) {
          const scale = window.devicePixelRatio || 1
          canvas.width = Math.max(1, Math.round(rect.width * scale))
          canvas.height = Math.max(1, Math.round(rect.height * scale))
          canvas.style.width = `${rect.width}px`
          canvas.style.height = `${rect.height}px`
          const context = canvas.getContext('2d')
          if (context) {
            context.scale(scale, scale)
            context.strokeStyle = '#f59e0b'
            context.lineWidth = 3
            context.lineCap = 'round'
            context.lineJoin = 'round'
            context.beginPath()
            context.moveTo(displayPoint.x * rect.width, displayPoint.y * rect.height)
            this.annotationCurveCanvas = canvas
            this.annotationCanvasContext = context
          }
        }
      } else {
        this.annotationDraft = {
          id: `draft-${Date.now()}`,
          type: this.annotationTool,
          sourcePageNumber,
          sourceRect: normalizeReflowAnnotationRect({x: displayPoint.x, y: displayPoint.y, w: 0.001, h: 0.001}),
          createdAt: new Date().toISOString(),
          updatedAt: new Date().toISOString(),
        }
      }
      event.preventDefault()
      event.stopPropagation()
    },
    moveAnnotationGesture(event: PointerEvent) {
      const gesture = this.annotationGesture
      if (!gesture || event.pointerId !== gesture.pointerId || (this.annotationTool !== 'curve' && !this.annotationDraft)) return
      const target = event.currentTarget as HTMLElement
      const displayPoint = this.annotationPoint(event, target)
      const point = this.annotationTool === 'curve'
        ? displayPoint
        : (typeof this.annotationSourcePoint === 'function' ? this.annotationSourcePoint(event, target, gesture.sourcePageNumber) : displayPoint)
      if (this.annotationTool === 'curve') {
        const previous = gesture.points[gesture.points.length - 1]
        if (Math.abs(point.x - previous.x) + Math.abs(point.y - previous.y) >= 0.0015) {
          gesture.points.push(point)
          this.annotationCurveSourcePoints.push(point)
        }
        this.annotationCanvasContext?.lineTo(displayPoint.x * gesture.rect.width, displayPoint.y * gesture.rect.height)
        this.annotationCanvasContext?.stroke()
      } else {
        const x = Math.min(gesture.displayStartX, displayPoint.x)
        const y = Math.min(gesture.displayStartY, displayPoint.y)
        this.annotationDraft = {...this.annotationDraft!, sourceRect: normalizeReflowAnnotationRect({x, y, w: Math.abs(displayPoint.x - gesture.displayStartX), h: Math.abs(displayPoint.y - gesture.displayStartY)})}
      }
      event.preventDefault()
      event.stopPropagation()
    },
    commitCurveAnnotation(points: Array<{x: number, y: number}>, sourcePageNumber: number) {
      const minX = Math.min(...points.map(point => point.x))
      const minY = Math.min(...points.map(point => point.y))
      const maxX = Math.max(...points.map(point => point.x))
      const maxY = Math.max(...points.map(point => point.y))
      const annotation = {
        id: `annotation-${Date.now()}-${Math.random().toString(36).slice(2)}`,
        type: 'curve',
        sourcePageNumber,
        sourceRect: normalizeReflowAnnotationRect({x: minX, y: minY, w: maxX - minX, h: maxY - minY}),
        points: points.map(point => ({x: Number(point.x), y: Number(point.y)})),
        createdAt: new Date().toISOString(),
        updatedAt: new Date().toISOString(),
        color: '#f59e0b',
      } as ReflowAnnotation
      this.$emit('annotation-add', annotation)
      this.$emit('annotation-select', annotation.id)
    },
    finishAnnotationGesture(event: PointerEvent) {
      const gesture = this.annotationGesture
      if (!gesture || event.pointerId !== gesture.pointerId || (this.annotationTool !== 'curve' && !this.annotationDraft)) return
      if (this.annotationTool === 'curve') {
        const points = gesture.points
        this.annotationGesture = undefined
        this.annotationCanvasContext = undefined
        this.annotationCurveCanvas = undefined
        const sourcePoints = this.annotationCurveSourcePoints.length >= 2 ? this.annotationCurveSourcePoints : points
        this.annotationCurveSourcePoints = []
        if (sourcePoints.length >= 2) this.commitCurveAnnotation(sourcePoints, gesture.sourcePageNumber)
        event.preventDefault()
        event.stopPropagation()
        return
      }
      const draft = this.annotationDraft
      const target = event.currentTarget as HTMLElement
      const displayPoint = this.annotationPoint(event, target)
      const sourcePoint = typeof this.annotationSourcePoint === 'function'
        ? this.annotationSourcePoint(event, target, gesture.sourcePageNumber)
        : displayPoint
      const sourceRect = normalizeReflowAnnotationRect({
        x: Math.min(gesture.startX, sourcePoint.x),
        y: Math.min(gesture.startY, sourcePoint.y),
        w: Math.abs(sourcePoint.x - gesture.startX),
        h: Math.abs(sourcePoint.y - gesture.startY),
      })
      const sourceDraft = {
        ...draft,
        sourceRect,
        ...((draft.type === 'line' || draft.type === 'wavy') ? {
          startPoint: normalizeReflowAnnotationPoint({x: gesture.startX, y: gesture.startY}),
          endPoint: normalizeReflowAnnotationPoint(sourcePoint),
        } : {}),
      }
      this.annotationGesture = undefined
      this.annotationDraft = undefined
      const width = sourceDraft.sourceRect.w
      const height = sourceDraft.sourceRect.h
      if (width < 0.01 && height < 0.01) return
      if (sourceDraft.type === 'text') {
        this.annotationEditorAnnotation = sourceDraft
        this.annotationEditorText = ''
        this.annotationEditorVisible = true
      } else {
        this.$emit('annotation-add', {...sourceDraft, id: `annotation-${Date.now()}-${Math.random().toString(36).slice(2)}`})
      }
      event.preventDefault()
      event.stopPropagation()
    },
    cancelAnnotationGesture(event: PointerEvent) {
      if (this.annotationGesture?.pointerId !== event.pointerId) return
      this.annotationGesture = undefined
      this.annotationDraft = undefined
    },
    saveAnnotationEditorText(text: string) {
      this.annotationEditorText = text
      this.saveAnnotationEditor()
    },
    handleAnnotationWordClick(event: MouseEvent, item: ReflowItem & {x?: number, y?: number, w?: number, h?: number}) {
      if (this.annotationsVisible) event.stopPropagation()
    },
    handleAnnotationLayerClick(event: MouseEvent) {
      if (!this.annotationsVisible || !this.annotationEditMode || !this.annotationTool) return
      const target = event.currentTarget as HTMLElement
      const rect = target.getBoundingClientRect()
      const x = Math.max(0, Math.min(0.999, (event.clientX - rect.left) / Math.max(1, rect.width)))
      const y = Math.max(0, Math.min(0.999, (event.clientY - rect.top) / Math.max(1, rect.height)))
      this.createReflowAnnotation(normalizeReflowAnnotationRect({x, y, w: 0.04, h: 0.04}), this.activeVisibleSourcePageNumber)
    },
    createReflowAnnotation(sourceRect: ReflowAnnotation['sourceRect'], sourcePageNumber: number) {
      let text = ''
      if (this.annotationTool === 'text') {
        text = window.prompt('输入批注内容', '') || ''
        if (!text.trim()) return
      }
      const now = new Date().toISOString()
      this.$emit('annotation-add', {
        id: `annotation-${Date.now()}-${Math.random().toString(36).slice(2)}`,
        type: this.annotationTool,
        sourcePageNumber,
        sourceRect,
        text: text || undefined,
        color: '#f59e0b',
        createdAt: now,
        updatedAt: now,
      } as ReflowAnnotation)
    },
    removeAnnotation(id: string) {
      if (!this.locallyRemovedAnnotationIds.includes(id)) this.locallyRemovedAnnotationIds.push(id)
      if (this.selectedAnnotationId === id) this.$emit('annotation-select', '')
      this.$emit('annotation-remove', id)
    },
    handleReflowTouch(event: TouchEvent) {
      if (!this.annotationsVisible || !this.annotationEditMode) return
      if (event.type === 'touchmove') event.preventDefault()
      event.stopPropagation()
    },
    handleReflowWrapperClick(event: MouseEvent) {
      if (this.annotationsVisible && this.annotationEditMode) return
      this.collapseControls()
    },
    collapseControls(): boolean {
      if (this.controlsCollapsed || this.cropMode) return false
      this.updateControlsSide()
      this.controlsCollapsed = true
      return true
    },
    startControlsDrag(event: PointerEvent) {
      if (this.controlsDragging) return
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
      const position = this.clampControlsPosition(
        this.controlsDragOrigin.x + deltaX,
        this.controlsDragOrigin.y + deltaY,
      )
      this.controlsPosition = position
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
      const controls = this.$refs.reflowControls as HTMLElement | undefined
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
      const controls = this.$refs.reflowControls as HTMLElement | undefined
      const center = this.controlsPosition.x + (controls?.offsetWidth || 0) / 2
      this.controlsSide = center < viewport.width / 2 ? 'left' : 'right'
    },
    snapControlsToSide() {
      const viewport = this.controlsViewportSize()
      const controls = this.$refs.reflowControls as HTMLElement | undefined
      const width = controls?.offsetWidth || 22
      const position = this.clampControlsPosition(
        this.controlsSide === 'left' ? 0 : viewport.width - width,
        this.controlsPositionInitialized ? this.controlsPosition.y : Math.round(viewport.height * 0.35),
      )
      this.controlsPosition = position
    },
    positionExpandedControls() {
      const viewport = this.controlsViewportSize()
      const controls = this.$refs.reflowControls as HTMLElement | undefined
      const width = controls?.offsetWidth || Math.min(300, Math.max(22, viewport.width - 24))
      const sideInset = viewport.width > width + 16 ? 8 : 0
      const x = this.controlsSide === 'left' ? sideInset : viewport.width - width - sideInset
      this.controlsPosition = this.clampControlsPosition(x, this.controlsPosition.y || Math.round(viewport.height * 0.2))
    },
    syncPendingOptionsFromProps(force: boolean = false) {
      const snapshot = this.optionsSnapshotFromProps()
      const previous = this.optionsSnapshot
      if (force || !previous || snapshot.columnCount !== previous.columnCount) this.pendingColumnCount = snapshot.columnCount
      if (force || !previous || snapshot.skewCorrection !== previous.skewCorrection) this.pendingSkewCorrection = snapshot.skewCorrection
      if (force || !previous || snapshot.autoSkewCorrection !== previous.autoSkewCorrection) this.pendingAutoSkewCorrection = snapshot.autoSkewCorrection
      if (force || !previous || snapshot.deskewUseCropRegion !== previous.deskewUseCropRegion) this.pendingDeskewUseCropRegion = snapshot.deskewUseCropRegion
      if (force || !previous || snapshot.verticalText !== previous.verticalText) this.pendingVerticalText = snapshot.verticalText
      if (force || !previous || snapshot.verticalDirection !== previous.verticalDirection) this.pendingVerticalDirection = snapshot.verticalDirection
      if (force || !previous || snapshot.strokeStrength !== previous.strokeStrength) this.pendingStrokeStrength = snapshot.strokeStrength
      if (force || !previous || snapshot.contrastEnhancement !== previous.contrastEnhancement) this.pendingContrastEnhancement = snapshot.contrastEnhancement
      if (force || !previous || snapshot.formulaProtection !== previous.formulaProtection) this.pendingFormulaProtection = snapshot.formulaProtection === true
      if (force || !previous || snapshot.matchBackground !== previous.matchBackground) this.pendingMatchBackground = snapshot.matchBackground
      if (force || !previous || snapshot.matchBackgroundMode !== previous.matchBackgroundMode) this.pendingMatchBackgroundMode = snapshot.matchBackgroundMode
      if (force || !previous || snapshot.optimizeBackground !== previous.optimizeBackground || snapshot.removeBackground !== previous.removeBackground) {
        this.pendingOptimizeBackground = snapshot.optimizeBackground
        this.pendingRemoveBackground = snapshot.removeBackground
      }
      if (force || !previous || snapshot.removeWatermark !== previous.removeWatermark) this.pendingRemoveWatermark = snapshot.removeWatermark
      if (force || !previous || snapshot.imageQuality !== previous.imageQuality) this.pendingImageQuality = snapshot.imageQuality
      if (force || !previous || snapshot.blockSpacing !== previous.blockSpacing) this.pendingBlockSpacing = snapshot.blockSpacing
      if (force || !previous || snapshot.displayColumns !== previous.displayColumns) this.pendingDisplayColumns = snapshot.displayColumns || 'auto'
      if (force || !previous || snapshot.cropRoisKey !== previous.cropRoisKey) this.syncCropRoisFromOptions()
      if (force || !previous || snapshot.manualImageRoisKey !== previous.manualImageRoisKey) this.syncManualImageRoisFromOptions()
      if (force || !previous || snapshot.deskewAnalysisRoisKey !== previous.deskewAnalysisRoisKey) this.syncDeskewAnalysisRoisFromOptions()
      this.optionsSnapshot = snapshot
    },
    optionsSnapshotFromProps(): ReflowOptionsSnapshot {
      return {
        textScale: this.clampNumber(this.options.textScale, 10, 140, WORD_SCALE * 100),
        columnCount: Math.round(this.clampNumber(this.options.columnCount, 1, 4, 1)),
        skewCorrection: this.normalizedSkewCorrection(this.options.skewCorrection),
        autoSkewCorrection: this.options.autoSkewCorrection === true,
        deskewUseCropRegion: this.options.deskewUseCropRegion === true,
        verticalText: this.options.verticalText === true,
        verticalDirection: this.options.verticalDirection === 'ltr' ? 'ltr' : 'rtl',
        strokeStrength: this.roundStrokeStrength(this.options.strokeStrength),
        contrastEnhancement: this.options.contrastEnhancement !== false,
        matchBackground: this.options.matchBackground === true,
        matchBackgroundMode: this.options.matchBackgroundMode === 'original'
          ? 'original'
          : this.options.matchBackgroundMode === 'monochrome' ? 'monochrome' : 'grayscale',
        optimizeBackground: this.options.optimizeBackground === 'clean' || this.options.optimizeBackground === 'normalize'
          ? this.options.optimizeBackground
          : this.options.removeBackground === 'clean' || this.options.removeBackground === 'normalize'
            ? this.options.removeBackground
            : 'none',
        removeBackground: this.options.optimizeBackground === 'clean' || this.options.optimizeBackground === 'normalize'
          ? this.options.optimizeBackground
          : this.options.removeBackground === 'clean' || this.options.removeBackground === 'normalize'
            ? this.options.removeBackground
            : 'none',
        removeWatermark: this.options.removeWatermark === 'light' || this.options.removeWatermark === 'color'
          ? this.options.removeWatermark
          : 'none',
        imageQuality: this.normalizedImageQuality(this.options.imageQuality),
        algorithmMode: this.reflowAlgorithmMode(),
        blockSpacing: this.clampNumber(this.options.blockSpacing, 0, 24, 6),
        displayColumns: this.options?.displayColumns === '1' || this.options?.displayColumns === '2' ? this.options.displayColumns : 'auto',
        cropRoisKey: JSON.stringify(this.options.cropRoisByParity || {}),
        manualImageRoisKey: JSON.stringify(this.options.manualImageRoisByPage || {}),
        deskewAnalysisRoisKey: JSON.stringify(this.options.deskewAnalysisRoisByParity || {}),
        deskewUseCropRegion: this.options?.deskewUseCropRegion === true,
        formulaProtection: this.options?.formulaProtection === true,
      }
    },
    async reflow() {
      if (this.reflowRunning) {
        this.reflowPending = true
        this.requestId += 1
        this.cancelServerReflowRequest()
        return
      }

      this.reflowRunning = true
      try {
        do {
          this.reflowPending = false
          await this.runReflow()
        } while (this.reflowPending)
      } catch (e) {
        this.error = true
        this.errorMessage = e instanceof Error ? e.message : String(e)
      } finally {
        this.reflowRunning = false
        // A superseded run leaves `loading` true on purpose (a newer run owns the
        // indicator). Once the queue drained nobody owns it any more, so clear it
        // here: otherwise the reader stays on "Reflowing..." until the page changes.
        if (!this.reflowPending && this.loading) {
          this.loading = false
        }
        // A superseded run can also drop the result on the floor; retry a couple of
        // times so the first render of a page never stays empty until a page turn.
        if (!this.reflowPending && !this.error && !this.preload && !this.deferReflow
          && this.reflowItems.length === 0 && this.reflowRetryBudget > 0) {
          this.reflowRetryBudget -= 1
          this.$nextTick(() => {
            if (!this.reflowRunning && !this.error && this.reflowItems.length === 0) this.reflow()
          })
        }
      }
    },
    async runReflow() {
      const requestId = this.requestId + 1
      this.requestId = requestId
      this.reflowTraceId = `reflow-${Date.now().toString(36)}-${requestId}`
      const reflowStartedAt = typeof performance !== 'undefined' ? performance.now() : Date.now()
      this.error = false
      this.errorMessage = ''
      const detectionKey = this.reflowDetectionKey()
      const forceReflow = this.forceReflowOnce
      this.forceReflowOnce = false

      if (!forceReflow && Array.isArray(this.cachedItems)) {
        const sourceWidth = this.cachedWorkWidth || 0
        const sourceHeight = this.cachedWorkHeight || 0
        this.reflowItems = this.cachedItems.map(item => item.type === 'word' && sourceWidth > 0 && sourceHeight > 0 && !(item as any).sourceWidth
          ? {...item, sourceWidth, sourceHeight}
          : item)
        this.pageBackground = this.cachedPageBackground || '#fff'
        this.transferStats = this.cachedTransferStats
        this.localPageTextureBlob = this.cachedPageTextureBlob
        this.localPageTextureUrl = this.cachedPageTextureBlob && typeof URL !== 'undefined'
          ? URL.createObjectURL(this.cachedPageTextureBlob)
          : this.cachedPageTextureUrl || ''
        if (this.localPageTextureUrl) {
          this.localPageTextureUrls[this.page.number] = this.localPageTextureUrl
          this.localPageTextureBlobs[this.page.number] = this.cachedPageTextureBlob
          this.localPageTextureDimensions[this.page.number] = {
            width: this.cachedWorkWidth || 0,
            height: this.cachedWorkHeight || 0,
          }
        }
        this.localTextureWidth = this.cachedWorkWidth || 0
        this.localTextureHeight = this.cachedWorkHeight || 0
        this.repaginate()
        this.lastDetectionKey = detectionKey
        this.loading = false
        if (!this.serverReflow && !this.preload && this.page?.url) void this.prewarmSourceImage(this.page.url, this.page.number)
        return
      }

      if (!forceReflow && this.lastDetectionKey === detectionKey && this.reflowItems.length > 0) {
        this.rescaleReflowItems()
        this.repaginate()
        this.emitReflowed()
        this.loading = false
        return
      }

      if (!forceReflow && !this.serverReflow && !this.preload && !this.deferReflow) {
        const entry = await getReflowResult<ReflowItem>(this.localReflowResultCacheKey())
        if (requestId !== this.requestId) return
        if (entry && Array.isArray(entry.items) && entry.items.length > 0) {
          this.$debug?.('[reflow-local-cache]', `trace:${this.reflowTraceId}`, `page:${this.page.number}`, {
            cacheReadMs: Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - reflowStartedAt),
            items: entry.items.length,
          })
          const sourceWidth = entry.workWidth || 0
          const sourceHeight = entry.workHeight || 0
          this.reflowItems = entry.items.map(item => item.type === 'word' && sourceWidth > 0 && sourceHeight > 0 && !(item as any).sourceWidth
            ? {...item, sourceWidth, sourceHeight}
            : item)
          this.pageBackground = entry.pageBackground || '#fff'
          this.revokeLocalPageTextureUrl()
          this.localPageTextureBlob = entry.pageTextureBlob
          this.localPageTextureUrl = entry.pageTextureBlob && typeof URL !== 'undefined'
            ? URL.createObjectURL(entry.pageTextureBlob)
            : entry.pageTextureUrl || ''
          if (this.localPageTextureUrl) {
            this.localPageTextureUrls[this.page.number] = this.localPageTextureUrl
            if (entry.pageTextureBlob) this.localPageTextureBlobs[this.page.number] = entry.pageTextureBlob
            this.localPageTextureDimensions[this.page.number] = {
              width: entry.workWidth || 0,
              height: entry.workHeight || 0,
            }
          }
          this.localTextureWidth = entry.workWidth || 0
          this.localTextureHeight = entry.workHeight || 0
          this.transferStats = entry.transferStats as ReflowTransferStats | undefined
          this.repaginate()
          this.lastDetectionKey = detectionKey
          this.loading = false
          this.emitReflowed()
          void this.prewarmSourceImage(this.page.url, this.page.number)
          return
        }
      }

      this.loading = true
      this.reflowItems = []
      this.transferStats = undefined

      try {
        if (this.serverReflow) {
          await this.runServerReflow(requestId, detectionKey, forceReflow)
          return
        }

        const imageLoadStartedAt = typeof performance !== 'undefined' ? performance.now() : Date.now()
        const image = await this.loadPageImage(this.page.url, requestId)
        const imageLoadMs = Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - imageLoadStartedAt)
        if (requestId !== this.requestId) return
        await this.yieldLocalReflowFrame(requestId)
        if (requestId !== this.requestId) return
        const canvasPrepareStartedAt = typeof performance !== 'undefined' ? performance.now() : Date.now()
        this.imageSize = {w: image.naturalWidth, h: image.naturalHeight}
        const rotation = this.normalizedRotation(this.rotation)
        const canvas = rotation !== 0
          ? this.rotatedImageCanvas(image, rotation)
          : (() => {
              const c = document.createElement('canvas')
              c.width = image.naturalWidth
              c.height = image.naturalHeight
              const ctx = this.canvasContext(c, true)
              ctx?.drawImage(image, 0, 0)
              return c
            })()
        const canvasPrepareMs = Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - canvasPrepareStartedAt)
        const cropRois = this.reflowCropRois()

        if (this.supportsLocalAnalysisWorker()) {
          const reflowCanvas = this.localReflowCanvas(canvas)
          const context = this.canvasContext(reflowCanvas, true)
          if (!context) throw new Error('Canvas is unavailable')
          const imageData = context.getImageData(0, 0, reflowCanvas.width, reflowCanvas.height)
          const reflowScale = reflowCanvas.width / Math.max(1, canvas.width)
          const analysisCropRois = cropRois
            .filter((r): r is Roi => !!r)
            .map(roi => this.scaleRoi(roi, reflowScale, imageData.width, imageData.height))
          const analysisManualRegions = this.currentManualImageRois()
            .map(region => this.scaleRoi(region, reflowScale, imageData.width, imageData.height))
          const workerOptions: LocalReflowOptions = {
            targetWidth: this.targetWidth,
            autoCropBorder: this.controlAutoCropBorder,
            textScale: this.textScalePercent,
            columnCount: this.controlColumnCount,
            skewCorrection: this.controlSkewCorrection,
            autoSkewCorrection: this.controlAutoSkewCorrection,
            threshold: this.clampNumber(this.options.threshold, 50, 230, THRESHOLD),
            columnGap: this.reflowColumnGap,
            wordGap: this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP),
            strokeStrength: this.controlStrokeStrength,
            contrastEnhancement: this.controlContrastEnhancement,
            matchBackground: this.controlMatchBackground,
            matchBackgroundMode: this.controlMatchBackgroundMode,
            optimizeBackground: this.controlOptimizeBackground,
            removeBackground: this.controlRemoveBackground,
            removeWatermark: this.controlRemoveWatermark,
            imageQuality: this.controlImageQuality,
            blockSpacing: this.controlBlockSpacing,
            verticalText: this.controlVerticalText,
            verticalDirection: this.controlVerticalDirection,
            marginTop: this.clampPercent(this.options.marginTop),
            marginRight: this.clampPercent(this.options.marginRight),
            marginBottom: this.clampPercent(this.options.marginBottom),
            marginLeft: this.clampPercent(this.options.marginLeft),
            darkDisplay: this.darkDisplay,
            rotation: 0,
            formulaProtection: this.options?.formulaProtection === true,
            deskewAnalysisRoi: this.currentDeskewAnalysisRoi()
              ? this.scaleRoi(this.currentDeskewAnalysisRoi() as Roi, reflowScale, imageData.width, imageData.height)
              : undefined,
            renderMode: 'sprite',
          }
          const workerStartedAt = typeof performance !== 'undefined' ? performance.now() : Date.now()
          const workerResult = await this.runLocalWorkerReflow(
            imageData,
            workerOptions,
            analysisCropRois,
            analysisManualRegions,
            requestId,
          )
          if (requestId !== this.requestId) return
          if (workerResult && workerResult.items && workerResult.items.length > 0) {
            this.pageBackground = workerResult.pageBackground || this.pageBackground
            this.detectedAutoSkewCorrection = workerResult.detectedAutoSkew || 0
            this.transferStats = this.localTransferStats()
            this.revokeLocalPageTextureUrl()
            this.localPageTextureBlob = workerResult.pageTextureBlob
            this.localPageTextureUrl = workerResult.pageTextureBlob && typeof URL !== 'undefined'
              ? URL.createObjectURL(workerResult.pageTextureBlob)
              : workerResult.pageTextureUrl || ''
            if (this.localPageTextureUrl) {
              this.localPageTextureUrls[this.page.number] = this.localPageTextureUrl
              if (workerResult.pageTextureBlob) this.localPageTextureBlobs[this.page.number] = workerResult.pageTextureBlob
              this.localPageTextureDimensions[this.page.number] = {
                width: workerResult.workWidth || imageData.width,
                height: workerResult.workHeight || imageData.height,
              }
            }
            this.localTextureWidth = workerResult.workWidth || imageData.width
            this.localTextureHeight = workerResult.workHeight || imageData.height
            const sourceWidth = workerResult.workWidth || imageData.width
            const sourceHeight = workerResult.workHeight || imageData.height
            this.reflowItems = (workerResult.items as ReflowItem[]).map(item => item.type === 'word'
              ? {...item, sourceWidth, sourceHeight}
              : item)
            const repaginateStartedAt = typeof performance !== 'undefined' ? performance.now() : Date.now()
            if (!this.preload) {
              void this.persistLocalReflowResult()
              this.repaginate()
            }
            this.$debug?.('[reflow-local]', `trace:${this.reflowTraceId}`, `page:${this.page.number}`, {
              imageLoadMs,
              canvasPrepareMs,
              workerWaitMs: Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - workerStartedAt),
              workerAlgorithmMs: Math.round(workerResult.processingTimeMs || 0),
              workerEncodingMs: Math.round((workerResult as any).encodingTimeMs || 0),
              workerTotalMs: Math.round((workerResult as any).workerTotalTimeMs || 0),
              encodedSliceCount: (workerResult as any).encodedSliceCount || 0,
              encodedSourceBytes: (workerResult as any).encodedSourceBytes || 0,
              encodedBlobBytes: (workerResult as any).encodedBlobBytes || 0,
              encodedDataUrlChars: (workerResult as any).encodedDataUrlChars || 0,
              algorithmStages: workerResult.timings,
              repaginateMs: Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - repaginateStartedAt),
              totalMs: Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - reflowStartedAt),
              items: this.reflowItems.length,
            })
            this.lastDetectionKey = detectionKey
            this.emitReflowed()
            return
          }
        }

        // hidden prefetch pages only ever run in the worker: falling back to the
        // main thread here would compete with the page the reader is looking at
        if (this.preload) {
          this.loading = false
          return
        }

        const context = this.canvasContext(canvas, true)
        if (!context) throw new Error('Canvas is unavailable')
        this.pageBackground = this.detectPageBackground(context, canvas.width, canvas.height)
        this.preprocessSourceCanvas(context, canvas.width, canvas.height)
        const autoSkewCorrection = this.controlAutoSkewCorrection
          ? this.detectCanvasAutoSkew(context, canvas.width, canvas.height, this.currentDeskewAnalysisRoi())
          : 0
        this.detectedAutoSkewCorrection = autoSkewCorrection
        this.enhanceSourceCanvas(context, canvas.width, canvas.height)
        await this.yieldLocalReflowFrame(requestId)
        if (requestId !== this.requestId) return
        const skewCorrection = this.effectiveSkewCorrection(autoSkewCorrection, this.controlSkewCorrection)
        const deskewedCanvas = skewCorrection === 0 ? canvas : this.skewCorrectedCanvas(canvas, skewCorrection)

        const regionItems = [] as ReflowItem[][]
        for (const roi of cropRois) {
          const regionSource = this.reflowRegionSource(deskewedCanvas, roi)
          const sourceCanvas = regionSource.canvas
          const detectionSource = this.detectionCanvasSource(sourceCanvas)
          const detectionContext = this.canvasContext(detectionSource.canvas, true)
          if (!detectionContext) throw new Error('Canvas is unavailable')
          const imageData = detectionContext.getImageData(0, 0, detectionSource.canvas.width, detectionSource.canvas.height)
          const manualImageRegions = this.manualImageRoisForSource(sourceCanvas, regionSource.sourceOffset)
          const detectionManualImageRegions = manualImageRegions.map(region =>
            this.scaleRoi(region, detectionSource.scale, detectionSource.canvas.width, detectionSource.canvas.height),
          )
          const detectionRoi = regionSource.detectionRoi
            ? this.scaleRoi(regionSource.detectionRoi, detectionSource.scale, detectionSource.canvas.width, detectionSource.canvas.height)
            : undefined
          const workerRoi = await this.detectLocalAnalysisRoi(imageData, requestId)
          if (requestId !== this.requestId) return
          const effectiveDetectionRoi = detectionRoi || workerRoi
          await this.yieldLocalReflowFrame(requestId)
          if (requestId !== this.requestId) return
          const detectedContent = this.detectWordLines(
            imageData,
            detectionSource.canvas.width,
            detectionSource.canvas.height,
            effectiveDetectionRoi,
            detectionManualImageRegions,
          )
          await this.yieldLocalReflowFrame(requestId)
          if (requestId !== this.requestId) return
          const detectedLines = this.scaleWordLines(detectedContent.lines, detectionSource.scale, sourceCanvas.width, sourceCanvas.height)
          const detectedImageRegions = this.scaleImageRegions(detectedContent.imageRegions, detectionSource.scale, sourceCanvas.width, sourceCanvas.height)
          const lines = this.mergeManualImageHorizontalLineFragments(
            this.excludeManualImageWordBlocks(detectedLines, manualImageRegions),
            manualImageRegions,
          )
          const imageRegions = this.applyManualImageRegions(detectedImageRegions, manualImageRegions)
          regionItems.push(await this.renderReflowItems(
            sourceCanvas,
            lines,
            imageRegions,
            manualImageRegions,
            requestId,
            effectiveDetectionRoi,
          ))
          await this.yieldLocalReflowFrame(requestId)
          if (requestId !== this.requestId) return
        }
        if (requestId !== this.requestId) return
        this.transferStats = this.localTransferStats()
        const sourceWidth = this.localTextureWidth || canvas.width
        const sourceHeight = this.localTextureHeight || canvas.height
        this.reflowItems = this.joinRegionReflowItems(regionItems).map(item => item.type === 'word' && !(item as any).sourceWidth
          ? {...item, sourceWidth, sourceHeight}
          : item)
        if (!this.preload && this.reflowItems.length > 0) void this.persistLocalReflowResult()
        if (this.reflowItems.length === 0 && canvas.width >= 2 && canvas.height >= 2) {
          const sliceCanvas = document.createElement('canvas')
          const sliceContext = this.canvasContext(sliceCanvas, true)
          if (sliceContext) {
            const fallback = this.renderFallbackImageItem(canvas, sliceCanvas, sliceContext)
            if (fallback) this.reflowItems = [fallback]
          }
        }
        this.repaginate()
        this.lastDetectionKey = detectionKey
        this.emitReflowed()
      } catch (e) {
        if (requestId !== this.requestId) return
        this.error = true
        this.errorMessage = e instanceof Error ? e.message : String(e)
      } finally {
        if (requestId === this.requestId) this.loading = false
      }
    },
    async yieldLocalReflowFrame(requestId: number): Promise<void> {
      if (requestId !== this.requestId) return
      await new Promise<void>(resolve => {
        if (typeof setTimeout !== 'undefined') {
          setTimeout(resolve, 0)
        } else if (typeof window !== 'undefined' && typeof window.requestAnimationFrame === 'function') {
          window.requestAnimationFrame(() => resolve())
        } else {
          resolve()
        }
      })
    },
    supportsLocalAnalysisWorker(): boolean {
      return typeof Worker !== 'undefined' && typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function'
    },
    localReflowCanvas(sourceCanvas: HTMLCanvasElement): HTMLCanvasElement {
      const scale = localReflowScale(sourceCanvas.width, sourceCanvas.height)
      if (scale >= 0.995) return sourceCanvas

      const canvas = document.createElement('canvas')
      canvas.width = Math.max(1, Math.round(sourceCanvas.width * scale))
      canvas.height = Math.max(1, Math.round(sourceCanvas.height * scale))
      const context = this.canvasContext(canvas, true)
      if (!context) return sourceCanvas
      context.imageSmoothingEnabled = true
      context.imageSmoothingQuality = 'high'
      context.drawImage(sourceCanvas, 0, 0, sourceCanvas.width, sourceCanvas.height, 0, 0, canvas.width, canvas.height)
      return canvas
    },
    async prewarmReflowWorker(): Promise<void> {
      if (!this.supportsLocalAnalysisWorker()) return
      const worker = await reflowPool().acquireAsync('low', 1000)
      if (!worker) return
      const requestId = ++reflowWorkerWarmupRequestId
      try {
        await new Promise<void>(resolve => {
          let settled = false
          const finish = () => {
            if (settled) return
            settled = true
            worker.onmessage = null
            worker.onerror = null
            resolve()
          }
          worker.onmessage = (event: MessageEvent<ReflowAnalysisWorkerResponse>) => {
            if (event.data?.requestId === requestId) finish()
          }
          worker.onerror = finish
          worker.postMessage({type: 'warmup', requestId})
          window.setTimeout(finish, 2000)
        })
      } finally {
        reflowPool().release(worker)
      }
    },
    async runLocalWorkerReflow(
      imageData: ImageData,
      options: LocalReflowOptions,
      cropRois: Roi[],
      manualImageRegions: Roi[],
      requestId: number,
    ): Promise<LocalReflowResult | undefined> {
      if (!this.supportsLocalAnalysisWorker()) return undefined
      this.terminateLocalAnalysisWorker()
      try {
        const worker = await reflowPool().acquireAsync(this.preload ? 'low' : 'high', LOCAL_REFLOW_WORKER_TIMEOUT_MS)
        if (!worker) return undefined
        const pixels = imageData.data
        return await new Promise<LocalReflowResult | undefined>((resolve) => {
          let settled = false
          let timer: number | undefined
          const finish = () => {
            if (settled) return
            settled = true
            if (timer !== undefined) window.clearTimeout(timer)
            reflowPool().release(worker)
          }
          worker.onmessage = (event: MessageEvent<ReflowAnalysisWorkerResponse>) => {
            const response = event.data
            if (!response || response.requestId !== requestId) return
            finish()
            if (response.type === 'error') {
              resolve(undefined)
            } else if (response.type === 'reflowed' && response.items) {
              resolve({
                pageBackground: response.pageBackground || '#ffffff',
                sourceWidth: imageData.width,
                sourceHeight: imageData.height,
                workWidth: response.workWidth,
                workHeight: response.workHeight,
                pageTextureUrl: response.pageTextureUrl,
                pageTextureBlob: response.pageTextureBlob,
                detectedAutoSkew: response.detectedAutoSkew || 0,
                processingTimeMs: response.processingTimeMs || 0,
                encodingTimeMs: response.encodingTimeMs || 0,
                workerTotalTimeMs: response.workerTotalTimeMs || 0,
                encodedSliceCount: response.encodedSliceCount,
                encodedSourceBytes: response.encodedSourceBytes,
                encodedBlobBytes: response.encodedBlobBytes,
                encodedDataUrlChars: response.encodedDataUrlChars,
                timings: response.timings,
                items: response.items,
              })
            } else {
              resolve(undefined)
            }
          }
          worker.onerror = () => {
            finish()
            resolve(undefined)
          }
          // a worker that stops answering would otherwise hold the pool slot forever
          timer = (window.setTimeout(() => {
            finish()
            resolve(undefined)
          }, LOCAL_REFLOW_WORKER_TIMEOUT_MS * 4) as unknown) as number
          try {
            worker.postMessage({
              type: 'reflow',
              requestId,
              pixels,
              width: imageData.width,
              height: imageData.height,
              options,
              cropRois,
              manualImageRegions,
            }, [pixels.buffer])
          } catch (_) {
            // the buffer may already be detached: release instead of leaking the slot
            finish()
            resolve(undefined)
          }
        })
      } catch (_) {
        this.terminateLocalAnalysisWorker()
        return undefined
      }
    },
    terminateLocalAnalysisWorker() {
      if (!this.localAnalysisWorker) return
      this.localAnalysisWorker.terminate()
      this.localAnalysisWorker = undefined
    },
    async detectLocalAnalysisRoi(imageData: ImageData, requestId: number): Promise<Roi | undefined> {
      if (!this.supportsLocalAnalysisWorker()) return undefined
      this.terminateLocalAnalysisWorker()
      try {
        const worker = await reflowPool().acquireAsync(this.preload ? 'low' : 'high', LOCAL_REFLOW_WORKER_TIMEOUT_MS)
        if (!worker) throw new Error('Local analysis worker is unavailable')
        const pixels = imageData.data
        return await new Promise<Roi | undefined>((resolve, reject) => {
          let settled = false
          let timer: number | undefined
          const finish = () => {
            if (settled) return
            settled = true
            if (timer !== undefined) window.clearTimeout(timer)
            reflowPool().release(worker)
          }
          worker.onmessage = (event: MessageEvent<ReflowAnalysisWorkerResponse>) => {
            const response = event.data
            if (response.requestId !== requestId) return
            finish()
            if (response.type === 'error') reject(new Error(response.message || 'Local analysis worker failed'))
            else resolve(response.roi as ReflowWorkerRoi | undefined)
          }
          worker.onerror = () => {
            finish()
            reject(new Error('Local analysis worker failed'))
          }
          timer = (window.setTimeout(() => {
            finish()
            resolve(undefined)
          }, LOCAL_REFLOW_WORKER_TIMEOUT_MS * 4) as unknown) as number
          try {
            worker.postMessage({
              type: 'analyze',
              requestId,
              pixels,
              width: imageData.width,
              height: imageData.height,
              threshold: this.clampNumber(this.options.threshold, 50, 230, THRESHOLD),
            }, [pixels.buffer])
          } catch (_) {
            finish()
            resolve(undefined)
          }
        })
      } catch (_) {
        this.terminateLocalAnalysisWorker()
        return undefined
      }
    },
    async runServerReflow(requestId: number, detectionKey: string, forceReflow: boolean) {
      if (!this.serverReflowUrl) throw new Error('Server reflow URL is unavailable')

      const requestUrl = this.serverReflowRequestUrl()
      const requestStartedAt = typeof performance !== 'undefined' ? performance.now() : 0
      const controller = typeof AbortController !== 'undefined' ? new AbortController() : undefined
      if (controller) this.serverRequestController = controller
      const headers = {
        Accept: 'application/json',
        'X-Komga-Reflow-Trace': this.reflowTraceId,
      } as Record<string, string>
      if (forceReflow) headers['X-Komga-Reflow-Refresh'] = 'true'

      try {
        const response = await fetch(requestUrl, {
          method: 'GET',
          credentials: 'include',
          cache: forceReflow ? 'reload' : 'default',
          signal: controller?.signal,
          headers,
        })
        if (!response.ok) throw new Error(`Unable to reflow page on server: ${response.status}`)
        const text = await response.text()
        const payload = JSON.parse(text) as ServerReflowResponse
        if (requestId !== this.requestId) return

        this.revokeLocalPageTextureUrl()
        this.imageSize = {w: payload.sourceWidth || 0, h: payload.sourceHeight || 0}
        this.pageBackground = payload.pageBackground || '#fff'
        this.reflowItems = Array.isArray(payload.items) ? payload.items : []
        const responseBytes = this.serverResponseTransferBytes(requestUrl, response, payload, text, requestStartedAt)
        this.transferStats = {
          originalImageBytes: Number(payload.originalImageBytes) || 0,
          transferBytes: responseBytes,
          encodedImageBytes: Number(payload.encodedImageBytes) || 0,
          processingTimeMs: Number(payload.processingTimeMs) || 0,
          timings: payload.timings,
        }
        this.$debug?.('[reflow-server]', `trace:${this.reflowTraceId}`, `page:${this.page.number}`, {
          requestMs: Math.round(performance.now() - requestStartedAt),
          responseBytes,
          processingMs: Number(payload.processingTimeMs) || 0,
          timings: payload.timings,
        })
        this.repaginate()
        this.lastDetectionKey = detectionKey
        this.emitReflowed(responseBytes)
      } finally {
        if (this.serverRequestController === controller) this.serverRequestController = undefined
      }
    },
    serverReflowRequestUrl(): string {
      const params = new URLSearchParams()
      params.set('reflowResponseVersion', String(REFLOW_RESPONSE_VERSION))
      params.set('targetWidth', String(Math.round(this.targetWidth || 0)))
      params.set('rotation', String(this.normalizedRotation(this.rotation)))
      params.set('autoCropBorder', String(this.options.autoCropBorder !== false))
      params.set('textScale', String(this.textScalePercent))
      params.set('columnCount', String(this.columnCount))
      params.set('skewCorrection', String(this.skewCorrection))
      params.set('autoSkewCorrection', String(this.autoSkewCorrection))
      params.set('threshold', String(this.clampNumber(this.options.threshold, 50, 230, THRESHOLD)))
      params.set('columnGap', String(this.clampNumber(this.options.columnGap, 5, 80, COLUMN_GAP)))
      params.set('wordGap', String(this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP)))
      params.set('strokeStrength', String(this.strokeStrength))
      params.set('contrastEnhancement', String(this.contrastEnhancement))
      params.set('matchBackground', String(this.matchBackground))
      params.set('matchBackgroundMode', this.matchBackgroundMode)
      params.set('optimizeBackground', this.optimizeBackground)
      params.set('removeBackground', this.removeBackground)
      params.set('removeWatermark', this.removeWatermark)
      params.set('imageQuality', String(this.imageQuality))
      params.set('blockSpacing', String(this.blockSpacing))
      params.set('verticalText', String(this.verticalText))
      params.set('verticalDirection', this.verticalDirection)
      params.set('marginTop', String(this.clampPercent(this.options.marginTop)))
      params.set('marginRight', String(this.clampPercent(this.options.marginRight)))
      params.set('marginBottom', String(this.clampPercent(this.options.marginBottom)))
      params.set('marginLeft', String(this.clampPercent(this.options.marginLeft)))
      params.set('darkDisplay', String(this.darkDisplay))
      const deskewAnalysisRoi = this.currentDeskewAnalysisRoi()
      if (deskewAnalysisRoi) {
        params.set('deskewAnalysisRegion', `${Math.round(deskewAnalysisRoi.x)},${Math.round(deskewAnalysisRoi.y)},${Math.round(deskewAnalysisRoi.w)},${Math.round(deskewAnalysisRoi.h)}`)
      }
      this.reflowCropRois()
        .filter((roi): roi is Roi => !!roi)
        .forEach(roi => params.append('cropRegion', `${Math.round(roi.x)},${Math.round(roi.y)},${Math.round(roi.w)},${Math.round(roi.h)}`))
      this.currentManualImageRois()
        .forEach(roi => params.append('manualImageRegion', `${Math.round(roi.x)},${Math.round(roi.y)},${Math.round(roi.w)},${Math.round(roi.h)}`))

      const separator = this.serverReflowUrl.includes('?') ? '&' : '?'
      return `${this.serverReflowUrl}${separator}${params.toString()}`
    },
    localTransferStats(): ReflowTransferStats {
      return {
        originalImageBytes: this.objectUrlBytes || 0,
        transferBytes: this.objectUrlTransferBytes || 0,
        originalImageSource: this.objectUrlLoadSource,
      }
    },
    utf8ByteLength(value: string): number {
      if (typeof TextEncoder !== 'undefined') return new TextEncoder().encode(value).length
      return new Blob([value]).size
    },
    serverResponseTransferBytes(
      requestUrl: string,
      response: Response,
      payload: ServerReflowResponse,
      responseText: string,
      requestStartedAt: number,
    ): number {
      const resourceUrl = typeof window !== 'undefined' ? new URL(requestUrl, window.location.href).href : requestUrl
      const entries = typeof performance !== 'undefined' ? performance.getEntriesByName(resourceUrl) : []
      const currentEntries = requestStartedAt > 0
        ? entries.filter(entry => entry.startTime >= requestStartedAt - 1)
        : entries
      const candidates = currentEntries.length > 0 ? currentEntries : entries
      const timing = candidates.length > 0 ? candidates[candidates.length - 1] as PerformanceResourceTiming : undefined
      if (timing) {
        const transferSize = Number(timing.transferSize) || 0
        if (transferSize > 0) return Math.round(transferSize)

        // A zero transfer size with a populated body means the response came from cache.
        const encodedBodySize = Number(timing.encodedBodySize) || 0
        const decodedBodySize = Number(timing.decodedBodySize) || 0
        if (encodedBodySize > 0 || decodedBodySize > 0) return 0
      }

      const contentLength = Number(response.headers.get('content-length')) || 0
      const contentEncoding = (response.headers.get('content-encoding') || '').toLowerCase()
      if (contentLength > 0 && (!contentEncoding || contentLength < this.utf8ByteLength(responseText))) return Math.round(contentLength)

      // transferBytes in older responses is the decoded JSON size. Estimate the gzip
      // wire size from the already-compressed image bytes instead of reporting it as traffic.
      const encodedImages = Number(payload.encodedImageBytes) || 0
      if (encodedImages > 0) {
        const decodedBytes = this.utf8ByteLength(responseText)
        const base64Bytes = Math.ceil(encodedImages / 3) * 4
        const metadataBytes = Math.max(0, decodedBytes - base64Bytes)
        return Math.round(encodedImages * 1.03 + metadataBytes * 0.35 + 1024)
      }
      return Number(payload.transferBytes) || this.utf8ByteLength(responseText)
    },
    cancelServerReflowRequest() {
      const controller = this.serverRequestController
      if (!controller) return
      this.serverRequestController = undefined
      controller.abort()
    },
    formatBytes(bytes: number): string {
      const value = Number(bytes) || 0
      if (value < 1024) return `${Math.round(value)}B`
      if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)}KB`
      return `${(value / 1024 / 1024).toFixed(2)}MB`
    },
    pageImageLoadSourceLabel(source: PageImageLoadSource): string {
      if (source === 'memory') return '内存缓存'
      if (source === 'browser-cache') return '浏览器缓存'
      return '网络'
    },
    handleResize() {
      const applyMetrics = () => {
        const changed = this.updateViewportMetrics()
        this.$nextTick(this.constrainControlsPosition)
        if (!changed || this.reflowItems.length === 0) return
        this.rescaleReflowItems()
        this.repaginate(false)
      }
      if (this.viewportResizeFrame !== undefined) return
      const flushResize = () => {
        this.viewportResizeFrame = undefined
        this.viewportResizeUsesAnimationFrame = false
        applyMetrics()
        if (this.$el && typeof window !== 'undefined' && typeof window.setTimeout === 'function') {
          if (this.viewportResizeSettleTimer !== undefined) window.clearTimeout(this.viewportResizeSettleTimer)
          this.viewportResizeSettleTimer = window.setTimeout(() => {
            this.viewportResizeSettleTimer = undefined
            applyMetrics()
          }, 180)
        }
      }
      if (typeof window.requestAnimationFrame === 'function') {
        this.viewportResizeUsesAnimationFrame = true
        this.viewportResizeFrame = window.requestAnimationFrame(flushResize)
      } else {
        this.viewportResizeUsesAnimationFrame = false
        this.viewportResizeFrame = window.setTimeout(flushResize, 16) as unknown as number
      }
    },
    updateViewportMetrics(): boolean {
      const previousWidth = this.viewportWidth
      const previousHeight = this.viewportHeight
      const vv = typeof window !== 'undefined' ? window.visualViewport : undefined
      const vvScale = vv?.scale && vv.scale > 1.01 ? vv.scale : 1
      const clientWidth = (vv?.width ? vv.width * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerWidth : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientWidth)
        || 0
      let clientHeight = (vv?.height ? vv.height * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerHeight : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientHeight)
        || 0
      const shell = !this.isLandscapeFrame() ? (this.$el as HTMLElement | undefined)?.closest?.('.reader-shell') : null
      const shellHeight = shell?.getBoundingClientRect?.().height || 0
      if (shellHeight > 120 && (clientHeight === 0 || shellHeight < clientHeight)) {
        clientHeight = shellHeight
      }
      if (this.isLandscapeFrame()) {
        this.viewportWidth = Math.floor(clientHeight)
        this.viewportHeight = Math.floor(clientWidth)
      } else {
        this.viewportWidth = Math.floor(clientWidth)
        this.viewportHeight = Math.floor(clientHeight)
      }
      return previousWidth !== this.viewportWidth || previousHeight !== this.viewportHeight
    },
    pageContentWidth(): number {
      if (this.viewportWidth) return Math.max(120, this.viewportWidth)
      return Math.max(120, Math.floor(this.targetWidth || 320))
    },
    horizontalReflowBottomPadding(): number {
      return this.verticalText ? 0 : 16
    },
    pageContentHeight(): number {
      const bottomInset = !this.verticalText && this.controlsBottomOffset > 0 ? this.controlsBottomOffset : 0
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
        || 0
      const height = this.isLandscapeFrame() ? clientWidth : clientHeight
      return Math.max(240, Math.floor(height - bottomInset))
    },
    horizontalContentPadding(): number {
      if (!this.verticalText) return 16
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      return Math.max(8, Math.min(12, Math.round(targetWidth * 0.022)))
    },
    columnContentWidth(): number {
      const totalWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth || 320
      const padding = (typeof this.horizontalContentPadding === 'function' ? this.horizontalContentPadding() : 16) * 2
      const availableWidth = Math.max(120, totalWidth - padding)
      if (!this.isTwoColumns) return availableWidth
      const gap = typeof this.reflowColumnGap === 'function'
        ? (this.reflowColumnGap as any)()
        : (typeof this.reflowColumnGap === 'number' ? this.reflowColumnGap : 20)
      return Math.max(120, Math.floor((availableWidth - gap) / 2))
    },
    repaginate(resetPage: boolean = true) {
      this.updateViewportMetrics()
      if (this.paginationItems.length === 0) {
        this.pages = []
        this.verticalPageColumnGaps = []
        this.virtualPageIndex = 0
        return
      }

      if (this.verticalText) {
        this.pages = this.paginateVerticalItemsEstimated(this.paginationItems)
        if (resetPage) {
          this.setInitialVirtualPage()
        } else if (!this.restoreDisplayedSourcePage()) {
          this.virtualPageIndex = this.clampNumber(this.virtualPageIndex, 0, Math.max(0, this.pages.length - 1), 0)
        }
        return
      }
      this.verticalPageColumnGaps = []

      const estimatedPages = this.paginateItemsEstimated(this.paginationItems)
      this.pages = estimatedPages
      if (resetPage) {
        this.setInitialVirtualPage()
      } else if (!this.restoreDisplayedSourcePage()) {
        this.virtualPageIndex = this.clampNumber(this.virtualPageIndex, 0, Math.max(0, this.pages.length - 1), 0)
      }
      if (this.isTwoColumns) {
        this.virtualPageIndex = Math.floor(this.virtualPageIndex / 2) * 2
      }

      this.$nextTick(() => {
        const pages = this.paginateItemsFromDom()
        if (!pages) return
        if (pages.length <= 1 && estimatedPages.length > 1) return
        this.pages = pages
        if (resetPage) {
          this.setInitialVirtualPage()
        } else if (!this.restoreDisplayedSourcePage()) {
          this.virtualPageIndex = this.clampNumber(this.virtualPageIndex, 0, Math.max(0, this.pages.length - 1), 0)
        }
        if (this.isTwoColumns) {
          this.virtualPageIndex = Math.floor(this.virtualPageIndex / 2) * 2
        }
      })
    },
    setInitialVirtualPage() {
      if (this.pages.length === 0) {
        this.virtualPageIndex = 0
        return
      }
      const targetPage = this.displayedSourcePageNumber || this.page.number
      const lastIndex = Math.max(0, this.pages.length - 1)
      const preferredIndex = this.startAtEnd
        ? (this.isTwoColumns ? Math.floor(lastIndex / 2) * 2 : lastIndex)
        : 0
      const targetIndex = reflowVirtualPageIndexForSource(this.pages, targetPage, preferredIndex)
      let resolvedIndex = targetIndex >= 0 ? targetIndex : preferredIndex
      if (this.isTwoColumns) {
        resolvedIndex = Math.floor(resolvedIndex / 2) * 2
      }
      this.virtualPageIndex = resolvedIndex
    },
    restoreDisplayedSourcePage(): boolean {
      if (!this.displayedSourcePageNumber) return false
      const pageIndex = reflowVirtualPageIndexForSource(
        this.pages,
        this.displayedSourcePageNumber,
        this.virtualPageIndex,
      )
      if (pageIndex < 0) return false
      this.virtualPageIndex = this.isTwoColumns ? Math.floor(pageIndex / 2) * 2 : pageIndex
      return true
    },
    syncDisplayedSourcePage(allowRegression: boolean = true) {
      const pageNumber = this.activeVisibleSourcePageNumber
      if (!allowRegression && pageNumber < this.displayedSourcePageNumber) return
      if (pageNumber === this.displayedSourcePageNumber && this.displayedSourcePageUrl) return
      this.displayedSourcePageNumber = pageNumber
      this.displayedSourcePageUrl = this.activeVisibleSourcePageUrl
      if (!this.preload) this.$emit('visible-source-page-change', pageNumber)
    },
    paginateItemsFromDom(): ReflowItem[][] | undefined {
      const measureWrapper = this.$refs.measureWrapper as HTMLElement | undefined
      const paginationItems = this.paginationItems
      if (!measureWrapper || measureWrapper.children.length !== paginationItems.length) return undefined

      const bottomPadding = typeof this.horizontalReflowBottomPadding === 'function' ? this.horizontalReflowBottomPadding() : 0
      const pageHeight = Math.max(120, this.pageContentHeight() - 32 - bottomPadding)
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

      Array.from(measureWrapper.children).forEach((child, index) => {
        const item = paginationItems[index]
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

      const pages = [] as ReflowItem[][]
      let currentPage = [] as ReflowItem[]
      let pageStartTop = rows[0]?.top || 0

      rows.forEach(row => {
        if (currentPage.length > 0 && row.bottom - pageStartTop > pageHeight) {
          pages.push(currentPage)
          currentPage = []
          pageStartTop = row.top
        }
        row.indexes.forEach(index => currentPage.push(paginationItems[index]))
      })

      if (currentPage.length > 0) pages.push(currentPage)
      return pages
    },
    paginateItemsEstimated(items: ReflowItem[]): ReflowItem[][] {
      if (items.length === 0) return []

      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const contentWidth = typeof this.columnContentWidth === 'function'
        ? this.columnContentWidth()
        : Math.max(120, targetWidth - (typeof this.horizontalContentPadding === 'function' ? this.horizontalContentPadding() * 2 : 32))
      const bottomPadding = typeof this.horizontalReflowBottomPadding === 'function' ? this.horizontalReflowBottomPadding() : 0
      const pageHeight = Math.max(120, this.pageContentHeight() - 32 - bottomPadding)
      const rowGap = Math.max(0, Math.round(this.blockSpacing * 1.5))
      const columnGap = typeof this.reflowInlineGap === 'number' ? this.reflowInlineGap : 0
      const pages = [] as ReflowItem[][]
      let currentPage = [] as ReflowItem[]
      let currentPageHeight = 0
      let currentLine = [] as ReflowItem[]
      let currentLineWidth = 0
      let currentLineHeight = 0

      const pushPage = () => {
        if (currentPage.length === 0) return
        pages.push(currentPage)
        currentPage = []
        currentPageHeight = 0
      }

      const pushLine = () => {
        if (currentLine.length === 0) return
        const lineHeight = Math.max(1, currentLineHeight)
        if (currentPage.length > 0 && currentPageHeight + lineHeight + rowGap > pageHeight) pushPage()
        currentPage.push(...currentLine)
        currentPageHeight += lineHeight + rowGap
        currentLine = []
        currentLineWidth = 0
        currentLineHeight = 0
      }

      const appendInlineItem = (item: ReflowItem, width: number, height: number) => {
        const nextWidth = currentLine.length > 0 ? currentLineWidth + columnGap + width : width
        if (currentLine.length > 0 && nextWidth > contentWidth) pushLine()
        currentLine.push(item)
        currentLineWidth = currentLine.length > 1 ? currentLineWidth + columnGap + width : width
        currentLineHeight = Math.max(currentLineHeight, height)
      }

      items.forEach(item => {
        if (item.type === 'break') {
          pushLine()
          currentPage.push({type: 'break'})
          return
        }
        if (item.type === 'indent') {
          appendInlineItem(item, item.width, 1)
          return
        }
        appendInlineItem(item, this.reflowItemDisplayWidth(item), this.reflowItemDisplayHeight(item))
      })

      pushLine()
      pushPage()
      return pages
    },
    paginateVerticalItemsEstimated(items: ReflowItem[]): ReflowItem[][] {
      if (items.length === 0) {
        this.verticalPageColumnGaps = []
        return []
      }

      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const contentWidth = Math.max(120, targetWidth - this.horizontalContentPadding() * 2)
      const contentHeight = Math.max(120, this.pageContentHeight() - 44)
      const columnGap = Math.max(4, Math.round(this.blockSpacing * 0.85))
      const minColumnGap = Math.max(2, columnGap * 0.55)
      const rowGap = typeof this.reflowInlineGap === 'number' ? this.reflowInlineGap : 0
      const pages = [] as ReflowItem[][]
      const pageGaps = [] as number[]
      let currentPage = [] as ReflowItem[]
      let currentPageColumns = 0
      let currentColumnsTotalWidth = 0
      let currentPageGap = columnGap
      let currentColumn = [] as ReflowItem[]
      let currentColumnWidth = 0
      let currentColumnHeight = 0

      const pushPage = () => {
        if (currentPage.length === 0) return
        pages.push(currentPage)
        pageGaps.push(currentPageGap)
        currentPage = []
        currentPageColumns = 0
        currentColumnsTotalWidth = 0
        currentPageGap = columnGap
      }

      const pushColumn = () => {
        if (currentColumn.length === 0) return
        const columnWidth = Math.max(1, currentColumnWidth)
        if (currentPageColumns > 0) {
          const currentUsedWidth = currentColumnsTotalWidth + (currentPageColumns - 1) * currentPageGap
          const nextWidth = currentUsedWidth + currentPageGap + columnWidth
          if (nextWidth > contentWidth) {
            const remaining = contentWidth - currentUsedWidth
            const candidateGap = Math.floor(((contentWidth - currentColumnsTotalWidth - columnWidth) / currentPageColumns) * 2) / 2
            if (currentPageColumns >= 5 && remaining >= columnWidth * 0.6 && candidateGap >= minColumnGap) {
              currentPageGap = candidateGap
            } else {
              pushPage()
            }
          }
        }
        currentPage.push(...currentColumn, {type: 'break'})
        currentPageColumns += 1
        currentColumnsTotalWidth += columnWidth
        currentColumn = []
        currentColumnWidth = 0
        currentColumnHeight = 0
      }

      const textureScale = typeof this.textScale === 'function' ? this.textScale() : 1
      items.forEach(item => {
        if (item.type === 'break') {
          pushColumn()
          return
        }
        const isSpriteWord = item.type === 'word' && typeof this.isSpriteWordItem === 'function' && this.isSpriteWordItem(item)
        const itemHeight = Math.max(
          1,
          item.type === 'indent'
            ? item.width
            : isSpriteWord
              ? Math.max(this.reflowItemDisplayHeight(item), Math.ceil(((item as any).h || 1) * textureScale))
              : this.reflowItemDisplayHeight(item),
        )
        const itemWidth = item.type === 'indent'
          ? 1
          : isSpriteWord
            ? Math.max(this.reflowItemDisplayWidth(item), Math.ceil(((item as any).w || 1) * textureScale))
            : this.reflowItemDisplayWidth(item)
        const nextHeight = currentColumn.length > 0 ? currentColumnHeight + rowGap + itemHeight : itemHeight
        if (currentColumn.length > 0 && nextHeight > contentHeight) pushColumn()
        currentColumn.push(item)
        currentColumnWidth = Math.max(currentColumnWidth, itemWidth)
        currentColumnHeight = currentColumnHeight > 0 ? currentColumnHeight + rowGap + itemHeight : itemHeight
      })

      pushColumn()
      pushPage()
      this.verticalPageColumnGaps = pageGaps
      return pages
    },
    nextPage() {
      const step = this.isTwoColumns ? 2 : 1
      if (this.virtualPageIndex + step < this.pages.length) {
        this.virtualPageIndex += step
        this.syncDisplayedSourcePage()
        this.scrollToTop()
        return
      }
      if (this.isTwoColumns && this.virtualPageIndex < this.pages.length) {
        this.$emit('source-next', this.streamPageCount)
        return
      }
      this.$emit('source-next', this.streamPageCount)
    },
    previousPage() {
      const step = this.isTwoColumns ? 2 : 1
      if (this.virtualPageIndex >= step) {
        this.virtualPageIndex -= step
        this.syncDisplayedSourcePage()
        this.scrollToTop()
        return
      }
      if (this.virtualPageIndex > 0) {
        this.virtualPageIndex = 0
        this.syncDisplayedSourcePage()
        this.scrollToTop()
        return
      }
      this.$emit('source-previous', this.streamPageCount)
    },
    scrollToTop() {
      if (isStickyMobileReaderActive()) return
      this.$nextTick(() => window.scrollTo({top: 0, left: 0, behavior: 'auto'}))
    },
    sourcePageTextureUrl(item: ReflowItem): string {
      const sourcePageNumber = Number((item as any).sourcePageNumber) || this.page.number
      if (this.localPageTextureUrls[sourcePageNumber]) return this.localPageTextureUrls[sourcePageNumber]
      const blob = this.localPageTextureBlobs[sourcePageNumber] || (item as any).pageTextureBlob as Blob | undefined
      if (blob && typeof URL !== 'undefined') {
        const url = URL.createObjectURL(blob)
        this.localPageTextureUrls[sourcePageNumber] = url
        this.localPageTextureBlobs[sourcePageNumber] = blob
        this.localPageTextureDimensions[sourcePageNumber] = {
          width: Number((item as any).workWidth) || this.localPageTextureDimensions[sourcePageNumber]?.width || 0,
          height: Number((item as any).workHeight) || this.localPageTextureDimensions[sourcePageNumber]?.height || 0,
        }
        return url
      }
      return this.localPageTextureUrl
    },
    isSpriteWordItem(item: ReflowItem): boolean {
      if (item.type !== 'word') return false
      if ((item as any).src) return false
      if (typeof this.sourcePageTextureUrl !== 'function') return !!this.localPageTextureUrl &&
        (item as any).w !== undefined && (item as any).h !== undefined
      return !!this.sourcePageTextureUrl(item) && (item as any).w !== undefined && (item as any).h !== undefined
    },
    wordBlockMeasureStyle(item: RenderedWordBlock): object {
      const dimensions = this.wordBlockDisplayDimensions(item)
      return {
        display: 'inline-block',
        width: `${dimensions.width}px`,
        height: `${dimensions.height}px`,
      }
    },
    wordBlockStyle(item: RenderedWordBlock): object {
      if (this.isSpriteWordItem(item)) {
        const textureScale = this.textScale()
        const sourcePageNumber = Number(item.sourcePageNumber) || this.page.number
        const textureUrl = typeof this.sourcePageTextureUrl === 'function'
          ? this.sourcePageTextureUrl(item)
          : this.localPageTextureUrl
        const dimensions = this.localPageTextureDimensions?.[sourcePageNumber]
        const textureW = dimensions?.width || this.localTextureWidth || 1
        const textureH = dimensions?.height || this.localTextureHeight || 1
        const width = Math.max(1, item.w * textureScale)
        const height = Math.max(1, item.h * textureScale)
        return {
          display: 'inline-block',
          width: `${width}px`,
          height: `${height}px`,
          backgroundImage: `url(${textureUrl})`,
          backgroundPosition: `${-(item.x || 0) * textureScale}px ${-(item.y || 0) * textureScale}px`,
          backgroundSize: `${textureW * textureScale}px ${textureH * textureScale}px`,
          backgroundRepeat: 'no-repeat',
        }
      }
      const dimensions = this.wordBlockDisplayDimensions(item)
      return {
        width: `${dimensions.width}px`,
        height: `${dimensions.height}px`,
      }
    },
    wordBlockDisplayDimensions(item: RenderedWordBlock): {width: number, height: number} {
      const sourceWidth = Math.max(1, item.w)
      const sourceHeight = Math.max(1, item.h)
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const maxWidth = Math.max(1, targetWidth - this.horizontalContentPadding() * 2)
      const scale = Math.min(this.textScale(), maxWidth / sourceWidth)
      return {
        width: Math.max(1, Math.round(sourceWidth * scale)),
        height: Math.max(1, Math.round(sourceHeight * scale)),
      }
    },
    imageFrameStyle(item: RenderedImageBlock): object {
      return {
        ...this.imageBlockStyle(item),
        position: 'relative',
      }
    },
    imageBlockStyle(item: RenderedImageBlock): object {
      const dimensions = this.imageBlockDisplayDimensions(item)
      if (item.isInline) {
        return {
          display: 'inline-block',
          width: `${dimensions.width}px`,
          height: `${dimensions.height}px`,
          verticalAlign: 'middle',
          alignSelf: 'auto',
          margin: '0 4px',
        }
      }
      return {
        width: `${dimensions.width}px`,
        height: `${dimensions.height}px`,
      }
    },
    imageBlockDisplayDimensions(item: RenderedImageBlock): {width: number, height: number} {
      if (item.isInline && item.width && item.height) {
        return {
          width: Math.round(item.width),
          height: Math.round(item.height),
        }
      }
      return this.scaledImageDimensions(
        item.sourceWidth || item.w || item.width,
        item.sourceHeight || item.h || item.height,
      )
    },
    reflowItemDisplayWidth(item: ReflowItem): number {
      if (item.type === 'indent') return item.width
      if (item.type === 'break') return 0
      if (item.type === 'image') return this.imageBlockDisplayDimensions(item).width
      return this.wordBlockDisplayDimensions(item).width
    },
    reflowItemDisplayHeight(item: ReflowItem): number {
      if (item.type === 'indent') return 1
      if (item.type === 'break') return 0
      if (item.type === 'image') return this.imageBlockDisplayDimensions(item).height
      return this.wordBlockDisplayDimensions(item).height
    },
    indentStyle(item: LineIndentItem): object {
      if (this.verticalText) {
        return {
          width: '1px',
          height: `${item.width}px`,
        }
      }
      return {
        width: `${item.width}px`,
      }
    },
    numberOrFallback(value: number | undefined, fallback: number): number {
      const numberValue = Number(value)
      return Number.isFinite(numberValue) ? numberValue : fallback
    },
    reflowAlgorithmMode(): ReflowAlgorithmMode {
      return this.options.algorithmMode === 'koreader' ? 'koreader' : 'original'
    },
    localReflowResultCacheKey(): string {
      return JSON.stringify({
        version: 11,
        bookId: this.bookId,
        page: this.page.number,
        pageUrl: canonicalPageImageUrl(this.page.url),
        detection: this.reflowDetectionKey(),
      })
    },
    async persistLocalReflowResult(): Promise<void> {
      if (this.serverReflow || this.preload || !this.reflowItems.length) return
      await putReflowResult(this.localReflowResultCacheKey(), {
        items: this.reflowItems,
        pageBackground: this.pageBackground,
        pageTextureBlob: this.localPageTextureBlob,
        workWidth: this.localTextureWidth || undefined,
        workHeight: this.localTextureHeight || undefined,
        transferStats: this.transferStats,
        savedAt: Date.now(),
      })
    },
    reflowDetectionKey(): string {
      return JSON.stringify({
        page: this.page.number,
        url: this.page.url,
        serverReflow: this.serverReflow,
        serverReflowUrl: this.serverReflowUrl,
        rotation: this.normalizedRotation(this.rotation),
        autoCropBorder: this.options.autoCropBorder,
        columnCount: this.options.columnCount,
        skewCorrection: this.skewCorrection,
        autoSkewCorrection: this.autoSkewCorrection,
        deskewAnalysisRoi: this.currentDeskewAnalysisRoi(),
        threshold: this.options.threshold,
        columnGap: this.options.columnGap,
        wordGap: this.options.wordGap,
        strokeStrength: this.options.strokeStrength,
        skewCorrection: this.controlSkewCorrection,
        autoSkewCorrection: this.controlAutoSkewCorrection,
        contrastEnhancement: this.controlContrastEnhancement,
        matchBackground: this.controlMatchBackground,
        matchBackgroundMode: this.controlMatchBackgroundMode,
        optimizeBackground: this.controlOptimizeBackground,
        removeBackground: this.controlRemoveBackground,
        removeWatermark: this.controlRemoveWatermark,
        imageQuality: this.imageQuality,
        algorithmMode: this.reflowAlgorithmMode(),
        verticalText: this.options.verticalText,
        verticalDirection: this.options.verticalDirection,
        marginTop: this.options.marginTop,
        marginRight: this.options.marginRight,
        marginBottom: this.options.marginBottom,
        marginLeft: this.options.marginLeft,
        cropRois: this.currentReflowCropRois(this.pageParity),
        manualImageRois: this.currentManualImageRois(),
        darkDisplay: this.darkDisplay,
        deskewDetectionVersion: 10,
        imageExclusionVersion: 4,
        detectionScaleVersion: 5,
        darkWordRenderVersion: 9,
        wordSegmentationVersion: 11,
      })
    },
    emitReflowed(networkTransferBytes?: number) {
      const payload = {
        pageNumber: this.page.number,
        cacheKey: this.cacheKey,
        items: this.reflowItems,
        pageBackground: this.pageBackground,
        transferStats: this.transferStats,
        pageTextureBlob: this.localPageTextureBlob,
        workWidth: this.localTextureWidth,
        workHeight: this.localTextureHeight,
      } as ReflowCachePayload
      if (networkTransferBytes !== undefined) payload.networkTransferBytes = Math.max(0, Math.round(networkTransferBytes))
      this.$debug?.('[reflow]', `page:${this.page.number}`, `items:${this.reflowItems.length}`, `mode:${this.controlProcessingMode}`)
      this.$emit('reflowed', payload)
    },
    currentCachePayload(): ReflowCachePayload | undefined {
      if (this.reflowItems.length === 0) return undefined
      return {
        pageNumber: this.page.number,
        cacheKey: this.cacheKey,
        items: this.reflowItems,
        pageBackground: this.pageBackground,
        transferStats: this.transferStats,
        pageTextureBlob: this.localPageTextureBlob,
        workWidth: this.localTextureWidth,
        workHeight: this.localTextureHeight,
      }
    },
    rescaleReflowItems() {
      this.reflowItems = this.reflowItems.map(item => {
        if (item.type === 'word') return {...item, height: item.h * this.textScale()}
        if (item.type === 'image') return {...item, ...this.scaledImageDimensions(item.sourceWidth || item.w, item.sourceHeight || item.h)}
        if (item.type === 'indent') return {...item, width: this.scaledIndentWidth(item.sourceWidth || item.width / this.textScale())}
        return item
      })
    },
    async ensureCropImage(skewCorrection: number = this.controlSkewCorrection) {
      this.clearCropImagePreparationTimer()
      const normalizedSkewCorrection = this.normalizedSkewCorrection(skewCorrection)
      const pageUrl = this.cropPageUrl || this.displayedSourcePageUrl || this.page.url
      const pageNumber = this.cropPageNumber || this.displayedSourcePageNumber || this.page.number
      const pageParity: PageParity = pageNumber % 2 === 0 ? 'even' : 'odd'
      const preparationKey = this.cropImagePreparationKey(normalizedSkewCorrection, pageParity)
      const needsPreparation = this.cropImageNeedsPreparation(normalizedSkewCorrection)
      const sourceKey = this.pageImageSourceKey(pageUrl)
      const cropImageRequestId = this.cropImageRequestId + 1
      this.cropImageRequestId = cropImageRequestId
      if (this.objectUrl && this.objectUrlSource === sourceKey && this.imageSize.w && this.imageSize.h) {
        this.cropImageSize = {...this.imageSize}
        if (!needsPreparation) {
          this.revokePreparedCropObjectUrl()
          this.detectedAutoSkewCorrection = 0
          return
        }
        if (
          this.cropObjectUrl &&
          this.cropObjectUrlSource === sourceKey &&
          this.cropObjectUrlPreparationKey === preparationKey
        ) return
        this.loading = true
        try {
          const image = await this.decodeCurrentImage(this.objectUrl, sourceKey)
          if (cropImageRequestId !== this.cropImageRequestId) return
          await this.prepareCropObjectUrl(image, normalizedSkewCorrection, cropImageRequestId, sourceKey, false, pageParity, preparationKey)
        } finally {
          if (cropImageRequestId === this.cropImageRequestId) this.loading = false
        }
        return
      }
      if (
        this.cropSourceObjectUrl &&
        this.cropSourceObjectUrlSource === sourceKey
      ) {
        if (
          needsPreparation &&
          this.cropObjectUrl &&
          this.cropObjectUrlSource === sourceKey &&
          this.cropObjectUrlPreparationKey === preparationKey &&
          this.cropImageSize.w &&
          this.cropImageSize.h
        ) return
        this.loading = true
        try {
          const image = await this.decodeCurrentImage(this.cropSourceObjectUrl, sourceKey)
          if (cropImageRequestId !== this.cropImageRequestId) return
          this.cropImageSize = {w: image.naturalWidth, h: image.naturalHeight}
          if (!needsPreparation) {
            this.revokePreparedCropObjectUrl()
            this.detectedAutoSkewCorrection = 0
            return
          }
          await this.prepareCropObjectUrl(image, normalizedSkewCorrection, cropImageRequestId, sourceKey, false, pageParity, preparationKey)
        } finally {
          if (cropImageRequestId === this.cropImageRequestId) this.loading = false
        }
        return
      }
      if (
        this.cropObjectUrl &&
        this.cropObjectUrlSource === sourceKey &&
        this.cropObjectUrlPreparationKey === preparationKey &&
        this.cropImageSize.w &&
        this.cropImageSize.h
      ) return
      this.loading = true
      try {
        const image = await this.loadPageImage(pageUrl, undefined, true, pageNumber)
        if (cropImageRequestId !== this.cropImageRequestId) return
        this.cropImageSize = {w: image.naturalWidth, h: image.naturalHeight}
        if (pageUrl === this.page.url) this.imageSize = {...this.cropImageSize}
        if (needsPreparation) {
          await this.prepareCropObjectUrl(
            image,
            normalizedSkewCorrection,
            cropImageRequestId,
            sourceKey,
            false,
            pageParity,
            preparationKey,
          )
        } else {
          this.revokePreparedCropObjectUrl()
          this.detectedAutoSkewCorrection = 0
        }
      } finally {
        if (cropImageRequestId === this.cropImageRequestId) this.loading = false
      }
    },
    async loadPageImage(
      url: string,
      requestId?: number,
      retainCropSource: boolean = false,
      sourcePageNumber: number = this.page.number,
    ): Promise<HTMLImageElement> {
      const sourceUrl = this.pageImageUrl(url)
      const rotation = this.normalizedRotation(this.rotation)
      const sourceKey = `${sourceUrl}#rotation=${rotation}`
      if (this.objectUrl && this.objectUrlSource === sourceKey) {
        return this.decodeCurrentImage(this.objectUrl, sourceKey)
      }
      if (this.sourceImagePromise && this.sourceImagePromiseKey === sourceKey) return this.sourceImagePromise
      const loadPromise = this.loadPageImageUnshared(url, requestId, retainCropSource, sourcePageNumber, sourceUrl, sourceKey, rotation)
      this.sourceImagePromise = loadPromise
      this.sourceImagePromiseKey = sourceKey
      try {
        return await loadPromise
      } finally {
        if (this.sourceImagePromise === loadPromise) {
          this.sourceImagePromise = undefined
          this.sourceImagePromiseKey = ''
        }
      }
    },
    async prewarmSourceImage(url: string, sourcePageNumber: number): Promise<void> {
      const startedAt = typeof performance !== 'undefined' ? performance.now() : Date.now()
      const requestId = this.requestId
      try {
        await this.loadPageImage(url, requestId, true, sourcePageNumber)
        this.$debug?.('[reflow-image-prewarm]', `page:${sourcePageNumber}`, {
          durationMs: Math.round((typeof performance !== 'undefined' ? performance.now() : Date.now()) - startedAt),
          width: this.decodedImage?.naturalWidth || 0,
          height: this.decodedImage?.naturalHeight || 0,
        })
      } catch (error) {
        this.$debug?.('[reflow-image-prewarm]', `page:${sourcePageNumber}`, 'failed:', error)
      }
    },
    async loadPageImageUnshared(
      url: string,
      requestId: number | undefined,
      retainCropSource: boolean,
      sourcePageNumber: number,
      sourceUrl: string,
      sourceKey: string,
      rotation: number,
    ): Promise<HTMLImageElement> {
      const pageImage = await loadCachedPageImageWithStats(sourceUrl)
      const blob = pageImage.blob
      this.emitPageImageTransfer(pageImage, sourcePageNumber)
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
          if (sourceChanged && retainCropSource) {
            this.setCropSourceObjectUrl(nextObjectUrl, sourceKey)
            this.decodedImage = image
            this.decodedImageSource = sourceKey
          } else URL.revokeObjectURL(nextObjectUrl)
          return image
        }
        const previousObjectUrl = this.objectUrl
        this.revokeCropObjectUrl(false)
        this.objectUrl = nextObjectUrl
        this.objectUrlSource = sourceKey
        this.decodedImage = image
        this.decodedImageSource = sourceKey
        this.objectUrlBytes = blob.size
        this.objectUrlTransferBytes = pageImage.transferBytes
        this.objectUrlLoadSource = pageImage.source
        if (previousObjectUrl && previousObjectUrl !== nextObjectUrl) URL.revokeObjectURL(previousObjectUrl)
        return image
      } catch (e) {
        URL.revokeObjectURL(nextObjectUrl)
        throw e
      }
    },
    decodeCurrentImage(url: string, sourceKey: string): Promise<HTMLImageElement> {
      if (this.decodedImage && this.decodedImageSource === sourceKey) return Promise.resolve(this.decodedImage)
      return this.decodeImageUrl(url).then(image => {
        if (this.objectUrl === url) {
          this.decodedImage = image
          this.decodedImageSource = sourceKey
        }
        return image
      })
    },
    decodeImageUrl(url: string): Promise<HTMLImageElement> {
      return new Promise((resolve, reject) => {
        const image = new Image()
        image.onload = () => {
          if (!image.naturalWidth || !image.naturalHeight) {
            reject(new Error('Decoded image is empty'))
          } else {
            resolve(image)
          }
        }
        image.onerror = () => reject(new Error('Unable to decode page image'))
        image.src = url
      })
    },
    pageImageUrl(url: string): string {
      return canonicalPageImageUrl(url)
    },
    emitPageImageTransfer(pageImage: PageImageLoadResult, pageNumber: number) {
      if (!pageImage.requestId || pageImage.transferBytes <= 0) return
      this.$emit('page-image-transfer', {
        pageNumber,
        requestId: pageImage.requestId,
        requestUrl: pageImage.requestUrl,
        transferBytes: pageImage.transferBytes,
      })
    },
    pageImageSourceKey(url: string): string {
      return `${this.pageImageUrl(url)}#rotation=${this.normalizedRotation(this.rotation)}`
    },
    cropImageNeedsPreparation(skewCorrection: number): boolean {
      return this.normalizedRotation(this.rotation) !== 0 ||
        this.normalizedSkewCorrection(skewCorrection) !== 0 ||
        this.controlAutoSkewCorrection
    },
    cropImagePreparationKey(skewCorrection: number, parity: PageParity = this.selectionPageParity): string {
      return JSON.stringify({
        skewCorrection: this.normalizedSkewCorrection(skewCorrection),
        autoSkewCorrection: this.controlAutoSkewCorrection,
        analysisRoi: this.currentDeskewAnalysisRoi(parity),
        threshold: this.clampNumber(this.options.threshold, 50, 230, THRESHOLD),
        verticalText: this.controlVerticalText,
      })
    },
    cropImageLoaded(event: Event) {
      if (!this.cropMode) return
      const image = event.currentTarget as HTMLImageElement
      if (!image.naturalWidth || !image.naturalHeight) return
      this.cropImageSize = {w: image.naturalWidth, h: image.naturalHeight}
      if (this.cropPageUrl === this.page.url) this.imageSize = {...this.cropImageSize}
      this.$nextTick(() => this.focusCropViewport(this.activeRoi))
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
    reflowSliceDataUrl(canvas: HTMLCanvasElement): string {
      return canvas.toDataURL('image/jpeg', this.imageQuality / 100)
    },
    preprocessSourceCanvas(context: CanvasRenderingContext2D, width: number, height: number) {
      const optBg = this.controlOptimizeBackground
      const removeWm = this.controlRemoveWatermark
      if (optBg === 'none' && removeWm === 'none') return
      const sourceDark = this.sourceBackgroundLuma() < 128
      preprocessDocumentCanvas(context, width, height, {
        optimizeBackground: optBg,
        removeBackground: optBg,
        removeWatermark: removeWm,
        targetDark: sourceDark,
      })
      if (optBg !== 'none') {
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
    finishWordSlice(context: CanvasRenderingContext2D, width: number, height: number) {
      const textModeEnabled = this.controlMatchBackgroundMode !== 'original'
      const originalDarkMode = this.controlMatchBackgroundMode === 'original' && this.darkDisplay
      if (this.contrastEnhancement || this.matchBackground || textModeEnabled || originalDarkMode) {
        enhanceTextContrast(context, width, height, {
          enabled: this.contrastEnhancement,
          nightDisplay: this.darkDisplay,
          matchBackground: this.matchBackground,
          matchBackgroundMode: this.controlMatchBackgroundMode,
          backgroundLuma: this.sourceBackgroundLuma(),
        })
        return
      }
      if (!this.darkDisplay) return

      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      const threshold = Math.min(245, this.clampNumber(this.options.threshold, 50, 230, THRESHOLD) + 18)
      // A word slice can be almost entirely ink (especially for dense CJK glyphs),
      // so its local histogram is not a reliable page-background polarity signal.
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
    estimateSliceBackgroundLuma(data: Uint8ClampedArray, width: number, height: number): number {
      const bins = new Array(32).fill(0)
      const sums = new Array(32).fill(0)
      const pixels = Math.max(1, width * height)
      const step = Math.max(1, Math.floor(Math.sqrt(pixels / 16000)))

      for (let y = 0; y < height; y += step) {
        for (let x = 0; x < width; x += step) {
          const offset = (y * width + x) * 4
          if (data[offset + 3] === 0) continue
          const luma = this.pixelLuma(data, offset)
          const bin = Math.max(0, Math.min(bins.length - 1, Math.floor(luma / 8)))
          bins[bin]++
          sums[bin] += luma
        }
      }

      let bestBin = -1
      let bestCount = 0
      bins.forEach((count, index) => {
        if (count > bestCount) {
          bestCount = count
          bestBin = index
        }
      })

      if (bestBin < 0 || bestCount === 0) return this.sourceBackgroundLuma()
      return sums[bestBin] / bestCount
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
      context.imageSmoothingEnabled = false
      context.fillStyle = this.pageBackground || '#fff'
      context.fillRect(0, 0, canvas.width, canvas.height)
      context.drawImage(sourceCanvas, 0, 0, sourceCanvas.width, sourceCanvas.height, 0, 0, canvas.width, canvas.height)
      return {canvas, scale}
    },
    detectionScale(width: number, height: number): number {
      const pixels = Math.max(1, width * height)
      if (pixels <= DETECTION_FULL_RES_MAX_PIXELS) return 1
      const maxSideScale = DETECTION_MAX_SIDE / Math.max(width, height)
      const maxPixelScale = Math.sqrt(DETECTION_MAX_PIXELS / pixels)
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
        column: this.scaleColumn(line.column, scale, width),
        line: this.scaleLine(line.line, scale, height),
        words: line.words.map(word => this.scaleWordBlock(word, scale, width, height)),
      }))
    },
    scaleImageRegions(regions: ImageRegion[], scale: number, width: number, height: number): ImageRegion[] {
      if (scale === 1) return regions.map(region => this.clampRoi(region, width, height))
      return regions.map(region => this.scaleWordBlock(region, scale, width, height))
    },
    scaleColumn(column: Column, scale: number, width: number): Column {
      return {
        start: this.clampNumber(Math.floor(column.start / scale), 0, Math.max(0, width - 1), 0),
        end: this.clampNumber(Math.ceil(column.end / scale), 1, width, width),
      }
    },
    scaleLine(line: Line, scale: number, height: number): Line {
      return {
        start: this.clampNumber(Math.floor(line.start / scale), 0, Math.max(0, height - 1), 0),
        end: this.clampNumber(Math.ceil(line.end / scale), 1, height, height),
      }
    },
    scaleWordBlock(block: WordBlock, scale: number, width: number, height: number): WordBlock {
      const x = this.clampNumber(Math.floor(block.x / scale), 0, Math.max(0, width - 1), 0)
      const y = this.clampNumber(Math.floor(block.y / scale), 0, Math.max(0, height - 1), 0)
      const right = this.clampNumber(Math.ceil((block.x + block.w) / scale), x + 1, width, width)
      const bottom = this.clampNumber(Math.ceil((block.y + block.h) / scale), y + 1, height, height)
      return {x, y, w: right - x, h: bottom - y}
    },
    async prepareCropObjectUrl(
      image: HTMLImageElement,
      skewCorrection: number,
      cropImageRequestId: number = this.cropImageRequestId,
      sourceKey: string = this.pageImageSourceKey(this.page.url),
      forceObjectUrl: boolean = false,
      pageParity: PageParity = this.selectionPageParity,
      preparationKey: string = this.cropImagePreparationKey(skewCorrection, pageParity),
    ) {
      if (!this.cropImageNeedsPreparation(skewCorrection) && !forceObjectUrl) return

      const canvas = document.createElement('canvas')
      canvas.width = image.naturalWidth
      canvas.height = image.naturalHeight
      const context = this.canvasContext(canvas, true)
      if (!context) return
      context.drawImage(image, 0, 0)
      this.pageBackground = this.detectPageBackground(context, canvas.width, canvas.height)
      this.preprocessSourceCanvas(context, canvas.width, canvas.height)
      const autoSkewCorrection = this.controlAutoSkewCorrection
        ? this.detectCanvasAutoSkew(
          context,
          canvas.width,
          canvas.height,
          this.currentDeskewAnalysisRoi(pageParity),
          this.controlVerticalText,
        )
        : 0
      this.detectedAutoSkewCorrection = autoSkewCorrection
      const effectiveSkewCorrection = this.effectiveSkewCorrection(autoSkewCorrection, skewCorrection)
      const correctedCanvas = effectiveSkewCorrection ? this.skewCorrectedCanvas(canvas, effectiveSkewCorrection) : canvas
      const url = await this.canvasObjectUrl(correctedCanvas)
      if (cropImageRequestId === this.cropImageRequestId) {
        const previousUrl = this.cropObjectUrl
        this.cropObjectUrl = url
        this.cropObjectUrlSkewCorrection = effectiveSkewCorrection
        this.cropObjectUrlSource = sourceKey
        this.cropObjectUrlPreparationKey = preparationKey
        if (previousUrl && previousUrl !== url) URL.revokeObjectURL(previousUrl)
      } else {
        URL.revokeObjectURL(url)
      }
    },
    canvasObjectUrl(canvas: HTMLCanvasElement): Promise<string> {
      return this.canvasBlob(canvas, 'image/jpeg', 0.95)
        .then(blob => URL.createObjectURL(blob))
    },
    canvasBlob(canvas: HTMLCanvasElement, type: string, quality?: number): Promise<Blob> {
      return new Promise((resolve, reject) => {
        canvas.toBlob(blob => {
          if (blob) resolve(blob)
          else reject(new Error('Unable to encode page image'))
        }, type, quality)
      })
    },
    reflowRegionSource(sourceCanvas: HTMLCanvasElement, cropRoi?: Roi): ReflowRegionSource {
      if (!cropRoi) return {canvas: sourceCanvas, detectionRoi: {x: 0, y: 0, w: sourceCanvas.width, h: sourceCanvas.height}, sourceOffset: {x: 0, y: 0, w: sourceCanvas.width, h: sourceCanvas.height}}

      const roi = this.clampRoi(cropRoi, sourceCanvas.width, sourceCanvas.height)
      const canvas = document.createElement('canvas')
      canvas.width = roi.w
      canvas.height = roi.h
      const context = this.canvasContext(canvas, true)
      if (!context) return {canvas: sourceCanvas}
      context.fillStyle = this.pageBackground || '#fff'
      context.fillRect(0, 0, canvas.width, canvas.height)
      context.drawImage(sourceCanvas, roi.x, roi.y, roi.w, roi.h, 0, 0, roi.w, roi.h)
      return {
        canvas,
        detectionRoi: {x: 0, y: 0, w: canvas.width, h: canvas.height},
        sourceOffset: roi,
      }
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
    skewCorrectedCanvas(sourceCanvas: HTMLCanvasElement, degrees: number): HTMLCanvasElement {
      const correctedCanvas = document.createElement('canvas')
      correctedCanvas.width = sourceCanvas.width
      correctedCanvas.height = sourceCanvas.height
      const context = this.canvasContext(correctedCanvas, true)
      if (!context) return sourceCanvas
      context.fillStyle = this.pageBackground || '#fff'
      context.fillRect(0, 0, correctedCanvas.width, correctedCanvas.height)
      context.translate(correctedCanvas.width / 2, correctedCanvas.height / 2)
      context.rotate(degrees * Math.PI / 180)
      context.drawImage(sourceCanvas, -sourceCanvas.width / 2, -sourceCanvas.height / 2)
      return correctedCanvas
    },
    detectCanvasAutoSkew(
      context: CanvasRenderingContext2D,
      width: number,
      height: number,
      analysisRoi?: Roi,
      verticalText: boolean = this.verticalText,
    ): number {
      try {
        const imageData = context.getImageData(0, 0, width, height)
        return detectAutoDeskewAngle(
          imageData.data,
          width,
          height,
          this.clampNumber(this.options.threshold, 50, 230, THRESHOLD),
          verticalText,
          analysisRoi,
        )
      } catch (_) {
        return 0
      }
    },
    effectiveSkewCorrection(autoCorrection: number, manualCorrection: number): number {
      return Math.round(this.clampNumber(autoCorrection + manualCorrection, -10, 10, 0) * 10) / 10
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
    revokeLocalPageTextureUrl() {
      const urls = new Set(Object.values(this.localPageTextureUrls || {}))
      if (this.localPageTextureUrl) urls.add(this.localPageTextureUrl)
      urls.forEach(url => {
        if (url.startsWith('blob:')) URL.revokeObjectURL(url)
      })
      this.localPageTextureUrl = ''
      this.localPageTextureBlob = undefined
      this.localPageTextureUrls = {}
      this.localPageTextureBlobs = {}
      this.localPageTextureDimensions = {}
      this.localTextureWidth = 0
      this.localTextureHeight = 0
    },
    revokeObjectUrl(cancelCropRequests: boolean = true) {
      this.revokeCropObjectUrl(cancelCropRequests)
      this.revokeLocalPageTextureUrl()
      if (this.objectUrl) URL.revokeObjectURL(this.objectUrl)
      this.objectUrl = ''
      this.objectUrlSource = ''
      this.decodedImage = undefined
      this.decodedImageSource = ''
      this.objectUrlBytes = 0
      this.objectUrlTransferBytes = 0
      this.objectUrlLoadSource = undefined
      this.imageSize = {w: 0, h: 0}
    },
    setCropSourceObjectUrl(url: string, sourceKey: string) {
      const previousUrl = this.cropSourceObjectUrl
      this.cropSourceObjectUrl = url
      this.cropSourceObjectUrlSource = sourceKey
      if (previousUrl && previousUrl !== url) URL.revokeObjectURL(previousUrl)
    },
    revokePreparedCropObjectUrl() {
      if (this.cropObjectUrl) URL.revokeObjectURL(this.cropObjectUrl)
      this.cropObjectUrl = ''
      this.cropObjectUrlSkewCorrection = 0
      this.cropObjectUrlSource = ''
      this.cropObjectUrlPreparationKey = ''
    },
    revokeCropSourceObjectUrl() {
      if (this.cropSourceObjectUrl) URL.revokeObjectURL(this.cropSourceObjectUrl)
      this.cropSourceObjectUrl = ''
      this.cropSourceObjectUrlSource = ''
    },
    revokeCropObjectUrl(cancelCropRequests: boolean = true) {
      if (cancelCropRequests) this.cropImageRequestId += 1
      this.revokePreparedCropObjectUrl()
      this.revokeCropSourceObjectUrl()
    },
    clearCropImagePreparationTimer() {
      if (this.cropImagePreparationTimer === undefined) return
      window.clearTimeout(this.cropImagePreparationTimer)
      this.cropImagePreparationTimer = undefined
    },
    scheduleCropImagePreparation(skewCorrection: number) {
      this.clearCropImagePreparationTimer()
      this.cropImagePreparationTimer = window.setTimeout(() => {
        this.cropImagePreparationTimer = undefined
        this.ensureCropImage(skewCorrection)
      }, 120)
    },
    detectWordLines(
      imageData: ImageData,
      width: number,
      height: number,
      cropRoi?: Roi,
      manualImageRegions: ImageRegion[] = [],
    ): DetectedReflowContent {
      const pixels = imageData.data
      const threshold = this.clampNumber(this.options.threshold, 50, 230, THRESHOLD)
      const ink = this.buildDetectionInkMap(pixels, width, height, threshold)
      const rawIsInk = (x: number, y: number): boolean => {
        if (x < 0 || x >= width || y < 0 || y >= height) return false
        return ink[y * width + x] === 1
      }

      const roi = this.detectRoi(rawIsInk, width, height, cropRoi)
      const imageRegions = this.detectImageRegions(pixels, width, height, roi, threshold)
      const excludedImageRegions = [...imageRegions, ...manualImageRegions]
      const isInk = (x: number, y: number): boolean => {
        if (x < 0 || x >= width || y < 0 || y >= height) return false
        if (this.isInsideImageRegion(x, y, excludedImageRegions)) return false
        return ink[y * width + x] === 1
      }

      if (this.verticalText) {
        return {
          lines: this.detectVerticalWordLines(isInk, roi, width),
          imageRegions,
        }
      }

      const textInk = this.suppressHorizontalGuideRules(ink, width, height, roi)
      const textIsInk = (x: number, y: number): boolean => {
        if (x < 0 || x >= width || y < 0 || y >= height) return false
        if (this.isInsideImageRegion(x, y, excludedImageRegions)) return false
        return textInk[y * width + x] === 1
      }

      const columns = this.detectColumns(textIsInk, width, height, roi)
      const wordLines = [] as WordLine[]

      columns.forEach(column => {
        const columnWidth = column.end - column.start
        if (columnWidth < 8) return
        const lines = this.detectLines(textIsInk, column, roi)
        lines.forEach(line => {
          const words = this.detectWords(textIsInk, column, line)
          if (words.length > 0) wordLines.push({column, line, words})
        })
      })

      return {
        lines: this.normalizeHorizontalTextColumns(this.filterHorizontalNoiseLines(wordLines, textIsInk)),
        imageRegions,
      }
    },
    suppressHorizontalGuideRules(ink: Uint8Array, width: number, height: number, roi: Roi): Uint8Array {
      const clamped = this.clampRoi(roi, width, height)
      const minRunHeight = Math.max(42, Math.min(140, Math.round(clamped.h * 0.08)))
      const maxRunWidth = Math.max(3, Math.min(6, Math.round(clamped.w * 0.01)))
      const runs = [] as Array<{x: number, start: number, end: number}>

      for (let x = clamped.x; x < clamped.x + clamped.w; x++) {
        let runStart = -1
        let lastInk = -1
        for (let y = clamped.y; y < clamped.y + clamped.h; y++) {
          if (ink[y * width + x] === 1) {
            if (runStart < 0) runStart = y
            lastInk = y
          } else if (runStart >= 0) {
            if (lastInk - runStart + 1 >= minRunHeight) runs.push({x, start: runStart, end: lastInk + 1})
            runStart = -1
          }
        }
        if (runStart >= 0 && lastInk - runStart + 1 >= minRunHeight) {
          runs.push({x, start: runStart, end: lastInk + 1})
        }
      }

      if (runs.length === 0) return ink
      const guideRegions = this.mergeVerticalGuideRuns(runs)
        .filter(region => region.w <= maxRunWidth)
        .filter(region => {
          const sideBands = this.horizontalSideInkBandCount(ink, width, clamped, region)
          const requiredBands = region.h >= minRunHeight * 2 ? 2 : 3
          return sideBands >= requiredBands
        })
      if (guideRegions.length === 0) return ink

      const suppressed = ink.slice()
      guideRegions.forEach(region => {
        for (let y = region.y; y < region.y + region.h; y++) {
          for (let x = region.x; x < region.x + region.w; x++) {
            suppressed[y * width + x] = 0
          }
        }
      })
      return suppressed
    },
    mergeVerticalGuideRuns(runs: Array<{x: number, start: number, end: number}>): WordBlock[] {
      if (runs.length === 0) return []
      const sorted = runs.slice().sort((a, b) => a.x - b.x || a.start - b.start)
      const regions = [] as WordBlock[]
      let left = sorted[0].x
      let right = sorted[0].x + 1
      let top = sorted[0].start
      let bottom = sorted[0].end

      sorted.slice(1).forEach(run => {
        const overlap = Math.max(0, Math.min(bottom, run.end) - Math.max(top, run.start))
        const minHeight = Math.min(bottom - top, run.end - run.start)
        const connected = run.x <= right && overlap >= Math.max(1, Math.round(minHeight * 0.55))
        if (connected) {
          right = Math.max(right, run.x + 1)
          top = Math.min(top, run.start)
          bottom = Math.max(bottom, run.end)
        } else {
          regions.push({x: left, y: top, w: right - left, h: bottom - top})
          left = run.x
          right = run.x + 1
          top = run.start
          bottom = run.end
        }
      })

      regions.push({x: left, y: top, w: right - left, h: bottom - top})
      return regions
    },
    horizontalSideInkBandCount(ink: Uint8Array, width: number, roi: Roi, guide: WordBlock): number {
      const searchGap = Math.max(3, Math.min(8, Math.floor(roi.w / 80)))
      const searchWidth = Math.max(24, Math.min(140, Math.floor(roi.w / 3)))
      const leftStart = Math.max(roi.x, guide.x - searchWidth)
      const leftEnd = Math.max(leftStart, guide.x - searchGap)
      const rightStart = Math.min(roi.x + roi.w, guide.x + guide.w + searchGap)
      const rightEnd = Math.min(roi.x + roi.w, guide.x + guide.w + searchGap + searchWidth)
      let bands = 0
      let inBand = false
      let blankRows = 0

      for (let y = guide.y; y < guide.y + guide.h; y++) {
        const hasSideInk =
          this.countRowInk(ink, width, y, leftStart, leftEnd) >= 2 ||
          this.countRowInk(ink, width, y, rightStart, rightEnd) >= 2
        if (hasSideInk) {
          if (!inBand) {
            bands++
            inBand = true
          }
          blankRows = 0
        } else if (inBand) {
          blankRows++
          if (blankRows > 2) {
            inBand = false
            blankRows = 0
          }
        }
      }

      return bands
    },
    countRowInk(ink: Uint8Array, width: number, y: number, startX: number, endX: number): number {
      let count = 0
      for (let x = startX; x < endX; x++) {
        if (ink[y * width + x] === 1) count++
      }
      return count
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
      const lineArtTiles = new Uint8Array(tileCount)

      for (let tileY = 0; tileY < tileRows; tileY++) {
        for (let tileX = 0; tileX < tileColumns; tileX++) {
          const xStart = roi.x + tileX * tileSize
          const yStart = roi.y + tileY * tileSize
          const xEnd = Math.min(roi.x + roi.w, xStart + tileSize)
          const yEnd = Math.min(roi.y + roi.h, yStart + tileSize)
          const metrics = this.imageTileMetrics(pixels, width, xStart, yStart, xEnd, yEnd, threshold)
          const index = tileY * tileColumns + tileX
          const colored = metrics.coloredRatio >= 0.055
          const dense = metrics.inkRatio >= 0.24 && metrics.coveredRatio >= 0.20 && metrics.lumaStdDev >= 12
          const textured = metrics.inkRatio >= 0.08 && metrics.coveredRatio >= 0.18 && metrics.lumaStdDev >= 38
          const lineArt = metrics.horizontalRunRatio >= 0.62 || metrics.verticalRunRatio >= 0.62
          const score = this.imageTileScore(metrics, colored, dense, textured, lineArt)
          const strongCandidate = score >= 2
          const weakCandidate = score >= 1.2 && this.hasStrongImageTileNeighbor(tileX, tileY, tileColumns, tileRows, candidates)

          // Monochrome dense tiles are common in CJK glyphs. In the original
          // mode, only let them grow an image region when adjacent evidence is
          // already strong; color remains an immediate image signal.
          const originalCandidate = colored || (textured && score >= 1.8) || (dense && score >= 1.8) || (lineArt && score >= 1.8)
          if (this.reflowAlgorithmMode() === 'koreader' ? strongCandidate || weakCandidate : originalCandidate) candidates[index] = 1
          if (colored) coloredTiles[index] = 1
          if (dense) denseTiles[index] = 1
          if (textured) texturedTiles[index] = 1
          if (lineArt) lineArtTiles[index] = 1
        }
      }

      const regions = this.collectImageRegions(pixels, width, candidates, coloredTiles, denseTiles, texturedTiles, lineArtTiles, tileColumns, tileRows, tileSize, roi, threshold)
      const structuralRegions = this.detectStructuralLineArtRegions(pixels, width, roi, threshold)
      const tightenedRegions = [...regions, ...structuralRegions].flatMap(region =>
        this.splitImageRegion(pixels, width, region, threshold).map(splitRegion =>
          this.trimLowerTextAfterImageGap(
            pixels,
            width,
            this.tightenDenseInkCoreRegion(
              pixels,
              width,
              this.tightenDenseBackgroundRegion(pixels, width, this.tightenLineArtRegion(pixels, width, splitRegion, threshold), threshold),
              threshold,
            ),
            threshold,
          ),
        ),
      )
      const imageRegions = this.mergeImageRegions(tightenedRegions)
        .filter(region => !this.isUnderlinedTextRegion(pixels, width, region, threshold))
        .filter(region => !this.isMergedHorizontalTextRegion(pixels, width, region, threshold))
        .filter(region => !this.isMonochromeTextRegion(pixels, width, region, threshold))
      const expanded = this.expandImageRegions(imageRegions, Math.max(2, Math.round(tileSize * 0.6)), roi, width, height)
      return this.protectImageRegionEdges(pixels, width, height, expanded, threshold, roi)
    },
    imageTileMetrics(
      pixels: Uint8ClampedArray,
      width: number,
      xStart: number,
      yStart: number,
      xEnd: number,
      yEnd: number,
      threshold: number,
    ): {inkRatio: number, coloredRatio: number, coveredRatio: number, lumaStdDev: number, horizontalRunRatio: number, verticalRunRatio: number} {
      let pixelsCount = 0
      let inkPixels = 0
      let coloredPixels = 0
      let coveredPixels = 0
      let lumaSum = 0
      let lumaSquareSum = 0
      const coverageThreshold = Math.min(248, threshold + 42)
      const sampleStep = Math.max(1, Math.floor(Math.sqrt(Math.max(1, (xEnd - xStart) * (yEnd - yStart)) / 220)))
      let longestHorizontalRun = 0
      const verticalColumns = Math.ceil(Math.max(1, xEnd - xStart) / sampleStep)
      const verticalRuns = new Array(verticalColumns).fill(0)
      const longestVerticalRuns = new Array(verticalColumns).fill(0)

      for (let y = yStart; y < yEnd; y += sampleStep) {
        let horizontalRun = 0
        for (let x = xStart; x < xEnd; x += sampleStep) {
          const offset = (y * width + x) * 4
          const alpha = pixels[offset + 3]
          const verticalIndex = Math.floor((x - xStart) / sampleStep)
          if (alpha === 0) {
            horizontalRun = 0
            verticalRuns[verticalIndex] = 0
            continue
          }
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
          if (luma < threshold) {
            horizontalRun += sampleStep
            longestHorizontalRun = Math.max(longestHorizontalRun, horizontalRun)
            verticalRuns[verticalIndex] += sampleStep
            longestVerticalRuns[verticalIndex] = Math.max(longestVerticalRuns[verticalIndex], verticalRuns[verticalIndex])
          } else {
            horizontalRun = 0
            verticalRuns[verticalIndex] = 0
          }
        }
      }

      if (pixelsCount === 0) return {inkRatio: 0, coloredRatio: 0, coveredRatio: 0, lumaStdDev: 0, horizontalRunRatio: 0, verticalRunRatio: 0}
      const mean = lumaSum / pixelsCount
      const variance = Math.max(0, lumaSquareSum / pixelsCount - mean * mean)
      const tileWidth = Math.max(1, xEnd - xStart)
      const tileHeight = Math.max(1, yEnd - yStart)
      return {
        inkRatio: inkPixels / pixelsCount,
        coloredRatio: coloredPixels / pixelsCount,
        coveredRatio: coveredPixels / pixelsCount,
        lumaStdDev: Math.sqrt(variance),
        horizontalRunRatio: longestHorizontalRun / tileWidth,
        verticalRunRatio: Math.max(...longestVerticalRuns) / tileHeight,
      }
    },
    imageTileScore(
      metrics: {inkRatio: number, coloredRatio: number, coveredRatio: number, lumaStdDev: number, horizontalRunRatio: number, verticalRunRatio: number},
      colored: boolean,
      dense: boolean,
      textured: boolean,
      lineArt: boolean,
    ): number {
      let score = 0
      if (colored) score += 2.4
      if (textured) score += 1.8
      if (dense) score += 1.4
      if (lineArt) score += 1.1
      if (metrics.lumaStdDev >= 24) score += 0.35
      if (metrics.coveredRatio >= 0.42) score += 0.2
      const textLikeRuns = metrics.horizontalRunRatio >= 0.30 && metrics.horizontalRunRatio < 0.62 &&
        metrics.verticalRunRatio < 0.42 && metrics.inkRatio < 0.30
      if (textLikeRuns) score -= 0.9
      return score
    },
    hasStrongImageTileNeighbor(tileX: number, tileY: number, tileColumns: number, tileRows: number, candidates: Uint8Array): boolean {
      return this.neighborImageTiles(tileX, tileY, tileColumns, tileRows).some(index => candidates[index] === 1)
    },
    collectImageRegions(
      pixels: Uint8ClampedArray,
      width: number,
      candidates: Uint8Array,
      coloredTiles: Uint8Array,
      denseTiles: Uint8Array,
      texturedTiles: Uint8Array,
      lineArtTiles: Uint8Array,
      tileColumns: number,
      tileRows: number,
      tileSize: number,
      roi: Roi,
      threshold: number,
    ): ImageRegion[] {
      const visited = new Uint8Array(candidates.length)
      const regions = [] as ImageRegion[]
      const lineArtFragments = [] as ImageRegion[]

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
        let componentLineArtTiles = 0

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
          if (lineArtTiles[index]) componentLineArtTiles++

          this.neighborImageTiles(tileX, tileY, tileColumns, tileRows).forEach(next => {
            if (!candidates[next] || visited[next]) return
            visited[next] = 1
            queue.push(next)
          })
        }

        const region = this.imageRegionFromTiles(minTileX, minTileY, maxTileX, maxTileY, tileSize, roi)
        if (this.isLikelyImageRegion(pixels, width, region, roi, componentTiles, componentColoredTiles, componentDenseTiles, componentTexturedTiles, componentLineArtTiles, minTileX, minTileY, maxTileX, maxTileY, threshold)) {
          regions.push(region)
        } else if (componentLineArtTiles > 0) {
          lineArtFragments.push(region)
        }
      }

      return this.mergeImageRegions(this.includeNearbyLineArtFragments(regions, lineArtFragments))
    },
    detectStructuralLineArtRegions(pixels: Uint8ClampedArray, width: number, roi: Roi, threshold: number): ImageRegion[] {
      if (roi.w < 120 || roi.h < 80) return []
      // Compact diagrams beside body text use much shorter box edges than
      // full-width tables. Keep the multi-line cluster requirement below to
      // distinguish them from ordinary glyph strokes and underlines.
      const horizontalLimit = Math.max(48, Math.round(roi.w * 0.045))
      const verticalLimit = Math.max(32, Math.round(roi.h * 0.03))
      const right = roi.x + roi.w
      const bottom = roi.y + roi.h
      const segments = [] as Array<ImageRegion & {horizontal: boolean}>

      for (let y = roi.y; y < bottom; y++) {
        let runStart = -1
        for (let x = roi.x; x < right; x++) {
          if (this.pixelIsInk(pixels, width, x, y, threshold)) {
            if (runStart < 0) runStart = x
          } else if (runStart >= 0) {
            if (x - runStart >= horizontalLimit) segments.push({x: runStart, y, w: x - runStart, h: 1, horizontal: true})
            runStart = -1
          }
        }
        if (runStart >= 0 && right - runStart >= horizontalLimit) segments.push({x: runStart, y, w: right - runStart, h: 1, horizontal: true})
      }

      for (let x = roi.x; x < right; x++) {
        let runStart = -1
        for (let y = roi.y; y < bottom; y++) {
          if (this.pixelIsInk(pixels, width, x, y, threshold)) {
            if (runStart < 0) runStart = y
          } else if (runStart >= 0) {
            if (y - runStart >= verticalLimit) segments.push({x, y: runStart, w: 1, h: y - runStart, horizontal: false})
            runStart = -1
          }
        }
        if (runStart >= 0 && bottom - runStart >= verticalLimit) segments.push({x, y: runStart, w: 1, h: bottom - runStart, horizontal: false})
      }

      if (segments.filter(segment => segment.horizontal).length < 3 || segments.filter(segment => !segment.horizontal).length < 2) return []

      return this.mergeStructuralLineClusters(
        segments
          .slice()
          .sort((a, b) => a.y - b.y || a.x - b.x)
          .reduce((clusters, segment) => {
            const target = clusters.find(cluster => this.imageRegionsTouch(cluster.bounds, segment))
            if (target) {
              target.bounds = this.unionWordBlocks(target.bounds, segment)
              target.horizontalCount += segment.horizontal ? 1 : 0
              target.verticalCount += segment.horizontal ? 0 : 1
            } else {
              clusters.push({
                bounds: {x: segment.x, y: segment.y, w: segment.w, h: segment.h},
                horizontalCount: segment.horizontal ? 1 : 0,
                verticalCount: segment.horizontal ? 0 : 1,
              })
            }
            return clusters
          }, [] as Array<{bounds: ImageRegion, horizontalCount: number, verticalCount: number}>),
      ).filter(cluster => !this.hasAlignedTextRows(pixels, width, cluster.bounds, threshold))
        .map(cluster => cluster.bounds)
    },
    mergeStructuralLineClusters(clusters: Array<{bounds: ImageRegion, horizontalCount: number, verticalCount: number}>): Array<{bounds: ImageRegion, horizontalCount: number, verticalCount: number}> {
      if (clusters.length <= 1) return clusters.filter(cluster => this.isStructuralLineArtCluster(cluster))
      const merged = clusters.map(cluster => ({
        bounds: {...cluster.bounds},
        horizontalCount: cluster.horizontalCount,
        verticalCount: cluster.verticalCount,
      }))
      let changed = true

      while (changed) {
        changed = false
        for (let i = 0; i < merged.length; i++) {
          let mergedPair = false
          for (let j = i + 1; j < merged.length; j++) {
            if (!this.imageRegionsTouch(merged[i].bounds, merged[j].bounds)) continue
            merged[i].bounds = this.unionWordBlocks(merged[i].bounds, merged[j].bounds)
            merged[i].horizontalCount += merged[j].horizontalCount
            merged[i].verticalCount += merged[j].verticalCount
            merged.splice(j, 1)
            changed = true
            mergedPair = true
            break
          }
          if (mergedPair) break
        }
      }

      return merged.filter(cluster => this.isStructuralLineArtCluster(cluster))
    },
    isStructuralLineArtCluster(cluster: {bounds: ImageRegion, horizontalCount: number, verticalCount: number}): boolean {
      return cluster.horizontalCount >= 3 &&
        cluster.verticalCount >= 2 &&
        cluster.bounds.w >= 96 &&
        cluster.bounds.h >= 64
    },
    pixelIsInk(pixels: Uint8ClampedArray, width: number, x: number, y: number, threshold: number): boolean {
      const offset = (y * width + x) * 4
      const alpha = pixels[offset + 3]
      const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
      return alpha !== 0 && luma < threshold
    },
    isColoredPixel(pixels: Uint8ClampedArray, offset: number): boolean {
      if (pixels[offset + 3] === 0) return false
      const max = Math.max(pixels[offset], pixels[offset + 1], pixels[offset + 2])
      const min = Math.min(pixels[offset], pixels[offset + 1], pixels[offset + 2])
      return max - min >= 28 && max > 36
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
      pixels: Uint8ClampedArray,
      width: number,
      region: ImageRegion,
      roi: Roi,
      componentTiles: number,
      componentColoredTiles: number,
      componentDenseTiles: number,
      componentTexturedTiles: number,
      componentLineArtTiles: number,
      minTileX: number,
      minTileY: number,
      maxTileX: number,
      maxTileY: number,
      threshold: number,
    ): boolean {
      const rectTiles = Math.max(1, (maxTileX - minTileX + 1) * (maxTileY - minTileY + 1))
      const fillRatio = componentTiles / rectTiles
      const coloredRatio = componentColoredTiles / Math.max(1, componentTiles)
      const denseRatio = componentDenseTiles / Math.max(1, componentTiles)
      const texturedRatio = componentTexturedTiles / Math.max(1, componentTiles)
      const lineArtRatio = componentLineArtTiles / Math.max(1, componentTiles)
      const roiArea = Math.max(1, roi.w * roi.h)
      const areaRatio = region.w * region.h / roiArea
      const minWidth = Math.max(44, roi.w * 0.08)
      const minHeight = Math.max(36, roi.h * 0.04)
      const spansTextColumn = region.w >= minWidth && region.h >= minHeight
      const colorImage = coloredRatio >= 0.22 && areaRatio >= 0.008 && fillRatio >= 0.16
      const alignedText = this.hasAlignedTextRows(pixels, width, region, threshold)
      const denseImage =
        componentDenseTiles >= 4 &&
        denseRatio >= 0.18 &&
        fillRatio >= 0.12 &&
        areaRatio >= 0.006 &&
        this.hasNeutralImageBackground(pixels, width, region, threshold) &&
        !alignedText
      const texturedImage =
        componentTexturedTiles >= 4 &&
        texturedRatio >= 0.22 &&
        fillRatio >= 0.12 &&
        areaRatio >= 0.006 &&
        this.hasNeutralImageBackground(pixels, width, region, threshold) &&
        !alignedText
      const lineArtImage =
        componentLineArtTiles >= 3 &&
        lineArtRatio >= 0.18 &&
        fillRatio >= 0.08 &&
        areaRatio >= 0.006 &&
        this.hasStructuralLineArt(pixels, width, region, threshold) &&
        !alignedText
      return spansTextColumn && (colorImage || denseImage || texturedImage || lineArtImage)
    },
    hasNeutralImageBackground(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): boolean {
      if (region.w < 80 || region.h < 60) return false
      const pageBackgroundLuma = this.estimateRegionBackgroundLuma(pixels, width, {x: 0, y: 0, w: width, h: Math.floor(pixels.length / 4 / width)})
      if (pageBackgroundLuma < 210) return false
      const effectiveBackgroundLuma = Math.max(pageBackgroundLuma, 245)
      const inkThreshold = this.adaptiveInkThreshold(threshold, effectiveBackgroundLuma)
      const minimumRowCoverage = Math.max(8, Math.round(region.w * 0.25))
      const minimumColumnCoverage = Math.max(8, Math.round(region.h * 0.25))
      const rowBand = this.detectIndexBands(region.y, region.y + region.h, y => {
        let covered = 0
        for (let x = region.x; x < region.x + region.w; x++) {
          if (this.isNeutralImageBackgroundPixel(pixels, width, x, y, inkThreshold, effectiveBackgroundLuma)) covered++
        }
        return covered >= minimumRowCoverage
      }).sort((a, b) => (b.end - b.start) - (a.end - a.start))[0]
      const columnBand = this.detectIndexBands(region.x, region.x + region.w, x => {
        let covered = 0
        for (let y = region.y; y < region.y + region.h; y++) {
          if (this.isNeutralImageBackgroundPixel(pixels, width, x, y, inkThreshold, effectiveBackgroundLuma)) covered++
        }
        return covered >= minimumColumnCoverage
      }).sort((a, b) => (b.end - b.start) - (a.end - a.start))[0]

      return !!rowBand &&
        !!columnBand &&
        rowBand.end - rowBand.start >= region.h * 0.25 &&
        columnBand.end - columnBand.start >= region.w * 0.25
    },
    hasStructuralLineArt(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): boolean {
      const horizontalLimit = Math.max(96, Math.round(region.w * 0.22))
      const verticalLimit = Math.max(64, Math.round(region.h * 0.22))
      const right = region.x + region.w
      const bottom = region.y + region.h
      let hasLongHorizontal = false
      let hasLongVertical = false

      for (let y = region.y; y < bottom; y++) {
        let run = 0
        for (let x = region.x; x < right; x++) {
          const offset = (y * width + x) * 4
          const alpha = pixels[offset + 3]
          const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
          if (alpha !== 0 && luma < threshold) {
            run++
            if (run >= horizontalLimit) {
              hasLongHorizontal = true
              break
            }
          } else {
            run = 0
          }
        }
        if (hasLongHorizontal) break
      }

      for (let x = region.x; x < right; x++) {
        let run = 0
        for (let y = region.y; y < bottom; y++) {
          const offset = (y * width + x) * 4
          const alpha = pixels[offset + 3]
          const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
          if (alpha !== 0 && luma < threshold) {
            run++
            if (run >= verticalLimit) {
              hasLongVertical = true
              break
            }
          } else {
            run = 0
          }
        }
        if (hasLongVertical) break
      }

      return hasLongHorizontal && hasLongVertical
    },
    isUnderlinedTextRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): boolean {
      const imageHeight = Math.floor(pixels.length / 4 / width)
      const contextPaddingX = Math.max(48, Math.min(320, region.w))
      const contextX = Math.max(0, region.x - contextPaddingX)
      const contextRight = Math.min(width, region.x + region.w + contextPaddingX)
      const contextBottom = Math.min(imageHeight, region.y + region.h + Math.max(12, Math.round(region.h * 0.35)))
      const analysisRegion = {x: contextX, y: region.y, w: contextRight - contextX, h: contextBottom - region.y}
      if (analysisRegion.w < 120 || analysisRegion.h < 40 || analysisRegion.w < analysisRegion.h * 2) return false
      const backgroundLuma = this.estimateRegionBackgroundLuma(pixels, width, analysisRegion)
      if (backgroundLuma < 210) return false
      const inkThreshold = this.adaptiveInkThreshold(threshold, backgroundLuma)
      const right = analysisRegion.x + analysisRegion.w
      const bottom = analysisRegion.y + analysisRegion.h
      const longRun = Math.max(96, Math.round(region.w * 0.40))
      const maximumRunGap = Math.max(2, Math.min(6, Math.round(region.w * 0.004)))
      const minimumRunInk = Math.max(72, Math.round(longRun * 0.70))
      const ruleBands = this.detectIndexBands(analysisRegion.y, bottom, y => {
        let runSpan = 0
        let runInk = 0
        let runGap = 0
        for (let x = analysisRegion.x; x < right; x++) {
          if (this.pixelIsInk(pixels, width, x, y, inkThreshold)) {
            runSpan++
            runInk++
            runGap = 0
          } else if (runSpan > 0) {
            runGap++
            if (runGap <= maximumRunGap) {
              runSpan++
            } else {
              runSpan = 0
              runInk = 0
              runGap = 0
            }
          }
          if (runSpan - runGap >= longRun && runInk >= minimumRunInk) return true
        }
        return false
      })
      if (ruleBands.length !== 1) return false

      const rule = ruleBands[0]
      const ruleThickness = rule.end - rule.start
      const ruleCenter = (rule.start + rule.end) / 2
      if (ruleThickness > Math.max(8, Math.round(analysisRegion.h * 0.10))) return false
      if (ruleCenter < analysisRegion.y + analysisRegion.h * 0.20 || ruleCenter > analysisRegion.y + analysisRegion.h * 0.96) return false

      const textHeight = rule.start - analysisRegion.y
      if (textHeight < Math.max(16, analysisRegion.h * 0.18)) return false
      let textInk = 0
      let longestVerticalRun = 0
      const textColumnBands = this.detectIndexBands(analysisRegion.x, right, x => {
        let columnInk = 0
        let run = 0
        for (let y = analysisRegion.y; y < rule.start; y++) {
          if (this.pixelIsInk(pixels, width, x, y, inkThreshold)) {
            columnInk++
            textInk++
            run++
            longestVerticalRun = Math.max(longestVerticalRun, run)
          } else {
            run = 0
          }
        }
        return columnInk >= Math.max(2, Math.round(textHeight * 0.08))
      }).filter(band => band.end - band.start >= 2 && band.end - band.start <= analysisRegion.w * 0.35)

      if (textColumnBands.length < 3) return false
      if (longestVerticalRun >= Math.max(64, Math.round(analysisRegion.h * 0.75))) return false
      const textCoverage = textInk / Math.max(1, analysisRegion.w * textHeight)
      return textCoverage >= 0.01 && textCoverage <= 0.58
    },
    tightenLineArtRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): ImageRegion {
      if (region.w < 120 || region.h < 80) return region
      const horizontalLimit = Math.max(72, Math.round(region.w * 0.16))
      const verticalLimit = Math.max(48, Math.round(region.h * 0.16))
      const right = region.x + region.w
      const bottom = region.y + region.h
      let left = right
      let top = bottom
      let lineRight = region.x - 1
      let lineBottom = region.y - 1
      let horizontalSegments = 0
      let verticalSegments = 0

      for (let y = region.y; y < bottom; y++) {
        let runStart = -1
        for (let x = region.x; x < right; x++) {
          if (this.pixelIsInk(pixels, width, x, y, threshold)) {
            if (runStart < 0) runStart = x
          } else if (runStart >= 0) {
            if (x - runStart >= horizontalLimit) {
              left = Math.min(left, runStart)
              top = Math.min(top, y)
              lineRight = Math.max(lineRight, x)
              lineBottom = Math.max(lineBottom, y + 1)
              horizontalSegments++
            }
            runStart = -1
          }
        }
        if (runStart >= 0 && right - runStart >= horizontalLimit) {
          left = Math.min(left, runStart)
          top = Math.min(top, y)
          lineRight = Math.max(lineRight, right)
          lineBottom = Math.max(lineBottom, y + 1)
          horizontalSegments++
        }
      }

      for (let x = region.x; x < right; x++) {
        let runStart = -1
        for (let y = region.y; y < bottom; y++) {
          if (this.pixelIsInk(pixels, width, x, y, threshold)) {
            if (runStart < 0) runStart = y
          } else if (runStart >= 0) {
            if (y - runStart >= verticalLimit) {
              left = Math.min(left, x)
              top = Math.min(top, runStart)
              lineRight = Math.max(lineRight, x + 1)
              lineBottom = Math.max(lineBottom, y)
              verticalSegments++
            }
            runStart = -1
          }
        }
        if (runStart >= 0 && bottom - runStart >= verticalLimit) {
          left = Math.min(left, x)
          top = Math.min(top, runStart)
          lineRight = Math.max(lineRight, x + 1)
          lineBottom = Math.max(lineBottom, bottom)
          verticalSegments++
        }
      }

      if (horizontalSegments < 2 || verticalSegments < 2 || lineRight < left || lineBottom < top) return region

      const paddingX = Math.max(18, Math.round(region.w * 0.08))
      const paddingY = Math.max(14, Math.round(region.h * 0.06))
      const x = Math.max(region.x, left - paddingX)
      const y = Math.max(region.y, top - paddingY)
      const tightenedRight = Math.min(right, lineRight + paddingX)
      const tightenedBottom = Math.min(bottom, lineBottom + paddingY)
      const tightened = {x, y, w: Math.max(1, tightenedRight - x), h: Math.max(1, tightenedBottom - y)}

      return tightened.w * tightened.h < region.w * region.h * 0.92 ? tightened : region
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
      const colorRegions = bands
        .map(band => this.colorBoundsInBand(pixels, width, region, band, stepX, paddingX, paddingY))
        .filter((colorRegion): colorRegion is ImageRegion =>
          !!colorRegion &&
          colorRegion.w >= Math.max(72, region.w * 0.20) &&
          colorRegion.h >= Math.max(36, region.h * 0.08) &&
          colorRegion.w * colorRegion.h >= region.w * region.h * 0.025 &&
          this.colorCoverage(pixels, width, colorRegion, stepX) >= 0.22,
        )

      return colorRegions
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
        .map(denseRegion => denseRegion ? this.tightenDenseBackgroundRegion(pixels, width, denseRegion, threshold) : denseRegion)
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
    tightenDenseBackgroundRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): ImageRegion {
      if (region.w < 80 || region.h < 60) return region

      const pageBackgroundLuma = this.estimateRegionBackgroundLuma(pixels, width, {x: 0, y: 0, w: width, h: Math.floor(pixels.length / 4 / width)})
      if (pageBackgroundLuma < 210) return region
      const effectiveBackgroundLuma = Math.max(pageBackgroundLuma, 245)
      const inkThreshold = this.adaptiveInkThreshold(threshold, effectiveBackgroundLuma)
      const minimumRowCoverage = Math.max(8, Math.round(region.w * 0.34))
      const minimumColumnCoverage = Math.max(8, Math.round(region.h * 0.34))
      const rowBands = this.detectIndexBands(region.y, region.y + region.h, y => {
        let covered = 0
        for (let x = region.x; x < region.x + region.w; x++) {
          if (this.isNeutralImageBackgroundPixel(pixels, width, x, y, inkThreshold, effectiveBackgroundLuma)) covered++
        }
        return covered >= minimumRowCoverage
      })
      const columnBands = this.detectIndexBands(region.x, region.x + region.w, x => {
        let covered = 0
        for (let y = region.y; y < region.y + region.h; y++) {
          if (this.isNeutralImageBackgroundPixel(pixels, width, x, y, inkThreshold, effectiveBackgroundLuma)) covered++
        }
        return covered >= minimumColumnCoverage
      })
      const rowBand = rowBands.slice().sort((a, b) => (b.end - b.start) - (a.end - a.start))[0]
      const columnBand = columnBands.slice().sort((a, b) => (b.end - b.start) - (a.end - a.start))[0]
      if (!rowBand || !columnBand) return region
      if (rowBand.end - rowBand.start < region.h * 0.35 || columnBand.end - columnBand.start < region.w * 0.35) return region

      const padding = Math.max(3, Math.min(10, Math.round(Math.min(region.w, region.h) * 0.025)))
      const x = Math.max(region.x, columnBand.start - padding)
      const y = Math.max(region.y, rowBand.start - padding)
      const right = Math.min(region.x + region.w, columnBand.end + padding)
      const bottom = Math.min(region.y + region.h, rowBand.end + padding)
      const tightened = {x, y, w: Math.max(1, right - x), h: Math.max(1, bottom - y)}

      return tightened.w * tightened.h < region.w * region.h * 0.96 ? tightened : region
    },
    adaptiveInkThreshold(threshold: number, backgroundLuma: number): number {
      if (backgroundLuma < 128) {
        const delta = Math.max(16, 255 - threshold)
        const gap = Math.max(12, Math.min(30, Math.round((128 - backgroundLuma) * 0.15 + 12)))
        return this.clampNumber(Math.min(240, Math.max(backgroundLuma + gap, backgroundLuma + delta)), 30, 220, threshold)
      }
      const gap = Math.max(12, Math.min(28, Math.round(backgroundLuma * 0.10)))
      const shift = Math.round((backgroundLuma - 128) * 0.15)
      return this.clampNumber(Math.min(threshold + shift, backgroundLuma - gap), 50, 230, threshold)
    },
    isNeutralImageBackgroundPixel(
      pixels: Uint8ClampedArray,
      width: number,
      x: number,
      y: number,
      inkThreshold: number,
      pageBackgroundLuma: number,
    ): boolean {
      const offset = (y * width + x) * 4
      if (pixels[offset + 3] === 0) return false
      const max = Math.max(pixels[offset], pixels[offset + 1], pixels[offset + 2])
      const min = Math.min(pixels[offset], pixels[offset + 1], pixels[offset + 2])
      const luma = this.pixelLuma(pixels, offset)
      return max - min <= 18 &&
        luma > inkThreshold + 8 &&
        luma <= pageBackgroundLuma - 8
    },
    tightenDenseInkCoreRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): ImageRegion {
      if (region.w < 80 || region.h < 60) return region

      const inkThreshold = this.adaptiveInkThreshold(threshold, this.estimateRegionBackgroundLuma(pixels, width, region))
      const minimumRowInk = Math.max(12, Math.round(region.w * 0.22))
      const minimumColumnInk = Math.max(12, Math.round(region.h * 0.18))
      const rowBand = this.detectIndexBands(region.y, region.y + region.h, y => {
        let count = 0
        for (let x = region.x; x < region.x + region.w; x++) {
          if (this.pixelIsInk(pixels, width, x, y, inkThreshold)) count++
        }
        return count >= minimumRowInk
      }).sort((a, b) => (b.end - b.start) - (a.end - a.start))[0]
      const columnBand = this.detectIndexBands(region.x, region.x + region.w, x => {
        let count = 0
        for (let y = region.y; y < region.y + region.h; y++) {
          if (this.pixelIsInk(pixels, width, x, y, inkThreshold)) count++
        }
        return count >= minimumColumnInk
      }).sort((a, b) => (b.end - b.start) - (a.end - a.start))[0]
      if (!rowBand || !columnBand) return region
      if (rowBand.end - rowBand.start < region.h * 0.28 || columnBand.end - columnBand.start < region.w * 0.28) return region

      const paddingX = Math.max(8, Math.round(region.w * 0.06))
      const paddingY = Math.max(8, Math.round(region.h * 0.06))
      const x = Math.max(region.x, columnBand.start - paddingX)
      const y = Math.max(region.y, rowBand.start - paddingY)
      const right = Math.min(region.x + region.w, columnBand.end + paddingX)
      const bottom = Math.min(region.y + region.h, rowBand.end + paddingY)
      const tightened = {x, y, w: Math.max(1, right - x), h: Math.max(1, bottom - y)}

      return tightened.w * tightened.h < region.w * region.h * 0.90 ? tightened : region
    },
    trimLowerTextAfterImageGap(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): ImageRegion {
      if (region.w < 80 || region.h < 90) return region

      const inkThreshold = this.adaptiveInkThreshold(threshold, this.estimateRegionBackgroundLuma(pixels, width, region))
      const rowInk = new Array(region.h).fill(0)
      for (let y = region.y; y < region.y + region.h; y++) {
        let count = 0
        for (let x = region.x; x < region.x + region.w; x++) {
          if (this.pixelIsInk(pixels, width, x, y, inkThreshold)) count++
        }
        rowInk[y - region.y] = count
      }

      const denseThreshold = Math.max(12, Math.round(region.w * 0.16))
      const blankThreshold = Math.max(2, Math.round(region.w * 0.025))
      const minimumDenseRun = Math.max(4, Math.round(region.h * 0.05))
      const denseBand = this.detectIndexBands(0, region.h, y => rowInk[y] >= denseThreshold)
        .find(band => band.end - band.start >= minimumDenseRun)
      if (!denseBand || denseBand.end < region.h * 0.30 || denseBand.end > region.h * 0.82) return region

      const minBlankRun = Math.max(6, Math.round(region.h * 0.035))
      let blankStart = -1
      let blankRun = 0
      for (let index = denseBand.end; index < region.h; index++) {
        if (rowInk[index] <= blankThreshold) {
          if (blankStart < 0) blankStart = index
          blankRun++
          if (blankRun >= minBlankRun) {
            const trimAt = region.y + blankStart
            const hasLowerInk = rowInk.slice(index + 1).some(count => count > blankThreshold)
            if (hasLowerInk && trimAt - region.y >= region.h * 0.35) {
              return {...region, h: Math.max(1, trimAt - region.y)}
            }
          }
        } else {
          blankStart = -1
          blankRun = 0
        }
      }

      return region
    },
    detectIndexBands(start: number, end: number, hasContent: (index: number) => boolean): Array<{start: number, end: number}> {
      const bands = [] as Array<{start: number, end: number}>
      let bandStart = -1
      let lastContent = -1
      for (let index = start; index < end; index++) {
        if (hasContent(index)) {
          if (bandStart < 0) bandStart = index
          lastContent = index
        } else if (bandStart >= 0 && index - lastContent > 1) {
          bands.push({start: bandStart, end: lastContent + 1})
          bandStart = -1
        }
      }
      if (bandStart >= 0) bands.push({start: bandStart, end: lastContent + 1})
      return bands
    },
    estimateRegionBackgroundLuma(pixels: Uint8ClampedArray, width: number, region: ImageRegion): number {
      const bins = new Array(32).fill(0)
      const sums = new Array(32).fill(0)
      const pixelsCount = Math.max(1, region.w * region.h)
      const step = Math.max(1, Math.round(Math.sqrt(pixelsCount / 12000)))
      for (let y = region.y; y < region.y + region.h; y += step) {
        for (let x = region.x; x < region.x + region.w; x += step) {
          const offset = (y * width + x) * 4
          if (pixels[offset + 3] === 0) continue
          const luma = this.pixelLuma(pixels, offset)
          const bin = this.clampNumber(Math.floor(luma / 8), 0, bins.length - 1, 0)
          bins[bin]++
          sums[bin] += luma
        }
      }
      let bestBin = 0
      bins.forEach((count, index) => {
        if (count > bins[bestBin]) bestBin = index
      })
      return bins[bestBin] > 0 ? sums[bestBin] / bins[bestBin] : 255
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
    isMonochromeTextRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): boolean {
      const stepX = Math.max(1, Math.round(region.w / 700))
      return this.colorCoverage(pixels, width, region, stepX) < 0.06 && this.hasAlignedTextRows(pixels, width, region, threshold)
    },
    isMergedHorizontalTextRegion(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): boolean {
      if (region.w < region.h * 2.2) return false
      const stepX = Math.max(1, Math.round(region.w / 700))
      return this.colorCoverage(pixels, width, region, stepX) < 0.06 && this.hasAlignedTextRows(pixels, width, region, threshold)
    },
    hasAlignedTextRows(pixels: Uint8ClampedArray, width: number, region: ImageRegion, threshold: number): boolean {
      if (region.w < 32 || region.h < 24) return false
      const horizontalLimit = Math.max(96, Math.round(region.w * 0.22))
      const minimumRowInk = Math.max(2, Math.round(region.w * 0.015))
      const maximumTextLineHeight = Math.max(8, Math.round(region.h * 0.12))
      const rowBands = [] as Array<{start: number, end: number}>
      let bandStart = -1
      let lastInk = -1
      const bottom = region.y + region.h
      const right = region.x + region.w

      for (let y = region.y; y < bottom; y++) {
        let inkCount = 0
        let run = 0
        let longestRun = 0
        for (let x = region.x; x < right; x++) {
          const offset = (y * width + x) * 4
          const alpha = pixels[offset + 3]
          const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
          if (alpha !== 0 && luma < threshold) {
            inkCount++
            run++
            longestRun = Math.max(longestRun, run)
          } else {
            run = 0
          }
        }

        if (inkCount >= minimumRowInk && longestRun < horizontalLimit * 0.65) {
          if (bandStart < 0) bandStart = y
          lastInk = y
        } else if (bandStart >= 0 && y - lastInk > 1) {
          rowBands.push({start: bandStart, end: lastInk + 1})
          bandStart = -1
        }
      }

      if (bandStart >= 0) rowBands.push({start: bandStart, end: lastInk + 1})

      const singleLineRows = rowBands
        .filter(band => band.end - band.start >= Math.max(8, region.h * 0.18) && band.end - band.start <= region.h * 0.78)
        .map(band => this.alignedTextRowBounds(pixels, width, region, band, threshold))
        .filter((row): row is {left: number, right: number, height: number} => !!row && row.right - row.left >= region.w * 0.55)
      if (region.w >= region.h * 3 && singleLineRows.length === 1) return true

      const relaxedMaximumTextLineHeight = Math.max(maximumTextLineHeight, Math.min(region.h * 0.45, Math.max(24, region.w * 0.08)))
      const relaxedRows = rowBands
        .filter(band => band.end - band.start >= Math.max(8, Math.round(region.h * 0.08)) && band.end - band.start <= relaxedMaximumTextLineHeight)
        .map(band => this.alignedTextRowBounds(pixels, width, region, band, threshold))
        .filter((row): row is {left: number, right: number, height: number} => !!row && row.right - row.left >= region.w * 0.35)
      if (relaxedRows.length >= 2) {
        const medianLeft = this.medianNumber(relaxedRows.map(row => row.left))
        const medianRight = this.medianNumber(relaxedRows.map(row => row.right))
        const medianHeight = this.medianNumber(relaxedRows.map(row => row.height))
        const leftTolerance = Math.max(8, region.w * 0.06)
        const rightTolerance = Math.max(12, region.w * 0.10)
        const heightTolerance = Math.max(4, medianHeight * 0.45)
        const alignedRows = relaxedRows.filter(row =>
          Math.abs(row.left - medianLeft) <= leftTolerance &&
          Math.abs(row.right - medianRight) <= rightTolerance &&
          Math.abs(row.height - medianHeight) <= heightTolerance,
        )
        if (alignedRows.length >= Math.max(2, Math.ceil(relaxedRows.length * 0.65))) return true
      }

      const rows = rowBands
        .filter(band => band.end - band.start >= 2 && band.end - band.start <= maximumTextLineHeight)
        .map(band => this.alignedTextRowBounds(pixels, width, region, band, threshold))
        .filter((row): row is {left: number, right: number} => !!row && row.right - row.left >= region.w * 0.35)

      if (rows.length < 4) return false

      const medianLeft = this.medianNumber(rows.map(row => row.left))
      const medianRight = this.medianNumber(rows.map(row => row.right))
      const leftTolerance = Math.max(8, region.w * 0.06)
      const rightTolerance = Math.max(12, region.w * 0.10)
      const alignedRows = rows.filter(row =>
        Math.abs(row.left - medianLeft) <= leftTolerance &&
        Math.abs(row.right - medianRight) <= rightTolerance,
      )

      return alignedRows.length >= Math.max(4, Math.ceil(rows.length * 0.65))
    },
    alignedTextRowBounds(
      pixels: Uint8ClampedArray,
      width: number,
      region: ImageRegion,
      band: {start: number, end: number},
      threshold: number,
    ): {left: number, right: number, height: number} | undefined {
      let left = region.x + region.w
      let right = region.x - 1

      for (let y = band.start; y < band.end; y++) {
        for (let x = region.x; x < region.x + region.w; x++) {
          const offset = (y * width + x) * 4
          const alpha = pixels[offset + 3]
          const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
          if (alpha === 0 || luma >= threshold) continue
          left = Math.min(left, x)
          right = Math.max(right, x)
        }
      }

      if (right < left) return undefined
      return {left, right: right + 1, height: band.end - band.start}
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
            const union = this.unionWordBlocks(target, region)
            target.x = union.x
            target.y = union.y
            target.w = union.w
            target.h = union.h
          } else {
            merged.push({...region})
          }
        })

      return merged
    },
    includeNearbyLineArtFragments(regions: ImageRegion[], fragments: ImageRegion[]): ImageRegion[] {
      if (regions.length === 0 || fragments.length === 0) return regions
      const merged = regions.map(region => ({...region}))

      fragments
        .slice()
        .sort((a, b) => a.y - b.y || a.x - b.x)
        .forEach(fragment => {
          const target = merged.find(region => this.imageRegionsTouch(region, fragment))
          if (!target) return
          const union = this.unionWordBlocks(target, fragment)
          target.x = union.x
          target.y = union.y
          target.w = union.w
          target.h = union.h
        })

      return merged
    },
    imageRegionsTouch(a: ImageRegion, b: ImageRegion): boolean {
      if (this.reflowAlgorithmMode() !== 'koreader') {
        const gap = Math.max(8, Math.min(120, Math.round(Math.max(a.w, b.w, a.h, b.h) * 0.20)))
        const horizontalGap = this.horizontalBlockGap(a, b)
        const verticalGap = this.verticalBlockGap(a, b)
        const horizontalAligned = this.horizontalOverlap(a, b) >= Math.min(a.w, b.w) * 0.18
        const verticalAligned = this.verticalOverlap(a, b) >= Math.min(a.h, b.h) * 0.18
        const nearCorner = horizontalGap <= gap / 2 && verticalGap <= gap / 2
        return (verticalGap <= gap && horizontalAligned) ||
          (horizontalGap <= gap && verticalAligned) ||
          nearCorner
      }
      const gap = Math.max(4, Math.min(48, Math.round(Math.max(a.w, b.w, a.h, b.h) * 0.08)))
      const horizontalGap = this.horizontalBlockGap(a, b)
      const verticalGap = this.verticalBlockGap(a, b)
      const horizontalAligned = this.horizontalOverlap(a, b) >= Math.min(a.w, b.w) * 0.30
      const verticalAligned = this.verticalOverlap(a, b) >= Math.min(a.h, b.h) * 0.30
      return (verticalGap <= gap && horizontalAligned) ||
        (horizontalGap <= gap && verticalAligned)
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
    protectImageRegionEdges(pixels: Uint8ClampedArray, width: number, height: number, regions: ImageRegion[], threshold: number, roi: Roi): ImageRegion[] {
      if (regions.length === 0) return regions
      const bounds = this.clampRoi(roi, width, height)
      const maxExtension = Math.max(8, Math.min(96, Math.floor(Math.min(bounds.w, bounds.h) / 40)))
      const protectedRegions = regions.map(region => {
        let current = this.clampRoi(region, width, height)
        for (let pass = 0; pass < maxExtension; pass++) {
          let changed = false
          if (current.y > bounds.y && this.edgeBridgeCount(pixels, width, height, current, 0, threshold) >= this.edgeBridgeThreshold(current.w)) {
            current = {...current, y: current.y - 1, h: current.h + 1}
            changed = true
          }
          if (current.y + current.h < bounds.y + bounds.h && this.edgeBridgeCount(pixels, width, height, current, 1, threshold) >= this.edgeBridgeThreshold(current.w)) {
            current = {...current, h: current.h + 1}
            changed = true
          }
          if (current.x > bounds.x && this.edgeBridgeCount(pixels, width, height, current, 2, threshold) >= this.edgeBridgeThreshold(current.h)) {
            current = {...current, x: current.x - 1, w: current.w + 1}
            changed = true
          }
          if (current.x + current.w < bounds.x + bounds.w && this.edgeBridgeCount(pixels, width, height, current, 3, threshold) >= this.edgeBridgeThreshold(current.h)) {
            current = {...current, w: current.w + 1}
            changed = true
          }
          if (!changed) break
        }
        return current
      })
      return this.mergeImageRegions(protectedRegions)
    },
    edgeBridgeThreshold(span: number): number {
      return Math.max(3, Math.min(24, Math.floor(span / 60)))
    },
    edgeBridgeCount(pixels: Uint8ClampedArray, width: number, height: number, region: ImageRegion, side: number, threshold: number): number {
      let count = 0
      if (side === 0 || side === 1) {
        const y = side === 0 ? region.y : region.y + region.h - 1
        const outsideY = side === 0 ? y - 1 : y + 1
        if (outsideY < 0 || outsideY >= height) return 0
        for (let x = region.x; x < region.x + region.w; x++) {
          if (this.hasInkNear(pixels, width, height, x, y, true, threshold) && this.hasInkNear(pixels, width, height, x, outsideY, true, threshold)) count++
        }
      } else {
        const x = side === 2 ? region.x : region.x + region.w - 1
        const outsideX = side === 2 ? x - 1 : x + 1
        if (outsideX < 0 || outsideX >= width) return 0
        for (let y = region.y; y < region.y + region.h; y++) {
          if (this.hasInkNear(pixels, width, height, x, y, false, threshold) && this.hasInkNear(pixels, width, height, outsideX, y, false, threshold)) count++
        }
      }
      return count
    },
    hasInkNear(pixels: Uint8ClampedArray, width: number, height: number, x: number, y: number, horizontal: boolean, threshold: number): boolean {
      for (let offset = -1; offset <= 1; offset++) {
        const sampleX = horizontal ? x + offset : x
        const sampleY = horizontal ? y : y + offset
        if (sampleX < 0 || sampleX >= width || sampleY < 0 || sampleY >= height) continue
        const index = (sampleY * width + sampleX) * 4
        if (pixels[index + 3] === 0) continue
        const luma = 0.299 * pixels[index] + 0.587 * pixels[index + 1] + 0.114 * pixels[index + 2]
        if (luma < threshold) return true
      }
      return false
    },
    isInsideImageRegion(x: number, y: number, regions: ImageRegion[]): boolean {
      return regions.some(region => x >= region.x && x < region.x + region.w && y >= region.y && y < region.y + region.h)
    },
    buildDetectionInkMap(pixels: Uint8ClampedArray, width: number, height: number, threshold: number): Uint8Array {
      const ink = new Uint8Array(width * height)
      const backgroundLuma = this.estimateSliceBackgroundLuma(pixels, width, height)
      const effectiveThreshold = this.adaptiveInkThreshold(threshold, backgroundLuma)
      const isDark = backgroundLuma < 128
      for (let i = 0; i < width * height; i++) {
        const offset = i * 4
        if (pixels[offset + 3] === 0) continue
        const luma = 0.299 * pixels[offset] + 0.587 * pixels[offset + 1] + 0.114 * pixels[offset + 2]
        if (isDark ? luma > effectiveThreshold : luma < effectiveThreshold) ink[i] = 1
      }

      if (this.reflowAlgorithmMode() === 'koreader') return ink

      const radius = this.detectionStrokeRadius()
      if (radius <= 0) return ink

      const expanded = new Uint8Array(ink)
      for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
          const i = y * width + x
          if (!ink[i]) continue
          for (let dy = -radius; dy <= radius; dy++) {
            const ny = y + dy
            if (ny < 0 || ny >= height) continue
            for (let dx = -radius; dx <= radius; dx++) {
              const nx = x + dx
              if (nx < 0 || nx >= width) continue
              expanded[ny * width + nx] = 1
            }
          }
        }
      }

      return expanded
    },
    detectionStrokeRadius(): number {
      const strength = this.clampNumber(this.options.strokeStrength, 0.1, 3, 0.1)
      if (strength >= 2) return 2
      return strength >= 0.8 ? 1 : 0
    },
    detectRoi(isInk: (x: number, y: number) => boolean, width: number, height: number, cropRoi?: Roi): Roi {
      if (cropRoi) return this.clampRoi(cropRoi, width, height)

      let roi = this.manualRoi(width, height)
      const manualCrop = this.options.marginTop || this.options.marginRight || this.options.marginBottom || this.options.marginLeft
      if (manualCrop) return roi
      if (this.options.autoCropBorder === false) return roi

      const rowInkDensity = new Array(height).fill(0)
      for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
          if (isInk(x, y)) rowInkDensity[y]++
        }
      }

      const topLimit = Math.floor(height * 0.15)
      let bestTopSplit = 0
      let whiteRows = 0
      let maxTopGap = 0
      for (let y = 5; y < topLimit; y++) {
        if (rowInkDensity[y] <= 1) {
          whiteRows++
          if (whiteRows > maxTopGap) {
            maxTopGap = whiteRows
            bestTopSplit = y
          }
        } else {
          whiteRows = 0
        }
      }
      if (bestTopSplit > 10 && maxTopGap > 4) roi.y = bestTopSplit + 2

      const bottomLimit = Math.floor(height * 0.85)
      let bestBottomSplit = height
      whiteRows = 0
      let maxBottomGap = 0
      for (let y = height - 6; y > bottomLimit; y--) {
        if (rowInkDensity[y] <= 1) {
          whiteRows++
          if (whiteRows > maxBottomGap) {
            maxBottomGap = whiteRows
            bestBottomSplit = y - whiteRows
          }
        } else {
          whiteRows = 0
        }
      }
      if (bestBottomSplit < height - 10 && maxBottomGap > 4) roi.h = bestBottomSplit - roi.y - 2

      const sideLimit = Math.floor(width * 0.06)
      for (let x = 0; x < sideLimit; x++) {
        let ink = 0
        for (let y = roi.y; y < roi.y + roi.h; y++) {
          if (isInk(x, y)) ink++
        }
        if (ink > 0) roi.x = x + 1
      }
      for (let x = width - 1; x > width - sideLimit; x--) {
        let ink = 0
        for (let y = roi.y; y < roi.y + roi.h; y++) {
          if (isInk(x, y)) ink++
        }
        if (ink > 0) roi.w = x - roi.x
      }

      if (roi.w <= 10 || roi.h <= 10) roi = {x: 0, y: 0, w: width, h: height}
      return roi
    },
    reflowCropRois(): Array<Roi | undefined> {
      const rois = this.currentReflowCropRois(this.pageParity).filter((roi): roi is Roi => !!roi)
      return rois.length > 0 ? rois : [undefined]
    },
    currentReflowCropRois(parity: PageParity): Array<Roi | undefined> {
      const rois = this.effectiveCropRois(parity).slice(0, this.cropRegionCount)
      if (parity === this.pageParity && this.draftRoi && this.draftRoi.w > MIN_CROP_SIZE && this.draftRoi.h > MIN_CROP_SIZE) {
        rois[this.activeCropRegion] = this.draftRoi
      }
      const activeStoredRoi = this.cropRoisByParity[parity]?.[this.activeCropRegion]
      if (
        parity === this.pageParity &&
        !this.draftRoi &&
        activeStoredRoi &&
        this.explicitCropRoisByParity[parity]?.[this.activeCropRegion]
      ) {
        rois[this.activeCropRegion] = activeStoredRoi
      }
      return this.adjustOverlappingCropRois(rois)
    },
    joinRegionReflowItems(regionItems: ReflowItem[][]): ReflowItem[] {
      const rendered = [] as ReflowItem[]
      regionItems.forEach(items => {
        if (items.length === 0) return
        if (rendered.length > 0) rendered.push({type: 'break'})
        rendered.push(...items)
      })
      return rendered
    },
    syncCropRoisFromOptions() {
      const rois = this.options.cropRoisByParity || {}
      const odd = this.normalizedStoredRegions(rois, 'odd')
      const even = this.normalizedStoredRegions(rois, 'even')
      const oddExplicit = this.normalizedStoredExplicitRegions(rois, 'odd', odd)
      const evenExplicit = this.normalizedStoredExplicitRegions(rois, 'even', even)
      this.cropRegionCount = this.normalizedCropRegionCount((rois as any).regionCount)
      if (this.activeCropRegion >= this.cropRegionCount) this.activeCropRegion = this.cropRegionCount - 1
      this.$set(this.cropRoisByParity, 'odd', odd)
      this.$set(this.cropRoisByParity, 'even', even)
      this.$set(this.explicitCropRoisByParity, 'odd', oddExplicit)
      this.$set(this.explicitCropRoisByParity, 'even', evenExplicit)
    },
    syncManualImageRoisFromOptions() {
      const value = this.options.manualImageRoisByPage || {}
      this.manualImageRegionCount = this.normalizedCropRegionCount(value.regionCount)
      if (this.activeManualImageRegion >= this.manualImageRegionCount) this.activeManualImageRegion = this.manualImageRegionCount - 1
      const pages = value.pages || {}
      const normalized = {} as Record<string, Array<Roi | undefined>>
      Object.keys(pages).forEach(page => {
        const regions = pages[page] || []
        normalized[page] = Array.from({length: MAX_CROP_REGIONS}, (_, index) => this.normalizedStoredRoi(regions[index]))
      })
      this.manualImageRoisByPage = normalized
    },
    syncDeskewAnalysisRoisFromOptions() {
      const value = this.options.deskewAnalysisRoisByParity || {}
      this.$set(this.deskewAnalysisRoisByParity, 'odd', this.normalizedStoredRoi(value.odd))
      this.$set(this.deskewAnalysisRoisByParity, 'even', this.normalizedStoredRoi(value.even))
    },
    normalizedCropRegionCount(value: any): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 2
      return Math.max(1, Math.min(MAX_CROP_REGIONS, Math.round(numberValue)))
    },
    effectiveCropRoi(parity: PageParity, region: CropRegionIndex): Roi | undefined {
      if (this.explicitCropRoisByParity[parity]?.[region]) {
        return this.cropRoisByParity[parity]?.[region]
      }
      const otherParity: PageParity = parity === 'odd' ? 'even' : 'odd'
      if (this.explicitCropRoisByParity[otherParity]?.[region]) {
        return this.cropRoisByParity[otherParity]?.[region]
      }
      return this.cropRoisByParity[parity]?.[region]
    },
    effectiveCropRois(parity: PageParity): Array<Roi | undefined> {
      return this.cropRegionIndexes.map(region => this.effectiveCropRoi(parity, region))
    },
    normalizedStoredRegions(
      rois: Partial<Record<PageParity, Roi | null | undefined>> & {regions?: Partial<Record<PageParity, Array<Roi | null | undefined>>>},
      parity: PageParity,
    ): Array<Roi | undefined> {
      const regions = rois.regions?.[parity] || []
      const normalized = Array.from({length: MAX_CROP_REGIONS}, (_, index) =>
        this.normalizedStoredRoi(regions[index]) || (index === 0 ? this.normalizedStoredRoi(rois[parity]) : undefined),
      )
      return normalized
    },
    normalizedStoredExplicitRegions(
      rois: Partial<Record<PageParity, Roi | null | undefined>> & {
        explicit?: Partial<Record<PageParity, boolean>>,
        explicitRegions?: Partial<Record<PageParity, boolean[]>>,
      },
      parity: PageParity,
      regions: Array<Roi | undefined>,
    ): boolean[] {
      const explicitRegions = rois.explicitRegions?.[parity] || []
      return Array.from({length: MAX_CROP_REGIONS}, (_, index) => {
        if (!regions[index]) return false
        if (index === 0) return (explicitRegions[0] ?? rois.explicit?.[parity]) !== false
        return explicitRegions[index] !== false
      })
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
    cropSettingsSnapshot(): string {
      try {
        return JSON.stringify({
          text: this.cropRoisPayload(),
          image: this.manualImageRoisPayload(),
          deskew: this.deskewAnalysisRoisPayload(),
        })
      } catch (e) {
        return ''
      }
    },
    cropRoisPayload(): Record<string, any> {
      const odd = this.payloadRegions('odd')
      const even = this.payloadRegions('even')
      return {
        regionCount: this.cropRegionCount,
        odd: odd[0],
        even: even[0],
        regions: {
          odd,
          even,
        },
        explicit: {
          odd: this.explicitCropRoisByParity.odd[0],
          even: this.explicitCropRoisByParity.even[0],
        },
        explicitRegions: {
          odd: this.explicitCropRoisByParity.odd.slice(0, this.cropRegionCount),
          even: this.explicitCropRoisByParity.even.slice(0, this.cropRegionCount),
        },
      }
    },
    payloadRegions(parity: PageParity): Array<Roi | null> {
      return this.cropRegionIndexes.map(region => {
        const roi = this.cropRoisByParity[parity][region] || this.effectiveCropRoi(parity, region)
        const hasExplicit = this.explicitCropRoisByParity[parity]?.[region] ||
          this.explicitCropRoisByParity[parity === 'odd' ? 'even' : 'odd']?.[region]
        return hasExplicit && roi ? {...roi} : null
      })
    },
    manualImageRoisPayload(): Record<string, any> {
      const pages = {} as Record<string, Array<Roi | null>>
      Object.keys(this.manualImageRoisByPage).forEach(page => {
        const regions = this.manualImageRoisByPage[page] || []
        const payload = Array.from({length: this.manualImageRegionCount}, (_, index) => {
          const roi = regions[index]
          return roi ? {...roi} : null
        })
        if (payload.some(Boolean)) pages[page] = payload
      })
      return {
        regionCount: this.manualImageRegionCount,
        pages,
      }
    },
    deskewAnalysisRoisPayload(): Record<PageParity, Roi | null> {
      return {
        odd: this.deskewAnalysisRoisByParity.odd ? {...this.deskewAnalysisRoisByParity.odd} : null,
        even: this.deskewAnalysisRoisByParity.even ? {...this.deskewAnalysisRoisByParity.even} : null,
      }
    },
    currentDeskewAnalysisRoi(parity: PageParity = this.pageParity): Roi | undefined {
      if (this.controlDeskewUseCropRegion) return this.effectiveCropRoi(parity, 0)
      return this.deskewAnalysisRoisByParity[parity]
    },
    effectiveManualImageRoi(region: CropRegionIndex): Roi | undefined {
      return this.manualImageRoisByPage[this.manualImagePageKey]?.[region]
    },
    effectiveManualImageRois(): Array<Roi | undefined> {
      return Array.from({length: this.manualImageRegionCount}, (_, index) => this.effectiveManualImageRoi(index))
    },
    currentManualImageRois(): Roi[] {
      return this.effectiveManualImageRois().filter((roi): roi is Roi => !!roi)
    },
    manualImageRoisForSource(sourceCanvas: HTMLCanvasElement, sourceOffset?: Roi): ImageRegion[] {
      const pageRegions = this.currentManualImageRois()
      if (pageRegions.length === 0) return []
      const sourceBounds = sourceOffset || {x: 0, y: 0, w: sourceCanvas.width, h: sourceCanvas.height}
      return pageRegions
        .map(region => {
          const left = Math.max(region.x, sourceBounds.x)
          const top = Math.max(region.y, sourceBounds.y)
          const right = Math.min(region.x + region.w, sourceBounds.x + sourceBounds.w)
          const bottom = Math.min(region.y + region.h, sourceBounds.y + sourceBounds.h)
          if (right - left <= 1 || bottom - top <= 1) return undefined
          return this.clampRoi({x: left - sourceBounds.x, y: top - sourceBounds.y, w: right - left, h: bottom - top}, sourceCanvas.width, sourceCanvas.height)
        })
        .filter((region): region is ImageRegion => !!region)
    },
    applyManualImageRegions(detectedRegions: ImageRegion[], manualRegions: ImageRegion[]): ImageRegion[] {
      if (manualRegions.length === 0) return detectedRegions
      return [
        ...detectedRegions.filter(region => !manualRegions.some(manual => this.cropRegionsOverlap(region, manual))),
        ...manualRegions,
      ]
    },
    excludeManualImageWordBlocks(lines: WordLine[], manualRegions: ImageRegion[]): WordLine[] {
      if (manualRegions.length === 0) return lines
      return lines
        .map(line => ({
          ...line,
          words: line.words.filter(word => !manualRegions.some(region => this.manualImageContainsWordBlock(region, word))),
        }))
        .filter(line => line.words.length > 0)
    },
    mergeManualImageHorizontalLineFragments(lines: WordLine[], manualRegions: ImageRegion[]): WordLine[] {
      if (this.verticalText || manualRegions.length === 0 || lines.length < 2) return lines
      const glyphHeight = this.horizontalGlyphSourceHeight(lines)
      const parents = lines.map((_, index) => index)
      const find = (index: number): number => {
        let root = index
        while (parents[root] !== root) root = parents[root]
        while (parents[index] !== index) {
          const parent = parents[index]
          parents[index] = root
          index = parent
        }
        return root
      }
      const union = (left: number, right: number) => {
        const leftRoot = find(left)
        const rightRoot = find(right)
        if (leftRoot !== rightRoot) parents[rightRoot] = leftRoot
      }

      for (let left = 0; left < lines.length; left++) {
        for (let right = left + 1; right < lines.length; right++) {
          if (
            this.horizontalLineFragmentsCanMerge(lines[left], lines[right], glyphHeight) ||
            this.manualImageLeftLineFragmentsCanMerge(lines[left], lines[right], manualRegions, glyphHeight)
          ) {
            union(left, right)
          }
        }
      }

      const groups = new Map<number, Array<{index: number, line: WordLine}>>()
      lines.forEach((line, index) => {
        const root = find(index)
        const group = groups.get(root) || []
        group.push({index, line})
        groups.set(root, group)
      })

      const mergedLines = Array.from(groups.values())
        .map(group => ({
          index: Math.min(...group.map(item => item.index)),
          line: group.length === 1 ? group[0].line : this.mergeHorizontalLineFragmentGroup(group.map(item => item.line)),
        }))
      return this.orderManualImageLeftTextLines(mergedLines, manualRegions, glyphHeight)
    },
    manualImageLeftLineFragmentsCanMerge(
      left: WordLine,
      right: WordLine,
      manualRegions: ImageRegion[],
      glyphHeight: number,
    ): boolean {
      if (left.column.start === right.column.start && left.column.end === right.column.end) return false
      const overlap = Math.max(0, Math.min(left.line.end, right.line.end) - Math.max(left.line.start, right.line.start))
      const minHeight = Math.max(1, Math.min(left.line.end - left.line.start, right.line.end - right.line.start))
      const centerDistance = Math.abs(
        (left.line.start + left.line.end) - (right.line.start + right.line.end),
      ) / 2
      const sameSourceRow = overlap / minHeight >= 0.35 || centerDistance <= Math.max(4, glyphHeight * 0.35)
      if (!sameSourceRow) return false

      return manualRegions.some(region =>
        this.manualImageLeftRegionContainsLine(left, region, glyphHeight) &&
        this.manualImageLeftRegionContainsLine(right, region, glyphHeight),
      )
    },
    orderManualImageLeftTextLines(
      indexedLines: Array<{index: number, line: WordLine}>,
      manualRegions: ImageRegion[],
      glyphHeight: number,
    ): WordLine[] {
      const ordered = indexedLines.slice().sort((a, b) => a.index - b.index)
      manualRegions.slice().sort((a, b) => a.y - b.y || a.x - b.x).forEach(region => {
        const affectedIndexes = ordered
          .map((item, index) => this.manualImageLeftRegionContainsLine(item.line, region, glyphHeight) ? index : -1)
          .filter(index => index >= 0)
        if (affectedIndexes.length < 2) return

        const insertionIndex = affectedIndexes[0]
        const affected = affectedIndexes
          .map(index => ordered[index])
          .sort((a, b) => {
            const yOrder = a.line.line.start - b.line.line.start
            if (yOrder !== 0) return yOrder
            const leftBounds = this.horizontalLineBlockBounds(a.line)
            const rightBounds = this.horizontalLineBlockBounds(b.line)
            return (leftBounds?.start ?? Number.MAX_SAFE_INTEGER) - (rightBounds?.start ?? Number.MAX_SAFE_INTEGER)
          })
        affectedIndexes.slice().reverse().forEach(index => ordered.splice(index, 1))
        ordered.splice(Math.min(insertionIndex, ordered.length), 0, ...affected)
      })
      return ordered.map(item => item.line)
    },
    manualImageLeftRegionContainsLine(line: WordLine, region: ImageRegion, glyphHeight: number): boolean {
      const bounds = this.horizontalLineBlockBounds(line)
      if (!bounds) return false
      const verticalOverlap = Math.max(0, Math.min(line.line.end, region.y + region.h) - Math.max(line.line.start, region.y))
      const boundaryTolerance = Math.max(8, glyphHeight * 0.35)
      return verticalOverlap > 0 && bounds.start < region.x && bounds.end <= region.x + boundaryTolerance
    },
    horizontalLineFragmentsCanMerge(left: WordLine, right: WordLine, glyphHeight: number): boolean {
      if (left.column.start === right.column.start && left.column.end === right.column.end) return false
      const overlap = Math.max(0, Math.min(left.line.end, right.line.end) - Math.max(left.line.start, right.line.start))
      const minHeight = Math.max(1, Math.min(left.line.end - left.line.start, right.line.end - right.line.start))
      if (overlap / minHeight < 0.55) return false

      const leftBounds = this.horizontalLineBlockBounds(left)
      const rightBounds = this.horizontalLineBlockBounds(right)
      if (!leftBounds || !rightBounds) return false
      const first = leftBounds.start <= rightBounds.start ? leftBounds : rightBounds
      const second = first === leftBounds ? rightBounds : leftBounds
      const gap = second.start - first.end
      const boundaryOverlap = Math.max(8, glyphHeight * 0.35)
      return gap >= -boundaryOverlap && gap <= Math.max(8, glyphHeight * 0.85)
    },
    horizontalLineBlockBounds(line: WordLine): Column | undefined {
      if (line.words.length === 0) return undefined
      return {
        start: Math.min(...line.words.map(word => word.x)),
        end: Math.max(...line.words.map(word => word.x + word.w)),
      }
    },
    mergeHorizontalLineFragmentGroup(lines: WordLine[]): WordLine {
      return {
        column: {
          start: Math.min(...lines.map(line => line.column.start)),
          end: Math.max(...lines.map(line => line.column.end)),
        },
        line: {
          start: Math.min(...lines.map(line => line.line.start)),
          end: Math.max(...lines.map(line => line.line.end)),
        },
        words: lines.flatMap(line => line.words).sort((a, b) => a.x - b.x),
      }
    },
    manualImageContainsWordBlock(region: ImageRegion, block: WordBlock): boolean {
      const overlapWidth = Math.max(0, Math.min(region.x + region.w, block.x + block.w) - Math.max(region.x, block.x))
      const overlapHeight = Math.max(0, Math.min(region.y + region.h, block.y + block.h) - Math.max(region.y, block.y))
      if (overlapWidth <= 0 || overlapHeight <= 0) return false
      const blockArea = Math.max(1, block.w * block.h)
      return overlapWidth * overlapHeight / blockArea >= 0.82
    },
    adjustOverlappingCropRois(rois: Array<Roi | undefined>): Array<Roi | undefined> {
      const adjusted = rois.slice(0, MAX_CROP_REGIONS).map(roi => roi ? {...roi} : undefined)
      adjusted.forEach((roi, index) => {
        if (!roi) return

        let current = {...roi}
        for (let previousIndex = 0; previousIndex < index; previousIndex++) {
          const previous = adjusted[previousIndex]
          if (!previous || !this.cropRegionsOverlap(previous, current)) continue

          const currentRight = current.x + current.w
          const previousRight = previous.x + previous.w
          const currentCenter = current.x + current.w / 2
          const previousCenter = previous.x + previous.w / 2

          if (previousCenter <= currentCenter) {
            const newX = Math.max(current.x, previousRight)
            current = {...current, x: newX, w: currentRight - newX}
          } else {
            const newRight = Math.min(currentRight, previous.x)
            current = {...current, w: newRight - current.x}
          }

          if (current.w <= MIN_CROP_SIZE || current.h <= MIN_CROP_SIZE) {
            adjusted[index] = undefined
            return
          }
        }

        adjusted[index] = current
      })
      return adjusted
    },
    cropRegionsOverlap(a: Roi, b: Roi): boolean {
      return a.x < b.x + b.w &&
        a.x + a.w > b.x &&
        a.y < b.y + b.h &&
        a.y + a.h > b.y
    },
    clampRoi(roi: Roi, width: number, height: number): Roi {
      const x = this.clampNumber(Math.floor(roi.x), 0, width - 1, 0)
      const y = this.clampNumber(Math.floor(roi.y), 0, height - 1, 0)
      const right = this.clampNumber(Math.ceil(roi.x + roi.w), x + 1, width, width)
      const bottom = this.clampNumber(Math.ceil(roi.y + roi.h), y + 1, height, height)
      return {x, y, w: right - x, h: bottom - y}
    },
    manualRoi(width: number, height: number): Roi {
      const left = Math.floor(width * this.clampPercent(this.options.marginLeft) / 100)
      const right = Math.ceil(width * (1 - this.clampPercent(this.options.marginRight) / 100))
      const top = Math.floor(height * this.clampPercent(this.options.marginTop) / 100)
      const bottom = Math.ceil(height * (1 - this.clampPercent(this.options.marginBottom) / 100))
      return {
        x: Math.min(left, width - 1),
        y: Math.min(top, height - 1),
        w: Math.max(1, right - left),
        h: Math.max(1, bottom - top),
      }
    },
    clampPercent(value: number): number {
      return Math.max(0, Math.min(45, value || 0))
    },
    clampNumber(value: number, min: number, max: number, fallback: number): number {
      const numberValue = Number(value)
      if (Number.isNaN(numberValue)) return fallback
      return Math.max(min, Math.min(max, numberValue))
    },
    normalizedColumnCount(): number {
      return Math.round(this.clampNumber(this.options.columnCount, 1, 4, 1))
    },
    normalizedSkewCorrection(value: number | undefined): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 0
      const clamped = this.clampNumber(numberValue, -10, 10, 0)
      return Math.round(clamped * 2) / 2
    },
    detectVerticalWordLines(isInk: (x: number, y: number) => boolean, roi: Roi, sourceWidth: number): WordLine[] {
      const columns = this.detectVerticalTextColumns(isInk, roi, sourceWidth)
      const orderedColumns = columns.sort((a, b) => {
        const centerA = (a.start + a.end) / 2
        const centerB = (b.start + b.end) / 2
        return this.verticalDirection === 'rtl' ? centerB - centerA : centerA - centerB
      })

      const rawLines = orderedColumns
        .map(column => {
          const words = this.mergeVerticalAdornmentBlocks(this.mergeVerticalGlyphFragments(this.detectVerticalBlocks(isInk, column, roi), isInk))
          return {
            column,
            line: {start: roi.y, end: roi.y + roi.h},
            words,
          }
        })
        .filter(line => line.words.length > 0)
      const lines = this.filterVerticalNoiseLines(rawLines, isInk)

      const textBounds = this.verticalTextBounds(lines)
      if (!textBounds) return lines
      return lines.map(line => ({
        ...line,
        line: textBounds,
      }))
    },
    verticalTextBounds(lines: WordLine[]): Line | undefined {
      let top = Number.MAX_SAFE_INTEGER
      let bottom = 0

      lines.forEach(line => {
        line.words.forEach(word => {
          if (this.isRuleLikeBlock(word)) return
          top = Math.min(top, word.y)
          bottom = Math.max(bottom, word.y + word.h)
        })
      })

      if (top === Number.MAX_SAFE_INTEGER || bottom <= top) return undefined
      return {start: top, end: bottom}
    },
    detectVerticalTextColumns(isInk: (x: number, y: number) => boolean, roi: Roi, sourceWidth: number): Column[] {
      const colInk = new Array(roi.x + roi.w).fill(0)
      const threshold = Math.max(1, Math.floor(roi.h * 0.003))
      const maxBlankRun = Math.max(1, Math.floor(this.clampNumber(this.options.columnGap, 5, 80, COLUMN_GAP) * 0.14))
      const columns = [] as Column[]
      let inColumn = false
      let start = roi.x
      let blankRun = 0

      for (let x = roi.x; x < roi.x + roi.w; x++) {
        for (let y = roi.y; y < roi.y + roi.h; y++) {
          if (isInk(x, y)) colInk[x]++
        }
      }

      for (let x = roi.x; x < roi.x + roi.w; x++) {
        if (!inColumn && colInk[x] > threshold) {
          inColumn = true
          start = x
          blankRun = 0
        } else if (inColumn) {
          if (colInk[x] <= threshold) blankRun++
          else blankRun = 0

          if (blankRun > maxBlankRun) {
            const end = x - blankRun + 1
            const column = this.tightVerticalColumn(isInk, {start, end}, roi)
            if (column.end - column.start >= 2) columns.push(column)
            inColumn = false
            blankRun = 0
          }
        }
      }

      if (inColumn) {
        const column = this.tightVerticalColumn(isInk, {start, end: roi.x + roi.w}, roi)
        if (column.end - column.start >= 2) columns.push(column)
      }

      const mergedColumns = mergeVerticalColumnBands(
        columns,
        this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP),
        this.clampNumber(this.options.columnGap, 5, 80, COLUMN_GAP),
        sourceWidth / Math.max(1, this.targetWidth),
      )
      return mergedColumns.length > 0 ? mergedColumns : [{start: roi.x, end: roi.x + roi.w}]
    },
    mergeVerticalGlyphFragments(blocks: WordBlock[], isInk: (x: number, y: number) => boolean): WordBlock[] {
      if (blocks.length <= 1) return blocks
      const medianWidth = Math.max(1, this.medianNumber(blocks.map(block => block.w)))
      const detectedCharHeight = this.verticalCharacterSourceHeight({column: {start: 0, end: 0}, line: {start: 0, end: 0}, words: blocks})
      const charHeight = Math.max(detectedCharHeight, Math.min(medianWidth * 1.2, medianWidth + 6))
      const sorted = blocks.slice().sort((a, b) => a.y - b.y || a.x - b.x)
      const merged = [] as WordBlock[]
      let current = {...sorted[0]}

      for (let i = 1; i < sorted.length; i++) {
        const next = sorted[i]
        if (this.shouldMergeVerticalGlyphFragments(current, next, charHeight, medianWidth, isInk)) {
          current = this.unionWordBlocks(current, next)
          continue
        }
        merged.push(current)
        current = {...next}
      }

      merged.push(current)
      return merged
    },
    shouldMergeVerticalGlyphFragments(
      top: WordBlock,
      bottom: WordBlock,
      charHeight: number,
      medianWidth: number,
      isInk: (x: number, y: number) => boolean,
    ): boolean {
      const rawGap = bottom.y - (top.y + top.h)
      const gap = Math.max(0, rawGap)
      const wordGap = this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP)
      const baseInternalGap = Math.max(3, Math.min(charHeight * 0.5, wordGap * 4))
      const highResolutionInternalGap = charHeight >= 36
        ? Math.max(baseInternalGap, Math.min(charHeight * 0.4, Math.max(30, wordGap * 8)))
        : baseInternalGap
      const maxInternalGap = Math.min(charHeight * 0.5, highResolutionInternalGap)
      if (rawGap > maxInternalGap) return false

      const union = this.unionWordBlocks(top, bottom)
      const hasSmallFragment = top.h < charHeight * 0.58 || bottom.h < charHeight * 0.58 || top.w < medianWidth * 0.72 || bottom.w < medianWidth * 0.72
      const singleGlyphHeightLimit = charHeight * (hasSmallFragment ? 2.05 : 1.42)
      if (union.h > singleGlyphHeightLimit) return false

      const overlap = this.horizontalOverlap(top, bottom)
      const minWidth = Math.max(1, Math.min(top.w, bottom.w))
      const topCenter = top.x + top.w / 2
      const bottomCenter = bottom.x + bottom.w / 2
      const centerGap = Math.abs(topCenter - bottomCenter)
      const aligned = overlap >= minWidth * 0.2 || centerGap <= medianWidth * 0.68 || hasSmallFragment
      if (!aligned) return false

      const strictGapLimit = Math.max(3, Math.min(charHeight * 0.28, wordGap * 2.6))
      if (gap <= strictGapLimit) return true
      const compactSingleGlyph = hasSmallFragment && union.h <= charHeight * 1.35
      return compactSingleGlyph && this.verticalFragmentSidesHaveInk(top, bottom, charHeight, isInk)
    },
    verticalFragmentSidesHaveInk(
      top: WordBlock,
      bottom: WordBlock,
      charHeight: number,
      isInk: (x: number, y: number) => boolean,
    ): boolean {
      const search = Math.max(3, Math.min(10, Math.round(charHeight * 0.25)))
      const xStart = Math.min(top.x, bottom.x)
      const xEnd = Math.max(top.x + top.w, bottom.x + bottom.w)
      const topInk = this.countInkInRect(isInk, xStart, xEnd, Math.max(top.y, top.y + top.h - search), top.y + top.h)
      if (topInk <= 0) return false
      return this.countInkInRect(isInk, xStart, xEnd, bottom.y, Math.min(bottom.y + bottom.h, bottom.y + search)) > 0
    },
    mergeVerticalAdornmentBlocks(blocks: WordBlock[]): WordBlock[] {
      if (blocks.length <= 1) return blocks
      const charHeight = this.verticalCharacterSourceHeight({column: {start: 0, end: 0}, line: {start: 0, end: 0}, words: blocks})
      const medianWidth = this.medianNumber(blocks.map(block => block.w))
      const maxAdornmentWidth = Math.max(4, medianWidth * 0.45)
      const maxAdornmentHeight = Math.max(charHeight * 2.4, charHeight + 8)
      const maxGap = Math.max(6, this.clampNumber(this.options.columnGap, 5, 80, COLUMN_GAP) * 0.7)
      const consumed = new Set<number>()
      const merged = blocks.map(block => ({...block}))

      blocks.forEach((block, index) => {
        if (consumed.has(index)) return
        if (!this.isVerticalAdornmentBlock(block, maxAdornmentWidth, maxAdornmentHeight)) return

        const targetIndex = this.findVerticalAdornmentTarget(merged, index, maxGap)
        if (targetIndex === undefined || consumed.has(targetIndex)) return

        consumed.add(index)
        merged[targetIndex] = this.unionWordBlocks(merged[targetIndex], block)
      })

      return merged.filter((_, index) => !consumed.has(index)).sort((a, b) => a.y - b.y || a.x - b.x)
    },
    isVerticalAdornmentBlock(block: WordBlock, maxWidth: number, maxHeight: number): boolean {
      if (!(block.h > block.w * 1.8)) return false
      if (block.w <= maxWidth && block.h <= maxHeight) return true
      // High-resolution: allow narrow emphasis/rule lines spanning multiple rows
      if (block.w <= maxWidth * 0.4 && block.h <= maxHeight * 2.5) return true
      return false
    },
    findVerticalAdornmentTarget(blocks: WordBlock[], sourceIndex: number, maxGap: number): number | undefined {
      const source = blocks[sourceIndex]
      let bestIndex = undefined as number | undefined
      let bestScore = Number.MAX_SAFE_INTEGER

      blocks.forEach((candidate, index) => {
        if (index === sourceIndex) return
        if (candidate.w <= source.w && candidate.h <= source.h) return
        const gap = this.horizontalBlockGap(source, candidate)
        if (gap > maxGap) return
        const overlap = this.verticalOverlap(source, candidate)
        const minHeight = Math.max(1, Math.min(source.h, candidate.h))
        const sourceCenter = source.y + source.h / 2
        const candidateCenter = candidate.y + candidate.h / 2
        const centerGap = Math.abs(sourceCenter - candidateCenter)
        if (overlap < minHeight * 0.25 && centerGap > minHeight * 0.7) return
        const score = gap + centerGap * 0.2 - overlap * 0.4
        if (score < bestScore) {
          bestScore = score
          bestIndex = index
        }
      })

      return bestIndex
    },
    horizontalBlockGap(a: WordBlock, b: WordBlock): number {
      if (a.x + a.w < b.x) return b.x - (a.x + a.w)
      if (b.x + b.w < a.x) return a.x - (b.x + b.w)
      return 0
    },
    verticalBlockGap(a: WordBlock, b: WordBlock): number {
      if (a.y + a.h < b.y) return b.y - (a.y + a.h)
      if (b.y + b.h < a.y) return a.y - (b.y + b.h)
      return 0
    },
    horizontalOverlap(a: WordBlock, b: WordBlock): number {
      return Math.max(0, Math.min(a.x + a.w, b.x + b.w) - Math.max(a.x, b.x))
    },
    verticalOverlap(a: WordBlock, b: WordBlock): number {
      return Math.max(0, Math.min(a.y + a.h, b.y + b.h) - Math.max(a.y, b.y))
    },
    unionWordBlocks(a: WordBlock, b: WordBlock): WordBlock {
      const left = Math.min(a.x, b.x)
      const top = Math.min(a.y, b.y)
      const right = Math.max(a.x + a.w, b.x + b.w)
      const bottom = Math.max(a.y + a.h, b.y + b.h)
      return {x: left, y: top, w: right - left, h: bottom - top}
    },
    tightVerticalColumn(isInk: (x: number, y: number) => boolean, column: Column, roi: Roi): Column {
      let start = column.end
      let end = column.start

      for (let x = column.start; x < column.end; x++) {
        for (let y = roi.y; y < roi.y + roi.h; y++) {
          if (!isInk(x, y)) continue
          start = Math.min(start, x)
          end = Math.max(end, x + 1)
        }
      }

      if (end <= start) return column
      return {
        start: Math.max(column.start, start - BLOCK_PADDING),
        end: Math.min(column.end, end + BLOCK_PADDING),
      }
    },
    detectVerticalBlocks(isInk: (x: number, y: number) => boolean, column: Column, roi: Roi): WordBlock[] {
      const rowInk = new Array(roi.y + roi.h).fill(0)
      const threshold = Math.max(1, Math.floor((column.end - column.start) * 0.04))
      const maxBlankRun = Math.max(1, Math.floor(this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP) * 0.6))
      const blocks = [] as WordBlock[]
      let inBlock = false
      let start = roi.y
      let blankRun = 0

      for (let y = roi.y; y < roi.y + roi.h; y++) {
        for (let x = column.start; x < column.end; x++) {
          if (isInk(x, y)) rowInk[y]++
        }
      }

      for (let y = roi.y; y < roi.y + roi.h; y++) {
        if (!inBlock && rowInk[y] > threshold) {
          inBlock = true
          start = y
          blankRun = 0
        } else if (inBlock) {
          if (rowInk[y] <= threshold) blankRun++
          else blankRun = 0

          if (blankRun > maxBlankRun && this.realVerticalGap(isInk, column, y - blankRun + 1, y + 1)) {
            const block = this.tightVerticalBlock(isInk, column, start, y - blankRun + 1)
            if (block) this.appendVerticalBlocks(blocks, block, isInk)
            inBlock = false
            blankRun = 0
          }
        }
      }

      if (inBlock) {
        const block = this.tightVerticalBlock(isInk, column, start, roi.y + roi.h)
        if (block) this.appendVerticalBlocks(blocks, block, isInk)
      }

      return blocks
    },
    realVerticalGap(isInk: (x: number, y: number) => boolean, column: Column, gapStart: number, gapEnd: number): boolean {
      const xStart = column.start - SPLIT_GUARD_BAND
      const xEnd = column.end + SPLIT_GUARD_BAND
      return this.isVerticalBandBlank(isInk, xStart, xEnd, gapStart, gapEnd)
    },
    isVerticalBandBlank(isInk: (x: number, y: number) => boolean, xStart: number, xEnd: number, yStart: number, yEnd: number): boolean {
      for (let y = yStart; y < yEnd; y++) {
        for (let x = xStart; x < xEnd; x++) {
          if (isInk(x, y)) return false
        }
      }
      return true
    },
    appendVerticalBlocks(blocks: WordBlock[], block: WordBlock, isInk: (x: number, y: number) => boolean) {
      const maxBlockHeight = Math.max(12, Math.round(block.w * 1.8))
      if (block.h <= maxBlockHeight) {
        blocks.push(block)
        return
      }

      let y = block.y
      const bottom = block.y + block.h
      while (bottom - y > maxBlockHeight) {
        const split = this.findSafeVerticalSplit(isInk, block, y + maxBlockHeight)
        if (!split || split <= y) break
        blocks.push({...block, y, h: split - y})
        y = split
      }
      if (bottom - y >= 2) blocks.push({...block, y, h: bottom - y})
    },
    findSafeVerticalSplit(isInk: (x: number, y: number) => boolean, block: WordBlock, targetY: number): number | undefined {
      const searchRadius = Math.max(SPLIT_GUARD_BAND, Math.floor(block.w * 0.5))
      const start = Math.max(block.y + 2, targetY - searchRadius)
      const end = Math.min(block.y + block.h - 2, targetY + searchRadius)
      let bestSplit = undefined as number | undefined
      let bestDistance = Number.MAX_SAFE_INTEGER

      for (let y = start; y <= end; y++) {
        if (!this.isVerticalBandBlank(isInk, block.x - SPLIT_GUARD_BAND, block.x + block.w + SPLIT_GUARD_BAND, y, y + 1)) continue
        const distance = Math.abs(y - targetY)
        if (distance < bestDistance) {
          bestDistance = distance
          bestSplit = y
        }
      }

      return bestSplit
    },
    tightVerticalBlock(isInk: (x: number, y: number) => boolean, column: Column, start: number, end: number): WordBlock | undefined {
      let minX = column.end
      let maxX = column.start
      let minY = end
      let maxY = start

      for (let y = start; y < end; y++) {
        for (let x = column.start; x < column.end; x++) {
          if (!isInk(x, y)) continue
          minX = Math.min(minX, x)
          maxX = Math.max(maxX, x)
          minY = Math.min(minY, y)
          maxY = Math.max(maxY, y)
        }
      }

      if (maxX < minX || maxY < minY) return undefined
      const left = Math.max(column.start, minX - BLOCK_PADDING)
      const right = Math.min(column.end - 1, maxX + BLOCK_PADDING)
      const top = Math.max(start, minY - BLOCK_PADDING)
      const bottom = Math.min(end - 1, maxY + BLOCK_PADDING)
      return {
        x: left,
        y: top,
        w: right - left + 1,
        h: bottom - top + 1,
      }
    },
    detectColumns(isInk: (x: number, y: number) => boolean, width: number, height: number, roi: Roi): Column[] {
      const columnCount = this.normalizedColumnCount()
      if (columnCount === 1) {
        const column = this.trimColumn(isInk, {start: roi.x, end: roi.x + roi.w}, roi)
        return column.end - column.start >= 8 ? [column] : [{start: roi.x, end: roi.x + roi.w}]
      }

      const colInk = new Array(width).fill(0)
      for (let x = roi.x; x < roi.x + roi.w; x++) {
        for (let y = roi.y; y < roi.y + roi.h; y++) {
          if (isInk(x, y)) colInk[x]++
        }
      }

      const boundaries = [roi.x]
      for (let i = 1; i < columnCount; i++) {
        const target = roi.x + Math.floor(roi.w * i / columnCount)
        const split = this.detectColumnSplit(colInk, roi, target)
        if (split > boundaries[boundaries.length - 1] + 8) boundaries.push(split)
      }
      boundaries.push(roi.x + roi.w)
      const columns = boundaries
        .slice(0, -1)
        .map((start, index) => this.trimColumn(isInk, {start, end: boundaries[index + 1]}, roi))
        .filter(column => column.end - column.start >= 8)

      return columns.length > 0 ? columns : [{start: roi.x, end: roi.x + roi.w}]
    },
    detectColumnSplit(colInk: number[], roi: Roi, target: number): number {
      const center = this.clampNumber(target, roi.x + 8, roi.x + roi.w - 8, roi.x + Math.floor(roi.w / 2))
      const searchRadius = Math.max(1, Math.floor(roi.w * 0.18))
      const searchStart = Math.max(roi.x + 8, center - searchRadius)
      const searchEnd = Math.min(roi.x + roi.w - 8, center + searchRadius)
      const windowRadius = Math.max(2, Math.floor(this.clampNumber(this.options.columnGap, 5, 80, COLUMN_GAP) / 2))
      let bestSplit = center
      let bestScore = Number.MAX_SAFE_INTEGER

      for (let x = searchStart; x <= searchEnd; x++) {
        let score = 0
        for (let xx = Math.max(roi.x, x - windowRadius); xx <= Math.min(roi.x + roi.w - 1, x + windowRadius); xx++) {
          score += colInk[xx]
        }
        if (score < bestScore || (score === bestScore && Math.abs(x - center) < Math.abs(bestSplit - center))) {
          bestScore = score
          bestSplit = x
        }
      }

      return bestSplit
    },
    trimColumn(isInk: (x: number, y: number) => boolean, column: Column, roi: Roi): Column {
      let start = column.start
      let end = column.end

      for (let x = column.start; x < column.end; x++) {
        if (this.columnHasInk(isInk, x, roi)) {
          start = x
          break
        }
      }

      for (let x = column.end - 1; x >= column.start; x--) {
        if (this.columnHasInk(isInk, x, roi)) {
          end = x + 1
          break
        }
      }

      const padding = this.horizontalColumnSidePadding(end - start)
      return {
        start: Math.max(column.start, start - padding),
        end: Math.min(column.end, end + padding),
      }
    },
    horizontalColumnSidePadding(columnWidth: number): number {
      return Math.max(2, Math.min(8, Math.round(columnWidth * 0.015)))
    },
    columnHasInk(isInk: (x: number, y: number) => boolean, x: number, roi: Roi): boolean {
      for (let y = roi.y; y < roi.y + roi.h; y++) {
        if (isInk(x, y)) return true
      }
      return false
    },
    realColumnGap(colInk: number[], start: number, end: number): boolean {
      const columnGap = this.clampNumber(this.options.columnGap, 5, 80, COLUMN_GAP)
      for (let x = start; x < Math.min(start + columnGap, end); x++) {
        if (colInk[x] > 1) return false
      }
      return true
    },
    detectLines(isInk: (x: number, y: number) => boolean, column: Column, roi: Roi): Line[] {
      const rowInk = new Array(roi.y + roi.h).fill(0)
      for (let y = roi.y; y < roi.y + roi.h; y++) {
        for (let x = column.start; x < column.end; x++) {
          if (isInk(x, y)) rowInk[y]++
        }
      }

      const rawLines = [] as Line[]
      let inLine = false
      let lineStart = roi.y
      for (let y = roi.y; y < roi.y + roi.h; y++) {
        if (!inLine && rowInk[y] > 1) {
          inLine = true
          lineStart = y
        } else if (inLine && rowInk[y] <= 1) {
          inLine = false
          if (this.isValidTextLine(rowInk, lineStart, y, column)) rawLines.push({start: lineStart, end: y})
        }
      }
      if (inLine && this.isValidTextLine(rowInk, lineStart, roi.y + roi.h, column)) rawLines.push({start: lineStart, end: roi.y + roi.h})
      if (rawLines.length === 0 && roi.h > 10) {
        for (let y = roi.y; y < roi.y + roi.h; y++) {
          if (!inLine && rowInk[y] > 0) {
            inLine = true
            lineStart = y
          } else if (inLine && rowInk[y] === 0) {
            inLine = false
            if (y - lineStart >= 2) rawLines.push({start: lineStart, end: y})
          }
        }
        if (inLine && roi.y + roi.h - lineStart >= 2) rawLines.push({start: lineStart, end: roi.y + roi.h})
      }
      if (rawLines.length <= 1) return rawLines

      const heights = rawLines.map(l => l.end - l.start).filter(h => h >= 16)
      const avgHeight = heights.length > 0 ? heights.reduce((a, b) => a + b, 0) / heights.length : 36
      const formulaProtection = this.options?.formulaProtection === true
      const maxFormulaGap = formulaProtection ? Math.max(12, Math.round(avgHeight * 0.22)) : 0

      const lines = [] as Line[]
      let cur = rawLines[0]
      for (let i = 1; i < rawLines.length; i++) {
        const next = rawLines[i]
        const gap = next.start - cur.end
        const curH = cur.end - cur.start
        const nextH = next.end - next.start
        const isThinBar = curH <= 8 || nextH <= 8

        if (formulaProtection && gap <= maxFormulaGap && (isThinBar || gap <= 8)) {
          cur = {start: cur.start, end: next.end}
        } else {
          lines.push(cur)
          cur = next
        }
      }
      lines.push(cur)
      return lines
    },
    isValidTextLine(rowInk: number[], start: number, end: number, column: Column): boolean {
      const lineHeight = end - start
      if (lineHeight <= 3) return false

      let totalInk = 0
      for (let y = start; y < end; y++) {
        totalInk += rowInk[y] || 0
      }

      const columnWidth = column.end - column.start
      return totalInk >= Math.max(4, Math.floor(columnWidth * 0.02))
    },
    detectWords(isInk: (x: number, y: number) => boolean, column: Column, line: Line): WordBlock[] {
      const columnWidth = column.end - column.start
      const lineHeight = line.end - line.start
      const lineBounds = this.tightLineBounds(isInk, column, line)
      if (!lineBounds) return []
      const wordInk = new Array(columnWidth).fill(0)
      const gapInkTolerance = Math.max(1, Math.floor(lineHeight * 0.04))
      for (let sx = 0; sx < columnWidth; sx++) {
        const x = column.start + sx
        for (let y = line.start; y < line.end; y++) {
          if (isInk(x, y)) wordInk[sx]++
        }
      }

      const words = [] as WordBlock[]
      let inWord = false
      let wordStart = 0
      for (let sx = 0; sx < columnWidth; sx++) {
        if (!inWord && wordInk[sx] > gapInkTolerance) {
          inWord = true
          wordStart = sx
        } else if (
          inWord &&
          wordInk[sx] <= gapInkTolerance &&
          this.realWordGap(isInk, column, line, wordInk, sx, columnWidth, gapInkTolerance)
        ) {
          inWord = false
          const word = this.tightWordBlock(isInk, column.start + wordStart, line, sx - wordStart, lineBounds)
          if (word) words.push(word)
        }
      }
      if (inWord) {
        const word = this.tightWordBlock(isInk, column.start + wordStart, line, columnWidth - wordStart, lineBounds)
        if (word) words.push(word)
      }
      return this.mergeHorizontalGlyphFragments(words, lineBounds, isInk)
    },
    mergeHorizontalGlyphFragments(words: WordBlock[], lineBounds: {top: number, bottom: number}, isInk?: (x: number, y: number) => boolean): WordBlock[] {
      if (words.length <= 1) return words
      const glyphHeight = Math.max(1, lineBounds.bottom - lineBounds.top + 1)
      const sorted = words.slice().sort((a, b) => a.x - b.x)
      const merged = [] as WordBlock[]
      let current = {...sorted[0]}

      for (let i = 1; i < sorted.length; i++) {
        const next = sorted[i]
        if (this.shouldMergeHorizontalGlyphFragments(current, next, glyphHeight, lineBounds, isInk)) {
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
      lineBounds: {top: number, bottom: number},
      isInk?: (x: number, y: number) => boolean,
    ): boolean {
      const rawGap = right.x - (left.x + left.w)
      const gap = Math.max(0, rawGap)
      const wordGap = this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP)
      const baseInternalGap = Math.max(3, Math.min(glyphHeight * 0.5, wordGap * 4))
      const highResolutionInternalGap = glyphHeight >= 36
        ? Math.max(baseInternalGap, Math.min(glyphHeight * 0.4, Math.max(30, wordGap * 8)))
        : baseInternalGap
      const maxInternalGap = Math.min(glyphHeight * 0.5, highResolutionInternalGap)
      if (rawGap > maxInternalGap) return false

      const union = this.unionWordBlocks(left, right)

      const overlap = this.verticalOverlap(left, right)
      const minHeight = Math.max(1, Math.min(left.h, right.h))
      const leftCenter = left.y + left.h / 2
      const rightCenter = right.y + right.h / 2
      const centerGap = Math.abs(leftCenter - rightCenter)
      const hasSmallFragment = left.h < glyphHeight * 0.58 || right.h < glyphHeight * 0.58 || left.w < glyphHeight * 0.42 || right.w < glyphHeight * 0.42
      const hasNarrowVerticalStroke = this.isNarrowHorizontalVerticalStroke(left, glyphHeight) || this.isNarrowHorizontalVerticalStroke(right, glyphHeight)
      const singleGlyphWidthLimit = glyphHeight * (hasSmallFragment || hasNarrowVerticalStroke ? 2.25 : 1.42)
      if (union.w > singleGlyphWidthLimit) return false

      const formulaProtection = this.options?.formulaProtection === true
      const aligned = overlap >= minHeight * 0.2 ||
        centerGap <= glyphHeight * (formulaProtection ? 0.75 : 0.56) ||
        hasSmallFragment ||
        hasNarrowVerticalStroke ||
        (formulaProtection && (left.y <= right.y + right.h && left.y + left.h >= right.y))
      if (!aligned) return false

      const strictGapLimit = Math.max(3, Math.min(glyphHeight * 0.24, wordGap * 2.2))
      const narrowStrokeGapLimit = Math.max(strictGapLimit, Math.min(glyphHeight * 0.55, wordGap * 4))
      if (!isInk || gap <= strictGapLimit || (hasNarrowVerticalStroke && gap <= narrowStrokeGapLimit)) return true
      const compactSingleGlyph = hasSmallFragment && union.w <= glyphHeight * 1.28
      return compactSingleGlyph && this.horizontalFragmentSidesHaveInk(left, right, lineBounds, glyphHeight, isInk)
    },
    isNarrowHorizontalVerticalStroke(block: WordBlock, glyphHeight: number): boolean {
      return block.w <= Math.max(4, glyphHeight * 0.18) && block.h >= glyphHeight * 0.42
    },
    horizontalFragmentSidesHaveInk(
      left: WordBlock,
      right: WordBlock,
      lineBounds: {top: number, bottom: number},
      glyphHeight: number,
      isInk: (x: number, y: number) => boolean,
    ): boolean {
      const search = Math.max(3, Math.min(10, Math.round(glyphHeight * 0.25)))
      const yStart = Math.max(0, lineBounds.top)
      const yEnd = lineBounds.bottom + 1
      const leftInk = this.countInkInRect(isInk, Math.max(left.x, left.x + left.w - search), left.x + left.w, yStart, yEnd)
      if (leftInk <= 0) return false
      return this.countInkInRect(isInk, right.x, Math.min(right.x + right.w, right.x + search), yStart, yEnd) > 0
    },
    realWordGap(
      isInk: (x: number, y: number) => boolean,
      column: Column,
      line: Line,
      wordInk: number[],
      start: number,
      end: number,
      gapInkTolerance: number,
    ): boolean {
      const wordGap = this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP)
      const gapEnd = Math.min(start + wordGap, end)
      for (let x = start; x < gapEnd; x++) {
        if (wordInk[x] > gapInkTolerance) return false
      }
      const xStart = column.start + start
      const xEnd = column.start + gapEnd
      return this.isHorizontalBandBlank(isInk, xStart, xEnd, line.start - SPLIT_GUARD_BAND, line.end + SPLIT_GUARD_BAND)
    },
    isHorizontalBandBlank(isInk: (x: number, y: number) => boolean, xStart: number, xEnd: number, yStart: number, yEnd: number): boolean {
      for (let x = xStart; x < xEnd; x++) {
        for (let y = yStart; y < yEnd; y++) {
          if (isInk(x, y)) return false
        }
      }
      return true
    },
    countInkInRect(isInk: (x: number, y: number) => boolean, xStart: number, xEnd: number, yStart: number, yEnd: number): number {
      let count = 0
      for (let y = Math.floor(yStart); y < Math.ceil(yEnd); y++) {
        for (let x = Math.floor(xStart); x < Math.ceil(xEnd); x++) {
          if (isInk(x, y)) count++
        }
      }
      return count
    },
    filterHorizontalNoiseLines(lines: WordLine[], isInk: (x: number, y: number) => boolean): WordLine[] {
      const glyphSize = this.horizontalGlyphSourceHeight(lines)
      return lines
        .map(line => ({
          ...line,
          words: this.filterNoiseBlocks(line.words, glyphSize, isInk, true)
            .filter(word => !this.isHorizontalRuleFragment(word, glyphSize)),
        }))
        .filter(line => line.words.length > 0)
        .filter(line => !this.isHorizontalRuleFragmentLine(line.words, glyphSize))
    },
    normalizeHorizontalTextColumns(lines: WordLine[]): WordLine[] {
      if (lines.length === 0) return lines
      const boundsByColumn = new Map<string, Column>()

      lines.forEach(line => {
        const key = `${line.column.start}:${line.column.end}`
        line.words
          .filter(word => word.w >= 2 && word.h >= 2 && !this.isRuleLikeBlock(word))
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
        return bounds ? {...line, column: bounds} : line
      })
    },
    filterVerticalNoiseLines(lines: WordLine[], isInk: (x: number, y: number) => boolean): WordLine[] {
      const blocks = lines.flatMap(line => line.words)
      const glyphSize = blocks.length > 0
        ? this.verticalCharacterSourceHeight({column: {start: 0, end: 0}, line: {start: 0, end: 0}, words: blocks})
        : 8
      return lines
        .map(line => ({
          ...line,
          words: this.filterNoiseBlocks(line.words, glyphSize, isInk, false),
        }))
        .filter(line => line.words.length > 0)
    },
    filterNoiseBlocks(blocks: WordBlock[], glyphSize: number, isInk: (x: number, y: number) => boolean, horizontal: boolean): WordBlock[] {
      const normalizedGlyphSize = Math.max(8, glyphSize)
      const metricsByIndex = blocks.map(block => this.inkBlockMetrics(block, isInk))
      return blocks.filter((block, index) =>
        !this.isIsolatedNoiseBlock(index, blocks, metricsByIndex, normalizedGlyphSize, horizontal),
      )
    },
    isIsolatedNoiseBlock(
      index: number,
      blocks: WordBlock[],
      metricsByIndex: Array<InkBlockMetrics | undefined>,
      glyphSize: number,
      horizontal: boolean,
    ): boolean {
      const metrics = metricsByIndex[index]
      if (!metrics) return true
      if (!this.isTinySparseNoise(metrics, glyphSize)) return false
      return !this.hasNearbyReflowBlock(metrics, index, blocks, metricsByIndex, glyphSize, horizontal)
    },
    inkBlockMetrics(block: WordBlock, isInk: (x: number, y: number) => boolean): InkBlockMetrics | undefined {
      let minX = block.x + block.w
      let minY = block.y + block.h
      let maxX = block.x - 1
      let maxY = block.y - 1
      let inkCount = 0

      for (let y = block.y; y < block.y + block.h; y++) {
        for (let x = block.x; x < block.x + block.w; x++) {
          if (!isInk(x, y)) continue
          minX = Math.min(minX, x)
          minY = Math.min(minY, y)
          maxX = Math.max(maxX, x)
          maxY = Math.max(maxY, y)
          inkCount++
        }
      }

      if (inkCount === 0) return undefined
      return {
        bounds: {x: minX, y: minY, w: maxX - minX + 1, h: maxY - minY + 1},
        inkCount,
      }
    },
    isTinySparseNoise(metrics: InkBlockMetrics, glyphSize: number): boolean {
      const bounds = metrics.bounds
      const smallSide = Math.max(5, glyphSize * 0.3)
      const sparseInk = Math.max(8, Math.round(glyphSize * 0.45))
      const veryTiny = bounds.w <= 3 && bounds.h <= 3 && metrics.inkCount <= 5
      const tinySparse = bounds.w <= smallSide && bounds.h <= smallSide && metrics.inkCount <= sparseInk
      const hairlineSpeck = Math.min(bounds.w, bounds.h) <= 2 &&
        Math.max(bounds.w, bounds.h) <= Math.max(6, glyphSize * 0.45) &&
        metrics.inkCount <= sparseInk
      return veryTiny || tinySparse || hairlineSpeck
    },
    hasNearbyReflowBlock(
      metrics: InkBlockMetrics,
      index: number,
      blocks: WordBlock[],
      metricsByIndex: Array<InkBlockMetrics | undefined>,
      glyphSize: number,
      horizontal: boolean,
    ): boolean {
      const maxGap = Math.max(6, glyphSize * 0.95, this.clampNumber(this.options.wordGap, 1, 30, WORD_GAP) * 2.5)
      const punctuationClusterGap = Math.max(4, glyphSize * 0.35)

      return blocks.some((_, otherIndex) => {
        if (otherIndex === index) return false
        const otherMetrics = metricsByIndex[otherIndex]
        if (!otherMetrics) return false
        const otherTiny = this.isTinySparseNoise(otherMetrics, glyphSize)

        if (horizontal) {
          const gap = this.horizontalBlockGap(metrics.bounds, otherMetrics.bounds)
          const overlap = this.verticalOverlap(metrics.bounds, otherMetrics.bounds)
          const centerGap = Math.abs((metrics.bounds.y + metrics.bounds.h / 2) - (otherMetrics.bounds.y + otherMetrics.bounds.h / 2))
          const aligned = overlap > 0 || centerGap <= glyphSize * 0.72
          return gap <= maxGap && aligned && (!otherTiny || gap <= punctuationClusterGap)
        }

        const gap = this.verticalBlockGap(metrics.bounds, otherMetrics.bounds)
        const overlap = this.horizontalOverlap(metrics.bounds, otherMetrics.bounds)
        const centerGap = Math.abs((metrics.bounds.x + metrics.bounds.w / 2) - (otherMetrics.bounds.x + otherMetrics.bounds.w / 2))
        const aligned = overlap > 0 || centerGap <= glyphSize * 0.72
        return gap <= maxGap && aligned && (!otherTiny || gap <= punctuationClusterGap)
      })
    },
    tightLineBounds(isInk: (x: number, y: number) => boolean, column: Column, line: Line): {top: number, bottom: number} | undefined {
      let minY = line.end
      let maxY = line.start

      for (let yy = line.start; yy < line.end; yy++) {
        for (let xx = column.start; xx < column.end; xx++) {
          if (!isInk(xx, yy)) continue
          minY = Math.min(minY, yy)
          maxY = Math.max(maxY, yy)
        }
      }

      if (maxY < minY) return undefined

      return {
        top: Math.max(line.start, minY - BLOCK_PADDING),
        bottom: Math.min(line.end - 1, maxY + BLOCK_PADDING),
      }
    },
    tightWordBlock(
      isInk: (x: number, y: number) => boolean,
      x: number,
      line: Line,
      w: number,
      lineBounds: {top: number, bottom: number},
    ): WordBlock | undefined {
      let minX = x + w
      let maxX = x

      for (let yy = line.start; yy < line.end; yy++) {
        for (let xx = x; xx < x + w; xx++) {
          if (!isInk(xx, yy)) continue
          minX = Math.min(minX, xx)
          maxX = Math.max(maxX, xx)
        }
      }

      if (maxX < minX) return undefined

      const xPadding = this.horizontalGlyphSidePadding(lineBounds.bottom - lineBounds.top + 1)
      const left = Math.max(x, minX - xPadding)
      const right = Math.min(x + w - 1, maxX + xPadding)

      return {
        x: left,
        y: lineBounds.top,
        w: right - left + 1,
        h: lineBounds.bottom - lineBounds.top + 1,
      }
    },
    isRuleLikeBlock(block: WordBlock): boolean {
      const longHorizontalRule = block.h <= 3 && block.w >= 48
      const longVerticalRule = block.w <= 3 && block.h >= 48
      return longHorizontalRule || longVerticalRule
    },
    isHorizontalRuleLikeBlock(block: WordBlock, glyphHeight: number): boolean {
      const longHorizontalRule = block.h <= 3 && block.w >= Math.max(48, glyphHeight * 2.2)
      const longVerticalRule = block.w <= 3 && block.h >= Math.max(48, glyphHeight * 2.2)
      return longHorizontalRule || longVerticalRule
    },
    isHorizontalRuleFragment(block: WordBlock, glyphHeight: number): boolean {
      if (block.w < Math.max(120, glyphHeight * 5)) return false
      if (block.h < 4 || block.h > Math.max(36, glyphHeight * 0.75)) return false
      return block.w >= block.h * 8
    },
    isHorizontalRuleFragmentLine(blocks: WordBlock[], glyphHeight: number): boolean {
      if (blocks.length === 0) return false
      const thinHeight = Math.max(6, glyphHeight * 0.18)
      const thinBlocks = blocks.filter(block => block.h <= thinHeight)
      if (thinBlocks.length < Math.ceil(blocks.length * 0.8)) return false
      const left = Math.min(...thinBlocks.map(block => block.x))
      const right = Math.max(...thinBlocks.map(block => block.x + block.w))
      const coveredWidth = thinBlocks.reduce((sum, block) => sum + block.w, 0)
      return right - left >= Math.max(120, glyphHeight * 4) && coveredWidth >= Math.max(48, glyphHeight * 2)
    },
    async renderReflowItems(
      sourceCanvas: HTMLCanvasElement,
      lines: WordLine[],
      imageRegions: ImageRegion[],
      manualImageRegions: ImageRegion[] = [],
      requestId?: number,
      effectiveRoi?: Roi,
    ): Promise<ReflowItem[]> {
      const sourceContext = this.canvasContext(sourceCanvas, true)
      if (!sourceContext) return []
      const sourceImageData = sourceContext.getImageData(0, 0, sourceCanvas.width, sourceCanvas.height)
      const edgeBackgroundLuma = this.estimateSliceBackgroundLuma(sourceImageData.data, sourceCanvas.width, sourceCanvas.height)
      const rendered = [] as ReflowItem[]
      const sliceCanvas = document.createElement('canvas')
      const sliceContext = this.canvasContext(sliceCanvas, true)
      if (!sliceContext) return []
      const imageItemsByRegion = new Map<ImageRegion, RenderedImageBlock | undefined>()
      imageRegions.forEach(region => imageItemsByRegion.set(region, this.renderImageBlock(sourceCanvas, sliceCanvas, sliceContext, region)))

      if (this.verticalText) {
        return await this.renderVerticalReflowItems(
          sourceCanvas,
          sourceImageData,
          edgeBackgroundLuma,
          sliceCanvas,
          sliceContext,
          lines,
          imageRegions,
          imageItemsByRegion,
          requestId,
          effectiveRoi,
        )
      }

      const glyphHeight = this.horizontalGlyphSourceHeight(lines)
      const imageSlots = this.horizontalImageSlots(imageRegions, lines)
      let wordCounter = 0

      for (let index = 0; index < lines.length; index++) {
        if (requestId !== undefined && requestId !== this.requestId) return []
        const line = lines[index]
        this.appendImageItems(rendered, sourceCanvas, sliceCanvas, sliceContext, imageSlots[index], imageItemsByRegion)
        const previousLine = lines[index - 1]
        const manualImageTrailingBlank = Boolean(
          previousLine &&
          this.manualImageOccupiesHorizontalTrailingBlank(previousLine, manualImageRegions, glyphHeight),
        )
        const previousBlankCue = Boolean(
          previousLine &&
          this.hasHorizontalParagraphBlankCue(previousLine, line, glyphHeight, manualImageTrailingBlank),
        )
        const manualImageColumnTransition = Boolean(
          previousLine &&
          this.manualImageExplainsHorizontalColumnTransition(previousLine, line, manualImageRegions, glyphHeight),
        )
        const startParagraph = this.isParagraphStart(line, previousLine, manualImageColumnTransition) || previousBlankCue
        let indent = 0
        if (startParagraph) {
          const lineIndent = this.lineIndentSourceWidth(line)
          indent = lineIndent > 0 ? lineIndent : (previousBlankCue ? this.horizontalParagraphIndentSourceWidth(line, glyphHeight) : 0)
        }
        if (startParagraph && rendered.length > 0) this.appendBreakIfNeeded(rendered)
        if (indent > 0) rendered.push({type: 'indent', sourceWidth: indent, width: this.scaledIndentWidth(indent)})

        const adjustedBlocks = [] as EdgeAdjustedBlock[]
        line.words.forEach(block => {
          if (block.w < 2 || block.h < 1 || this.isHorizontalRuleLikeBlock(block, glyphHeight)) return
          const renderBlock = this.expandShortHorizontalGlyphBlock(block, glyphHeight, sourceCanvas.height)
          adjustedBlocks.push(this.adjustBlockEdges(
            sourceImageData,
            renderBlock,
            true,
            true,
            edgeBackgroundLuma,
            {start: block.x, end: block.x + block.w},
          ))
        })
        if (adjustedBlocks.length === 0) continue

        const outputTop = Math.min(...adjustedBlocks.map(adjusted => adjusted.block.y))
        const outputBottom = Math.max(...adjustedBlocks.map(adjusted => adjusted.block.y + adjusted.block.h))
        const outputHeight = outputBottom - outputTop
        for (let bIdx = 0; bIdx < adjustedBlocks.length; bIdx++) {
          const {block: renderBlock, dirtyEdges} = adjustedBlocks[bIdx]
          const offsetY = renderBlock.y - outputTop
          sliceCanvas.width = renderBlock.w
          sliceCanvas.height = outputHeight
          this.fillWordSliceBackground(sliceContext, renderBlock.w, outputHeight)
          sliceContext.drawImage(sourceCanvas, renderBlock.x, renderBlock.y, renderBlock.w, renderBlock.h, 0, offsetY, renderBlock.w, renderBlock.h)
          this.boldenSourceCanvas(sliceContext, renderBlock.w, outputHeight)
          this.finishWordSlice(sliceContext, renderBlock.w, outputHeight)
          const sliceImgData = sliceContext.getImageData(0, 0, renderBlock.w, outputHeight)
          repairInvertedGlyphComponents(
            sliceImgData.data,
            renderBlock.w,
            outputHeight,
            sourceImageData.data,
            sourceCanvas.width,
            renderBlock,
            edgeBackgroundLuma,
            this.clampNumber(this.options.threshold, 50, 230, THRESHOLD),
            this.darkDisplay,
            0,
            offsetY,
          )
          sliceContext.putImageData(sliceImgData, 0, 0)
          this.clearDirtyBlockEdges(
            sliceContext,
            renderBlock.w,
            outputHeight,
            dirtyEdges,
            {x: 0, y: offsetY, w: renderBlock.w, h: renderBlock.h},
          )
          rendered.push({
            ...renderBlock,
            y: outputTop,
            h: outputHeight,
            type: 'word',
            src: this.reflowSliceDataUrl(sliceCanvas),
            height: outputHeight * this.textScale(),
          })
          wordCounter++
          if (wordCounter % 8 === 0 && requestId !== undefined) {
            await this.yieldLocalReflowFrame(requestId)
            if (requestId !== this.requestId) return []
          }
        }
        if (requestId !== undefined) {
          await this.yieldLocalReflowFrame(requestId)
          if (requestId !== this.requestId) return []
        }
      }
      this.appendImageItems(rendered, sourceCanvas, sliceCanvas, sliceContext, imageSlots[lines.length], imageItemsByRegion)

      if (rendered.length === 0) {
        const fallback = this.renderFallbackImageItem(sourceCanvas, sliceCanvas, sliceContext, effectiveRoi)
        if (fallback) rendered.push(fallback)
      }

      return rendered
    },
    adjustBlockEdges(
      source: ImageData,
      original: WordBlock,
      adjustHorizontalEdges: boolean = true,
      adjustVerticalEdges: boolean = true,
      backgroundLuma: number = 255,
      horizontalLimits?: Column,
    ): EdgeAdjustedBlock {
      let left = original.x
      let right = original.x + original.w
      let top = original.y
      let bottom = original.y + original.h
      const trimDistance = Math.max(2, Math.min(MAX_EDGE_TRIM, Math.round(original.h * 0.08)))
      const expansionDistance = Math.max(3, Math.min(MAX_EDGE_EXPANSION, Math.round(original.h * 0.16)))
      const dirtyEdges: BlockEdges = {left: false, right: false, top: false, bottom: false}

      if (adjustHorizontalEdges && this.verticalLineHasInk(source, left, top, bottom, backgroundLuma)) {
        const inner = this.findClearVerticalLine(source, left + 1, Math.min(right - 2, left + trimDistance), 1, top, bottom, backgroundLuma)
        if (inner !== undefined) left = inner
        else {
          const outer = this.findClearVerticalLine(
            source,
            left - 1,
            Math.max(horizontalLimits?.start ?? 0, left - expansionDistance),
            -1,
            top,
            bottom,
            backgroundLuma,
          )
          if (outer !== undefined) left = outer
          else if (!horizontalLimits) dirtyEdges.left = true
        }
      }

      if (adjustHorizontalEdges && this.verticalLineHasInk(source, right - 1, top, bottom, backgroundLuma)) {
        const inner = this.findClearVerticalLine(source, right - 2, Math.max(left + 1, right - 1 - trimDistance), -1, top, bottom, backgroundLuma)
        if (inner !== undefined) right = inner + 1
        else {
          const outer = this.findClearVerticalLine(
            source,
            right,
            Math.min(horizontalLimits?.end ? horizontalLimits.end - 1 : source.width - 1, right - 1 + expansionDistance),
            1,
            top,
            bottom,
            backgroundLuma,
          )
          if (outer !== undefined) right = outer + 1
          else if (!horizontalLimits) dirtyEdges.right = true
        }
      }

      if (adjustVerticalEdges && this.horizontalLineHasInk(source, top, left, right, backgroundLuma)) {
        const inner = this.findClearHorizontalLine(source, top + 1, Math.min(bottom - 2, top + trimDistance), 1, left, right, backgroundLuma)
        if (inner !== undefined) top = inner
        else {
          const outer = this.findClearHorizontalLine(source, top - 1, Math.max(0, top - expansionDistance), -1, left, right, backgroundLuma)
          if (outer !== undefined) top = outer
          else dirtyEdges.top = true
        }
      }

      if (adjustVerticalEdges && this.horizontalLineHasInk(source, bottom - 1, left, right, backgroundLuma)) {
        const inner = this.findClearHorizontalLine(source, bottom - 2, Math.max(top + 1, bottom - 1 - trimDistance), -1, left, right, backgroundLuma)
        if (inner !== undefined) bottom = inner + 1
        else {
          const outer = this.findClearHorizontalLine(source, bottom, Math.min(source.height - 1, bottom - 1 + expansionDistance), 1, left, right, backgroundLuma)
          if (outer !== undefined) bottom = outer + 1
          else dirtyEdges.bottom = true
        }
      }

      return {
        block: {x: left, y: top, w: right - left, h: bottom - top},
        dirtyEdges,
      }
    },
    findClearVerticalLine(
      source: ImageData,
      start: number,
      end: number,
      step: number,
      top: number,
      bottom: number,
      backgroundLuma: number,
    ): number | undefined {
      if ((step > 0 && start > end) || (step < 0 && start < end)) return undefined
      for (let x = start; step > 0 ? x <= end : x >= end; x += step) {
        if (!this.verticalLineHasInk(source, x, top, bottom, backgroundLuma)) return x
      }
      return undefined
    },
    findClearHorizontalLine(
      source: ImageData,
      start: number,
      end: number,
      step: number,
      left: number,
      right: number,
      backgroundLuma: number,
    ): number | undefined {
      if ((step > 0 && start > end) || (step < 0 && start < end)) return undefined
      for (let y = start; step > 0 ? y <= end : y >= end; y += step) {
        if (!this.horizontalLineHasInk(source, y, left, right, backgroundLuma)) return y
      }
      return undefined
    },
    verticalLineHasInk(source: ImageData, x: number, top: number, bottom: number, backgroundLuma: number): boolean {
      if (x < 0 || x >= source.width) return true
      for (let y = Math.max(0, top); y < Math.min(source.height, bottom); y++) {
        if (this.sourcePixelIsInk(source, x, y, backgroundLuma)) return true
      }
      return false
    },
    horizontalLineHasInk(source: ImageData, y: number, left: number, right: number, backgroundLuma: number): boolean {
      if (y < 0 || y >= source.height) return true
      for (let x = Math.max(0, left); x < Math.min(source.width, right); x++) {
        if (this.sourcePixelIsInk(source, x, y, backgroundLuma)) return true
      }
      return false
    },
    sourcePixelIsInk(source: ImageData, x: number, y: number, backgroundLuma: number): boolean {
      const offset = (y * source.width + x) * 4
      if (source.data[offset + 3] === 0) return false
      const luma = this.pixelLuma(source.data, offset)
      if (backgroundLuma < 128) return luma > Math.min(255, backgroundLuma + 12)
      return luma < Math.max(0, Math.min(EDGE_INK_THRESHOLD, backgroundLuma - 12))
    },
    clearDirtyBlockEdges(
      context: CanvasRenderingContext2D,
      width: number,
      height: number,
      dirtyEdges: BlockEdges,
      bounds: WordBlock = {x: 0, y: 0, w: width, h: height},
    ) {
      if (!dirtyEdges.left && !dirtyEdges.right && !dirtyEdges.top && !dirtyEdges.bottom) return
      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      const background = this.darkDisplay ? 0 : 255
      const setBackground = (x: number, y: number) => {
        if (x < 0 || x >= width || y < 0 || y >= height) return
        const offset = (y * width + x) * 4
        data[offset] = background
        data[offset + 1] = background
        data[offset + 2] = background
        data[offset + 3] = 255
      }
      const left = bounds.x
      const right = bounds.x + bounds.w - 1
      const top = bounds.y
      const bottom = bounds.y + bounds.h - 1

      if (dirtyEdges.left) for (let y = top; y <= bottom; y++) setBackground(left, y)
      if (dirtyEdges.right) for (let y = top; y <= bottom; y++) setBackground(right, y)
      if (dirtyEdges.top) for (let x = left; x <= right; x++) setBackground(x, top)
      if (dirtyEdges.bottom) for (let x = left; x <= right; x++) setBackground(x, bottom)
      context.putImageData(imageData, 0, 0)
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
      const topY = region.y
      let fallback = lines.length

      for (let index = 0; index < lines.length; index++) {
        const line = lines[index]
        if (!this.imageOverlapsLineColumn(region, line)) continue
        const lineCenterY = (line.line.start + line.line.end) / 2
        if (topY <= lineCenterY) return index
        fallback = index + 1
      }

      for (let index = 0; index < lines.length; index++) {
        const lineCenterY = (lines[index].line.start + lines[index].line.end) / 2
        if (topY <= lineCenterY) return index
      }

      return fallback
    },
    imageOverlapsLineColumn(region: ImageRegion, line: WordLine): boolean {
      const overlap = Math.max(0, Math.min(region.x + region.w, line.column.end) - Math.max(region.x, line.column.start))
      return overlap >= Math.min(region.w, line.column.end - line.column.start) * 0.25
    },
    appendImageItems(
      rendered: ReflowItem[],
      sourceCanvas: HTMLCanvasElement,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      imageRegions: ImageRegion[] = [],
      imageItemsByRegion?: Map<ImageRegion, RenderedImageBlock | undefined>,
    ) {
      imageRegions.forEach(region => {
        const image = imageItemsByRegion ? imageItemsByRegion.get(region) : this.renderImageBlock(sourceCanvas, sliceCanvas, sliceContext, region)
        if (!image) return
        this.appendBreakIfNeeded(rendered)
        rendered.push(image)
        rendered.push({type: 'break'})
      })
    },
    appendBreakIfNeeded(items: ReflowItem[]) {
      if (items.length > 0 && items[items.length - 1].type !== 'break') items.push({type: 'break'})
    },
    renderImageBlock(
      sourceCanvas: HTMLCanvasElement,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      region: ImageRegion,
    ): RenderedImageBlock | undefined {
      const source = this.clampRoi(region, sourceCanvas.width, sourceCanvas.height)
      if (source.w < 2 || source.h < 2) return undefined

      sliceCanvas.width = source.w
      sliceCanvas.height = source.h
      sliceContext.imageSmoothingEnabled = true
      sliceContext.imageSmoothingQuality = 'high'
      this.fillWordSliceBackground(sliceContext, source.w, source.h)
      sliceContext.drawImage(sourceCanvas, source.x, source.y, source.w, source.h, 0, 0, source.w, source.h)
      if (this.darkDisplay) {
        this.normalizeImageSliceForDarkDisplay(sliceContext, source.w, source.h)
      } else if (this.shouldNormalizeImageSliceForDisplay(sliceContext, source.w, source.h)) {
        this.finishWordSlice(sliceContext, source.w, source.h)
      }
      return {
        ...source,
        type: 'image',
        src: this.reflowSliceDataUrl(sliceCanvas),
        sourceWidth: source.w,
        sourceHeight: source.h,
        ...this.scaledImageDimensions(source.w, source.h),
      }
    },
    shouldNormalizeImageSliceForDisplay(context: CanvasRenderingContext2D, width: number, height: number): boolean {
      if (!this.darkDisplay) return false
      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      const pixels = Math.max(1, width * height)
      const step = Math.max(1, Math.round(Math.sqrt(pixels / 12000)))
      let sampled = 0
      let colored = 0

      for (let y = 0; y < height; y += step) {
        for (let x = 0; x < width; x += step) {
          const offset = (y * width + x) * 4
          if (data[offset + 3] === 0) continue
          const max = Math.max(data[offset], data[offset + 1], data[offset + 2])
          const min = Math.min(data[offset], data[offset + 1], data[offset + 2])
          sampled++
          if (max - min >= 28 && max > 36) colored++
        }
      }

      return sampled > 0 && colored / sampled <= 0.03
    },
    normalizeImageSliceForDarkDisplay(context: CanvasRenderingContext2D, width: number, height: number) {
      const imageData = context.getImageData(0, 0, width, height)
      const data = imageData.data
      if (this.isGrayscaleImage(data, width, height)) {
        this.invertGrayscaleImage(data, width, height)
        context.putImageData(imageData, 0, 0)
        return
      }
      const background = this.edgeLightBackgroundMask(data, width, height)
      const foreground = new Uint8Array(width * height)
      const threshold = Math.min(120, Math.floor(this.clampNumber(this.options.threshold, 50, 230, THRESHOLD) / 2))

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
    isGrayscaleImage(data: Uint8ClampedArray, width: number, height: number): boolean {
      const pixels = Math.max(1, width * height)
      const step = Math.max(1, Math.round(Math.sqrt(pixels / 12000)))
      let sampled = 0
      let colored = 0

      for (let y = 0; y < height; y += step) {
        for (let x = 0; x < width; x += step) {
          const offset = (y * width + x) * 4
          if (data[offset + 3] === 0) continue
          const max = Math.max(data[offset], data[offset + 1], data[offset + 2])
          const min = Math.min(data[offset], data[offset + 1], data[offset + 2])
          sampled++
          if (max - min >= 28 && max > 36) colored++
        }
      }

      return sampled > 0 && colored / sampled <= 0.03
    },
    invertGrayscaleImage(data: Uint8ClampedArray, width: number, height: number) {
      for (let index = 0; index < width * height; index++) {
        const offset = index * 4
        if (data[offset + 3] === 0) continue
        data[offset] = 255 - data[offset]
        data[offset + 1] = 255 - data[offset + 1]
        data[offset + 2] = 255 - data[offset + 2]
      }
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
    scaledImageDimensions(sourceWidth: number, sourceHeight: number): {width: number, height: number} {
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const maxWidth = typeof this.columnContentWidth === 'function'
        ? this.columnContentWidth()
        : Math.max(1, targetWidth - (typeof this.horizontalContentPadding === 'function' ? this.horizontalContentPadding() * 2 : 32))
      const maxHeight = Math.max(80, this.pageContentHeight() - 32)
      return fitReflowImageDimensions(sourceWidth, sourceHeight, maxWidth, maxHeight, this.textScale())
    },
    horizontalGlyphSourceHeight(lines: WordLine[]): number {
      const heights = lines.flatMap(line =>
        line.words
          .filter(word => word.w >= 2 && word.h >= 2 && !this.isRuleLikeBlock(word))
          .map(word => word.h),
      )
      if (heights.length === 0) return 12
      return Math.max(8, this.medianNumber(heights))
    },
    expandShortHorizontalGlyphBlock(block: WordBlock, glyphHeight: number, sourceHeight: number): WordBlock {
      if (block.h >= glyphHeight * 0.45 || block.w < glyphHeight * 0.45) return block
      const targetHeight = Math.round(glyphHeight)
      const center = block.y + block.h / 2
      const y = this.clampNumber(Math.floor(center - targetHeight / 2), 0, Math.max(0, sourceHeight - targetHeight), 0)
      return {
        ...block,
        y,
        h: Math.min(sourceHeight - y, targetHeight),
      }
    },
    horizontalGlyphSidePadding(glyphHeight: number): number {
      return Math.max(2, Math.min(6, Math.round(glyphHeight * 0.1)))
    },
    async renderVerticalReflowItems(
      sourceCanvas: HTMLCanvasElement,
      sourceImageData: ImageData,
      edgeBackgroundLuma: number,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      lines: WordLine[],
      imageRegions: ImageRegion[],
      imageItemsByRegion: Map<ImageRegion, RenderedImageBlock | undefined>,
      requestId?: number,
      effectiveRoi?: Roi,
    ): Promise<ReflowItem[]> {
      const rendered = [] as ReflowItem[]
      const imageSlots = this.verticalImageSlots(imageRegions, lines)
      let wordCounter = 0

      for (let index = 0; index < lines.length; index++) {
        if (requestId !== undefined && requestId !== this.requestId) return []
        const line = lines[index]
        this.appendImageItems(rendered, sourceCanvas, sliceCanvas, sliceContext, imageSlots[index], imageItemsByRegion)
        const startParagraph = this.isVerticalParagraphStart(line, lines[index - 1])
        if (startParagraph && rendered.length > 0) this.appendBreakIfNeeded(rendered)

        const indent = verticalReflowLineIndent(
          this.verticalLineIndentSourceHeight(line),
          startParagraph,
          this.verticalParagraphIndentSourceHeight(line),
        )
        if (indent > 0) rendered.push({type: 'indent', sourceWidth: indent, width: this.scaledVerticalIndentHeight(indent)})

        for (let bIdx = 0; bIdx < line.words.length; bIdx++) {
          const block = line.words[bIdx]
          if (block.w < 2 || block.h < 2 || this.isRuleLikeBlock(block)) continue
          const renderBlock = this.paddedVerticalGlyphBlock(block, sourceCanvas.width, sourceCanvas.height)
          const adjusted = this.adjustBlockEdges(sourceImageData, renderBlock.source, false, true, edgeBackgroundLuma)
          const source = adjusted.block
          const offsetX = renderBlock.offsetX + source.x - renderBlock.source.x
          const offsetY = renderBlock.offsetY + source.y - renderBlock.source.y
          sliceCanvas.width = renderBlock.outputWidth
          sliceCanvas.height = renderBlock.outputHeight
          this.fillWordSliceBackground(sliceContext, renderBlock.outputWidth, renderBlock.outputHeight)
          sliceContext.drawImage(
            sourceCanvas,
            source.x,
            source.y,
            source.w,
            source.h,
            offsetX,
            offsetY,
            source.w,
            source.h,
          )
          this.boldenSourceCanvas(sliceContext, renderBlock.outputWidth, renderBlock.outputHeight)
          this.finishWordSlice(sliceContext, renderBlock.outputWidth, renderBlock.outputHeight)
          const sliceImgData = sliceContext.getImageData(0, 0, renderBlock.outputWidth, renderBlock.outputHeight)
          repairInvertedGlyphComponents(
            sliceImgData.data,
            renderBlock.outputWidth,
            renderBlock.outputHeight,
            sourceImageData.data,
            sourceCanvas.width,
            source,
            edgeBackgroundLuma,
            this.clampNumber(this.options.threshold, 50, 230, THRESHOLD),
            this.darkDisplay,
            offsetX,
            offsetY,
          )
          sliceContext.putImageData(sliceImgData, 0, 0)
          this.clearDirtyBlockEdges(
            sliceContext,
            renderBlock.outputWidth,
            renderBlock.outputHeight,
            adjusted.dirtyEdges,
            {x: offsetX, y: offsetY, w: source.w, h: source.h},
          )
          rendered.push({
            x: block.x,
            y: block.y,
            w: renderBlock.outputWidth,
            h: renderBlock.outputHeight,
            type: 'word',
            src: this.reflowSliceDataUrl(sliceCanvas),
            height: renderBlock.outputHeight * this.textScale(),
          })
          wordCounter++
          if (wordCounter % 8 === 0 && requestId !== undefined) {
            await this.yieldLocalReflowFrame(requestId)
            if (requestId !== this.requestId) return []
          }
        }
        if (requestId !== undefined) {
          await this.yieldLocalReflowFrame(requestId)
          if (requestId !== this.requestId) return []
        }
      }
      this.appendImageItems(rendered, sourceCanvas, sliceCanvas, sliceContext, imageSlots[lines.length], imageItemsByRegion)

      if (rendered.length === 0) {
        const fallback = this.renderFallbackImageItem(sourceCanvas, sliceCanvas, sliceContext, effectiveRoi)
        if (fallback) rendered.push(fallback)
      }

      return rendered
    },
    renderFallbackImageItem(
      sourceCanvas: HTMLCanvasElement,
      sliceCanvas: HTMLCanvasElement,
      sliceContext: CanvasRenderingContext2D,
      roi?: Roi,
    ): ReflowItem | undefined {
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
      if (this.darkDisplay) {
        this.normalizeImageSliceForDarkDisplay(sliceContext, outW, outH)
      }
      const dataUrl = this.reflowSliceDataUrl(sliceCanvas)
      return {
        type: 'image',
        src: dataUrl,
        x: source.x,
        y: source.y,
        w: source.w,
        h: source.h,
        width: Math.min(this.targetWidth, source.w * this.textScale()),
        isFallback: true,
      } as any
    },
    verticalImageSlots(imageRegions: ImageRegion[], lines: WordLine[]): ImageRegion[][] {
      const slots = Array.from({length: lines.length + 1}, () => [] as ImageRegion[])
      imageRegions.forEach(region => {
        slots[this.verticalImageSlot(region, lines)].push(region)
      })
      return slots.map(regions => regions.sort((a, b) => a.y - b.y || a.x - b.x))
    },
    verticalImageSlot(region: ImageRegion, lines: WordLine[]): number {
      if (lines.length === 0) return 0
      const centerX = region.x + region.w / 2

      for (let index = 0; index < lines.length; index++) {
        const lineCenterX = (lines[index].column.start + lines[index].column.end) / 2
        if (this.verticalDirection === 'rtl' ? centerX >= lineCenterX : centerX <= lineCenterX) return index
      }

      return lines.length
    },
    paddedVerticalGlyphBlock(
      block: WordBlock,
      sourceWidth: number,
      sourceHeight: number,
    ): {source: WordBlock, outputWidth: number, outputHeight: number, offsetX: number, offsetY: number} {
      const horizontalPadding = Math.max(2, Math.min(8, Math.round(block.w * 0.18)))
      const verticalPadding = Math.max(2, Math.min(6, Math.round(block.w * 0.14)))
      const x = Math.max(0, block.x - horizontalPadding)
      const y = Math.max(0, block.y - verticalPadding)
      const right = Math.min(sourceWidth, block.x + block.w + horizontalPadding)
      const bottom = Math.min(sourceHeight, block.y + block.h + verticalPadding)
      const source = {
        x,
        y,
        w: Math.max(1, right - x),
        h: Math.max(1, bottom - y),
      }
      return {
        source,
        outputWidth: block.w + horizontalPadding * 2,
        outputHeight: block.h + verticalPadding * 2,
        offsetX: horizontalPadding - (block.x - x),
        offsetY: verticalPadding - (block.y - y),
      }
    },
    isVerticalParagraphStart(line: WordLine, previousLine: WordLine | undefined): boolean {
      if (!previousLine) return false
      const previousBottom = this.verticalLineBottom(previousLine)
      if (previousBottom === undefined) return false

      const blankTail = previousLine.line.end - previousBottom
      const charHeight = Math.max(
        this.verticalCharacterSourceHeight(line),
        this.verticalCharacterSourceHeight(previousLine),
      )
      return hasVerticalParagraphBlankTail(blankTail, charHeight)
    },
    verticalLineBottom(line: WordLine): number | undefined {
      const words = line.words.filter(word => !this.isRuleLikeBlock(word))
      if (words.length === 0) return undefined
      return Math.max(...words.map(word => word.y + word.h))
    },
    verticalParagraphIndentSourceHeight(line: WordLine): number {
      return Math.round(this.verticalCharacterSourceHeight(line) * 2)
    },
    verticalLineIndentSourceHeight(line: WordLine): number {
      const firstWord = line.words[0]
      if (!firstWord) return 0
      const rawIndent = Math.max(0, firstWord.y - line.line.start)
      const indentThreshold = Math.max(6, firstWord.w * 0.3)
      if (rawIndent < indentThreshold) return 0
      return rawIndent
    },
    verticalCharacterSourceHeight(line: WordLine): number {
      const heights = line.words
        .filter(word => word.w >= 2 && word.h >= 2 && !this.isRuleLikeBlock(word))
        .map(word => Math.min(word.h, Math.max(word.w * 1.8, word.w + 4)))
      if (heights.length === 0) return Math.max(8, line.column.end - line.column.start)
      return Math.max(8, this.medianNumber(heights))
    },
    medianNumber(values: number[]): number {
      if (values.length === 0) return 0
      const sorted = values.slice().sort((a, b) => a - b)
      const middle = Math.floor(sorted.length / 2)
      if (sorted.length % 2 === 1) return sorted[middle]
      return (sorted[middle - 1] + sorted[middle]) / 2
    },
    scaledVerticalIndentHeight(sourceHeight: number): number {
      const maxIndent = Math.max(0, this.pageContentHeight() * 0.35)
      return Math.min(maxIndent, sourceHeight * this.textScale())
    },
    boldenSourceCanvas(targetContext: CanvasRenderingContext2D, width: number, height: number) {
      if (this.controlMatchBackgroundMode === 'original') return
      if (this.reflowAlgorithmMode() === 'koreader') {
        this.boldenSourceCanvasKoreader(targetContext, width, height)
        return
      }
      const strength = this.strokeStrength
      if (strength <= 0) return

      const threshold = Math.min(245, this.clampNumber(this.options.threshold, 50, 230, THRESHOLD) + 18)
      const imageData = targetContext.getImageData(0, 0, width, height)
      const data = imageData.data
      const original = new Uint8ClampedArray(data)
      let mask = new Uint8Array(width * height)
      let maskIndexes = [] as number[]

      for (let i = 0; i < width * height; i++) {
        const offset = i * 4
        const alpha = original[offset + 3]
        if (alpha === 0) continue
        const luma = 0.299 * original[offset] + 0.587 * original[offset + 1] + 0.114 * original[offset + 2]
        if (luma < threshold) {
          mask[i] = 1
          maskIndexes.push(i)
        }
      }

      // Ink can expand into exterior paper, but not into a sealed glyph counter.
      // Filling those counters is especially visible in dense CJK characters.
      const exterior = this.exteriorPaperMask(mask, width, height)
      const fullPasses = Math.floor(strength)
      const fractional = strength - fullPasses
      for (let pass = 0; pass < fullPasses; pass++) {
        const expanded = this.expandedInkMask(mask, maskIndexes, width, height, exterior)
        mask = expanded.mask
        maskIndexes = expanded.indexes
      }

      if (fullPasses > 0) this.applyInkMask(data, maskIndexes)

      if (fractional > 0) {
        this.applyFractionalInkExpansion(data, maskIndexes, width, height, fractional)
      }

      targetContext.putImageData(imageData, 0, 0)
    },
    boldenSourceCanvasKoreader(targetContext: CanvasRenderingContext2D, width: number, height: number) {
      if (this.controlMatchBackgroundMode === 'original') return
      const strength = this.strokeStrength
      if (strength <= 0) return

      const threshold = Math.min(245, this.clampNumber(this.options.threshold, 50, 230, THRESHOLD) + 18)
      const imageData = targetContext.getImageData(0, 0, width, height)
      const data = imageData.data
      const original = new Uint8ClampedArray(data)
      const foreground = this.textForegroundMask(original, width, height, threshold)
      const expansion = new Float32Array(width * height)
      const fullPasses = Math.floor(strength)
      const fractional = strength - fullPasses

      for (let i = 0; i < foreground.length; i++) {
        if (!foreground[i]) continue
        expansion[i] = Math.max(expansion[i], Math.min(1, 0.45 + fractional * 0.35))
        const y = Math.floor(i / width)
        const x = i - y * width
        for (let dy = -fullPasses; dy <= fullPasses; dy++) {
          const ny = y + dy
          if (ny < 0 || ny >= height) continue
          for (let dx = -fullPasses; dx <= fullPasses; dx++) {
            const distance = Math.abs(dx) + Math.abs(dy)
            if (distance === 0 || distance > fullPasses) continue
            const nx = x + dx
            if (nx < 0 || nx >= width) continue
            const influence = Math.max(0, 1 - distance / (fullPasses + 1)) * 0.72
            const index = ny * width + nx
            expansion[index] = Math.max(expansion[index], influence)
          }
        }
        if (fractional > 0) {
          for (const [dx, dy] of [[1, 0], [-1, 0], [0, 1], [0, -1]] as Array<[number, number]>) {
            const nx = x + dx
            const ny = y + dy
            if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue
            const index = ny * width + nx
            expansion[index] = Math.max(expansion[index], fractional * 0.32)
          }
        }
      }

      for (let i = 0; i < expansion.length; i++) {
        const influence = expansion[i]
        if (influence <= 0) continue
        this.darkenPixel(data, i * 4, influence)
      }
      targetContext.putImageData(imageData, 0, 0)
    },
    textForegroundMask(data: Uint8ClampedArray, width: number, height: number, threshold: number): Uint8Array {
      const foreground = new Uint8Array(width * height)
      const strongThreshold = Math.max(18, threshold - 42)
      for (let i = 0; i < foreground.length; i++) {
        const offset = i * 4
        if (data[offset + 3] === 0) continue
        if (this.pixelLuma(data, offset) <= strongThreshold) foreground[i] = 1
      }

      for (let y = 0; y < height; y++) {
        for (let x = 0; x < width; x++) {
          const index = y * width + x
          if (foreground[index]) continue
          const offset = index * 4
          if (data[offset + 3] === 0 || this.pixelLuma(data, offset) >= threshold) continue
          if (this.hasTextMaskNeighbor(foreground, width, height, x, y)) foreground[index] = 1
        }
      }
      return foreground
    },
    hasTextMaskNeighbor(mask: Uint8Array, width: number, height: number, x: number, y: number): boolean {
      for (let dy = -1; dy <= 1; dy++) {
        const ny = y + dy
        if (ny < 0 || ny >= height) continue
        for (let dx = -1; dx <= 1; dx++) {
          if (dx === 0 && dy === 0) continue
          const nx = x + dx
          if (nx >= 0 && nx < width && mask[ny * width + nx]) return true
        }
      }
      return false
    },
    exteriorPaperMask(mask: Uint8Array, width: number, height: number): Uint8Array {
      const exterior = new Uint8Array(width * height)
      const queue = [] as number[]
      const add = (x: number, y: number) => {
        if (x < 0 || x >= width || y < 0 || y >= height) return
        const index = y * width + x
        if (mask[index] || exterior[index]) return
        exterior[index] = 1
        queue.push(index)
      }

      for (let x = 0; x < width; x++) {
        add(x, 0)
        add(x, height - 1)
      }
      for (let y = 1; y < height - 1; y++) {
        add(0, y)
        add(width - 1, y)
      }

      for (let cursor = 0; cursor < queue.length; cursor++) {
        const index = queue[cursor]
        const y = Math.floor(index / width)
        const x = index - y * width
        add(x - 1, y)
        add(x + 1, y)
        add(x, y - 1)
        add(x, y + 1)
      }
      return exterior
    },
    expandedInkMask(mask: Uint8Array, sourceIndexes: number[], width: number, height: number, exterior?: Uint8Array): {mask: Uint8Array, indexes: number[]} {
      const expanded = new Uint8Array(mask)
      const indexes = sourceIndexes.slice()
      for (const i of sourceIndexes) {
        const y = Math.floor(i / width)
        const x = i - y * width
        for (let dy = -1; dy <= 1; dy++) {
          const ny = y + dy
          if (ny < 0 || ny >= height) continue
          for (let dx = -1; dx <= 1; dx++) {
            const nx = x + dx
            if (nx < 0 || nx >= width) continue
            const ni = ny * width + nx
            if (expanded[ni] || (exterior && !exterior[ni])) continue
            expanded[ni] = 1
            indexes.push(ni)
          }
        }
      }
      return {mask: expanded, indexes}
    },
    applyInkMask(data: Uint8ClampedArray, indexes: number[]) {
      for (const i of indexes) {
        const offset = i * 4
        data[offset] = Math.min(data[offset], 0)
        data[offset + 1] = Math.min(data[offset + 1], 0)
        data[offset + 2] = Math.min(data[offset + 2], 0)
        data[offset + 3] = 255
      }
    },
    applyFractionalInkExpansion(data: Uint8ClampedArray, indexes: number[], width: number, height: number, strength: number) {
      for (const i of indexes) {
        const y = Math.floor(i / width)
        const x = i - y * width
        const centerOffset = i * 4
        this.darkenPixel(data, centerOffset, Math.min(1, strength))
        for (let dy = -1; dy <= 1; dy++) {
          const ny = y + dy
          if (ny < 0 || ny >= height) continue
          for (let dx = -1; dx <= 1; dx++) {
            if (dx === 0 && dy === 0) continue
            const nx = x + dx
            if (nx < 0 || nx >= width) continue
            const influence = strength * (Math.abs(dx) + Math.abs(dy) === 1 ? 0.7 : 0.45)
            this.darkenPixel(data, (ny * width + nx) * 4, influence)
          }
        }
      }
    },
    darkenPixel(data: Uint8ClampedArray, offset: number, influence: number) {
      const clampedInfluence = Math.max(0, Math.min(1, influence))
      data[offset] = Math.round(data[offset] * (1 - clampedInfluence))
      data[offset + 1] = Math.round(data[offset + 1] * (1 - clampedInfluence))
      data[offset + 2] = Math.round(data[offset + 2] * (1 - clampedInfluence))
    },
    isParagraphStart(line: WordLine, previousLine: WordLine | undefined, ignoreColumnChange: boolean = false): boolean {
      if (!previousLine) return true
      if (!ignoreColumnChange && (line.column.start !== previousLine.column.start || line.column.end !== previousLine.column.end)) return true

      const currentHeight = line.words[0]?.h || line.line.end - line.line.start

      const indent = this.rawLineIndent(line)
      const previousIndent = this.rawLineIndent(previousLine)
      const indentThreshold = Math.max(12, currentHeight * 1.4)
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
      const indentThreshold = Math.max(MIN_INDENT, firstWord.h * 0.3)
      const maxParagraphIndent = Math.max(firstWord.h * 5, (line.column.end - line.column.start) * 0.18)
      if (rawIndent < indentThreshold || rawIndent > maxParagraphIndent) return 0
      return rawIndent
    },
    horizontalParagraphIndentSourceWidth(line: WordLine, glyphHeight: number): number {
      const glyphWidth = Math.max(8, this.horizontalCharacterSourceWidth(line.words) || glyphHeight)
      return Math.round(glyphWidth * 2)
    },
    horizontalCharacterSourceWidth(words: WordBlock[]): number {
      const widths = words
        .filter(word => word.w >= 2 && word.h >= 2 && !this.isRuleLikeBlock(word))
        .map(word => Math.min(word.w, Math.max(word.h * 1.8, word.h + 4)))
      if (widths.length === 0) return 0
      return Math.max(8, this.medianNumber(widths))
    },
    hasHorizontalParagraphBlankCue(
      line: WordLine,
      nextLine: WordLine,
      glyphHeight: number,
      ignoreTrailingBlank: boolean = false,
    ): boolean {
      const words = line.words
        .filter(word => word.w >= 2 && word.h >= 2 && !this.isRuleLikeBlock(word))
        .slice()
        .sort((a, b) => a.x - b.x)
      if (words.length === 0) return false

      const glyphWidth = Math.max(8, this.horizontalCharacterSourceWidth(words) || glyphHeight)
      const firstWord = words[0]
      const nextFirstWord = nextLine.words
        .filter(word => word.w >= 2 && word.h >= 2 && !this.isRuleLikeBlock(word))
        .slice()
        .sort((a, b) => a.x - b.x)[0]
      const lineIndent = Math.max(0, firstWord.x - line.column.start)
      const nextIndent = nextFirstWord ? Math.max(0, nextFirstWord.x - nextLine.column.start) : 0
      const sameNarrowColumn = Boolean(
        nextFirstWord &&
        line.column.start === nextLine.column.start &&
        line.column.end === nextLine.column.end &&
        lineIndent >= glyphWidth * 2 &&
        nextIndent >= glyphWidth * 2 &&
        Math.abs(firstWord.x - nextFirstWord.x) <= glyphWidth * 1.25,
      )
      if (sameNarrowColumn) return false

      const blankThreshold = Math.max(12, glyphWidth * 2)
      const lastWord = words[words.length - 1]
      const trailingBlank = line.column.end - (lastWord.x + lastWord.w)
      if (!ignoreTrailingBlank && trailingBlank >= blankThreshold) return true

      return words.some((word, index) => {
        const nextWord = words[index + 1]
        return nextWord ? nextWord.x - (word.x + word.w) >= blankThreshold : false
      })
    },
    manualImageOccupiesHorizontalTrailingBlank(line: WordLine, manualRegions: ImageRegion[], glyphHeight: number): boolean {
      const bounds = this.horizontalLineBlockBounds(line)
      if (!bounds) return false
      const overlapTolerance = Math.max(8, glyphHeight * 0.35)
      const gapTolerance = Math.max(12, glyphHeight * 2)

      return manualRegions.some(region => {
        const verticalOverlap = Math.max(0, Math.min(line.line.end, region.y + region.h) - Math.max(line.line.start, region.y))
        const gap = region.x - bounds.end
        return verticalOverlap > 0 &&
          region.x < line.column.end &&
          region.x + region.w > bounds.end &&
          gap >= -overlapTolerance &&
          gap <= gapTolerance
      })
    },
    manualImageExplainsHorizontalColumnTransition(
      line: WordLine,
      nextLine: WordLine,
      manualRegions: ImageRegion[],
      glyphHeight: number,
    ): boolean {
      if (line.column.start === nextLine.column.start && line.column.end === nextLine.column.end) return false
      const bounds = this.horizontalLineBlockBounds(line)
      const nextBounds = this.horizontalLineBlockBounds(nextLine)
      if (!bounds || !nextBounds) return false
      const sourceGap = nextLine.line.start - line.line.end
      if (sourceGap > Math.max(12, glyphHeight * 1.5)) return false

      const overlapTolerance = Math.max(8, glyphHeight * 0.35)
      const gapTolerance = Math.max(12, glyphHeight * 2)
      return manualRegions.some(region => {
        const verticalOverlap = Math.max(0, Math.min(line.line.end, region.y + region.h) - Math.max(line.line.start, region.y))
        const gap = region.x - bounds.end
        return verticalOverlap > 0 &&
          gap >= -overlapTolerance &&
          gap <= gapTolerance &&
          nextBounds.end > region.x + overlapTolerance
      })
    },
    scaledIndentWidth(sourceWidth: number): number {
      const targetWidth = (typeof this.pageContentWidth === 'function' ? this.pageContentWidth() : 0) || this.targetWidth
      const maxIndent = Math.max(0, (targetWidth - 32) * 0.45)
      return Math.min(maxIndent, sourceWidth * this.textScale())
    },
    textScale(): number {
      return this.textScalePercent / 100
    },
    setTextScale(event: Event) {
      const target = event.target as HTMLInputElement
      this.$emit('text-scale-change', this.clampNumber(Number(target.value), 10, 140, WORD_SCALE * 100))
    },
    adjustTextScale(delta: number) {
      this.$emit('text-scale-change', this.clampNumber(this.textScalePercent + delta, 10, 140, WORD_SCALE * 100))
    },
    setProcessingMode(event: Event) {
      const target = event.target as HTMLSelectElement
      this.$emit('processing-mode-change', target.value === 'server' ? 'server' : 'local')
    },
    setRotation(event: Event) {
      const target = event.target as HTMLSelectElement
      this.$emit('rotation-change', this.normalizedRotation(Number(target.value)))
    },
    setPrefetchAhead(event: Event) {
      const target = event.target as HTMLSelectElement | null
      if (!target) return
      const value = Math.max(0, Math.min(10, Math.round(Number(target.value) || 0)))
      this.$emit('prefetch-ahead-change', value)
    },
    setDisplayColumns(event: Event) {
      const target = event.target as HTMLSelectElement | null
      if (!target) return
      const val = target.value
      this.pendingDisplayColumns = val === '1' || val === '2' ? val : 'auto'
      this.$emit('display-columns-change', this.pendingDisplayColumns)
      if (this.reflowItems.length > 0) {
        this.rescaleReflowItems()
      }
      this.repaginate()
    },
    setColumnCount(event: Event) {
      const target = event.target as HTMLSelectElement
      this.pendingColumnCount = Math.round(this.clampNumber(Number(target.value), 1, 4, 1))
    },
    setSkewCorrection(event: Event) {
      const target = event.target as HTMLInputElement
      this.pendingSkewCorrection = this.normalizedSkewCorrection(Number(target.value))
    },
    adjustSkewCorrection(delta: number) {
      this.pendingSkewCorrection = this.normalizedSkewCorrection(this.controlSkewCorrection + delta)
    },
    setDeskewUseCropRegion(event: Event) {
      const target = event.target as HTMLInputElement
      if (this.cropRegionCount !== 1 && target.checked) {
        target.checked = false
        this.pendingDeskewUseCropRegion = false
        this.$emit('deskew-use-crop-region-change', false)
        return
      }
      this.pendingDeskewUseCropRegion = target.checked
      this.$emit('deskew-use-crop-region-change', target.checked)
      this.forceReflow()
    },
    async setAutoSkewCorrection(event: Event) {
      const target = event.target as HTMLInputElement
      this.pendingAutoSkewCorrection = target.checked
      this.$emit('auto-skew-correction-change', target.checked)
      if (this.cropMode || this.deferReflow) {
        this.revokePreparedCropObjectUrl()
        await this.ensureCropImage(this.controlSkewCorrection)
      } else {
        this.reflow()
      }
    },
    setCropSkewCorrection(event: Event) {
      const target = event.target as HTMLInputElement
      this.updateCropSkewCorrection(Number(target.value), true)
    },
    adjustCropSkewCorrection(delta: number) {
      this.updateCropSkewCorrection(this.controlSkewCorrection + delta)
    },
    updateCropSkewCorrection(value: number, deferPreparation: boolean = false) {
      const skewCorrection = this.normalizedSkewCorrection(value)
      this.pendingSkewCorrection = skewCorrection
      if (deferPreparation) this.scheduleCropImagePreparation(skewCorrection)
      else this.ensureCropImage(skewCorrection)
    },
    setVerticalText(event: Event) {
      const target = event.target as HTMLSelectElement
      this.pendingVerticalText = target.value === 'vertical'
    },
    setVerticalDirection(event: Event) {
      const target = event.target as HTMLSelectElement
      this.pendingVerticalDirection = target.value === 'ltr' ? 'ltr' : 'rtl'
    },
    setStrokeStrength(event: Event) {
      const target = event.target as HTMLInputElement
      this.pendingStrokeStrength = this.roundStrokeStrength(Number(target.value))
    },
    adjustStrokeStrength(delta: number) {
      this.pendingStrokeStrength = this.roundStrokeStrength(this.controlStrokeStrength + delta)
    },
    setImageQuality(event: Event) {
      const target = event.target as HTMLSelectElement
      this.pendingImageQuality = this.normalizedImageQuality(Number(target.value))
    },
    setAlgorithmMode(event: Event) {
      const target = event.target as HTMLSelectElement
      this.$emit('algorithm-mode-change', target.value === 'koreader' ? 'koreader' : 'original')
    },
    setFormulaProtection(event: Event) {
      const target = event.target as HTMLInputElement
      this.pendingFormulaProtection = target.checked
      this.$emit('formula-protection-change', target.checked)
    },
    setContrastEnhancement(event: Event) {
      const target = event.target as HTMLInputElement
      this.pendingContrastEnhancement = target.checked
      this.$emit('contrast-enhancement-change', target.checked)
    },
    setMatchBackground(event: Event) {
      const target = event.target as HTMLInputElement
      this.pendingMatchBackground = target.checked
    },
    setMatchBackgroundMode(event: Event) {
      const target = event.target as HTMLSelectElement
      this.pendingMatchBackgroundMode = target.value === 'original'
        ? 'original'
        : target.value === 'monochrome' ? 'monochrome' : 'grayscale'
    },
    setOptimizeBackground(event: Event) {
      const target = event.target as HTMLSelectElement
      const value = target.value === 'clean' || target.value === 'normalize'
        ? target.value
        : 'none'
      this.pendingOptimizeBackground = value
      this.pendingRemoveBackground = value
      this.$emit('optimize-background-change', value)
      this.$emit('remove-background-change', value)
      if (this.cropMode || this.deferReflow) {
        this.ensureCropImage(this.controlSkewCorrection)
      } else {
        this.reflow()
      }
    },
    setRemoveBackground(event: Event) {
      this.setOptimizeBackground(event)
    },
    setRemoveWatermark(event: Event) {
      const target = event.target as HTMLSelectElement
      const value = target.value === 'light' || target.value === 'color'
        ? target.value
        : 'none'
      this.pendingRemoveWatermark = value
      this.$emit('remove-watermark-change', value)
      if (this.cropMode || this.deferReflow) {
        this.ensureCropImage(this.controlSkewCorrection)
      } else {
        this.reflow()
      }
    },
    setBlockSpacing(event: Event) {
      const target = event.target as HTMLInputElement
      this.pendingBlockSpacing = this.clampNumber(Number(target.value), 0, 24, 6)
    },
    adjustBlockSpacing(delta: number) {
      this.pendingBlockSpacing = this.clampNumber(this.controlBlockSpacing + delta, 0, 24, 6)
    },
    applyReflowSettings() {
      this.$emit('display-columns-change', this.controlDisplayColumns)
      this.$emit('column-count-change', this.controlColumnCount)
      this.$emit('skew-correction-change', this.controlSkewCorrection)
      this.$emit('auto-skew-correction-change', this.controlAutoSkewCorrection)
      this.$emit('vertical-text-change', this.controlVerticalText)
      this.$emit('vertical-direction-change', this.controlVerticalDirection)
      this.$emit('stroke-strength-change', this.controlStrokeStrength)
      this.$emit('formula-protection-change', this.controlFormulaProtection)
      this.$emit('contrast-enhancement-change', this.controlContrastEnhancement)
      this.$emit('match-background-change', this.controlMatchBackground)
      this.$emit('match-background-mode-change', this.controlMatchBackgroundMode)
      this.$emit('optimize-background-change', this.controlOptimizeBackground)
      this.$emit('remove-background-change', this.controlRemoveBackground)
      this.$emit('remove-watermark-change', this.controlRemoveWatermark)
      this.$emit('image-quality-change', this.controlImageQuality)
      this.$emit('block-spacing-change', this.controlBlockSpacing)
      this.$emit('crop-rois-change', this.cropRoisPayload())
      this.$emit('manual-image-rois-change', this.manualImageRoisPayload())
      this.$emit('deskew-analysis-rois-change', this.deskewAnalysisRoisPayload())
      if (this.deferReflow) {
        this.$emit('start-reflow')
        return
      }
      this.$emit('force-reflow')
    },
    forceReflow() {
      if (this.deferReflow) {
        this.$emit('start-reflow')
        return
      }
      if (this.cropMode) return
      this.forceReflowOnce = true
      this.lastDetectionKey = ''
      this.reflowItems = []
      this.pages = []
      this.reflow()
    },
    roundStrokeStrength(value: number): number {
      return Math.round(this.clampNumber(value, 0.1, 3, 0.1) * 10) / 10
    },
    normalizedImageQuality(value: number): number {
      const quality = Math.round(this.clampNumber(Number(value), 40, 90, DEFAULT_REFLOW_IMAGE_QUALITY) / 10) * 10
      return REFLOW_IMAGE_QUALITY_OPTIONS.includes(quality) ? quality : DEFAULT_REFLOW_IMAGE_QUALITY
    },
    exitReflow() {
      this.controlsCollapsed = true
      this.$emit('exit-reflow')
    },
    setCropRegionCount(event: Event) {
      const target = event.target as HTMLSelectElement
      const count = this.normalizedCropRegionCount(target.value)
      if (this.cropMode) this.persistCurrentCropDraft()
      this.cropRegionCount = count
      if (count !== 1 && this.pendingDeskewUseCropRegion) {
        this.pendingDeskewUseCropRegion = false
        this.$emit('deskew-use-crop-region-change', false)
      }
      if (this.activeCropRegion >= count) this.activeCropRegion = count - 1
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.emitCropSettingsChange('text')
      this.cropWarning = ''
    },
    setActiveCropRegionFromEvent(event: Event) {
      const target = event.target as HTMLSelectElement
      this.setActiveCropRegion(Number(target.value))
    },
    setActiveCropRegion(region: CropRegionIndex) {
      if (region < 0 || region >= this.cropRegionCount) return
      if (this.cropMode) this.persistCurrentCropDraft()
      this.cropTarget = 'text'
      this.activeCropRegion = region
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropWarning = ''
    },
    setManualImageRegionCount(event: Event) {
      const target = event.target as HTMLSelectElement
      const count = this.normalizedCropRegionCount(target.value)
      if (this.cropMode) this.persistCurrentCropDraft()
      this.manualImageRegionCount = count
      if (this.activeManualImageRegion >= count) this.activeManualImageRegion = count - 1
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.emitCropSettingsChange('image')
      this.cropWarning = ''
    },
    activateManualImageCropTarget() {
      if (!this.cropMode || this.cropTarget === 'image') return
      this.persistCurrentCropDraft()
      this.cropTarget = 'image'
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropWarning = ''
    },
    setActiveManualImageRegionFromEvent(event: Event) {
      const target = event.target as HTMLSelectElement
      this.setActiveManualImageRegion(Number(target.value))
    },
    setActiveManualImageRegion(region: CropRegionIndex) {
      if (region < 0 || region >= this.manualImageRegionCount) return
      if (this.cropMode) this.persistCurrentCropDraft()
      this.cropTarget = 'image'
      this.activeManualImageRegion = region
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropWarning = ''
    },
    async toggleCropMode() {
      await this.toggleCropModeForTarget('text')
    },
    async toggleManualImageRegionMode() {
      await this.toggleCropModeForTarget('image')
    },
    async toggleDeskewAnalysisRegionMode() {
      await this.toggleCropModeForTarget('deskew')
    },
    emitCropSettingsChange(target: CropTarget) {
      this.cropDirty = true
      if (target === 'image') {
        this.$emit('manual-image-rois-change', this.manualImageRoisPayload())
      } else if (target === 'deskew') {
        this.$emit('deskew-analysis-rois-change', this.deskewAnalysisRoisPayload())
      } else {
        this.$emit('crop-rois-change', this.cropRoisPayload())
      }
    },
    async toggleCropModeForTarget(target: CropTarget) {
      this.controlsCollapsed = true
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropZoom = this.initialCropZoom()
      this.cropPanMode = false
      this.cropWarning = ''
      if (this.cropMode && this.cropTarget === target) {
        this.cropMode = false
        this.cropEntrySnapshot = ''
        this.cropDirty = false
        this.clearCropSource()
        this.$emit('crop-mode-change', false)
        return
      }

      try {
        this.cropTarget = target
        this.cropPageNumber = this.displayedSourcePageNumber || this.page.number
        this.cropPageUrl = this.displayedSourcePageUrl || this.page.url
        this.cropEntrySnapshot = this.cropSettingsSnapshot()
        this.cropDirty = false
        this.cropMode = true
        this.$emit('crop-mode-change', true)
        await this.ensureCropImage()
      } catch (e) {
        this.cropMode = false
        this.clearCropSource()
        this.$emit('crop-mode-change', false)
        this.error = true
        this.errorMessage = e instanceof Error ? e.message : String(e)
      }
    },
    cancelCropMode() {
      this.cropMode = false
      this.cropEntrySnapshot = ''
      this.cropDirty = false
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropPanMode = false
      this.cropWarning = ''
      this.clearCropSource()
      this.$emit('crop-mode-change', false)
    },
    finishCropMode() {
      const sourcePageNumber = this.selectionPageNumber
      const draftPersisted = this.persistCurrentCropDraft()
      const snapshotRecorded = this.cropEntrySnapshot !== ''
      const cropChanged = draftPersisted || this.cropDirty || !snapshotRecorded ||
        this.cropEntrySnapshot !== this.cropSettingsSnapshot()
      this.cropMode = false
      this.cropEntrySnapshot = ''
      this.cropDirty = false
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropPanMode = false
      this.clearCropSource()
      this.$emit('crop-mode-change', false)
      if (this.deferReflow) this.$emit('start-reflow')
      else if (cropChanged) this.$emit('force-reflow', sourcePageNumber)
    },
    persistCurrentCropDraft() {
      const draft = this.draftRoi
      if (!draft || draft.w <= MIN_CROP_SIZE || draft.h <= MIN_CROP_SIZE) return false
      if (this.draftCropMatchesCurrentSelection()) return false
      const cropTarget = this.cropTarget
      if (cropTarget === 'image') {
        this.setCurrentManualImageRoi(draft)
      } else if (cropTarget === 'deskew') {
        this.setCurrentDeskewAnalysisRoi(draft)
      } else {
        this.setCurrentCropRoi(draft)
      }
      this.emitCropSettingsChange(cropTarget)
      return true
    },
    draftCropMatchesCurrentSelection(): boolean {
      const draft = this.draftRoi
      if (!draft) return true
      if (this.cropTarget === 'text' && !this.explicitCropRoisByParity[this.selectionPageParity]?.[this.activeCropRegion]) {
        return false
      }
      let current: Roi | undefined
      if (this.cropTarget === 'image') current = this.manualImageRoi
      else if (this.cropTarget === 'deskew') current = this.deskewAnalysisRoi
      else current = this.cropRoi
      return !!current &&
        current.x === draft.x &&
        current.y === draft.y &&
        current.w === draft.w &&
        current.h === draft.h
    },
    resetCrop() {
      const sourcePageNumber = this.selectionPageNumber
      this.controlsCollapsed = true
      this.cropTarget = 'text'
      this.setCurrentCropRoi(undefined)
      this.emitCropSettingsChange('text')
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropWarning = ''
      this.cropMode = false
      this.clearCropSource()
      this.$emit('crop-mode-change', false)
      this.$emit('force-reflow', sourcePageNumber)
    },
    resetManualImageRegion() {
      const sourcePageNumber = this.selectionPageNumber
      this.controlsCollapsed = true
      this.cropTarget = 'image'
      this.setCurrentManualImageRoi(undefined)
      this.emitCropSettingsChange('image')
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropWarning = ''
      this.cropMode = false
      this.clearCropSource()
      this.$emit('crop-mode-change', false)
      this.$emit('force-reflow', sourcePageNumber)
    },
    resetDeskewAnalysisRegion() {
      const sourcePageNumber = this.selectionPageNumber
      this.controlsCollapsed = true
      this.cropTarget = 'deskew'
      this.setCurrentDeskewAnalysisRoi(undefined)
      this.emitCropSettingsChange('deskew')
      this.draftRoi = undefined
      this.drawingCrop = false
      this.clearCropAdjustment()
      this.cropWarning = ''
      this.cropMode = false
      this.clearCropSource()
      this.$emit('crop-mode-change', false)
      this.$emit('force-reflow', sourcePageNumber)
    },
    startCrop(event: PointerEvent) {
      if (!this.cropMode || !this.cropDisplayImageSize.w || !this.cropDisplayImageSize.h) return
      if (event.pointerType === 'mouse' && event.button !== 0) return
      if (this.cropAdjustMode && this.cropAdjustStartRoi) {
        this.draftRoi = this.adjustedCropRoi(
          this.cropAdjustStartRoi,
          this.cropAdjustStartPoint,
          this.cropPoint(event),
          this.cropAdjustMode,
        )
        this.clearCropAdjustment()
        this.cropWarning = '选区已调整，确认后点击完成'
        event.preventDefault()
        return
      }
      if (this.cropPanMode) {
        this.drawingCrop = false
        this.cropPreviousRoi = undefined
        return
      }
      const target = event.currentTarget as HTMLElement
      target.setPointerCapture(event.pointerId)
      this.drawingCrop = true
      this.cropStart = this.cropPoint(event)
      this.cropPreviousRoi = this.activeRoi ? {...this.activeRoi} : undefined
      this.draftRoi = {x: this.cropStart.x, y: this.cropStart.y, w: 1, h: 1}
      event.preventDefault()
    },
    startCropAdjustment(event: PointerEvent, mode: CropAdjustMode) {
      if (!this.cropMode || !this.activeRoi || !this.cropDisplayImageSize.w || !this.cropDisplayImageSize.h) return
      if (event.pointerType === 'mouse' && event.button !== 0) return
      const target = event.currentTarget as HTMLElement
      target.setPointerCapture(event.pointerId)
      this.drawingCrop = false
      this.cropAdjustMode = mode
      this.cropAdjustMoved = false
      this.cropAdjustPointerActive = true
      this.cropAdjustStartPoint = this.cropPoint(event)
      this.cropAdjustStartRoi = {...this.activeRoi}
      this.draftRoi = {...this.activeRoi}
      this.cropWarning = ''
      event.preventDefault()
    },
    moveCrop(event: PointerEvent) {
      if (this.cropAdjustMode && this.cropAdjustStartRoi && this.cropAdjustPointerActive) {
        const point = this.cropPoint(event)
        if (!this.cropAdjustMoved) {
          const distance = Math.max(
            Math.abs(point.x - this.cropAdjustStartPoint.x),
            Math.abs(point.y - this.cropAdjustStartPoint.y),
          )
          if (distance < 3) {
            event.preventDefault()
            return
          }
          this.cropAdjustMoved = true
        }
        this.draftRoi = this.adjustedCropRoi(
          this.cropAdjustStartRoi,
          this.cropAdjustStartPoint,
          point,
          this.cropAdjustMode,
        )
        event.preventDefault()
        return
      }
      if (!this.drawingCrop) return
      this.draftRoi = this.normalizedRoi(this.cropStart, this.cropPoint(event))
      event.preventDefault()
    },
    finishCrop(event: PointerEvent) {
      if (this.cropAdjustMode && this.cropAdjustPointerActive) {
        this.cropAdjustPointerActive = false
        if (this.cropAdjustMoved) {
          this.clearCropAdjustment()
          this.persistCurrentCropDraft()
          const otherParity: PageParity = (this.selectionPageParity || 'odd') === 'odd' ? 'even' : 'odd'
          const isFirst = !this.explicitCropRoisByParity?.[otherParity]?.[this.activeCropRegion]
          this.cropWarning = isFirst
            ? '选区已调整，默认应用至奇偶页（翻到下一页可单独截取）'
            : `选区已调整为${this.pageParityShortLabel}页独立区域`
        } else {
          this.cropWarning = `${this.cropResizeEdgeLabel(this.cropAdjustMode)}已选中，请点击目标位置`
        }
        event.preventDefault()
        return
      }
      if (!this.drawingCrop) return
      this.drawingCrop = false
      const roi = this.normalizedRoi(this.cropStart, this.cropPoint(event))
      if (roi.w > MIN_CROP_SIZE && roi.h > MIN_CROP_SIZE) {
        this.draftRoi = roi
        this.persistCurrentCropDraft()
        const otherParity: PageParity = (this.selectionPageParity || 'odd') === 'odd' ? 'even' : 'odd'
        const isFirst = !this.explicitCropRoisByParity?.[otherParity]?.[this.activeCropRegion]
        this.cropWarning = isFirst
          ? '框选已保存，默认应用至奇偶页（翻到下一页可单独截取）'
          : `框选已保存为${this.pageParityShortLabel}页独立区域`
      } else {
        this.draftRoi = this.cropPreviousRoi ? {...this.cropPreviousRoi} : undefined
        this.cropWarning = this.cropPreviousRoi ? '点击未改变现有选区，可继续调整或重新框选' : '框选范围太小，请重新框选'
      }
      this.cropPreviousRoi = undefined
      event.preventDefault()
    },
    cancelDraftCrop() {
      this.drawingCrop = false
      if (this.cropAdjustMode && this.cropAdjustStartRoi) {
        this.draftRoi = {...this.cropAdjustStartRoi}
      } else {
        this.draftRoi = this.cropPreviousRoi ? {...this.cropPreviousRoi} : undefined
      }
      this.cropPreviousRoi = undefined
      this.clearCropAdjustment()
    },
    clearCropAdjustment() {
      this.cropAdjustMode = undefined
      this.cropAdjustMoved = false
      this.cropAdjustPointerActive = false
      this.cropAdjustStartRoi = undefined
    },
    adjustedCropRoi(startRoi: Roi, startPoint: {x: number, y: number}, point: {x: number, y: number}, mode: CropAdjustMode): Roi {
      const imageSize = this.cropDisplayImageSize
      const minimumSize = MIN_CROP_SIZE + 1
      if (mode === 'move') {
        return {
          ...startRoi,
          x: this.clampNumber(startRoi.x + point.x - startPoint.x, 0, Math.max(0, imageSize.w - startRoi.w), startRoi.x),
          y: this.clampNumber(startRoi.y + point.y - startPoint.y, 0, Math.max(0, imageSize.h - startRoi.h), startRoi.y),
        }
      }

      const right = startRoi.x + startRoi.w
      const bottom = startRoi.y + startRoi.h
      if (mode === 'left') {
        const x = this.clampNumber(point.x, 0, right - minimumSize, startRoi.x)
        return {...startRoi, x, w: right - x}
      }
      if (mode === 'right') {
        const nextRight = this.clampNumber(point.x, startRoi.x + minimumSize, imageSize.w, right)
        return {...startRoi, w: nextRight - startRoi.x}
      }
      if (mode === 'top') {
        const y = this.clampNumber(point.y, 0, bottom - minimumSize, startRoi.y)
        return {...startRoi, y, h: bottom - y}
      }
      const nextBottom = this.clampNumber(point.y, startRoi.y + minimumSize, imageSize.h, bottom)
      return {...startRoi, h: nextBottom - startRoi.y}
    },
    cropResizeEdgeLabel(edge: CropAdjustMode): string {
      const labels: Record<CropAdjustMode, string> = {
        move: '移动选区',
        top: '调整上边框',
        right: '调整右边框',
        bottom: '调整下边框',
        left: '调整左边框',
      }
      return labels[edge]
    },
    initialCropZoom(): number {
      return 1
    },
    adjustCropZoom(direction: number) {
      const levels = this.cropZoomLevels
      let closestIndex = 0
      let minDiff = Infinity
      for (let i = 0; i < levels.length; i++) {
        const diff = Math.abs(levels[i] - this.cropZoom)
        if (diff < minDiff) {
          minDiff = diff
          closestIndex = i
        }
      }
      const targetIndex = direction > 0
        ? Math.min(levels.length - 1, closestIndex + 1)
        : Math.max(0, closestIndex - 1)
      this.setCropZoom(levels[targetIndex])
    },
    setCropZoomFromEvent(event: Event) {
      const target = event.target as HTMLSelectElement
      const percent = Number(target.value)
      if (Number.isFinite(percent) && percent >= 50 && percent <= 400) {
        this.setCropZoom(percent / 100)
      }
    },
    setCropZoom(value: number) {
      const viewport = this.$refs.cropViewport as HTMLElement | undefined
      const centerX = viewport && viewport.scrollWidth > 0
        ? (viewport.scrollLeft + viewport.clientWidth / 2) / viewport.scrollWidth
        : 0.5
      const centerY = viewport && viewport.scrollHeight > 0
        ? (viewport.scrollTop + viewport.clientHeight / 2) / viewport.scrollHeight
        : 0.5
      this.cropZoom = this.clampNumber(value, 0.5, 4, 1)
      this.$nextTick(() => {
        const nextViewport = this.$refs.cropViewport as HTMLElement | undefined
        if (!nextViewport) return
        nextViewport.scrollLeft = centerX * nextViewport.scrollWidth - nextViewport.clientWidth / 2
        nextViewport.scrollTop = centerY * nextViewport.scrollHeight - nextViewport.clientHeight / 2
      })
    },
    setCropPanMode(enabled: boolean) {
      this.cropPanMode = enabled
      this.drawingCrop = false
      this.cropPreviousRoi = undefined
      this.clearCropAdjustment()
    },
    focusCropViewport(roi?: Roi) {
      const viewport = this.$refs.cropViewport as HTMLElement | undefined
      const imageSize = this.cropDisplayImageSize
      if (!viewport || !imageSize.w || !imageSize.h) return
      const centerX = roi ? (roi.x + roi.w / 2) / imageSize.w : 0.5
      const centerY = roi ? (roi.y + roi.h / 2) / imageSize.h : 0
      viewport.scrollLeft = centerX * viewport.scrollWidth - viewport.clientWidth / 2
      viewport.scrollTop = centerY * viewport.scrollHeight - viewport.clientHeight / 2
    },
    cropPoint(event: PointerEvent): {x: number, y: number} {
      const image = this.$refs.cropImage as HTMLImageElement | undefined
      const rect = image?.getBoundingClientRect()
      const imageSize = this.cropDisplayImageSize
      if (!rect || !imageSize.w || !imageSize.h) return {x: 0, y: 0}
      return {
        x: this.clampNumber((event.clientX - rect.left) * imageSize.w / (rect.width || 1), 0, imageSize.w, 0),
        y: this.clampNumber((event.clientY - rect.top) * imageSize.h / (rect.height || 1), 0, imageSize.h, 0),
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
    cropRectStyle(roi: Roi): object {
      const imageSize = this.cropDisplayImageSize
      if (!imageSize.w || !imageSize.h) return {}
      return {
        left: `${roi.x / imageSize.w * 100}%`,
        top: `${roi.y / imageSize.h * 100}%`,
        width: `${roi.w / imageSize.w * 100}%`,
        height: `${roi.h / imageSize.h * 100}%`,
      }
    },
    clearCropSource() {
      this.clearCropImagePreparationTimer()
      this.revokeCropObjectUrl()
      this.cropPageNumber = 0
      this.cropPageUrl = ''
      this.cropImageSize = {w: 0, h: 0}
    },
    setCurrentCropRoi(roi: Roi | undefined) {
      const parity = this.selectionPageParity
      const otherParity: PageParity = parity === 'odd' ? 'even' : 'odd'
      const rois = this.cropRoisByParity[parity].slice()
      const explicit = this.explicitCropRoisByParity[parity].slice()
      rois[this.activeCropRegion] = roi
      explicit[this.activeCropRegion] = !!roi
      this.$set(this.cropRoisByParity, parity, rois)
      this.$set(this.explicitCropRoisByParity, parity, explicit)

      if (roi && !this.explicitCropRoisByParity[otherParity]?.[this.activeCropRegion]) {
        const otherRois = this.cropRoisByParity[otherParity].slice()
        otherRois[this.activeCropRegion] = {...roi}
        this.$set(this.cropRoisByParity, otherParity, otherRois)
      } else if (!roi && !this.explicitCropRoisByParity[otherParity]?.[this.activeCropRegion]) {
        const otherRois = this.cropRoisByParity[otherParity].slice()
        otherRois[this.activeCropRegion] = undefined
        this.$set(this.cropRoisByParity, otherParity, otherRois)
      }
    },
    setCurrentManualImageRoi(roi: Roi | undefined) {
      const pageKey = this.selectionManualImagePageKey
      const pageRegions = (this.manualImageRoisByPage[pageKey] || Array(MAX_CROP_REGIONS).fill(undefined)).slice()
      pageRegions[this.activeManualImageRegion] = roi
      this.$set(this.manualImageRoisByPage, pageKey, pageRegions)
    },
    setCurrentDeskewAnalysisRoi(roi: Roi | undefined) {
      this.$set(this.deskewAnalysisRoisByParity, this.selectionPageParity, roi)
    },
  },
})
</script>

<style scoped>
.reflowed-page {
  width: 100%;
  min-height: 100%;
  position: relative;
  color-scheme: only light;
  forced-color-adjust: none;
  background: #fff;
}

.reflow-two-columns-wrapper {
  display: flex !important;
  flex-direction: row !important;
  flex-wrap: nowrap !important;
  justify-content: center !important;
  align-items: stretch !important;
}

.reflow-column {
  box-sizing: border-box;
}

.reflow-annotation-layer {
  position: absolute;
  inset: 0;
  z-index: 8;
  pointer-events: none;
}

.reflow-annotations-active .reflow-wrapper {
  cursor: crosshair;
  touch-action: none;
  user-select: none;
}

.reflow-annotations-active .reflow-annotation-layer {
  z-index: 10;
}

.reflow-annotation-mark {
  position: absolute;
  z-index: 14;
  min-width: 10px;
  min-height: 6px;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
  pointer-events: auto;
}

.reflow-annotation-layer .reflow-annotation-mark {
  pointer-events: auto;
}

.reflow-annotation-selected {
  outline: 2px solid #2563eb;
  outline-offset: 2px;
}

.reflow-annotation-list-layer {
  position: fixed;
  z-index: 25;
  top: 12px;
  right: 12px;
  display: flex;
  flex-direction: column;
  width: min(300px, calc(100vw - 24px));
  max-height: min(60vh, 520px);
  overflow: auto;
  padding: 8px;
  border: 1px solid rgba(120, 113, 108, 0.5);
  border-radius: 6px;
  background: #fff;
  color: #292524;
  box-shadow: 0 4px 18px rgba(0, 0, 0, 0.25);
}

.reflow-annotation-list-header,
.reflow-annotation-list-item {
  display: flex;
  align-items: center;
  gap: 8px;
}

.reflow-annotation-list-header {
  justify-content: space-between;
  padding: 4px 2px 8px;
  font-weight: 600;
}

.reflow-annotation-list-item {
  width: 100%;
  padding: 6px 4px;
  border: 0;
  border-top: 1px solid rgba(120, 113, 108, 0.2);
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.reflow-annotation-list-item-selected {
  background: rgba(37, 99, 235, 0.12);
}

.reflow-annotation-list-delete {
  margin-left: auto;
  border: 0;
  background: transparent;
  color: #b91c1c;
  cursor: pointer;
}

.reflow-annotation-list-empty {
  padding: 12px 4px;
  color: #57534e;
}

.reflowed-page-dark .reflow-annotation-list-layer {
  background: #292524;
  color: #f5f5f4;
}

.reflowed-page-dark .reflow-annotation-list-empty {
  color: #d6d3d1;
}

.reflow-annotation-line::after,
.reflow-annotation-wavy::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 1px;
  border-bottom: 2px solid currentColor;
}

.reflow-annotation-wavy::after {
  border-bottom: 0;
  height: 5px;
  background: repeating-radial-gradient(ellipse at center, currentColor 0 1px, transparent 1.5px 4px) 0 100% / 8px 5px repeat-x;
}

.reflow-annotation-vertical.reflow-annotation-line::after,
.reflow-annotation-vertical.reflow-annotation-wavy::after {
  top: 0;
  right: auto;
  bottom: 0;
  left: 1px;
  width: 5px;
  height: auto;
  border-right: 2px solid currentColor;
  border-bottom: 0;
}

.reflow-annotation-vertical.reflow-annotation-wavy::after {
  border-right: 0;
  background: repeating-radial-gradient(ellipse at center, currentColor 0 1px, transparent 1.5px 4px) 0 0 / 5px 8px repeat-y;
}

.reflow-annotation-text {
  display: grid;
  place-items: center;
  width: 22px;
  height: 22px;
  min-width: 22px;
  min-height: 22px;
  padding: 0;
  border: 0;
  border-radius: 0;
  background: transparent;
  color: currentColor;
}

.reflow-annotation-text.reflow-annotation-selected {
  outline: 0;
}

.reflow-annotation-curves,
.reflow-annotation-curve-canvas {
  position: absolute;
  inset: 0;
  z-index: 12;
  width: 100%;
  height: 100%;
  pointer-events: none;
}

.reflow-annotation-curves polyline {
  fill: none;
  stroke: #f59e0b;
  stroke-width: 0.006;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.reflow-annotation-curve-selected {
  stroke: #2563eb !important;
}

.reflow-annotation-curve-draft {
  stroke: #f59e0b !important;
}

.reflow-annotation-draft {
  position: absolute;
  min-width: 2px;
  min-height: 2px;
  border: 1px dashed currentColor;
  background: rgba(245, 158, 11, 0.16);
  pointer-events: none;
}

.reflow-annotation-text-icon {
  pointer-events: none;
}

.reflow-annotation-editor {
  position: fixed;
  z-index: 30;
  top: 50%;
  left: 50%;
  display: flex;
  flex-direction: column;
  width: min(520px, calc(100vw - 32px));
  max-height: min(80vh, 720px);
  gap: 8px;
  padding: 12px;
  border: 1px solid #d97706;
  border-radius: 6px;
  background: #fffdf5;
  color: #292524;
  box-shadow: 0 8px 28px rgba(0, 0, 0, 0.32);
  transform: translate(-50%, -50%);
}

.reflow-annotation-editor-title {
  font-weight: 600;
}

.reflow-annotation-editor textarea {
  width: 100%;
  min-height: 140px;
  resize: vertical;
  box-sizing: border-box;
}

.reflow-annotation-editor-preview {
  max-height: 240px;
  overflow: auto;
  padding: 8px;
  border: 1px solid rgba(120, 113, 108, 0.35);
  background: rgba(255, 255, 255, 0.72);
}

.reflow-annotation-editor-preview :first-child {
  margin-top: 0;
}

.reflow-annotation-editor-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

.reflow-annotation-editor-actions button {
  padding: 5px 12px;
  border: 1px solid #a8a29e;
  border-radius: 4px;
  background: #fff;
  cursor: pointer;
}

.reflow-column-divider {
  width: 1px;
  align-self: stretch;
  background-color: rgba(128, 128, 128, 0.18);
  margin: 0 4px;
}

.reflow-wrapper {
  position: relative;
  width: 100%;
  min-height: 100%;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: row;
  flex-wrap: wrap;
  align-items: flex-end;
  align-content: flex-start;
  gap: 4px 2px;
  overflow: hidden;
  color-scheme: only light;
  forced-color-adjust: none;
}

.reflow-measure-wrapper {
  position: fixed;
  left: -10000px;
  top: 0;
  z-index: -1;
  min-height: 0;
  padding: 16px;
  box-sizing: border-box;
  display: flex;
  flex-direction: row;
  flex-wrap: wrap;
  align-items: flex-end;
  align-content: flex-start;
  gap: 4px 2px;
  color-scheme: only light;
  forced-color-adjust: none;
  visibility: hidden;
  pointer-events: none;
}

.reflow-status {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  gap: 8px;
  align-items: center;
  justify-content: center;
  color: #9e9e9e;
  width: 100%;
}

.reflow-setup-preview {
  min-height: calc(100vh - 48px);
  min-height: calc(100dvh - 48px);
  display: flex;
  align-items: flex-start;
  justify-content: center;
  padding: 16px;
  box-sizing: border-box;
  overflow: auto;
}

.reflow-setup-image {
  width: auto;
  max-width: 100%;
  height: auto;
  max-height: calc(100vh - 80px);
  max-height: calc(100dvh - 80px);
  object-fit: contain;
  user-select: none;
}

.reflow-error {
  max-width: 90%;
  color: #ef5350;
  font-size: 12px;
  text-align: center;
  word-break: break-word;
}

.word-block-sprite {
  flex: 0 0 auto;
  background-repeat: no-repeat;
  box-sizing: border-box;
}

.word-block {
  display: inline-block;
  flex: 0 0 auto;
  min-width: 0;
  height: auto;
  max-width: 100%;
  object-fit: contain;
  color-scheme: only light;
  forced-color-adjust: none;
  filter: none !important;
  mix-blend-mode: normal;
  -webkit-print-color-adjust: exact;
  print-color-adjust: exact;
}

.reflow-image-frame {
  display: block;
  flex: 0 0 auto;
  align-self: center;
  max-width: 100%;
}

.reflow-image-frame > .reflow-image-block {
  display: block;
  width: 100%;
  height: 100%;
}

.reflow-image-view {
  position: absolute;
  right: 4px;
  bottom: 4px;
  z-index: 2;
  width: 26px;
  height: 26px;
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 0;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.55);
  color: #fff;
  cursor: pointer;
  opacity: 0.9;
}

.reflow-image-view:hover,
.reflow-image-view:focus-visible {
  background: rgba(0, 0, 0, 0.78);
  opacity: 1;
}

.reflow-image-block {
  display: block;
  flex: 0 0 auto;
  max-width: 100%;
  object-fit: contain;
  align-self: center;
  color-scheme: only light;
  forced-color-adjust: none;
  filter: none !important;
  mix-blend-mode: normal;
  -webkit-print-color-adjust: exact;
  print-color-adjust: exact;
}

.line-break {
  flex: 0 0 100%;
  width: 100%;
  height: 0;
  overflow: hidden;
}

.vertical-reflow-wrapper .line-break {
  flex: 0 0 100%;
  width: 0;
  height: 100%;
}

.vertical-reflow-wrapper .word-block {
  max-width: none;
}

.vertical-reflow-wrapper .reflow-image-block {
  max-width: none;
}

.line-indent {
  flex: 0 0 auto;
  height: 1px;
}

.reflow-annotation-toolbar {
  position: fixed;
  left: 50%;
  bottom: 16px;
  z-index: 30;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  max-width: min(720px, calc(100vw - 24px));
  max-height: calc(100dvh - 24px);
  overflow-y: auto;
  padding: 6px 8px;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 6px;
  background: rgba(248, 250, 252, 0.94);
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.24);
  transform: translateX(-50%);
  pointer-events: auto;
  touch-action: none;
}

.reflow-annotation-entry-control {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  min-height: 28px;
  padding: 4px 7px;
  border: 1px solid rgba(0, 0, 0, 0.22);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.72);
  color: #212121;
  font-size: 12px;
  white-space: nowrap;
}

.reflow-annotation-entry-active {
  border-color: var(--v-primary-base);
  background: var(--v-primary-base);
  color: #fff;
}

.reflow-annotation-toolbar button {
  min-height: 28px;
  padding: 4px 8px;
  border: 1px solid rgba(0, 0, 0, 0.22);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.72);
  color: #212121;
  font-size: 12px;
  white-space: nowrap;
}

.reflow-annotation-toolbar .reflow-annotation-tool-active {
  border-color: var(--v-primary-base);
  background: var(--v-primary-base);
  color: #fff;
}

.reflow-annotation-toolbar-close {
  min-width: 28px;
  font-size: 18px !important;
}

.reflow-annotation-toolbar-label {
  font-size: 12px;
  font-weight: 700;
  white-space: nowrap;
}

.reflow-annotation-settings-status,
.reflow-annotation-settings-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.reflow-annotation-settings-status {
  justify-content: space-between;
  color: #424242;
  font-size: 13px;
}

.reflow-annotation-settings-summary {
  color: #666;
  font-size: 12px;
}

.reflow-controls {
  position: fixed;
  z-index: 20;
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
  background: rgba(248, 250, 252, 0.42);
  border: 1px solid rgba(0, 0, 0, 0.16);
  border-radius: 6px;
  box-shadow: 0 5px 18px rgba(0, 0, 0, 0.22);
  -webkit-backdrop-filter: blur(6px);
  backdrop-filter: blur(6px);
  overflow-x: hidden;
  overflow-y: auto;
  pointer-events: auto;
}

.reflow-controls-collapsed {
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

.reflow-collapsed-controls {
  display: flex;
  width: 100%;
  height: 100%;
  align-items: center;
  justify-content: center;
  pointer-events: auto;
}

.reflow-side-tab {
  display: inline-flex;
  width: 22px;
  height: 52px;
  align-items: center;
  justify-content: center;
  padding: 0;
  border: 1px solid rgba(0, 0, 0, 0.24);
  border-radius: 4px;
  background: rgba(248, 250, 252, 0.24);
  color: #212121;
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.2);
  pointer-events: auto;
  cursor: grab;
  touch-action: none;
}

.reflow-side-tab:active {
  cursor: grabbing;
}

.reflow-compact-control {
  width: 30px;
  height: 30px;
  flex-basis: 30px;
  padding: 0;
}

.reflow-top-controls {
  flex: 0 0 auto;
  width: 100%;
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 4px;
}

.reflow-top-actions,
.reflow-transfer-stats-scroll {
  min-width: 0;
  display: flex;
  align-items: center;
  flex-wrap: nowrap;
  gap: 6px;
  overflow-x: auto;
  overflow-y: hidden;
  overscroll-behavior-x: contain;
  touch-action: pan-x;
  scrollbar-width: thin;
}

.reflow-top-actions > * {
  flex: 0 0 auto;
}

.reflow-top-actions::-webkit-scrollbar,
.reflow-transfer-stats-scroll::-webkit-scrollbar {
  height: 4px;
}

.reflow-top-actions::-webkit-scrollbar-thumb,
.reflow-transfer-stats-scroll::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.24);
  border-radius: 4px;
}

.reflow-drag-handle {
  cursor: grab;
  touch-action: none;
  background: rgba(255, 255, 255, 0.34);
}

.reflow-drag-handle:active {
  cursor: grabbing;
}

.reflow-controls:not(.reflow-controls-collapsed) label,
.reflow-controls:not(.reflow-controls-collapsed) .reflow-action-controls {
  width: 100%;
  min-width: 0;
  flex: 0 0 auto;
  box-sizing: border-box;
}

.reflow-tab-bar {
  display: flex;
  width: 100%;
  flex: 0 0 auto;
  gap: 4px;
  padding: 3px;
  background: rgba(0, 0, 0, 0.06);
  border-radius: 6px;
  box-sizing: border-box;
}

.reflow-tab-btn {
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

.reflow-tab-btn:hover {
  background: rgba(255, 255, 255, 0.5);
  color: #111111;
}

.reflow-tab-btn.reflow-tab-active {
  background: #ffffff;
  color: #1976d2;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.12);
  font-weight: 700;
}

.reflow-tab-content {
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

.reflow-tab-panel {
  display: flex;
  flex-direction: column;
  gap: 6px;
  width: 100%;
}

.reflow-controls::-webkit-scrollbar,
.reflow-tab-content::-webkit-scrollbar {
  width: 4px;
}

.reflow-controls::-webkit-scrollbar-thumb,
.reflow-tab-content::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.2);
  border-radius: 4px;
}

.reflow-controls:not(.reflow-controls-collapsed) input[type="range"] {
  min-width: 0;
}

.reflow-navigation-controls {
  display: flex;
  flex: 0 1 auto;
  flex-wrap: nowrap;
  align-items: center;
  justify-content: flex-start;
  gap: 4px;
  width: auto;
  min-width: 0;
  box-sizing: border-box;
}

.reflow-navigation-controls > * {
  flex: 0 0 auto;
  min-width: 0;
  max-width: 100%;
  box-sizing: border-box;
}

.reflow-navigation-controls .reflow-crop-entry-control {
  min-height: 30px;
  padding: 4px 6px;
  white-space: nowrap;
}

.reflow-processing-control {
  flex: 0 0 auto;
  width: 100%;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #212121;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.reflow-processing-control select {
  min-width: 88px;
  height: 30px;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.94);
  color: #212121;
  padding: 4px 6px;
  font-size: 12px;
  line-height: 1.2;
}

.reflow-transfer-stats {
  flex: 0 0 auto;
  color: #424242;
  font-size: 11px;
  font-weight: 600;
  line-height: 1;
  white-space: nowrap;
}

.reflow-toc-control {
  margin-right: 0;
}

.reflow-collapse-control {
  margin-left: 0;
}

.reflow-action-controls {
  display: flex;
  flex: 1 1 320px;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-start;
  gap: 8px;
  min-width: 0;
}

.reflow-region-controls {
  display: flex;
  flex: 0 0 auto;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.reflow-manual-image-region-controls {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.reflow-manual-image-region-controls .reflow-region-count-control {
  grid-column: 1 / -1;
}

.reflow-manual-image-region-controls .reflow-region-control {
  min-width: 0;
}

.reflow-region-count-control {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #212121;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.reflow-region-count-control select {
  min-width: 44px;
  height: 28px;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.94);
  color: #212121;
  padding: 3px 5px;
  font-size: 12px;
  line-height: 1.2;
}

.reflow-region-control {
  padding-left: 8px;
  padding-right: 8px;
}

.reflow-region-active {
  border-color: #2563eb;
  background: #dbeafe;
  color: #1e40af;
  font-weight: 700;
}

.reflow-parity-label {
  color: #424242;
  font-size: 13px;
  font-weight: 700;
  text-transform: uppercase;
}

.reflow-page-indicator {
  color: #424242;
  font-size: 13px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.reflow-font-control {
  width: 100%;
  min-width: 0;
  flex: 0 0 auto;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #212121;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.reflow-wide-control {
  flex-basis: auto;
  min-width: 0;
}

.reflow-font-control input {
  flex: 1 1 0;
  min-width: 40px;
  width: 100%;
}

.reflow-step-control {
  width: 28px;
  height: 28px;
  flex: 0 0 28px;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.94);
  color: #212121;
  font-size: 16px;
  font-weight: 700;
  line-height: 1;
}

.reflow-stroke-control,
.reflow-spacing-control,
.reflow-skew-control {
  width: 100%;
  min-width: 0;
  flex: 0 0 auto;
  box-sizing: border-box;
  display: flex;
  align-items: center;
  gap: 6px;
  color: #212121;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.reflow-stroke-control {
  flex-basis: auto;
  min-width: 0;
}

.reflow-spacing-control {
  flex-basis: auto;
  min-width: 0;
}

.reflow-skew-control {
  flex-basis: auto;
  min-width: 0;
}

.reflow-stroke-control input,
.reflow-spacing-control input,
.reflow-skew-control input {
  flex: 1 1 0;
  min-width: 40px;
  width: 100%;
}

.reflow-skew-control input:disabled {
  opacity: 0.55;
}

.reflow-column-control {
  flex: 0 0 auto;
  display: flex;
  align-items: center;
  gap: 8px;
  color: #212121;
  font-size: 13px;
  font-weight: 600;
  white-space: nowrap;
}

.reflow-column-control select {
  min-width: 56px;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.94);
  color: #212121;
  padding: 5px 8px;
  font-size: 13px;
}

.reflow-font-value {
  min-width: 44px;
  text-align: right;
  font-variant-numeric: tabular-nums;
}

.reflow-control {
  flex: 0 0 auto;
  max-width: 100%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 3px;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.62);
  color: #212121;
  padding: 5px 7px;
  font-size: 12px;
  line-height: 1.2;
  white-space: nowrap;
}

.reflow-icon-control {
  width: 30px;
  height: 30px;
  flex-basis: 30px;
  padding: 0;
}

.reflow-control .v-icon {
  color: currentColor !important;
}

.reflow-night-active,
.reflow-magnifier-active {
  border-color: #2563eb;
  background: #dbeafe;
  color: #1e40af;
}

.reflow-control:disabled {
  color: #9e9e9e;
}

.reflow-exit-control {
  font-weight: 700;
}

.reflowed-page-dark .reflow-controls {
  background: rgba(30, 30, 30, 0.42);
  border-bottom-color: rgba(255, 255, 255, 0.14);
}

.reflowed-page-dark .reflow-tab-bar {
  background: rgba(255, 255, 255, 0.08);
}

.reflowed-page-dark .reflow-tab-btn {
  color: #bbbbbb;
}

.reflowed-page-dark .reflow-tab-btn:hover {
  background: rgba(255, 255, 255, 0.12);
  color: #ffffff;
}

.reflowed-page-dark .reflow-tab-btn.reflow-tab-active {
  background: #2a2d34;
  color: #90caf9;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.35);
}

.reflowed-page-dark .reflow-controls::-webkit-scrollbar-thumb,
.reflowed-page-dark .reflow-tab-content::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.2);
}

.reflowed-page-dark .reflow-controls-collapsed {
  background: transparent;
  border: 0;
}

.reflowed-page-dark .reflow-side-tab {
  border-color: rgba(255, 255, 255, 0.3);
  background: rgba(30, 30, 30, 0.24);
  color: #eeeeee;
}

.reflowed-page-dark {
  background: #000;
}

.reflowed-page-dark .reflow-font-control,
.reflowed-page-dark .reflow-stroke-control,
.reflowed-page-dark .reflow-spacing-control,
.reflowed-page-dark .reflow-skew-control,
.reflowed-page-dark .reflow-column-control,
.reflowed-page-dark .reflow-region-count-control,
.reflowed-page-dark .reflow-processing-control,
.reflowed-page-dark .reflow-parity-label,
.reflowed-page-dark .reflow-page-indicator,
.reflowed-page-dark .reflow-transfer-stats {
  color: #eeeeee;
}

.reflowed-page-dark .reflow-step-control,
.reflowed-page-dark .reflow-column-control select,
.reflowed-page-dark .reflow-region-count-control select,
.reflowed-page-dark .reflow-processing-control select,
.reflowed-page-dark .reflow-control {
  border-color: rgba(255, 255, 255, 0.22);
  background: rgba(48, 48, 48, 0.62);
  color: #eeeeee;
}

.reflowed-page-dark .reflow-night-active,
.reflowed-page-dark .reflow-magnifier-active {
  border-color: #90caf9;
  background: #e3f2fd;
  color: #0d47a1;
}

.reflowed-page-dark .reflow-column-control input[type="checkbox"] {
  accent-color: #90caf9;
}

.reflowed-page-dark .reflow-column-control select:disabled,
.reflowed-page-dark .reflow-region-count-control select:disabled,
.reflowed-page-dark .reflow-control:disabled {
  color: #9e9e9e;
}

.reflowed-page-dark .reflow-region-active {
  border-color: #90caf9;
  background: rgba(25, 118, 210, 0.28);
  color: #e3f2fd;
}

.crop-panel {
  position: fixed;
  inset: 0;
  z-index: 200;
  height: 100vh;
  height: 100dvh;
  padding: 8px;
  padding-top: max(8px, env(safe-area-inset-top));
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 8px;
  justify-content: flex-start;
  align-items: center;
  overflow: hidden;
  background: #fff;
}

.reflowed-page-dark .crop-panel {
  background: #000;
}

.crop-warning {
  max-width: min(100%, 720px);
  padding: 8px 12px;
  border: 1px solid rgba(245, 158, 11, 0.55);
  border-radius: 4px;
  background: rgba(255, 251, 235, 0.96);
  color: #92400e;
  font-size: 13px;
  font-weight: 600;
}

.crop-toolbar {
  flex: 0 0 auto;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #212121;
}

.crop-zoom-controls {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.crop-zoom-button {
  width: 30px;
  height: 30px;
  padding: 0;
}

.crop-zoom-label {
  min-width: 42px;
  text-align: center;
  font-size: 12px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}

.crop-zoom-select {
  height: 30px;
  padding: 0 4px;
  font-size: 12px;
  font-weight: 700;
  text-align: center;
  border: 1px solid rgba(0, 0, 0, 0.2);
  border-radius: 4px;
  background: transparent;
  color: inherit;
  cursor: pointer;
  min-width: 60px;
}

.reflowed-page-dark .crop-zoom-select {
  border-color: rgba(255, 255, 255, 0.28);
  background: #1e1e1e;
  color: #eeeeee;
}

.reflowed-page-dark .crop-zoom-select option {
  background: #212121;
  color: #eeeeee;
}

.crop-toolbar-label {
  font-size: 13px;
  font-weight: 700;
}

.crop-region-count-control,
.crop-region-target-control {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  font-weight: 600;
  min-width: 0;
}

.crop-region-count-control select,
.crop-region-target-control select {
  flex: 0 0 auto;
  min-width: 48px;
  height: 28px;
}

.crop-region-selectors {
  display: flex;
  flex: 1 1 100%;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 6px;
  min-width: min(320px, 100%);
  order: -1;
}

.crop-region-group {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, max-content));
  flex: 1 1 320px;
  align-items: center;
  justify-content: center;
  gap: 5px 10px;
  min-width: min(280px, 100%);

  .crop-region-count-control,
  .crop-region-target-control {
    justify-self: center;
  }
}

.crop-region-target-control select {
  min-width: 120px;
  height: 32px;
}

.crop-image-region-group {
  display: inline-flex;
  flex: 0 1 auto;
  flex-basis: auto;
  align-items: center;
  justify-content: center;
  gap: 4px;
  min-width: 0;
  max-width: 100%;
  white-space: nowrap;
}

.crop-image-region-group .crop-region-count-control,
.crop-image-region-group .crop-region-target-control {
  flex: 0 1 auto;
  min-width: 0;
  white-space: nowrap;
}

.crop-image-region-group .crop-region-target-control select {
  flex: 0 1 76px;
  width: 76px;
  min-width: 64px;
}

.crop-finish-control {
  flex: 0 0 auto;
  padding-left: 6px;
  padding-right: 6px;
}

.crop-region-group .crop-region-count-control,
.crop-region-group .crop-region-target-control {
  min-width: 0;
}

.crop-skew-control {
  flex: 0 1 320px;
  min-width: min(320px, 100%);
}

.crop-auto-skew-control {
  flex: 0 0 auto;
  min-width: 0;
}

.reflowed-page-dark .crop-toolbar {
  color: #eeeeee;
}

.crop-viewport {
  flex: 1 1 auto;
  width: 100%;
  min-height: 0;
  overflow: auto;
  overscroll-behavior: contain;
  border: 1px solid rgba(0, 0, 0, 0.14);
  background: #e5e7eb;
  touch-action: none;
  user-select: none;
  -webkit-user-select: none;
  -webkit-touch-callout: none;
}

.reflowed-page-dark .crop-viewport {
  border-color: rgba(255, 255, 255, 0.18);
  background: #111827;
}

.crop-stage {
  position: relative;
  display: block;
  margin: 0 auto;
  max-width: none;
  cursor: crosshair;
  touch-action: none;
  user-select: none;
}

.crop-viewport-pan {
  touch-action: pan-x pan-y;
}

.crop-viewport-pan .crop-stage {
  cursor: grab;
  touch-action: pan-x pan-y;
}

.crop-image {
  position: relative;
  z-index: 1;
  display: block;
  width: 100%;
  max-width: none;
  height: auto;
  pointer-events: none;
}

.crop-rect {
  position: absolute;
  box-sizing: border-box;
  z-index: 2;
  pointer-events: none;
}

.crop-rect-active {
  border: 2px dashed #f97316;
  background: rgba(249, 115, 22, 0.12);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.9);
}

.crop-rect-secondary {
  border: 2px dashed #2563eb;
  background: rgba(37, 99, 235, 0.10);
}

.crop-selection-controls {
  position: absolute;
  z-index: 3;
  box-sizing: border-box;
  pointer-events: none;
}

.crop-resize-handle,
.crop-move-handle {
  position: absolute;
  appearance: none;
  border: 0;
  padding: 0;
  pointer-events: auto;
  touch-action: none;
}

.crop-resize-handle {
  background: rgba(249, 115, 22, 0.08);
}

.crop-resize-handle::after {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  width: 28px;
  height: 5px;
  border: 1px solid #fff;
  border-radius: 2px;
  background: #f97316;
  transform: translate(-50%, -50%);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.45);
}

.crop-resize-top,
.crop-resize-bottom {
  left: 12px;
  width: calc(100% - 24px);
  height: 24px;
  cursor: ns-resize;
}

.crop-resize-top {
  top: -12px;
}

.crop-resize-bottom {
  bottom: -12px;
}

.crop-resize-left,
.crop-resize-right {
  top: 12px;
  width: 24px;
  height: calc(100% - 24px);
  cursor: ew-resize;
}

.crop-resize-left {
  left: -12px;
}

.crop-resize-right {
  right: -12px;
}

.crop-resize-left::after,
.crop-resize-right::after {
  width: 5px;
  height: 28px;
}

.crop-move-handle {
  left: 50%;
  top: 50%;
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 2px solid #fff;
  border-radius: 50%;
  background: #f97316;
  color: #fff;
  cursor: move;
  transform: translate(-50%, -50%);
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.45);
}

.crop-resize-handle-active::after,
.crop-move-handle-active {
  background: #2563eb;
}

@media (max-width: 600px) {
  .reflow-top-controls {
    gap: 4px;
  }

  .reflow-navigation-controls {
    gap: 4px;
  }

  .reflow-navigation-controls .reflow-nav-control {
    flex: 1 1 auto;
  }

  .reflow-manual-image-region-controls {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .crop-panel {
    padding: 4px;
    gap: 4px;
  }

  .crop-toolbar {
    gap: 5px;
  }

  .crop-toolbar-label {
    flex: 0 0 100%;
    text-align: center;
  }

  .crop-region-selectors {
    flex-basis: 100%;
  }

  .crop-skew-control {
    flex-basis: 100%;
  }
}
</style>
