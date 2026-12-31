package br.uff.poo.rpg.repository;

import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.model.Personagem;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/** Repositório thread-safe: leituras concorrentes entre si, escritas exclusivas. */
public class RepositorioConcorrenteLocks implements Repositorio<Personagem> {

    private final Map<Integer, Personagem> dados = new HashMap<>();
    private final ReentrantReadWriteLock rw = new ReentrantReadWriteLock();
    private final Lock leitura = rw.readLock();
    private final Lock escrita = rw.writeLock();

    @Override
    public void adicionar(Personagem item) {
        ArquivoRepositorio.validar(item);
        escrita.lock();
        try {
            dados.put(item.getId(), item);
        } finally {
            escrita.unlock();
        }
    }

    @Override
    public boolean remover(int id) {
        escrita.lock();
        try {
            return dados.remove(id) != null;
        } finally {
            escrita.unlock();
        }
    }

    @Override
    public Personagem buscar(int id) {
        leitura.lock();
        try {
            return dados.get(id);
        } finally {
            leitura.unlock();
        }
    }

    @Override
    public List<Personagem> listarTodos() {
        leitura.lock();
        try {
            return new ArrayList<>(dados.values());
        } finally {
            leitura.unlock();
        }
    }

    @Override
    public int tamanho() {
        leitura.lock();
        try {
            return dados.size();
        } finally {
            leitura.unlock();
        }
    }

    @Override
    public void salvarEmArquivo(Path caminho, FormatadorRegistro<Personagem> formatador) throws IOException {
        ArquivoRepositorio.validar(caminho, formatador);
        leitura.lock();
        try {
            ArquivoRepositorio.gravar(dados.values(), caminho, formatador);
        } finally {
            leitura.unlock();
        }
    }
}
