<template>
  <div v-if="isMarkdown" class="markdown-reader-root">
    <v-container
    class="ma-0 pa-0 full-height markdown-reader-shell"
    :class="nightModeClass"
    :style="{backgroundColor: backgroundColor}"
    fluid
  >
    <v-toolbar dense elevation="1" class="settings markdown-reader-toolbar">
      <v-btn icon @click="closeBook"><v-icon>mdi-arrow-left</v-icon></v-btn>
      <v-toolbar-title class="reader-toolbar-title text-truncate">{{ bookTitle }}</v-toolbar-title>
      <v-spacer />
      <v-btn icon @click="toggleMarkdownNight"><v-icon>{{ nightDisplay ? 'mdi-white-balance-sunny' : 'mdi-weather-night' }}</v-icon></v-btn>
    </v-toolbar>
    <v-alert v-if="markdownLoadError" type="error" text class="ma-4">{{ markdownLoadError }}</v-alert>
    <main v-else class="markdown-reader-content" :class="nightModeClass" v-html="markdownHtml" />
    </v-container>
  </div>
  <div v-else class="paged-reader-root">
    <v-container
    class="ma-0 pa-0 full-height reader-shell"
    :class="{
      'reader-night-mode': nightDisplay,
      'reader-landscape-shell': landscapeDisplay && !continuousReader,
      'reader-continuous-shell': continuousReader,
    }"
    fluid
    v-if="pages.length > 0"
    :style="`width: 100%; background-color: ${backgroundColor}`"
  >
    <div>
      <v-slide-y-transition>
        <!-- Top Toolbar-->
        <v-toolbar
          dense elevation="1"
          v-if="showToolbars && !reflowCropMode && !readerCropMode"
          class="settings full-width"
          style="position: fixed; top: 0; z-index: 10"
        >
          <v-btn
            icon
            @click="closeBook"
          >
            <v-icon>mdi-arrow-left</v-icon>
          </v-btn>
          <v-toolbar-title class="reader-toolbar-title text-truncate">{{ bookTitle }}</v-toolbar-title>
          <v-spacer></v-spacer>

          <v-tooltip bottom v-if="incognito">
            <template v-slot:activator="{ on }">
              <v-icon v-on="on">mdi-incognito</v-icon>
            </template>
            <span>{{ $t('bookreader.tooltip_incognito') }}</span>
          </v-tooltip>

          <v-btn
            icon
            :disabled="!screenfull.isEnabled"
            @click="screenfull.isFullscreen ? screenfull.exit() : enterFullscreen()">
            <v-icon>{{ fullscreenIcon }}</v-icon>
          </v-btn>

          <v-btn
            icon
            :title="nightDisplay ? $t('theme.light').toString() : $t('theme.dark').toString()"
            @click="toggleNightDisplay"
          >
            <v-icon>{{ nightDisplay ? 'mdi-white-balance-sunny' : 'mdi-weather-night' }}</v-icon>
          </v-btn>

          <v-btn
            v-if="!activeReflowMode"
            icon
            :color="magnifierActive ? 'primary' : undefined"
            :title="magnifierActive ? '关闭局部放大镜' : '选择放大镜直径'"
            :aria-label="magnifierActive ? '关闭局部放大镜' : '选择放大镜直径'"
            @click="handleMagnifierClick"
            @pointerdown="startMagnifierPress"
            @pointerup="finishMagnifierPress"
            @pointercancel="cancelMagnifierPress"
            @pointerleave="cancelMagnifierPress"
            @contextmenu.prevent
          >
            <v-icon>{{ magnifierActive ? 'mdi-magnify-close' : 'mdi-magnify-plus-outline' }}</v-icon>
          </v-btn>

          <v-btn
            v-if="isPdf && $vuetify.breakpoint.mdAndUp"
            icon
            :disabled="continuousReader"
            :title="landscapeDisplay ? 'Portrait' : 'Landscape'"
            @click="toggleLandscapeDisplay"
          >
            <v-icon>{{ landscapeDisplay ? 'mdi-phone-rotate-portrait' : 'mdi-phone-rotate-landscape' }}</v-icon>
          </v-btn>

          <v-btn
            v-if="isPdf && $vuetify.breakpoint.mdAndUp"
            icon
            :disabled="continuousReader"
            title="Reflow"
            @click="toggleReflowMode"
          >
            <v-icon>{{ reflowMode || reflowSetupMode ? 'mdi-file-document' : 'mdi-file-document-outline' }}</v-icon>
          </v-btn>

          <v-btn
            v-if="$vuetify.breakpoint.mdAndUp"
            icon
            @click="showHelp = !showHelp">
            <v-icon>mdi-help-circle</v-icon>
          </v-btn>

          <v-btn
            v-if="$vuetify.breakpoint.mdAndUp"
            icon
            @click="showExplorer = !showExplorer"
          >
            <v-icon>mdi-view-grid</v-icon>
          </v-btn>
          <v-btn
            v-if="isPdf && $vuetify.breakpoint.mdAndUp"
            icon
            :title="$t('browse_book.pdf_toc')"
            :disabled="pdfTocLoading"
            @click="togglePdfToc"
          >
            <v-icon>mdi-table-of-contents</v-icon>
          </v-btn>
          <v-btn
            v-if="$vuetify.breakpoint.mdAndUp"
            icon
            @click="showSettings = !showSettings"
          >
            <v-icon>mdi-cog</v-icon>
          </v-btn>

          <v-menu offset-y>
            <template v-slot:activator="{ on }">
              <v-btn icon v-on="on" @click.prevent="">
                <v-icon>mdi-dots-vertical</v-icon>
              </v-btn>
            </template>
            <v-list>
              <template v-if="$vuetify.breakpoint.smAndDown">
                <v-list-item :disabled="continuousReader" @click="toggleLandscapeDisplay">
                  <v-list-item-icon>
                    <v-icon>{{ landscapeDisplay ? 'mdi-phone-rotate-portrait' : 'mdi-phone-rotate-landscape' }}</v-icon>
                  </v-list-item-icon>
                  <v-list-item-title>{{ landscapeDisplay ? 'Portrait' : 'Landscape' }}</v-list-item-title>
                </v-list-item>
                <v-list-item v-if="isPdf" :disabled="continuousReader" @click="toggleReflowMode">
                  <v-list-item-icon>
                    <v-icon>{{ reflowMode || reflowSetupMode ? 'mdi-file-document' : 'mdi-file-document-outline' }}</v-icon>
                  </v-list-item-icon>
                  <v-list-item-title>Reflow</v-list-item-title>
                </v-list-item>
                <v-list-item @click="showHelp = !showHelp">
                  <v-list-item-icon>
                    <v-icon>mdi-help-circle</v-icon>
                  </v-list-item-icon>
                  <v-list-item-title>{{ $t('bookreader.help') }}</v-list-item-title>
                </v-list-item>
                <v-list-item
                  v-if="!activeReflowMode"
                  @click="handleMagnifierClick"
                  @pointerdown="startMagnifierPress"
                  @pointerup="finishMagnifierPress"
                  @pointercancel="cancelMagnifierPress"
                  @pointerleave="cancelMagnifierPress"
                  @contextmenu.prevent
                >
                  <v-list-item-icon>
                    <v-icon>{{ magnifierActive ? 'mdi-magnify-close' : 'mdi-magnify-plus-outline' }}</v-icon>
                  </v-list-item-icon>
                  <v-list-item-title>{{ magnifierActive ? '关闭局部放大镜' : '选择放大镜直径' }}</v-list-item-title>
                </v-list-item>
                <v-list-item @click="showExplorer = !showExplorer">
                  <v-list-item-icon>
                    <v-icon>mdi-view-grid</v-icon>
                  </v-list-item-icon>
                  <v-list-item-title>{{ $t('common.pages') }}</v-list-item-title>
                </v-list-item>
                <v-list-item v-if="isPdf" :disabled="pdfTocLoading" @click="togglePdfToc">
                  <v-list-item-icon>
                    <v-icon>mdi-table-of-contents</v-icon>
                  </v-list-item-icon>
                  <v-list-item-title>{{ $t('browse_book.pdf_toc') }}</v-list-item-title>
                </v-list-item>
                <v-list-item @click="showSettings = !showSettings">
                  <v-list-item-icon>
                    <v-icon>mdi-cog</v-icon>
                  </v-list-item-icon>
                  <v-list-item-title>{{ $t('bookreader.reader_settings') }}</v-list-item-title>
                </v-list-item>
                <v-divider/>
              </template>
              <v-list-item @click="downloadCurrentPage">
                <v-list-item-title>{{ $t('bookreader.download_current_page') }}</v-list-item-title>
              </v-list-item>
              <v-list-item @click="setCurrentPageAsPoster(ItemTypes.BOOK)">
                <v-list-item-title>{{ $t('bookreader.set_current_page_as_book_poster') }}</v-list-item-title>
              </v-list-item>
              <v-list-item v-if="!book.oneshot" @click="setCurrentPageAsPoster(ItemTypes.SERIES)">
                <v-list-item-title>{{ $t('bookreader.set_current_page_as_series_poster') }}</v-list-item-title>
              </v-list-item>
              <v-list-item v-if="contextReadList" @click="setCurrentPageAsPoster(ItemTypes.READLIST)">
                <v-list-item-title>{{ $t('bookreader.set_current_page_as_readlist_poster') }}</v-list-item-title>
              </v-list-item>
            </v-list>
          </v-menu>
        </v-toolbar>
      </v-slide-y-transition>

      <v-slide-y-reverse-transition>
        <!-- Bottom Toolbar-->
        <v-toolbar
          dense
          elevation="1"
          class="settings full-width"
          style="position: fixed; bottom: 0; z-index: 10"
          horizontal
          v-if="showToolbars && !reflowCropMode && !readerCropMode"
        >
          <v-row justify="center">
            <!--  Menu: page slider  -->
            <v-col class="px-0">
              <v-slider
                hide-details
                thumb-label
                @change="goTo"
                v-model="goToPage"
                class="align-center"
                min="1"
                :max="pagesCount"
              >
                <template v-slot:prepend>
                  <v-icon
                    v-if="isPdf"
                    class="mr-2"
                    :aria-label="$t('browse_book.pdf_toc')"
                    :title="$t('browse_book.pdf_toc')"
                    @click="openPdfToc"
                  >mdi-table-of-contents</v-icon>
                  <v-icon @click="previousBook" class="">mdi-undo</v-icon>
                  <v-icon @click="goToFirst" class="mx-2">mdi-skip-previous</v-icon>
                  <v-label>
                    {{ page }}
                  </v-label>
                </template>
                <template v-slot:append>
                  <v-label>
                    {{ pagesCount }}
                  </v-label>
                  <v-icon @click="goToLast" class="mx-1">mdi-skip-next</v-icon>
                  <v-icon @click="nextBook" class="">mdi-redo</v-icon>
                </template>
              </v-slider>
            </v-col>
          </v-row>

        </v-toolbar>
      </v-slide-y-reverse-transition>
    </div>

    <div
      class="full-height reader-frame"
      :class="{'reader-frame-landscape': landscapeDisplay && !continuousReader}"
    >
      <div
        v-if="isPdf && k2ReflowMode && !continuousReader"
        class="reflow-reader"
        v-touch="reflowTouchHandlers"
        @click.capture="handleReflowReaderClick"
      >
        <k2-reflowed-page
          ref="k2ReflowedPage"
          :page="currentPage"
          :target-width="reflowTargetWidth"
          :rotation="readerRotation"
          :start-at-end="k2ReflowStartAtEnd"
          :crop-rois-by-parity="reflowSettings.cropRoisByParity"
          :settings="reflowSettings.k2Settings"
          :night-display="nightDisplay"
          :magnifier-active="magnifierActive"
          :controls-top-offset="reflowControlsTopOffset"
          :controls-bottom-offset="reflowControlsBottomOffset"
          @exit-k2-reflow="exitK2ReflowMode"
          @source-previous="k2SourcePreviousPage"
          @source-next="k2SourceNextPage"
          @crop-mode-change="setReflowCropMode"
          @crop-rois-change="setReflowCropRois"
          @settings-change="setK2ReflowSettings"
          @rotation-change="setReaderRotation"
          @page-image-transfer="recordReflowAssetTransfer"
          @show-pdf-toc="openPdfToc"
          @toggle-night-display="toggleNightDisplay"
          @toggle-magnifier="toggleMagnifier"
          @configure-magnifier="openMagnifierSettings"
          @back-to-book="closeBook"
        />
      </div>

      <div
        v-else-if="isPdf && (reflowMode || reflowSetupMode) && !continuousReader"
        class="reflow-reader"
        v-touch="reflowTouchHandlers"
        @click.capture="handleReflowReaderClick"
      >
        <reflowed-page
          ref="reflowedPage"
          :page="reflowRootPageDto"
          :target-width="reflowTargetWidth"
          :rotation="readerRotation"
          :options="reflowOptions"
          :cached-items="cachedReflowItems(reflowRootPageDto)"
          :cached-page-background="cachedReflowBackground(reflowRootPageDto)"
          :cached-page-texture-url="cachedReflowTextureUrl(reflowRootPageDto)"
          :cached-page-texture-blob="cachedReflowTextureBlob(reflowRootPageDto)"
          :cached-work-width="cachedReflowWorkWidth(reflowRootPageDto)"
          :cached-work-height="cachedReflowWorkHeight(reflowRootPageDto)"
          :cached-transfer-stats="cachedReflowTransferStats(reflowRootPageDto)"
          :session-transfer-bytes="reflowSessionTransferBytes"
          :session-reflow-transfer-bytes="reflowSessionResponseTransferBytes"
          :session-original-transfer-bytes="reflowSessionOriginalTransferBytes"
          :continuation-pages="reflowContinuationPages"
          :cache-key="reflowCacheKey"
          :night-display="nightDisplay"
          :server-reflow="reflowSettings.processingMode === 'server'"
          :server-reflow-url="reflowPageUrl(reflowRootPageDto)"
          :controls-top-offset="reflowControlsTopOffset"
          :controls-bottom-offset="reflowControlsBottomOffset"
          :start-at-end="reflowStartAtEnd"
          :defer-reflow="reflowSetupMode"
          :prefetch-ahead="reflowPrefetchAhead"
          :annotations="reflowAnnotations"
          :annotations-visible="reflowAnnotationsVisible"
          :annotation-edit-mode="reflowAnnotationEditMode"
          :annotation-tool="reflowAnnotationTool"
          :selected-annotation-id="reflowSelectedAnnotationId"
          :magnifier-active="magnifierActive"
          @image-preview="openReflowImagePreview"
          @text-scale-change="setReflowTextScale"
          @processing-mode-change="setReflowProcessingMode"
          @display-columns-change="setReflowDisplayColumns"
          @prefetch-ahead-change="setReflowPrefetchAhead"
          @annotations-visible-change="setReflowAnnotationsVisible"
          @annotation-edit-mode-change="setReflowAnnotationEditMode"
          @annotation-tool-change="setReflowAnnotationTool"
          @annotation-add="addReflowAnnotation"
          @annotation-remove="removeReflowAnnotation"
          @annotation-select="setReflowSelectedAnnotation"
          @annotation-page-select="jumpToReflowAnnotationPage"
          @annotation-list-collapse="collapseReflowAnnotationList"
          @column-count-change="setReflowColumnCount"
          @skew-correction-change="setReflowSkewCorrection"
          @auto-skew-correction-change="setReflowAutoSkewCorrection"
          @deskew-use-crop-region-change="setReflowDeskewUseCropRegion"
          @vertical-text-change="setReflowVerticalText"
          @vertical-direction-change="setReflowVerticalDirection"
          @stroke-strength-change="setReflowStrokeStrength"
          @image-quality-change="setReflowImageQuality"
          @algorithm-mode-change="setReflowAlgorithmMode"
          @formula-protection-change="setReflowFormulaProtection"
          @contrast-enhancement-change="setReflowContrastEnhancement"
          @match-background-change="setReflowMatchBackground"
          @match-background-mode-change="setReflowMatchBackgroundMode"
          @optimize-background-change="setReflowOptimizeBackground"
          @remove-background-change="setReflowRemoveBackground"
          @remove-watermark-change="setReflowRemoveWatermark"
          @block-spacing-change="setReflowBlockSpacing"
          @rotation-change="setReaderRotation"
          @crop-mode-change="setReflowCropMode"
          @crop-rois-change="setReflowCropRois"
          @manual-image-rois-change="setReflowManualImageRois"
          @deskew-analysis-rois-change="setReflowDeskewAnalysisRois"
          @start-reflow="startReflowMode"
          @force-reflow="forceCurrentReflow"
          @clear-reflow-cache="clearCurrentBookReflowCache"
          @exit-reflow="exitReflowMode"
          @reflowed="cacheReflowPage"
          @page-image-transfer="recordReflowAssetTransfer"
          @visible-source-page-change="setReflowVisiblePage"
          @source-previous="reflowSourcePreviousPage"
          @source-next="reflowSourceNextPage"
          @show-pdf-toc="openPdfToc"
          @toggle-night-display="toggleNightDisplay"
          @toggle-magnifier="toggleMagnifier"
          @configure-magnifier="openMagnifierSettings"
          @toggle-reader-toolbar="toggleToolbars"
          @back-to-book="closeBook"
        />
        <reflowed-page
          v-for="prefetchPage in prefetchReflowPages"
          :key="`reflow-prefetch-${prefetchPage.number}-${reflowCacheKey}`"
          class="reflow-prefetch"
          :page="prefetchPage"
          :target-width="reflowTargetWidth"
          :rotation="readerRotation"
          :options="reflowOptions"
          :cached-items="cachedReflowItems(prefetchPage)"
          :cached-page-background="cachedReflowBackground(prefetchPage)"
          :cached-page-texture-url="cachedReflowTextureUrl(prefetchPage)"
          :cached-page-texture-blob="cachedReflowTextureBlob(prefetchPage)"
          :cached-work-width="cachedReflowWorkWidth(prefetchPage)"
          :cached-work-height="cachedReflowWorkHeight(prefetchPage)"
          :cached-transfer-stats="cachedReflowTransferStats(prefetchPage)"
          :cache-key="reflowCacheKey"
          :night-display="nightDisplay"
          :server-reflow="reflowSettings.processingMode === 'server'"
          :server-reflow-url="reflowPageUrl(prefetchPage)"
          :controls-top-offset="0"
          preload
          @reflowed="cacheReflowPage"
          @page-image-transfer="recordReflowAssetTransfer"
        />
      </div>

      <continuous-reader
        v-else-if="continuousReader"
        :key="`continuous-reader-${readerViewKey}`"
        :pages="pages"
        :page.sync="page"
          :animations="animations"
          :scale="continuousScale"
          :sidePadding="sidePadding"
          :page-margin="pageMargin"
          :image-filter="normalReaderImageFilter"
          :rotation="readerRotation"
          :skew-correction="readerSkewCorrection"
          :contrast-enhancement="readerContrastEnhancement"
          :bleach-text="readerBleachText"
          :stroke-strength="readerStrokeStrength"
          :contrast-level="readerContrastLevel"
          :crop-regions-by-parity="readerCropRegionsByParity"
          :page-display-urls="readerDeskewedPageUrls"
          :active-crop-region="readerActiveCropRegion"
        @menu="toggleToolbars()"
        @jump-previous="jumpToPrevious()"
        @jump-next="jumpToNext()"
      ></continuous-reader>

      <paged-reader
        v-else
        :key="`paged-reader-${readerViewKey}`"
        ref="pagedReader"
        :pages="pages"
        :page.sync="page"
        :landscape-display="landscapeDisplay"
        :reading-direction="readingDirection"
        :page-layout="pageLayout"
        :scale="scale"
        :animations="animations"
        :swipe="pagedSwipeEnabled"
        :left-navigation-action="pagedLeftNavigationAction"
        :image-filter="normalReaderImageFilter"
        :rotation="readerRotation"
        :skew-correction="readerSkewCorrection"
        :contrast-enhancement="readerContrastEnhancement"
        :bleach-text="readerBleachText"
        :stroke-strength="readerStrokeStrength"
        :contrast-level="readerContrastLevel"
        :crop-regions-by-parity="readerCropRegionsByParity"
        :page-display-urls="readerDeskewedPageUrls"
        :active-crop-region="readerActiveCropRegion"
        :magnifier-active="magnifierActive"
        :toolbars-visible="showToolbars"
        @update:active-crop-region="setReaderActiveCropRegion"
        @menu="toggleToolbars()"
        @jump-previous="jumpToPrevious()"
        @jump-next="jumpToNext()"
      ></paged-reader>
    </div>

    <reflow-image-preview
      :src="reflowImagePreviewSrc"
      @close="closeReflowImagePreview"
    />

    <reader-image-magnifier
      :active="magnifierActive"
      :diameter="magnifierDiameter"
      :magnification="magnifierMagnification"
    />

    <v-dialog v-model="magnifierDiameterDialog" max-width="360">
      <v-card>
        <v-card-title class="text-subtitle-1">放大镜设置</v-card-title>
        <v-card-text>
          <v-slider
            v-model="magnifierDiameterDraft"
            label="直径"
            min="96"
            max="320"
            step="8"
            thumb-label
            suffix=" px"
          />
          <v-slider
            v-model="magnifierMagnificationDraft"
            label="放大倍数"
            min="1.25"
            max="5"
            step="0.25"
            thumb-label
            suffix="x"
          />
        </v-card-text>
        <v-card-actions>
          <v-spacer />
          <v-btn text @click="magnifierDiameterDialog = false">取消</v-btn>
          <v-btn color="primary" text @click="applyMagnifierSettings">启用</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>

    <div v-if="readerCropMode" class="reader-crop-panel" @click.stop>
      <div class="reader-crop-toolbar">
        <v-btn small @click="cancelReaderCropMode">取消</v-btn>
        <v-btn small color="primary" :disabled="!readerCropCanComplete" @click="completeReaderCropMode">完成</v-btn>
        <span>拖拽选择{{ readerCropPageParityLabel }}区域 {{ readerActiveCropRegion + 1 }}</span>
        <div class="reader-crop-zoom-controls">
          <v-btn icon small dark :disabled="readerCropZoom <= 0.5" @click="adjustReaderCropZoom(-1)">
            <v-icon small>mdi-minus</v-icon>
          </v-btn>
          <span>{{ readerCropZoomPercent }}%</span>
          <v-btn icon small dark :disabled="readerCropZoom >= 4" @click="adjustReaderCropZoom(1)">
            <v-icon small>mdi-plus</v-icon>
          </v-btn>
          <v-btn small :color="!readerCropPanMode ? 'primary' : undefined" @click="setReaderCropPanMode(false)">框选</v-btn>
          <v-btn small :color="readerCropPanMode ? 'primary' : undefined" @click="setReaderCropPanMode(true)">平移</v-btn>
        </div>
        <div class="reader-crop-skew-control">
          <span>手动纠斜</span>
          <v-btn icon small dark @click="adjustReaderCropSkewCorrection(-0.5)">
            <v-icon small>mdi-minus</v-icon>
          </v-btn>
          <input
            type="range"
            min="-10"
            max="10"
            step="0.5"
            :value="readerSkewCorrection"
            @input="setReaderCropSkewCorrection"
          />
          <v-btn icon small dark @click="adjustReaderCropSkewCorrection(0.5)">
            <v-icon small>mdi-plus</v-icon>
          </v-btn>
          <span>{{ readerSkewCorrectionLabel }}</span>
        </div>
      </div>
      <div ref="readerCropViewport" class="reader-crop-viewport" :class="{'reader-crop-viewport-pan': readerCropPanMode}">
        <div
          class="reader-crop-stage"
          :style="readerCropStageStyle"
          @pointerdown="startReaderCrop"
          @pointermove="moveReaderCrop"
          @pointerup="finishReaderCrop"
          @pointercancel="cancelReaderCropDraft"
        >
          <img
            ref="readerCropImage"
            :src="readerCropImageSrc"
            class="reader-crop-image"
            alt=""
            draggable="false"
          />
          <div
            v-for="rect in readerCropRects"
            :key="rect.key"
            class="reader-crop-rect"
            :class="{'reader-crop-rect-active': rect.active, 'reader-crop-rect-secondary': !rect.active}"
            :style="rect.style"
          />
          <div
            v-if="readerCropActiveRect"
            class="reader-crop-selection-controls"
            :style="readerCropActiveRect"
          >
            <button
              type="button"
              class="reader-crop-move-handle"
              :class="{'reader-crop-move-handle-active': readerCropAdjustMode === 'move'}"
              title="移动选区"
              aria-label="移动选区"
              @pointerdown.stop="startReaderCropAdjustment($event, 'move')"
            >
              <v-icon x-small>mdi-cursor-move</v-icon>
            </button>
            <button
              v-for="edge in readerCropResizeEdges"
              :key="edge"
              type="button"
              class="reader-crop-resize-handle"
              :class="[`reader-crop-resize-${edge}`, {'reader-crop-resize-handle-active': readerCropAdjustMode === edge}]"
              :title="readerCropResizeEdgeLabel(edge)"
              :aria-label="readerCropResizeEdgeLabel(edge)"
              @pointerdown.stop="startReaderCropAdjustment($event, edge)"
            />
          </div>
        </div>
      </div>
    </div>

    <thumbnail-explorer-dialog
      v-model="showExplorer"
      :bookId="bookId"
      @go="goTo"
      :pagesCount="pagesCount"
    ></thumbnail-explorer-dialog>

    <v-bottom-sheet
      v-model="showPdfToc"
      :close-on-content-click="false"
      max-width="500"
      @keydown.esc.stop=""
      scrollable
    >
      <v-card>
        <v-toolbar dark color="primary">
          <v-btn icon dark @click="showPdfToc = false">
            <v-icon>mdi-close</v-icon>
          </v-btn>
          <v-toolbar-title>{{ $t('browse_book.pdf_toc') }}</v-toolbar-title>
          <v-spacer />
          <template v-if="!pdfTocEditing">
            <v-btn icon dark :disabled="pdfTocLoading || pdfTocSaving" :aria-label="$t('browse_book.pdf_toc_edit')" :title="$t('browse_book.pdf_toc_edit')" @click="startPdfTocEditing">
              <v-icon>mdi-pencil</v-icon>
            </v-btn>
            <v-menu offset-y>
              <template v-slot:activator="{on, attrs}">
                <v-btn icon dark :aria-label="$t('browse_book.pdf_toc_file_options')" v-bind="attrs" v-on="on">
                  <v-icon>mdi-dots-vertical</v-icon>
                </v-btn>
              </template>
              <v-list dense>
                <v-list-item :disabled="pdfTocLoading || pdfTocSaving" @click="exportPdfToc">
                  <v-list-item-icon><v-icon small>mdi-download</v-icon></v-list-item-icon>
                  <v-list-item-title>{{ $t('browse_book.pdf_toc_export') }}</v-list-item-title>
                </v-list-item>
                <v-list-item :disabled="pdfTocLoading || pdfTocSaving" @click="$refs.pdfTocImport.click()">
                  <v-list-item-icon><v-icon small>mdi-upload</v-icon></v-list-item-icon>
                  <v-list-item-title>{{ $t('browse_book.pdf_toc_import') }}</v-list-item-title>
                </v-list-item>
              </v-list>
            </v-menu>
          </template>
          <template v-else>
            <v-btn text dark :loading="pdfTocSaving" @click="savePdfTocEditing">{{ $t('browse_book.pdf_toc_save') }}</v-btn>
            <v-btn
              icon
              dark
              :aria-label="$t(pdfTocMinimized ? 'browse_book.pdf_toc_restore' : 'browse_book.pdf_toc_minimize')"
              :title="$t(pdfTocMinimized ? 'browse_book.pdf_toc_restore' : 'browse_book.pdf_toc_minimize')"
              @click="pdfTocMinimized = !pdfTocMinimized"
            >
              <v-icon>{{ pdfTocMinimized ? 'mdi-chevron-up' : 'mdi-chevron-down' }}</v-icon>
            </v-btn>
            <v-btn icon dark :aria-label="$t('browse_book.pdf_toc_cancel')" :title="$t('browse_book.pdf_toc_cancel')" @click="cancelPdfTocEditing">
              <v-icon>mdi-close</v-icon>
            </v-btn>
          </template>
          <input
            ref="pdfTocImport"
            type="file"
            accept="application/json,.json"
            hidden
            @change="importPdfToc"
          />
        </v-toolbar>
        <div v-if="pdfTocEditing && !pdfTocMinimized" class="pdf-toc-editor-actions">
          <v-btn icon small :disabled="!pdfTocSelectedPath" :aria-label="$t('browse_book.pdf_toc_insert')" :title="$t('browse_book.pdf_toc_insert')" @click="insertSelectedPdfTocEntry">
            <v-icon small>mdi-plus</v-icon>
          </v-btn>
          <v-btn icon small :disabled="!pdfTocSelectedPath || isSelectedPdfTocFirst" aria-label="Move up" @click="moveSelectedPdfTocEntry(-1)">
            <v-icon small>mdi-arrow-up</v-icon>
          </v-btn>
          <v-btn icon small :disabled="!pdfTocSelectedPath" aria-label="Move down" @click="moveSelectedPdfTocEntry(1)">
            <v-icon small>mdi-arrow-down</v-icon>
          </v-btn>
          <v-btn icon small :disabled="!pdfTocSelectedPath || isSelectedPdfTocFirst" :aria-label="$t('browse_book.pdf_toc_indent')" @click="indentSelectedPdfTocEntry">
            <v-icon small>mdi-arrow-right</v-icon>
          </v-btn>
          <v-btn icon small :disabled="!pdfTocSelectedPath || pdfTocSelectedPath.length < 2" :aria-label="$t('browse_book.pdf_toc_outdent')" @click="outdentSelectedPdfTocEntry">
            <v-icon small>mdi-arrow-left</v-icon>
          </v-btn>
          <v-btn icon small :disabled="!pdfTocSelectedPath" aria-label="Delete entry" @click="removeSelectedPdfTocEntry">
            <v-icon small>mdi-delete</v-icon>
          </v-btn>
        </div>

        <v-card-text class="pa-0">
          <template v-if="!pdfTocMinimized">
          <v-alert v-if="pdfTocError" type="error" text dense class="ma-3">
            {{ pdfTocError }}
          </v-alert>
          <v-progress-linear v-if="pdfTocLoading || pdfTocSaving" indeterminate color="primary" />
          <div v-else-if="pdfTocEditing" class="pdf-toc-editor-scroll" :style="pdfTocEditorScrollStyle" @scroll.passive="onPdfTocEditorScroll">
            <v-list dense class="pdf-toc-editor-list">
              <div :style="{height: `${pdfTocVirtualWindow.offsetTop}px`}" />
            <v-list-item
              v-for="row in pdfTocVirtualRows"
              :key="row.path.join('-')"
              class="pdf-toc-editor-row"
              :style="{height: `${pdfTocEditorRowHeight}px`}"
              :class="{ 'pdf-toc-editor-row-selected': isPdfTocPathSelected(row.path) }"
              @click="selectPdfTocEntry(row.path)"
            >
              <v-btn
                v-if="row.entry.children && row.entry.children.length"
                icon
                small
                class="pdf-toc-editor-toggle"
                :aria-label="$t('browse_book.pdf_toc_focus')"
                :title="$t('browse_book.pdf_toc_focus')"
                @click.stop="focusPdfTocEntry(row.path)"
              >
                <v-icon small>{{ isPdfTocPathExpanded(row.path) ? 'mdi-chevron-down' : 'mdi-chevron-right' }}</v-icon>
              </v-btn>
              <div class="pdf-toc-editor-indent" :style="{width: `${row.depth * 20}px`}" />
              <template v-if="isPdfTocPathSelected(row.path)">
                <v-text-field
                  v-model="row.entry.title"
                  dense
                  hide-details
                  :label="$t('browse_book.pdf_toc_title')"
                  class="mr-2"
                />
                <v-text-field
                  v-model.number="row.entry.page"
                  dense
                  hide-details
                  type="number"
                  min="1"
                  :max="pagesCount"
                  :label="$t('browse_book.pdf_toc_page')"
                  class="pdf-toc-page-field mr-1"
                />
              </template>
              <template v-else>
                <span class="pdf-toc-editor-title">{{ row.entry.title }}</span>
                <span class="pdf-toc-editor-page">{{ row.entry.page || '' }}</span>
              </template>
            </v-list-item>
            <v-btn v-if="pdfTocDraftRows.length === 0" text class="ma-4" @click="addPdfTocEntry()">
              <v-icon left>mdi-plus</v-icon>{{ $t('browse_book.pdf_toc_add') }}
            </v-btn>
              <div :style="{height: `${Math.max(0, pdfTocVirtualWindow.totalHeight - pdfTocVirtualWindow.offsetTop - pdfTocVirtualRows.length * pdfTocEditorRowHeight)}px`}" />
            </v-list>
            <div class="pdf-toc-editor-resize-handle" @pointerdown="startPdfTocEditorResize">
              <v-icon small>mdi-drag-horizontal</v-icon>
            </div>
          </div>
          <toc-list
            v-else-if="pdfTocFlattened.length > 0"
            :toc="pdfTocFlattened"
            @goto="goToPdfTocEntry"
          />
          <v-alert v-else type="info" text dense class="ma-4">
            <div>{{ $t('browse_book.pdf_toc_empty') }}</div>
            <v-btn small text class="mt-2" @click="startPdfTocEditing(true)">
              <v-icon left small>mdi-plus</v-icon>{{ $t('browse_book.pdf_toc_add') }}
            </v-btn>
          </v-alert>
          </template>
        </v-card-text>
      </v-card>
    </v-bottom-sheet>

    <v-bottom-sheet
      v-model="showSettings"
      :close-on-content-click="false"
      max-width="500"
      @keydown.esc.stop=""
      scrollable
    >
      <v-card>
        <v-toolbar dark color="primary">
          <v-btn icon dark @click="showSettings = false">
            <v-icon>mdi-close</v-icon>
          </v-btn>
          <v-toolbar-title>{{ $t('bookreader.reader_settings') }}</v-toolbar-title>
        </v-toolbar>

        <v-card-text class="pa-0">
          <v-list class="full-height full-width">
            <v-subheader class="font-weight-black text-h6">{{ $t('bookreader.settings.general') }}</v-subheader>
            <v-list-item>
              <settings-select
                :items="readingDirs"
                v-model="readingDirection"
                :label="$t('bookreader.settings.reading_mode')"
              />
            </v-list-item>

            <v-list-item>
              <settings-switch v-model="animations"
                               :label="$t('bookreader.settings.animate_page_transitions')"/>
            </v-list-item>

            <v-list-item>
              <settings-switch v-model="swipe" :label="$t('bookreader.settings.gestures')"/>
            </v-list-item>

            <v-list-item>
              <settings-switch v-model="alwaysFullscreen" :label="$t('bookreader.settings.always_fullscreen')"
                               :disabled="!screenfull.isEnabled"/>
            </v-list-item>

            <v-subheader class="font-weight-black text-h6">{{ $t('bookreader.settings.display') }}</v-subheader>
            <v-list-item>
              <settings-select
                :items="backgroundColors"
                v-model="backgroundColor"
                :label="$t('bookreader.settings.background_color')"
              />
            </v-list-item>
            <v-list-item v-if="!activeReflowMode">
              <v-slider
                v-model="readerStrokeStrength"
                label="笔画加粗"
                min="0"
                max="3"
                step="0.1"
                thumb-label
              />
            </v-list-item>
            <v-list-item v-if="!activeReflowMode">
              <settings-switch v-model="readerContrastEnhancement" label="高对比度漂白与字迹增强"/>
            </v-list-item>
            <v-list-item v-if="!activeReflowMode">
              <settings-switch v-model="readerBleachText" label="漂白文字背景"/>
            </v-list-item>
            <v-list-item v-if="!activeReflowMode">
              <v-slider
                v-model="readerContrastLevel"
                label="对比度"
                min="50"
                max="200"
                step="5"
                thumb-label
                suffix="%"
              />
            </v-list-item>
            <v-list-item v-if="isPdf">
              <div class="reader-rotation-setting">
                <span class="mr-2 text-caption">旋转</span>
                <v-btn small class="mr-1" :color="readerRotation === -90 ? 'primary' : undefined" @click="setReaderRotation(-90)">
                  -90°
                </v-btn>
                <v-btn small class="mr-1" :color="readerRotation === 0 ? 'primary' : undefined" @click="setReaderRotation(0)">
                  0°
                </v-btn>
                <v-btn small class="mr-1" :color="readerRotation === 90 ? 'primary' : undefined" @click="setReaderRotation(90)">
                  +90°
                </v-btn>
                <v-btn small :color="readerRotation === 180 ? 'primary' : undefined" @click="setReaderRotation(180)">
                  180°
                </v-btn>
              </div>
            </v-list-item>
            <v-list-item v-if="!activeReflowMode">
              <v-slider
                v-model="readerSkewCorrection"
                label="手动纠斜"
                min="-10"
                max="10"
                step="0.5"
                thumb-label
                suffix="°"
              >
                <template v-slot:prepend>
                  <v-btn icon small @click="adjustReaderSkewCorrection(-0.5)">
                    <v-icon small>mdi-minus</v-icon>
                  </v-btn>
                </template>
                <template v-slot:append>
                  <span class="mr-1 text-caption">{{ readerSkewCorrectionLabel }}</span>
                  <v-btn icon small @click="adjustReaderSkewCorrection(0.5)">
                    <v-icon small>mdi-plus</v-icon>
                  </v-btn>
                </template>
              </v-slider>
            </v-list-item>
            <v-list-item v-if="!activeReflowMode">
              <settings-switch v-model="readerCropEnabled" label="截取区域"/>
            </v-list-item>
            <v-list-item v-if="!activeReflowMode && readerCropEnabled">
              <settings-select
                :items="readerCropRegionCountOptions"
                :value="readerCropRegionCount"
                label="截取区域数量"
                @input="setReaderCropRegionCount"
              />
            </v-list-item>
            <v-list-item v-if="!activeReflowMode && readerCropEnabled">
              <span class="mr-2">{{ readerCropPageParityLabel }}</span>
              <v-btn
                v-for="region in readerCropRegionIndexes"
                :key="`reader-crop-region-${region}`"
                small
                class="mr-1"
                :color="readerActiveCropRegion === region ? 'primary' : undefined"
                @click="setReaderActiveCropRegion(region)"
              >区域 {{ region + 1 }}</v-btn>
              <v-btn small class="mr-2" @click="startReaderCropMode">设置截取区域</v-btn>
              <v-btn small text @click="clearReaderCropRegion">清除</v-btn>
            </v-list-item>

            <template v-if="continuousReader">
              <v-subheader class="font-weight-black text-h6">{{ $t('bookreader.settings.webtoon') }}</v-subheader>
              <v-list-item>
                <settings-select
                  :items="continuousScaleTypes"
                  v-model="continuousScale"
                  :label="$t('bookreader.settings.scale_type')"
                />
              </v-list-item>
              <v-list-item>
                <settings-select
                  :items="paddingPercentages"
                  v-model="sidePadding"
                  :label="$t('bookreader.settings.side_padding')"
                />
              </v-list-item>
              <v-list-item>
                <settings-select
                  :items="marginValues"
                  v-model="pageMargin"
                  :label="$t('bookreader.settings.page_margin')"
                />
              </v-list-item>
            </template>

            <template v-if="!continuousReader">
              <v-subheader class="font-weight-black text-h6">{{ $t('bookreader.settings.paged') }}</v-subheader>
              <v-list-item>
                <settings-select
                  :items="scaleTypes"
                  v-model="scale"
                  :label="$t('bookreader.settings.scale_type')"
                />
              </v-list-item>

              <v-list-item>
                <settings-select
                  :items="pageLayouts"
                  v-model="pageLayout"
                  :label="$t('bookreader.settings.page_layout')"
                />
              </v-list-item>

              <v-list-item>
                <settings-select
                  :items="pagedLeftNavigationActions"
                  v-model="pagedLeftNavigationAction"
                  label="左侧点击/左滑"
                />
              </v-list-item>

              <template v-if="isPdf">
                <v-subheader class="font-weight-black text-h6">Reflow</v-subheader>
                <v-list-item>
                  <settings-switch :value="reflowEnabled" label="Reflow page" @input="setReflowEnabled"/>
                </v-list-item>
              </template>
              <template v-if="isPdf && reflowEnabled">
                <v-tabs v-model="reflowSheetTab" grow dense class="px-2 pt-1">
                  <v-tab>排版</v-tab>
                  <v-tab>画面</v-tab>
                  <v-tab>裁切与高级</v-tab>
                </v-tabs>
                <v-tabs-items v-model="reflowSheetTab" class="reflow-tabs-items">
                  <v-tab-item>
                    <v-list-item v-if="reflowSettings.verticalText">
                      <settings-select
                        :items="reflowVerticalDirections"
                        v-model="reflowSettings.verticalDirection"
                        label="Vertical direction"
                      />
                    </v-list-item>
                    <v-list-item v-if="!reflowSettings.verticalText">
                      <settings-select
                        :items="reflowDisplayColumnOptions"
                        v-model="reflowSettings.displayColumns"
                        label="分栏排版"
                      />
                    </v-list-item>
                    <v-list-item>
                      <settings-select
                        :items="reflowColumnCounts"
                        v-model="reflowSettings.columnCount"
                        label="Columns"
                      />
                    </v-list-item>
                    <v-list-item>
                      <settings-switch v-model="reflowSettings.verticalText" label="Vertical text"/>
                    </v-list-item>
                    <v-list-item>
                      <settings-switch v-model="reflowSettings.formulaProtection" label="公式保护与原位排版"/>
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.textScale"
                        label="文字大小"
                        min="20"
                        max="200"
                        thumb-label
                        suffix="%"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.blockSpacing"
                        label="Spacing"
                        min="0"
                        max="24"
                        step="1"
                        thumb-label
                        suffix="px"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.columnGap"
                        label="Col Gap"
                        min="5"
                        max="80"
                        thumb-label
                        suffix="px"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.wordGap"
                        label="Word Gap"
                        min="1"
                        max="30"
                        thumb-label
                        suffix="px"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        :value="reflowPrefetchAhead"
                        @input="setReflowPrefetchAhead"
                        label="预重排页数"
                        min="0"
                        :max="10"
                        step="1"
                        thumb-label
                        hint="0 = 关闭预重排"
                        persistent-hint
                      />
                    </v-list-item>
                  </v-tab-item>

                  <v-tab-item>
                    <v-list-item>
                      <settings-switch v-model="reflowSettings.contrastEnhancement" label="高对比度漂白与字迹增强"/>
                    </v-list-item>
                    <v-list-item>
                      <settings-switch v-model="reflowSettings.matchBackground" label="背景跟随底色"/>
                    </v-list-item>
                    <v-list-item>
                      <settings-select
                        :items="reflowOptimizeBackgroundModes"
                        v-model="reflowSettings.optimizeBackground"
                        label="优化背景"
                      />
                    </v-list-item>
                    <v-list-item>
                      <settings-select
                        :items="reflowRemoveWatermarkModes"
                        v-model="reflowSettings.removeWatermark"
                        label="去除水印"
                      />
                    </v-list-item>
                    <v-list-item>
                      <settings-select
                        :items="reflowMatchBackgroundModes"
                        v-model="reflowSettings.matchBackgroundMode"
                        label="文字显示"
                      />
                    </v-list-item>
                    <v-list-item>
                      <settings-select
                        :items="reflowImageQualities"
                        v-model="reflowSettings.imageQuality"
                        label="字块质量"
                      />
                    </v-list-item>
                    <v-list-item>
                      <settings-select
                        :items="reflowAlgorithmModes"
                        v-model="reflowSettings.algorithmMode"
                        label="图片/文字算法"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.strokeStrength"
                        label="Stroke"
                        min="0.1"
                        max="3"
                        step="0.1"
                        thumb-label
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.threshold"
                        label="Threshold"
                        min="50"
                        max="230"
                        thumb-label
                      />
                    </v-list-item>
                  </v-tab-item>

                  <v-tab-item>
                    <v-list-item>
                      <settings-select
                        :items="reflowProcessingModes"
                        v-model="reflowSettings.processingMode"
                        label="重排位置"
                      />
                    </v-list-item>
                    <v-list-item>
                      <settings-switch v-model="reflowSettings.autoCropBorder" label="Auto crop borders"/>
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.marginTop"
                        label="Top crop"
                        min="0"
                        max="45"
                        thumb-label
                        suffix="%"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.marginRight"
                        label="Right crop"
                        min="0"
                        max="45"
                        thumb-label
                        suffix="%"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.marginBottom"
                        label="Bottom crop"
                        min="0"
                        max="45"
                        thumb-label
                        suffix="%"
                      />
                    </v-list-item>
                    <v-list-item>
                      <v-slider
                        v-model="reflowSettings.marginLeft"
                        label="Left crop"
                        min="0"
                        max="45"
                        thumb-label
                        suffix="%"
                      />
                    </v-list-item>
                  </v-tab-item>
                </v-tabs-items>
              </template>
            </template>


          </v-list>
        </v-card-text>
      </v-card>
    </v-bottom-sheet>
    <v-snackbar
      v-model="jumpToPreviousBook"
      :timeout="jumpConfirmationDelay"
      top
      color="rgba(0, 0, 0, 0.8)"
      multi-line
      class="mt-12"
    >
      <div class="body-1 pa-6">
        <p>{{ $t('bookreader.beginning_of_book') }}</p>
        <p v-if="!$_.isEmpty(siblingPrevious)">{{ $t('bookreader.move_previous') }}</p>
      </div>
    </v-snackbar>

    <v-snackbar
      v-model="jumpToNextBook"
      :timeout="jumpConfirmationDelay"
      top
      color="rgba(0, 0, 0, 0.8)"
      multi-line
      class="mt-12"
    >
      <div class="text-body-1 pa-6">
        <p>{{ $t('bookreader.end_of_book') }}</p>
        <p v-if="!$_.isEmpty(siblingNext)">{{ $t('bookreader.move_next') }}</p>
        <p v-else>{{ $t('bookreader.move_next_exit') }}</p>
      </div>
    </v-snackbar>

    <v-snackbar
      v-model="notificationReadingDirection.enabled"
      color="rgba(0, 0, 0, 0.8)"
      bottom
      timeout="3000"
    >
      <p class="text-body-1 text-center ma-0">
        {{
          readingDirectionText
        }}{{ notificationReadingDirection.fromMetadata ? '(' + $t('bookreader.from_series_metadata') + ')' : '' }}
      </p>
    </v-snackbar>

    <v-snackbar
      v-model="notification.enabled"
      color="rgba(0, 0, 0, 0.8)"
      centered
      :timeout="notification.timeout"
    >
      <p class="text-h6 text-center ma-0">
        {{ notification.message }}
      </p>
    </v-snackbar>

    <shortcut-help-dialog
      v-model="showHelp"
      :shortcuts="shortcutsHelp"
    />
    </v-container>
  </div>
