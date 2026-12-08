package br.com.kardex.config;

import br.com.kardex.domain.Categoria;
import br.com.kardex.domain.Entrada;
import br.com.kardex.domain.Lote;
import br.com.kardex.domain.Perfil;
import br.com.kardex.domain.Produto;
import br.com.kardex.domain.Responsavel;
import br.com.kardex.domain.UnidadeMedida;
import br.com.kardex.domain.Usuario;
import br.com.kardex.repository.CategoriaRepository;
import br.com.kardex.repository.LoteRepository;
import br.com.kardex.repository.MovimentacaoRepository;
import br.com.kardex.repository.ProdutoRepository;
import br.com.kardex.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Dados de exemplo de um mercadinho, criados na primeira subida (banco sem usuários).
 *
 * Em vez de INSERTs com saldos calculados à mão, tudo passa pelos mesmos métodos
 * do domínio que a API usa (darEntrada, darSaida, registrarPerda, ajustarLote),
 * em ordem cronológica. Os saldos sempre batem com o histórico, e as datas são
 * relativas ao dia em que o banco é criado: sempre há dois meses de histórico
 * para os relatórios e alertas para ver.
 *
 * Senhas só de desenvolvimento: troque (ou desligue app.dados-iniciais) fora da sua máquina.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.dados-iniciais", havingValue = "true")
public class DadosIniciais implements ApplicationRunner {

    private static final String ADMIN = "admin";
    private static final String OPERADOR = "operador";

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    private LocalDate hoje;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (usuarioRepository.count() > 0) {
            return;
        }
        hoje = LocalDate.now(clock);

        usuarioRepository.save(new Usuario("Marta Ribeiro", ADMIN, passwordEncoder.encode("admin123"), Perfil.ADMIN));
        usuarioRepository.save(new Usuario("Lucas Ferreira", OPERADOR, passwordEncoder.encode("operador123"),
                Perfil.OPERADOR));

        Categoria laticinios = categoria("Laticínios", "Leites, iogurtes e queijos");
        Categoria mercearia = categoria("Mercearia", "Grãos, café e não perecíveis de despensa");
        Categoria bebidas = categoria("Bebidas", "Águas, sucos e refrigerantes");
        Categoria limpeza = categoria("Limpeza e higiene", "Produtos de limpeza e higiene pessoal");
        Categoria hortifruti = categoria("Hortifrúti", "Frutas, verduras e legumes");

        // Leite: um lote venceu com 6 unidades sobrando (alerta de vencido) e o
        // próximo vence em 5 dias (alerta de "vence em breve").
        Produto leite = produto("LAT-LEITE-1L", "Leite integral 1 L", laticinios, UnidadeMedida.UN,
                "4.20", "5.99", "24", true);
        entrada(leite, "LT2610A", -45, validade(-2), "104", "4.10");
        entrada(leite, "LT2611B", -20, validade(5), "96", "4.20");
        entrada(leite, "LT2612C", -6, validade(25), "60", "4.30");
        saidas(leite, "7", -43, -40, -37, -34, -31, -28, -25, -22, -19, -16, -13, -10, -7, -4);
        // Depois que o LT2610A venceu, a saída pula para o próximo lote.
        saidas(leite, "7", -1);

        // Iogurte: abaixo do mínimo, vence em 3 dias e teve uma perda.
        Produto iogurte = produto("LAT-IOG-170", "Iogurte natural 170 g", laticinios, UnidadeMedida.UN,
                "1.80", "3.49", "20", true);
        entrada(iogurte, "IO2611", -25, validade(3), "60", "1.80");
        saidas(iogurte, "7", -24, -20, -16, -12);
        perda(iogurte, "IO2611", "4", "Embalagens estufadas", -8);
        saidas(iogurte, "7", -4, -2);

        // Queijo: vendido por quilo, com frações.
        Produto queijo = produto("LAT-QUEIJO-MUS", "Queijo muçarela", laticinios, UnidadeMedida.KG,
                "31.50", "49.90", "3", true);
        entrada(queijo, "QJ1101", -30, validade(20), "9.5", "31.50");
        saida(queijo, "1.25", -28);
        saida(queijo, "0.98", -21);
        saida(queijo, "1.5", -14);
        saida(queijo, "1.1", -7);
        saida(queijo, "0.87", -2);

        // Arroz: a saída do dia -14 termina um lote e começa o outro (duas movimentações).
        Produto arroz = produto("MER-ARROZ-5KG", "Arroz branco tipo 1 5 kg", mercearia, UnidadeMedida.PCT,
                "21.90", "28.90", "10", true);
        entrada(arroz, "AR2609", -50, validade(300), "40", "21.90");
        entrada(arroz, "AR2611", -15, validade(330), "30", "22.50");
        saidas(arroz, "6", -49, -42, -35, -28, -21, -14, -7);

