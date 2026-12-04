package com.healthtech.hospital.model;

import jakarta.persistence.Entity;
import jakarta.validation.constraints.NotBlank;

@Entity
public class Cirurgiao extends Medico {

    /** Área em que o cirurgião é habilitado. "Geral" permite qualquer tipo de cirurgia. */
    public static final String AREA_GERAL = "Geral";

    @NotBlank(message = "A área cirúrgica é obrigatória.")
    private String areaCirurgica;

    /**
     * Indica se o cirurgião pode realizar cirurgias do tipo informado:
     * o tipo precisa ser da mesma área cirúrgica do profissional,
     * exceto para cirurgiões gerais, habilitados para qualquer tipo.
     */
    public boolean habilitadoPara(String tipoCirurgia) {
        if (areaCirurgica == null || areaCirurgica.isBlank() || tipoCirurgia == null || tipoCirurgia.isBlank()) {
            return false;
        }
        String area = areaCirurgica.trim();
        return area.equalsIgnoreCase(AREA_GERAL) || area.equalsIgnoreCase(tipoCirurgia.trim());
    }

    public String getAreaCirurgica() { return areaCirurgica; }
    public void setAreaCirurgica(String areaCirurgica) { this.areaCirurgica = areaCirurgica; }
}
