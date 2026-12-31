package br.uff.poo.rpg;

import br.uff.poo.rpg.benchmark.ExecutorBenchmark;
import br.uff.poo.rpg.benchmark.ExperimentosBatch;
import br.uff.poo.rpg.io.FormatadorCsv;
import br.uff.poo.rpg.io.FormatadorPipe;
import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.io.GeradorDadosRPG;
import br.uff.poo.rpg.io.LeitorDadosRPG;
import br.uff.poo.rpg.io.TamanhoArquivo;
import br.uff.poo.rpg.model.FabricaPersonagem;
import br.uff.poo.rpg.model.Personagem;
import br.uff.poo.rpg.model.Raca;
import br.uff.poo.rpg.repository.Repositorio;
import br.uff.poo.rpg.repository.RepositorioAtoresPekko;
import br.uff.poo.rpg.repository.RepositorioConcorrenteLocks;
import br.uff.poo.rpg.repository.RepositorioSequencial;
import br.uff.poo.rpg.simulation.SimuladorConcorrente;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Scanner;
import java.util.TreeMap;
import java.util.function.Supplier;

public class Main {

    private static final Path DIRETORIO_DADOS = Paths.get("dados");
    private static final int LIMITE_LISTAGEM = 10;

    private final Scanner entrada = new Scanner(System.in);
    private Repositorio<Personagem> repositorioAtivo;

    public static void main(String[] args) {
        if (args.length > 0 && "--batch".equals(args[0])) {
            // Uso: --batch [diretorioDados] [arquivoRelatorio.md]
            Path dados = args.length > 1 ? Paths.get(args[1]) : Paths.get("dados_batch");
            Path relatorio = args.length > 2 ? Paths.get(args[2]) : Paths.get("dados_relatorio.md");
            try {
                ExperimentosBatch.executar(dados, relatorio);
            } catch (IOException | RuntimeException e) {
                System.err.println("Falha no modo batch: " + e);
                System.exit(1);
            }
            return;
        }
        new Main().executar();
    }

    private void executar() {
        try {
            boolean continuar = true;
            while (continuar) {
                System.out.println();
                System.out.println("===== RPG - Concorrência em POO =====");
                System.out.println("1 - Benchmark Etapa 1 (geração) e Etapa 2 (leitura)");
                System.out.println("2 - Modo interativo Etapa 3 (repositórios)");
                System.out.println("3 - Simulação concorrente Etapa 3 (Locks x Atores Pekko)");
                System.out.println("0 - Sair");
                String opcao = lerLinha("Opção: ");
                if (opcao == null) {
                    break;
                }
                try {
                    switch (opcao) {
                        case "1" -> menuBenchmark();
                        case "2" -> menuInterativo();
                        case "3" -> menuSimulacao();
                        case "0" -> continuar = false;
                        default -> System.out.println("Opção inválida.");
                    }
                } catch (IOException | RuntimeException e) {
                    System.out.println("Erro: " + e.getMessage());
                }
            }
        } finally {
            encerrarRepositorioAtivo();
            System.out.println("Até logo!");
        }
    }

    // ---------------------------------------------------------------- Opção 1

    private void menuBenchmark() throws IOException {
        System.out.println("1 - Só PEQUENO e MEDIO (rápido)");
        System.out.println("2 - Todos (inclui GRANDE e GIGANTE; demorado, use -Xmx4g)");
        String op = lerLinha("Escolha: ");
        TamanhoArquivo[] tamanhos;
        if ("1".equals(op)) {
            tamanhos = new TamanhoArquivo[] {TamanhoArquivo.PEQUENO, TamanhoArquivo.MEDIO};
        } else if ("2".equals(op)) {
            tamanhos = TamanhoArquivo.values();
        } else {
            System.out.println("Opção inválida.");
            return;
        }
        int warmup = lerInt("Execuções de aquecimento", 2);
        int medidas = lerInt("Execuções medidas", 5);
        new ExecutorBenchmark(warmup, medidas).executarBenchmarkEtapas1e2(DIRETORIO_DADOS, tamanhos);
        System.out.println("Arquivos gerados em: " + DIRETORIO_DADOS.toAbsolutePath());
    }

    // ---------------------------------------------------------------- Opção 2