        // Café: abaixo do mínimo.
        Produto cafe = produto("MER-CAFE-500", "Café torrado e moído 500 g", mercearia, UnidadeMedida.PCT,
                "14.90", "21.90", "15", true);
        entrada(cafe, "CF2610", -40, validade(120), "30", "14.90");
        saidas(cafe, "4", -35, -28, -21, -14, -7);

        Produto agua = produto("BEB-AGUA-500", "Água mineral sem gás 500 ml", bebidas, UnidadeMedida.UN,
                "0.85", "2.50", "48", true);
        entrada(agua, "AG2610", -35, validade(200), "144", "0.85");
        saidas(agua, "12", -34, -29, -24, -19, -14, -9, -4);

        // Detergente: não perecível, sai por ordem de entrada (FIFO). Teve ajuste de inventário.
        Produto detergente = produto("LIM-DET-500", "Detergente neutro 500 ml", limpeza, UnidadeMedida.UN,
                "1.95", "3.29", "12", false);
        entrada(detergente, "DT0926", -60, null, "48", "1.95");
        entrada(detergente, "DT1117", -20, null, "24", "2.05");
        saidas(detergente, "6", -55, -45, -35, -25, -15, -5);
        ajuste(detergente, "DT0926", "11", "Inventário: 1 unidade a menos na prateleira", -3);

        Produto papel = produto("LIM-PAPEL-12", "Papel higiênico folha dupla 12 rolos", limpeza,
                UnidadeMedida.PCT, "17.90", "24.90", "8", false);
        entrada(papel, "PH1107", -30, null, "20", "17.90");
        saidas(papel, "3", -25, -18, -11, -4);

        // Banana: por quilo, vence em 2 dias.
        Produto banana = produto("HOR-BANANA", "Banana prata", hortifruti, UnidadeMedida.KG,
                "4.50", "7.98", "5", true);
        entrada(banana, "BN1203", -4, validade(2), "18", "4.50");
        saida(banana, "3.4", -3);
        saida(banana, "2.9", -2);
        saida(banana, "4.1", -1);

        log.info("Dados de exemplo criados. Logins: {} / admin123 (ADMIN) e {} / operador123 (OPERADOR)",
                ADMIN, OPERADOR);
    }

    // ------------------------------------------------------------------

    private Categoria categoria(String nome, String descricao) {
        return categoriaRepository.save(new Categoria(nome, descricao));
    }

    private Produto produto(String sku, String nome, Categoria categoria, UnidadeMedida unidade, String custo,
                            String venda, String minimo, boolean perecivel) {
        return produtoRepository.save(new Produto(sku, nome, null, categoria, unidade, new BigDecimal(custo),
                new BigDecimal(venda), new BigDecimal(minimo), perecivel, quando(-90, 8)));
    }

    private void entrada(Produto produto, String lote, int dia, LocalDate validade, String quantidade,
                         String custo) {
        Entrada entrada = produto.darEntrada(lote, validade, new BigDecimal(quantidade), new BigDecimal(custo),
                "Nota fiscal de compra", new Responsavel(OPERADOR, quando(dia, 9)));
        loteRepository.save(entrada.lote());
        movimentacaoRepository.save(entrada.movimentacao());
    }

    private void saidas(Produto produto, String quantidade, int... dias) {
        for (int dia : dias) {
            saida(produto, quantidade, dia);
        }
    }

    private void saida(Produto produto, String quantidade, int dia) {
        produto.darSaida(loteRepository.comSaldo(produto.getId()), new BigDecimal(quantidade), "Venda",
                        new Responsavel(OPERADOR, quando(dia, 16)))
                .forEach(movimentacaoRepository::save);
    }

    private void perda(Produto produto, String codigoLote, String quantidade, String motivo, int dia) {
        movimentacaoRepository.save(produto.registrarPerda(lote(produto, codigoLote), new BigDecimal(quantidade),
                motivo, new Responsavel(ADMIN, quando(dia, 11))));
    }

    private void ajuste(Produto produto, String codigoLote, String contagem, String motivo, int dia) {
        movimentacaoRepository.save(produto.ajustarLote(lote(produto, codigoLote), new BigDecimal(contagem),
                motivo, new Responsavel(ADMIN, quando(dia, 18))));
    }

    private Lote lote(Produto produto, String codigo) {
        return loteRepository.comSaldo(produto.getId()).stream()
                .filter(lote -> lote.getCodigo().equals(codigo))
                .findFirst()
                .orElseThrow();
    }

    /** Dia relativo a hoje (-3 = três dias atrás), na hora indicada. */
    private LocalDateTime quando(int dia, int hora) {
        return hoje.plusDays(dia).atTime(hora, 0);
    }

    private LocalDate validade(int dia) {
        return hoje.plusDays(dia);
    }
}
