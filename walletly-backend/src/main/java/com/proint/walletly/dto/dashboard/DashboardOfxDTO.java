package com.proint.walletly.dto.dashboard;

import java.math.BigDecimal;
import java.util.List;

public record DashboardOfxDTO(
        BigDecimal resultadoLiquido,
        String mesSelecionado,
        List<DashboardMensalDTO> meses,
        List<DashboardDiarioDTO> diario
) {}
