package org.gotson.komga.domain.service

import io.github.oshai.kotlinlogging.KotlinLogging
import org.gotson.komga.application.tasks.TaskEmitter
import org.gotson.komga.domain.model.Book
import org.gotson.komga.domain.model.BookMetadataPatchCapability
import org.gotson.komga.domain.model.DirectoryNotFoundException
import org.gotson.komga.domain.model.DomainEvent
import org.gotson.komga.domain.model.Library
import org.gotson.komga.domain.model.Media
import org.gotson.komga.domain.model.ScanResult
import org.gotson.komga.domain.model.SearchCondition
import org.gotson.komga.domain.model.SearchContext
import org.gotson.komga.domain.model.SearchOperator
import org.gotson.komga.domain.model.Series
import org.gotson.komga.domain.model.Sidecar
import org.gotson.komga.domain.model.ThumbnailBook
import org.gotson.komga.domain.model.ThumbnailSeries
import org.gotson.komga.domain.persistence.BookMetadataRepository
import org.gotson.komga.domain.persistence.BookQuickHashRepository
import org.gotson.komga.domain.persistence.BookRepository
import org.gotson.komga.domain.persistence.LibraryRepository
import org.gotson.komga.domain.persistence.MediaRepository
import org.gotson.komga.domain.persistence.ReadListRepository
import org.gotson.komga.domain.persistence.ReadProgressRepository
import org.gotson.komga.domain.persistence.SeriesCollectionRepository
import org.gotson.komga.domain.persistence.SeriesMetadataRepository
import org.gotson.komga.domain.persistence.SeriesRepository
import org.gotson.komga.domain.persistence.SidecarRepository
import org.gotson.komga.domain.persistence.ThumbnailBookRepository
import org.gotson.komga.domain.persistence.ThumbnailSeriesRepository
import org.gotson.komga.infrastructure.configuration.KomgaSettingsProvider
import org.gotson.komga.infrastructure.hash.Hasher
import org.gotson.komga.language.notEquals
import org.gotson.komga.language.toIndexedMap
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.net.URL
import java.nio.file.Paths
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.time.measureTime

private val logger = KotlinLogging.logger {}

data class LibraryScanSummary(
  val limited: Boolean,
  val scannedBookCount: Int,
  val countedBookCount: Int,
  val bookIdsToAnalyze: Set<String> = emptySet(),
  val recoveredFromUnavailable: Boolean = false,
  val newBookIds: Set<String> = emptySet(),
)

