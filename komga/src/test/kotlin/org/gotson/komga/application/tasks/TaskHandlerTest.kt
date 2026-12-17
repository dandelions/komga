package org.gotson.komga.application.tasks

import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.gotson.komga.domain.model.Library
import org.gotson.komga.domain.model.makeBook
import org.gotson.komga.domain.model.makeLibrary
import org.gotson.komga.domain.persistence.BookRepository
import org.gotson.komga.domain.persistence.LibraryRepository
import org.gotson.komga.domain.persistence.SeriesRepository
import org.gotson.komga.domain.service.BookConverter
import org.gotson.komga.domain.service.BookImporter
import org.gotson.komga.domain.service.BookLifecycle
import org.gotson.komga.domain.service.BookMetadataLifecycle
import org.gotson.komga.domain.service.BookPageEditor
import org.gotson.komga.domain.service.LibraryContentLifecycle
import org.gotson.komga.domain.service.LibraryScanSummary
import org.gotson.komga.domain.service.LocalArtworkLifecycle
import org.gotson.komga.domain.service.PageHashLifecycle
import org.gotson.komga.domain.service.SeriesLifecycle
import org.gotson.komga.domain.service.SeriesMetadataLifecycle
import org.gotson.komga.infrastructure.search.SearchIndexLifecycle
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class TaskHandlerTest {
  private val taskEmitter = mockk<TaskEmitter>(relaxed = true)
  private val tasksRepository = mockk<TasksRepository>(relaxed = true)
  private val libraryRepository = mockk<LibraryRepository>()
  private val bookRepository = mockk<BookRepository>(relaxed = true)
  private val seriesRepository = mockk<SeriesRepository>(relaxed = true)
  private val libraryContentLifecycle = mockk<LibraryContentLifecycle>()
  private val bookLifecycle = mockk<BookLifecycle>(relaxed = true)
  private val bookMetadataLifecycle = mockk<BookMetadataLifecycle>(relaxed = true)
  private val seriesLifecycle = mockk<SeriesLifecycle>(relaxed = true)
  private val seriesMetadataLifecycle = mockk<SeriesMetadataLifecycle>(relaxed = true)
  private val localArtworkLifecycle = mockk<LocalArtworkLifecycle>(relaxed = true)
  private val bookImporter = mockk<BookImporter>(relaxed = true)
  private val bookConverter = mockk<BookConverter>(relaxed = true)
  private val bookPageEditor = mockk<BookPageEditor>(relaxed = true)
  private val searchIndexLifecycle = mockk<SearchIndexLifecycle>(relaxed = true)
  private val pageHashLifecycle = mockk<PageHashLifecycle>(relaxed = true)
  private val meterRegistry = SimpleMeterRegistry()

  private val taskHandler =
    TaskHandler(
      taskEmitter,
      tasksRepository,
      libraryRepository,
      bookRepository,
      seriesRepository,
      libraryContentLifecycle,
      bookLifecycle,
      bookMetadataLifecycle,
      seriesLifecycle,
      seriesMetadataLifecycle,
      localArtworkLifecycle,
      bookImporter,
      bookConverter,
      bookPageEditor,
      searchIndexLifecycle,
      pageHashLifecycle,
      meterRegistry,
    )

  @BeforeEach
  fun clearMockCalls() {
    clearMocks(taskEmitter, libraryContentLifecycle, answers = false)
    every { tasksRepository.exists(any(), any()) } returns true
  }

  @Test
  fun `given library without root when handling scan task then it is skipped`() {
    val library = Library("group", null)
    every { libraryRepository.findByIdOrNull(library.id) } returns library

    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false))

    verify(exactly = 0) { libraryContentLifecycle.scanRootFolder(any(), any()) }
  }

  @Test
  fun `given scan-only task when handling scan task then analysis and post-processing are skipped`() {
    val library = makeLibrary(id = "library-scan-only")
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false, bypassDailyFileLimit = true, forceRescan = true) } returns
      LibraryScanSummary(limited = false, scannedBookCount = 1, countedBookCount = 1, bookIdsToAnalyze = setOf("book1"))

    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, scanOnly = true))

    verify(exactly = 1) { libraryContentLifecycle.scanRootFolder(library, false, bypassDailyFileLimit = true, forceRescan = true) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Library>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Collection<String>>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownOutdatedAndErrorBooks(any<Library>()) }
    verify(exactly = 0) { taskEmitter.repairExtensions(any(), any()) }
    verify(exactly = 0) { taskEmitter.findBooksToConvert(any(), any()) }
  }

  @Test
  fun `given library with root and children when handling scan task then the library itself is scanned`() {
    val library = makeLibrary(id = "parent")
    val child = makeLibrary(id = "child").copy(parentId = library.id)
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns listOf(child)
    every { libraryRepository.findAllByParentId(child.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(limited = false, scannedBookCount = 0, countedBookCount = 0)

    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false))

    verify(exactly = 1) { libraryContentLifecycle.scanRootFolder(library, false) }
    verify(exactly = 0) { libraryContentLifecycle.scanRootFolder(child, false) }
  }

  @Test
  fun `given child library with root when handling its scan task then the child is scanned`() {
    val child = makeLibrary(id = "child").copy(parentId = "parent")
    every { libraryRepository.findByIdOrNull(child.id) } returns child
    every { libraryContentLifecycle.scanRootFolder(child, false) } returns
      LibraryScanSummary(limited = false, scannedBookCount = 0, countedBookCount = 0)

    taskHandler.handleTask(Task.ScanLibrary(child.id, scanDeep = false))

    verify(exactly = 1) { libraryContentLifecycle.scanRootFolder(child, false) }
  }

  @Test
  fun `given scan-only task bypasses quota and never schedules a continuation`() {
    val library = makeLibrary(id = "limited-scan-only")
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false, bypassDailyFileLimit = true, forceRescan = true) } returns
      LibraryScanSummary(limited = false, scannedBookCount = 1, countedBookCount = 1, bookIdsToAnalyze = setOf("book1"))

    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7, scanOnly = true))

    verify(exactly = 1) { libraryContentLifecycle.scanRootFolder(library, false, bypassDailyFileLimit = true, forceRescan = true) }
    verify(exactly = 0) { taskEmitter.scanLibraryTomorrow(any(), any(), any()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Library>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Collection<String>>()) }
  }

  @Test
  fun `given scan reaches daily file limit when handling scan task then continuation is scheduled`() {
    // given
    val library = makeLibrary(id = "library1")
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(limited = true, scannedBookCount = 1, countedBookCount = 1, bookIdsToAnalyze = setOf("book1"))

    // when
    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7))

    // then
    verify(exactly = 1) { taskEmitter.scanLibraryTomorrow(library.id, false, 7) }
    verify(exactly = 1) { taskEmitter.analyzeUnknownAndOutdatedBooks(setOf("book1")) }
  }

  @Test
  fun `given limited scan persists books without counted books when handling scan task then analysis is scheduled`() {
    // given
    val library = makeLibrary(id = "library1")
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(limited = true, scannedBookCount = 1, countedBookCount = 0, bookIdsToAnalyze = setOf("book1"))

    // when
    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7))

    // then
    verify(exactly = 1) { taskEmitter.scanLibraryTomorrow(library.id, false, 7) }
    verify(exactly = 1) { taskEmitter.analyzeUnknownAndOutdatedBooks(setOf("book1")) }
  }

  @Test
  fun `given limited scan does not visit books when handling scan task then library analysis is still scheduled`() {
    // given
    val library = makeLibrary(id = "library1")
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(limited = true, scannedBookCount = 0, countedBookCount = 0)

    // when
    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7))

    // then
    verify(exactly = 1) { taskEmitter.scanLibraryTomorrow(library.id, false, 7) }
    verify(exactly = 1) { taskEmitter.analyzeUnknownAndOutdatedBooks(library) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Collection<String>>()) }
    verify(exactly = 0) { taskEmitter.repairExtensions(any(), any()) }
  }

  @Test
  fun `given library recovered from unavailable when handling scan task with book ids then error books are scheduled for analysis`() {
    // given
    val library = makeLibrary(id = "library1")
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(
        limited = false,
        scannedBookCount = 1,
        countedBookCount = 1,
        bookIdsToAnalyze = setOf("book1"),
        recoveredFromUnavailable = true,
      )

    // when
    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7))

    // then
    verify(exactly = 1) { taskEmitter.analyzeUnknownOutdatedAndErrorBooks(setOf("book1")) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Collection<String>>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownBooks(any<Collection<String>>()) }
  }

  @Test
  fun `given library recovered from unavailable when handling scan task without book ids then error books are scheduled for library analysis`() {
    // given
    val library = makeLibrary(id = "library1")
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(
        limited = false,
        scannedBookCount = 0,
        countedBookCount = 0,
        recoveredFromUnavailable = true,
      )

    // when
    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7))

    // then
    verify(exactly = 1) { taskEmitter.analyzeUnknownOutdatedAndErrorBooks(library) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Library>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownBooks(any<Library>()) }
  }

  @Test
  fun `given library scan without analysis when handling scan task then only new books are excluded`() {
    val library = makeLibrary(id = "library-without-analysis").copy(scanWithoutAnalysis = true)
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(
        limited = false,
        scannedBookCount = 2,
        countedBookCount = 2,
        bookIdsToAnalyze = setOf("existing-book", "new-book"),
        newBookIds = setOf("new-book"),
      )

    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false))

    verify(exactly = 1) { libraryContentLifecycle.scanRootFolder(library, false) }
    verify(exactly = 1) {
      taskEmitter.analyzeUnknownAndOutdatedBooksExcept(
        setOf("existing-book", "new-book"),
        setOf("new-book"),
        includePartial = true,
      )
    }
  }

  @Test
  fun `given library scans only new books when handling scan task then pending books are scheduled for analysis`() {
    // given
    val library = makeLibrary(id = "library1").copy(scanOnlyNewBooks = true)
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(limited = false, scannedBookCount = 2, countedBookCount = 2, bookIdsToAnalyze = setOf("book1", "book2"))

    // when
    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7))

    // then
    verify(exactly = 1) { taskEmitter.analyzeUnknownOutdatedAndErrorBooks(setOf("book1", "book2")) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Collection<String>>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownBooks(any<Collection<String>>()) }
    verify(exactly = 0) { taskEmitter.repairExtensions(any(), any()) }
  }

  @Test
  fun `given library scans only new books and no book ids are returned when handling scan task then pending books are scheduled`() {
    // given
    val library = makeLibrary(id = "library1").copy(scanOnlyNewBooks = true)
    every { libraryRepository.findByIdOrNull(library.id) } returns library
    every { libraryRepository.findAllByParentId(library.id) } returns emptyList()
    every { libraryContentLifecycle.scanRootFolder(library, false) } returns
      LibraryScanSummary(limited = false, scannedBookCount = 0, countedBookCount = 0)

    // when
    taskHandler.handleTask(Task.ScanLibrary(library.id, scanDeep = false, priority = 7))

    // then
    verify(exactly = 1) { taskEmitter.analyzeUnknownOutdatedAndErrorBooks(library) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownBooks(any<Collection<String>>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownAndOutdatedBooks(any<Library>()) }
    verify(exactly = 0) { taskEmitter.analyzeUnknownBooks(any<Library>()) }
    verify(exactly = 0) { taskEmitter.repairExtensions(any(), any()) }
  }

  @Test
  fun `given minimal analysis task when handling analyze task then minimal mode is passed to lifecycle`() {
    val book = makeBook("book1", id = "book1")
    every { bookRepository.findByIdOrNull(book.id) } returns book
    every { bookLifecycle.analyzeAndPersist(book, forceFull = false, minimal = true) } returns emptySet()

    taskHandler.handleTask(Task.AnalyzeBook(book.id, priority = 7, groupId = book.seriesId, minimal = true))

    verify(exactly = 1) { bookLifecycle.analyzeAndPersist(book, forceFull = false, minimal = true) }
  }

  @Test
  fun `given deleted book when handling analyze task then analysis is skipped`() {
    // given
    val book = makeBook("book1", id = "book1").copy(deletedDate = LocalDateTime.now())
    every { bookRepository.findByIdOrNull(book.id) } returns book

    // when
    taskHandler.handleTask(Task.AnalyzeBook(book.id, priority = 7, groupId = book.seriesId))

    // then
    verify(exactly = 0) { bookLifecycle.analyzeAndPersist(any()) }
    verify(exactly = 0) { taskEmitter.generateBookThumbnail(any<String>(), any()) }
  }
}
