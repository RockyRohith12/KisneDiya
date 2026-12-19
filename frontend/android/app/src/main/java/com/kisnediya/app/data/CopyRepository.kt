package com.kisnediya.app.data

import com.kisnediya.app.domain.CopyRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Result of checking the log's chain of seals. */
data class LogIntegrity(val ok: Boolean, val records: Int, val message: String)

/** The UI only talks to this interface. The real app uses SecureCopyRepository. */
interface CopyRepository {
    val copies: StateFlow<List<CopyRecord>>
    val integrity: StateFlow<LogIntegrity>
    suspend fun add(copy: CopyRecord)
    suspend fun delete(code: String)
    suspend fun deleteAll()
}

/** For previews and tests only: forgets everything when the app closes. */
class InMemoryCopyRepository : CopyRepository {
    private val state = MutableStateFlow<List<CopyRecord>>(emptyList())
    override val copies: StateFlow<List<CopyRecord>> = state
    override val integrity: StateFlow<LogIntegrity> =
        MutableStateFlow(LogIntegrity(true, 0, "Test log in memory, not saved."))
    override suspend fun add(copy: CopyRecord) = state.update { it + copy }
    override suspend fun delete(code: String) = state.update { list -> list.filterNot { it.code == code } }
    override suspend fun deleteAll() { state.value = emptyList() }
}