</template>

<script lang="ts">
import {debounce} from 'lodash'
import {renderMarkdownDocument} from '@/functions/markdown'
import SettingsSelect from '@/components/SettingsSelect.vue'
import SettingsSwitch from '@/components/SettingsSwitch.vue'
import ThumbnailExplorerDialog from '@/components/dialogs/ThumbnailExplorerDialog.vue'
import ShortcutHelpDialog from '@/components/dialogs/ShortcutHelpDialog.vue'
import {getBookTitleCompact} from '@/functions/book-title'
import {checkImageSupport, ImageFeature} from '@/functions/check-image'
import {bookPageReflowUrl, bookPageUrl} from '@/functions/urls'
import {getFileFromUrl} from '@/functions/file'
import {isMobileReaderViewport, isStickyMobileReaderActive} from '@/functions/mobile-reader'
import {resizeImageFile} from '@/functions/resize-image'
import {ReadingDirection} from '@/types/enum-books'
import Vue from 'vue'
import {Location} from 'vue-router'
import PagedReader from '@/components/readers/PagedReader.vue'
import ContinuousReader from '@/components/readers/ContinuousReader.vue'
import ReflowedPage from '@/components/readers/ReflowedPage.vue'
import K2ReflowedPage from '@/components/readers/K2ReflowedPage.vue'
import ReaderImageMagnifier from '@/components/readers/ReaderImageMagnifier.vue'
import ReflowImagePreview from '@/components/readers/ReflowImagePreview.vue'
import TocList from '@/components/TocList.vue'
import {ContinuousScaleType, MarginValues, PaddingPercentage, PagedNavigationAction, PagedReaderLayout, ScaleType} from '@/types/enum-reader'
import {
  shortcutsLTR,
  shortcutsRTL,
  shortcutsSettingsPaged,
  shortcutsVertical,
} from '@/functions/shortcuts/paged-reader'
import {shortcutsMenus, shortcutsSettings} from '@/functions/shortcuts/bookreader'
import {shortcutsAll} from '@/functions/shortcuts/reader'
import {shortcutsSettingsContinuous} from '@/functions/shortcuts/continuous-reader'
import {BookDto, PageDto, PageDtoWithUrl} from '@/types/komga-books'
import {Context, ContextOrigin} from '@/types/context'
import {SeriesDto} from '@/types/komga-series'
import jsFileDownloader from 'js-file-downloader'
import screenfull from 'screenfull'
import {ItemTypes} from '@/types/items'
import {getBookReadRouteFromMedia} from '@/functions/book-format'
import {TocEntry} from '@/types/epub'
import {flattenToc} from '@/functions/toc'
import {
  buildPdfTocFromDraft,
  clampPdfTocEditorHeight,
  clonePdfTocDraft,
  countPdfTocEntries,
  createPdfTocDraft,
  indentPdfTocDraft,
  insertPdfTocDraftAfter,
  outdentPdfTocDraft,
  flattenPdfTocDraft,
  normalizePdfTocDraft,
  PDF_TOC_EDIT_EXPAND_LIMIT,
  PDF_TOC_EDITOR_HEIGHT_STORAGE_KEY,
  PDF_TOC_EDITOR_ROW_HEIGHT,
  getPdfTocVirtualWindow,
  normalizePdfTocOverrideStore,
  pdfTocEntriesEqual,
  PdfTocDraftEntry,
  PdfTocOverrideStore,
} from '@/functions/pdf-toc'
import {CLIENT_SETTING, ClientSettingUserUpdateDto} from '@/types/komga-clientsettings'
import {enhanceTextContrast} from '@/functions/image-enhancement'
import {canonicalPageImageUrl, loadCachedPageImageWithStats} from '@/functions/page-image-cache'
import {BookFileSettingsStore, normalizeBookFileSettingsStore, syncBookFileSettings} from '@/functions/book-file-settings'
import {normalizeReflowAnnotations, ReflowAnnotation, ReflowAnnotationType} from '@/functions/reflow-annotations'
import {reflowPrefetchPageNumbers} from '@/functions/reflow-stream'

const REFLOW_ANNOTATIONS_STORAGE_PREFIX = 'komga.pdfReflowAnnotations.'
const REFLOW_ANNOTATIONS_VISIBLE_STORAGE_PREFIX = 'komga.pdfReflowAnnotationsVisible.'
const REFLOW_SETTINGS_STORAGE_PREFIX = 'komga.pdfReflowSettings.'
const READER_IMAGE_SETTINGS_STORAGE_PREFIX = 'komga.readerImageSettings.'
const MAGNIFIER_DIAMETER_STORAGE_KEY = 'komga.readerMagnifierDiameter'
const MAGNIFIER_MAGNIFICATION_STORAGE_KEY = 'komga.readerMagnifierMagnification'
const DEFAULT_MAGNIFIER_DIAMETER = 184
const DEFAULT_MAGNIFIER_MAGNIFICATION = 2.5
const MAGNIFIER_DIAMETER_OPTIONS = [
  {text: '小（144 px）', value: 144},
  {text: '中（184 px）', value: 184},
  {text: '大（240 px）', value: 240},
]
const REFLOW_CACHE_BEHIND_COUNT = 3
const REFLOW_CONTINUATION_COUNT = 4
const REFLOW_PREFETCH_AHEAD_COUNT = 3
const REFLOW_PREFETCH_MAX_AHEAD = 10
const REFLOW_PREFETCH_STORAGE_KEY = 'komga.reflowPrefetchAhead'

type PdfReaderSettingsSnapshot = {
  mode?: 'normal' | 'reflow' | 'k2',
  reflow?: Record<string, any>,
  readerImage?: Record<string, any>,
  toc?: PdfTocDraftEntry[],
}

type PdfReaderSettingsStore = BookFileSettingsStore<PdfReaderSettingsSnapshot>

function reflowPrefetchConcurrency(serverMode: boolean): number {
  // local reflow is CPU bound: prefetching several pages at once only steals time
  // from the page the reader is actually waiting for
  if (!serverMode) return 1
  const cores = typeof navigator !== 'undefined' ? Number(navigator.hardwareConcurrency) : 0
  if (!Number.isFinite(cores) || cores <= 0) return 2
  return Math.max(1, Math.min(3, Math.floor(cores) - 1))
}
const REFLOW_PREFETCH_DELAY_MS = 150
const MAX_REFLOW_CACHE_ENTRIES = 16
const MAX_REFLOW_CROP_REGIONS = 8

function defaultCropRegionsByParity(enabled: boolean = false): any {
  return {
    enabled,
    regionCount: 2,
    odd: null,
    even: null,
    regions: {
      odd: Array(MAX_REFLOW_CROP_REGIONS).fill(null),
      even: Array(MAX_REFLOW_CROP_REGIONS).fill(null),
    },
    explicit: {
      odd: false,
      even: false,
    },
    explicitRegions: {
      odd: Array(MAX_REFLOW_CROP_REGIONS).fill(false),
      even: Array(MAX_REFLOW_CROP_REGIONS).fill(false),
    },
  }
}

function defaultManualImageRegionsByPage(): any {
  return {
    regionCount: 1,
    pages: {},
  }
}

function defaultReflowSettings(): any {
  return {
    processingMode: 'local',
    autoCropBorder: true,
    textScale: 50,
    columnCount: 1,
    displayColumns: 'auto',
    skewCorrection: 0,
    autoSkewCorrection: false,
    deskewUseCropRegion: false,
    threshold: 185,
    columnGap: 15,
    wordGap: 3,
    strokeStrength: 2,
    contrastEnhancement: true,
    matchBackground: false,
    matchBackgroundMode: 'grayscale',
    optimizeBackground: 'none',
    removeBackground: 'none',
    removeWatermark: 'none',
    imageQuality: 80,
    algorithmMode: 'original',
    blockSpacing: 3,
    verticalText: false,
    verticalDirection: 'rtl',
    formulaProtection: false,
    marginTop: 0,
    marginRight: 0,
    marginBottom: 0,
    marginLeft: 0,
    cropRoisByParity: defaultCropRegionsByParity(false),
    manualImageRoisByPage: defaultManualImageRegionsByPage(),
    deskewAnalysisRoisByParity: {
      odd: null,
      even: null,
    },
    k2Settings: {
      textScale: 80,
      maxColumns: 2,
      threshold: 185,
      strokeStrength: 0.8,
      contrastEnhancement: true,
      matchBackground: false,
      matchBackgroundMode: 'grayscale',
      optimizeBackground: 'none',
      removeBackground: 'none',
      removeWatermark: 'none',
      wordGap: 3,
      outputPadding: 16,
    },
  }
}

function defaultReaderBackgroundColor(date: Date = new Date()): 'black' | 'white' {
  const hour = date.getHours()
  return hour >= 6 && hour < 18 ? 'white' : 'black'
}

