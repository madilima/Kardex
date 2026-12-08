package br.com.kardex.domain;

import br.com.kardex.exception.RegraNegocioException;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Produto do estoque e as regras de movimentação dele.
 *
 * O estoque atual fica guardado aqui (consulta rápida, alerta de mínimo com um
 * SELECT simples) e cada lote guarda o seu saldo. Os dois só mudam pelos métodos
 * darEntrada, darSaida, registrarPerda e ajustarLote, e todos devolvem as
 * movimentações geradas: não existe jeito de mexer no estoque sem deixar rastro
 * no histórico.
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Produto {

    // De 3 a 30 caracteres: letras maiúsculas, números e hífen. Ex.: LAT-LEITE-1L
    private static final Pattern FORMATO_SKU = Pattern.compile("[A-Z0-9][A-Z0-9-]{2,29}");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Stock Keeping Unit: código único do produto. Não muda depois do cadastro.
    private String sku;

    private String nome;
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    // Não muda depois do cadastro: o histórico inteiro está nessa unidade.
    @Enumerated(EnumType.STRING)
    private UnidadeMedida unidadeMedida;

    private BigDecimal precoCusto;
    private BigDecimal precoVenda;
    private BigDecimal estoqueMinimo;

    // Soma do saldo dos lotes.
    private BigDecimal estoqueAtual;

    // Perecível: toda entrada precisa ter validade. Não muda depois do cadastro.
    private boolean perecivel;

    private boolean ativo;
    private LocalDateTime criadoEm;

    public Produto(String sku, String nome, String descricao, Categoria categoria, UnidadeMedida unidadeMedida,
                   BigDecimal precoCusto, BigDecimal precoVenda, BigDecimal estoqueMinimo, boolean perecivel,
                   LocalDateTime criadoEm) {
        this.sku = normalizarSku(sku);
        this.unidadeMedida = Objects.requireNonNull(unidadeMedida);
        this.perecivel = perecivel;
        this.estoqueAtual = BigDecimal.ZERO;
        this.ativo = true;
        this.criadoEm = criadoEm;
        alterar(nome, descricao, categoria, precoCusto, precoVenda, estoqueMinimo);
    }

    public static String normalizarSku(String sku) {
        String normalizado = sku == null ? "" : sku.trim().toUpperCase(Locale.ROOT);
        if (!FORMATO_SKU.matcher(normalizado).matches()) {
            throw new RegraNegocioException(
                    "SKU inválido: use de 3 a 30 letras, números ou hífen, começando por letra ou número (ex.: LAT-LEITE-1L)");
        }
        return normalizado;
    }

    /** Dados que podem mudar depois do cadastro. SKU, unidade e "perecível" não mudam. */
    public void alterar(String nome, String descricao, Categoria categoria, BigDecimal precoCusto,
                        BigDecimal precoVenda, BigDecimal estoqueMinimo) {
        if (precoVenda.compareTo(precoCusto) < 0) {
            throw new RegraNegocioException("O preço de venda não pode ser menor que o preço de custo");
        }
        unidadeMedida.validarContagem(estoqueMinimo);

        this.nome = nome.trim();
        this.descricao = descricao;
        this.categoria = Objects.requireNonNull(categoria);
        this.precoCusto = precoCusto;
        this.precoVenda = precoVenda;
        this.estoqueMinimo = estoqueMinimo;
    }

    // ------------------------------------------------------------------
    // Movimentações
    // ------------------------------------------------------------------

    /**
     * Recebe mercadoria: cria um lote novo. Sem custo informado, usa o preço de custo do produto.
     */
    public Entrada darEntrada(String codigoLote, LocalDate validade, BigDecimal quantidade, BigDecimal custoUnitario,
                              String observacao, Responsavel responsavel) {
        validarAtivo();
        unidadeMedida.validar(quantidade);
        if (perecivel && validade == null) {
            throw new RegraNegocioException("Produto perecível: informe a validade do lote");
        }
        if (!perecivel && validade != null) {
            throw new RegraNegocioException("Produto não perecível não tem validade");
        }
        if (validade != null && validade.isBefore(responsavel.hoje())) {
            throw new RegraNegocioException("Lote vencido não pode entrar no estoque");
        }

        BigDecimal custo = custoUnitario == null ? precoCusto : custoUnitario;
        Lote lote = new Lote(this, codigoLote, validade, quantidade, custo, responsavel.dataHora());
        estoqueAtual = estoqueAtual.add(quantidade);

        Movimentacao movimentacao = new Movimentacao(lote, TipoMovimentacao.ENTRADA, quantidade, observacao,
                responsavel, novoCodigoDeOperacao());
        return new Entrada(lote, movimentacao);
    }

    /**
     * Venda ou consumo. Retira dos lotes na ordem FEFO/FIFO (ver Lote.ORDEM_DE_SAIDA)
     * e pula os vencidos: lote vencido não é vendido, sai do estoque como perda.
     * Se a quantidade passar de um lote para o outro, gera uma movimentação por lote,
     * todas com o mesmo código de operação.
     *
     * @param lotes os lotes do produto que têm saldo (o service busca no banco)
     */
    public List<Movimentacao> darSaida(List<Lote> lotes, BigDecimal quantidade, String observacao,
                                       Responsavel responsavel) {
        validarAtivo();
        unidadeMedida.validar(quantidade);
        lotes.forEach(this::validarLote);

        LocalDate hoje = responsavel.hoje();
        List<Lote> disponiveis = lotes.stream()
                .filter(Lote::temSaldo)
                .filter(lote -> !lote.isVencido(hoje))
                .sorted(Lote.ORDEM_DE_SAIDA)
                .toList();

        BigDecimal disponivel = somarSaldos(disponiveis);
        if (disponivel.compareTo(quantidade) < 0) {
            throw new RegraNegocioException(mensagemDeEstoqueInsuficiente(lotes, disponivel, hoje));
        }

        String codigoOperacao = novoCodigoDeOperacao();
        List<Movimentacao> movimentacoes = new ArrayList<>();
        BigDecimal falta = quantidade;
        for (Lote lote : disponiveis) {
            if (falta.signum() == 0) {
                break;
            }
            BigDecimal retirada = falta.min(lote.getSaldo());
            lote.retirar(retirada);
            estoqueAtual = estoqueAtual.subtract(retirada);
            movimentacoes.add(new Movimentacao(lote, TipoMovimentacao.SAIDA, retirada, observacao, responsavel,
                    codigoOperacao));
            falta = falta.subtract(retirada);
        }
        return movimentacoes;
    }

    /** Baixa de mercadoria vencida, quebrada ou estragada de um lote específico. */
    public Movimentacao registrarPerda(Lote lote, BigDecimal quantidade, String motivo, Responsavel responsavel) {
        validarAtivo();
        validarLote(lote);
        unidadeMedida.validar(quantidade);
        exigirMotivo(TipoMovimentacao.PERDA, motivo);

        lote.retirar(quantidade);
        estoqueAtual = estoqueAtual.subtract(quantidade);
        return new Movimentacao(lote, TipoMovimentacao.PERDA, quantidade, motivo, responsavel,
                novoCodigoDeOperacao());
    }

    /**
     * Ajuste por contagem física: o saldo do lote passa a ser o que foi contado.
     * A diferença vira um AJUSTE_POSITIVO ou AJUSTE_NEGATIVO no histórico.
     */
    public Movimentacao ajustarLote(Lote lote, BigDecimal contagem, String motivo, Responsavel responsavel) {
        validarAtivo();
        validarLote(lote);
        unidadeMedida.validarContagem(contagem);

        BigDecimal diferenca = contagem.subtract(lote.getSaldo());
        if (diferenca.signum() == 0) {
            throw new RegraNegocioException("A contagem é igual ao saldo do lote: não há o que ajustar");
        }

        TipoMovimentacao tipo = diferenca.signum() > 0
                ? TipoMovimentacao.AJUSTE_POSITIVO
                : TipoMovimentacao.AJUSTE_NEGATIVO;
        exigirMotivo(tipo, motivo);

        BigDecimal quantidade = diferenca.abs();
        if (tipo == TipoMovimentacao.AJUSTE_POSITIVO) {
            lote.repor(quantidade);
        } else {
            lote.retirar(quantidade);
        }
        estoqueAtual = estoqueAtual.add(diferenca);
        return new Movimentacao(lote, tipo, quantidade, motivo, responsavel, novoCodigoDeOperacao());
    }

    // ------------------------------------------------------------------
    // Situação
    // ------------------------------------------------------------------

    public boolean isAbaixoDoMinimo() {
        return estoqueAtual.compareTo(estoqueMinimo) < 0;
    }

    /** Só inativa com estoque zerado. O produto some das listas, mas o histórico continua. */
    public void inativar() {
        if (estoqueAtual.signum() > 0) {
            throw new RegraNegocioException("Só é possível inativar um produto com estoque zerado. Estoque atual: "
                    + unidadeMedida.formatar(estoqueAtual));
        }
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    // ------------------------------------------------------------------

    private void validarAtivo() {
        if (!ativo) {
            throw new RegraNegocioException("O produto " + sku + " está inativo");
        }
    }

    private void validarLote(Lote lote) {
        Produto dono = lote.getProduto();
        boolean mesmoProduto = dono == this || (id != null && id.equals(dono.getId()));
        if (!mesmoProduto) {
            throw new IllegalArgumentException("O lote " + lote.getCodigo() + " não é do produto " + sku);
        }
    }

    private static void exigirMotivo(TipoMovimentacao tipo, String motivo) {
        if (tipo.isExigeMotivo() && (motivo == null || motivo.isBlank())) {
            throw new RegraNegocioException("Informe o motivo: perdas e ajustes precisam de justificativa");
        }
    }

    private String mensagemDeEstoqueInsuficiente(List<Lote> lotes, BigDecimal disponivel, LocalDate hoje) {
        BigDecimal vencido = somarSaldos(lotes.stream().filter(lote -> lote.isVencido(hoje)).toList());
        String mensagem = "Estoque insuficiente. Disponível: " + unidadeMedida.formatar(disponivel);
        if (vencido.signum() > 0) {
            mensagem += ". Há " + unidadeMedida.formatar(vencido) + " em lotes vencidos: registre a perda deles";
        }
        return mensagem;
    }

    private static BigDecimal somarSaldos(List<Lote> lotes) {
        return lotes.stream().map(Lote::getSaldo).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static String novoCodigoDeOperacao() {
        return UUID.randomUUID().toString();
    }
}
