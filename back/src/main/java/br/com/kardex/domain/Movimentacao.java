package br.com.kardex.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Uma linha do histórico de movimentações (a auditoria do estoque).
 *
 * É imutável em três níveis:
 * - no Java: não tem setters, e o construtor só é chamado pelos métodos de Produto;
 * - no Hibernate: @Immutable faz o Hibernate ignorar qualquer alteração na entidade;
 * - no MySQL: triggers recusam UPDATE e DELETE na tabela (db/mysql/V2).
 * Um erro se corrige com uma nova movimentação (ex.: um ajuste), nunca editando esta.
 */
@Entity
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id")
    private Produto produto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lote_id")
    private Lote lote;

    @Enumerated(EnumType.STRING)
    private TipoMovimentacao tipo;

    // Sempre positiva: o sentido vem do tipo.
    private BigDecimal quantidade;

    // Fotografia logo depois da operação, como no extrato de um banco.
    private BigDecimal saldoLoteApos;
    private BigDecimal estoqueProdutoApos;

    // Custo do lote: permite calcular os relatórios financeiros só com o histórico.
    private BigDecimal custoUnitario;

    private String motivo;

    // Login de quem fez. Texto, e não chave estrangeira, para o histórico não depender do cadastro.
    private String usuario;

    private LocalDateTime dataHora;

    // Liga as linhas de uma mesma operação (ex.: uma saída que consumiu dois lotes).
    private String codigoOperacao;

    // Visibilidade de pacote: chamado depois que lote e produto já foram atualizados.
    Movimentacao(Lote lote, TipoMovimentacao tipo, BigDecimal quantidade, String motivo, Responsavel responsavel,
                 String codigoOperacao) {
        this.produto = lote.getProduto();
        this.lote = lote;
        this.tipo = tipo;
        this.quantidade = quantidade;
        this.saldoLoteApos = lote.getSaldo();
        this.estoqueProdutoApos = produto.getEstoqueAtual();
        this.custoUnitario = lote.getCustoUnitario();
        this.motivo = motivo == null || motivo.isBlank() ? null : motivo.trim();
        this.usuario = responsavel.usuario();
        this.dataHora = responsavel.dataHora();
        this.codigoOperacao = codigoOperacao;
    }

    /** Positiva para entradas, negativa para saídas. */
    public BigDecimal quantidadeComSinal() {
        return tipo.comSinal(quantidade);
    }

    public BigDecimal valorDeCusto() {
        return quantidade.multiply(custoUnitario).setScale(2, RoundingMode.HALF_EVEN);
    }
}