    private void menuInterativo() throws IOException {
        System.out.println("Implementação: 1 - Sequencial | 2 - Locks (ReadWriteLock) | 3 - Atores Pekko");
        Supplier<Repositorio<Personagem>> fabrica = switch (lerLinhaOuVazio("Escolha: ")) {
            case "1" -> RepositorioSequencial::new;
            case "2" -> RepositorioConcorrenteLocks::new;
            case "3" -> RepositorioAtoresPekko::new;
            default -> null;
        };
        if (fabrica == null) {
            System.out.println("Opção inválida.");
            return;
        }
        repositorioAtivo = fabrica.get();
        Repositorio<Personagem> repo = repositorioAtivo;
        String nomeImpl = repo.getClass().getSimpleName();
        try {
            while (true) {
                System.out.println();
                System.out.printf("--- %s (%d registros) ---%n", nomeImpl, repo.tamanho());
                System.out.println("1 - Adicionar    2 - Remover    3 - Buscar    4 - Listar resumo");
                System.out.println("5 - Salvar em arquivo    6 - Carregar de arquivo    7 - Popular com aleatórios");
                System.out.println("0 - Voltar");
                String op = lerLinha("Opção: ");
                if (op == null || "0".equals(op)) {
                    return;
                }
                try {
                    switch (op) {
                        case "1" -> opAdicionar(repo);
                        case "2" -> opRemover(repo);
                        case "3" -> opBuscar(repo);
                        case "4" -> opListar(repo);
                        case "5" -> opSalvar(repo, nomeImpl);
                        case "6" -> opCarregar(repo);
                        case "7" -> opPopular(repo);
                        default -> System.out.println("Opção inválida.");
                    }
                } catch (IllegalArgumentException e) {
                    System.out.println("Dados inválidos: " + e.getMessage());
                }
            }
        } finally {
            encerrarRepositorioAtivo();
        }
    }

    private void opAdicionar(Repositorio<Personagem> repo) {
        String tipo = lerLinhaOuVazio("Tipo " + FabricaPersonagem.TIPOS + ": ");
        int id = lerInt("ID", -1);
        String nome = lerLinhaOuVazio("Nome: ");
        Raca raca = lerRaca();
        int nivel = lerInt("Nível (1..100)", 1);
        double xp = lerDouble("XP", 0);
        double atributo = lerDouble("Atributo específico (bônus/poder de cura)", 0);
        LocalDate data = lerData();
        Personagem p = FabricaPersonagem.criar(tipo, id, nome, raca, nivel, xp, data, atributo);
        String itens = lerLinhaOuVazio("Itens do inventário separados por ';' (vazio = nenhum): ");
        for (String item : itens.split(";")) {
            if (!item.isBlank()) {
                p.adicionarItem(item.trim());
            }
        }
        boolean existia = repo.buscar(p.getId()) != null;
        long t0 = System.nanoTime();
        repo.adicionar(p);
        long dt = System.nanoTime() - t0;
        System.out.println((existia ? "Atualizado: " : "Adicionado: ") + descrever(p));
        imprimirTempo("adicionar", dt);
    }

    private void opRemover(Repositorio<Personagem> repo) {
        int id = lerInt("ID a remover", -1);
        long t0 = System.nanoTime();
        boolean ok = repo.remover(id);
        long dt = System.nanoTime() - t0;
        System.out.println(ok ? "Removido." : "ID não encontrado.");
        imprimirTempo("remover", dt);
    }

    private void opBuscar(Repositorio<Personagem> repo) {
        int id = lerInt("ID a buscar", -1);
        long t0 = System.nanoTime();
        Personagem p = repo.buscar(id);
        long dt = System.nanoTime() - t0;
        if (p == null) {
            System.out.println("ID não encontrado.");
        } else {
            System.out.println(descrever(p));
            System.out.println("  Inventário: " + (p.getInventario().isEmpty() ? "(vazio)" : p.getInventario()));
        }
        imprimirTempo("buscar", dt);
    }

    private void opListar(Repositorio<Personagem> repo) {
        long t0 = System.nanoTime();
        List<Personagem> todos = repo.listarTodos();
        long dt = System.nanoTime() - t0;

        Map<String, Integer> porTipo = new TreeMap<>();
        double somaPoder = 0;
        for (Personagem p : todos) {
            porTipo.merge(p.getTipo(), 1, Integer::sum);
            somaPoder += p.calcularPoderCombate();
        }
        System.out.println("Total: " + todos.size() + " | por tipo: " + porTipo);
        if (!todos.isEmpty()) {
            System.out.printf(Locale.ROOT, "Poder de combate médio: %.2f%n", somaPoder / todos.size());
            List<Personagem> ordenados = new ArrayList<>(todos);
            ordenados.sort(Comparator.comparingInt(Personagem::getId));
            System.out.println("Primeiros " + Math.min(LIMITE_LISTAGEM, ordenados.size()) + " por ID:");
            for (Personagem p : ordenados.subList(0, Math.min(LIMITE_LISTAGEM, ordenados.size()))) {
                System.out.println("  " + descrever(p));
            }
        }
        imprimirTempo("listarTodos", dt);
    }

    private void opSalvar(Repositorio<Personagem> repo, String nomeImpl) throws IOException {
        FormatadorRegistro<Personagem> formatador = lerFormatador();
        String padrao = DIRETORIO_DADOS.resolve("saida_" + nomeImpl + ".txt").toString();
        String caminho = lerLinhaOuVazio("Arquivo de destino [" + padrao + "]: ");
        Path destino = Paths.get(caminho.isBlank() ? padrao : caminho);
        long t0 = System.nanoTime();
        repo.salvarEmArquivo(destino, formatador);
        long dt = System.nanoTime() - t0;
        System.out.println(repo.tamanho() + " registros salvos em " + destino.toAbsolutePath());
        imprimirTempo("salvarEmArquivo", dt);
    }