@Service
class LibraryContentLifecycle(
  private val fileSystemScanner: FileSystemScanner,
  private val seriesRepository: SeriesRepository,
  private val bookRepository: BookRepository,
  private val bookQuickHashRepository: BookQuickHashRepository,
  private val libraryRepository: LibraryRepository,
  private val bookLifecycle: BookLifecycle,
  private val mediaRepository: MediaRepository,
  private val seriesLifecycle: SeriesLifecycle,
  private val collectionLifecycle: SeriesCollectionLifecycle,
  private val readListLifecycle: ReadListLifecycle,
  private val sidecarRepository: SidecarRepository,
  private val komgaSettingsProvider: KomgaSettingsProvider,
  private val taskEmitter: TaskEmitter,
  private val transactionTemplate: TransactionTemplate,
  private val hasher: Hasher,
  private val bookMetadataRepository: BookMetadataRepository,
  private val seriesMetadataRepository: SeriesMetadataRepository,
  private val readListRepository: ReadListRepository,
  private val readProgressRepository: ReadProgressRepository,
  private val collectionRepository: SeriesCollectionRepository,
  private val thumbnailBookRepository: ThumbnailBookRepository,
  private val eventPublisher: ApplicationEventPublisher,
  private val thumbnailSeriesRepository: ThumbnailSeriesRepository,
) {
  fun scanRootFolder(
    library: Library,
    scanDeep: Boolean = false,
    bypassDailyFileLimit: Boolean = false,
    forceRescan: Boolean = false,
  ): LibraryScanSummary {
    logger.info { "Scan root folder for library: $library" }
    val scanLimitUsage =
      if (bypassDailyFileLimit || library.scanBypassDailyFileLimit) {
        null
      } else {
        komgaSettingsProvider.libraryScanDailyFileLimitUsage()
      }
    if (scanLimitUsage?.exhausted == true) {
      logger.info { "Daily scan file limit exhausted, postponing scan for library: ${library.name}" }
      return LibraryScanSummary(limited = true, scannedBookCount = 0, countedBookCount = 0)
    }

    var fileScanResult: ScanResult? = null
    val recoveredFromUnavailable = library.unavailableDate != null
    val bookIdsToAnalyze = mutableSetOf<String>()
    val newBookIds = mutableSetOf<String>()

    measureTime {
      val root = library.root ?: throw DirectoryNotFoundException("Library root folder is not configured: ${library.name}")
      val rootPath = Paths.get(root.toURI()).toAbsolutePath().normalize()
      val descendantLibraries = findDescendantLibraries(library.id)
      val pathlessDescendantSeriesIds =
        descendantLibraries
          .filter { it.path == null }
          .flatMap { seriesRepository.findAllIdsByLibraryId(it.id) }
      val descendantBookPaths =
        if (pathlessDescendantSeriesIds.isEmpty()) {
          emptyList()
        } else {
          bookRepository.findAllBySeriesIds(pathlessDescendantSeriesIds).map { it.path }
        }
      val excludedPaths =
        (descendantLibraries.mapNotNull { it.path } + descendantBookPaths)
          .map { it.toAbsolutePath().normalize() }
          .filter { it != rootPath && it.startsWith(rootPath) }
          .toSet()
      val existingBooksByUrl =
        if (scanLimitUsage != null) {
          bookRepository
            .findAll(
              SearchCondition.AllOfBook(
                SearchCondition.LibraryId(SearchOperator.Is(library.id)),
                SearchCondition.Deleted(SearchOperator.IsFalse),
              ),
              SearchContext.empty(),
              Pageable.unpaged(),
            ).content
            .associateBy { it.url }
        } else {
          emptyMap()
        }

      val rawScanResult =
        try {
          if (scanLimitUsage == null) {
            fileSystemScanner.scanRootFolder(
              rootPath,
              library.scanForceModifiedTime,
              library.oneshotsDirectory,
              library.scanCbx,
              library.scanPdf,
              library.scanEpub,
              library.scanDirectoryExclusions,
              scanMarkdown = library.scanMarkdown,
              excludedPaths = excludedPaths,
            )
          } else {
            fileSystemScanner.scanRootFolder(
              rootPath,
              library.scanForceModifiedTime,
              library.oneshotsDirectory,
              library.scanCbx,
              library.scanPdf,
              library.scanEpub,
              library.scanDirectoryExclusions,
              scanMarkdown = library.scanMarkdown,
              maxCountedBooks = scanLimitUsage.remaining,
              countBook = { book ->
                existingBooksByUrl[book.url] == null
              },
              consumeCountedBook = {
                komgaSettingsProvider.tryConsumeLibraryScanFile()
              },
              excludedPaths = excludedPaths,
            )
          }
        } catch (e: DirectoryNotFoundException) {
          library.copy(unavailableDate = LocalDateTime.now()).let {
            libraryRepository.update(it)
            eventPublisher.publishEvent(DomainEvent.LibraryUpdated(it))
          }
          throw e
        }
      val scanResult =
        if (scanLimitUsage == null) {
          rawScanResult
        } else {
          applyScanLimitPriority(rawScanResult, existingBooksByUrl, scanLimitUsage.remaining, includeModifiedBooks = !library.scanOnlyNewBooks)
        }
      fileScanResult = scanResult

      if (library.unavailableDate != null) {
        library.copy(unavailableDate = null).let {
          libraryRepository.update(it)
          eventPublisher.publishEvent(DomainEvent.LibraryUpdated(it))
        }
      }

      val scannedSeries =
        scanResult
          .series
          .map { (series, books) ->
            series.copy(libraryId = library.id) to books.map { it.copy(libraryId = library.id) }
          }.toMap()
      val scannedBookUrls = scannedSeries.values.flatten().map { it.url }
      val skipDestructiveCleanup = shouldSkipDestructiveCleanup(library, scanResult, scannedBookUrls)

      if (!skipDestructiveCleanup && !scanResult.limited && !library.scanOnlyNewBooks && library.emptyTrashAfterScan) {
        deleteDeletedBooksStillMissing(library, scannedBookUrls)
      }

      // delete series that don't exist anymore
      if (skipDestructiveCleanup) {
        logger.warn { "Skipping missing series and book cleanup because scan result looks incomplete for library: ${library.name}" }
      } else if (scanResult.limited) {
        logger.info { "Scan reached the daily file limit, skipping missing series and book cleanup for library: ${library.name}" }
      } else if (library.scanOnlyNewBooks) {
        logger.info { "Library is configured to scan only new books, skipping missing series cleanup for library: ${library.name}" }
      } else if (scannedSeries.isEmpty()) {
        logger.info { "Scan returned no series, soft deleting all existing series" }
        val series = seriesRepository.findAllByLibraryId(library.id)
        seriesLifecycle.softDeleteMany(series)
      } else {
        scannedSeries.keys.map { it.url }.let { urls ->
          val series = seriesRepository.findAllNotDeletedByLibraryIdAndUrlNotIn(library.id, urls)
          if (series.isNotEmpty()) {
            logger.info { "Soft deleting series not on disk anymore: $series" }
            seriesLifecycle.softDeleteMany(series)
          }
        }
      }

      // delete books that don't exist anymore. We need to do this now, so trash bin can work
      val seriesToSortAndRefresh =
        if (skipDestructiveCleanup) {
          mutableListOf()
        } else if (scanResult.limited) {
          mutableListOf()
        } else if (library.scanOnlyNewBooks) {
          logger.info { "Library is configured to scan only new books, skipping missing book cleanup for library: ${library.name}" }
          mutableListOf()
        } else {
          scannedBookUrls.let { urls ->
            val books = bookRepository.findAllNotDeletedByLibraryIdAndUrlNotIn(library.id, urls)
            if (books.isNotEmpty()) {
              logger.info { "Soft deleting books not on disk anymore: $books" }
              bookLifecycle.softDeleteMany(books)
              books
                .map { it.seriesId }
                .distinct()
                .mapNotNull { seriesRepository.findByIdOrNull(it) }
                .toMutableList()
            } else {
              mutableListOf()
            }
          }
        }
      // we store the url of all the series that had deleted books
      // this can be used to detect changed series even if their file modified date did not change, for example because of NFS/SMB cache
      val seriesUrlWithDeletedBooks = seriesToSortAndRefresh.map { it.url }
      val addedSeriesUrls = mutableSetOf<URL>()
      val addedBookUrls = mutableSetOf<URL>()

      scannedSeries.forEach { (newSeries, newBooks) ->
        val existingSeries = seriesRepository.findNotDeletedByLibraryIdAndUrlOrNull(library.id, newSeries.url)

        // if series does not exist, save it
        if (existingSeries == null) {
          logger.info { "Adding new series: $newSeries" }
          val createdSeries = seriesLifecycle.createSeries(newSeries)
          seriesLifecycle.addBooks(createdSeries, newBooks)
          newBookIds += newBooks.map { it.id }
          bookIdsToAnalyze += newBooks.map { it.id }
          addedSeriesUrls += newSeries.url
          addedBookUrls += newBooks.map { it.url }
          tryRestoreSeries(createdSeries, newBooks)
          tryRestoreBooks(newBooks)
          seriesToSortAndRefresh.add(createdSeries)
        } else {
          // if series already exists, update it
          logger.debug { "Scanned series already exists. Scanned: $newSeries, Existing: $existingSeries" }
          val seriesChanged = newSeries.fileLastModified.notEquals(existingSeries.fileLastModified) || existingSeries.deletedDate != null || seriesUrlWithDeletedBooks.contains(newSeries.url)
          val hasCountedBooks =
            scanLimitUsage != null &&
              newBooks.any { book ->
                existingBooksByUrl[book.url]?.let { existingBook ->
                  isBookModifiedForQuota(book, existingBook)
                } ?: true
              }
          if (seriesChanged) {
            logger.info { "Series changed on disk, updating: $existingSeries" }
            if (library.scanOnlyNewBooks)
              logger.info { "Library is configured to scan only new books, skipping existing series update: $existingSeries" }
            else
              seriesRepository.update(existingSeries.copy(fileLastModified = newSeries.fileLastModified, deletedDate = null))
          }
          if (library.scanOnlyNewBooks || scanDeep || seriesChanged || hasCountedBooks || forceRescan) {
            // update list of books with existing entities if they exist
            val existingBooks = bookRepository.findAllBySeriesId(existingSeries.id)
            logger.debug { "Existing books: $existingBooks" }

            // update existing books
            if (library.scanOnlyNewBooks) {
              logger.debug { "Library is configured to scan only new books, skipping existing book updates for series: $existingSeries" }
            } else {
              newBooks.forEach { newBook ->
                logger.debug { "Trying to match scanned book by url: $newBook" }
                existingBooks.find { it.url == newBook.url && it.deletedDate == null }?.let { existingBook ->
                  logger.debug { "Matched existing book: $existingBook" }
                  if (isBookModifiedForQuota(newBook, existingBook)) {
                    val hash =
                      if (existingBook.fileSize == newBook.fileSize && existingBook.fileHash.isNotBlank()) {
                        val quickHash = hasher.computeQuickHash(newBook.path)
                        val previousQuickHash = bookQuickHashRepository.findByBookIdOrNull(existingBook.id)
                        bookQuickHashRepository.save(existingBook.id, quickHash)
                        if (previousQuickHash != null && previousQuickHash != quickHash) null else hasher.computeHash(newBook.path)
                      } else {
                        null
                      }
                    if (hash == existingBook.fileHash) {
                      logger.info { "Book changed on disk, but still has the same hash, no need to reset media status: $existingBook" }
                      val updatedBook =
                        existingBook.copy(
                          fileLastModified = newBook.fileLastModified,
                          fileSize = newBook.fileSize,
                          fileHash = hash,
                        )
                      bookRepository.update(updatedBook)
                      bookLifecycle.shareAnalyzedContent(updatedBook)
                    } else {
                      logger.info { "Book changed on disk, update and reset media status: $existingBook" }
                      val updatedBook =
                        existingBook.copy(
                          fileLastModified = newBook.fileLastModified,
                          fileSize = newBook.fileSize,
                          fileHash = hash ?: "",
                          fileHashKoreader = "",
                        )
                      bookLifecycle.detachSharedContent(existingBook.id)
                      transactionTemplate.executeWithoutResult {
                        mediaRepository.findById(existingBook.id).let {
                          mediaRepository.update(it.copy(status = Media.Status.OUTDATED))
                        }
                        bookRepository.update(updatedBook)
                      }
                      bookIdsToAnalyze += existingBook.id
                    }
                  }
                }
              }
            }

            // add new books
            val restoredBookUrls =
              if (library.scanOnlyNewBooks) {
                emptySet()
              } else {
                val restoredBooks = restoreDeletedBooksByUrl(existingSeries, existingBooks, newBooks)
                bookIdsToAnalyze += restoredBooks.map { it.id }
                if (restoredBooks.isNotEmpty()) seriesToSortAndRefresh.add(existingSeries)
                restoredBooks.map { it.url }.toSet()
              }
            val existingBooksUrls = existingBooks.filterNot { it.deletedDate != null }.map { it.url } + restoredBookUrls
            val booksToAdd = newBooks.filterNot { newBook -> existingBooksUrls.contains(newBook.url) }
            logger.info { "Adding new books: $booksToAdd" }
            seriesLifecycle.addBooks(existingSeries, booksToAdd)
            newBookIds += booksToAdd.map { it.id }
            bookIdsToAnalyze += booksToAdd.map { it.id }
            addedBookUrls += booksToAdd.map { it.url }
            tryRestoreBooks(booksToAdd)
            if (booksToAdd.isNotEmpty() || !library.scanOnlyNewBooks)
              seriesToSortAndRefresh.add(existingSeries)
          }
        }
      }

      deleteDeletedAncestorBooksOwnedByLibrary(library, scannedBookUrls)

      // for all series where books have been removed or added, trigger a sort and refresh metadata
      seriesToSortAndRefresh.distinctBy { it.id }.forEach {
        seriesLifecycle.sortBooks(it)
        taskEmitter.refreshSeriesMetadata(it.id)
      }

      val existingSidecars = sidecarRepository.findAll()
      val sidecarsToProcess =
        if (library.scanOnlyNewBooks)
          scanResult.sidecars.filter { sidecar ->
            when (sidecar.source) {
              Sidecar.Source.SERIES -> addedSeriesUrls.contains(sidecar.parentUrl)
              Sidecar.Source.BOOK -> addedBookUrls.contains(sidecar.parentUrl)
            }
          }
        else
          scanResult.sidecars

      sidecarsToProcess.forEach { newSidecar ->
        val existingSidecar = existingSidecars.firstOrNull { it.url == newSidecar.url }
        if (existingSidecar == null || existingSidecar.lastModifiedTime.notEquals(newSidecar.lastModifiedTime)) {
          when (newSidecar.source) {
            Sidecar.Source.SERIES ->
              seriesRepository.findNotDeletedByLibraryIdAndUrlOrNull(library.id, newSidecar.parentUrl)?.let { series ->
                logger.info { "Sidecar changed on disk (${newSidecar.url}, refresh Series for ${newSidecar.type}: $series" }
                when (newSidecar.type) {
                  Sidecar.Type.ARTWORK -> taskEmitter.refreshSeriesLocalArtwork(series.id)
                  Sidecar.Type.METADATA -> taskEmitter.refreshSeriesMetadata(series.id)
                }
              }

            Sidecar.Source.BOOK ->
              bookRepository.findNotDeletedByLibraryIdAndUrlOrNull(library.id, newSidecar.parentUrl)?.let { book ->
                logger.info { "Sidecar changed on disk (${newSidecar.url}, refresh Book for ${newSidecar.type}: $book" }
                when (newSidecar.type) {
                  Sidecar.Type.ARTWORK -> taskEmitter.refreshBookLocalArtwork(book)
                  Sidecar.Type.METADATA -> taskEmitter.refreshBookMetadata(book)
                }
              }
          }
          sidecarRepository.save(library.id, newSidecar)
        }
      }

      // cleanup sidecars that don't exist anymore
      if (skipDestructiveCleanup) {
        logger.warn { "Skipping sidecar cleanup because scan result looks incomplete for library: ${library.name}" }
      } else if (scanResult.limited) {
        logger.info { "Scan reached the daily file limit, skipping sidecar cleanup for library: ${library.name}" }
      } else if (library.scanOnlyNewBooks) {
        logger.info { "Library is configured to scan only new books, skipping sidecar cleanup for library: ${library.name}" }
      } else {
        scanResult.sidecars.map { it.url }.let { newSidecarsUrls ->
          existingSidecars
            .filterNot { existing -> newSidecarsUrls.contains(existing.url) }
            .let { sidecars ->
              sidecarRepository.deleteByLibraryIdAndUrls(library.id, sidecars.map { it.url })
            }
        }
      }

      if (skipDestructiveCleanup) {
        logger.warn { "Skipping full-scan cleanup because scan result looks incomplete for library: ${library.name}" }
      } else if (scanResult.limited) {
        logger.info { "Scan reached the daily file limit, skipping full-scan cleanup for library: ${library.name}" }
      } else if (library.scanOnlyNewBooks) {
        logger.info { "Library is configured to scan only new books, skipping full-scan cleanup for library: ${library.name}" }
      } else if (library.emptyTrashAfterScan) {
        emptyTrash(library)
      } else {
        cleanupEmptySets()
      }
    }.also { logger.info { "Library updated in $it" } }

    eventPublisher.publishEvent(DomainEvent.LibraryScanned(library))
    val scanResult = checkNotNull(fileScanResult)
    return LibraryScanSummary(
      limited = scanResult.limited,
      scannedBookCount = scanResult.scannedBookCount,
      countedBookCount = scanResult.countedBookCount,
      bookIdsToAnalyze = bookIdsToAnalyze,
      recoveredFromUnavailable = recoveredFromUnavailable,
      newBookIds = newBookIds,
    )
  }

  private fun findDescendantLibraries(libraryId: String): Collection<Library> =
    libraryRepository.findAllByParentId(libraryId).flatMap { child ->
      listOf(child) + findDescendantLibraries(child.id)
    }

  private fun findAncestorLibraries(library: Library): Collection<Library> {
    val parent = library.parentId?.let(libraryRepository::findByIdOrNull) ?: return emptyList()
    return listOf(parent) + findAncestorLibraries(parent)
  }

  private fun deleteDeletedAncestorBooksOwnedByLibrary(
    library: Library,
    scannedBookUrls: Collection<URL>,
  ) {
    if (scannedBookUrls.isEmpty()) return
    val scannedUrls = scannedBookUrls.toSet()

    findAncestorLibraries(library).forEach { ancestor ->
      val ancestorSeriesIds = seriesRepository.findAllIdsByLibraryId(ancestor.id)
      if (ancestorSeriesIds.isEmpty()) return@forEach
      val duplicates =
        bookRepository
          .findAllBySeriesIds(ancestorSeriesIds)
          .filter { it.deletedDate != null && it.url in scannedUrls }
      if (duplicates.isEmpty()) return@forEach

      logger.info { "Deleting unavailable books from ancestor library '${ancestor.name}' now owned by '${library.name}': $duplicates" }
      bookLifecycle.deleteMany(duplicates)
      duplicates
        .map { it.seriesId }
        .distinct()
        .mapNotNull(seriesRepository::findByIdOrNull)
        .filter { bookRepository.findAllBySeriesId(it.id).isEmpty() }
        .let(seriesLifecycle::deleteMany)
    }
  }

  private fun applyScanLimitPriority(
    scanResult: ScanResult,
    existingBooksByUrl: Map<URL, Book>,
    initialRemaining: Int,
    includeModifiedBooks: Boolean,
  ): ScanResult {
    val countedNewBooks = scanResult.countedBookCount
    if (scanResult.limited) {
      val series = scanResult.series.filterBooks { existingBooksByUrl[it.url] == null }
      return scanResult.copy(
        series = series,
        scannedBookCount = series.scannedBookCount(),
        countedBookCount = countedNewBooks,
        limited = true,
      )
    }
    if (!includeModifiedBooks) {
      return scanResult.copy(countedBookCount = countedNewBooks)
    }

    val modifiedBooks =
      scanResult.series.values.flatten().filter { scannedBook ->
        existingBooksByUrl[scannedBook.url]?.let { existingBook ->
          isBookModifiedForQuota(scannedBook, existingBook)
        } ?: false
      }

    var countedBookCount = countedNewBooks
    var remaining = (initialRemaining - countedNewBooks).coerceAtLeast(0)
    var limited = false
    val countedModifiedBookUrls = mutableSetOf<String>()

    for (book in modifiedBooks) {
      if (remaining <= 0 || !komgaSettingsProvider.tryConsumeLibraryScanFile()) {
        limited = true
        break
      }

      countedModifiedBookUrls += book.url.toString()
      countedBookCount++
      remaining--
    }

    if (!limited) {
      return scanResult.copy(countedBookCount = countedBookCount)
    }

    val series =
      scanResult.series.filterBooks { book ->
        existingBooksByUrl[book.url] == null || countedModifiedBookUrls.contains(book.url.toString())
      }
    return scanResult.copy(
      series = series,
      scannedBookCount = series.scannedBookCount(),
      countedBookCount = countedBookCount,
      limited = true,
    )
  }

  private fun restoreDeletedBooksByUrl(
    series: Series,
    existingBooks: Collection<Book>,
    scannedBooks: Collection<Book>,
  ): List<Book> {
    val deletedBooksByUrl = existingBooks.filter { it.deletedDate != null && it.fileHash.isBlank() }.associateBy { it.url }
    if (deletedBooksByUrl.isEmpty()) return emptyList()

    return scannedBooks.mapNotNull { scannedBook ->
      val deletedBook = deletedBooksByUrl[scannedBook.url] ?: return@mapNotNull null
      logger.info { "Restoring soft-deleted book with same URL instead of adding duplicate. Deleted: $deletedBook, Scanned: $scannedBook" }
      val restoredBook =
        deletedBook.copy(
          name = scannedBook.name,
          url = scannedBook.url,
          fileLastModified = scannedBook.fileLastModified,
          fileSize = scannedBook.fileSize,
          fileHash = "",
          fileHashKoreader = "",
          number = scannedBook.number,
          seriesId = series.id,
          libraryId = series.libraryId,
          deletedDate = null,
          oneshot = scannedBook.oneshot,
        )

      transactionTemplate.executeWithoutResult {
        mediaRepository.findById(deletedBook.id).let { media ->
          mediaRepository.update(media.copy(status = Media.Status.OUTDATED))
        }
        bookRepository.update(restoredBook)
      }

      restoredBook
    }
  }

  private fun deleteDeletedBooksStillMissing(
    library: Library,
    scannedBookUrls: Collection<URL>,
  ) {
    val booksToDelete = bookRepository.findAllDeletedByLibraryIdAndUrlNotIn(library.id, scannedBookUrls)
    if (booksToDelete.isNotEmpty()) {
      logger.info { "Deleting books already marked unavailable and still missing on disk: $booksToDelete" }
      bookLifecycle.deleteMany(booksToDelete)
    }
  }

  private fun shouldSkipDestructiveCleanup(
    library: Library,
    scanResult: ScanResult,
    scannedBookUrls: Collection<URL>,
  ): Boolean {
    if (scanResult.limited || library.scanOnlyNewBooks || scannedBookUrls.isNotEmpty()) return false

    val hasExistingAvailableSeries =
      seriesRepository
        .findAllNotDeletedByLibraryIdAndUrlNotIn(library.id, emptyList())
        .isNotEmpty()
    if (!hasExistingAvailableSeries) return false

    val unavailableLibrary = library.copy(unavailableDate = LocalDateTime.now())
    libraryRepository.update(unavailableLibrary)
    eventPublisher.publishEvent(DomainEvent.LibraryUpdated(unavailableLibrary))
    logger.warn { "Scan returned no books while library has existing content, marking library unavailable and skipping destructive cleanup: ${library.name}" }
    return true
  }

  private fun Map<Series, List<Book>>.filterBooks(predicate: (Book) -> Boolean): Map<Series, List<Book>> =
    mapValues { (_, books) -> books.filter(predicate) }
      .filterValues { it.isNotEmpty() }

  private fun Map<Series, List<Book>>.scannedBookCount(): Int = values.sumOf { it.size }

  private fun isBookModifiedForQuota(
    scannedBook: Book,
    existingBook: Book,
  ): Boolean = scannedBook.fileLastModified.notEquals(existingBook.fileLastModified, ChronoUnit.HOURS)

  /**
   * This will try to match newSeries with a deleted series.
   * Series are matched if:
   * - they have the same number of books
   * - all the books are matched by file size and file hash
   *
   * If a series is matched, the following will be restored from the deleted series to the new series:
   * - Collections
   * - Metadata. The metadata title will only be copied if locked. If not locked, the folder name is used.
   * - all books, via #tryRestoreBooks
   */
  private fun tryRestoreSeries(
    newSeries: Series,
    newBooks: List<Book>,
  ) {
    logger.info { "Try to restore series: $newSeries" }
    val bookSizes = newBooks.map { it.fileSize }

    val deletedCandidates =
      seriesRepository
        .findAll(SearchCondition.Deleted(SearchOperator.IsTrue), SearchContext.empty(), Pageable.unpaged())
        .content
        .mapNotNull { deletedCandidate ->
          val deletedBooks = bookRepository.findAllBySeriesId(deletedCandidate.id)
          val deletedBooksSizes = deletedBooks.map { it.fileSize }
          if (newBooks.size == deletedBooks.size && bookSizes.containsAll(deletedBooksSizes) && deletedBooksSizes.containsAll(bookSizes) && deletedBooks.all { it.fileHash.isNotBlank() }) {
            deletedCandidate to deletedBooks
          } else {
            null
          }
        }
    logger.debug { "Deleted series candidates: $deletedCandidates" }

    if (deletedCandidates.isNotEmpty()) {
      val newBooksWithHash = newBooks.map { book -> bookRepository.findByIdOrNull(book.id)!!.copy(fileHash = hasher.computeHash(book.path)) }
      bookRepository.update(newBooksWithHash)

      val match =
        deletedCandidates.find { (_, books) ->
          books.map { it.fileHash }.containsAll(newBooksWithHash.map { it.fileHash }) && newBooksWithHash.map { it.fileHash }.containsAll(books.map { it.fileHash })
        }

      if (match != null) {
        // restore series
        logger.info { "Match found, restore $match into $newSeries" }
        transactionTemplate.executeWithoutResult {
          // copy metadata
          seriesMetadataRepository.findById(match.first.id).let { deleted ->
            val newlyAdded = seriesMetadataRepository.findById(newSeries.id)
            seriesMetadataRepository.update(
              deleted.copy(
                seriesId = newSeries.id,
                title = if (deleted.titleLock) deleted.title else newlyAdded.title,
                titleSort = if (deleted.titleSortLock) deleted.titleSort else newlyAdded.titleSort,
              ),
            )
          }

          // copy user uploaded thumbnails
          thumbnailSeriesRepository.findAllBySeriesIdIdAndType(match.first.id, ThumbnailSeries.Type.USER_UPLOADED).forEach { deleted ->
            thumbnailSeriesRepository.update(deleted.copy(seriesId = newSeries.id))
          }

          // replace deleted series by new series in collections
          collectionRepository
            .findAllContainingSeriesId(match.first.id, SearchContext.empty())
            .forEach { col ->
              collectionRepository.update(
                col.copy(
                  seriesIds = col.seriesIds.map { if (it == match.first.id) newSeries.id else it },
                ),
              )
            }

          tryRestoreBooks(newBooksWithHash)

          // delete upgraded series
          seriesLifecycle.deleteMany(listOf(match.first))
        }
      }
    }
  }

  /**
   * This will try to match each book in newBooks with a deleted book.
   * Books are matched by file size, then by file hash.
   *
   * If a book is matched, the following will be restored from the deleted book to the new book:
   * - Media
   * - Read Progress
   * - Read Lists
   * - Metadata. The metadata title will only be copied if locked. If not locked, the filename is used, but a refresh for Title will be requested.
   */
  private fun tryRestoreBooks(newBooks: List<Book>) {
    logger.info { "Try to restore books: $newBooks" }
    newBooks.forEach { bookToAdd ->
      // try to find a deleted book that matches the file size
      val deletedCandidates = bookRepository.findAllDeletedByFileSize(bookToAdd.fileSize).filter { it.fileHash.isNotBlank() }
      logger.debug { "Deleted candidates: $deletedCandidates" }

      if (deletedCandidates.isNotEmpty()) {
        // if the book has no hash, compute the hash and store it
        val bookWithHash =
          if (bookToAdd.fileHash.isNotBlank())
            bookToAdd
          else
            bookRepository.findByIdOrNull(bookToAdd.id)!!.copy(fileHash = hasher.computeHash(bookToAdd.path)).also { bookRepository.update(it) }

        val match = deletedCandidates.find { it.fileHash == bookWithHash.fileHash }

        if (match != null) {
          // restore book
          logger.info { "Match found, restore $match into $bookWithHash" }
          transactionTemplate.executeWithoutResult {
            // copy koreader hash
            bookRepository.update(bookWithHash.copy(fileHashKoreader = match.fileHashKoreader))

            // copy media
            mediaRepository.copy(match.id, bookWithHash.id)

            // copy generated and user uploaded thumbnails
            thumbnailBookRepository.findAllByBookIdAndType(match.id, setOf(ThumbnailBook.Type.GENERATED, ThumbnailBook.Type.USER_UPLOADED)).forEach { deleted ->
              thumbnailBookRepository.update(deleted.copy(bookId = bookWithHash.id))
            }

            // copy metadata
            bookMetadataRepository.findById(match.id).let { deleted ->
              val newlyAdded = bookMetadataRepository.findById(bookWithHash.id)
              bookMetadataRepository.update(
                deleted.copy(
                  bookId = bookWithHash.id,
                  title = if (deleted.titleLock) deleted.title else newlyAdded.title,
                ),
              )
              if (!deleted.titleLock) taskEmitter.refreshBookMetadata(bookWithHash, setOf(BookMetadataPatchCapability.TITLE))
            }

            // copy read progress
            readProgressRepository
              .findAllByBookId(match.id)
              .map { it.copy(bookId = bookWithHash.id) }
              .forEach { readProgressRepository.save(it) }

            // replace deleted book by new book in read lists
            readListRepository
              .findAllContainingBookId(match.id, SearchContext.empty())
              .forEach { rl ->
                readListRepository.update(
                  rl.copy(
                    bookIds =
                      rl.bookIds.values
                        .map { if (it == match.id) bookWithHash.id else it }
                        .toIndexedMap(),
                  ),
                )
              }

            // delete soft-deleted book
            bookLifecycle.deleteOne(match)
          }
        }
      }
    }
  }

  fun emptyTrash(library: Library) {
    logger.info { "Empty trash for library: $library" }

    val seriesToDelete =
      seriesRepository
        .findAll(
          SearchCondition.AllOfSeries(
            SearchCondition.LibraryId(SearchOperator.Is(library.id)),
            SearchCondition.Deleted(SearchOperator.IsTrue),
          ),
          SearchContext.empty(),
          Pageable.unpaged(),
        ).content
    seriesLifecycle.deleteMany(seriesToDelete)

    val booksToDelete =
      bookRepository
        .findAll(
          SearchCondition.AllOfBook(
            SearchCondition.LibraryId(SearchOperator.Is(library.id)),
            SearchCondition.Deleted(SearchOperator.IsTrue),
          ),
          SearchContext.empty(),
          Pageable.unpaged(),
        ).content
    bookLifecycle.deleteMany(booksToDelete)
    booksToDelete.map { it.seriesId }.distinct().forEach { seriesId ->
      seriesRepository.findByIdOrNull(seriesId)?.let { seriesLifecycle.sortBooks(it) }
    }

    cleanupEmptySets()
  }

  private fun cleanupEmptySets() {
    if (komgaSettingsProvider.deleteEmptyCollections) {
      collectionLifecycle.deleteEmptyCollections()
    }

    if (komgaSettingsProvider.deleteEmptyReadLists) {
      readListLifecycle.deleteEmptyReadLists()
    }
  }
}
