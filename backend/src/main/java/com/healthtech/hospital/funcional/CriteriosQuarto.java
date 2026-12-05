package com.healthtech.hospital.funcional;

import com.healthtech.hospital.model.Quarto;
import com.healthtech.hospital.model.enums.TipoQuarto;

public final class CriteriosQuarto {
    private CriteriosQuarto() {}

    public static Criterio<Quarto> disponivel() {
        return Quarto::isDisponivel;
    }

    public static Criterio<Quarto> ocupado() {
        return disponivel().negar();
    }

    public static Criterio<Quarto> doTipo(TipoQuarto tipo) {
        return q -> q.getTipo() == tipo;
    }

    public static Criterio<Quarto> doAndar(Integer andar) {
        return q -> q.getAndar() != null && q.getAndar().equals(andar);
    }
}