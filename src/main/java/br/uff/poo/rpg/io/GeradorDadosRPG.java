package br.uff.poo.rpg.io;

import br.uff.poo.rpg.model.FabricaPersonagem;
import br.uff.poo.rpg.model.Personagem;
import br.uff.poo.rpg.model.Raca;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;

/** Gera arquivos de personagens aleatórios, de forma sequencial ou concorrente. */
public class GeradorDadosRPG {

    private static final String[] NOMES = {
        "Aragorn", "Legolas", "Gimli", "Thorin", "Elara", "Merlin", "Brienne", "Kaelen", "Sylvara", "Drogan",
        "Isolde", "Borin", "Faelan", "Morgana", "Ragnar", "Seraphine", "Eldrin", "Thalia", "Grommash", "Lyra",
        "Caius", "Nimue", "Balthazar", "Freya", "Orion", "Zephyr", "Astrid", "Hadrian", "Vex", "Rowan"
    };
    private static final String[] EPITETOS = {
        "do Norte", "das Sombras", "Ferro-Velho", "o Sabio", "Punho de Trovao", "Lamina Rubra", "da Aurora",
        "o Destemido", "Coracao de Pedra", "Vento Livre", "da Montanha", "o Errante", "Olho de Aguia", "da Floresta"
    };
    private static final String[] ITENS = {
        "Espada Longa de Aco", "Cajado do Sabio", "Arco Longo Elfico", "Escudo de Carvalho", "Elmo de Ferro",
        "Armadura de Placas", "Manto Mistico", "Botas Rapidas", "Pocao de Vida Maior", "Elixir de Mana"
    };
    private static final Raca[] RACAS = Raca.values();
    private static final long DATA_MIN = LocalDate.of(2015, 1, 1).toEpochDay();
    private static final long DATA_MAX = LocalDate.of(2025, 12, 31).toEpochDay();
    private static final int MAX_ITENS = 5;
    private static final int NIVEL_MAX = 100;
    private static final double XP_MAX = 100_000.0;
    private static final int ATRIBUTO_MAX = 50;
    private static final int TAMANHO_MAX_BLOCO = 50_000;

    private final FormatadorRegistro<Personagem> formatador;

    public GeradorDadosRPG(FormatadorRegistro<Personagem> formatador) {
        if (formatador == null) {
            throw new IllegalArgumentException("formatador não pode ser nulo");
        }
        this.formatador = formatador;
    }

    public void gerarSequencial(Path caminho, int quantidade) throws IOException {
        validar(caminho, quantidade);
        Random random = new Random();
        try (BufferedWriter writer = abrir(caminho)) {
            for (int i = 1; i <= quantidade; i++) {
                writer.write(formatador.formatar(criarPersonagemAleatorio(i, random)));
                writer.newLine();
            }
        }
    }

    public void gerarConcorrente(Path caminho, int quantidade, int numThreads) throws IOException {
        validar(caminho, quantidade);
        if (numThreads < 1) {
            throw new IllegalArgumentException("numThreads deve ser >= 1");
        }
        int numBlocos = Math.min(quantidade,
                Math.max(numThreads, (quantidade + TAMANHO_MAX_BLOCO - 1) / TAMANHO_MAX_BLOCO));
        int base = quantidade / numBlocos;
        int resto = quantidade % numBlocos;

        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        try (BufferedWriter writer = abrir(caminho)) {
            List<Future<List<String>>> futuros = new ArrayList<>(numBlocos);
            int proximoId = 1;
            for (int b = 0; b < numBlocos; b++) {
                int tamanho = base + (b < resto ? 1 : 0);
                futuros.add(executor.submit(tarefaBloco(proximoId, tamanho)));
                proximoId += tamanho;
            }
            for (int b = 0; b < futuros.size(); b++) {
                List<String> bloco = futuros.get(b).get();
                // Liberta a referência ao bloco já gravado, para o GC recolher a memória durante a escrita.
                futuros.set(b, null);
                for (String linha : bloco) {
                    writer.write(linha);
                    writer.newLine();
                }
            }
        } catch (ExecutionException e) {
            executor.shutdownNow();
            throw new IOException("falha ao gerar bloco de registros", e.getCause());
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            throw new IOException("geração interrompida", e);
        } finally {
            executor.shutdown();
        }
    }

    private Callable<List<String>> tarefaBloco(int idInicial, int tamanho) {
        return () -> {
            Random random = ThreadLocalRandom.current();
            List<String> linhas = new ArrayList<>(tamanho);
            for (int i = 0; i < tamanho; i++) {
                linhas.add(formatador.formatar(criarPersonagemAleatorio(idInicial + i, random)));
            }
            return linhas;
        };
    }

    /** Cria um personagem aleatório com o ID dado. Seguro entre threads se cada uma usar o seu próprio {@code Random}. */
    public static Personagem criarPersonagemAleatorio(int id, Random random) {
        String nome = NOMES[random.nextInt(NOMES.length)] + " " + EPITETOS[random.nextInt(EPITETOS.length)];
        Raca raca = RACAS[random.nextInt(RACAS.length)];
        int nivel = 1 + random.nextInt(NIVEL_MAX);
        double xp = random.nextDouble() * XP_MAX;
        LocalDate data = LocalDate.ofEpochDay(DATA_MIN + random.nextLong(DATA_MAX - DATA_MIN + 1));
        double atributo = random.nextInt(ATRIBUTO_MAX + 1);

        String tipo = FabricaPersonagem.TIPOS.get(random.nextInt(FabricaPersonagem.TIPOS.size()));
        Personagem p = FabricaPersonagem.criar(tipo, id, nome, raca, nivel, xp, data, atributo);
        int qtdItens = random.nextInt(MAX_ITENS + 1);
        for (int i = 0; i < qtdItens; i++) {
            p.adicionarItem(ITENS[random.nextInt(ITENS.length)]);
        }
        return p;
    }

    private static void validar(Path caminho, int quantidade) {
        if (caminho == null) {
            throw new IllegalArgumentException("caminho não pode ser nulo");
        }
        if (quantidade < 1) {
            throw new IllegalArgumentException("quantidade deve ser >= 1");
        }
    }

    private static BufferedWriter abrir(Path caminho) throws IOException {
        Path pai = caminho.toAbsolutePath().getParent();
        if (pai != null) {
            Files.createDirectories(pai);
        }
        return Files.newBufferedWriter(caminho, StandardCharsets.UTF_8);
    }
}
