package com.tomafier.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tomafier.R
import com.tomafier.data.html.PageSnapshot
import com.tomafier.data.html.cleanArticle
import com.tomafier.data.repository.TomafierRepository
import com.tomafier.domain.model.AnalysisStage
import com.tomafier.domain.model.ArticleInput
import com.tomafier.domain.model.ArticleResult
import com.tomafier.domain.model.ArticleSummary
import com.tomafier.domain.model.MediaType
import com.tomafier.domain.model.TitleCandidate
import com.tomafier.domain.util.ARTICLE_TEXT_LIMIT
import com.tomafier.domain.util.ArticleSource
import com.tomafier.domain.util.articleSource
import com.tomafier.domain.util.boundedText
import com.tomafier.domain.util.firstArticleUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class HomeState(
    val input: String = "",
    val asText: Boolean = false,
    val type: MediaType = MediaType.MOVIE,
    val history: List<ArticleSummary> = emptyList(),
    @StringRes val historyError: Int? = null,
)

internal data class PageRequest(val url: String, val type: MediaType, val attempt: Int = 0)

internal data class ResultState(
    val result: ArticleResult? = null,
    @StringRes val stage: Int? = null,
    val page: PageRequest? = null,
    val needsPageHelp: Boolean = false,
    val error: UiProblem? = null,
)

internal sealed interface ResultEdit {
    data object Refresh : ResultEdit

    data class Rematch(val position: Int, val candidate: TitleCandidate) : ResultEdit
}

internal class WorkspaceViewModel(private val repository: TomafierRepository) : ViewModel() {
    private val draft = MutableStateFlow(HomeState())
    val home = draft.asStateFlow()
    private val output = MutableStateFlow(ResultState())
    val results = output.asStateFlow()
    private var operation: Job? = null

    fun edit(form: HomeState) {
        draft.update {
            it.copy(
                input = form.input.take(ARTICLE_TEXT_LIMIT),
                asText = form.asText,
                type = form.type,
            )
        }
    }

    fun importText(text: String) {
        operation?.cancel()
        output.value = ResultState()
        val url = firstArticleUrl(text)
        edit(draft.value.copy(input = url ?: boundedText(text), asText = url == null))
    }

    fun enterHome() {
        operation?.cancel()
        output.value = ResultState()
        viewModelScope.launch {
            when (val read = catalogOperation { repository.history() }) {
                is CatalogOutcome.Success ->
                    draft.update { it.copy(history = read.value, historyError = null) }
                is CatalogOutcome.Error ->
                    draft.update { it.copy(historyError = read.problem.message) }
            }
        }
    }

    fun analyze() {
        val current = draft.value
        runAnalysis(R.string.checking_article) {
            when (val source = articleSource(current.input, current.asText)) {
                null -> output.value = ResultState(error = UiProblem(R.string.invalid_article))
                is ArticleSource.Text ->
                    process(ArticleInput(null, null, source.text, current.type))
                is ArticleSource.Page -> {
                    val cached = repository.prepareAnalysis(source.url, current.type)
                    output.value =
                        if (cached != null) ResultState(result = cached)
                        else
                            ResultState(
                                stage = R.string.loading_page,
                                page = PageRequest(source.url, current.type),
                            )
                }
            }
        }
    }

    fun openCached(id: Long) =
        runAnalysis(R.string.checking_article) {
            output.value =
                repository.cachedArticle(id)?.let { ResultState(result = it) }
                    ?: ResultState(error = UiProblem(R.string.article_unavailable))
        }

    fun pageCaptured(request: PageRequest, snapshot: PageSnapshot?) {
        if (output.value.page !== request) return
        runAnalysis(R.string.cleaning_article) {
            val cleaned = withContext(Dispatchers.Default) { snapshot?.cleanArticle() }
            if (cleaned == null) {
                output.value = ResultState(page = request, needsPageHelp = true)
            } else {
                process(ArticleInput(request.url, cleaned.title, cleaned.text, request.type))
            }
        }
    }

    fun retryPage() {
        val page = output.value.page ?: return
        output.value =
            ResultState(stage = R.string.loading_page, page = page.copy(attempt = page.attempt + 1))
    }

    fun editResult(edit: ResultEdit) {
        val current = output.value
        val result = current.result ?: return
        if (current.stage != null) return
        val stage =
            if (edit is ResultEdit.Refresh) R.string.fetching_scores else R.string.applying_match
        val id = result.article.id
        runAnalysis(stage, result) {
            val updated =
                when (edit) {
                    ResultEdit.Refresh -> repository.refreshRatings(id)
                    is ResultEdit.Rematch -> repository.rematch(id, edit.position, edit.candidate)
                }
            output.value = ResultState(result = updated)
        }
    }

    private suspend fun process(input: ArticleInput) {
        val result =
            repository.analyze(input) { stage ->
                output.value = ResultState(stage = stage.message())
            }
        output.value = ResultState(result = result)
    }

    private fun runAnalysis(
        @StringRes stage: Int,
        previous: ArticleResult? = null,
        block: suspend () -> Unit,
    ) {
        operation?.cancel()
        output.value = ResultState(result = previous, stage = stage)
        operation =
            viewModelScope.launch {
                val outcome = catalogOperation { block() }
                if (outcome is CatalogOutcome.Error) {
                    output.value = ResultState(result = previous, error = outcome.problem)
                }
            }
    }
}

@StringRes
private fun AnalysisStage.message() =
    when (this) {
        AnalysisStage.EXTRACTING_TITLES -> R.string.extracting_titles
        AnalysisStage.LOOKING_UP_TITLES -> R.string.looking_up_titles
        AnalysisStage.FETCHING_SCORES -> R.string.fetching_scores
    }
