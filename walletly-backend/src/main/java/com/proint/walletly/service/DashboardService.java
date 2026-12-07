package com.proint.walletly.service;

import com.proint.walletly.dto.transacao.TransacaoFilterDTO;
import com.proint.walletly.dto.transacao.TransacaoGroupedDTO;
import com.proint.walletly.dto.dashboard.ResumoMensalDTO;
import com.proint.walletly.dto.dashboard.DashboardOfxDTO;
import com.proint.walletly.dto.dashboard.DashboardMensalDTO;
import com.proint.walletly.dto.dashboard.DashboardDiarioDTO;
import com.proint.walletly.model.Transacao;
import com.proint.walletly.repository.TransacaoRepository;
import com.proint.walletly.utils.SecurityUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.format.TextStyle;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class DashboardService {

    private final TransacaoService transacaoService;
    private final TransacaoRepository transacaoRepository;
    private final SecurityUtils securityUtils;

    public DashboardService(TransacaoService transacaoService, TransacaoRepository transacaoRepository, SecurityUtils securityUtils) {
        this.transacaoService = transacaoService;
        this.transacaoRepository = transacaoRepository;
        this.securityUtils = securityUtils;
    }

    public DashboardOfxDTO getOfxDashboard(YearMonth requestedMonth) {
        Long userId = securityUtils.getAuthenticatedUser().getId();
        List<Transacao> transactions = transacaoRepository.findOfxTransactionsByUserId(userId);
        Map<YearMonth, MonthTotals> totalsByMonth = new TreeMap<>();
        BigDecimal totalNet = BigDecimal.ZERO;

        for (Transacao transaction : transactions) {
            if (transaction.getDataTransacao() == null) continue;
            int direction = transactionDirection(transaction.getTipoTransacao());
            if (direction == 0) continue;

            BigDecimal amount = transaction.getValor().abs();
            YearMonth month = YearMonth.from(transaction.getDataTransacao());
            MonthTotals totals = totalsByMonth.computeIfAbsent(month, ignored -> new MonthTotals());
            if (direction > 0) {
                totals.receitas = totals.receitas.add(amount);
                totalNet = totalNet.add(amount);
            } else {
                totals.despesas = totals.despesas.add(amount);
                totalNet = totalNet.subtract(amount);
            }
        }

        Locale ptBr = Locale.of("pt", "BR");
        List<DashboardMensalDTO> months = totalsByMonth.entrySet().stream()
                .map(entry -> new DashboardMensalDTO(
                        entry.getKey().toString(),
                        monthLabel(entry.getKey(), ptBr),
                        entry.getValue().receitas,
                        entry.getValue().despesas,
                        entry.getValue().receitas.subtract(entry.getValue().despesas)))
                .toList();

        if (months.isEmpty()) {
            return new DashboardOfxDTO(BigDecimal.ZERO, null, List.of(), List.of());
        }

        YearMonth latestMonth = totalsByMonth.keySet().stream().max(YearMonth::compareTo).orElseThrow();
        YearMonth selectedMonth = requestedMonth != null && totalsByMonth.containsKey(requestedMonth)
                ? requestedMonth : latestMonth;
        Map<LocalDate, BigDecimal> changesByDate = new HashMap<>();

        for (Transacao transaction : transactions) {
            if (transaction.getDataTransacao() == null || !YearMonth.from(transaction.getDataTransacao()).equals(selectedMonth)) continue;
            int direction = transactionDirection(transaction.getTipoTransacao());
            if (direction == 0) continue;
            BigDecimal change = transaction.getValor().abs().multiply(BigDecimal.valueOf(direction));
            changesByDate.merge(transaction.getDataTransacao(), change, BigDecimal::add);
        }

        List<DashboardDiarioDTO> daily = new ArrayList<>();
        BigDecimal runningNet = BigDecimal.ZERO;
        String shortMonth = selectedMonth.getMonth().getDisplayName(TextStyle.SHORT, ptBr)
                .replace(".", "").toUpperCase(ptBr);
        for (int day = 1; day <= selectedMonth.lengthOfMonth(); day++) {
            LocalDate date = selectedMonth.atDay(day);
            runningNet = runningNet.add(changesByDate.getOrDefault(date, BigDecimal.ZERO));
            daily.add(new DashboardDiarioDTO(
                    Integer.toString(day),
                    String.format("%02d/%s", day, shortMonth),
                    runningNet));
        }

        return new DashboardOfxDTO(totalNet, selectedMonth.toString(), months, daily);
    }

    private static int transactionDirection(String rawType) {
        if (rawType == null) return 0;
        String type = rawType.trim().toUpperCase(Locale.ROOT);
        if (List.of("RECEITA", "CREDIT", "DEP", "INT", "DIV", "DIRECTDEP", "REINVEST").contains(type)) return 1;
        if (List.of("DESPESA", "DEBIT", "PAYMENT", "FEE", "SRVCHG", "ATM", "POS", "CHECK", "CASH", "DIRECTDEBI", "REPEATPMT", "OTHER").contains(type)) return -1;
        return 0;
    }

    private static String monthLabel(YearMonth month, Locale locale) {
        String shortName = month.getMonth().getDisplayName(TextStyle.SHORT, locale)
                .replace(".", "").toUpperCase(locale);
        return shortName + "/" + month.getYear();
    }

    private static class MonthTotals {
        private BigDecimal receitas = BigDecimal.ZERO;
        private BigDecimal despesas = BigDecimal.ZERO;
    }

    // Renomeado para getSummary para coincidir com o Controller
    public List<TransacaoGroupedDTO> getSummary(Long userId) {
        // O Record TransacaoFilterDTO exige todos os parâmetros
        // Passamos null para os filtros que não queremos usar agora
        TransacaoFilterDTO filter = new TransacaoFilterDTO(
            userId, // usuarioId
            null, // contaId
            null, // categoriaId
            null, // tipoTransacao
            null, // descricao
            null, // dataInicio
            null  // dataFim
        );
        
        return transacaoService.groupByMonth(filter);
    }

    public List<ResumoMensalDTO> getResumoMensal(Long userId) {
        System.out.println("[DEBUG] Buscando resumo mensal para o usuarioId: " + userId);
        TransacaoFilterDTO filter = new TransacaoFilterDTO(userId, null, null, null, null, null, null);
        List<Transacao> transacoes = transacaoService.findWithFilters(filter);
        System.out.println("[DEBUG] Total de transacoes encontradas para o usuario: " + transacoes.size());

        // Group by year-month string like "2026-01" to keep chronological order
        Map<String, List<Transacao>> groupedByMonth = transacoes.stream()
            .collect(Collectors.groupingBy(
                t -> String.format("%04d-%02d", t.getDataTransacao().getYear(), t.getDataTransacao().getMonthValue()),
                TreeMap::new, // Ensures keys are sorted
                Collectors.toList()
            ));

        List<ResumoMensalDTO> resumoList = new ArrayList<>();
        Locale ptBR = Locale.of("pt", "BR");

        for (Map.Entry<String, List<Transacao>> entry : groupedByMonth.entrySet()) {
            List<Transacao> txList = entry.getValue();
            if (txList.isEmpty()) continue;

            BigDecimal ganhos = BigDecimal.ZERO;
            BigDecimal gastos = BigDecimal.ZERO;

            for (Transacao tx : txList) {
                String tipo = tx.getTipoTransacao() != null ? tx.getTipoTransacao().toUpperCase() : "";
                
                // Determine if it's income or expense based on common OFX types and custom ones
                boolean isReceita = tipo.equals("RECEITA") || tipo.equals("CREDIT") || 
                                    tipo.equals("DEP") || tipo.equals("INT") || 
                                    tipo.equals("DIV") || tipo.equals("DIRECTDEP");
                                    
                boolean isDespesa = tipo.equals("DESPESA") || tipo.equals("DEBIT") || 
                                    tipo.equals("PAYMENT") || tipo.equals("FEE") || 
                                    tipo.equals("SRVCHG") || tipo.equals("ATM") || 
                                    tipo.equals("POS") || tipo.equals("CHECK") || 
                                    tipo.equals("CASH") || tipo.equals("DIRECTDEBI") || 
                                    tipo.equals("REPEATPMT") || tipo.equals("OTHER");

                if (isReceita) {
                    ganhos = ganhos.add(tx.getValor());
                } else if (isDespesa) {
                    gastos = gastos.add(tx.getValor());
                } else {
                    System.out.println("[DEBUG] Transação ignorada por tipo não reconhecido: " + tx.getTipoTransacao());
                }
            }

            // Converter "2026-01" para "Janeiro/2026"
            java.time.YearMonth ym = java.time.YearMonth.parse(entry.getKey());
            String mesFormatado = ym.getMonth().getDisplayName(TextStyle.FULL, ptBR);
            // Capitalize first letter
            mesFormatado = mesFormatado.substring(0, 1).toUpperCase() + mesFormatado.substring(1) + "/" + ym.getYear();

            System.out.println("[DEBUG] Mês formatado: " + mesFormatado + " | Ganhos: " + ganhos + " | Gastos: " + gastos);
            resumoList.add(new ResumoMensalDTO(mesFormatado, ganhos, gastos));
        }

        System.out.println("[DEBUG] Retornando resumo list com tamanho: " + resumoList.size());
        return resumoList;
    }
}
