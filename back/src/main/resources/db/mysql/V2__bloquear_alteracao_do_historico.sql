-- O histórico de movimentações é imutável também no banco: nem a aplicação nem
-- alguém conectado direto no MySQL consegue alterar ou apagar uma linha.
-- Um erro se corrige com uma nova movimentação (ajuste), nunca editando o passado.
--
-- Fica numa pasta só do MySQL (db/mysql) porque a sintaxe de trigger muda de
-- banco para banco. Os testes, no H2, rodam só db/migration.

CREATE TRIGGER movimentacao_sem_update
    BEFORE UPDATE ON movimentacao
    FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'O histórico de movimentações não pode ser alterado';

CREATE TRIGGER movimentacao_sem_delete
    BEFORE DELETE ON movimentacao
    FOR EACH ROW
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'O histórico de movimentações não pode ser apagado';
