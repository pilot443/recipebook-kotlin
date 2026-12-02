// Интерфейс: управление состоянием. Функциональность и стабильность: обработка ошибок.

package com.example.recipebook.ui

import com.example.recipebook.R
import com.example.recipebook.data.DataError
import com.example.recipebook.data.HttpError
import com.example.recipebook.data.NetworkError

sealed interface Load<out T> {
    data object Loading : Load<Nothing>
    data class Failed(val message: Int, val arg: Int? = null) : Load<Nothing>
    data class Ready<T>(val data: T) : Load<T>
}

suspend fun <T> runLoad(block: suspend () -> T): Load<T> =
    try {
        Load.Ready(block())
    } catch (e: NetworkError) {
        Load.Failed(R.string.error_network)
    } catch (e: HttpError) {
        Load.Failed(R.string.error_http, e.code)
    } catch (e: DataError) {
        Load.Failed(R.string.error_data)
    }

fun instructionSteps(text: String): List<String> =
    text.lines()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .filterNot { Regex("(?i)^step\\s*\\d+\\W*$").matches(it) }
