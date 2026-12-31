package br.uff.poo.rpg.repository;

import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.model.Personagem;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/** Utilitário comum às implementações de repositório para gravar personagens em disco. */
final class ArquivoRepositorio {

    private ArquivoRepositorio() {
    }

    static void validar(Personagem item) {
        if (item == null) {
            throw new IllegalArgumentException("personagem não pode ser nulo");
        }
    }

    static void validar(Path caminho, FormatadorRegistro<Personagem> formatador) {
        if (caminho == null) {
            throw new IllegalArgumentException("caminho não pode ser nulo");
        }
        if (formatador == null) {
            throw new IllegalArgumentException("formatador não pode ser nulo");
        }
    }

    static void gravar(Collection<Personagem> itens, Path caminho, FormatadorRegistro<Personagem> formatador)
            throws IOException {
        List<Personagem> ordenados = new ArrayList<>(itens);
        ordenados.sort(Comparator.comparingInt(Personagem::getId));
        Path pai = caminho.toAbsolutePath().getParent();
        if (pai != null) {
            Files.createDirectories(pai);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(caminho, StandardCharsets.UTF_8)) {
            for (Personagem p : ordenados) {
                writer.write(formatador.formatar(p));
                writer.newLine();
            }
        }
    }
}
