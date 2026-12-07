package com.proint.walletly.dto.dashboard;

import java.math.BigDecimal;

public record DashboardMensalDTO(
        String chave,
        String nome,
        BigDecimal receitas,
        BigDecimal despesas,
        BigDecimal valor
) {}
