package thaumcraft.common.lib.utils;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Minimal stand-in for the removed Forge LazyOptional used by machine handlers.
 */
public final class LazyOptional<T> {
    private final T value;

    private LazyOptional(T value) {
        this.value = value;
    }

    public static <T> LazyOptional<T> of(Supplier<T> supplier) {
        return new LazyOptional<>(supplier.get());
    }

    public static <T> LazyOptional<T> empty() {
        return new LazyOptional<>(null);
    }

    public boolean isPresent() {
        return value != null;
    }

    public T orElse(T other) {
        return value != null ? value : other;
    }

    public Optional<T> resolve() {
        return Optional.ofNullable(value);
    }

    public void ifPresent(Consumer<? super T> consumer) {
        if (value != null) {
            consumer.accept(value);
        }
    }

    @SuppressWarnings("unchecked")
    public <X> LazyOptional<X> cast() {
        return (LazyOptional<X>) this;
    }

    public void invalidate() {
    }
}
