package br.com.kardex.repository;

import br.com.kardex.domain.Movimentacao;
import br.com.kardex.domain.TipoMovimentacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Estende Repository (e não JpaRepository) de propósito: só declara o que o
 * histórico pode fazer. Não existe delete nem saveAll aqui, e a entidade é
 * @Immutable, então um save nunca vira UPDATE.
 */
public interface MovimentacaoRepository extends Repository<Movimentacao, Long> {

    Movimentacao save(Movimentacao movimentacao);

    /** Histórico paginado, do mais recente para o mais antigo. Filtros nulos não filtram. */
    @Query(value = """
            select m from Movimentacao m join fetch m.produto join fetch m.lote
            where m.dataHora >= :inicio and m.dataHora < :fim
              and (:produtoId is null or m.produto.id = :produtoId)
              and (:tipo is null or m.tipo = :tipo)
              and (:usuario is null or m.usuario = :usuario)
            order by m.dataHora desc, m.id desc
            """,
            countQuery = """
                    select count(m) from Movimentacao m
                    where m.dataHora >= :inicio and m.dataHora < :fim
                      and (:produtoId is null or m.produto.id = :produtoId)
                      and (:tipo is null or m.tipo = :tipo)
                      and (:usuario is null or m.usuario = :usuario)
                    """)
    Page<Movimentacao> buscar(LocalDateTime inicio, LocalDateTime fim, Long produtoId, TipoMovimentacao tipo,
                              String usuario, Pageable pagina);

    /**
     * Cada movimentação do período como (data/hora, tipo, valor). O agrupamento por dia é
     * feito no Java: "extrair a data" tem uma função diferente em cada banco.
     */
    @Query("""
            select new br.com.kardex.repository.ValorMovimentado(m.dataHora, m.tipo, m.quantidade * m.custoUnitario)
            from Movimentacao m
            where m.dataHora >= :inicio and m.dataHora < :fim
            """)
    List<ValorMovimentado> valoresEntre(LocalDateTime inicio, LocalDateTime fim);

    /** Somas por produto e tipo de tudo o que aconteceu antes de uma data: dá o estoque naquela data. */
    @Query("""
            select new br.com.kardex.repository.TotalMovimentado(
                m.produto.id, m.tipo, sum(m.quantidade), sum(m.quantidade * m.custoUnitario))
            from Movimentacao m
            where m.dataHora < :data
            group by m.produto.id, m.tipo
            """)
    List<TotalMovimentado> totaisAntesDe(LocalDateTime data);

    /** Somas por produto e tipo do que aconteceu num período [inicio, fim). */
    @Query("""
            select new br.com.kardex.repository.TotalMovimentado(
                m.produto.id, m.tipo, sum(m.quantidade), sum(m.quantidade * m.custoUnitario))
            from Movimentacao m
            where m.dataHora >= :inicio and m.dataHora < :fim
            group by m.produto.id, m.tipo
            """)
    List<TotalMovimentado> totaisEntre(LocalDateTime inicio, LocalDateTime fim);
}
