package br.uff.poo.rpg.repository;

import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.model.Personagem;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Repositório sem sincronização: seguro apenas com uma única thread. */
public class RepositorioSequencial implements Repositorio<Personagem> {

    private final Map<Integer, Personagem> dados = new HashMap<>();

    @Override
    public void adicionar(Personagem item) {
        ArquivoRepositorio.validar(item);
        dados.put(item.getId(), item);
    }

    @Override
    public boolean remover(int id) {
        return dados.remove(id) != null;
    }

    @Override
    public Personagem buscar(int id) {
        return dados.get(id);
    }

    @Override
    public List<Personagem> listarTodos() {
        return new ArrayList<>(dados.values());
    }

    @Override
    public int tamanho() {
        return dados.size();
    }

    @Override
    public void salvarEmArquivo(Path caminho, FormatadorRegistro<Personagem> formatador) throws IOException {
        ArquivoRepositorio.validar(caminho, formatador);
        ArquivoRepositorio.gravar(dados.values(), caminho, formatador);
    }
}
