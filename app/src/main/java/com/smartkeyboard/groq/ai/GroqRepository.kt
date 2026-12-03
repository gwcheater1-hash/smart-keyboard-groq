package com.smartkeyboard.groq.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.smartkeyboard.groq.R
import com.smartkeyboard.groq.util.SecurePrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

class GroqRepository(private val securePrefs: SecurePrefs) {

    private val gson = Gson()
    private val service = GroqApiClient.service

    suspend fun testConnection(): Result<String> = withContext(Dispatchers.IO) {
        val key = securePrefs.apiKey
        if (key.isBlank()) return@withContext Result.failure<String>(ApiException(ERR_NO_KEY))
        repeat(MAX_ATTEMPTS) { attempt ->
            try {
                val request = ChatRequest(
                    model = securePrefs.model,
                    messages = listOf(Message("user", "ping")),
                    stream = false,
                    temperature = 0.0
                )
                val response = service.chat(GroqApiClient.authorization(key), request)
                return@withContext Result.success(
                    response.choices?.firstOrNull()?.message?.content.orEmpty()
                )
            } catch (e: Exception) {
                val apiError = ApiException(mapErrorCode(e))
                if (apiError.code == ERR_NETWORK && attempt < MAX_ATTEMPTS - 1) return@repeat
                return@withContext Result.failure<String>(apiError)
            }
        }
        Result.failure<String>(ApiException(ERR_NETWORK))
    }

    suspend fun stream(
        messages: List<Message>,
        onChunk: (String) -> Unit,
        onReset: () -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = securePrefs.apiKey
        if (key.isBlank()) return@withContext Result.failure<String>(ApiException(ERR_NO_KEY))
        repeat(MAX_ATTEMPTS) { attempt ->
            if (attempt > 0) withContext(Dispatchers.Main) { onReset() }
            try {
                val request = ChatRequest(securePrefs.model, messages, stream = true)
                val response = service.streamChat(GroqApiClient.authorization(key), request)
                val body = response.body()
                    ?: return@withContext Result.failure<String>(ApiException(ERR_EMPTY))

                val full = StringBuilder()
                body.source().use { source ->
                    while (isActive) {
                        val line = source.readUtf8Line() ?: break
                        if (!line.startsWith("data:")) continue
                        val payload = line.substringAfter("data:").trim()
                        if (payload == "[DONE]") break
                        if (payload.isEmpty()) continue
                        val chunk = try {
                            gson.fromJson(payload, ChatChunk::class.java)
                        } catch (_: Exception) {
                            null
                        }
                        val delta = chunk?.choices?.firstOrNull()?.delta?.content
                        if (!delta.isNullOrEmpty()) {
                            full.append(delta)
                            withContext(Dispatchers.Main) { onChunk(delta) }
                        }
                    }
                }
                if (full.isEmpty()) {
                    if (attempt < MAX_ATTEMPTS - 1) return@repeat
                    return@withContext Result.failure<String>(ApiException(ERR_EMPTY))
                }
                return@withContext Result.success(full.toString())
            } catch (e: Exception) {
                val apiError = ApiException(mapErrorCode(e))
                if (apiError.code == ERR_NETWORK && attempt < MAX_ATTEMPTS - 1) return@repeat
                return@withContext Result.failure<String>(apiError)
            }
        }
        Result.failure<String>(ApiException(ERR_NETWORK))
    }

    private fun mapErrorCode(e: Exception): String = when (e) {
        is ApiException -> e.code
        is HttpException -> when (e.code()) {
            401 -> ERR_KEY_INVALID
            429 -> ERR_RATE_LIMIT
            else -> ERR_HTTP
        }
        is IOException -> ERR_NETWORK
        else -> ERR_UNKNOWN
    }

    class ApiException(val code: String) : Exception(code)

    companion object {
        private const val MAX_ATTEMPTS = 2
        const val ERR_NO_KEY = "NO_KEY"
        const val ERR_KEY_INVALID = "KEY_INVALID"
        const val ERR_RATE_LIMIT = "RATE_LIMIT"
        const val ERR_NETWORK = "NETWORK"
        const val ERR_HTTP = "HTTP"
        const val ERR_EMPTY = "EMPTY"
        const val ERR_UNKNOWN = "UNKNOWN"
    }
}

data class AiUiState(
    val loading: Boolean = false,
    val text: String = "",
    val errorCode: String? = null
)

class AiViewModel : ViewModel() {

    private val _state = MutableStateFlow(AiUiState())
    val state: StateFlow<AiUiState> = _state

    private var activeJob: Job? = null

    fun run(repository: GroqRepository, messages: List<Message>) {
        activeJob?.cancel()
        activeJob = viewModelScope.launch {
            _state.value = AiUiState(loading = true)
            val result = repository.stream(
                messages,
                onChunk = { chunk ->
                    _state.value = _state.value.copy(text = _state.value.text + chunk)
                },
                onReset = {
                    _state.value = _state.value.copy(text = "", errorCode = null)
                }
            )
            result.onSuccess {
                _state.value = _state.value.copy(loading = false)
            }
            result.onFailure { error ->
                _state.value = _state.value.copy(
                    loading = false,
                    errorCode = (error as? GroqRepository.ApiException)?.code
                        ?: GroqRepository.ERR_UNKNOWN
                )
            }
        }
    }

    fun cancel() {
        activeJob?.cancel()
        activeJob = null
        _state.value = AiUiState()
    }
}

fun errorResId(code: String): Int = when (code) {
    GroqRepository.ERR_NO_KEY -> R.string.error_no_key
    GroqRepository.ERR_KEY_INVALID -> R.string.error_key_invalid
    GroqRepository.ERR_RATE_LIMIT -> R.string.error_rate_limit
    GroqRepository.ERR_NETWORK -> R.string.error_network
    GroqRepository.ERR_HTTP -> R.string.error_http
    GroqRepository.ERR_EMPTY -> R.string.error_empty
    else -> R.string.error_unknown
}
