package me.aleksilassila.litematica.printer.config;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * One printer setting. The core only reads these. With Litematica the value lives in a MaLiLib config
 * object ({@link #bind}), so it shows up in Litematica's menu; without, it lives here.
 */
public final class Option<T> {
    public final String name;
    public final T def;
    /** Range of a number, otherwise 0. */
    public final double min;
    public final double max;

    private T value;
    private Supplier<T> getter;
    private Consumer<T> setter;

    Option(String name, T def, double min, double max) {
        this.name = name;
        this.def = def;
        this.min = min;
        this.max = max;
        this.value = def;
    }

    public T get() {
        return getter != null ? getter.get() : value;
    }

    public void set(T newValue) {
        if (setter != null) {
            setter.accept(newValue);
        } else {
            value = newValue;
        }
    }

    void bind(Supplier<T> get, Consumer<T> set) {
        getter = get;
        setter = set;
    }
}
