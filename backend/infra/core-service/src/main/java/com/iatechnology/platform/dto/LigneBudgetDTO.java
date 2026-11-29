package com.iatechnology.platform.dto;

import com.iatechnology.platform.entity.RubriqueBudget;
import lombok.Data;

import java.math.BigDecimal;

/** DTO pour création/modification d'une ligne budgétaire. */
@Data
public class LigneBudgetDTO {

    private Long campagneId;
    private RubriqueBudget rubrique;
    private BigDecimal creditsDisponibles;
    private BigDecimal creditsEngages;
}
