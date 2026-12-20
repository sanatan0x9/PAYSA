package com.sanatan.paysa.common;

import java.util.Objects;
import java.util.function.Function;

/**
 * Immutable functional Result monad for explicit error handling without
 * exception-driven control flow across payment domain services.
 */
public sealed interface Result<T, E> permits Result.Success, Result.Failure {

    record Success<T, E>(T value) implements Result<T, E> {
        public Success {
            Objects.requireNonNull(value, "Success value must not be null");
        }
    }

    record Failure<T, E>(E error) implements Result<T, E> {
        public Failure {
            Objects.requireNonNull(error, "Failure error must not be null");
        }
    }

    static <T, E> Result<T, E> ok(T value) {
        return new Success<>(value);
    }

    static <T, E> Result<T, E> err(E error) {
        return new Failure<>(error);
    }

    default boolean isSuccess() {
        return this instanceof Success<T, E>;
    }

    default boolean isFailure() {
        return this instanceof Failure<T, E>;
    }

    default <U> Result<U, E> map(Function<? super T, ? extends U> mapper) {
        if (this instanceof Success<T, E> s) {
            return Result.ok(mapper.apply(s.value()));
        }
        return Result.err(((Failure<T, E>) this).error());
    }

    default <U> Result<U, E> flatMap(Function<? super T, ? extends Result<U, E>> mapper) {
        if (this instanceof Success<T, E> s) {
            return mapper.apply(s.value());
        }
        return Result.err(((Failure<T, E>) this).error());
    }

    default <R> R fold(Function<? super T, ? extends R> onSuccess,
                       Function<? super E, ? extends R> onFailure) {
        if (this instanceof Success<T, E> s) {
            return onSuccess.apply(s.value());
        }
        return onFailure.apply(((Failure<T, E>) this).error());
    }

    default T getOrThrow() {
        if (this instanceof Success<T, E> s) {
            return s.value();
        }
        throw new IllegalStateException("Attempted to unwrap Failure: " + ((Failure<T, E>) this).error());
    }

    default E getErrorOrThrow() {
        if (this instanceof Failure<T, E> f) {
            return f.error();
        }
        throw new IllegalStateException("Attempted to unwrap error from Success");
    }
}
