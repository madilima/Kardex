package br.com.kardex.domain;

import br.com.kardex.exception.RegraNegocioException;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;

/**
 * Unidade em que o produto é contado. Algumas aceitam frações (1,250 kg de queijo),
 * outras só números inteiros (não existe meia caixa de leite no estoque).
 */
@Getter
@RequiredArgsConstructor
public enum UnidadeMedida {

    UN("un", false),
    CX("cx", false),
    PCT("pct", false),
    KG("kg", true),
    L("L", true),
    M("m", true);

    public static final int CASAS_DECIMAIS = 3;

    private final String sigla;
    private final boolean fracionavel;

    /** Quantidade de uma movimentação: maior que zero. */
    public void validar(BigDecimal quantidade) {
        if (quantidade == null || quantidade.signum() <= 0) {
            throw new RegraNegocioException("A quantidade deve ser maior que zero");
        }
        validarCasas(quantidade);
    }

    /** Contagem de inventário ou estoque mínimo: pode ser zero, nunca negativa. */
    public void validarContagem(BigDecimal quantidade) {
        if (quantidade == null || quantidade.signum() < 0) {
            throw new RegraNegocioException("A quantidade não pode ser negativa");
        }
        validarCasas(quantidade);
    }

    /** 12 un, 2,5 kg, 0,75 L */
    public String formatar(BigDecimal quantidade) {
        return quantidade.stripTrailingZeros().toPlainString().replace('.', ',') + " " + sigla;
    }

    private void validarCasas(BigDecimal quantidade) {
        int casas = Math.max(quantidade.stripTrailingZeros().scale(), 0);
        if (!fracionavel && casas > 0) {
            throw new RegraNegocioException("Produtos contados em " + sigla + " aceitam só quantidades inteiras");
        }
        if (casas > CASAS_DECIMAIS) {
            throw new RegraNegocioException("A quantidade pode ter no máximo " + CASAS_DECIMAIS + " casas decimais");
        }
    }
}
