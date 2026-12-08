package br.com.kardex.service;

import br.com.kardex.config.AlertasProperties;
import br.com.kardex.controller.response.AlertasResponse;
import br.com.kardex.controller.response.EstoqueBaixoResponse;
import br.com.kardex.controller.response.LoteAlertaResponse;
import br.com.kardex.domain.Lote;
import br.com.kardex.mapper.LoteMapper;
import br.com.kardex.mapper.ProdutoMapper;
import br.com.kardex.repository.LoteRepository;
import br.com.kardex.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Calcula os alertas na hora (não ficam gravados): sempre refletem o estoque
 * do momento da consulta.
 */
@Service
@RequiredArgsConstructor
public class AlertaService {

    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;
    private final AlertasProperties propriedades;
    private final Clock clock;

    @Transactional(readOnly = true)
    public AlertasResponse consultar() {
        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDate hoje = agora.toLocalDate();
        int dias = propriedades.diasAntecedencia();

        List<EstoqueBaixoResponse> estoqueBaixo = produtoRepository.abaixoDoMinimo().stream()
                .map(ProdutoMapper::toEstoqueBaixo)
                .toList();

        // Uma consulta só: lotes com saldo que vencem até hoje + N dias. Os que já venceram vêm juntos.
        List<Lote> lotes = loteRepository.comSaldoVencendoAte(hoje.plusDays(dias));
        List<LoteAlertaResponse> vencidos = lotes.stream()
                .filter(lote -> lote.isVencido(hoje))
                .map(lote -> LoteMapper.toAlerta(lote, hoje))
                .toList();
        List<LoteAlertaResponse> vencendo = lotes.stream()
                .filter(lote -> !lote.isVencido(hoje))
                .map(lote -> LoteMapper.toAlerta(lote, hoje))
                .toList();

        return AlertasResponse.de(agora, dias, estoqueBaixo, vencendo, vencidos);
    }
}
