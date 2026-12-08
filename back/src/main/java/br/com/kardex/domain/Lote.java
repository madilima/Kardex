package br.com.kardex.domain;

import br.com.kardex.exception.RegraNegocioException;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.Locale;

/**
 * Uma remessa de um produto que entrou no estoque de uma vez, com o mesmo
 * código, validade e custo. Cada entrada cria um lote novo.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Lote {

    /**
     * Ordem em que os lotes saem do estoque:
     * 1. FEFO (First Expired, First Out): o que vence primeiro sai primeiro;
     * 2. FIFO (First In, First Out): sem validade, ou com a mesma validade, o que entrou primeiro sai primeiro.
     * Lotes sem validade ficam depois dos que têm.
     */
    public static final Comparator<Lote> ORDEM_DE_SAIDA = Comparator
            .comparing(Lote::getValidade, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(Lote::getDataEntrada)
            .thenComparing(Lote::getCodigo);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "produto_id")
    private Produto produto;

    // Código do fornecedor ou da nota. Único por produto.
    private String codigo;

    // Nula para produtos não perecíveis.
    private LocalDate validade;

    private LocalDateTime dataEntrada;
    private BigDecimal quantidadeInicial;
    private BigDecimal saldo;
    private BigDecimal custoUnitario;

    // Visibilidade de pacote: lotes só nascem por Produto.darEntrada().
    Lote(Produto produto, String codigo, LocalDate validade, BigDecimal quantidade, BigDecimal custoUnitario,
         LocalDateTime dataEntrada) {
        this.produto = produto;
        this.codigo = normalizarCodigo(codigo);
        this.validade = validade;
        this.quantidadeInicial = quantidade;
        this.saldo = quantidade;
        this.custoUnitario = custoUnitario;
        this.dataEntrada = dataEntrada;
    }

    public static String normalizarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new RegraNegocioException("Informe o código do lote");
        }
        return codigo.trim().toUpperCase(Locale.ROOT);
    }

    public boolean temSaldo() {
        return saldo.signum() > 0;
    }

    /** O lote vale até o dia da validade, inclusive. */
    public boolean isVencido(LocalDate hoje) {
        return validade != null && validade.isBefore(hoje);
    }

    /** Negativo quando já venceu; nulo quando o lote não tem validade. */
    public Long diasParaVencer(LocalDate hoje) {
        return validade == null ? null : ChronoUnit.DAYS.between(hoje, validade);
    }

    public SituacaoValidade situacao(LocalDate hoje, int diasDeAntecedencia) {
        return SituacaoValidade.de(validade, hoje, diasDeAntecedencia);
    }

    /** Quanto o saldo do lote vale, pelo custo de compra. */
    public BigDecimal valorEmEstoque() {
        return saldo.multiply(custoUnitario).setScale(2, RoundingMode.HALF_EVEN);
    }

    // Saldo só muda pelos métodos de Produto, que sempre geram a Movimentacao.
    void retirar(BigDecimal quantidade) {
        if (quantidade.compareTo(saldo) > 0) {
            throw new RegraNegocioException("O lote " + codigo + " tem só " + produto.getUnidadeMedida().formatar(saldo));
        }
        this.saldo = saldo.subtract(quantidade);
    }

    void repor(BigDecimal quantidade) {
        this.saldo = saldo.add(quantidade);
    }
}
