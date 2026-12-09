// Функциональность и стабильность: обработка ошибок.

package com.example.recipebook.data

import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

open class SourceError : Exception()

class NetworkError : SourceError()

class HttpError(val code: Int) : SourceError()

class DataError : SourceError()

suspend fun <T> apiCall(block: suspend () -> T): T =
    try {
        block()
    } catch (e: HttpException) {
        throw HttpError(e.code())
    } catch (e: IOException) {
        throw NetworkError()
    } catch (e: SerializationException) {
        throw DataError()
    }
