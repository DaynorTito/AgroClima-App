package com.example.agroclima.core.result

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException

suspend fun <T> safeApiCall(
    isPublicRequest: Boolean = false,
    call: suspend () -> T
): AppResult<T> =
    try {
        AppResult.Success(call())
    } catch (exception: CancellationException) {
        throw exception
    } catch (exception: HttpException) {
        AppResult.Failure(ErrorMapper.map(exception, isPublicRequest))
    } catch (_: IOException) {
        AppResult.Failure(AppError.Network)
    } catch (exception: SerializationException) {
        AppResult.Failure(AppError.Unexpected(exception))
    } catch (exception: Exception) {
        AppResult.Failure(AppError.Unexpected(exception))
    }
