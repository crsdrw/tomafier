package com.tomafier.ui

import android.database.sqlite.SQLiteException
import androidx.annotation.StringRes
import com.tomafier.R
import com.tomafier.domain.model.CatalogFailure
import com.tomafier.domain.model.CatalogService
import com.tomafier.domain.model.ServiceProblem
import java.io.IOException
import java.security.GeneralSecurityException

internal data class UiProblem(@StringRes val message: Int, @StringRes val service: Int? = null) {
    val needsSettings: Boolean
        get() = message == R.string.missing_credentials || message == R.string.authorization_failed
}

internal sealed interface CatalogOutcome<out T> {
    data class Success<T>(val value: T) : CatalogOutcome<T>

    data class Error(val problem: UiProblem) : CatalogOutcome<Nothing>
}

internal suspend fun <T> catalogOperation(block: suspend () -> T): CatalogOutcome<T> =
    try {
        CatalogOutcome.Success(block())
    } catch (failure: CatalogFailure) {
        CatalogOutcome.Error(failure.problem.toUiProblem(failure.service))
    } catch (_: GeneralSecurityException) {
        CatalogOutcome.Error(UiProblem(R.string.settings_error))
    } catch (_: IOException) {
        CatalogOutcome.Error(UiProblem(R.string.local_data_error))
    } catch (_: SQLiteException) {
        CatalogOutcome.Error(UiProblem(R.string.local_data_error))
    } catch (_: IllegalArgumentException) {
        CatalogOutcome.Error(UiProblem(R.string.invalid_article))
    }

internal fun ServiceProblem.toUiProblem(service: CatalogService): UiProblem {
    val name =
        when (service) {
            CatalogService.OPEN_ROUTER -> R.string.openrouter
            CatalogService.TMDB -> R.string.tmdb
            CatalogService.MDB_LIST -> R.string.mdblist
        }
    val message =
        when (this) {
            ServiceProblem.MISSING_CREDENTIAL -> R.string.missing_credentials
            ServiceProblem.AUTHORIZATION -> R.string.authorization_failed
            ServiceProblem.QUOTA -> R.string.quota_hit
            ServiceProblem.NETWORK -> R.string.network_failed
            ServiceProblem.INVALID_RESPONSE,
            ServiceProblem.UNAVAILABLE,
            ServiceProblem.REQUEST_REJECTED -> R.string.service_failed
        }
    return UiProblem(message, name)
}