function defaultReaderImageSettings(): any {
  return {
    readingDirection: ReadingDirection.LEFT_TO_RIGHT,
    pageLayout: PagedReaderLayout.SINGLE_PAGE,
    leftNavigationAction: PagedNavigationAction.PREVIOUS,
    swipe: true,
    animations: true,
    scale: ScaleType.SCREEN,
    continuousScale: ContinuousScaleType.WIDTH,
    sidePadding: 0,
    pageMargin: 0,
    backgroundColor: defaultReaderBackgroundColor(),
    alwaysFullscreen: false,
    strokeStrength: 0,
    rotation: 0,
    skewCorrection: 0,
    contrastEnhancement: false,
    bleachText: false,
    contrastLevel: 100,
    cropRegionsByParity: defaultCropRegionsByParity(false),
  }
}

export default Vue.extend({
  name: 'DivinaReader',
  components: {
    ContinuousReader,
    PagedReader,
    ReflowedPage,
    K2ReflowedPage,
    ReaderImageMagnifier,
    ReflowImagePreview,
    TocList,
    SettingsSwitch,
    SettingsSelect,
    ThumbnailExplorerDialog,
    ShortcutHelpDialog,
  },
  data: function () {
    return {
      ItemTypes,
      screenfull,
      fullscreenIcon: 'mdi-fullscreen',
      book: {} as BookDto,
      series: {} as SeriesDto,
      context: {} as Context,
      contextName: '',
      incognito: false,
      siblingPrevious: {} as BookDto,
      siblingNext: {} as BookDto,
      jumpToNextBook: false,
      jumpToPreviousBook: false,
      jumpConfirmationDelay: 3000,
      notificationReadingDirection: {
        enabled: false,
        fromMetadata: false,
      },
      pages: [] as PageDtoWithUrl[],
      page: undefined as unknown as number,
      supportedMediaTypes: ['image/jpeg', 'image/png', 'image/gif'],
      convertTo: 'jpeg',
      showExplorer: false,
      showPdfToc: false,
      pdfTocLoading: false,
      pdfTocLoaded: false,
      pdfToc: [] as TocEntry[],
      pdfTocEditing: false,
      pdfTocMinimized: false,
      pdfTocEditorHeight: 240,
      pdfTocEditorScrollTop: 0,
      pdfTocEditorResizing: false,
      pdfTocEditorResizeStartY: 0,
      pdfTocEditorResizeStartHeight: 0,
      pdfTocSaving: false,
      pdfTocError: '',
      pdfTocDraft: [] as PdfTocDraftEntry[],
      pdfTocActivePath: undefined as number[] | undefined,
      pdfTocSelectedPath: undefined as number[] | undefined,
      pdfTocOverrides: {byBookId: {}, byFileHash: {}} as PdfTocOverrideStore,
      pdfTocRequestId: 0,
      showToolbars: false,
      showSettings: false,
      showHelp: false,
      reflowImagePreviewSrc: '',
      magnifierActive: false,
      magnifierDiameterDialog: false,
      magnifierDiameter: DEFAULT_MAGNIFIER_DIAMETER,
      magnifierDiameterOptions: MAGNIFIER_DIAMETER_OPTIONS,
      magnifierDiameterDraft: DEFAULT_MAGNIFIER_DIAMETER,
      magnifierMagnification: DEFAULT_MAGNIFIER_MAGNIFICATION,
      magnifierMagnificationDraft: DEFAULT_MAGNIFIER_MAGNIFICATION,
      magnifierPressTimer: undefined as number | undefined,
      magnifierLongPressTriggered: false,
      landscapeDisplay: false,
      viewportWidth: 0,
      viewportHeight: 0,
      lastMobileViewportHeight: 0,
      reflowSetupMode: false,
      reflowMode: false,
      k2ReflowMode: false,
      pdfModeBookId: '',
      reflowStartAtEnd: false,
      reflowRootPage: 1,
      k2ReflowStartAtEnd: false,
      reflowCropMode: false,
      reflowSettingsBookId: '',
      loadingReflowSettings: false,
      saveReflowSettingsServerDebounced: undefined as undefined | ((bookId?: string, settings?: Record<string, any>) => void),
      readerImageSettingsBookId: '',
      loadingReaderImageSettings: false,
      saveReaderImageSettingsServerDebounced: undefined as undefined | ((bookId?: string, settings?: Record<string, any>) => void),
      pdfReaderSettingsSyncToken: 0,
      reflowAnnotationsSaveQueue: Promise.resolve() as Promise<void>,
      markdownSource: '',
      markdownLoadError: '',
      reflowAnnotations: [] as ReflowAnnotation[],
      reflowAnnotationsVisible: false,
      reflowAnnotationsVisibleLoaded: false,
      reflowAnnotationsRestorePage: undefined as number | undefined,
      reflowAnnotationEditMode: false,
      reflowAnnotationTool: 'line' as ReflowAnnotationType | 'select' | 'eraser',
      reflowSelectedAnnotationId: '',
      reflowCache: {} as Record<string, any>,
      reflowSessionTransferBytes: 0,
      reflowSessionResponseTransferBytes: 0,
      reflowSessionOriginalTransferBytes: 0,
      reflowSessionTransferPages: {} as Record<string, boolean>,
      reflowPrefetchAhead: REFLOW_PREFETCH_AHEAD_COUNT,
      reflowPrefetchPages: [] as number[],
      reflowPrefetchTimer: undefined as number | undefined,
      reflowSettings: defaultReflowSettings(),
      reflowSheetTab: 0,
      goToPage: 1,
      settings: {
        pageLayout: PagedReaderLayout.SINGLE_PAGE,
        leftNavigationAction: PagedNavigationAction.PREVIOUS,
        swipe: true,
        alwaysFullscreen: false,
        animations: true,
        scale: ScaleType.SCREEN,
        continuousScale: ContinuousScaleType.WIDTH,
        sidePadding: 0,
        pageMargin: 0,
        readingDirection: ReadingDirection.LEFT_TO_RIGHT,
        backgroundColor: defaultReaderBackgroundColor(),
        strokeStrength: 0,
        rotation: 0,
        skewCorrection: 0,
        contrastEnhancement: false,
        bleachText: false,
        contrastLevel: 100,
        cropRegionsByParity: defaultCropRegionsByParity(false),
      },
      readerCropMode: false,
      readerCropDrawing: false,
      readerActiveCropRegion: 0,
      readerCropStart: {x: 0, y: 0},
      readerCropPreviousDraft: undefined as undefined | {x: number, y: number, w: number, h: number},
      readerCropDraft: undefined as undefined | {x: number, y: number, w: number, h: number},
      readerCropZoom: 1,
      readerCropPanMode: false,
      readerCropAdjustMode: undefined as undefined | 'move' | 'top' | 'right' | 'bottom' | 'left',
      readerCropAdjustMoved: false,
      readerCropAdjustPointerActive: false,
      readerCropAdjustStartPoint: {x: 0, y: 0},
      readerCropAdjustStartRegion: undefined as undefined | {x: number, y: number, w: number, h: number},
      readerCropImageUrl: '',
      readerCropImageRequestId: 0,
      readerCropImagePreparationTimer: undefined as number | undefined,
      readerCropPointerFrame: undefined as number | undefined,
      readerCropPendingPoint: undefined as {x: number, y: number} | undefined,
      readerCropPendingMode: undefined as undefined | 'draw' | 'adjust',
      readerCropPointerRect: undefined as {left: number, top: number, width: number, height: number} | undefined,
      readerDeskewedPageUrls: {} as Record<number, string>,
      readerViewKey: 0,
      shortcuts: {} as any,
      notification: {
        enabled: false,
        message: '',
        timeout: 4000,
      },
      readingDirs: Object.values(ReadingDirection).map(x => ({
        text: this.$i18n.t(`enums.reading_direction.${x}`),
        value: x,
      })),
      scaleTypes: Object.values(ScaleType).map(x => ({
        text: this.$i18n.t(x),
        value: x,
      })),
      continuousScaleTypes: Object.values(ContinuousScaleType).map(x => ({
        text: this.$i18n.t(x),
        value: x,
      })),
      pageLayouts: Object.values(PagedReaderLayout).map(x => ({
        text: this.$i18n.t(x),
        value: x,
      })),
      pagedLeftNavigationActions: [
        {text: '上一页', value: PagedNavigationAction.PREVIOUS},
        {text: '下一页', value: PagedNavigationAction.NEXT},
      ],
      reflowColumnCounts: [
        {text: '1', value: 1},
        {text: '2', value: 2},
        {text: '3', value: 3},
        {text: '4', value: 4},
      ],
      reflowDisplayColumnOptions: [
        {text: '自动双栏 (Auto)', value: 'auto'},
        {text: '单栏 (1 Column)', value: '1'},
        {text: '双栏 (2 Columns)', value: '2'},
      ],
      reflowVerticalDirections: [
        {text: 'Right to left', value: 'rtl'},
        {text: 'Left to right', value: 'ltr'},
      ],
      reflowProcessingModes: [
        {text: '本地重排', value: 'local'},
        {text: '服务端重排', value: 'server'},
      ],
      reflowMatchBackgroundModes: [
        {text: '原图', value: 'original'},
        {text: '灰阶', value: 'grayscale'},
        {text: '黑白', value: 'monochrome'},
      ],
      reflowOptimizeBackgroundModes: [
        {text: '关闭', value: 'none'},
        {text: '自适应去噪', value: 'normalize'},
        {text: '激进纯化', value: 'clean'},
      ],
      reflowRemoveBackgroundModes: [
        {text: '关闭', value: 'none'},
        {text: '自适应去噪', value: 'normalize'},
        {text: '激进纯化', value: 'clean'},
      ],
      reflowRemoveWatermarkModes: [
        {text: '关闭', value: 'none'},
        {text: '浅色水印抑制', value: 'light'},
        {text: '彩色印章抑制', value: 'color'},
      ],
      reflowImageQualities: [90, 80, 70, 60, 50, 40].map(value => ({
        text: `${value}%`,
        value,
      })),
      readerCropRegionCountOptions: Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) => ({
        text: `${index + 1}`,
        value: index + 1,
      })),
      reflowAlgorithmModes: [
        {text: '原始算法', value: 'original'},
        {text: 'KOReader 风格优化', value: 'koreader'},
      ],
      paddingPercentages: Object.values(PaddingPercentage).map(x => ({
        text: x === 0 ? this.$i18n.t('bookreader.settings.side_padding_none').toString() : `${x}%`,
        value: x,
      })),
      marginValues: Object.values(MarginValues).map(x => ({
        text: x === 0 ? this.$i18n.t('bookreader.settings.side_padding_none').toString() : `${x}px`,
        value: x,
      })),
      backgroundColors: [
        {text: this.$t('bookreader.settings.background_colors.white').toString(), value: 'white'},
        {text: this.$t('bookreader.settings.background_colors.gray').toString(), value: '#212121'},
        {text: this.$t('bookreader.settings.background_colors.black').toString(), value: 'black'},
      ],
    }
  },
  created() {
    this.$vuetify.rtl = false
    checkImageSupport(ImageFeature.WEBP_LOSSY, (isSupported) => {
      if (isSupported) this.supportedMediaTypes.push('image/webp')
    })
    checkImageSupport(ImageFeature.JPEG_XL, (isSupported) => {
      if (isSupported) this.supportedMediaTypes.push('image/jxl')
    })
    checkImageSupport(ImageFeature.AVIF, (isSupported) => {
      if (isSupported) this.supportedMediaTypes.push('image/avif')
    })
    this.shortcuts = this.$_.keyBy([...shortcutsSettings, ...shortcutsSettingsPaged, ...shortcutsSettingsContinuous, ...shortcutsMenus, ...shortcutsAll], x => x.key)
    this.saveReflowSettingsServerDebounced = debounce((bookId?: string, settings?: Record<string, any>) => this.saveReflowSettingsServer(bookId, settings), 700)
    this.saveReaderImageSettingsServerDebounced = debounce((bookId?: string, settings?: Record<string, any>) => this.saveReaderImageSettingsServer(bookId, settings), 700)
    window.addEventListener('keydown', this.keyPressed)
    if (screenfull.isEnabled) screenfull.on('change', this.fullscreenChanged)
  },
  async mounted() {
    this.loadPdfTocEditorHeight()
    window.addEventListener('resize', this.clampPdfTocEditorHeightToViewport)
    window.addEventListener('pointermove', this.resizePdfTocEditor)
    window.addEventListener('pointerup', this.stopPdfTocEditorResize)
    document.documentElement.classList.add('html-reader')
    document.body.classList.add('html-reader')
    this.updateViewportMetrics()
    window.addEventListener('resize', this.updateViewportMetrics)
    window.visualViewport?.addEventListener('resize', this.updateViewportMetrics)
    this.loadMagnifierSettings()
    this.loadReflowPrefetchAhead()

    this.$debug('[mounted]', 'route.query:', this.$route.query)

    this.readingDirection = this.$store.state.persistedState.webreader.readingDirection
    this.animations = this.$store.state.persistedState.webreader.animations
    this.pageLayout = this.$store.state.persistedState.webreader.paged.pageLayout
    this.pagedLeftNavigationAction = this.$store.state.persistedState.webreader.paged.leftNavigationAction
    this.swipe = this.$store.state.persistedState.webreader.swipe
    this.alwaysFullscreen = this.$store.state.persistedState.webreader.alwaysFullscreen
    this.scale = this.$store.state.persistedState.webreader.paged.scale
    this.continuousScale = this.$store.state.persistedState.webreader.continuous.scale
    this.sidePadding = this.$store.state.persistedState.webreader.continuous.padding
    this.pageMargin = this.$store.state.persistedState.webreader.continuous.margin
    this.backgroundColor = this.$store.state.persistedState.webreader.background
    this.readerImageSettingsBookId = this.bookId
    this.loadReaderImageSettings(this.bookId)
    this.backgroundColor = this.defaultReaderBackgroundColor()
    this.reflowSettingsBookId = this.bookId
    await this.loadReflowSettings(this.bookId)

    const queryPage = this.$route.query.page ? Number(this.$route.query.page) : undefined
    this.setup(this.bookId, Number.isFinite(queryPage) ? queryPage : undefined)
  },
  destroyed() {
    window.removeEventListener('resize', this.clampPdfTocEditorHeightToViewport)
    window.removeEventListener('pointermove', this.resizePdfTocEditor)
    window.removeEventListener('pointerup', this.stopPdfTocEditorResize)
    document.documentElement.classList.remove('html-reader')
    document.body.classList.remove('html-reader')
    window.removeEventListener('resize', this.updateViewportMetrics)
    window.visualViewport?.removeEventListener('resize', this.updateViewportMetrics)
    this.clearReflowPrefetch()
    this.clearReaderCropImagePreparationTimer()
    this.revokeReaderCropImageUrl()
    this.revokeReaderDeskewedPageUrls()
    ;(this.updateRoute as any)?.cancel?.()
    ;(this.markProgress as any)?.flush?.()

    this.$vuetify.rtl = (this.$t('common.locale_rtl') === 'true')
    window.removeEventListener('keydown', this.keyPressed)
    if (screenfull.isEnabled) {
      screenfull.off('change', this.fullscreenChanged)
      screenfull.exit()
    }
  },
  props: {
    bookId: {
      type: String,
      required: true,
    },
  },
  async beforeRouteUpdate(to, from, next) {
    if (to.params.bookId !== from.params.bookId) {
      // route update means either:
      // - going to previous/next book, in this case the query.page is not set, so it will default to first page
      // - pressing the back button of the browser and navigating to the previous book, in this case the query.page is set, so we honor it
      this.$debug('[beforeRouteUpdate]', 'to.query:', to.query)
      this.readerImageSettingsBookId = to.params.bookId
      this.loadReaderImageSettings(to.params.bookId)
      this.backgroundColor = this.defaultReaderBackgroundColor()
      this.reflowSettingsBookId = to.params.bookId
      await this.loadReflowSettings(to.params.bookId)
      this.setup(to.params.bookId, Number(to.query.page))
    }
    next()
  },
  watch: {
    settings: {
      deep: true,
      handler() {
        this.saveReaderImageSettings()
      },
    },
    page: {
      handler(val, old) {
        if (old !== undefined && val !== old && this.reflowAnnotationsVisible) {
          this.reflowAnnotationsRestorePage = old
          this.setReflowAnnotationsVisible(false)
        } else if (old !== undefined && val !== old && this.reflowAnnotationsRestorePage === val) {
          this.reflowAnnotationsRestorePage = undefined
          this.setReflowAnnotationsVisible(true)
        }
        if (val) {
          if (!this.reflowMode) this.reflowRootPage = val
          this.markProgress(val)
          this.goToPage = val
          this.updateRoute()
          if (this.reflowMode) {
            this.clearReflowPrefetch()
            this.scheduleNextReflowPrefetch(true)
          } else {
            this.clearReflowPrefetch()
          }
        }
      },
      immediate: true,
    },
    reflowCacheKey() {
      this.clearReflowPrefetch()
      if (this.reflowMode && !this.reflowCropMode) {
        this.reflowRootPage = this.page
        this.scheduleNextReflowPrefetch()
      }
    },
    reflowSettings: {
      handler() {
        if (!this.loadingReflowSettings) this.saveReflowSettings()
      },
      deep: true,
    },
    'reflowSettings.optimizeBackground'(value) {
      if (this.reflowSettings.removeBackground !== value) {
        this.reflowSettings.removeBackground = value
      }
      if (this.reflowSettings.k2Settings && this.reflowSettings.k2Settings.optimizeBackground !== value) {
        this.reflowSettings.k2Settings.optimizeBackground = value
        this.reflowSettings.k2Settings.removeBackground = value
      }
    },
    'reflowSettings.removeBackground'(value) {
      if (this.reflowSettings.optimizeBackground !== value) {
        this.reflowSettings.optimizeBackground = value
      }
      if (this.reflowSettings.k2Settings && this.reflowSettings.k2Settings.removeBackground !== value) {
        this.reflowSettings.k2Settings.optimizeBackground = value
        this.reflowSettings.k2Settings.removeBackground = value
      }
    },
    showSettings(visible: boolean) {
      if (visible) {
        this.clearReflowPrefetch()
      } else if (this.reflowMode && !this.reflowCropMode) {
        this.scheduleNextReflowPrefetch()
      }
    },
  },
  computed: {
    continuousReader(): boolean {
      return this.readingDirection === ReadingDirection.WEBTOON
    },
    progress(): number {
      return this.page / this.pagesCount * 100
    },
    pagesCount(): number {
      return this.pages.length
    },
    pdfTocDraftRows() {
      return flattenPdfTocDraft(this.pdfTocDraft, this.pdfTocActivePath)
    },
    isSelectedPdfTocFirst(): boolean {
      return !this.pdfTocSelectedPath || this.pdfTocSelectedPath[this.pdfTocSelectedPath.length - 1] === 0
    },
    pdfTocEditorRowHeight(): number {
      return PDF_TOC_EDITOR_ROW_HEIGHT
    },
    pdfTocVirtualWindow() {
      return getPdfTocVirtualWindow(
        this.pdfTocDraftRows.length,
        this.pdfTocEditorScrollTop,
        this.pdfTocEditorHeight,
        this.pdfTocEditorRowHeight,
      )
    },
    pdfTocVirtualRows(): typeof this.pdfTocDraftRows {
      return this.pdfTocDraftRows.slice(this.pdfTocVirtualWindow.start, this.pdfTocVirtualWindow.end)
    },
    pdfTocEditorScrollStyle(): Record<string, string> {
      return {maxHeight: `${this.pdfTocEditorHeight}px`}
    },
    bookTitle(): string {
      const title = this.book?.metadata?.title || this.book?.name || ''
      const seriesTitle = this.series?.metadata?.title || ''
      return getBookTitleCompact(title, seriesTitle, this.book?.oneshot ? undefined : this.book?.metadata?.number)
    },
    readingDirectionText(): string {
      return this.$t(`enums.reading_direction.${this.readingDirection}`).toString()
    },
    shortcutsHelp(): object {
      let nav = []
      switch (this.readingDirection) {
        case ReadingDirection.LEFT_TO_RIGHT:
          nav.push(...shortcutsLTR, ...shortcutsAll)
          break
        case ReadingDirection.RIGHT_TO_LEFT:
          nav.push(...shortcutsRTL, ...shortcutsAll)
          break
        case ReadingDirection.VERTICAL:
          nav.push(...shortcutsVertical, ...shortcutsAll)
          break
        default:
          nav.push(...shortcutsAll)
      }
      let settings = [...shortcutsSettings]
      if (this.continuousReader) {
        settings.push(...shortcutsSettingsContinuous)
      } else {
        settings.push(...shortcutsSettingsPaged)
      }
      return {
        [this.$t('bookreader.shortcuts.reader_navigation').toString()]: nav,
        [this.$t('bookreader.shortcuts.settings').toString()]: settings,
        [this.$t('bookreader.shortcuts.menus').toString()]: shortcutsMenus,
      }
    },
    contextReadList(): boolean {
      return this.context.origin === ContextOrigin.READLIST
    },
    currentPage(): PageDtoWithUrl {
      return this.pages[this.page - 1]
    },
    reflowRootPageDto(): PageDtoWithUrl {
      return this.pages[this.reflowRootPage - 1] || this.currentPage
    },
    prefetchReflowPages(): PageDtoWithUrl[] {
      if (!this.reflowMode) return []
      return this.reflowPrefetchPages
        .map(pageNumber => this.pages[pageNumber - 1])
        .filter((page): page is PageDtoWithUrl => !!page)
    },
    reflowContinuationPages(): Array<{
      pageNumber: number,
      pageUrl: string,
      items: any[],
      pageTextureUrl?: string,
      pageTextureBlob?: Blob,
      workWidth?: number,
      workHeight?: number,
    }> {
      const continuation = [] as Array<{
        pageNumber: number,
        pageUrl: string,
        items: any[],
        pageTextureUrl?: string,
        pageTextureBlob?: Blob,
        workWidth?: number,
        workHeight?: number,
      }>
      for (let offset = 1; offset <= REFLOW_CONTINUATION_COUNT; offset++) {
        const pageNumber = this.reflowRootPage + offset
        const page = this.pages[pageNumber - 1]
        const entry = this.cachedReflowEntry(page)
        const items = this.cachedReflowItems(page)
        if (!page || !items) break
        continuation.push({
          pageNumber,
          pageUrl: page.url,
          items,
          pageTextureBlob: entry?.pageTextureBlob,
          workWidth: entry?.workWidth,
          workHeight: entry?.workHeight,
        })
      }
      return continuation
    },
    isPdf(): boolean {
      return this.book.media?.mediaProfile === 'PDF'
    },
    isMarkdown(): boolean {
      return this.book.media?.markdownDocument === true
    },
    nightModeClass(): Record<string, boolean> {
      return {'markdown-reader-night': this.nightDisplay}
    },
    markdownHtml(): string {
      return renderMarkdownDocument(this.markdownSource)
    },
    pdfTocFlattened(): TocEntry[] {
      return flattenToc(this.pdfToc, 1)
    },
    nightDisplay(): boolean {
      return this.backgroundColor === 'black'
    },
    activeReflowMode(): boolean {
      return this.isPdf && !this.continuousReader && (this.reflowMode || this.reflowSetupMode || this.k2ReflowMode)
    },
    reflowEnabled(): boolean {
      return this.reflowMode || this.reflowSetupMode
    },
    readerCropPageParity(): 'odd' | 'even' {
      return this.currentPage?.number % 2 === 0 ? 'even' : 'odd'
    },
    readerCropPageParityLabel(): string {
      return this.readerCropPageParity === 'even' ? '偶数页' : '奇数页'
    },
    readerCropImageSrc(): string {
      const pageNumber = this.currentPage?.number
      const preparedPageUrl = pageNumber ? this.readerDeskewedPageUrls[pageNumber] : ''
      return this.readerCropImageUrl || preparedPageUrl || (this.currentPage?.url ? canonicalPageImageUrl(this.currentPage.url) : '')
    },
    readerCropRegionCount(): number {
      const count = Number(this.readerCropRegionsByParity?.regionCount)
      return Number.isFinite(count) ? Math.max(1, Math.min(MAX_REFLOW_CROP_REGIONS, Math.round(count))) : 2
    },
    readerCropRegionIndexes(): number[] {
      return Array.from({length: this.readerCropRegionCount}, (_, index) => index)
    },
    readerCropZoomPercent(): number {
      return Math.round(this.readerCropZoom * 100)
    },
    readerCropStageStyle(): object {
      return {width: `${this.readerCropZoomPercent}%`}
    },
    readerCropRects(): Array<{key: string, active: boolean, style: object}> {
      const parity = this.readerCropPageParity
      return this.readerCropRegionIndexes.map(index => {
        const region = index === this.readerActiveCropRegion
          ? this.readerCropDraft || this.effectiveReaderCropRegion(parity, index)
          : this.effectiveReaderCropRegion(parity, index)
        if (!region) return undefined
        return {key: `${parity}-${index}`, active: index === this.readerActiveCropRegion, style: this.readerCropRectStyle(region)}
      }).filter((rect): rect is {key: string, active: boolean, style: object} => !!rect)
    },
    readerCropActiveRect(): object | undefined {
      const region = this.readerCropDraft || this.effectiveReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion)
      return region ? this.readerCropRectStyle(region) : undefined
    },
    readerCropCanComplete(): boolean {
      return !!(this.readerCropDraft || this.effectiveReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion))
    },
    readerCropResizeEdges(): string[] {
      return ['top', 'right', 'bottom', 'left']
    },
    normalReaderImageFilter(): string {
      return this.nightDisplay ? 'invert(1) hue-rotate(180deg) brightness(0.92)' : 'none'
    },
    reflowTargetWidth(): number {
      const isLandscape = this.landscapeDisplay && !this.continuousReader
      const vv = typeof window !== 'undefined' ? window.visualViewport : undefined
      const vvScale = vv?.scale && vv.scale > 1.01 ? vv.scale : 1
      if (isLandscape) {
        const clientHeight = this.viewportHeight
          || (vv?.height ? vv.height * vvScale : 0)
          || (typeof window !== 'undefined' ? window.innerHeight : 0)
          || (typeof document !== 'undefined' && document.documentElement?.clientHeight)
          || this.$vuetify?.breakpoint?.height
          || 0
        return Math.floor(clientHeight)
      }
      const clientWidth = this.viewportWidth
        || (vv?.width ? vv.width * vvScale : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientWidth)
        || (typeof window !== 'undefined' ? window.innerWidth : 0)
        || this.$vuetify?.breakpoint?.width
        || 0
      return Math.floor(clientWidth)
    },
    reflowOptions(): object {
      return this.reflowSettings
    },
    reflowControlsTopOffset(): number {
      return this.showToolbars && !this.reflowCropMode && !this.readerCropMode ? 48 : 0
    },
    reflowControlsBottomOffset(): number {
      return this.showToolbars && !this.reflowCropMode && !this.readerCropMode ? 48 : 0
    },
    reflowTouchHandlers(): object {
      if (this.reflowAnnotationsVisible && this.reflowAnnotationEditMode) return {}
      return {
        left: this.reflowSwipeLeft,
        right: this.reflowSwipeRight,
        up: this.reflowSwipeUp,
        down: this.reflowSwipeDown,
      }
    },
    readerSwipeEnabled(): boolean {
      if (this.magnifierActive) return false
      if (!this.continuousReader && !this.activeReflowMode && this.scale === ScaleType.ORIGINAL) return false
      return this.swipe || this.$vuetify.breakpoint.smAndDown
    },
    pagedSwipeEnabled(): boolean {
      if (this.landscapeDisplay || this.normalizedReaderRotation(this.readerRotation) !== 0) {
        return false
      }
      return this.readerSwipeEnabled
    },
    reflowCacheKey(): string {
      return JSON.stringify({
        renderVersion: 25,
        bookId: this.bookId,
        processingMode: this.reflowSettings.processingMode,
        rotation: this.readerRotation,
        autoCropBorder: this.reflowSettings.autoCropBorder,
        textScale: this.reflowSettings.textScale,
        columnCount: this.reflowSettings.columnCount,
        skewCorrection: this.reflowSettings.skewCorrection,
        autoSkewCorrection: this.reflowSettings.autoSkewCorrection,
        deskewUseCropRegion: this.reflowSettings.deskewUseCropRegion === true,
        deskewAnalysisRoisByParity: this.reflowSettings.deskewAnalysisRoisByParity,
        threshold: this.reflowSettings.threshold,
        columnGap: this.reflowSettings.columnGap,
        wordGap: this.reflowSettings.wordGap,
        strokeStrength: this.reflowSettings.strokeStrength,
        contrastEnhancement: this.reflowSettings.contrastEnhancement,
        matchBackground: this.reflowSettings.matchBackground,
        matchBackgroundMode: this.reflowSettings.matchBackgroundMode,
        optimizeBackground: this.reflowSettings.optimizeBackground || this.reflowSettings.removeBackground,
        removeBackground: this.reflowSettings.optimizeBackground || this.reflowSettings.removeBackground,
        removeWatermark: this.reflowSettings.removeWatermark,
        imageQuality: this.reflowSettings.imageQuality,
        algorithmMode: this.reflowSettings.algorithmMode,
        verticalText: this.reflowSettings.verticalText,
        verticalDirection: this.reflowSettings.verticalDirection,
        formulaProtection: this.reflowSettings.formulaProtection === true,
        marginTop: this.reflowSettings.marginTop,
        marginRight: this.reflowSettings.marginRight,
        marginBottom: this.reflowSettings.marginBottom,
        marginLeft: this.reflowSettings.marginLeft,
        cropRoisByParity: this.reflowSettings.cropRoisByParity,
        manualImageRoisByPage: this.reflowSettings.manualImageRoisByPage,
        darkDisplay: this.nightDisplay,
        deskewDetectionVersion: 10,
        imageExclusionVersion: 3,
        detectionScaleVersion: 1,
        darkWordRenderVersion: 3,
      })
    },

    animations: {
      get: function (): boolean {
        return this.settings.animations
      },
      set: function (animations: boolean): void {
        this.settings.animations = animations
        this.$store.commit('setWebreaderAnimations', animations)
      },
    },
    scale: {
      get: function (): ScaleType {
        return this.settings.scale
      },
      set: function (scale: ScaleType): void {
        if (Object.values(ScaleType).includes(scale)) {
          this.settings.scale = scale
          this.$store.commit('setWebreaderPagedScale', scale)
        }
      },
    },
    continuousScale: {
      get: function (): ContinuousScaleType {
        return this.settings.continuousScale
      },
      set: function (scale: ContinuousScaleType): void {
        if (Object.values(ContinuousScaleType).includes(scale)) {
          this.settings.continuousScale = scale
          this.$store.commit('setWebreaderContinuousScale', scale)
        }
      },
    },
    sidePadding: {
      get: function (): number {
        return this.settings.sidePadding
      },
      set: function (padding: number): void {
        if (PaddingPercentage.includes(padding)) {
          this.settings.sidePadding = padding
          this.$store.commit('setWebreaderContinuousPadding', padding)
        }
      },
    },
    pageMargin: {
      get: function (): number {
        return this.settings.pageMargin
      },
      set: function (margin: number): void {
        if (MarginValues.includes(margin)) {
          this.settings.pageMargin = margin
          this.$store.commit('setWebreaderContinuousMargin', margin)
        }
      },
    },
    backgroundColor: {
      get: function (): string {
        return this.settings.backgroundColor
      },
      set: function (color: string): void {
        if (this.backgroundColors.map(x => x.value).includes(color)) {
          this.settings.backgroundColor = color
          this.$store.commit('setWebreaderBackground', color)
        }
      },
    },
    readerStrokeStrength: {
      get: function (): number {
        return this.settings.strokeStrength
      },
      set: function (strokeStrength: number): void {
        const normalized = Math.round(Math.max(0, Math.min(3, Number(strokeStrength) || 0)) * 10) / 10
        this.settings.strokeStrength = normalized
        this.saveReaderImageSettings()
      },
    },
    readerContrastEnhancement: {
      get: function (): boolean {
        return this.settings.contrastEnhancement === true
      },
      set: function (contrastEnhancement: boolean): void {
        const changed = this.settings.contrastEnhancement !== (contrastEnhancement === true)
        this.settings.contrastEnhancement = contrastEnhancement === true
        this.saveReaderImageSettings()
        if (changed) this.revokeReaderDeskewedPageUrls()
      },
    },
    readerBleachText: {
      get: function (): boolean {
        return this.settings.bleachText === true
      },
      set: function (bleachText: boolean): void {
        this.settings.bleachText = bleachText === true
        this.saveReaderImageSettings()
      },
    },
    readerContrastLevel: {
      get: function (): number {
        const level = Number(this.settings.contrastLevel)
        return Number.isFinite(level) ? Math.max(50, Math.min(200, level)) : 100
      },
      set: function (contrastLevel: number): void {
        const normalized = Math.round(Math.max(50, Math.min(200, Number(contrastLevel) || 100)))
        this.settings.contrastLevel = normalized
        this.saveReaderImageSettings()
      },
    },
    readerRotation: {
      get: function (): number {
        return this.normalizedReaderRotation(this.settings.rotation)
      },
      set: function (rotation: number): void {
        const normalized = this.normalizedReaderRotation(rotation)
        const changed = this.normalizedReaderRotation(this.settings.rotation) !== normalized
        this.settings.rotation = normalized
        this.saveReaderImageSettings()
        if (changed) this.readerRotationChanged()
      },
    },
    readerRotationLabel(): string {
      const rotation = this.readerRotation
      return rotation > 0 ? `+${rotation}°` : `${rotation}°`
    },
    readerSkewCorrection: {
      get: function (): number {
        return this.settings.skewCorrection
      },
      set: function (skewCorrection: number): void {
        const normalized = this.normalizedReaderSkewCorrection(skewCorrection)
        const changed = this.settings.skewCorrection !== normalized
        this.settings.skewCorrection = normalized
        this.saveReaderImageSettings()
        if (changed) this.revokeReaderDeskewedPageUrls()
      },
    },
    readerSkewCorrectionLabel(): string {
      const prefix = this.readerSkewCorrection > 0 ? '+' : ''
      return `${prefix}${this.readerSkewCorrection.toFixed(1)}°`
    },
    readerCropRegionsByParity: {
      get: function (): any {
        return this.normalizedReaderCropRegionsByParity(this.settings.cropRegionsByParity)
      },
      set: function (cropRegionsByParity: any): void {
        const normalized = this.normalizedReaderCropRegionsByParity(cropRegionsByParity)
        this.$set(this.settings, 'cropRegionsByParity', normalized)
        this.saveReaderImageSettings()
      },
    },
    readerCropEnabled: {
      get: function (): boolean {
        return this.readerCropRegionsByParity.enabled
      },
      set: function (enabled: boolean): void {
        const current = this.readerCropRegionsByParity
        this.readerCropRegionsByParity = {...current, enabled}
        const hasSavedRegion = !!this.effectiveReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion)
        if (enabled && !hasSavedRegion) this.$nextTick(() => this.startReaderCropMode())
      },
    },
    readingDirection: {
      get: function (): ReadingDirection {
        return this.settings.readingDirection
      },
      set: function (readingDirection: ReadingDirection): void {
        if (Object.values(ReadingDirection).includes(readingDirection)) {
          this.settings.readingDirection = readingDirection
          this.$store.commit('setWebreaderReadingDirection', readingDirection)
        }
      },
    },
    pageLayout: {
      get: function (): PagedReaderLayout {
        return this.settings.pageLayout
      },
      set: function (pageLayout: PagedReaderLayout): void {
        if (Object.values(PagedReaderLayout).includes(pageLayout)) {
          this.settings.pageLayout = pageLayout
          this.$store.commit('setWebreaderPagedPageLayout', pageLayout)
        }
      },
    },
    pagedLeftNavigationAction: {
      get: function (): PagedNavigationAction {
        return Object.values(PagedNavigationAction).includes(this.settings.leftNavigationAction)
          ? this.settings.leftNavigationAction
          : PagedNavigationAction.PREVIOUS
      },
      set: function (leftNavigationAction: PagedNavigationAction): void {
        const normalized = Object.values(PagedNavigationAction).includes(leftNavigationAction)
          ? leftNavigationAction
          : PagedNavigationAction.PREVIOUS
        this.settings.leftNavigationAction = normalized
        this.$store.commit('setWebreaderPagedLeftNavigationAction', normalized)
      },
    },
    swipe: {
      get: function (): boolean {
        return this.settings.swipe
      },
      set: function (swipe: boolean): void {
        this.settings.swipe = swipe
        this.$store.commit('setWebreaderSwipe', swipe)
      },
    },
    alwaysFullscreen: {
      get: function (): boolean {
        return this.settings.alwaysFullscreen
      },
      set: function (alwaysFullscreen: boolean): void {
        this.settings.alwaysFullscreen = alwaysFullscreen
        this.$store.commit('setWebreaderAlwaysFullscreen', alwaysFullscreen)
        if (alwaysFullscreen) this.enterFullscreen()
        else screenfull.isEnabled && screenfull.exit()
      },
    },
  },
  methods: {
    defaultReaderBackgroundColor(date: Date = new Date()): 'black' | 'white' {
      return defaultReaderBackgroundColor(date)
    },
    emptyReaderCropRegionsByParity(enabled: boolean = false): any {
      return defaultCropRegionsByParity(enabled)
    },
    normalizedReaderRotation(value: any): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 0
      const rounded = Math.round(numberValue / 90) * 90
      const normalized = ((rounded % 360) + 360) % 360
      if (normalized === 90) return 90
      if (normalized === 180) return 180
      if (normalized === 270) return -90
      return 0
    },
    setReaderRotation(rotation: number) {
      this.readerRotation = rotation
    },
    readerRotationChanged() {
      this.revokeReaderDeskewedPageUrls()
      this.revokeReaderCropImageUrl()
      this.reflowCache = {}
      this.clearReflowPrefetch()
      if (this.readerCropMode) this.$nextTick(this.prepareReaderCropImage)
    },
    readerImageSettingsStorageKey(bookId: string = this.readerImageSettingsBookId || this.bookId): string {
      return `${READER_IMAGE_SETTINGS_STORAGE_PREFIX}${bookId}`
    },
    loadReaderImageSettings(bookId: string = this.bookId) {
      if (!bookId) return
      this.loadingReaderImageSettings = true
      try {
        const defaults = defaultReaderImageSettings()
        let loaded = {} as Record<string, any>
        const serverSettingsStore = this.readServerReaderImageSettings()
        const fileHash = String(this.book?.fileHash || '').trim()
        const serverSettings = serverSettingsStore.byBookId[bookId]
          || (fileHash ? serverSettingsStore.byFileHash[fileHash] : undefined)
        const localRaw = window.localStorage.getItem(this.readerImageSettingsStorageKey(bookId))
        const raw = serverSettings ? JSON.stringify(serverSettings) : localRaw
        if (raw) loaded = JSON.parse(raw)
        const normalized = this.normalizedReaderImageSettings({...defaults, ...loaded})
        normalized.backgroundColor = this.defaultReaderBackgroundColor()
        this.applyReaderImageSettings(normalized)
        if (!serverSettings && localRaw) this.saveReaderImageSettingsServerDebounced?.(bookId, normalized)
      } catch (e) {
        this.applyReaderImageSettings(defaultReaderImageSettings())
        this.$debug('Unable to load reader image settings', e)
      } finally {
        this.$nextTick(() => this.loadingReaderImageSettings = false)
      }
    },
    applyReaderImageSettings(settings: Record<string, any>) {
      const normalized = this.normalizedReaderImageSettings(settings)
      const previousRotation = this.normalizedReaderRotation(this.settings.rotation)
      const previousSkew = this.settings.skewCorrection
      const previousContrastEnhancement = this.settings.contrastEnhancement
      this.settings.strokeStrength = normalized.strokeStrength
      this.settings.readingDirection = normalized.readingDirection
      this.settings.pageLayout = normalized.pageLayout
      this.settings.leftNavigationAction = normalized.leftNavigationAction
      this.settings.swipe = normalized.swipe
      this.settings.animations = normalized.animations
      this.settings.scale = normalized.scale
      this.settings.continuousScale = normalized.continuousScale
      this.settings.sidePadding = normalized.sidePadding
      this.settings.pageMargin = normalized.pageMargin
      this.settings.backgroundColor = normalized.backgroundColor
      this.settings.alwaysFullscreen = normalized.alwaysFullscreen
      this.settings.rotation = normalized.rotation
      this.settings.skewCorrection = normalized.skewCorrection
      this.settings.contrastEnhancement = normalized.contrastEnhancement
      this.settings.bleachText = normalized.bleachText
      this.settings.contrastLevel = normalized.contrastLevel
      this.$set(this.settings, 'cropRegionsByParity', normalized.cropRegionsByParity)
      if (previousRotation !== normalized.rotation || previousSkew !== normalized.skewCorrection || previousContrastEnhancement !== normalized.contrastEnhancement) this.revokeReaderDeskewedPageUrls()
      this.readerCropMode = false
      this.readerCropDraft = undefined
      this.readerCropDrawing = false
      this.readerActiveCropRegion = 0
      this.readerViewKey += 1
    },
    normalizedReaderImageSettings(settings: Record<string, any> = {}): Record<string, any> {
      settings = settings || {}
      return {
        readingDirection: Object.values(ReadingDirection).includes(settings.readingDirection) ? settings.readingDirection : ReadingDirection.LEFT_TO_RIGHT,
        pageLayout: Object.values(PagedReaderLayout).includes(settings.pageLayout) ? settings.pageLayout : PagedReaderLayout.SINGLE_PAGE,
        leftNavigationAction: Object.values(PagedNavigationAction).includes(settings.leftNavigationAction) ? settings.leftNavigationAction : PagedNavigationAction.PREVIOUS,
        swipe: settings.swipe !== false,
        animations: settings.animations !== false,
        scale: Object.values(ScaleType).includes(settings.scale) ? settings.scale : ScaleType.SCREEN,
        continuousScale: Object.values(ContinuousScaleType).includes(settings.continuousScale) ? settings.continuousScale : ContinuousScaleType.WIDTH,
        sidePadding: Number(settings.sidePadding) || 0,
        pageMargin: Number(settings.pageMargin) || 0,
        backgroundColor: settings.backgroundColor || 'black',
        alwaysFullscreen: settings.alwaysFullscreen === true,
        strokeStrength: Math.round(Math.max(0, Math.min(3, Number(settings.strokeStrength) || 0)) * 10) / 10,
        rotation: this.normalizedReaderRotation(settings.rotation),
        skewCorrection: this.normalizedReaderSkewCorrection(settings.skewCorrection),
        contrastEnhancement: settings.contrastEnhancement === true,
        bleachText: settings.bleachText === true,
        contrastLevel: Math.round(Math.max(50, Math.min(200, Number(settings.contrastLevel) || 100))),
        cropRegionsByParity: this.normalizedReaderCropRegionsByParity(settings.cropRegionsByParity),
      }
    },
    saveReaderImageSettings() {
      if (!this.bookId || this.loadingReaderImageSettings) return
      const settings = this.normalizedReaderImageSettings(this.settings)
      try {
        window.localStorage.setItem(this.readerImageSettingsStorageKey(), JSON.stringify(settings))
      } catch (e) {
        this.$debug('Unable to save reader image settings', e)
      }
      this.saveReaderImageSettingsServerDebounced?.(this.bookId, settings)
    },
    async saveReaderImageSettingsServer(bookId: string = this.readerImageSettingsBookId || this.bookId, settings: Record<string, any> = this.normalizedReaderImageSettings(this.settings)) {
      if (!bookId) return
      try {
        const all = this.readServerReaderImageSettings()
        all.byBookId[bookId] = this.normalizedReaderImageSettings(settings)
        const fileHash = String(this.book?.fileHash || '').trim()
        if (fileHash) all.byFileHash[fileHash] = all.byBookId[bookId]
        const newSettings = {} as Record<string, ClientSettingUserUpdateDto>
        newSettings[CLIENT_SETTING.WEBUI_READER_IMAGE_SETTINGS] = {
          value: JSON.stringify(all),
        }
        await this.$komgaSettings.updateClientSettingUser(newSettings)
        await this.$store.dispatch('getClientSettingsUser')
      } catch (e) {
        this.$debug('Unable to save reader image settings on server', e)
      }
    },
    readServerReaderImageSettings(): BookFileSettingsStore<Record<string, any>> {
      try {
        const value = this.$store.state.komgaSettings.clientSettingsUser[CLIENT_SETTING.WEBUI_READER_IMAGE_SETTINGS]?.value
        return normalizeBookFileSettingsStore(value ? JSON.parse(value) : {})
      } catch (e) {
        return {byBookId: {}, byFileHash: {}}
      }
    },
    adjustReaderSkewCorrection(delta: number) {
      this.readerSkewCorrection = this.normalizedReaderSkewCorrection(this.readerSkewCorrection + delta)
    },
    adjustReaderCropSkewCorrection(delta: number) {
      this.adjustReaderSkewCorrection(delta)
      this.prepareReaderCropImage()
    },
    setReaderCropSkewCorrection(event: Event) {
      const target = event.target as HTMLInputElement
      this.readerSkewCorrection = this.normalizedReaderSkewCorrection(Number(target.value))
      this.scheduleReaderCropImagePreparation()
    },
    normalizedReaderSkewCorrection(value: any): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 0
      return Math.round(this.clampReflowNumber(numberValue, -10, 10, 0) * 2) / 2
    },
    normalizedReaderCropRegionsByParity(value: any): any {
      const regionCount = this.normalizedReaderCropRegionCount(value?.regionCount)
      if (this.normalizedReaderCropRegionValue(value) && !value?.regions && value?.odd === undefined && value?.even === undefined) {
        const migrated = this.normalizedReaderCropRegionValue(value)
        const enabled = value?.enabled === true && !!migrated
        return {
          enabled,
          regionCount,
          odd: enabled ? migrated : null,
          even: enabled ? migrated : null,
          regions: {
            odd: Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) => index === 0 && enabled ? migrated : null),
            even: Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) => index === 0 && enabled ? migrated : null),
          },
          explicit: {
            odd: enabled,
            even: enabled,
          },
          explicitRegions: {
            odd: Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) => index === 0 && enabled),
            even: Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) => index === 0 && enabled),
          },
        }
      }

      const odd = this.normalizedReaderCropRegionArray(value, 'odd')
      const even = this.normalizedReaderCropRegionArray(value, 'even')
      const oddExplicit = this.normalizedReaderCropExplicitArray(value, 'odd', odd)
      const evenExplicit = this.normalizedReaderCropExplicitArray(value, 'even', even)
      return {
        enabled: value?.enabled === true,
        regionCount,
        odd: oddExplicit[0] ? odd[0] : null,
        even: evenExplicit[0] ? even[0] : null,
        regions: {
          odd: odd.map((region, index) => oddExplicit[index] ? region : null),
          even: even.map((region, index) => evenExplicit[index] ? region : null),
        },
        explicit: {
          odd: oddExplicit[0],
          even: evenExplicit[0],
        },
        explicitRegions: {
          odd: oddExplicit,
          even: evenExplicit,
        },
      }
    },
    normalizedReaderCropRegionCount(value: any): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 2
      return Math.max(1, Math.min(MAX_REFLOW_CROP_REGIONS, Math.round(numberValue)))
    },
    normalizedReaderCropRegionIndex(value: any, regionCount: number = this.readerCropRegionCount): number {
      return Math.max(0, Math.min(Math.max(0, regionCount - 1), Math.round(Number(value) || 0)))
    },
    normalizedReaderCropRegionArray(value: any, parity: 'odd' | 'even'): Array<any | null> {
      const regions = value?.regions?.[parity] || []
      return Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) =>
        this.normalizedReaderCropRegionValue(regions[index]) || (index === 0 ? this.normalizedReaderCropRegionValue(value?.[parity]) : null),
      )
    },
    normalizedReaderCropExplicitArray(value: any, parity: 'odd' | 'even', regions: Array<any | null>): boolean[] {
      const explicitRegions = value?.explicitRegions?.[parity] || []
      return Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) => {
        if (!regions[index]) return false
        return index === 0 ? (explicitRegions[0] ?? value?.explicit?.[parity]) !== false : explicitRegions[index] !== false
      })
    },
    normalizedReaderCropRegionValue(region: any): any | null {
      if (!region) return null
      const x = this.clampReaderCropNumber(region?.x, 0)
      const y = this.clampReaderCropNumber(region?.y, 0)
      const w = this.clampReaderCropNumber(region?.w, 100)
      const h = this.clampReaderCropNumber(region?.h, 100)
      return {
        x: Math.min(95, x),
        y: Math.min(95, y),
        w: Math.max(5, Math.min(100 - Math.min(95, x), w)),
        h: Math.max(5, Math.min(100 - Math.min(95, y), h)),
      }
    },
    clampReaderCropNumber(value: any, fallback: number): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return fallback
      return Math.round(Math.max(0, Math.min(100, numberValue)) * 10) / 10
    },
    effectiveReaderCropRegion(parity: 'odd' | 'even', regionIndex: number): any | undefined {
      const regions = this.readerCropRegionsByParity
      if (!regions.enabled) return undefined
      const index = this.normalizedReaderCropRegionIndex(regionIndex)
      const current = regions.regions?.[parity]?.[index] || (index === 0 ? regions[parity] : undefined)
      if (current) return current
      const fallbackParity = parity === 'odd' ? 'even' : 'odd'
      return regions.regions?.[fallbackParity]?.[index] || (index === 0 ? regions[fallbackParity] : undefined) || undefined
    },
    setReaderActiveCropRegion(region: number) {
      this.readerActiveCropRegion = this.normalizedReaderCropRegionIndex(region)
      this.readerCropDraft = undefined
      this.readerCropPreviousDraft = undefined
      this.readerCropDrawing = false
      this.clearReaderCropAdjustment()
    },
    setReaderCropRegionCount(value: number) {
      const regionCount = this.normalizedReaderCropRegionCount(value)
      const current = this.readerCropRegionsByParity
      this.readerCropRegionsByParity = {...current, regionCount}
      if (this.readerActiveCropRegion >= regionCount) this.setReaderActiveCropRegion(regionCount - 1)
    },
    async startReaderCropMode() {
      if (!this.currentPage?.url) return
      this.showSettings = false
      this.showToolbars = false
      await this.prepareReaderCropImage()
      this.readerCropMode = true
      this.readerCropDrawing = false
      this.readerCropZoom = 1
      this.readerCropPanMode = false
      this.clearReaderCropAdjustment()
      const current = this.effectiveReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion)
      this.readerCropDraft = current ? {...current} : undefined
    },
    cancelReaderCropMode() {
      this.readerCropMode = false
      this.readerCropDrawing = false
      this.clearReaderCropPointerState()
      this.readerCropDraft = undefined
      this.readerCropPreviousDraft = undefined
      this.readerCropPanMode = false
      this.clearReaderCropAdjustment()
      if (!this.promoteReaderCropImageUrl()) this.revokeReaderCropImageUrl()
    },
    completeReaderCropMode() {
      const pageNumber = this.currentPage?.number
      this.flushReaderCropPointerFrame()
      this.readerCropPointerRect = undefined
      const region = this.readerCropDraft || this.effectiveReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion)
      if (region) this.setReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion, region)
      this.readerCropMode = false
      this.readerCropDrawing = false
      this.readerCropDraft = undefined
      this.readerCropPreviousDraft = undefined
      this.readerCropPanMode = false
      this.clearReaderCropAdjustment()
      if (!this.promoteReaderCropImageUrl()) this.revokeReaderCropImageUrl()
      this.resetReaderCropNavigation(pageNumber)
      this.refreshReaderView()
    },
    clearReaderCropRegion() {
      this.setReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion, null)
      this.readerCropMode = false
      this.readerCropDrawing = false
      this.clearReaderCropPointerState()
      this.readerCropDraft = undefined
      this.readerCropPreviousDraft = undefined
      this.readerCropPanMode = false
      this.clearReaderCropAdjustment()
      if (!this.promoteReaderCropImageUrl()) this.revokeReaderCropImageUrl()
    },
    startReaderCrop(event: PointerEvent) {
      if (this.readerCropPanMode || (event.pointerType === 'mouse' && event.button !== 0)) return
      this.readerCropPointerRect = this.readerCropImageRect()
      const point = this.readerCropPoint(event)
      const target = event.currentTarget as HTMLElement
      target.setPointerCapture(event.pointerId)
      this.readerCropDrawing = true
      this.readerCropStart = point
      this.readerCropPreviousDraft = this.readerCropDraft || this.effectiveReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion)
      this.readerCropDraft = {x: point.x, y: point.y, w: 1, h: 1}
      event.preventDefault()
    },
    moveReaderCrop(event: PointerEvent) {
      if (this.readerCropAdjustMode && this.readerCropAdjustPointerActive) {
        this.readerCropPendingPoint = this.readerCropPoint(event)
        this.readerCropPendingMode = 'adjust'
        this.scheduleReaderCropPointerFrame()
        event.preventDefault()
        return
      }
      if (!this.readerCropDrawing) return
      this.readerCropPendingPoint = this.readerCropPoint(event)
      this.readerCropPendingMode = 'draw'
      this.scheduleReaderCropPointerFrame()
      event.preventDefault()
    },
    finishReaderCrop(event: PointerEvent) {
      this.flushReaderCropPointerFrame()
      if (this.readerCropAdjustMode && this.readerCropAdjustPointerActive) {
        this.finishReaderCropAdjustment(event)
        this.clearReaderCropPointerState()
        return
      }
      if (!this.readerCropDrawing) return
      this.readerCropDrawing = false
      const region = this.normalizedReaderCropRect(this.readerCropStart, this.readerCropPoint(event))
      if (region.w >= 5 && region.h >= 5) {
        this.readerCropDraft = region
      } else {
        this.readerCropDraft = this.readerCropPreviousDraft ? {...this.readerCropPreviousDraft} : undefined
      }
      this.readerCropPreviousDraft = undefined
      this.clearReaderCropPointerState()
      event.preventDefault()
    },
    cancelReaderCropDraft() {
      this.flushReaderCropPointerFrame()
      if (this.readerCropAdjustMode && this.readerCropAdjustPointerActive) {
        this.cancelReaderCropAdjustment()
        this.clearReaderCropPointerState()
        return
      }
      this.readerCropDrawing = false
      this.readerCropDraft = this.readerCropPreviousDraft ? {...this.readerCropPreviousDraft} : undefined
      this.readerCropPreviousDraft = undefined
      this.clearReaderCropPointerState()
    },
    scheduleReaderCropPointerFrame() {
      if (this.readerCropPointerFrame !== undefined) return
      this.readerCropPointerFrame = window.requestAnimationFrame(() => {
        this.readerCropPointerFrame = undefined
        this.flushReaderCropPointerFrame()
      })
    },
    flushReaderCropPointerFrame() {
      if (this.readerCropPointerFrame !== undefined) {
        window.cancelAnimationFrame(this.readerCropPointerFrame)
        this.readerCropPointerFrame = undefined
      }
      const point = this.readerCropPendingPoint
      const mode = this.readerCropPendingMode
      this.readerCropPendingPoint = undefined
      this.readerCropPendingMode = undefined
      if (!point || !mode) return
      if (mode === 'draw' && this.readerCropDrawing) {
        this.readerCropDraft = this.normalizedReaderCropRect(this.readerCropStart, point)
      } else if (mode === 'adjust' && this.readerCropAdjustMode && this.readerCropAdjustPointerActive) {
        this.applyReaderCropAdjustmentPoint(point)
      }
    },
    clearReaderCropPointerState() {
      this.flushReaderCropPointerFrame()
      this.readerCropPointerRect = undefined
    },
    readerCropZoomLevels(): number[] {
      return [0.5, 0.6, 0.7, 0.8, 0.9, 1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0]
    },
    adjustReaderCropZoom(direction: number) {
      const levels = this.readerCropZoomLevels()
      let closestIndex = 0
      let minDiff = Infinity
      for (let i = 0; i < levels.length; i++) {
        const diff = Math.abs(levels[i] - this.readerCropZoom)
        if (diff < minDiff) {
          minDiff = diff
          closestIndex = i
        }
      }
      const targetIndex = direction > 0
        ? Math.min(levels.length - 1, closestIndex + 1)
        : Math.max(0, closestIndex - 1)
      this.setReaderCropZoom(levels[targetIndex])
    },
    setReaderCropZoom(value: number) {
      const viewport = this.$refs.readerCropViewport as HTMLElement | undefined
      const centerX = viewport && viewport.scrollWidth > 0 ? (viewport.scrollLeft + viewport.clientWidth / 2) / viewport.scrollWidth : 0.5
      const centerY = viewport && viewport.scrollHeight > 0 ? (viewport.scrollTop + viewport.clientHeight / 2) / viewport.scrollHeight : 0.5
      this.readerCropZoom = Math.max(0.5, Math.min(4, value))
      this.$nextTick(() => {
        const nextViewport = this.$refs.readerCropViewport as HTMLElement | undefined
        if (!nextViewport) return
        nextViewport.scrollLeft = centerX * nextViewport.scrollWidth - nextViewport.clientWidth / 2
        nextViewport.scrollTop = centerY * nextViewport.scrollHeight - nextViewport.clientHeight / 2
      })
    },
    setReaderCropPanMode(enabled: boolean) {
      this.readerCropPanMode = enabled
      this.readerCropDrawing = false
      this.clearReaderCropPointerState()
      this.readerCropPreviousDraft = undefined
      this.clearReaderCropAdjustment()
    },
    startReaderCropAdjustment(event: PointerEvent, mode: 'move' | 'top' | 'right' | 'bottom' | 'left') {
      if (!this.readerCropMode || !this.readerCropActiveRect) return
      if (event.pointerType === 'mouse' && event.button !== 0) return
      this.readerCropPointerRect = this.readerCropImageRect()
      const region = this.readerCropDraft || this.effectiveReaderCropRegion(this.readerCropPageParity, this.readerActiveCropRegion)
      if (!region) return
      const target = event.currentTarget as HTMLElement
      target.setPointerCapture?.(event.pointerId)
      this.readerCropDrawing = false
      this.readerCropAdjustMode = mode
      this.readerCropAdjustMoved = false
      this.readerCropAdjustPointerActive = true
      this.readerCropAdjustStartPoint = this.readerCropPoint(event)
      this.readerCropAdjustStartRegion = {...region}
      this.readerCropDraft = {...region}
      event.preventDefault()
    },
    moveReaderCropAdjustment(event: PointerEvent) {
      if (!this.readerCropAdjustMode || !this.readerCropAdjustPointerActive || !this.readerCropAdjustStartRegion) return
      this.readerCropPendingPoint = this.readerCropPoint(event)
      this.readerCropPendingMode = 'adjust'
      this.scheduleReaderCropPointerFrame()
      event.preventDefault()
    },
    applyReaderCropAdjustmentPoint(point: {x: number, y: number}) {
      if (!this.readerCropAdjustMode || !this.readerCropAdjustPointerActive || !this.readerCropAdjustStartRegion) return
      if (!this.readerCropAdjustMoved) {
        const distance = Math.max(
          Math.abs(point.x - this.readerCropAdjustStartPoint.x),
          Math.abs(point.y - this.readerCropAdjustStartPoint.y),
        )
        if (distance < 0.3) return
        this.readerCropAdjustMoved = true
      }
      this.readerCropDraft = this.adjustedReaderCropRegion(
        this.readerCropAdjustStartRegion,
        this.readerCropAdjustStartPoint,
        point,
        this.readerCropAdjustMode,
      )
    },
    finishReaderCropAdjustment(event: PointerEvent) {
      if (!this.readerCropAdjustMode || !this.readerCropAdjustPointerActive) return
      this.readerCropAdjustPointerActive = false
      this.clearReaderCropAdjustment()
      event.preventDefault()
    },
    cancelReaderCropAdjustment() {
      if (!this.readerCropAdjustMode && !this.readerCropAdjustStartRegion) return
      if (this.readerCropAdjustStartRegion) this.readerCropDraft = {...this.readerCropAdjustStartRegion}
      this.clearReaderCropAdjustment()
    },
    clearReaderCropAdjustment() {
      this.readerCropAdjustMode = undefined
      this.readerCropAdjustMoved = false
      this.readerCropAdjustPointerActive = false
      this.readerCropAdjustStartRegion = undefined
    },
    adjustedReaderCropRegion(
      startRegion: {x: number, y: number, w: number, h: number},
      startPoint: {x: number, y: number},
      point: {x: number, y: number},
      mode: 'move' | 'top' | 'right' | 'bottom' | 'left',
    ): {x: number, y: number, w: number, h: number} {
      const minimumSize = 5
      const right = startRegion.x + startRegion.w
      const bottom = startRegion.y + startRegion.h
      if (mode === 'move') {
        return {
          ...startRegion,
          x: Math.max(0, Math.min(100 - startRegion.w, startRegion.x + point.x - startPoint.x)),
          y: Math.max(0, Math.min(100 - startRegion.h, startRegion.y + point.y - startPoint.y)),
        }
      }
      if (mode === 'left') {
        const x = Math.max(0, Math.min(right - minimumSize, point.x))
        return {...startRegion, x, w: right - x}
      }
      if (mode === 'right') {
        const nextRight = Math.max(startRegion.x + minimumSize, Math.min(100, point.x))
        return {...startRegion, w: nextRight - startRegion.x}
      }
      if (mode === 'top') {
        const y = Math.max(0, Math.min(bottom - minimumSize, point.y))
        return {...startRegion, y, h: bottom - y}
      }
      const nextBottom = Math.max(startRegion.y + minimumSize, Math.min(100, point.y))
      return {...startRegion, h: nextBottom - startRegion.y}
    },
    readerCropResizeEdgeLabel(edge: 'move' | 'top' | 'right' | 'bottom' | 'left'): string {
      const labels = {move: '移动选区', top: '调整上边框', right: '调整右边框', bottom: '调整下边框', left: '调整左边框'}
      return labels[edge]
    },
    readerCropRectStyle(region: any): object {
      return {left: `${region.x}%`, top: `${region.y}%`, width: `${region.w}%`, height: `${region.h}%`}
    },
    readerCropImageRect(): {left: number, top: number, width: number, height: number} | undefined {
      const image = this.$refs.readerCropImage as HTMLImageElement | undefined
      const rect = image?.getBoundingClientRect()
      if (!rect || rect.width <= 0 || rect.height <= 0) return undefined
      return {left: rect.left, top: rect.top, width: rect.width, height: rect.height}
    },
    readerCropPoint(event: PointerEvent): {x: number, y: number} {
      const rect = this.readerCropPointerRect || this.readerCropImageRect()
      if (!rect) return {x: 0, y: 0}
      return {
        x: this.clampReaderCropNumber((event.clientX - rect.left) * 100 / rect.width, 0),
        y: this.clampReaderCropNumber((event.clientY - rect.top) * 100 / rect.height, 0),
      }
    },
    async prepareReaderCropImage() {
      this.clearReaderCropImagePreparationTimer()
      const requestId = this.readerCropImageRequestId + 1
      this.readerCropImageRequestId = requestId
      const pageNumber = this.currentPage?.number
      const pageUrl = this.currentPage?.url
      const rotation = this.readerRotation
      const angle = this.readerSkewCorrection || 0
      const contrastEnhancement = false
      if (!pageNumber || !pageUrl) {
        this.revokeReaderCropImageUrl()
        return
      }
      if (this.readerDeskewedPageUrls[pageNumber]) {
        if (this.readerCropImageUrl) {
          URL.revokeObjectURL(this.readerCropImageUrl)
          this.readerCropImageUrl = ''
        }
        return
      }

      try {
        const blob = (await loadCachedPageImageWithStats(pageUrl)).blob
        if (requestId !== this.readerCropImageRequestId) return
        const url = rotation || angle || contrastEnhancement
          ? await this.processedReaderCropObjectUrl(blob, rotation, angle, contrastEnhancement)
          : URL.createObjectURL(blob)
        if (
          requestId === this.readerCropImageRequestId &&
          this.currentPage?.number === pageNumber &&
          this.readerRotation === rotation &&
          this.readerSkewCorrection === angle &&
          this.readerContrastEnhancement === contrastEnhancement
        ) {
          const previousUrl = this.readerCropImageUrl
          this.readerCropImageUrl = url
          if (previousUrl && previousUrl !== url) URL.revokeObjectURL(previousUrl)
        } else {
          URL.revokeObjectURL(url)
        }
      } catch (e) {
        if (requestId === this.readerCropImageRequestId) this.revokeReaderCropImageUrl()
      }
    },
    async processedReaderCropObjectUrl(blob: Blob, rotation: number, angle: number, contrastEnhancement: boolean): Promise<string> {
      const image = await this.loadReaderCropImage(blob)
      return this.readerCropCanvasObjectUrl(this.processedReaderCropCanvas(image, rotation, angle, contrastEnhancement))
    },
    async loadReaderCropImage(blob: Blob): Promise<HTMLImageElement> {
      const objectUrl = URL.createObjectURL(blob)
      try {
        return await new Promise<HTMLImageElement>((resolve, reject) => {
          const image = new Image()
          image.onload = () => {
            if (image.naturalWidth > 0 && image.naturalHeight > 0) resolve(image)
            else reject(new Error('Decoded image is empty'))
          }
          image.onerror = () => reject(new Error('Unable to decode page image'))
          image.src = objectUrl
        })
      } finally {
        URL.revokeObjectURL(objectUrl)
      }
    },
    processedReaderCropCanvas(image: HTMLImageElement, rotation: number, skewCorrection: number, contrastEnhancement: boolean = this.readerContrastEnhancement): HTMLCanvasElement {
      const rotatedCanvas = rotation ? this.rotatedReaderImageCanvas(image, rotation) : this.sourceReaderImageCanvas(image)
      const canvas = skewCorrection ? this.skewCorrectedReaderCropCanvas(rotatedCanvas, skewCorrection) : rotatedCanvas
      if (contrastEnhancement) {
        const context = canvas.getContext('2d')
        if (context) enhanceTextContrast(context, canvas.width, canvas.height, {enabled: true})
      }
      return canvas
    },
    sourceReaderImageCanvas(image: HTMLImageElement): HTMLCanvasElement {
      const canvas = document.createElement('canvas')
      canvas.width = image.naturalWidth
      canvas.height = image.naturalHeight
      const context = canvas.getContext('2d')
      if (!context) return canvas
      context.fillStyle = '#fff'
      context.fillRect(0, 0, canvas.width, canvas.height)
      context.drawImage(image, 0, 0)
      return canvas
    },
    rotatedReaderImageCanvas(image: HTMLImageElement, degrees: number): HTMLCanvasElement {
      const rotation = this.normalizedReaderRotation(degrees)
      const quarterTurn = Math.abs(rotation) === 90
      const canvas = document.createElement('canvas')
      canvas.width = quarterTurn ? image.naturalHeight : image.naturalWidth
      canvas.height = quarterTurn ? image.naturalWidth : image.naturalHeight
      const context = canvas.getContext('2d')
      if (!context) return canvas
      context.fillStyle = '#fff'
      context.fillRect(0, 0, canvas.width, canvas.height)
      context.translate(canvas.width / 2, canvas.height / 2)
      context.rotate(rotation * Math.PI / 180)
      context.drawImage(image, -image.naturalWidth / 2, -image.naturalHeight / 2)
      return canvas
    },
    skewCorrectedReaderCropCanvas(sourceCanvas: HTMLCanvasElement, degrees: number): HTMLCanvasElement {
      const canvas = document.createElement('canvas')
      canvas.width = sourceCanvas.width
      canvas.height = sourceCanvas.height
      const context = canvas.getContext('2d')
      if (!context) return canvas
      context.fillStyle = '#fff'
      context.fillRect(0, 0, canvas.width, canvas.height)
      context.translate(canvas.width / 2, canvas.height / 2)
      context.rotate(degrees * Math.PI / 180)
      context.drawImage(sourceCanvas, -sourceCanvas.width / 2, -sourceCanvas.height / 2)
      return canvas
    },
    readerCropCanvasObjectUrl(canvas: HTMLCanvasElement): Promise<string> {
      return new Promise((resolve, reject) => {
        canvas.toBlob(blob => {
          if (blob) resolve(URL.createObjectURL(blob))
          else reject(new Error('Unable to encode deskewed crop image'))
        }, 'image/jpeg', 0.95)
      })
    },
    revokeReaderCropImageUrl() {
      this.clearReaderCropImagePreparationTimer()
      this.readerCropImageRequestId += 1
      if (this.readerCropImageUrl) URL.revokeObjectURL(this.readerCropImageUrl)
      this.readerCropImageUrl = ''
    },
    promoteReaderCropImageUrl(): boolean {
      this.clearReaderCropImagePreparationTimer()
      if (!this.readerCropImageUrl || !this.currentPage?.number) return false
      this.readerCropImageRequestId += 1
      this.setReaderDeskewedPageUrl(this.currentPage.number, this.readerCropImageUrl)
      this.readerCropImageUrl = ''
      return true
    },
    setReaderDeskewedPageUrl(pageNumber: number, url: string) {
      const previous = this.readerDeskewedPageUrls[pageNumber]
      if (previous && previous !== url) URL.revokeObjectURL(previous)
      this.$set(this.readerDeskewedPageUrls, pageNumber, url)
    },
    revokeReaderDeskewedPageUrls() {
      Object.values(this.readerDeskewedPageUrls).forEach(url => URL.revokeObjectURL(url))
      this.readerDeskewedPageUrls = {}
    },
    clearReaderCropImagePreparationTimer() {
      if (this.readerCropImagePreparationTimer === undefined) return
      window.clearTimeout(this.readerCropImagePreparationTimer)
      this.readerCropImagePreparationTimer = undefined
    },
    scheduleReaderCropImagePreparation() {
      this.clearReaderCropImagePreparationTimer()
      this.readerCropImagePreparationTimer = window.setTimeout(() => {
        this.readerCropImagePreparationTimer = undefined
        this.prepareReaderCropImage()
      }, 120)
    },
    normalizedReaderCropRect(start: {x: number, y: number}, end: {x: number, y: number}): any {
      const left = Math.min(start.x, end.x)
      const top = Math.min(start.y, end.y)
      const right = Math.max(start.x, end.x)
      const bottom = Math.max(start.y, end.y)
      return {
        x: Math.round(left * 10) / 10,
        y: Math.round(top * 10) / 10,
        w: Math.round((right - left) * 10) / 10,
        h: Math.round((bottom - top) * 10) / 10,
      }
    },
    setReaderCropRegion(parity: 'odd' | 'even', regionIndex: number, region: any | null) {
      const current = this.normalizedReaderCropRegionsByParity(this.readerCropRegionsByParity)
      const index = this.normalizedReaderCropRegionIndex(regionIndex, current.regionCount)
      const regions = {
        odd: (current.regions.odd || Array(MAX_REFLOW_CROP_REGIONS).fill(null)).slice(0, MAX_REFLOW_CROP_REGIONS),
        even: (current.regions.even || Array(MAX_REFLOW_CROP_REGIONS).fill(null)).slice(0, MAX_REFLOW_CROP_REGIONS),
      }
      const explicitRegions = {
        odd: (current.explicitRegions.odd || Array(MAX_REFLOW_CROP_REGIONS).fill(false)).slice(0, MAX_REFLOW_CROP_REGIONS),
        even: (current.explicitRegions.even || Array(MAX_REFLOW_CROP_REGIONS).fill(false)).slice(0, MAX_REFLOW_CROP_REGIONS),
      }
      regions[parity][index] = region
      explicitRegions[parity][index] = !!region
      const next = {
        ...current,
        enabled: true,
        regions,
        explicitRegions,
        odd: regions.odd[0],
        even: regions.even[0],
        explicit: {
          odd: explicitRegions.odd[0],
          even: explicitRegions.even[0],
        },
      }
      const hasAnyRegion = [...regions.odd, ...regions.even].some(Boolean)
      this.readerCropRegionsByParity = hasAnyRegion ? next : this.emptyReaderCropRegionsByParity(false)
    },
    resetReaderCropNavigation(pageNumber: number | undefined = this.currentPage?.number) {
      this.setReaderActiveCropRegion(0)
      this.$nextTick(() => {
        const reader = this.$refs.pagedReader as any
        reader?.refreshCropNavigation?.(pageNumber)
      })
    },
    refreshReaderView() {
      this.readerViewKey += 1
    },
    readerCropRegionsOverlap(a: any, b: any): boolean {
      return a.x < b.x + b.w &&
        a.x + a.w > b.x &&
        a.y < b.y + b.h &&
        a.y + a.h > b.y
    },
    enterFullscreen() {
      if (screenfull.isEnabled) return screenfull.request(document.documentElement, {navigationUI: 'hide'})
      return Promise.resolve()
    },
    switchFullscreen() {
      if (screenfull.isEnabled) screenfull.isFullscreen ? screenfull.exit() : this.enterFullscreen()
    },
    fullscreenChanged() {
      if (screenfull.isEnabled && screenfull.isFullscreen) this.fullscreenIcon = 'mdi-fullscreen-exit'
      else {
        this.fullscreenIcon = 'mdi-fullscreen'
      }
    },
    keyPressed(e: KeyboardEvent) {
      if (this.reflowImagePreviewSrc) {
        if (e.key === 'Escape') this.closeReflowImagePreview()
        return
      }
      if (e.ctrlKey || e.altKey || e.shiftKey || e.metaKey) return
      if ((this.reflowMode || this.k2ReflowMode) && !this.continuousReader && this.keyPressedReflow(e)) return
      this.shortcuts[e.key]?.execute(this)
    },
    keyPressedReflow(e: KeyboardEvent): boolean {
      if (this.reflowCropMode) return true
      switch (e.key) {
        case ' ':
        case 'PageDown':
        case 'ArrowDown':
          this.activeReflowNextPage()
          return true
        case 'PageUp':
        case 'ArrowUp':
          this.activeReflowPreviousPage()
          return true
        case 'ArrowLeft':
          this.readingDirection === ReadingDirection.RIGHT_TO_LEFT ? this.activeReflowNextPage() : this.activeReflowPreviousPage()
          return true
        case 'ArrowRight':
          this.readingDirection === ReadingDirection.RIGHT_TO_LEFT ? this.activeReflowPreviousPage() : this.activeReflowNextPage()
          return true
        default:
          return false
      }
    },
    async setup(bookId: string, page?: number) {
      this.markdownSource = ''
      this.markdownLoadError = ''
      const requestedPage = Number.isFinite(page) ? page : undefined
      ++this.pdfTocRequestId
      this.pdfTocLoading = false
      this.pdfTocSaving = false
      this.pdfTocLoaded = false
      this.pdfTocEditing = false
      this.pdfTocMinimized = false
      this.pdfTocError = ''
      this.pdfTocDraft = []
      this.pdfTocActivePath = undefined
      this.pdfTocSelectedPath = undefined
      this.pdfToc = []
      this.$debug('[setup]', `bookId:${bookId}`, requestedPage !== undefined ? `page:${requestedPage}` : 'page:auto')
      this.reflowCache = {}
      this.clearReflowPrefetch()
      this.revokeReaderDeskewedPageUrls()
      this.book = await this.$komgaBooks.getBook(bookId)
      if (this.isMarkdown) {
        try {
          this.markdownSource = await this.$komgaBooks.getMarkdownBookSource(bookId)
        } catch (error) {
          this.markdownLoadError = error instanceof Error ? error.message : String(error)
        }
        this.pages = []
        this.series = {metadata: {title: ''}} as SeriesDto
        document.title = `Komga - ${this.book.metadata.title || this.book.name}`
        return
      }
      if (this.isPdf) {
        await this.syncPdfSettingsForBook(bookId)
        this.readerImageSettingsBookId = bookId
        this.loadReaderImageSettings(bookId)
        this.reflowSettingsBookId = bookId
        await this.loadReflowSettings(bookId)
        await this.syncPdfTocOverridesForBook(bookId)
        await this.loadReflowAnnotations(bookId)
      }
      this.pdfModeBookId = bookId
      this.restorePdfMode(bookId)
      if (!this.isPdf) this.exitAllReflowModes()
      this.series = await this.$komgaSeries.getOneSeries(this.book.seriesId)
      this.showPdfToc = false
      this.pdfTocLoading = false
      this.pdfTocLoaded = false
      this.pdfToc = []

      // parse query params to get context and contextId
      if (this.$route.query.contextId && this.$route.query.context
        && Object.values(ContextOrigin).includes(this.$route.query.context as ContextOrigin)) {
        this.context = {
          origin: this.$route.query.context as ContextOrigin,
          id: this.$route.query.contextId as string,
        }
        this.book.context = this.context
      }

      if (this?.context.origin === ContextOrigin.READLIST) {
        this.contextName = (await (this.$komgaReadLists.getOneReadList(this.context.id))).name
        document.title = `Komga - ${this.contextName} - ${this.book.metadata.title}`
      } else {
        document.title = `Komga - ${this.bookTitle}`
      }

      // parse query params to get incognito mode
      this.incognito = !!(this.$route.query.incognito && this.$route.query.incognito.toString().toLowerCase() === 'true')

      const pageDtos = (await this.$komgaBooks.getBookPages(bookId))
      pageDtos.forEach((p: any) => p['url'] = this.getPageUrl(p))
      // Page metadata is immutable after setup. Freezing the array prevents Vue 2 from
      // recursively observing every page object in very large books.
      this.pages = Object.freeze(pageDtos as PageDtoWithUrl[]) as unknown as PageDtoWithUrl[]

      this.$debug('[setup]', `pages count:${this.pagesCount}`, 'read progress:', this.book.readProgress)
      if (page && page >= 1 && page <= this.pagesCount) {
        this.goTo(page)
      } else if (this.book.readProgress?.completed === false) {
        this.goTo(this.book.readProgress?.page!!)
      } else {
        this.goToFirst()
      }

      // set non-persistent reading direction if exists in metadata
      if (this.series.metadata.readingDirection in ReadingDirection && this.readingDirection !== this.series.metadata.readingDirection) {
        // bypass setter so setting is not persisted
        this.settings.readingDirection = this.series.metadata.readingDirection as ReadingDirection
        this.sendNotificationReadingDirection(true)
      } else {
        this.sendNotificationReadingDirection(false)
      }

      try {
        if (this?.context.origin === ContextOrigin.READLIST) {
          this.siblingNext = await this.$komgaReadLists.getBookSiblingNext(this.context.id, bookId)
        } else {
          this.siblingNext = await this.$komgaBooks.getBookSiblingNext(bookId)
        }
      } catch (e) {
        this.siblingNext = {} as BookDto
      }
      try {
        if (this?.context.origin === ContextOrigin.READLIST) {
          this.siblingPrevious = await this.$komgaReadLists.getBookSiblingPrevious(this.context.id, bookId)
        } else {
          this.siblingPrevious = await this.$komgaBooks.getBookSiblingPrevious(bookId)
        }
      } catch (e) {
        this.siblingPrevious = {} as BookDto
      }
    },
    getPageUrl(page: PageDto): string {
      if (this.isPdf) {
        const url = new URL(bookPageUrl(this.bookId, page.number))
        const version = this.book.media?.lastModified || this.book.lastModified
        if (version) url.searchParams.set('v', String(version))
        return canonicalPageImageUrl(url.href)
      }
      if (!this.supportedMediaTypes.includes(page.mediaType)) {
        return bookPageUrl(this.bookId, page.number, this.convertTo)
      } else {
        return bookPageUrl(this.bookId, page.number)
      }
    },
    jumpToPrevious() {
      if (this.jumpToPreviousBook) {
        this.previousBook()
      } else {
        this.jumpToPreviousBook = true
      }
    },
    jumpToNext() {
      if (this.jumpToNextBook) {
        this.nextBook()
      } else {
        this.jumpToNextBook = true
      }
    },
    previousBook() {
      if (!this.$_.isEmpty(this.siblingPrevious)) {
        this.jumpToPreviousBook = false
        this.$router.push({
          name: getBookReadRouteFromMedia(this.siblingPrevious.media),
          params: {bookId: this.siblingPrevious.id.toString()},
          query: {context: this.context.origin, contextId: this.context.id, incognito: this.incognito.toString()},
        })
      }
    },
    nextBook() {
      if (this.$_.isEmpty(this.siblingNext)) {
        this.closeBook()
      } else {
        this.jumpToNextBook = false
        this.$router.push({
          name: getBookReadRouteFromMedia(this.siblingNext.media),
          params: {bookId: this.siblingNext.id.toString()},
          query: {context: this.context.origin, contextId: this.context.id, incognito: this.incognito.toString()},
        })
      }
    },
    goTo(page: number) {
      this.$debug('[goTo]', `page:${page}`)
      this.reflowRootPage = page
      this.page = page
      this.markProgress(page)
    },
    goToFirst() {
      this.goTo(1)
    },
    goToLast() {
      this.goTo(this.pagesCount)
    },
    updateRoute: debounce(function (this: any, page: number = this.page) {
      if (!this.$router || !this.$route) return
      const pageStr = page.toString()
      if (this.$route.query?.page === pageStr) return
      this.$router.replace({
        name: this.$route.name,
        params: {bookId: this.$route.params.bookId},
        query: {
          page: pageStr,
          context: this.context.origin,
          contextId: this.context.id,
          incognito: this.incognito.toString(),
        },
      } as Location).catch?.(() => {})
    }, 120),
    closeBook() {
      this.$router.push(
        {
          name: this.book.oneshot ? 'browse-oneshot' : 'browse-book',
          params: {bookId: this.bookId.toString(), seriesId: this.book.seriesId},
          query: {context: this.context.origin, contextId: this.context.id},
        })
    },
    changeReadingDir(dir: ReadingDirection) {
      this.readingDirection = dir
      const text = this.$t(`enums.reading_direction.${this.readingDirection}`)
      this.sendNotification(`${this.$t('bookreader.changing_reading_direction')}: ${text}`)
    },
    cycleScale() {
      if (this.continuousReader) {
        const enumValues = Object.values(ContinuousScaleType)
        const i = (enumValues.indexOf(this.settings.continuousScale) + 1) % (enumValues.length)
        this.continuousScale = enumValues[i]
        const text = this.$t(this.continuousScale)
        this.sendNotification(`${this.$t('bookreader.cycling_scale')}: ${text}`)
      } else {
        const enumValues = Object.values(ScaleType)
        const i = (enumValues.indexOf(this.settings.scale) + 1) % (enumValues.length)
        this.scale = enumValues[i]
        const text = this.$t(this.scale)
        this.sendNotification(`${this.$t('bookreader.cycling_scale')}: ${text}`)
      }
    },
    cycleSidePadding() {
      if (this.continuousReader) {
        const i = (PaddingPercentage.indexOf(this.settings.sidePadding) + 1) % (PaddingPercentage.length)
        this.sidePadding = PaddingPercentage[i]
        const text = this.sidePadding === 0 ? this.$t('bookreader.settings.side_padding_none').toString() : `${this.sidePadding}%`
        this.sendNotification(`${this.$t('bookreader.cycling_side_padding')}: ${text}`)
      }
    },
    cyclePageMargin() {
      if (this.continuousReader) {
        const i = (MarginValues.indexOf(this.settings.pageMargin) + 1) % (MarginValues.length)
        this.pageMargin = MarginValues[i]
        const text = this.pageMargin === 0 ? this.$t('bookreader.settings.side_padding_none').toString() : `${this.pageMargin}px`
        this.sendNotification(`${this.$t('bookreader.cycling_page_margin')}: ${text}`)
      }
    },
    cyclePageLayout() {
      if (this.continuousReader) return
      const enumValues = Object.values(PagedReaderLayout)
      const i = (enumValues.indexOf(this.settings.pageLayout) + 1) % (enumValues.length)
      this.pageLayout = enumValues[i]
      const text = this.$i18n.t(this.pageLayout)
      this.sendNotification(`${this.$t('bookreader.cycling_page_layout')}: ${text}`)
    },
    toggleToolbars() {
      if (this.reflowCropMode || this.readerCropMode) return
      this.showToolbars = !this.showToolbars
    },
    toggleExplorer() {
      this.showExplorer = !this.showExplorer
    },
    async togglePdfToc() {
      this.showPdfToc = !this.showPdfToc
      if (this.showPdfToc && !this.pdfTocLoaded) {
        await this.loadPdfToc()
      }
    },
    async openPdfToc() {
      this.showPdfToc = true
      if (!this.pdfTocLoaded) {
        await this.loadPdfToc()
      }
    },
    async loadPdfToc() {
      const bookId = this.bookId
      const requestId = ++this.pdfTocRequestId
      this.pdfTocLoading = true
      this.pdfTocError = ''
      try {
        await this.$store.dispatch('getClientSettingsUser')
        if (this.bookId !== bookId || this.pdfTocRequestId !== requestId) return
        const overrides = this.readServerPdfTocOverrides()
        const bookOverride = overrides.byBookId[bookId]
        const fileHash = String(this.book?.fileHash || '').trim()
        const hashOverride = fileHash ? overrides.byFileHash[fileHash] : undefined
        const override = bookOverride || hashOverride
        if (override) {
          this.pdfTocOverrides = overrides
          this.pdfToc = this.buildPdfToc(override, bookId)
          this.pdfTocLoaded = true
          if (bookOverride && fileHash && !pdfTocEntriesEqual(overrides.byFileHash[fileHash], bookOverride)) {
            await this.savePdfTocOverrides(bookOverride, bookId, fileHash)
          } else if (!bookOverride && fileHash) {
            await this.savePdfTocOverrides(override, bookId, fileHash)
          }
          return
        }
        const manifest = await this.$komgaBooks.getBookWebPubManifestPdf(bookId)
        if (this.bookId !== bookId || this.pdfTocRequestId !== requestId) return
        this.pdfTocOverrides = overrides
        this.pdfToc = manifest.toc || []
        this.pdfTocLoaded = true
      } catch (e) {
        if (this.bookId === bookId && this.pdfTocRequestId === requestId) this.pdfTocError = e instanceof Error ? e.message : String(e)
      } finally {
        if (this.pdfTocRequestId === requestId) this.pdfTocLoading = false
      }
    },
    pdfTocStorageKey(): string {
      return CLIENT_SETTING.WEBUI_PDF_TOC_OVERRIDES
    },
    readServerPdfTocOverrides(): PdfTocOverrideStore {
      try {
        const value = this.$store.state.komgaSettings.clientSettingsUser[this.pdfTocStorageKey()]?.value
        return normalizePdfTocOverrideStore(value ? JSON.parse(value) : {})
      } catch (e) {
        return {byBookId: {}, byFileHash: {}}
      }
    },
    buildPdfToc(entries: PdfTocDraftEntry[], bookId: string = this.bookId): TocEntry[] {
      return buildPdfTocFromDraft<TocEntry>(entries, page => bookPageUrl(bookId, page))
    },
    loadPdfTocEditorHeight() {
      const stored = Number(window.localStorage.getItem(PDF_TOC_EDITOR_HEIGHT_STORAGE_KEY))
      if (Number.isFinite(stored) && stored > 0) this.pdfTocEditorHeight = clampPdfTocEditorHeight(stored, window.innerHeight)
      else this.clampPdfTocEditorHeightToViewport()
    },
    clampPdfTocEditorHeightToViewport() {
      this.pdfTocEditorHeight = clampPdfTocEditorHeight(this.pdfTocEditorHeight, window.innerHeight)
    },
    startPdfTocEditorResize(event: PointerEvent) {
      this.pdfTocEditorResizing = true
      this.pdfTocEditorResizeStartY = event.clientY
      this.pdfTocEditorResizeStartHeight = this.pdfTocEditorHeight
      event.preventDefault()
    },
    resizePdfTocEditor(event: PointerEvent) {
      if (!this.pdfTocEditorResizing) return
      this.pdfTocEditorHeight = clampPdfTocEditorHeight(
        this.pdfTocEditorResizeStartHeight + this.pdfTocEditorResizeStartY - event.clientY,
        window.innerHeight,
      )
    },
    stopPdfTocEditorResize() {
      if (!this.pdfTocEditorResizing) return
      this.pdfTocEditorResizing = false
      window.localStorage.setItem(PDF_TOC_EDITOR_HEIGHT_STORAGE_KEY, String(this.pdfTocEditorHeight))
    },
    async startPdfTocEditing() {
      this.loadPdfTocEditorHeight()
      this.pdfTocSaving = true
      this.pdfTocError = ''
      try {
        const bookId = this.bookId
        await this.$store.dispatch('getClientSettingsUser')
        const overrides = this.readServerPdfTocOverrides()
        const fileHash = String(this.book?.fileHash || '').trim()
        let entries = overrides.byBookId[bookId] || (fileHash ? overrides.byFileHash[fileHash] : undefined)
        if (!entries) {
          entries = createPdfTocDraft(this.pdfToc, entry => this.getPageFromPdfTocEntry(entry as TocEntry))
          await this.savePdfTocOverrides(entries, bookId, fileHash)
        } else if (fileHash) {
          await this.savePdfTocOverrides(entries, bookId, fileHash)
        }
        if (this.bookId !== bookId) return
        this.pdfTocOverrides = this.readServerPdfTocOverrides()
        this.pdfTocDraft = entries
        this.pdfTocActivePath = countPdfTocEntries(this.pdfTocDraft) > PDF_TOC_EDIT_EXPAND_LIMIT ? [] : undefined
        this.pdfTocSelectedPath = undefined
        this.pdfTocMinimized = false
        this.pdfTocEditing = true
      } catch (e) {
        this.pdfTocError = e instanceof Error ? e.message : String(e)
      } finally {
        this.pdfTocSaving = false
      }
    },
    cancelPdfTocEditing() {
      this.pdfTocEditing = false
      this.pdfTocMinimized = false
      this.pdfTocError = ''
      this.pdfTocDraft = []
      this.pdfTocActivePath = undefined
      this.pdfTocSelectedPath = undefined
    },
    onPdfTocEditorScroll(event: Event) {
      this.pdfTocEditorScrollTop = (event.target as HTMLElement).scrollTop
    },
    focusPdfTocEntry(path: number[]) {
      this.pdfTocActivePath = [...path]
    },
    selectPdfTocEntry(path: number[]) {
      this.pdfTocSelectedPath = [...path]
      this.pdfTocActivePath = [...path]
    },
    isPdfTocPathSelected(path: number[]): boolean {
      if (!this.pdfTocSelectedPath) return false
      return path.length === this.pdfTocSelectedPath.length
        && path.every((index, depth) => this.pdfTocSelectedPath?.[depth] === index)
    },
    isPdfTocPathExpanded(path: number[]): boolean {
      if (!this.pdfTocActivePath) return true
      return this.pdfTocActivePath.every((index, depth) => path[depth] === index)
        || path.every((index, depth) => this.pdfTocActivePath?.[depth] === index)
    },
    pdfTocEntryAt(path: number[]): PdfTocDraftEntry | undefined {
      let list = this.pdfTocDraft
      let entry: PdfTocDraftEntry | undefined
      path.forEach(index => {
        entry = list[index]
        list = entry?.children || []
      })
      return entry
    },
    pdfTocListAt(parentPath: number[]): PdfTocDraftEntry[] {
      if (parentPath.length === 0) return this.pdfTocDraft
      const parent = this.pdfTocEntryAt(parentPath)
      if (!parent) return []
      if (!parent.children) this.$set(parent, 'children', [])
      return parent.children as PdfTocDraftEntry[]
    },
    addPdfTocEntry(parentPath: number[] = []) {
      const list = this.pdfTocListAt(parentPath)
      list.push({title: '', page: undefined})
      this.pdfTocError = ''
    },
    insertPdfTocEntry(path: number[]) {
      this.pdfTocDraft = insertPdfTocDraftAfter(this.pdfTocDraft, path)
      this.pdfTocError = ''
    },
    removePdfTocEntry(path: number[]) {
      const list = this.pdfTocListAt(path.slice(0, -1))
      list.splice(path[path.length - 1], 1)
    },
    movePdfTocEntry(path: number[], direction: number) {
      const list = this.pdfTocListAt(path.slice(0, -1))
      const index = path[path.length - 1]
      const target = index + direction
      if (target < 0 || target >= list.length) return
      const [entry] = list.splice(index, 1)
      list.splice(target, 0, entry)
    },
    indentPdfTocEntry(path: number[]) {
      const previousChildren = this.pdfTocListAt(path.slice(0, -1))[path[path.length - 1] - 1]?.children?.length || 0
      this.pdfTocDraft = indentPdfTocDraft(this.pdfTocDraft, path)
      this.pdfTocSelectedPath = [...path.slice(0, -1), path[path.length - 1] - 1, previousChildren]
      this.pdfTocError = ''
    },
    outdentPdfTocEntry(path: number[]) {
      this.pdfTocDraft = outdentPdfTocDraft(this.pdfTocDraft, path)
      this.pdfTocSelectedPath = [...path.slice(0, -2), path[path.length - 2] + 1]
      this.pdfTocError = ''
    },
    insertSelectedPdfTocEntry() {
      if (!this.pdfTocSelectedPath) return
      this.insertPdfTocEntry(this.pdfTocSelectedPath)
      const path = [...this.pdfTocSelectedPath]
      path[path.length - 1] += 1
      this.pdfTocSelectedPath = path
      this.pdfTocActivePath = [...path]
    },
    moveSelectedPdfTocEntry(direction: number) {
      if (!this.pdfTocSelectedPath) return
      this.movePdfTocEntry(this.pdfTocSelectedPath, direction)
      const path = [...this.pdfTocSelectedPath]
      path[path.length - 1] += direction
      this.pdfTocSelectedPath = path
      this.pdfTocActivePath = [...path]
    },
    indentSelectedPdfTocEntry() {
      if (!this.pdfTocSelectedPath) return
      this.indentPdfTocEntry(this.pdfTocSelectedPath)
    },
    outdentSelectedPdfTocEntry() {
      if (!this.pdfTocSelectedPath) return
      this.outdentPdfTocEntry(this.pdfTocSelectedPath)
    },
    removeSelectedPdfTocEntry() {
      if (!this.pdfTocSelectedPath) return
      this.removePdfTocEntry(this.pdfTocSelectedPath)
      this.pdfTocSelectedPath = undefined
    },
    async savePdfTocEditing() {
      const bookId = this.bookId
      this.pdfTocSaving = true
      this.pdfTocError = ''
      try {
        const normalized = normalizePdfTocDraft(this.pdfTocDraft, this.pagesCount, (key, values) => this.$t(key, values).toString())
        await this.savePdfTocOverrides(normalized, bookId, String(this.book?.fileHash || '').trim())
        if (this.bookId !== bookId) return
        this.pdfToc = this.buildPdfToc(normalized, bookId)
        this.pdfTocDraft = clonePdfTocDraft(normalized)
        this.pdfTocSelectedPath = undefined
        this.pdfTocEditing = false
      } catch (e) {
        if (this.bookId === bookId) this.pdfTocError = e instanceof Error ? e.message : String(e)
      } finally {
        if (this.bookId === bookId) this.pdfTocSaving = false
      }
    },
    async savePdfTocOverrides(entries: PdfTocDraftEntry[], bookId: string, fileHash: string = '') {
      await this.$store.dispatch('getClientSettingsUser')
      const all = this.readServerPdfTocOverrides()
      all.byBookId[bookId] = entries
      if (fileHash) all.byFileHash[fileHash] = entries
      const setting = {[this.pdfTocStorageKey()]: {value: JSON.stringify(all)}} as Record<string, ClientSettingUserUpdateDto>
      await this.$komgaSettings.updateClientSettingUser(setting)
      await this.$store.dispatch('getClientSettingsUser')
      this.pdfTocOverrides = this.readServerPdfTocOverrides()
    },
    pdfTocEntriesForCurrentBook(): PdfTocDraftEntry[] | undefined {
      const bookId = this.bookId
      const fileHash = String(this.book?.fileHash || '').trim()
      return this.pdfTocOverrides.byBookId[bookId] || (fileHash ? this.pdfTocOverrides.byFileHash[fileHash] : undefined)
    },
    async syncPdfTocOverridesForBook(bookId: string) {
      const fileHash = String(this.book?.fileHash || '').trim()
      if (!fileHash) return
      await this.$store.dispatch('getClientSettingsUser')
      if (this.bookId !== bookId) return
      const overrides = this.readServerPdfTocOverrides()
      const bookEntries = overrides.byBookId[bookId]
      const hashEntries = overrides.byFileHash[fileHash]
      if (bookEntries && !pdfTocEntriesEqual(hashEntries, bookEntries)) {
        await this.savePdfTocOverrides(bookEntries, bookId, fileHash)
      } else if (!bookEntries && hashEntries) {
        await this.savePdfTocOverrides(hashEntries, bookId, fileHash)
      }
    },
    exportPdfToc() {
      const entries = this.pdfTocEntriesForCurrentBook()
        || createPdfTocDraft(this.pdfToc, entry => this.getPageFromPdfTocEntry(entry as TocEntry))
      const blob = new Blob([JSON.stringify({version: 1, bookId: this.bookId, toc: entries}, null, 2)], {type: 'application/json'})
      const url = URL.createObjectURL(blob)
      const anchor = document.createElement('a')
      anchor.href = url
      anchor.download = `${this.bookId}-toc.json`
      anchor.click()
      URL.revokeObjectURL(url)
    },
    async importPdfToc(event: Event) {
      const input = event.target as HTMLInputElement
      const file = input.files?.[0]
      input.value = ''
      if (!file) return
      try {
        const parsed = JSON.parse(await file.text())
        if (parsed.bookId && parsed.bookId !== this.bookId) {
          throw new Error(this.$t('browse_book.pdf_toc_book_mismatch').toString())
        }
        const entries = normalizePdfTocDraft(parsed, this.pagesCount, (key, values) => this.$t(key, values).toString())
        this.pdfTocDraft = entries
        this.pdfTocEditing = true
        this.pdfTocError = ''
      } catch (e) {
        this.pdfTocError = e instanceof Error ? e.message : String(e)
      }
    },
    goToPdfTocEntry(tocEntry: TocEntry) {
      const page = this.getPageFromPdfTocEntry(tocEntry)
      if (!page) return

      this.showPdfToc = false
      this.goTo(page)
    },
    getPageFromPdfTocEntry(tocEntry: TocEntry): number | undefined {
      if (!tocEntry.href) return undefined

      const match = new URL(tocEntry.href, window.location.origin).pathname.match(/\/pages\/(\d+)(?:\/raw)?$/)
      return match ? Number(match[1]) : undefined
    },
    toggleSettings() {
      this.showSettings = !this.showSettings
    },
    toggleHelp() {
      this.showHelp = !this.showHelp
    },
    toggleMarkdownNight() {
      this.backgroundColor = this.nightDisplay ? 'white' : 'black'
    },
    toggleNightDisplay() {
      this.backgroundColor = this.nightDisplay ? 'white' : 'black'
    },
    reflowSettingsStorageKey(bookId: string = this.reflowSettingsBookId || this.bookId): string {
      return `${REFLOW_SETTINGS_STORAGE_PREFIX}${bookId}`
    },
    pdfModeStorageKey(bookId: string = this.pdfModeBookId || this.bookId): string {
      return `komga.pdf.reader.mode.${bookId}`
    },
    restorePdfMode(bookId: string) {
      if (!this.book?.media || this.book.media.mediaProfile !== 'PDF') return
      const localMode = window.localStorage.getItem(this.pdfModeStorageKey(bookId))
      const store = this.readServerPdfReaderSettings()
      const fileHash = String(this.book?.fileHash || '').trim()
      const mode = localMode
        || store.byBookId[bookId]?.mode
        || (fileHash ? store.byFileHash[fileHash]?.mode : undefined)
      if (mode === 'reflow') this.startReflowMode()
      else if (mode === 'k2') this.toggleK2ReflowMode()
      else this.exitAllReflowModes()
    },
    savePdfMode() {
      if (!this.pdfModeBookId || !this.isPdf) return
      const mode = this.k2ReflowMode ? 'k2' : (this.reflowMode || this.reflowSetupMode ? 'reflow' : 'normal')
      window.localStorage.setItem(this.pdfModeStorageKey(), mode)
      void this.savePdfReaderSettingsServer(this.pdfModeBookId, {mode})
    },
    readServerPdfReaderSettings(): BookFileSettingsStore<{mode?: 'normal' | 'reflow' | 'k2'}> {
      try {
        const value = this.$store.state.komgaSettings.clientSettingsUser[CLIENT_SETTING.WEBUI_PDF_READER_SETTINGS]?.value
        return normalizeBookFileSettingsStore(value ? JSON.parse(value) : {})
      } catch (e) {
        return {byBookId: {}, byFileHash: {}}
      }
    },
    async savePdfReaderSettingsServer(bookId: string, settings: {mode?: 'normal' | 'reflow' | 'k2'}) {
      if (!bookId) return
      try {
        await this.$store.dispatch('getClientSettingsUser')
        const all = this.readServerPdfReaderSettings()
        all.byBookId[bookId] = {...all.byBookId[bookId], ...settings}
        const fileHash = String(this.book?.fileHash || '').trim()
        if (fileHash) all.byFileHash[fileHash] = {...all.byFileHash[fileHash], ...all.byBookId[bookId]}
        const update = {[CLIENT_SETTING.WEBUI_PDF_READER_SETTINGS]: {value: JSON.stringify(all)}} as Record<string, ClientSettingUserUpdateDto>
        await this.$komgaSettings.updateClientSettingUser(update)
        await this.$store.dispatch('getClientSettingsUser')
      } catch (e) {
        this.$debug('Unable to save PDF reader settings on server', e)
      }
    },
    reflowAnnotationsStorageKey(bookId: string, fileHash: string = ''): string {
      return fileHash
        ? `${REFLOW_ANNOTATIONS_STORAGE_PREFIX}${bookId}.${fileHash}`
        : `${REFLOW_ANNOTATIONS_STORAGE_PREFIX}${bookId}`
    },
    readLocalReflowAnnotations(bookId: string, fileHash: string): ReflowAnnotation[] {
      try {
        const merged: ReflowAnnotation[] = []
        const ids = new Set<string>()
        const keys = [this.reflowAnnotationsStorageKey(bookId), this.reflowAnnotationsStorageKey(bookId, fileHash)]
        keys.forEach(key => {
          normalizeReflowAnnotations(JSON.parse(window.localStorage.getItem(key) || '[]')).forEach(annotation => {
            if (!ids.has(annotation.id)) {
              ids.add(annotation.id)
              merged.push(annotation)
            }
          })
        })
        return merged
      } catch (e) {
        return []
      }
    },
    reflowAnnotationsVisibleStorageKey(bookId: string, fileHash: string): string {
      return `${REFLOW_ANNOTATIONS_VISIBLE_STORAGE_PREFIX}${bookId}.${fileHash}`
    },
    loadReflowAnnotationsVisible(bookId: string, fileHash: string) {
      if (!fileHash) return
      try {
        const saved = window.localStorage.getItem(this.reflowAnnotationsVisibleStorageKey(bookId, fileHash))
        if (saved !== null) this.reflowAnnotationsVisible = saved === 'true'
        this.reflowAnnotationsVisibleLoaded = true
      } catch (_) {
        this.reflowAnnotationsVisibleLoaded = true
      }
    },
    writeLocalReflowAnnotations(bookId: string, fileHash: string, annotations: ReflowAnnotation[]) {
      try {
        const serialized = JSON.stringify(annotations)
        window.localStorage.setItem(this.reflowAnnotationsStorageKey(bookId), serialized)
        if (fileHash) window.localStorage.setItem(this.reflowAnnotationsStorageKey(bookId, fileHash), serialized)
      } catch (e) {
        this.$debug('Unable to cache PDF reflow annotations locally', e)
      }
    },
    async loadReflowAnnotations(bookId: string) {
      const fileHash = String(this.book?.fileHash || '').trim()
      this.loadReflowAnnotationsVisible(bookId, fileHash)
      const local = this.readLocalReflowAnnotations(bookId, fileHash)
      if (local.length) this.reflowAnnotations = local
      if (!fileHash) return
      await this.$store.dispatch('getClientSettingsUser')
      if (this.bookId !== bookId) return
      const raw = this.$store.state.komgaSettings.clientSettingsUser[CLIENT_SETTING.WEBUI_PDF_REFLOW_ANNOTATIONS]?.value
      let store: BookFileSettingsStore<ReflowAnnotation[]> = {byBookId: {}, byFileHash: {}}
      try {
        store = normalizeBookFileSettingsStore(raw ? JSON.parse(raw) : {})
      } catch (e) {
        this.$debug('Unable to parse PDF reflow annotations', e)
      }
      const byBookId = normalizeReflowAnnotations(store.byBookId[bookId])
      const byFileHash = normalizeReflowAnnotations(store.byFileHash[fileHash])
      const server = byBookId.length > 0 ? byBookId : byFileHash
      const ids = new Set(server.map(annotation => annotation.id))
      const merged = [...server, ...local.filter(annotation => !ids.has(annotation.id))]
      this.reflowAnnotations = merged
      this.writeLocalReflowAnnotations(bookId, fileHash, merged)
      if (merged.length !== server.length || (!store.byBookId[bookId] && store.byFileHash[fileHash])) {
        store.byBookId[bookId] = merged
        store.byFileHash[fileHash] = merged
        await this.$komgaSettings.updateClientSettingUser({[CLIENT_SETTING.WEBUI_PDF_REFLOW_ANNOTATIONS]: {value: JSON.stringify(store)}})
        await this.$store.dispatch('getClientSettingsUser')
      }
    },
    saveReflowAnnotations(): Promise<void> {
      const bookId = this.bookId
      const fileHash = String(this.book?.fileHash || '').trim()
      if (!bookId) return Promise.resolve()
      const snapshot = normalizeReflowAnnotations(this.reflowAnnotations)
      if (fileHash) this.writeLocalReflowAnnotations(bookId, fileHash, snapshot)
      this.reflowAnnotationsSaveQueue = this.reflowAnnotationsSaveQueue.catch(() => undefined).then(async () => {
        await this.$store.dispatch('getClientSettingsUser')
        const raw = this.$store.state.komgaSettings.clientSettingsUser[CLIENT_SETTING.WEBUI_PDF_REFLOW_ANNOTATIONS]?.value
        const store = normalizeBookFileSettingsStore<ReflowAnnotation[]>(raw ? JSON.parse(raw) : {})
        store.byBookId[bookId] = snapshot
        if (fileHash) store.byFileHash[fileHash] = snapshot
        await this.$komgaSettings.updateClientSettingUser({[CLIENT_SETTING.WEBUI_PDF_REFLOW_ANNOTATIONS]: {value: JSON.stringify(store)}})
      })
      return this.reflowAnnotationsSaveQueue
    },
    setReflowAnnotationsVisible(value: boolean) {
      this.reflowAnnotationsVisible = value === true
      const fileHash = String(this.book?.fileHash || '').trim()
      if (this.reflowAnnotationsVisibleLoaded && this.bookId && fileHash) {
        try {
          window.localStorage.setItem(this.reflowAnnotationsVisibleStorageKey(this.bookId, fileHash), String(this.reflowAnnotationsVisible))
        } catch (_) {}
      }
      if (this.reflowAnnotationsVisible) this.reflowAnnotationsRestorePage = undefined
      this.reflowAnnotationEditMode = false
      if (!this.reflowAnnotationsVisible) this.reflowSelectedAnnotationId = ''
    },
    setReflowAnnotationEditMode(value: boolean) {
      this.reflowAnnotationEditMode = value === true
    },
    setReflowAnnotationTool(value: ReflowAnnotationType | 'select' | 'eraser') {
      if (value === 'line' || value === 'wavy' || value === 'curve' || value === 'text' || value === 'select' || value === 'eraser') this.reflowAnnotationTool = value
    },
    setReflowSelectedAnnotation(id: string) {
      this.reflowSelectedAnnotationId = id
    },
    jumpToReflowAnnotationPage(page: number) {
      if (Number.isFinite(page) && page >= 1 && page <= this.pagesCount) this.goTo(page)
    },
    addReflowAnnotation(annotation: ReflowAnnotation) {
      const existing = this.reflowAnnotations.some(item => item.id === annotation.id)
      this.reflowAnnotations = existing
        ? this.reflowAnnotations.map(item => item.id === annotation.id ? annotation : item)
        : [...this.reflowAnnotations, annotation]
      void this.saveReflowAnnotations()
    },
    removeReflowAnnotation(id: string) {
      this.reflowAnnotations = this.reflowAnnotations.filter(annotation => annotation.id !== id)
      if (this.reflowSelectedAnnotationId === id) this.reflowSelectedAnnotationId = ''
      void this.saveReflowAnnotations()
    },
    async syncPdfSettingsForBook(bookId: string) {
      const fileHash = String(this.book?.fileHash || '').trim()
      if (!fileHash) return
      await this.$store.dispatch('getClientSettingsUser')
      if (this.bookId !== bookId) return
      const updates = {} as Record<string, ClientSettingUserUpdateDto>
      const reflow = this.readServerReflowSettings()
      if (syncBookFileSettings(reflow, bookId, fileHash)) updates[CLIENT_SETTING.WEBUI_PDF_REFLOW_SETTINGS] = {value: JSON.stringify(reflow)}
      const image = this.readServerReaderImageSettings()
      if (syncBookFileSettings(image, bookId, fileHash)) updates[CLIENT_SETTING.WEBUI_READER_IMAGE_SETTINGS] = {value: JSON.stringify(image)}
      const mode = this.readServerPdfReaderSettings()
      if (syncBookFileSettings(mode, bookId, fileHash)) updates[CLIENT_SETTING.WEBUI_PDF_READER_SETTINGS] = {value: JSON.stringify(mode)}
      if (Object.keys(updates).length > 0) {
        await this.$komgaSettings.updateClientSettingUser(updates)
        await this.$store.dispatch('getClientSettingsUser')
      }
    },
    async loadReflowSettings(bookId: string = this.bookId) {
      if (!bookId) return
      this.loadingReflowSettings = true
      try {
        const defaults = defaultReflowSettings()
        let loaded = {} as Record<string, any>
        const localRaw = window.localStorage.getItem(this.reflowSettingsStorageKey(bookId))
        let loadedFromLocal = false
        let loadedFromServer = false
        if (localRaw) {
          try {
            loaded = JSON.parse(localRaw)
            loadedFromLocal = true
          } catch (e) {
            window.localStorage.removeItem(this.reflowSettingsStorageKey(bookId))
            this.$debug('Unable to parse local PDF reflow settings, loading server copy', e)
          }
        }
        if (!loadedFromLocal) {
          await this.$store.dispatch('getClientSettingsUser')
          if (this.reflowSettingsBookId !== bookId) return
          const serverSettingsStore = this.readServerReflowSettings()
          const fileHash = String(this.book?.fileHash || '').trim()
          const serverSettings = serverSettingsStore.byBookId[bookId]
            || (fileHash ? serverSettingsStore.byFileHash[fileHash] : undefined)
          if (serverSettings) {
            loaded = serverSettings
            loadedFromServer = true
          }
        }
        if (this.reflowSettingsBookId !== bookId) return
        this.reflowSettings = this.normalizedReflowSettings({...defaults, ...loaded})
        if (loadedFromServer) {
          try {
            window.localStorage.setItem(this.reflowSettingsStorageKey(bookId), JSON.stringify(this.reflowSettings))
          } catch (e) {
            this.$debug('Unable to cache server PDF reflow settings locally', e)
          }
        }
        if (loadedFromLocal) this.saveReflowSettingsServerDebounced?.(bookId, this.reflowSettings)
      } catch (e) {
        if (this.reflowSettingsBookId !== bookId) return
        this.reflowSettings = defaultReflowSettings()
        this.$debug('Unable to load PDF reflow settings', e)
      } finally {
        if (this.reflowSettingsBookId === bookId) this.$nextTick(() => this.loadingReflowSettings = false)
      }
    },
    saveReflowSettings() {
      if (!this.bookId) return
      const settings = this.normalizedReflowSettings(this.reflowSettings)
      try {
        window.localStorage.setItem(this.reflowSettingsStorageKey(), JSON.stringify(settings))
      } catch (e) {
        this.$debug('Unable to save PDF reflow settings', e)
      }
      this.saveReflowSettingsServerDebounced?.(this.bookId, settings)
    },
    async saveReflowSettingsServer(bookId: string = this.reflowSettingsBookId || this.bookId, settings: Record<string, any> = this.normalizedReflowSettings(this.reflowSettings)) {
      if (!bookId) return
      try {
        await this.$store.dispatch('getClientSettingsUser')
        const all = this.readServerReflowSettings()
        all.byBookId[bookId] = this.normalizedReflowSettings(settings)
        const fileHash = String(this.book?.fileHash || '').trim()
        if (fileHash) all.byFileHash[fileHash] = all.byBookId[bookId]
        const newSettings = {} as Record<string, ClientSettingUserUpdateDto>
        newSettings[CLIENT_SETTING.WEBUI_PDF_REFLOW_SETTINGS] = {
          value: JSON.stringify(all),
        }
        await this.$komgaSettings.updateClientSettingUser(newSettings)
        await this.$store.dispatch('getClientSettingsUser')
      } catch (e) {
        this.$debug('Unable to save PDF reflow settings on server', e)
      }
    },
    readServerReflowSettings(): BookFileSettingsStore<Record<string, any>> {
      try {
        const value = this.$store.state.komgaSettings.clientSettingsUser[CLIENT_SETTING.WEBUI_PDF_REFLOW_SETTINGS]?.value
        return normalizeBookFileSettingsStore(value ? JSON.parse(value) : {})
      } catch (e) {
        return {byBookId: {}, byFileHash: {}}
      }
    },
    normalizedReflowSettings(settings: Record<string, any>): object {
      return {
        processingMode: settings.processingMode === 'server' ? 'server' : 'local',
        autoCropBorder: typeof settings.autoCropBorder === 'boolean' ? settings.autoCropBorder : this.reflowSettings.autoCropBorder,
        textScale: this.clampReflowNumber(settings.textScale, 20, 200, this.reflowSettings.textScale),
        columnCount: Math.round(this.clampReflowNumber(settings.columnCount, 1, 4, this.reflowSettings.columnCount)),
        displayColumns: settings.displayColumns === '1' || settings.displayColumns === '2' ? settings.displayColumns : 'auto',
        skewCorrection: this.normalizedReflowSkewCorrection(settings.skewCorrection),
        autoSkewCorrection: settings.autoSkewCorrection === true,
        deskewUseCropRegion: settings.deskewUseCropRegion === true,
        threshold: this.clampReflowNumber(settings.threshold, 50, 230, this.reflowSettings.threshold),
        columnGap: this.clampReflowNumber(settings.columnGap, 5, 80, this.reflowSettings.columnGap),
        wordGap: this.clampReflowNumber(settings.wordGap, 1, 30, this.reflowSettings.wordGap),
        strokeStrength: Math.round(this.clampReflowNumber(settings.strokeStrength, 0.1, 3, this.reflowSettings.strokeStrength) * 10) / 10,
        contrastEnhancement: settings.contrastEnhancement !== false,
        matchBackground: settings.matchBackground === true,
        matchBackgroundMode: settings.matchBackgroundMode === 'original'
          ? 'original'
          : settings.matchBackgroundMode === 'monochrome' ? 'monochrome' : 'grayscale',
        optimizeBackground: settings.optimizeBackground === 'clean' || settings.optimizeBackground === 'normalize'
          ? settings.optimizeBackground
          : (settings.removeBackground === 'clean' || settings.removeBackground === 'normalize'
            ? settings.removeBackground
            : 'none'),
        removeBackground: settings.optimizeBackground === 'clean' || settings.optimizeBackground === 'normalize'
          ? settings.optimizeBackground
          : (settings.removeBackground === 'clean' || settings.removeBackground === 'normalize'
            ? settings.removeBackground
            : 'none'),
        removeWatermark: settings.removeWatermark === 'light' || settings.removeWatermark === 'color'
          ? settings.removeWatermark
          : 'none',
        imageQuality: this.normalizedReflowImageQuality(settings.imageQuality),
        algorithmMode: settings.algorithmMode === 'koreader' ? 'koreader' : 'original',
        blockSpacing: Math.round(this.clampReflowNumber(settings.blockSpacing, 0, 24, this.reflowSettings.blockSpacing)),
        verticalText: typeof settings.verticalText === 'boolean' ? settings.verticalText : this.reflowSettings.verticalText,
        verticalDirection: settings.verticalDirection === 'ltr' ? 'ltr' : 'rtl',
        formulaProtection: settings.formulaProtection === true,
        marginTop: this.clampReflowNumber(settings.marginTop, 0, 45, this.reflowSettings.marginTop),
        marginRight: this.clampReflowNumber(settings.marginRight, 0, 45, this.reflowSettings.marginRight),
        marginBottom: this.clampReflowNumber(settings.marginBottom, 0, 45, this.reflowSettings.marginBottom),
        marginLeft: this.clampReflowNumber(settings.marginLeft, 0, 45, this.reflowSettings.marginLeft),
        cropRoisByParity: this.normalizedReflowCropRois(settings.cropRoisByParity),
        manualImageRoisByPage: this.normalizedReflowManualImageRois(settings.manualImageRoisByPage),
        deskewAnalysisRoisByParity: this.normalizedReflowDeskewAnalysisRois(settings.deskewAnalysisRoisByParity),
        k2Settings: this.normalizedK2ReflowSettings(settings.k2Settings),
      }
    },
    normalizedK2ReflowSettings(settings: Record<string, any> = {}): Record<string, any> {
      settings = settings || {}
      return {
        textScale: this.clampReflowNumber(settings.textScale, 20, 160, this.reflowSettings.k2Settings.textScale),
        maxColumns: Math.round(this.clampReflowNumber(settings.maxColumns, 1, 4, this.reflowSettings.k2Settings.maxColumns)),
        threshold: this.clampReflowNumber(settings.threshold, 50, 230, this.reflowSettings.k2Settings.threshold),
        strokeStrength: Math.round(this.clampReflowNumber(settings.strokeStrength, 0, 3, this.reflowSettings.k2Settings.strokeStrength) * 10) / 10,
        contrastEnhancement: settings.contrastEnhancement !== false,
        matchBackground: settings.matchBackground === true,
        matchBackgroundMode: settings.matchBackgroundMode === 'original'
          ? 'original'
          : settings.matchBackgroundMode === 'monochrome' ? 'monochrome' : 'grayscale',
        optimizeBackground: settings.optimizeBackground === 'clean' || settings.optimizeBackground === 'normalize'
          ? settings.optimizeBackground
          : (settings.removeBackground === 'clean' || settings.removeBackground === 'normalize'
            ? settings.removeBackground
            : 'none'),
        removeBackground: settings.optimizeBackground === 'clean' || settings.optimizeBackground === 'normalize'
          ? settings.optimizeBackground
          : (settings.removeBackground === 'clean' || settings.removeBackground === 'normalize'
            ? settings.removeBackground
            : 'none'),
        removeWatermark: settings.removeWatermark === 'light' || settings.removeWatermark === 'color'
          ? settings.removeWatermark
          : 'none',
        wordGap: Math.round(this.clampReflowNumber(settings.wordGap, 1, 30, this.reflowSettings.k2Settings.wordGap)),
        outputPadding: Math.round(this.clampReflowNumber(settings.outputPadding, 0, 48, this.reflowSettings.k2Settings.outputPadding)),
        formulaProtection: settings.formulaProtection === true,
      }
    },
    normalizedReflowCropRois(cropRoisByParity: any): Record<string, any> {
      const regionCount = this.normalizedReflowCropRegionCount(cropRoisByParity?.regionCount)
      const odd = this.normalizedReflowCropRegionRois(cropRoisByParity, 'odd')
      const even = this.normalizedReflowCropRegionRois(cropRoisByParity, 'even')
      const oddExplicit = this.normalizedReflowCropRegionExplicit(cropRoisByParity, 'odd', odd)
      const evenExplicit = this.normalizedReflowCropRegionExplicit(cropRoisByParity, 'even', even)
      return {
        regionCount,
        odd: odd[0],
        even: even[0],
        regions: {
          odd,
          even,
        },
        explicit: {
          odd: oddExplicit[0],
          even: evenExplicit[0],
        },
        explicitRegions: {
          odd: oddExplicit,
          even: evenExplicit,
        },
      }
    },
    normalizedReflowCropRegionCount(value: any): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 2
      return Math.max(1, Math.min(MAX_REFLOW_CROP_REGIONS, Math.round(numberValue)))
    },
    normalizedReflowCropRegionRois(cropRoisByParity: any, parity: 'odd' | 'even'): Array<object | null> {
      const regions = cropRoisByParity?.regions?.[parity] || []
      return Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) =>
        this.normalizedReflowCropRoi(regions[index]) || (index === 0 ? this.normalizedReflowCropRoi(cropRoisByParity?.[parity]) : null),
      )
    },
    normalizedReflowCropRegionExplicit(cropRoisByParity: any, parity: 'odd' | 'even', regions: Array<object | null>): boolean[] {
      const explicit = cropRoisByParity?.explicit || {}
      const explicitRegions = cropRoisByParity?.explicitRegions?.[parity] || []
      return Array.from({length: MAX_REFLOW_CROP_REGIONS}, (_, index) => {
        if (!regions[index]) return false
        if (index === 0) return (explicitRegions[0] ?? explicit[parity]) !== false
        return explicitRegions[index] !== false
      })
    },
    normalizedReflowCropRoi(roi: any): object | null {
      if (!roi) return null
      const x = Number(roi.x)
      const y = Number(roi.y)
      const w = Number(roi.w)
      const h = Number(roi.h)
      if (![x, y, w, h].every(Number.isFinite) || w <= 15 || h <= 15) return null
      return {x, y, w, h}
    },
    normalizedReflowManualImageRois(manualImageRoisByPage: any): Record<string, any> {
      const regionCount = this.normalizedReflowCropRegionCount(manualImageRoisByPage?.regionCount)
      const pages = {} as Record<string, Array<object | null>>
      const sourcePages = manualImageRoisByPage?.pages || {}
      Object.keys(sourcePages).forEach(page => {
        const regions = Array.isArray(sourcePages[page]) ? sourcePages[page] : []
        const normalized = Array.from({length: regionCount}, (_, index) => this.normalizedReflowCropRoi(regions[index]))
        if (normalized.some(Boolean)) pages[String(page)] = normalized
      })
      return {
        regionCount,
        pages,
      }
    },
    normalizedReflowDeskewAnalysisRois(deskewAnalysisRoisByParity: any): Record<string, object | null> {
      return {
        odd: this.normalizedReflowCropRoi(deskewAnalysisRoisByParity?.odd),
        even: this.normalizedReflowCropRoi(deskewAnalysisRoisByParity?.even),
      }
    },
    normalizedReflowSkewCorrection(value: any): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return 0
      return Math.round(this.clampReflowNumber(numberValue, -10, 10, 0) * 2) / 2
    },
    normalizedReflowImageQuality(value: any): number {
      const quality = Math.round(this.clampReflowNumber(value, 40, 90, 80) / 10) * 10
      return [90, 80, 70, 60, 50, 40].includes(quality) ? quality : 80
    },
    clampReflowNumber(value: any, min: number, max: number, fallback: number): number {
      const numberValue = Number(value)
      if (!Number.isFinite(numberValue)) return fallback
      return Math.max(min, Math.min(max, numberValue))
    },
    toggleReflowMode() {
      if (!this.isPdf) return

      if (this.reflowMode) {
        this.exitReflowMode()
        return
      }

      if (this.reflowSetupMode) {
        this.startReflowMode()
        return
      }

      this.openReflowSetupMode()
    },
    openReflowSetupMode() {
      if (!this.isPdf) return

      this.resetReflowTransferSession()
      this.reflowRootPage = this.page
      this.reflowSetupMode = true
      this.reflowMode = false
      this.k2ReflowMode = false
      this.savePdfMode()
      this.reflowStartAtEnd = false
      this.reflowCropMode = false
      this.clearReflowPrefetch()
      this.$nextTick(() => this.scrollToPageEdge('top'))
    },
    startReflowMode() {
      if (!this.isPdf) return

      if (!this.reflowSetupMode) this.resetReflowTransferSession()
      this.reflowRootPage = this.page
      this.reflowSetupMode = false
      this.reflowMode = true
      this.k2ReflowMode = false
      this.savePdfMode()
      this.reflowStartAtEnd = false
      this.reflowCropMode = false
      this.clearReflowPrefetch()
      this.scheduleNextReflowPrefetch(true)
      this.$nextTick(() => this.scrollToPageEdge('top'))
    },
    setReflowEnabled(enabled: boolean) {
      if (enabled === true) {
        if (!this.reflowEnabled) this.openReflowSetupMode()
      } else {
        this.exitReflowMode()
      }
    },
    async exitReflowMode() {
      await this.saveReflowAnnotations()
      this.reflowRootPage = this.page
      this.reflowSetupMode = false
      this.reflowMode = false
      this.reflowCropMode = false
      this.reflowStartAtEnd = false
      this.savePdfMode()
      this.clearReflowPrefetch()
      this.$nextTick(() => this.scrollToPageEdge('top'))
    },
    toggleK2ReflowMode() {
      if (!this.isPdf) return

      if (this.k2ReflowMode) {
        this.exitK2ReflowMode()
        return
      }

      this.resetReflowTransferSession()
      this.k2ReflowMode = true
      this.reflowSetupMode = false
      this.reflowMode = false
      this.savePdfMode()
      this.reflowCropMode = false
      this.reflowStartAtEnd = false
      this.k2ReflowStartAtEnd = false
      this.clearReflowPrefetch()
      this.$nextTick(() => this.scrollToPageEdge('top'))
    },
    exitK2ReflowMode() {
      this.k2ReflowMode = false
      this.savePdfMode()
      this.reflowCropMode = false
      this.$nextTick(() => this.scrollToPageEdge('top'))
    },
    exitAllReflowModes() {
      this.reflowSetupMode = false
      this.reflowMode = false
      this.k2ReflowMode = false
      this.reflowCropMode = false
      this.reflowStartAtEnd = false
      this.clearReflowPrefetch()
      this.savePdfMode()
    },
    collapseActiveReflowControls(): boolean {
      const reflow = (this.k2ReflowMode ? this.$refs.k2ReflowedPage : this.$refs.reflowedPage) as any
      return reflow?.collapseControls?.() === true
    },
    handleReflowReaderClick(event: MouseEvent) {
      const target = event.target as Element | null
      const reader = event.currentTarget as HTMLElement
      if (!target || this.reflowCropMode || this.reflowSetupMode) return
      if (target.closest('.reflow-controls, .reflow-annotation-toolbar, .reflow-annotation-layer, .k2-controls, .reflow-measure-wrapper, .k2-measure-output, .reflow-prefetch')) return
      if (target.closest('button, a, input, select, textarea')) return
      if (this.reflowAnnotationsVisible && this.reflowAnnotationEditMode) return

      event.preventDefault()
      event.stopPropagation()
      if (this.magnifierActive || this.reflowImagePreviewSrc) return
      const image = this.reflowImageAtPoint(reader, target, event.clientX, event.clientY)
      if (image) {
        this.openReflowImagePreview(image.currentSrc || image.src)
        return
      }
      if (this.collapseActiveReflowControls()) return

      const bounds = reader.getBoundingClientRect()
      const position = this.landscapeDisplay
        ? (event.clientY - bounds.top) / bounds.height
        : (event.clientX - bounds.left) / bounds.width
      if (position < 0.3) this.activeReflowNavigateLeftSide()
      else if (position > 0.7) this.activeReflowNavigateRightSide()
      else this.toggleToolbars()
    },
    reflowImageAtPoint(
      reader: HTMLElement,
      target: Element,
      clientX: number,
      clientY: number,
    ): HTMLImageElement | null {
      const direct = target.closest('img.reflow-image-block, img.k2-image, img[data-reader-magnifiable="true"]')
      if (direct) return direct as HTMLImageElement
      const images = Array.from(reader.querySelectorAll<HTMLImageElement>('img.reflow-image-block, img.k2-image, img[data-reader-magnifiable="true"]'))
      for (const image of images) {
        if (image.closest('.reflow-measure-wrapper, .k2-measure-output, .reflow-prefetch')) continue
        const bounds = image.getBoundingClientRect()
        if (bounds.width <= 0 || bounds.height <= 0) continue
        if (clientX >= bounds.left && clientX <= bounds.right && clientY >= bounds.top && clientY <= bounds.bottom) {
          return image
        }
      }
      return null
    },
    activeReflowNavigateLeftSide() {
      this.pagedLeftNavigationAction === PagedNavigationAction.NEXT
        ? this.activeReflowNextPage()
        : this.activeReflowPreviousPage()
    },
    activeReflowNavigateRightSide() {
      this.pagedLeftNavigationAction === PagedNavigationAction.NEXT
        ? this.activeReflowPreviousPage()
        : this.activeReflowNextPage()
    },
    k2PreviousPage() {
      const reflow = this.$refs.k2ReflowedPage as any
      reflow?.previousPage?.()
    },
    k2NextPage() {
      const reflow = this.$refs.k2ReflowedPage as any
      reflow?.nextPage?.()
    },
    activeReflowPreviousPage() {
      this.k2ReflowMode ? this.k2PreviousPage() : this.reflowPreviousPage()
    },
    activeReflowNextPage() {
      this.k2ReflowMode ? this.k2NextPage() : this.reflowNextPage()
    },
    reflowTouchEnabled(): boolean {
      if (this.landscapeDisplay || this.normalizedReaderRotation(this.readerRotation) !== 0) {
        return false
      }
      return (this.reflowMode || this.k2ReflowMode) && this.readerSwipeEnabled && !this.reflowCropMode
    },
    reflowSwipeLeft() {
      if (!this.reflowTouchEnabled() || this.readingDirection === ReadingDirection.VERTICAL) return
      this.activeReflowNavigateRightSide()
    },
    reflowSwipeRight() {
      if (!this.reflowTouchEnabled() || this.readingDirection === ReadingDirection.VERTICAL) return
      this.activeReflowNavigateLeftSide()
    },
    reflowSwipeUp() {
      if (!this.reflowTouchEnabled() || this.readingDirection !== ReadingDirection.VERTICAL) return
      this.activeReflowNextPage()
    },
    reflowSwipeDown() {
      if (!this.reflowTouchEnabled() || this.readingDirection !== ReadingDirection.VERTICAL) return
      this.activeReflowPreviousPage()
    },
    k2SourcePreviousPage() {
      if (this.page > 1) {
        this.k2ReflowStartAtEnd = true
        this.goTo(this.page - 1)
      } else {
        this.jumpToPrevious()
      }
    },
    k2SourceNextPage() {
      if (this.page < this.pagesCount) {
        this.k2ReflowStartAtEnd = false
        this.goTo(this.page + 1)
      } else {
        this.jumpToNext()
      }
    },
    setReflowTextScale(textScale: number) {
      this.reflowSettings.textScale = textScale
    },
    setReflowProcessingMode(processingMode: string) {
      this.reflowSettings.processingMode = processingMode === 'server' ? 'server' : 'local'
    },
    setReflowDisplayColumns(displayColumns: string) {
      this.reflowSettings.displayColumns = displayColumns === '1' || displayColumns === '2' ? displayColumns : 'auto'
    },
    setReflowColumnCount(columnCount: number) {
      this.reflowSettings.columnCount = Math.round(Math.max(1, Math.min(4, columnCount)))
    },
    setReflowSkewCorrection(skewCorrection: number) {
      this.reflowSettings.skewCorrection = this.normalizedReflowSkewCorrection(skewCorrection)
    },
    setReflowAutoSkewCorrection(autoSkewCorrection: boolean) {
      this.reflowSettings.autoSkewCorrection = autoSkewCorrection === true
    },
    setReflowDeskewUseCropRegion(deskewUseCropRegion: boolean) {
      this.reflowSettings.deskewUseCropRegion = deskewUseCropRegion === true
    },
    setReflowVerticalText(verticalText: boolean) {
      this.reflowSettings.verticalText = verticalText
    },
    setReflowVerticalDirection(verticalDirection: string) {
      this.reflowSettings.verticalDirection = verticalDirection === 'ltr' ? 'ltr' : 'rtl'
    },
    setReflowStrokeStrength(strokeStrength: number) {
      this.reflowSettings.strokeStrength = Math.round(Math.max(0.1, Math.min(3, strokeStrength)) * 10) / 10
    },
    setReflowImageQuality(imageQuality: number) {
      this.reflowSettings.imageQuality = this.normalizedReflowImageQuality(imageQuality)
    },
    setReflowAlgorithmMode(algorithmMode: string) {
      this.reflowSettings.algorithmMode = algorithmMode === 'koreader' ? 'koreader' : 'original'
    },
    setReflowFormulaProtection(formulaProtection: boolean) {
      this.reflowSettings.formulaProtection = formulaProtection === true
      if (this.reflowSettings.k2Settings) {
        this.reflowSettings.k2Settings.formulaProtection = formulaProtection === true
      }
    },
    setReflowContrastEnhancement(contrastEnhancement: boolean) {
      this.reflowSettings.contrastEnhancement = contrastEnhancement !== false
    },
    setReflowMatchBackground(matchBackground: boolean) {
      this.reflowSettings.matchBackground = matchBackground === true
    },
    setReflowMatchBackgroundMode(matchBackgroundMode: string) {
      this.reflowSettings.matchBackgroundMode = matchBackgroundMode === 'original'
        ? 'original'
        : matchBackgroundMode === 'monochrome' ? 'monochrome' : 'grayscale'
    },
    setReflowOptimizeBackground(optimizeBackground: string) {
      const mode = optimizeBackground === 'clean' || optimizeBackground === 'normalize'
        ? optimizeBackground
        : 'none'
      this.reflowSettings.optimizeBackground = mode
      this.reflowSettings.removeBackground = mode
      if (this.reflowSettings.k2Settings) {
        this.reflowSettings.k2Settings.optimizeBackground = mode
        this.reflowSettings.k2Settings.removeBackground = mode
      }
    },
    setReflowRemoveBackground(removeBackground: string) {
      this.setReflowOptimizeBackground(removeBackground)
    },
    setReflowRemoveWatermark(removeWatermark: string) {
      const mode = removeWatermark === 'light' || removeWatermark === 'color'
        ? removeWatermark
        : 'none'
      this.reflowSettings.removeWatermark = mode
      if (this.reflowSettings.k2Settings) this.reflowSettings.k2Settings.removeWatermark = mode
    },
    setReflowBlockSpacing(blockSpacing: number) {
      this.reflowSettings.blockSpacing = Math.max(0, Math.min(24, Math.round(blockSpacing)))
    },
    setReflowCropMode(cropMode: boolean) {
      this.reflowCropMode = cropMode
      if (cropMode) {
        this.showToolbars = false
        this.clearReflowPrefetch()
      }
    },
    setReflowCropRois(cropRoisByParity: Record<string, any>) {
      const normalized = this.normalizedReflowCropRois(cropRoisByParity)
      this.$set(this.reflowSettings.cropRoisByParity, 'regionCount', normalized.regionCount)
      this.$set(this.reflowSettings.cropRoisByParity, 'odd', normalized.odd)
      this.$set(this.reflowSettings.cropRoisByParity, 'even', normalized.even)
      this.$set(this.reflowSettings.cropRoisByParity, 'regions', normalized.regions)
      this.$set(this.reflowSettings.cropRoisByParity, 'explicit', normalized.explicit)
      this.$set(this.reflowSettings.cropRoisByParity, 'explicitRegions', normalized.explicitRegions)
      this.clearReflowPrefetch()
    },
    setReflowManualImageRois(manualImageRoisByPage: Record<string, any>) {
      const normalized = this.normalizedReflowManualImageRois(manualImageRoisByPage)
      this.$set(this.reflowSettings, 'manualImageRoisByPage', normalized)
      this.clearReflowPrefetch()
    },
    setReflowDeskewAnalysisRois(deskewAnalysisRoisByParity: Record<string, any>) {
      const normalized = this.normalizedReflowDeskewAnalysisRois(deskewAnalysisRoisByParity)
      this.$set(this.reflowSettings, 'deskewAnalysisRoisByParity', normalized)
      this.clearReflowPrefetch()
    },
    setK2ReflowSettings(settings: Record<string, any>) {
      const normalized = this.normalizedK2ReflowSettings(settings)
      Object.keys(normalized).forEach(key => {
        this.$set(this.reflowSettings.k2Settings, key, normalized[key])
      })
      if (normalized.optimizeBackground) {
        this.reflowSettings.optimizeBackground = normalized.optimizeBackground
        this.reflowSettings.removeBackground = normalized.optimizeBackground
      } else if (normalized.removeBackground) {
        this.reflowSettings.optimizeBackground = normalized.removeBackground
        this.reflowSettings.removeBackground = normalized.removeBackground
      }
      if (normalized.removeWatermark) this.reflowSettings.removeWatermark = normalized.removeWatermark
      if (typeof normalized.formulaProtection === 'boolean') {
        this.reflowSettings.formulaProtection = normalized.formulaProtection
      }
    },
    cachedReflowEntry(page: PageDtoWithUrl | undefined): any {
      if (!page || this.reflowCropMode) return undefined
      const key = this.reflowCacheEntryKey(page.number, this.reflowCacheKey)
      const entry = this.reflowCache[key]
      if (entry && !Array.isArray(entry)) {
        entry.lastAccessed = Date.now()
      }
      return entry
    },
    cachedReflowItems(page: PageDtoWithUrl | undefined): any[] | undefined {
      const entry = this.cachedReflowEntry(page)
      if (Array.isArray(entry)) return entry
      return entry?.items
    },
    cachedReflowBackground(page: PageDtoWithUrl | undefined): string {
      const entry = this.cachedReflowEntry(page)
      return Array.isArray(entry) ? '' : entry?.pageBackground || ''
    },
    cachedReflowTextureUrl(page: PageDtoWithUrl | undefined): string {
      const entry = this.cachedReflowEntry(page)
      return Array.isArray(entry) ? '' : entry?.pageTextureUrl || ''
    },
    cachedReflowTextureBlob(page: PageDtoWithUrl | undefined): Blob | undefined {
      const entry = this.cachedReflowEntry(page)
      return Array.isArray(entry) ? undefined : entry?.pageTextureBlob
    },
    cachedReflowWorkWidth(page: PageDtoWithUrl | undefined): number | undefined {
      const entry = this.cachedReflowEntry(page)
      return Array.isArray(entry) ? undefined : entry?.workWidth
    },
    cachedReflowWorkHeight(page: PageDtoWithUrl | undefined): number | undefined {
      const entry = this.cachedReflowEntry(page)
      return Array.isArray(entry) ? undefined : entry?.workHeight
    },
    cachedReflowTransferStats(page: PageDtoWithUrl | undefined): any {
      const entry = this.cachedReflowEntry(page)
      return Array.isArray(entry) ? undefined : entry?.transferStats
    },
    cacheReflowPage(payload: {
      pageNumber: number,
      cacheKey: string,
      items: any[],
      pageBackground?: string,
      pageTextureUrl?: string,
      pageTextureBlob?: Blob,
      workWidth?: number,
      workHeight?: number,
      transferStats?: any,
      networkTransferBytes?: number,
    }) {
      this.recordReflowTransfer(payload.networkTransferBytes)
      if (payload.cacheKey !== this.reflowCacheKey) return
      const wasPrefetched = this.reflowPrefetchPages.includes(payload.pageNumber)
      if (wasPrefetched) this.reflowPrefetchPages = []
      this.$set(this.reflowCache, this.reflowCacheEntryKey(payload.pageNumber, payload.cacheKey), {
        items: payload.items,
        pageBackground: payload.pageBackground || '',
        pageTextureBlob: payload.pageTextureBlob,
        pageTextureUrl: undefined,
        workWidth: payload.workWidth,
        workHeight: payload.workHeight,
        transferStats: payload.transferStats,
        lastAccessed: Date.now(),
      })
      this.pruneReflowCache()
      if (payload.pageNumber === this.reflowRootPage || payload.pageNumber === this.page || wasPrefetched) {
        this.scheduleNextReflowPrefetch(true)
      }
    },
    reflowPageUrl(page: PageDtoWithUrl | undefined): string {
      if (!page) return ''
      return bookPageReflowUrl(this.bookId, page.number)
    },
    cacheCurrentReflowPage() {
      const reflow = this.$refs.reflowedPage as any
      const payload = reflow?.currentCachePayload?.()
      if (payload) this.cacheReflowPage(payload)
    },
    reflowCacheEntryKey(pageNumber: number, cacheKey: string): string {
      return `${pageNumber}|${cacheKey}`
    },
    clearReflowCacheForPage(pageNumber: number) {
      Object.keys(this.reflowCache).forEach(key => {
        const separator = key.indexOf('|')
        const cachedPageNumber = Number(key.substring(0, separator))
        if (cachedPageNumber === pageNumber) this.$delete(this.reflowCache, key)
      })
    },
    resetReflowTransferSession() {
      this.reflowSessionTransferBytes = 0
      this.reflowSessionResponseTransferBytes = 0
      this.reflowSessionOriginalTransferBytes = 0
      this.reflowSessionTransferPages = {}
    },
    recordReflowTransfer(transferBytes: number | undefined) {
      if (transferBytes === undefined) return
      const bytes = Number(transferBytes)
      if (Number.isFinite(bytes) && bytes > 0) {
        const roundedBytes = Math.round(bytes)
        this.reflowSessionResponseTransferBytes += roundedBytes
        this.reflowSessionTransferBytes += roundedBytes
      }
    },
    recordReflowAssetTransfer(payload: {requestId?: string, transferBytes?: number}) {
      const requestId = String(payload?.requestId || '')
      const bytes = Number(payload?.transferBytes)
      if (!requestId || !Number.isFinite(bytes) || bytes <= 0) return
      const transferKey = `asset|${requestId}`
      if (this.reflowSessionTransferPages[transferKey]) return
      this.$set(this.reflowSessionTransferPages, transferKey, true)
      const roundedBytes = Math.round(bytes)
      this.reflowSessionOriginalTransferBytes += roundedBytes
      this.reflowSessionTransferBytes += roundedBytes
    },
    async clearCurrentBookReflowCache() {
      if (!this.bookId) return
      this.clearReflowPrefetch()
      this.reflowPrefetchPages = []
      this.reflowCache = {}
      this.resetReflowTransferSession()
      try {
        await this.$komgaBooks.clearReflowCache(this.bookId)
      } catch (_) {
      }
      this.forceCurrentReflow()
    },
    forceCurrentReflow(pageNumber?: number) {
      this.clearReflowPrefetch()
      this.reflowPrefetchPages = []
      const targetPage = Math.max(1, Math.min(this.pagesCount, Math.round(Number(pageNumber) || this.page)))
      this.reflowRootPage = targetPage
      if (this.page !== targetPage) this.page = targetPage
      this.reflowStartAtEnd = false
      if (targetPage) this.clearReflowCacheForPage(targetPage)
      this.$nextTick(() => {
        const reflow = this.$refs.reflowedPage as any
        reflow?.forceReflow?.()
      })
    },
    pruneReflowCache() {
      const currentKeys: string[] = []
      Object.keys(this.reflowCache).forEach(key => {
        const separator = key.indexOf('|')
        const cacheKey = key.substring(separator + 1)
        if (cacheKey !== this.reflowCacheKey) {
          this.$delete(this.reflowCache, key)
        } else {
          currentKeys.push(key)
        }
      })

      const firstRetainedPage = Math.max(1, Math.min(this.reflowRootPage, this.page) - REFLOW_CACHE_BEHIND_COUNT)
      const lastRetainedPage = Math.min(
        this.pagesCount,
        Math.max(
          this.reflowRootPage + REFLOW_CONTINUATION_COUNT,
          this.page + this.reflowPrefetchAhead,
        ),
      )

      if (currentKeys.length > MAX_REFLOW_CACHE_ENTRIES) {
        const evictableEntries = currentKeys
          .map(key => {
            const separator = key.indexOf('|')
            const pageNumber = Number(key.substring(0, separator))
            const entry = this.reflowCache[key]
            const inActiveWindow = pageNumber >= firstRetainedPage && pageNumber <= lastRetainedPage
            return {
              key,
              pageNumber,
              inActiveWindow,
              lastAccessed: Number(entry?.lastAccessed) || 0,
            }
          })
          .filter(item => !item.inActiveWindow)
          .sort((a, b) => a.lastAccessed - b.lastAccessed)

        const excessCount = currentKeys.length - MAX_REFLOW_CACHE_ENTRIES
        for (let i = 0; i < excessCount && i < evictableEntries.length; i++) {
          this.$delete(this.reflowCache, evictableEntries[i].key)
        }
      }
    },
    clearReflowPrefetch() {
      if (this.reflowPrefetchTimer !== undefined) {
        window.clearTimeout(this.reflowPrefetchTimer)
        this.reflowPrefetchTimer = undefined
      }
      this.reflowPrefetchPages = []
    },
    scheduleNextReflowPrefetch(immediate: boolean = false) {
      if (this.reflowPrefetchTimer !== undefined) {
        window.clearTimeout(this.reflowPrefetchTimer)
        this.reflowPrefetchTimer = undefined
      }
      if (this.reflowCropMode || this.showSettings || this.reflowPrefetchAhead <= 0) {
        this.reflowPrefetchPages = []
        return
      }
      const sourcePage = this.page
      const pageNumbers =
        reflowPrefetchPageNumbers(
          sourcePage,
          this.pagesCount,
          0,
          this.reflowPrefetchAhead,
        )
          .filter(pageNumber => !this.cachedReflowItems(this.pages[pageNumber - 1]))
      if (pageNumbers.length === 0) {
        this.reflowPrefetchPages = []
        return
      }

      const nextPage = pageNumbers[0]
      if (nextPage === undefined) {
        this.reflowPrefetchPages = []
        return
      }

      const currentPageDone = !!this.cachedReflowItems(this.pages[sourcePage - 1])
      if (!currentPageDone) {
        this.reflowPrefetchPages = []
        return
      }

      const startPrefetch = () => {
        this.reflowPrefetchTimer = undefined
        if (this.page !== sourcePage || this.reflowCropMode) return
        const pending = pageNumbers.filter(pageNumber => !this.cachedReflowItems(this.pages[pageNumber - 1]))
        if (pending.length === 0) {
          this.reflowPrefetchPages = []
          this.scheduleNextReflowPrefetch(true)
          return
        }
        // one reflow per available core keeps several pages rendering in parallel
        const serverMode = !!(this.reflowSettings && this.reflowSettings.processingMode === 'server')
        this.reflowPrefetchPages = pending.slice(0, reflowPrefetchConcurrency(serverMode))
      }

      if (immediate) {
        this.$nextTick(() => {
          if (this.page === sourcePage) startPrefetch()
        })
      } else {
        this.reflowPrefetchTimer = window.setTimeout(startPrefetch, REFLOW_PREFETCH_DELAY_MS)
      }
    },
    setReflowVisiblePage(pageNumber: number) {
      const normalized = Math.max(1, Math.min(this.pagesCount, Math.round(Number(pageNumber) || this.page)))
      if (normalized === this.page) return
      this.page = normalized
    },
    reflowPreviousPage() {
      const reflow = this.$refs.reflowedPage as any
      reflow?.previousPage?.()
    },
    reflowNextPage() {
      const reflow = this.$refs.reflowedPage as any
      reflow?.nextPage?.()
    },
    reflowSourcePreviousPage() {
      this.cacheCurrentReflowPage()
      if (this.page > 1) {
        this.reflowStartAtEnd = true
        this.goTo(this.page - 1)
      } else {
        this.jumpToPrevious()
      }
    },
    reflowSourceNextPage() {
      this.cacheCurrentReflowPage()
      if (this.page < this.pagesCount) {
        this.reflowStartAtEnd = false
        this.goTo(this.page + 1)
      } else {
        this.jumpToNext()
      }
    },
    scrollToPageEdge(position: 'top' | 'bottom') {
      if (isStickyMobileReaderActive()) return
      const scroll = () => {
        const scrollingElement = document.scrollingElement || document.documentElement
        const top = position === 'bottom' ? scrollingElement.scrollHeight : 0
        window.scrollTo({top, left: 0, behavior: 'auto'})
        scrollingElement.scrollTop = top
        document.documentElement.scrollTop = position === 'bottom' ? document.documentElement.scrollHeight : 0
        document.body.scrollTop = position === 'bottom' ? document.body.scrollHeight : 0
      }
      this.$nextTick(() => {
        scroll()
        window.requestAnimationFrame(scroll)
        window.setTimeout(scroll, 100)
      })
    },
    updateViewportMetrics() {
      const vv = typeof window !== 'undefined' ? window.visualViewport : undefined
      const vvScale = vv?.scale && vv.scale > 1.01 ? vv.scale : 1
      const width = (vv?.width ? vv.width * vvScale : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientWidth)
        || (typeof window !== 'undefined' ? window.innerWidth : 0)
        || 0
      const height = (vv?.height ? vv.height * vvScale : 0)
        || (typeof window !== 'undefined' ? window.innerHeight : 0)
        || (typeof document !== 'undefined' && document.documentElement?.clientHeight)
        || 0
      const flooredHeight = Math.floor(height)
      const prevHeight = Number(this.lastMobileViewportHeight) || 0
      this.viewportWidth = Math.floor(width)
      this.viewportHeight = flooredHeight
      this.lastMobileViewportHeight = flooredHeight

      if (!this.continuousReader && isMobileReaderViewport() && prevHeight > 0 && flooredHeight < prevHeight - 20) {
        const scroller = (document.scrollingElement || document.documentElement) as HTMLElement | null
        if (scroller) {
          const maxScroll = scroller.scrollHeight - scroller.clientHeight
          if (maxScroll >= 240 && scroller.scrollTop > maxScroll - 140) {
            window.scrollTo({top: 0, left: 0, behavior: 'auto'})
          }
        }
      }
    },
    async toggleLandscapeDisplay() {
      this.landscapeDisplay = !this.landscapeDisplay
      this.updateViewportMetrics?.()
      window.scrollTo(0, 0)
    },
    closeDialog() {
      if (this.showExplorer) {
        this.showExplorer = false
        return
      }
      if (this.showPdfToc) {
        this.showPdfToc = false
        return
      }
      if (this.showSettings) {
        this.showSettings = false
        return
      }
      if (this.showToolbars) {
        this.showToolbars = false
        return
      }
      this.closeBook()
    },
    sendNotificationReadingDirection(fromMetadata: boolean) {
      this.notificationReadingDirection.fromMetadata = fromMetadata
      this.notificationReadingDirection.enabled = true
    },
    sendNotification(message: string, timeout: number = 4000) {
      this.notification.timeout = timeout
      this.notification.message = message
      this.notification.enabled = true
    },
    markProgress: debounce(function (this: any, page: number) {
      if (!this.incognito) {
        this.$komgaBooks.updateReadProgress(this.bookId, {page: page})
      }
    }, 50),
    openReflowImagePreview(src: string) {
      this.reflowImagePreviewSrc = src
    },
    closeReflowImagePreview() {
      this.reflowImagePreviewSrc = ''
    },
    toggleMagnifier() {
      this.magnifierActive = !this.magnifierActive
      this.magnifierDiameterDialog = false
    },
    startMagnifierPress() {
      this.cancelMagnifierPress()
      this.magnifierLongPressTriggered = false
      this.magnifierPressTimer = window.setTimeout(() => {
        this.magnifierLongPressTriggered = true
        this.openMagnifierSettings()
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
      this.toggleMagnifier()
    },
    openMagnifierSettings() {
      this.magnifierDiameterDraft = this.magnifierDiameter
      this.magnifierMagnificationDraft = this.magnifierMagnification
      this.magnifierDiameterDialog = true
    },
    applyMagnifierSettings() {
      this.setMagnifierDiameter(this.magnifierDiameterDraft)
      this.setMagnifierMagnification(this.magnifierMagnificationDraft)
      this.magnifierDiameterDialog = false
      this.magnifierActive = true
    },
    activateMagnifier(diameter: number) {
      if (!MAGNIFIER_DIAMETER_OPTIONS.some(option => option.value === Number(diameter))) return
      this.setMagnifierDiameter(diameter)
      this.magnifierDiameterDialog = false
      this.magnifierActive = true
    },
    loadReflowPrefetchAhead() {
      try {
        const saved = Number(window.localStorage.getItem(REFLOW_PREFETCH_STORAGE_KEY))
        if (Number.isFinite(saved) && saved >= 0 && saved <= REFLOW_PREFETCH_MAX_AHEAD) {
          this.reflowPrefetchAhead = Math.round(saved)
        }
      } catch (_) {
        this.reflowPrefetchAhead = REFLOW_PREFETCH_AHEAD_COUNT
      }
    },
    setReflowPrefetchAhead(value: number) {
      const count = Number(value)
      if (!Number.isFinite(count)) return
      this.reflowPrefetchAhead = Math.max(0, Math.min(REFLOW_PREFETCH_MAX_AHEAD, Math.round(count)))
      try {
        window.localStorage.setItem(REFLOW_PREFETCH_STORAGE_KEY, String(this.reflowPrefetchAhead))
      } catch (_) {
        // Keeps the value for this session only.
      }
      this.reflowCache = {...this.reflowCache}
      this.scheduleNextReflowPrefetch(true)
    },
    loadMagnifierSettings() {
      try {
        const saved = Number(window.localStorage.getItem(MAGNIFIER_DIAMETER_STORAGE_KEY))
        if (Number.isFinite(saved) && saved >= 96 && saved <= 320) this.magnifierDiameter = Math.round(saved / 8) * 8
        const savedMagnification = Number(window.localStorage.getItem(MAGNIFIER_MAGNIFICATION_STORAGE_KEY))
        if (Number.isFinite(savedMagnification) && savedMagnification >= 1.25 && savedMagnification <= 5) this.magnifierMagnification = savedMagnification
      } catch (_) {
        this.magnifierDiameter = DEFAULT_MAGNIFIER_DIAMETER
        this.magnifierMagnification = DEFAULT_MAGNIFIER_MAGNIFICATION
      }
    },
    setMagnifierDiameter(value: number) {
      const diameter = Number(value)
      if (!Number.isFinite(diameter)) return
      this.magnifierDiameter = Math.max(96, Math.min(320, Math.round(diameter / 8) * 8))
      try {
        window.localStorage.setItem(MAGNIFIER_DIAMETER_STORAGE_KEY, String(this.magnifierDiameter))
      } catch (_) {
        // The selected size remains active for this reader session.
      }
    },
    setMagnifierMagnification(value: number) {
      const magnification = Math.max(1.25, Math.min(5, Number(value)))
      if (!Number.isFinite(magnification)) return
      this.magnifierMagnification = Math.round(magnification * 4) / 4
      try {
        window.localStorage.setItem(MAGNIFIER_MAGNIFICATION_STORAGE_KEY, String(this.magnifierMagnification))
      } catch (_) {
        // The selected magnification remains active for this reader session.
      }
    },
    downloadCurrentPage() {
      new jsFileDownloader({
        url: canonicalPageImageUrl(this.currentPage.url),
        filename: `${this.book.name}-${this.currentPage.number}.${this.currentPage.fileName.split('.').pop()}`,
        withCredentials: true,
        forceDesktopMode: true,
      })
    },
    async setCurrentPageAsPoster(type: ItemTypes) {
      const imageFile = await getFileFromUrl(canonicalPageImageUrl(this.currentPage.url), 'poster', 'image/jpeg', {credentials: 'include'})
      const newImageFile = await resizeImageFile(imageFile)
      switch (type) {
        case ItemTypes.BOOK:
          await this.$komgaBooks.uploadThumbnail(this.book.id, newImageFile, true)
          this.sendNotification(`${this.$t('bookreader.notification_poster_set_book')}`)
          break
        case ItemTypes.SERIES:
          await this.$komgaSeries.uploadThumbnail(this.series.id, newImageFile, true)
          this.sendNotification(`${this.$t('bookreader.notification_poster_set_series')}`)
          break
        case ItemTypes.READLIST:
          await this.$komgaReadLists.uploadThumbnail(this.context.id, newImageFile, true)
          this.sendNotification(`${this.$t('bookreader.notification_poster_set_readlist')}`)
          break
      }
    },
  },
})
</script>
<style scoped>
.markdown-reader-shell {
  overflow: auto;
  background: #fff;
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
  color: #292524;
  background: #fff;
  line-height: 1.7;
  overflow-wrap: anywhere;
}

