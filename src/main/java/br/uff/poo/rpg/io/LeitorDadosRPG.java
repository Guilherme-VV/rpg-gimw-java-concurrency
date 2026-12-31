package br.uff.poo.rpg.io;

import br.uff.poo.rpg.model.Personagem;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Lê arquivos de personagens, de forma sequencial ou com parsing concorrente. Linhas em branco são ignoradas. */
public class LeitorDadosRPG {

    private final FormatadorRegistro<Personagem> formatador;

    public LeitorDadosRPG(FormatadorRegistro<Personagem> formatador) {
        if (formatador == null) {
            throw new IllegalArgumentException("formatador não pode ser nulo");
        }
        this.formatador = formatador;
    }

    public List<Personagem> lerSequencial(Path caminho) throws IOException {
        validar(caminho);
        List<Personagem> resultado = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(caminho, StandardCharsets.UTF_8)) {
            String linha;
            while ((linha = reader.readLine()) != null) {
                if (!linha.isBlank()) {
                    resultado.add(formatador.parsear(linha));
                }
            }
        }
        return resultado;
    }

    public List<Personagem> lerConcorrente(Path caminho, int numThreads) throws IOException {
        validar(caminho);
        if (numThreads < 1) {
            throw new IllegalArgumentException("numThreads deve ser >= 1");
        }
        List<String> linhas = Files.readAllLines(caminho, StandardCharsets.UTF_8);
        if (linhas.isEmpty()) {
            return new ArrayList<>();
        }
        int numBlocos = Math.min(numThreads, linhas.size());
        int base = linhas.size() / numBlocos;
        int resto = linhas.size() % numBlocos;

        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        try {
            List<Future<List<Personagem>>> futuros = new ArrayList<>(numBlocos);
            int inicio = 0;
            for (int b = 0; b < numBlocos; b++) {
                int fim = inicio + base + (b < resto ? 1 : 0);
                futuros.add(executor.submit(tarefaBloco(linhas.subList(inicio, fim))));
                inicio = fim;
            }
            List<Personagem> resultado = new ArrayList<>(linhas.size());
            for (Future<List<Personagem>> futuro : futuros) {
                resultado.addAll(futuro.get());
            }
            return resultado;
        } catch (ExecutionException e) {
            executor.shutdownNow();
            throw new IOException("falha ao processar bloco de linhas", e.getCause());
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            throw new IOException("leitura interrompida", e);
        } finally {
            executor.shutdown();
        }
    }

    private Callable<List<Personagem>> tarefaBloco(List<String> bloco) {
        return () -> {
            List<Personagem> parcial = new ArrayList<>(bloco.size());
            for (String linha : bloco) {
                if (!linha.isBlank()) {
                    parcial.add(formatador.parsear(linha));
                }
            }
            return parcial;
        };
    }

    private static void validar(Path caminho) {
        if (caminho == null) {
            throw new IllegalArgumentException("caminho não pode ser nulo");
        }
    }
}
