package com.healthtech.hospital.funcional;

import java.util.Objects;

@FunctionalInterface
public interface Criterio<T> {
    boolean atende(T item);

    default Criterio<T> e(Criterio<? super T> outro) {
        Objects.requireNonNull(outro);
        return item -> atende(item) && outro.atende(item);
    }

    default Criterio<T> ou(Criterio<? super T> outro) {
        Objects.requireNonNull(outro);
        return item -> atende(item) || outro.atende(item);
    }

    default Criterio<T> negar() {
        return item -> !atende(item);
    }

    static <T> Criterio<T> todos() {
        return item -> true;
    }

    static <T> Criterio<T> se(boolean condicao, Criterio<T> criterio) {
        return condicao ? criterio : todos();
    }
}
