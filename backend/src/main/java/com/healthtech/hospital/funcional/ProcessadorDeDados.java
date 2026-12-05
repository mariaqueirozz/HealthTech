package com.healthtech.hospital.funcional;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class ProcessadorDeDados {
    private ProcessadorDeDados() {}

    public static <T> List<T> filtrar(Collection<? extends T> dados, Criterio<? super T> criterio) {
        return dados.stream().filter(criterio::atende).collect(Collectors.toList());
    }

    public static <T> List<T> filtrarEOrdenar(Collection<? extends T> dados, Criterio<? super T> criterio,
                                              Comparator<? super T> ordem) {
        return dados.stream().filter(criterio::atende).sorted(ordem).collect(Collectors.toList());
    }

    public static <T> long contar(Collection<? extends T> dados, Criterio<? super T> criterio) {
        return dados.stream().filter(criterio::atende).count();
    }

    public static <T, K extends Comparable<? super K>> Map<K, Long> contarPor(Collection<? extends T> dados,
                                                                            Function<? super T, ? extends K> chave) {
        return dados.stream().collect(Collectors.groupingBy(chave, TreeMap::new, Collectors.counting()));
    }

    public static <T, R> List<R> transformar(Collection<? extends T> dados, Function<? super T, ? extends R> funcao) {
        return dados.stream().<R>map(funcao).collect(Collectors.toList());
    }
}