    private void opCarregar(Repositorio<Personagem> repo) throws IOException {
        FormatadorRegistro<Personagem> formatador = lerFormatador();
        String padrao = DIRETORIO_DADOS.resolve(TamanhoArquivo.PEQUENO.getNomeArquivo()).toString();
        String caminho = lerLinhaOuVazio("Arquivo de origem [" + padrao + "]: ");
        Path origem = Paths.get(caminho.isBlank() ? padrao : caminho);
        List<Personagem> lidos = new LeitorDadosRPG(formatador)
                .lerConcorrente(origem, Runtime.getRuntime().availableProcessors());
        long t0 = System.nanoTime();
        for (Personagem p : lidos) {
            repo.adicionar(p);
        }
        long dt = System.nanoTime() - t0;
        System.out.println(lidos.size() + " registros lidos e adicionados.");
        imprimirTempo("adicionar (carga total)", dt);
    }

    private void opPopular(Repositorio<Personagem> repo) {
        int quantidade = lerInt("Quantidade", 1000);
        int idInicial = lerInt("ID inicial", 1);
        Random random = new Random();
        long t0 = System.nanoTime();
        for (int i = 0; i < quantidade; i++) {
            repo.adicionar(GeradorDadosRPG.criarPersonagemAleatorio(idInicial + i, random));
        }
        long dt = System.nanoTime() - t0;
        System.out.println(quantidade + " personagens adicionados.");
        imprimirTempo("adicionar (lote, inclui geração)", dt);
    }

    // ---------------------------------------------------------------- Opção 3

    private void menuSimulacao() {
        int iniciais = lerInt("Registros iniciais (M)", 10_000);
        int ops = lerInt("Operações por thread", 20_000);
        int warmup = lerInt("Execuções de aquecimento", 1);
        int medidas = lerInt("Execuções medidas", 3);
        SimuladorConcorrente.compararLocksVsAtores(iniciais, ops, warmup, medidas, 1, 2, 4, 8);
    }

    // ---------------------------------------------------------------- Utilitários

    private void encerrarRepositorioAtivo() {
        if (repositorioAtivo != null) {
            repositorioAtivo.encerrar();
            repositorioAtivo = null;
        }
    }

    private static String descrever(Personagem p) {
        return String.format(Locale.ROOT, "#%d %s [%s, %s] nível %d, XP %.1f, poder %.2f, %d itens",
                p.getId(), p.getNome(), p.getTipo(), p.getRaca(), p.getNivel(), p.getXp(),
                p.calcularPoderCombate(), p.getInventario().size());
    }

    private static void imprimirTempo(String operacao, long nanos) {
        System.out.printf(Locale.ROOT, "Tempo de %s: %.3f ms (%,d ns)%n", operacao, nanos / 1_000_000.0, nanos);
    }

    private FormatadorRegistro<Personagem> lerFormatador() {
        return "2".equals(lerLinhaOuVazio("Formato: 1 - CSV (padrão) | 2 - Pipe: "))
                ? new FormatadorPipe() : new FormatadorCsv();
    }

    private Raca lerRaca() {
        while (true) {
            String r = lerLinhaOuVazio("Raça " + List.of(Raca.values()) + ": ").toUpperCase(Locale.ROOT);
            try {
                return Raca.valueOf(r);
            } catch (IllegalArgumentException e) {
                System.out.println("Raça inválida.");
            }
        }
    }

    private LocalDate lerData() {
        while (true) {
            String s = lerLinhaOuVazio("Data de criação AAAA-MM-DD [hoje]: ");
            if (s.isBlank()) {
                return LocalDate.now();
            }
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("Data inválida.");
            }
        }
    }

    private int lerInt(String rotulo, int padrao) {
        while (true) {
            String s = lerLinhaOuVazio(rotulo + " [" + padrao + "]: ");
            if (s.isBlank()) {
                return padrao;
            }
            try {
                return Integer.parseInt(s.replace("_", ""));
            } catch (NumberFormatException e) {
                System.out.println("Número inteiro inválido.");
            }
        }
    }

    private double lerDouble(String rotulo, double padrao) {
        while (true) {
            String s = lerLinhaOuVazio(rotulo + " [" + padrao + "]: ");
            if (s.isBlank()) {
                return padrao;
            }
            try {
                return Double.parseDouble(s.replace(',', '.'));
            } catch (NumberFormatException e) {
                System.out.println("Número inválido.");
            }
        }
    }

    /** @return a linha sem espaços nas pontas, ou null no fim da entrada. */
    private String lerLinha(String prompt) {
        System.out.print(prompt);
        System.out.flush();
        return entrada.hasNextLine() ? entrada.nextLine().trim() : null;
    }

    /** Como {@link #lerLinha}, mas no fim da entrada aborta a operação em curso. */
    private String lerLinhaOuVazio(String prompt) {
        String s = lerLinha(prompt);
        if (s == null) {
            throw new IllegalStateException("fim da entrada");
        }
        return s;
    }
}
