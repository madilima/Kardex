package br.com.kardex.api;

import br.com.kardex.config.RelogioDeTeste;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração: sobem a aplicação inteira com o banco H2 em memória
 * (perfil "h2"), aplicam as migrations do Flyway, criam os dados iniciais e
 * chamam a API com login de verdade (HTTP Basic + BCrypt). Nada é mock aqui.
 *
 * O relógio é fixo (RelogioDeTeste): "hoje" é 07/12/2026.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Import(RelogioDeTeste.class)
class KardexApiTest {

    // SKUs e lotes únicos, já que o banco é compartilhado entre os testes.
    private static final AtomicLong SEQUENCIA = new AtomicLong(System.nanoTime() % 1_000_000);

    @Autowired
    private MockMvc mockMvc;

    @Test
    void dadosIniciaisGeramOsAlertasEsperados() throws Exception {
        mockMvc.perform(get("/alertas").with(operador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diasAntecedencia").value(15))
                // Café (10 de 15) e iogurte (14 de 20), em ordem de nome.
                .andExpect(jsonPath("$.estoqueBaixo[*].sku", contains("MER-CAFE-500", "LAT-IOG-170")))
                // Banana (2 dias), iogurte (3 dias) e o segundo lote de leite (5 dias).
                .andExpect(jsonPath("$.vencendo[*].lote", contains("BN1203", "IO2611", "LT2611B")))
                // Sobraram 6 litros do primeiro lote de leite, que venceu anteontem.
                .andExpect(jsonPath("$.vencidos", hasSize(1)))
                .andExpect(jsonPath("$.vencidos[0].lote").value("LT2610A"))
                .andExpect(jsonPath("$.vencidos[0].saldo").value(6))
                .andExpect(jsonPath("$.vencidos[0].diasParaVencer").value(-2));

        // A rotina diária pode ser disparada na hora pelo admin (envia pelos notificadores).
        mockMvc.perform(post("/alertas/verificar").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(6));
    }

    @Test
    void painelTrazTotaisEOsUltimos30Dias() throws Exception {
        mockMvc.perform(get("/painel").with(operador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dias", hasSize(30)))
                .andExpect(jsonPath("$.dias[0].data").value("2026-11-08"))
                .andExpect(jsonPath("$.dias[29].data").value("2026-12-07"))
                .andExpect(jsonPath("$.lotesVencidos").value(1))
                .andExpect(jsonPath("$.produtosAtivos").isNumber());
    }

    /** O front (outra origem) pode chamar a API, e um 401 não abre a janela de login do navegador. */
    @Test
    void frontNaOrigemPermitidaPassaPeloCors() throws Exception {
        mockMvc.perform(options("/produtos")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "authorization,x-requested-with"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));

        mockMvc.perform(get("/produtos").header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().doesNotExist("WWW-Authenticate"));

        mockMvc.perform(options("/produtos")
                        .header("Origin", "http://site-estranho.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    @Test
    void saidaSegueOFefoMesmoQuandoOLoteQueVencePrimeiroEntrouDepois() throws Exception {
        long produtoId = cadastrarProduto("UN", true, "5");

        entrada(produtoId, "VENCE-DEPOIS", "2027-02-01", "10").andExpect(status().isCreated());
        entrada(produtoId, "VENCE-ANTES", "2026-12-20", "10")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estoqueAtual").value(20))
                .andExpect(jsonPath("$.movimentacoes[0].usuario").value("operador"));

        // 12 unidades: as 10 do lote que vence antes e 2 do outro, numa operação só.
        enviar(post("/movimentacoes/saidas"), operador(), """
                {"produtoId": %d, "quantidade": 12, "observacao": "Venda"}
                """.formatted(produtoId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quantidade").value(12))
                .andExpect(jsonPath("$.estoqueAtual").value(8))
                .andExpect(jsonPath("$.movimentacoes[*].lote", contains("VENCE-ANTES", "VENCE-DEPOIS")))
                .andExpect(jsonPath("$.movimentacoes[*].quantidade", contains(10.0, 2.0)));

        // O detalhe mostra o próximo lote a sair primeiro.
        mockMvc.perform(get("/produtos/{id}", produtoId).with(operador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lotesNaOrdemDeSaida", hasSize(1)))
                .andExpect(jsonPath("$.lotesNaOrdemDeSaida[0].codigo").value("VENCE-DEPOIS"))
                .andExpect(jsonPath("$.lotesNaOrdemDeSaida[0].saldo").value(8))
                .andExpect(jsonPath("$.produto.abaixoDoMinimo").value(false));

        // Histórico: 2 entradas + 2 linhas da saída, do mais recente para o mais antigo.
        mockMvc.perform(get("/movimentacoes").param("produtoId", String.valueOf(produtoId)).with(operador()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos").value(4))
                .andExpect(jsonPath("$.conteudo[*].usuario", contains("operador", "operador", "operador", "operador")));
    }

    @Test
    void perdaEAjusteSaoDoAdminEExigemMotivo() throws Exception {
        long produtoId = cadastrarProduto("KG", true, "1");
        String resposta = entrada(produtoId, "QJ" + SEQUENCIA.incrementAndGet(), "2026-12-30", "5.5")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long loteId = ((Number) JsonPath.read(resposta, "$.movimentacoes[0].loteId")).longValue();

        enviar(post("/movimentacoes/perdas"), operador(), """
                {"loteId": %d, "quantidade": 1, "motivo": "Mofo"}
                """.formatted(loteId))
                .andExpect(status().isForbidden());

        enviar(post("/movimentacoes/perdas"), admin(), """
                {"loteId": %d, "quantidade": 0.75}
                """.formatted(loteId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("O motivo é obrigatório"));

        enviar(post("/movimentacoes/perdas"), admin(), """
                {"loteId": %d, "quantidade": 0.75, "motivo": "Mofo"}
                """.formatted(loteId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("PERDA"))
                .andExpect(jsonPath("$.estoqueAtual").value(4.75));

        // Contagem física: havia 4,8 kg, e não 4,75.
        enviar(post("/movimentacoes/ajustes"), admin(), """
                {"loteId": %d, "contagem": 4.8, "motivo": "Pesagem do inventário"}
                """.formatted(loteId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("AJUSTE_POSITIVO"))
                .andExpect(jsonPath("$.quantidade").value(0.05))
                .andExpect(jsonPath("$.movimentacoes[0].usuario").value("admin"));
    }

    @Test
    void regrasDeAcessoPorPerfil() throws Exception {
        mockMvc.perform(get("/produtos"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/produtos").with(httpBasic("operador", "senha-errada")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Usuário ou senha inválidos"));

        mockMvc.perform(get("/produtos").with(operador())).andExpect(status().isOk());
        mockMvc.perform(get("/usuarios/eu").with(operador()))
                .andExpect(jsonPath("$.perfil").value("OPERADOR"));

        // Operador não cadastra produto, não vê relatório nem usuários.
        enviar(post("/categorias"), operador(), "{\"nome\": \"Padaria\"}").andExpect(status().isForbidden());
        mockMvc.perform(get("/relatorios/giro").with(operador())).andExpect(status().isForbidden());
        mockMvc.perform(get("/usuarios").with(operador())).andExpect(status().isForbidden());
        mockMvc.perform(post("/alertas/verificar").with(operador())).andExpect(status().isForbidden());

        mockMvc.perform(get("/relatorios/giro").with(admin())).andExpect(status().isOk());
    }

    @Test
    void usuarioInativoNaoEntraEAdminNaoSeInativa() throws Exception {
        String login = "temp" + SEQUENCIA.incrementAndGet();
        String resposta = enviar(post("/usuarios"), admin(), """
                {"nome": "Temporário", "login": "%s", "senha": "senha-forte-1", "perfil": "OPERADOR"}
                """.formatted(login.toUpperCase()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value(login))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        long id = ((Number) JsonPath.read(resposta, "$.id")).longValue();

        mockMvc.perform(get("/usuarios/eu").with(httpBasic(login, "senha-forte-1"))).andExpect(status().isOk());
        mockMvc.perform(patch("/usuarios/{id}/inativar", id).with(admin())).andExpect(status().isOk());
        mockMvc.perform(get("/usuarios/eu").with(httpBasic(login, "senha-forte-1")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Usuário inativo"));

        String eu = mockMvc.perform(get("/usuarios/eu").with(admin())).andReturn().getResponse().getContentAsString();
        mockMvc.perform(patch("/usuarios/{id}/inativar", ((Number) JsonPath.read(eu, "$.id")).longValue())
                        .with(admin()))
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void cadastroRecusaSkuRepetidoEPrecoDeVendaAbaixoDoCusto() throws Exception {
        enviar(post("/produtos"), admin(), produtoJson("LAT-LEITE-1L", "UN", true, "4.00", "6.00", "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Já existe um produto com o SKU LAT-LEITE-1L"));

        enviar(post("/produtos"), admin(), produtoJson(novoSku(), "UN", true, "6.00", "5.00", "1"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.mensagem").value("O preço de venda não pode ser menor que o preço de custo"));
    }

    @Test
    void relatoriosEmJsonCsvEPdf() throws Exception {
        String json = mockMvc.perform(get("/relatorios/balanco").param("inicio", "2026-11-01")
                        .param("fim", "2026-11-30").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.produtos").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        // O balanço fecha: inicial + entradas - saídas - perdas + ajustes = final.
        BigDecimal esperado = numero(json, "$.total.estoqueInicial").add(numero(json, "$.total.entradas"))
                .subtract(numero(json, "$.total.saidas")).subtract(numero(json, "$.total.perdas"))
                .add(numero(json, "$.total.ajustes"));
        assertThat(numero(json, "$.total.estoqueFinal")).isEqualByComparingTo(esperado);

        mockMvc.perform(get("/relatorios/giro").with(admin()))
                .andExpect(jsonPath("$.dias").value(30))
                .andExpect(jsonPath("$.produtos[?(@.sku == 'MER-ARROZ-5KG')].saidas", contains(24.0)));

        byte[] csv = mockMvc.perform(get("/relatorios/giro/csv").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition",
                        startsWith("attachment; filename=\"giro-de-estoque_2026-11-08_a_2026-12-07.csv\"")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(csv, StandardCharsets.UTF_8)).startsWith("﻿SKU;Produto;Un.;");

        byte[] pdf = mockMvc.perform(get("/relatorios/balanco/pdf").with(admin()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    }

    /**
     * 10 saídas simultâneas de 1 unidade num estoque de 5: a trava pessimista no
     * produto faz uma esperar a outra. Exatamente 5 passam e o estoque não fica negativo.
     */
    @Test
    void saidasSimultaneasNaoDeixamOEstoqueNegativo() throws Exception {
        long produtoId = cadastrarProduto("UN", false, "0");
        entrada(produtoId, "L" + SEQUENCIA.incrementAndGet(), null, "5").andExpect(status().isCreated());

        Callable<Integer> saida = () -> enviar(post("/movimentacoes/saidas"), operador(),
                "{\"produtoId\": %d, \"quantidade\": 1}".formatted(produtoId))
                .andReturn().getResponse().getStatus();

        ExecutorService threads = Executors.newFixedThreadPool(10);
        List<Future<Integer>> resultados = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            resultados.add(threads.submit(saida));
        }
        List<Integer> status = new ArrayList<>();
        for (Future<Integer> resultado : resultados) {
            status.add(resultado.get());
        }
        threads.shutdown();

        assertThat(status).containsOnly(201, 422);
        assertThat(status).filteredOn(codigo -> codigo == 201).hasSize(5);
        mockMvc.perform(get("/produtos/{id}", produtoId).with(admin()))
                .andExpect(jsonPath("$.produto.estoqueAtual").value(0));
    }

    // ------------------------------------------------------------------

    private static RequestPostProcessor admin() {
        return httpBasic("admin", "admin123");
    }

    private static RequestPostProcessor operador() {
        return httpBasic("operador", "operador123");
    }

    private ResultActions enviar(MockHttpServletRequestBuilder requisicao, RequestPostProcessor login, String json)
            throws Exception {
        return mockMvc.perform(requisicao.with(login).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions entrada(long produtoId, String lote, String validade, String quantidade) throws Exception {
        String validadeJson = validade == null ? "null" : "\"" + validade + "\"";
        return enviar(post("/movimentacoes/entradas"), operador(), """
                {"produtoId": %d, "codigoLote": "%s", "validade": %s, "quantidade": %s}
                """.formatted(produtoId, lote, validadeJson, quantidade));
    }

    /** Admin cadastra um produto com SKU novo na categoria 1 e devolve o id. */
    private long cadastrarProduto(String unidade, boolean perecivel, String minimo) throws Exception {
        String resposta = enviar(post("/produtos"), admin(),
                produtoJson(novoSku(), unidade, perecivel, "10.00", "15.00", minimo))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(resposta, "$.id")).longValue();
    }

    private static String produtoJson(String sku, String unidade, boolean perecivel, String custo, String venda,
                                      String minimo) {
        return """
                {"sku": "%s", "nome": "Produto de teste %s", "categoriaId": 1, "unidadeMedida": "%s",
                 "precoCusto": %s, "precoVenda": %s, "estoqueMinimo": %s, "perecivel": %s}
                """.formatted(sku, sku, unidade, custo, venda, minimo, perecivel);
    }

    private static String novoSku() {
        return "TST-" + SEQUENCIA.incrementAndGet();
    }

    private static BigDecimal numero(String json, String caminho) {
        return new BigDecimal(String.valueOf((Object) JsonPath.read(json, caminho)));
    }
}
