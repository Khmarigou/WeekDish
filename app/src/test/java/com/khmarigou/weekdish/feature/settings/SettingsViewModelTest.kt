package com.khmarigou.weekdish.feature.settings

import com.khmarigou.weekdish.data.backup.BackupFileGateway
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import com.khmarigou.weekdish.domain.repository.BackupRepository
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val settings = FakeAppSettingsRepository()
    private val backupRepository = mockk<BackupRepository>(relaxUnitFun = true)
    private val gateway = mockk<BackupFileGateway>(relaxUnitFun = true)

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun TestScope.createViewModel(): SettingsViewModel {
        val viewModel = SettingsViewModel(
            settingsRepository = settings,
            backupRepository = backupRepository,
            backupFileGateway = gateway,
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC)
        )
        viewModel.uiState.launchIn(backgroundScope)
        advanceUntilIdle()
        return viewModel
    }

    @Test
    fun `appearance and default servings are saved`() = runTest {
        val viewModel = createViewModel()

        viewModel.onThemeModeChange(ThemeMode.LIGHT)
        viewModel.onDynamicColorChange(false)
        viewModel.onIncrementDefaultServings()
        advanceUntilIdle()

        val state = viewModel.uiState.value.settings
        assertEquals(ThemeMode.LIGHT, state.themeMode)
        assertFalse(state.dynamicColor)
        assertEquals(3, state.defaultServings)

        repeat(5) {
            viewModel.onDecrementDefaultServings()
            advanceUntilIdle()
        }
        assertEquals(1, viewModel.uiState.value.settings.defaultServings)
    }

    @Test
    fun `export writes the json to the chosen document`() = runTest {
        coEvery { backupRepository.exportJson() } returns "{json}"
        val viewModel = createViewModel()
        assertEquals("weekdish-sauvegarde-2026-12-02.json", viewModel.exportFileName())

        viewModel.onExportTo("content://doc/1")
        advanceUntilIdle()

        coVerify { gateway.write("content://doc/1", "{json}") }
        assertEquals(SettingsMessage.EXPORTED, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isBackupInProgress)
    }

    @Test
    fun `import asks for confirmation before replacing data`() = runTest {
        coEvery { gateway.read("content://doc/2") } returns "{backup}"
        val viewModel = createViewModel()

        viewModel.onImportFileChosen("content://doc/2")
        advanceUntilIdle()
        assertEquals("content://doc/2", viewModel.uiState.value.pendingImportUri)
        coVerify(exactly = 0) { backupRepository.importJson(any()) }

        viewModel.onDismissImport()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pendingImportUri)

        viewModel.onImportFileChosen("content://doc/2")
        viewModel.onConfirmImport()
        advanceUntilIdle()
        coVerify { backupRepository.importJson("{backup}") }
        assertEquals(SettingsMessage.IMPORTED, viewModel.uiState.value.message)
    }

    @Test
    fun `invalid backup and io failures show distinct messages`() = runTest {
        coEvery { gateway.read("content://bad") } returns "nope"
        coEvery { backupRepository.importJson("nope") } throws InvalidBackupException("bad")
        coEvery { backupRepository.exportJson() } returns "{}"
        coEvery { gateway.write(any(), any()) } throws IOException("disk full")
        val viewModel = createViewModel()

        viewModel.onImportFileChosen("content://bad")
        viewModel.onConfirmImport()
        advanceUntilIdle()
        assertEquals(SettingsMessage.INVALID_BACKUP, viewModel.uiState.value.message)

        viewModel.onMessageShown()
        viewModel.onExportTo("content://doc/3")
        advanceUntilIdle()
        assertEquals(SettingsMessage.ERROR, viewModel.uiState.value.message)
    }

    @Test
    fun `search sites can be added, removed and reset`() = runTest {
        val viewModel = createViewModel()
        fun sites() = viewModel.uiState.value.settings.recipeSearchSites
        assertEquals(RecipeWebSearch.DEFAULT_SITES, sites())

        viewModel.onSearchSiteInputChange("https://www.Cuisine-Libre.org/recettes")
        viewModel.onAddSearchSite()
        advanceUntilIdle()
        assertEquals("cuisine-libre.org", sites().last())
        assertEquals("", viewModel.uiState.value.searchSiteInput)

        // Adding a site already in the list changes nothing.
        viewModel.onSearchSiteInputChange("marmiton.org")
        viewModel.onAddSearchSite()
        advanceUntilIdle()
        assertEquals(RecipeWebSearch.DEFAULT_SITES.size + 1, sites().size)

        viewModel.onSearchSiteInputChange("pas un site")
        viewModel.onAddSearchSite()
        advanceUntilIdle()
        assertEquals(SettingsMessage.INVALID_SITE, viewModel.uiState.value.message)
        assertEquals("pas un site", viewModel.uiState.value.searchSiteInput)

        viewModel.onRemoveSearchSite("marmiton.org")
        advanceUntilIdle()
        assertFalse("marmiton.org" in sites())

        viewModel.onResetSearchSites()
        advanceUntilIdle()
        assertEquals(RecipeWebSearch.DEFAULT_SITES, sites())
    }
}
