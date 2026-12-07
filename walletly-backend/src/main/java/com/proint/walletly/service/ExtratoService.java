package com.proint.walletly.service;

import com.proint.walletly.model.Conta;
import com.proint.walletly.model.ExtratoHistory;
import com.proint.walletly.model.Transacao;
import com.proint.walletly.model.User;
import com.proint.walletly.model.enums.ExtratoStatus;
import com.proint.walletly.repository.ContaRepository;
import com.proint.walletly.repository.ExtratoHistoryRepository;
import com.proint.walletly.repository.TransacaoRepository;
import com.webcohesion.ofx4j.domain.data.MessageSetType;
import com.webcohesion.ofx4j.domain.data.ResponseEnvelope;
import com.webcohesion.ofx4j.domain.data.ResponseMessageSet;
import com.webcohesion.ofx4j.domain.data.banking.BankingResponseMessageSet;
import com.webcohesion.ofx4j.domain.data.banking.BankStatementResponse;
import com.webcohesion.ofx4j.domain.data.banking.BankStatementResponseTransaction;
import com.webcohesion.ofx4j.domain.data.common.Transaction;
import com.webcohesion.ofx4j.domain.data.common.TransactionList;
import com.webcohesion.ofx4j.io.AggregateUnmarshaller;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExtratoService {

    @Autowired
    private ExtratoHistoryRepository extratoHistoryRepository;

    @Autowired
    private ExtratoHistoryPersistenceService extratoHistoryPersistenceService;

    @Autowired
    private TransacaoRepository transacaoRepository;

    @Autowired
    private TransacaoService transacaoService;

    @Autowired
    private ContaRepository contaRepository;

    @Autowired
    private com.proint.walletly.repository.InstituicaoFinanceiraRepository instituicaoRepository;

    @Autowired
    private com.proint.walletly.repository.CategoriaRepository categoriaRepository;

    @Autowired
    private com.proint.walletly.repository.UserRepository userRepository;

    public ExtratoHistory uploadExtrato(MultipartFile file, User user) {
        User usuarioAtualizado = userRepository.findById(user.getId()).orElseThrow(() -> new RuntimeException("Usuário não encontrado"));

        ExtratoHistory history = ExtratoHistory.builder()
                .filename(file.getOriginalFilename())
                .status(ExtratoStatus.PENDENTE)
                .user(usuarioAtualizado)
                .build();
        
        // Commit the parent row before child transactions are saved in their own transactions.
        history = extratoHistoryPersistenceService.createAndCommit(history);

        try {
            try (InputStream is = file.getInputStream()) {
                AggregateUnmarshaller<ResponseEnvelope> unmarshaller = new AggregateUnmarshaller<>(ResponseEnvelope.class);
                ResponseEnvelope envelope = unmarshaller.unmarshal(is);
                
                ResponseMessageSet messageSet = envelope.getMessageSet(MessageSetType.banking);
                ResponseMessageSet creditCardMessageSet = envelope.getMessageSet(MessageSetType.creditcard);
                
                if (messageSet == null && creditCardMessageSet == null) {
                    throw new IllegalArgumentException("Arquivo OFX não contém dados bancários ou de cartão de crédito válidos.");
                }
                
                String acctIdDoOfx = "Conta Padrão";
                if (messageSet != null) {
                    BankingResponseMessageSet bankMessageSet = (BankingResponseMessageSet) messageSet;
                    List<BankStatementResponseTransaction> bankResponses = bankMessageSet.getStatementResponses();
                    if (bankResponses != null && !bankResponses.isEmpty()) {
                        BankStatementResponse statement = bankResponses.get(0).getMessage();
                        if (statement != null && statement.getAccount() != null) {
                            acctIdDoOfx = statement.getAccount().getAccountNumber();
                        }
                    }
                } else if (creditCardMessageSet != null) {
                    com.webcohesion.ofx4j.domain.data.creditcard.CreditCardResponseMessageSet ccMessageSet = 
                        (com.webcohesion.ofx4j.domain.data.creditcard.CreditCardResponseMessageSet) creditCardMessageSet;
                    List<com.webcohesion.ofx4j.domain.data.creditcard.CreditCardStatementResponseTransaction> ccResponses = ccMessageSet.getStatementResponses();
                    if (ccResponses != null && !ccResponses.isEmpty()) {
                        com.webcohesion.ofx4j.domain.data.creditcard.CreditCardStatementResponse statement = ccResponses.get(0).getMessage();
                        if (statement != null && statement.getAccount() != null) {
                            acctIdDoOfx = statement.getAccount().getAccountNumber();
                        }
                    }
                }

                if (acctIdDoOfx == null || acctIdDoOfx.isEmpty()) {
                    acctIdDoOfx = "Conta Padrão";
                }

                String finalAcctId = acctIdDoOfx;
                Conta contaOfx = contaRepository.findByApelidoAndUsuario(finalAcctId, usuarioAtualizado)
                        .orElseGet(() -> {
                            System.out.println("[OFX-INFO] Conta " + finalAcctId + " não encontrada para o usuário. Criando automaticamente...");
                            com.proint.walletly.model.InstituicaoFinanceira inst = instituicaoRepository.findByNome("Importado via OFX")
                                    .orElseGet(() -> {
                                        com.proint.walletly.model.InstituicaoFinanceira novaInst = com.proint.walletly.model.InstituicaoFinanceira.builder()
                                                .nome("Importado via OFX")
                                                .logoUrl("https://via.placeholder.com/150")
                                                .build();
                                        return instituicaoRepository.save(novaInst);
                                    });

                            Conta novaConta = Conta.builder()
                                    .apelido(finalAcctId)
                                    .instituicao(inst)
                                    .saldoAtual(BigDecimal.ZERO)
                                    .tipoConta("CORRENTE")
                                    .usuario(usuarioAtualizado)
                                    .build();
                            return contaRepository.save(novaConta);
                        });
                
                com.proint.walletly.model.Categoria categoriaPadrao = categoriaRepository.findByNome("Não Categorizado")
                        .orElseGet(() -> {
                            com.proint.walletly.model.Categoria novaCat = com.proint.walletly.model.Categoria.builder()
                                    .nome("Não Categorizado")
                                    .urlImagemCategoria("https://via.placeholder.com/150")
                                    .build();
                            return categoriaRepository.save(novaCat);
                        });

                List<ProcessamentoTransacoes> resultados = new ArrayList<>();

                // Processa conta corrente
                if (messageSet != null) {
                    BankingResponseMessageSet bankMessageSet = (BankingResponseMessageSet) messageSet;
                    List<BankStatementResponseTransaction> bankResponses = bankMessageSet.getStatementResponses();
                    if (bankResponses != null) {
                        for (BankStatementResponseTransaction response : bankResponses) {
                            BankStatementResponse statement = response.getMessage();
                            if (statement != null && statement.getTransactionList() != null && statement.getTransactionList().getTransactions() != null) {
                                resultados.add(processTransactions(statement.getTransactionList().getTransactions(), contaOfx, categoriaPadrao, history));
                            }
                        }
                    }
                }

                // Processa cartão de crédito
                if (creditCardMessageSet != null) {
                    com.webcohesion.ofx4j.domain.data.creditcard.CreditCardResponseMessageSet ccMessageSet = 
                        (com.webcohesion.ofx4j.domain.data.creditcard.CreditCardResponseMessageSet) creditCardMessageSet;
                    List<com.webcohesion.ofx4j.domain.data.creditcard.CreditCardStatementResponseTransaction> ccResponses = ccMessageSet.getStatementResponses();
                    if (ccResponses != null) {
                        for (com.webcohesion.ofx4j.domain.data.creditcard.CreditCardStatementResponseTransaction response : ccResponses) {
                            com.webcohesion.ofx4j.domain.data.creditcard.CreditCardStatementResponse statement = response.getMessage();
                            if (statement != null && statement.getTransactionList() != null && statement.getTransactionList().getTransactions() != null) {
                                resultados.add(processTransactions(statement.getTransactionList().getTransactions(), contaOfx, categoriaPadrao, history));
                            }
                        }
                    }
                }
                
                int encontradas = resultados.stream().mapToInt(ProcessamentoTransacoes::encontradas).sum();
                int salvas = resultados.stream().mapToInt(ProcessamentoTransacoes::salvas).sum();
                int duplicadas = resultados.stream().mapToInt(ProcessamentoTransacoes::duplicadas).sum();
                int falhas = resultados.stream().mapToInt(ProcessamentoTransacoes::falhas).sum();
                String primeiraFalha = resultados.stream()
                        .map(ProcessamentoTransacoes::primeiraFalha)
                        .filter(mensagem -> mensagem != null && !mensagem.isBlank())
                        .findFirst()
                        .orElse(null);

                if (encontradas == 0) {
                    history.setStatus(ExtratoStatus.ERRO);
                    history.setLogMessage("O OFX foi lido, mas não contém transações no extrato.");
                } else if (salvas == 0 && falhas > 0 && duplicadas == 0) {
                    history.setStatus(ExtratoStatus.ERRO);
                    history.setLogMessage("Nenhuma transação pôde ser salva. Primeira falha: " + primeiraFalha);
                } else {
                    history.setStatus(ExtratoStatus.PROCESSADO);
                    String mensagem = "Arquivo processado. " + salvas + " transações novas geradas.";
                    if (duplicadas > 0) mensagem += " " + duplicadas + " duplicadas ignoradas.";
                    if (falhas > 0) mensagem += " " + falhas + " falhas; primeira falha: " + primeiraFalha;
                    history.setLogMessage(mensagem);
                }

            }
        } catch (Exception e) {
            e.printStackTrace();
            history.setStatus(ExtratoStatus.ERRO);
            history.setLogMessage("Erro ao processar arquivo OFX: " + e.getMessage());
        }

        return extratoHistoryRepository.saveAndFlush(history);
    }

    private ProcessamentoTransacoes processTransactions(List<Transaction> transactions, Conta contaOfx, com.proint.walletly.model.Categoria categoriaPadrao, ExtratoHistory extratoHistory) {
        int salvos = 0;
        int duplicadas = 0;
        int falhas = 0;
        String primeiraFalha = null;
        for (Transaction ofxTx : transactions) {
            try {
                String fitId = ofxTx.getId();
                if (fitId != null && !fitId.isBlank()
                        && transacaoRepository.existsByConta_IdAndOfxFitid(contaOfx.getId(), fitId)) {
                    duplicadas++;
                    continue;
                }

                String descricao = ofxTx.getMemo();
                if (descricao == null || descricao.isEmpty()) {
                    descricao = ofxTx.getName() != null ? ofxTx.getName() : "Transação OFX";
                }
                if (descricao.length() > 255) {
                    descricao = descricao.substring(0, 255);
                }
                
                if (ofxTx.getAmount() == null || ofxTx.getDatePosted() == null) {
                    throw new IllegalArgumentException("A transação não contém valor ou data de lançamento.");
                }
                double valorOfx = ofxTx.getAmount();
                String tipoTransacao = valorOfx < 0 ? "DESPESA" : "RECEITA";
                BigDecimal valor = BigDecimal.valueOf(Math.abs(valorOfx));
                if (valor.compareTo(new BigDecimal("0.01")) < 0) {
                    continue; // Pula transações com valor zero (evita erro no @DecimalMin)
                }

                Transacao tx = Transacao.builder()
                    .conta(contaOfx)
                    .categoria(categoriaPadrao)
                    .descricao(descricao)
                    .valor(valor)
                    .tipoTransacao(tipoTransacao)
                    .dataTransacao(ofxTx.getDatePosted().toInstant().atZone(ZoneId.systemDefault()).toLocalDate())
                    .extratoHistory(extratoHistory)
                    .ofxFitid(fitId)
                    .build();
                
                transacaoService.salvarTransacaoIsolada(tx);
                salvos++;
            } catch (Exception e) {
                falhas++;
                if (primeiraFalha == null) {
                    primeiraFalha = e.getClass().getSimpleName() + ": " + e.getMessage();
                }
                System.err.println("[OFX-INFO] Falha ao salvar lançamento: " + e.getClass().getSimpleName() + ": " + e.getMessage());
            }
        }
        return new ProcessamentoTransacoes(transactions.size(), salvos, duplicadas, falhas, primeiraFalha);
    }

    private record ProcessamentoTransacoes(int encontradas, int salvas, int duplicadas, int falhas, String primeiraFalha) {}

    @Transactional(readOnly = true)
    public List<ExtratoHistory> getHistory(User user) {
        return extratoHistoryRepository.findByUserOrderByUploadDateDesc(user);
    }

    @Transactional
    public void deleteExtrato(Long id, User user) {
        ExtratoHistory history = extratoHistoryRepository.findById(id)
            .orElseThrow(() -> new RuntimeException("Extrato não encontrado"));
            
        if (!history.getUser().getId().equals(user.getId())) {
            throw new RuntimeException("Acesso negado");
        }
        
        extratoHistoryRepository.delete(history);
    }
}
