package br.com.kardex.controller;

import br.com.kardex.config.SecurityConfig;
import br.com.kardex.controller.request.SaidaRequest;
import br.com.kardex.controller.response.OperacaoResponse;
import br.com.kardex.domain.TipoMovimentacao;
import br.com.kardex.exception.RegraNegocioException;
import br.com.kardex.security.RespostasDeSeguranca;
import br.com.kardex.service.MovimentacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste de "fatia" da camada web: sobe só o controller, a validação, o
 * ErroHandler e as regras de segurança (sem banco). O service é um mock.
 * @WithMockUser coloca um usuário logado sem precisar de senha.
 */
@WebMvcTest(MovimentacaoController.class)
@Import({SecurityConfig.class, RespostasDeSeguranca.class})
class MovimentacaoControllerTest {

    private static final String SAIDA = """
            {"produtoId": 1, "quantidade": 3, "observacao": "Venda"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovimentacaoService movimentacaoService;

    // O login de verdade (banco) não entra na fatia web.
    @MockitoBean
    private UserDetailsService userDetailsService;

    @Test
    void semLoginVolta401NoFormatoPadrao() throws Exception {
        mockMvc.perform(post("/movimentacoes/saidas").contentType(MediaType.APPLICATION_JSON).content(SAIDA))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"Kardex\""))
                .andExpect(jsonPath("$.mensagem").value("Faça login para acessar a API (HTTP Basic: usuário e senha)"));

        verifyNoInteractions(movimentacaoService);
    }

    @Test
    @WithMockUser(username = "operador", roles = "OPERADOR")
    void operadorRegistraSaidaEmSeuProprioNome() throws Exception {
        when(movimentacaoService.registrarSaida(any(), any())).thenReturn(new OperacaoResponse("codigo",
                TipoMovimentacao.SAIDA, 1L, "LAT-LEITE-1L", new BigDecimal("3"), new BigDecimal("7"), List.of()));

        mockMvc.perform(post("/movimentacoes/saidas").contentType(MediaType.APPLICATION_JSON).content(SAIDA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("SAIDA"))
                .andExpect(jsonPath("$.estoqueAtual").value(7));

        // O responsável vem do login, nunca do corpo da requisição.
        verify(movimentacaoService).registrarSaida(new SaidaRequest(1L, new BigDecimal("3"), "Venda"), "operador");
    }

    @Test
    @WithMockUser(username = "operador", roles = "OPERADOR")
    void operadorNaoRegistraPerdaNemAjuste() throws Exception {
        mockMvc.perform(post("/movimentacoes/perdas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loteId\": 1, \"quantidade\": 1, \"motivo\": \"Quebra\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensagem").value("Seu perfil não tem permissão para esta operação"));
        mockMvc.perform(post("/movimentacoes/ajustes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loteId\": 1, \"contagem\": 1, \"motivo\": \"Inventário\"}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(movimentacaoService);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMIN")
    void perdaSemMotivoVolta400SemChegarAoService() throws Exception {
        mockMvc.perform(post("/movimentacoes/perdas").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"loteId\": 1, \"quantidade\": 1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O motivo é obrigatório"));

        verifyNoInteractions(movimentacaoService);
    }

    @Test
    @WithMockUser(username = "operador", roles = "OPERADOR")
    void regraDeNegocioDoServiceVira422() throws Exception {
        when(movimentacaoService.registrarSaida(any(), eq("operador")))
                .thenThrow(new RegraNegocioException("Estoque insuficiente. Disponível: 2 un"));

        mockMvc.perform(post("/movimentacoes/saidas").contentType(MediaType.APPLICATION_JSON).content(SAIDA))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("Estoque insuficiente. Disponível: 2 un"));
    }

    @Test
    @WithMockUser(username = "operador", roles = "OPERADOR")
    void paginaGrandeDemaisVolta400() throws Exception {
        mockMvc.perform(get("/movimentacoes").param("tamanho", "500"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O tamanho da página deve ser de 1 a 100"));
    }
}
