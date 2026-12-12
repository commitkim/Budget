package com.geonwoo.budget.ui.search

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import com.geonwoo.budget.data.mapper.TransactionWithCategoryDomain
import com.geonwoo.budget.data.repository.TransactionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import org.orbitmvi.orbit.OrbitContainer
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer
import javax.inject.Inject

@Immutable
data class SearchState(
    val query: String = "",
    val results: List<TransactionWithCategoryDomain> = emptyList(),
)

sealed interface SearchAction {
    data class SetQuery(val query: String) : SearchAction
}

sealed interface SearchEvent

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repo: TransactionRepository
) : ViewModel(), OrbitContainerHost<SearchState, SearchState, SearchEvent> {

    private val queryFlow = MutableStateFlow("")

    override val container: OrbitContainer<SearchState, SearchState, SearchEvent> = orbitContainer(SearchState()) {
        repeatOnSubscription {
            queryFlow
                .debounce(180L)
                .flatMapLatest { q ->
                    if (q.isBlank()) flowOf(emptyList()) else repo.search(q.trim())
                }
                .collect { list ->
                    reduce { state.copy(results = list) }
                }
        }
    }

    fun onAction(action: SearchAction) = intent {
        when (action) {
            is SearchAction.SetQuery -> {
                queryFlow.value = action.query
                reduce { state.copy(query = action.query) }
            }
        }
    }
}