.markdown-reader-content.markdown-reader-night {
  color: #e7e5e4;
  background: #171717;
}

.markdown-reader-content /deep/ img {
  max-width: 100%;
  height: auto;
}

.markdown-reader-content /deep/ pre {
  overflow-x: auto;
  padding: 12px;
  border-radius: 6px;
  background: rgba(127, 127, 127, 0.12);
}

.markdown-reader-content /deep/ table {
  display: block;
  overflow-x: auto;
  border-collapse: collapse;
}

.markdown-reader-content /deep/ th,
.markdown-reader-content /deep/ td {
  padding: 6px 10px;
  border: 1px solid rgba(127, 127, 127, 0.35);
}

.settings {
  z-index: 100;
}

.full-height {
  height: 100%;
}

.full-width {
  width: 100%;
}

.reader-toolbar-title {
  min-width: 0;
}

.reader-landscape-shell {
  overflow: hidden;
}

.reader-frame {
  position: relative;
  width: 100%;
  z-index: 1;
}

.reader-frame-landscape {
  position: fixed;
  top: calc((100vh - 100vw) / 2);
  left: calc((100vw - 100vh) / 2);
  top: calc((100dvh - 100dvw) / 2);
  left: calc((100dvw - 100dvh) / 2);
  width: 100vh;
  width: 100dvh;
  height: 100vw;
  height: 100dvw;
  transform: rotate(90deg);
  transform-origin: center center;
  overflow: hidden;
  z-index: 1;
}

