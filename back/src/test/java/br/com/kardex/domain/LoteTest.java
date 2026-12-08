package br.com.kardex.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static br.com.kardex.domain.Fabrica.HOJE;
import static br.com.kardex.domain.Fabrica.bd;
import static br.com.kardex.domain.Fabrica.lote;
import static org.assertj.core.api.Assertions.assertThat;

class LoteTest {

    /** Validade em dias a partir de hoje, com 15 dias de antecedência para o alerta. */
    @ParameterizedTest(name = "validade em {0} dia(s) -> {1}")
    @CsvSource({
            "-1, VENCIDO",
            "0,  VENCE_EM_BREVE",   // vale até hoje, inclusive
            "15, VENCE_EM_BREVE",
            "16, DENTRO_DA_VALIDADE"
    })
    void situacaoDaValidade(int dias, SituacaoValidade esperada) {
        assertThat(SituacaoValidade.de(HOJE.plusDays(dias), HOJE, 15)).isEqualTo(esperada);
    }

    @Test
    void semValidade() {
        assertThat(SituacaoValidade.de(null, HOJE, 15)).isEqualTo(SituacaoValidade.SEM_VALIDADE);
    }

    @Test
    void ordemDeSaidaPoeValidadeAntesDaEntradaESemValidadeNoFim() {
        Produto produto = Fabrica.perecivel();
        Lote venceEm20 = lote(produto, "A", 20, "1", -10);
        Lote venceEm5EntrouDepois = lote(produto, "B", 5, "1", -1);
        Lote venceEm5EntrouAntes = lote(produto, "C", 5, "1", -3);

        List<Lote> lotes = new ArrayList<>(List.of(venceEm20, venceEm5EntrouDepois, venceEm5EntrouAntes));
        lotes.sort(Lote.ORDEM_DE_SAIDA);

        assertThat(lotes).extracting(Lote::getCodigo).containsExactly("C", "B", "A");
    }

    @Test
    void valorEmEstoqueEhSaldoVezesCusto() {
        Produto queijo = Fabrica.perecivel(UnidadeMedida.KG);
        Lote lote = queijo.darEntrada("QJ01", HOJE.plusDays(10), bd("1.250"), bd("31.50"), null, Fabrica.hoje())
                .lote();

        assertThat(lote.valorEmEstoque()).isEqualByComparingTo("39.38"); // 39,375 arredondado
        assertThat(lote.diasParaVencer(HOJE)).isEqualTo(10);
    }

    @Test
    void unidadeFormataComVirgulaESemZerosSobrando() {
        assertThat(UnidadeMedida.KG.formatar(bd("2.500"))).isEqualTo("2,5 kg");
        assertThat(UnidadeMedida.UN.formatar(bd("12.000"))).isEqualTo("12 un");
    }
}
