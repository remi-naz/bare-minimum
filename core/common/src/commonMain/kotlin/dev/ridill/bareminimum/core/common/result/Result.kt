package dev.ridill.bareminimum.core.common.result

/** Marks a type that lists the ways one operation can fail, for use as the error of a [Result]. */
public interface RootError

/**
 * The outcome of an operation that can fail in a way its caller has to handle. Import it
 * explicitly: without the import, `Result` means `kotlin.Result`.
 */
public sealed interface Result<out D, out E : RootError> {

    public data class Success<out D, out E : RootError>(val data: D) : Result<D, E>

    /** [message] is plain text, for the caller to log or show; callers should react to [error] first. [data] is what is still usable despite the failure, if anything. */
    public data class Error<out D, out E : RootError>(
        val error: E,
        val message: String,
        val data: D? = null,
    ) : Result<D, E>
}