.reader-frame-landscape .v-window__container,
.reader-frame-landscape .v-window-item {
  height: 100% !important;
  width: 100% !important;
}

.reader-frame-landscape .img-fit-screen {
  max-width: 100vh !important;
  max-width: 100dvh !important;
  max-height: 100vw !important;
  max-height: 100dvw !important;
  width: auto !important;
  height: auto !important;
  object-fit: contain !important;
}

.reader-frame-landscape .img-fit-height {
  min-height: 100vw !important;
  min-height: 100dvw !important;
  height: 100vw !important;
  height: 100dvw !important;
  max-width: 100vh !important;
  max-width: 100dvh !important;
}

.reader-frame-landscape .img-fit-width {
  width: 100vh !important;
  width: 100dvh !important;
  min-height: 100vw !important;
  min-height: 100dvw !important;
}

.reader-frame-landscape .img-fit-width-shrink-only {
  max-width: 100vh !important;
  max-width: 100dvh !important;
}

.reader-frame-landscape .img-double-fit-screen {
  max-width: 50vh !important;
  max-width: 50dvh !important;
  height: 100vw !important;
  height: 100dvw !important;
}

.reader-frame-landscape .img-double-fit-width {
  width: 50vh !important;
  width: 50dvh !important;
  min-height: 100vw !important;
  min-height: 100dvw !important;
}

