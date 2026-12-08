package br.com.kardex.repository;

import br.com.kardex.domain.Produto;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    boolean existsBySku(String sku);

    boolean existsByCategoriaId(Long categoriaId);

    long countByAtivoTrue();

    /**
     * SELECT ... FOR UPDATE: trava a linha do produto até o fim da transação.
     * Duas movimentações do mesmo produto acontecem uma depois da outra, e a
     * segunda já enxerga o estoque atualizado pela primeira.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Produto p where p.id = :id")
    Optional<Produto> travar(Long id);

    @Query("select p from Produto p join fetch p.categoria where p.id = :id")
    Optional<Produto> buscarComCategoria(Long id);

    /** Filtros opcionais: um parâmetro nulo (ou false) não filtra. */
    @Query("""
            select p from Produto p join fetch p.categoria
            where (:categoriaId is null or p.categoria.id = :categoriaId)
              and (:busca is null
                   or lower(p.nome) like lower(concat('%', :busca, '%'))
                   or p.sku like upper(concat('%', :busca, '%')))
              and (:incluirInativos = true or p.ativo = true)
              and (:abaixoDoMinimo = false or p.estoqueAtual < p.estoqueMinimo)
            order by p.nome
            """)
    List<Produto> listar(Long categoriaId, String busca, boolean incluirInativos, boolean abaixoDoMinimo);

    /** Para o alerta diário: produtos ativos com estoque abaixo do mínimo. */
    @Query("select p from Produto p where p.ativo = true and p.estoqueAtual < p.estoqueMinimo order by p.nome")
    List<Produto> abaixoDoMinimo();
}
