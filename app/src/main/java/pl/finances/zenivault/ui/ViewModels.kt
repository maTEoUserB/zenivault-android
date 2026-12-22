package pl.finances.zenivault.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import pl.finances.zenivault.data.Transaction
import pl.finances.zenivault.data.TransactionFilter
import pl.finances.zenivault.data.ZeniVaultApi
import pl.finances.zenivault.data.userMessage

/** Dane ekranu pobierane z serwera. Poprzednie dane zostają widoczne podczas odświeżania. */
open class LoadViewModel<T : Any>(private val loader: suspend () -> T) : ViewModel() {
    var data by mutableStateOf<T?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    private var job: Job? = null

    fun load() {
        job?.cancel()
        job = viewModelScope.launch {
            loading = true
            error = null
            try {
                data = loader()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.userMessage()
            }
            loading = false
        }
    }
}

class TransactionsViewModel private constructor(
    private val api: ZeniVaultApi,
    private val current: FilterHolder,
) : LoadViewModel<List<Transaction>>({ api.transactions(current.filter) }) {
    constructor(api: ZeniVaultApi) : this(api, FilterHolder())

    val filter get() = current.filter

    fun applyFilter(newFilter: TransactionFilter) {
        current.filter = newFilter
        load()
    }

    private class FilterHolder {
        var filter by mutableStateOf(TransactionFilter())
    }
}

/** Pojedyncza operacja zmieniająca dane, np. wysłanie formularza. Blokuje podwójne kliknięcia. */
class ActionViewModel : ViewModel() {
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var done by mutableStateOf(false)
        private set

    fun run(action: suspend () -> Unit) {
        if (busy || done) return
        busy = true
        error = null
        viewModelScope.launch {
            try {
                action()
                done = true
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.userMessage()
            } finally {
                busy = false
            }
        }
    }

    fun reset() {
        done = false
        error = null
    }
}