.reader-frame-landscape .img-double-fit-width-shrink-only {
  max-width: 50vh !important;
  max-width: 50dvh !important;
}

.reflow-reader {
  position: relative;
  width: 100%;
  min-height: 100%;
}

.reflow-prefetch {
  position: fixed;
  width: 1px;
  height: 1px;
  left: -10000px;
  top: 0;
  overflow: hidden;
  pointer-events: none;
}

.reader-crop-panel {
  position: fixed;
  inset: 0;
  z-index: 300;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 8px;
  box-sizing: border-box;
  background: rgba(0, 0, 0, 0.86);
  overflow: hidden;
}

.reader-crop-toolbar {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: wrap;
  gap: 12px;
  min-height: 36px;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
}

.reader-rotation-setting {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}

.reader-crop-skew-control,
.reader-crop-zoom-controls {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.reader-crop-region-count {
  max-width: 56px;
}

.reader-crop-skew-control input[type="range"] {
  width: min(140px, 36vw);
}

.reader-crop-viewport {
  flex: 1 1 auto;
  width: 100%;
  min-height: 0;
  overflow: auto;
  overscroll-behavior: contain;
  border: 1px solid rgba(255, 255, 255, 0.24);
  background: #1f2937;
  touch-action: none;
  user-select: none;
}

.reader-crop-stage {
  position: relative;
  display: block;
  margin: 0 auto;
  max-width: none;
  cursor: crosshair;
  touch-action: none;
  user-select: none;
}

.reader-crop-viewport-pan {
  touch-action: pan-x pan-y;
}

.reader-crop-viewport-pan .reader-crop-stage {
  cursor: grab;
  touch-action: pan-x pan-y;
}

.reader-crop-image {
  display: block;
  width: 100%;
  max-width: none;
  height: auto;
  pointer-events: none;
}

.reader-crop-rect {
  position: absolute;
  box-sizing: border-box;
  pointer-events: none;
}

.reader-crop-selection-controls {
  position: absolute;
  z-index: 3;
  box-sizing: border-box;
  pointer-events: none;
}

.reader-crop-resize-handle,
.reader-crop-move-handle {
  position: absolute;
  appearance: none;
  border: 0;
  padding: 0;
  pointer-events: auto;
  touch-action: none;
}

.reader-crop-resize-handle {
  background: rgba(251, 146, 60, 0.10);
}

.reader-crop-resize-handle::after {
  content: '';
  position: absolute;
  left: 50%;
  top: 50%;
  width: 28px;
  height: 5px;
  border: 1px solid #fff;
  border-radius: 2px;
  background: #fb923c;
  transform: translate(-50%, -50%);
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.45);
}

