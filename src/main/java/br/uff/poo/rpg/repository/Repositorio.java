package br.uff.poo.rpg.repository;

import br.uff.poo.rpg.io.FormatadorRegistro;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface Repositorio<T> {

    /** Insere o item ou substitui o existente com o mesmo ID. */
    void adicionar(T item);

    /** @return true se o ID existia e foi removido. */
    boolean remover(int id);

    /** @return o item com o ID dado, ou null se não existir. */
    T buscar(int id);

    /** @return cópia defensiva com todos os itens. */
    List<T> listarTodos();

    int tamanho();

    /** Grava todos os itens no arquivo, um por linha, ordenados por ID. */
    void salvarEmArquivo(Path caminho, FormatadorRegistro<T> formatador) throws IOException;

    /** Libera recursos (ex.: ActorSystem). Não faz nada por padrão. */
    default void encerrar() {
    }
}
