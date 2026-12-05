package com.khmarigou.weekdish.feature.settings

import com.khmarigou.weekdish.data.backup.BackupFileGateway
import com.khmarigou.weekdish.domain.model.OptionalTab
import com.khmarigou.weekdish.domain.model.ThemeMode
import com.khmarigou.weekdish.domain.recipesearch.RecipeWebSearch
import com.khmarigou.weekdish.domain.repository.AppLanguage
import com.khmarigou.weekdish.domain.repository.AppLanguageRepository
import com.khmarigou.weekdish.domain.repository.BackupRepository
import com.khmarigou.weekdish.domain.repository.InvalidBackupException
import com.khmarigou.weekdish.domain.update.AvailableUpdate
import com.khmarigou.weekdish.domain.update.UpdateState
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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val settings = FakeAppSettingsRepository()
    private val backupRepository = mockk<BackupRepository>(relaxUnitFun = true)
    private val gateway = mockk<BackupFileGateway>(relaxUnitFun = true)
    private val updates = FakeUpdateRepository()
    private val languageRepository = object : AppLanguageRepository {
        var selected = AppLanguage.SYSTEM
        override fun selectedLanguage() = selected
        override fun selectLanguage(language: AppLanguage) {
            selected = language
        }
    }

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
            clock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneOffset.UTC),
            languageRepository = languageRepository,
            updateRepository = updates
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
    fun `optional tabs can be hidden and shown again`() = runTest {
        val viewModel = createViewModel()

        viewModel.onTabVisibilityChange(OptionalTab.SHOPPING, visible = false)
        viewModel.onTabVisibilityChange(OptionalTab.PANTRY, visible = false)
        viewModel.onTabVisibilityChange(OptionalTab.SHOPPING, visible = true)
        advanceUntilIdle()

        assertEquals(setOf(OptionalTab.PANTRY), viewModel.uiState.value.settings.hiddenTabs)
    }

    @Test
    fun `export writes the archive to the chosen document`() = runTest {
        val output = ByteArrayOutputStream()
        coEvery { gateway.write("content://doc/1", any()) } coAnswers {
            secondArg<suspend (OutputStream) -> Unit>().invoke(output)
        }
        val viewModel = createViewModel()
        assertEquals("weekdish-sauvegarde-2026-12-02.zip", viewModel.exportFileName("weekdish-sauvegarde"))

        viewModel.onExportTo("content://doc/1")
        advanceUntilIdle()

        coVerify { backupRepository.exportArchive(output) }
        assertEquals(SettingsMessage.EXPORTED, viewModel.uiState.value.message)
        assertFalse(viewModel.uiState.value.isBackupInProgress)
    }

    @Test
    fun `import asks for confirmation before replacing data`() = runTest {
        val input = ByteArrayInputStream(ByteArray(0))
        coEvery { gateway.read("content://doc/2", any()) } coAnswers {
            secondArg<suspend (InputStream) -> Unit>().invoke(input)
        }
        val viewModel = createViewModel()

        viewModel.onImportFileChosen("content://doc/2")
        advanceUntilIdle()
        assertEquals("content://doc/2", viewModel.uiState.value.pendingImportUri)
        coVerify(exactly = 0) { backupRepository.importArchive(any()) }

        viewModel.onDismissImport()
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.pendingImportUri)

        viewModel.onImportFileChosen("content://doc/2")
        viewModel.onConfirmImport()
        advanceUntilIdle()
        coVerify { backupRepository.importArchive(input) }
        assertEquals(SettingsMessage.IMPORTED, viewModel.uiState.value.message)
    }

    @Test
    fun `invalid backup and io failures show distinct messages`() = runTest {
        coEvery { gateway.read("content://bad", any()) } coAnswers {
            secondArg<suspend (InputStream) -> Unit>().invoke(ByteArrayInputStream(ByteArray(0)))
        }
        coEvery { backupRepository.importArchive(any()) } throws InvalidBackupException("bad")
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
        fun sites() = viewModel.uiState.value.settings.recipeSearchSites()
        assertEquals(RecipeWebSearch.FRENCH_SITES, sites())

        viewModel.onSearchSiteInputChange("https://www.Cuisine-Libre.org/recettes")
        viewModel.onAddSearchSite()
        advanceUntilIdle()
        assertEquals("cuisine-libre.org", sites().last())
        assertEquals("", viewModel.uiState.value.searchSiteInput)

        // Adding a site already in the list changes nothing.
        viewModel.onSearchSiteInputChange("marmiton.org")
        viewModel.onAddSearchSite()
        advanceUntilIdle()
        assertEquals(RecipeWebSearch.FRENCH_SITES.size + 1, sites().size)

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
        assertEquals(RecipeWebSearch.FRENCH_SITES, sites())
    }

    @Test
    fun `language starts from the saved choice and applies a new one`() = runTest {
        languageRepository.selected = AppLanguage.FRENCH
        val viewModel = createViewModel()
        advanceUntilIdle()
        assertEquals(AppLanguage.FRENCH, viewModel.uiState.value.language)

        viewModel.onLanguageChange(AppLanguage.ENGLISH)
        advanceUntilIdle()
        assertEquals(AppLanguage.ENGLISH, languageRepository.selected)
        assertEquals(AppLanguage.ENGLISH, viewModel.uiState.value.language)
    }

    @Test
    fun `update check can be turned off and back on, which checks again`() = runTest {
        val update = AvailableUpdate(version = "1.3.0", releasePageUrl = "https://example.org")
        updates.state.value = UpdateState.Available(update, seen = false)
        val viewModel = createViewModel()
        assertEquals(UpdateState.Available(update, seen = false), viewModel.uiState.value.updates.state)

        viewModel.onCheckUpdatesChange(false)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.updates.checkEnabled)
        assertEquals(UpdateState.None, viewModel.uiState.value.updates.state)

        viewModel.onCheckUpdatesChange(true)
        advanceUntilIdle()
        assertEquals(1, updates.checks)

        viewModel.onUpdateShown("1.3.0")
        advanceUntilIdle()
        assertEquals("1.3.0", updates.seenVersion)
    }
}