.reader-crop-resize-top,
.reader-crop-resize-bottom {
  left: 12px;
  width: calc(100% - 24px);
  height: 24px;
  cursor: ns-resize;
}

.reader-crop-resize-top {
  top: -12px;
}

.reader-crop-resize-bottom {
  bottom: -12px;
}

.reader-crop-resize-left,
.reader-crop-resize-right {
  top: 12px;
  width: 24px;
  height: calc(100% - 24px);
  cursor: ew-resize;
}

.reader-crop-resize-left {
  left: -12px;
}

.reader-crop-resize-right {
  right: -12px;
}

.reader-crop-resize-left::after,
.reader-crop-resize-right::after {
  width: 5px;
  height: 28px;
}

.reader-crop-move-handle {
  left: 50%;
  top: 50%;
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 2px solid #fff;
  border-radius: 50%;
  background: #fb923c;
  color: #fff;
  cursor: move;
  transform: translate(-50%, -50%);
  box-shadow: 0 2px 5px rgba(0, 0, 0, 0.45);
}

.reader-crop-resize-handle-active::after,
.reader-crop-move-handle-active {
  background: #2563eb;
}

.reader-crop-rect-active {
  border: 2px dashed #fb923c;
  background: rgba(251, 146, 60, 0.16);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.86);
}

