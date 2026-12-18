package com.kisnediya.app.data

import com.kisnediya.app.domain.CopyRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/**
 * The UI only talks to this interface.
 * BACKEND: replace InMemoryCopyRepository with a Room + SQLCipher implementation whose
 * passphrase is wrapped by an Android Keystore key. deleteAll() must also delete that key.
 */
interface CopyRepository {
    val copies: StateFlow<List<CopyRecord>>
    suspend fun add(copy: CopyRecord)
    suspend fun delete(code: String)
    suspend fun deleteAll()
}

class InMemoryCopyRepository : CopyRepository {
    private val state = MutableStateFlow<List<CopyRecord>>(emptyList())
    override val copies: StateFlow<List<CopyRecord>> = state
    override suspend fun add(copy: CopyRecord) = state.update { it + copy }
    override suspend fun delete(code: String) = state.update { list -> list.filterNot { it.code == code } }
    override suspend fun deleteAll() { state.value = emptyList() }
}
