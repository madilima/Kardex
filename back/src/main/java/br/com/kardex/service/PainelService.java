package br.com.kardex.service;

import br.com.kardex.controller.response.AlertasResponse;
import br.com.kardex.controller.response.MovimentoDoDiaResponse;
import br.com.kardex.controller.response.PainelResponse;
import br.com.kardex.domain.TipoMovimentacao;
import br.com.kardex.repository.LoteRepository;
import br.com.kardex.repository.MovimentacaoRepository;
import br.com.kardex.repository.ProdutoRepository;
import br.com.kardex.repository.ValorMovimentado;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Junta os números da tela inicial: totais, alertas e o movimento dos últimos 30 dias. */
@Service
@RequiredArgsConstructor
public class PainelService {

    public static final int DIAS_DO_GRAFICO = 30;

    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final AlertaService alertaService;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PainelResponse resumo() {
        LocalDate hoje = LocalDate.now(clock);
        Periodo periodo = new Periodo(hoje.minusDays(DIAS_DO_GRAFICO - 1), hoje);
        AlertasResponse alertas = alertaService.consultar();

        return new PainelResponse(
                LocalDateTime.now(clock),
                produtoRepository.countByAtivoTrue(),
                alertas.estoqueBaixo().size(),
                dinheiro(loteRepository.valorEmEstoque()),
                alertas.vencendo().size(),
                alertas.vencidos().size(),
                porDia(periodo, movimentacaoRepository.valoresEntre(periodo.comeco(), periodo.fimExclusivo())));
    }

    /** Um item por dia do período, inclusive os dias sem movimento (com zero). */
    private static List<MovimentoDoDiaResponse> porDia(Periodo periodo, List<ValorMovimentado> valores) {
        Map<LocalDate, List<ValorMovimentado>> porData = valores.stream()
                .collect(Collectors.groupingBy(valor -> valor.dataHora().toLocalDate()));

        List<MovimentoDoDiaResponse> dias = new ArrayList<>();
        for (LocalDate dia = periodo.inicio(); !dia.isAfter(periodo.fim()); dia = dia.plusDays(1)) {
            List<ValorMovimentado> doDia = porData.getOrDefault(dia, List.of());
            dias.add(new MovimentoDoDiaResponse(dia,
                    somar(doDia, TipoMovimentacao.ENTRADA),
                    somar(doDia, TipoMovimentacao.SAIDA),
                    somar(doDia, TipoMovimentacao.PERDA)));
        }
        return dias;
    }

    private static BigDecimal somar(List<ValorMovimentado> valores, TipoMovimentacao tipo) {
        return dinheiro(valores.stream()
                .filter(valor -> valor.tipo() == tipo)
                .map(ValorMovimentado::valor)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    private static BigDecimal dinheiro(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_EVEN);
    }
}
