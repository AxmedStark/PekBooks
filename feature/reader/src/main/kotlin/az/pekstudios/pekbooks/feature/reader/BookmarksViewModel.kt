package az.pekstudios.pekbooks.feature.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import az.pekstudios.pekbooks.core.domain.repository.BookmarkRepository
import az.pekstudios.pekbooks.core.model.BookId
import az.pekstudios.pekbooks.core.model.Bookmark
import az.pekstudios.platform.common.ApplicationScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Changes are not made in the scope of this screen: they have to be saved even when the user leaves right after. */
@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val repository: BookmarkRepository,
    @ApplicationScope private val applicationScope: CoroutineScope,
) : ViewModel() {

    private val bookId = MutableStateFlow<BookId?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val bookmarks: StateFlow<List<Bookmark>> = bookId.filterNotNull()
        .flatMapLatest(repository::all)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun open(id: BookId) {
        bookId.value = id
    }

    /** Marks the page, or takes its mark off. */
    fun toggle(page: Bookmark) {
        val id = bookId.value ?: return
        val marks = bookmarks.value.filter { it.isSamePageAs(page) }
        applicationScope.launch {
            if (marks.isEmpty()) repository.add(id, page) else marks.forEach { repository.remove(id, it) }
        }
    }

    fun remove(bookmark: Bookmark) {
        val id = bookId.value ?: return
        applicationScope.launch { repository.remove(id, bookmark) }
    }
}
