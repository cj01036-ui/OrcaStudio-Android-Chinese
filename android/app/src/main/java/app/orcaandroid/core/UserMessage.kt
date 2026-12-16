package app.orcaandroid.core

import android.content.Context
import androidx.annotation.StringRes
import java.io.IOException

/** An exception that carries a localizable user-facing message; its own message stays technical. */
interface UserMessage {
    @get:StringRes val userMessageRes: Int
    val userMessageArgs: List<Any> get() = emptyList()
}

class LocalizedIOException(
    @StringRes override val userMessageRes: Int,
    detail: String,
    override val userMessageArgs: List<Any> = emptyList(),
    cause: Throwable? = null,
) : IOException(detail, cause), UserMessage

class LocalizedOrcaException(
    @StringRes override val userMessageRes: Int,
    detail: String,
    override val userMessageArgs: List<Any> = emptyList(),
) : OrcaException(detail), UserMessage

class LocalizedIllegalStateException(
    @StringRes override val userMessageRes: Int,
    detail: String,
    override val userMessageArgs: List<Any> = emptyList(),
    cause: Throwable? = null,
) : IllegalStateException(detail, cause), UserMessage

class LocalizedUnsupportedOperationException(
    @StringRes override val userMessageRes: Int,
    detail: String,
    override val userMessageArgs: List<Any> = emptyList(),
) : UnsupportedOperationException(detail), UserMessage

/** The app's user-facing error text, or the technical message when no localized version is attached. */
fun Throwable.userMessage(context: Context): String {
    var t: Throwable? = this
    repeat(6) {
        val e = t ?: return@repeat
        if (e is UserMessage) return context.getString(e.userMessageRes, *e.userMessageArgs.toTypedArray())
        t = e.cause
    }
    return message ?: toString()
}
