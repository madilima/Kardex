package br.com.kardex.repository;

import br.com.kardex.domain.Lote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LoteRepository extends JpaRepository<Lote, Long> {

    boolean existsByProdutoIdAndCodigo(Long produtoId, String codigo);

    /** Os lotes que ainda têm saldo. A ordem de saída (FEFO/FIFO) é aplicada no domínio. */
    @Query("select l from Lote l where l.produto.id = :produtoId and l.saldo > 0")
    List<Lote> comSaldo(Long produtoId);

    /** Todos os lotes do produto, inclusive os que já zeraram, do mais recente para o mais antigo. */
    @Query("select l from Lote l where l.produto.id = :produtoId order by l.dataEntrada desc, l.id desc")
    List<Lote> todosDoProduto(Long produtoId);

    /** Só o id do produto, sem carregar o lote: o lote é lido depois de travar o produto. */
    @Query("select l.produto.id from Lote l where l.id = :id")
    Optional<Long> buscarProdutoId(Long id);

    /** Quanto vale o estoque inteiro pelo custo de cada lote. */
    @Query("select coalesce(sum(l.saldo * l.custoUnitario), 0) from Lote l where l.saldo > 0")
    BigDecimal valorEmEstoque();

    /** Lotes com saldo e validade até a data (os vencidos inclusive), de produtos ativos. */
    @Query("""
            select l from Lote l join fetch l.produto p
            where l.saldo > 0 and l.validade <= :data and p.ativo = true
            order by l.validade, p.nome
            """)
    List<Lote> comSaldoVencendoAte(LocalDate data);
}