.reader-crop-rect-secondary {
  border: 2px dashed #90caf9;
  background: rgba(144, 202, 249, 0.12);
}

</style>
<style>
html.html-reader,
body.html-reader {
  scrollbar-width: none !important;
  -ms-overflow-style: none !important;
}

html.html-reader::-webkit-scrollbar,
body.html-reader::-webkit-scrollbar {
  display: none !important;
  width: 0 !important;
  height: 0 !important;
}

@media (max-width: 959px), (hover: none) and (pointer: coarse) {
  body.html-reader {
    min-height: calc(100vh + 400px) !important;
    min-height: calc(100dvh + 400px) !important;
  }

  .html-reader .v-application,
  .html-reader .v-application--wrap {
    min-height: inherit !important;
  }

  .html-reader .reader-shell:not(.reader-continuous-shell) {
    position: -webkit-sticky !important;
    position: sticky !important;
    top: 0 !important;
    left: 0 !important;
    width: 100% !important;
    height: 100vh !important;
    height: 100dvh !important;
    touch-action: pan-y pinch-zoom;
  }

  html.html-reader:not(.reader-magnifier-gesture-active) .reader-shell:not(.reader-continuous-shell) .reflow-reader,
  html.html-reader:not(.reader-magnifier-gesture-active) .reader-shell:not(.reader-continuous-shell) .reflowed-page,
  html.html-reader:not(.reader-magnifier-gesture-active) .reader-shell:not(.reader-continuous-shell) .reflow-wrapper,
  html.html-reader:not(.reader-magnifier-gesture-active) .reader-shell:not(.reader-continuous-shell) .k2-reflowed-page,
  html.html-reader:not(.reader-magnifier-gesture-active) .reader-shell:not(.reader-continuous-shell) .k2-output {
    touch-action: pan-y pinch-zoom;
  }
}

.reader-shell {
  --reflow-text-background: #fff;
  --reflow-text-filter: none;
}

.reader-night-mode {
  --reflow-text-background: #000;
  --reflow-text-filter: none;
}

.reader-night-mode .reader-frame img:not(.word-block):not(.k2-word),
.reader-night-mode .reader-frame canvas {
  filter: invert(1) hue-rotate(180deg) brightness(0.92);
}

.reader-frame .reflow-wrapper,
.reader-frame .k2-output {
  background: var(--reflow-text-background);
}

.reader-frame img.word-block,
.reader-frame img.k2-word {
  background: var(--reflow-text-background);
  filter: var(--reflow-text-filter);
}

.reader-night-mode .reader-frame img.word-block,
.reader-night-mode .reader-frame img.k2-word {
  background: var(--reflow-text-background);
  filter: var(--reflow-text-filter);
}

.reflow-tabs-items {
  max-height: min(480px, calc(100vh - 280px));
  max-height: min(480px, calc(100dvh - 280px));
  overflow-y: auto;
}

.pdf-toc-editor-scroll {
  max-width: 100%;
  overflow: auto;
  position: relative;
}

.pdf-toc-editor-list {
  max-width: 100%;
  overflow-x: hidden;
}

.pdf-toc-editor-actions {
  align-items: center;
  border-bottom: 1px solid rgba(0, 0, 0, 0.12);
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  padding: 2px 8px;
}

.pdf-toc-editor-resize-handle {
  align-items: center;
  background: var(--v-primary-base);
  color: #fff;
  cursor: ns-resize;
  display: flex;
  height: 8px;
  justify-content: center;
  opacity: 0.55;
  touch-action: none;
}

.pdf-toc-editor-resize-handle:hover {
  opacity: 1;
}

.pdf-toc-editor-row {
  display: flex;
  align-items: center;
  min-width: 0;
  max-width: 100%;
  padding-left: 8px !important;
  padding-right: 8px !important;
}

.pdf-toc-editor-row .v-input {
  min-width: 0;
}

.pdf-toc-editor-row > .v-btn {
  flex: 0 0 32px;
}

.pdf-toc-editor-toggle {
  flex: 0 0 32px;
}

.pdf-toc-editor-indent {
  flex: 0 0 auto;
}

.pdf-toc-page-field {
  flex: 0 0 72px;
  max-width: 72px;
}

@media (max-width: 599px) {
  .pdf-toc-editor-toggle {
    flex: 0 0 28px;
  }

  .pdf-toc-page-field {
    flex: 0 0 60px;
    max-width: 60px;
  }
}

.pdf-toc-editor-title {
  flex: 1 1 auto;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.pdf-toc-editor-page {
  flex: 0 0 64px;
  text-align: right;
}

.pdf-toc-editor-row {
  cursor: pointer;
}

.pdf-toc-editor-row-selected {
  background: rgba(255, 255, 255, 0.12);
  border-radius: 4px;
}

</style>
