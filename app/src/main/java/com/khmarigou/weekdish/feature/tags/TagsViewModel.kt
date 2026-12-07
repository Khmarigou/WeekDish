package com.khmarigou.weekdish.feature.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.khmarigou.weekdish.domain.model.RecipeTag
import com.khmarigou.weekdish.domain.repository.TagRepository
import com.khmarigou.weekdish.domain.tags.TagList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TagsViewModel(private val tagRepository: TagRepository) : ViewModel() {

    private data class Edition(
        val input: String = "",
        val inputAlreadyExists: Boolean = false,
        val pendingDelete: RecipeTag? = null,
        val renamedTag: String? = null,
        val renameText: String = "",
        val showError: Boolean = false
    )

    private val edition = MutableStateFlow(Edition())

    val uiState: StateFlow<TagsUiState> = combine(
        tagRepository.observeTags(),
        tagRepository.observeMissingDefaults(),
        edition
    ) { tags, missingDefaults, current ->
        TagsUiState(
            isLoading = false,
            tags = tags,
            canRestoreDefaults = missingDefaults.isNotEmpty(),
            input = current.input,
            inputAlreadyExists = current.inputAlreadyExists,
            pendingDelete = current.pendingDelete,
            rename = current.renamedTag?.let { from ->
                RenameTagState(
                    from = from,
                    text = current.renameText,
                    mergeInto = TagList.find(
                        TagList.remove(tags.map { it.name }, from),
                        TagList.clean(current.renameText)
                    )
                )
            },
            showError = current.showError
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TagsUiState()
    )

    fun onInputChange(text: String) = edition.update { it.copy(input = text, inputAlreadyExists = false) }

    fun onAddTag() {
        val name = TagList.clean(edition.value.input)
        if (name.isEmpty()) return
        if (TagList.contains(uiState.value.tags.map { it.name }, name)) {
            edition.update { it.copy(inputAlreadyExists = true) }
            return
        }
        edition.update { it.copy(input = "") }
        launchSafely { tagRepository.addTags(listOf(name)) }
    }

    /** Only a tag used by recipes asks for a confirmation. */
    fun onDeleteClick(tag: RecipeTag) {
        if (tag.recipeCount > 0) {
            edition.update { it.copy(pendingDelete = tag) }
        } else {
            launchSafely { tagRepository.deleteTag(tag.name) }
        }
    }

    fun onConfirmDelete() {
        val tag = edition.value.pendingDelete ?: return
        onDismissDelete()
        launchSafely { tagRepository.deleteTag(tag.name) }
    }

    fun onDismissDelete() = edition.update { it.copy(pendingDelete = null) }

    fun onRenameClick(tag: RecipeTag) = edition.update { it.copy(renamedTag = tag.name, renameText = tag.name) }

    fun onRenameTextChange(text: String) = edition.update { it.copy(renameText = text) }

    fun onConfirmRename() {
        val current = edition.value
        val from = current.renamedTag ?: return
        val to = TagList.clean(current.renameText)
        if (to.isEmpty()) return
        onDismissRename()
        if (to != from) launchSafely { tagRepository.renameTag(from, to) }
    }

    fun onDismissRename() = edition.update { it.copy(renamedTag = null, renameText = "") }

    fun onRestoreDefaults() = launchSafely { tagRepository.restoreDefaults() }

    fun onErrorShown() = edition.update { it.copy(showError = false) }

    private fun launchSafely(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                edition.update { it.copy(showError = true) }
            }
        }
    }
}
