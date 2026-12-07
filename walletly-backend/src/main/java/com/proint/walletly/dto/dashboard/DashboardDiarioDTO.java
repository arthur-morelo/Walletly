package com.proint.walletly.dto.dashboard;

import java.math.BigDecimal;

public record DashboardDiarioDTO(
        String name,
        String data,
        BigDecimal saldo
) {}
