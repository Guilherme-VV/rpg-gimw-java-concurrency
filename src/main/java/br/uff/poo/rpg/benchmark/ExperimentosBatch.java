package br.uff.poo.rpg.benchmark;

import br.uff.poo.rpg.benchmark.ExecutorBenchmark.Estatistica;
import br.uff.poo.rpg.io.FormatadorCsv;
import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.io.GeradorDadosRPG;
import br.uff.poo.rpg.io.LeitorDadosRPG;
import br.uff.poo.rpg.io.TamanhoArquivo;
import br.uff.poo.rpg.model.Personagem;
import br.uff.poo.rpg.repository.Repositorio;
import br.uff.poo.rpg.repository.RepositorioAtoresPekko;
import br.uff.poo.rpg.repository.RepositorioConcorrenteLocks;
import br.uff.poo.rpg.repository.RepositorioSequencial;
import br.uff.poo.rpg.simulation.ResultadoSimulacao;
import br.uff.poo.rpg.simulation.SimuladorConcorrente;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Modo não-interativo ({@code --batch}): executa todos os experimentos das Etapas 1, 2 e 3 e grava
 * os resultados em tabelas Markdown. O arquivo é regravado a cada seção concluída.
 */
public final class ExperimentosBatch {

    private static final int WARMUP = 2;
    private static final int MEDIDAS = 5;
    private static final int[] THREADS = {1, 2, 4, 8};
    private static final int OPS_INDIVIDUAIS = 10_000;
    private static final int SIM_REGISTROS_INICIAIS = 10_000;
    private static final int SIM_OPS_POR_THREAD = 20_000;
    private static final double MB = 1024.0 * 1024.0;

    private final Path dirDados;
    private final Path arquivoMd;
    private final StringBuilder secEtapa1 = new StringBuilder();
    private final StringBuilder secEtapa2 = new StringBuilder();
    private final StringBuilder secOps = new StringBuilder();
    private final StringBuilder secSim = new StringBuilder();
    private final String cabecalho;
    private long sumidouro;

    private ExperimentosBatch(Path dirDados, Path arquivoMd) {
        this.dirDados = dirDados;
        this.arquivoMd = arquivoMd;
        this.cabecalho = montarCabecalho();
    }

    public static void executar(Path dirDados, Path arquivoMd) throws IOException {
        ExperimentosBatch batch = new ExperimentosBatch(dirDados, arquivoMd);
        long inicio = System.nanoTime();
        try {
            batch.etapas1e2();
            batch.operacoesIndividuais();
            batch.simulacao();
        } finally {
            batch.limparDados();
        }
        System.out.printf(Locale.ROOT, "%nConcluído em %.1f min. Relatório: %s%n",
                (System.nanoTime() - inicio) / 6e10, arquivoMd.toAbsolutePath());
    }

    // ------------------------------------------------------------ Etapas 1 e 2

    private void etapas1e2() throws IOException {
        FormatadorRegistro<Personagem> formatador = new FormatadorCsv();
        GeradorDadosRPG gerador = new GeradorDadosRPG(formatador);
        LeitorDadosRPG leitor = new LeitorDadosRPG(formatador);
        ExecutorBenchmark bench = new ExecutorBenchmark(WARMUP, MEDIDAS);
        Files.createDirectories(dirDados);

        secEtapa1.append("## 2. Etapa 1 — Geração de dados (sequencial × concorrente)\n\n");
        secEtapa2.append("## 3. Etapa 2 — Leitura e parsing (sequencial × concorrente)\n\n");

        for (TamanhoArquivo tamanho : TamanhoArquivo.values()) {
            Path arquivo = dirDados.resolve(tamanho.getNomeArquivo());
            int n = tamanho.getQuantidadeRegistros();
            log("Etapa 1 - geração " + tamanho);

            Estatistica seq = bench.medir(() -> gerador.gerarSequencial(arquivo, n));
            List<String[]> linhas = new ArrayList<>();
            linhas.add(linhaEtapa("Sequencial", seq, seq));
            for (int t : THREADS) {
                Estatistica c = bench.medir(() -> gerador.gerarConcorrente(arquivo, n, t));
                linhas.add(linhaEtapa("Concorrente, " + t + (t == 1 ? " thread" : " threads"), c, seq));
            }
            double tamanhoMb = Files.size(arquivo) / MB;
            secEtapa1.append(String.format(Locale.ROOT, "### %s — %,d registros (≈ %.1f MB)%n%n", tamanho.name(), n, tamanhoMb));
            tabelaEtapa(secEtapa1, linhas);
            salvar();

            // Arquivo gerado de forma sequencial, para a leitura partir de um arquivo íntegro.
            gerador.gerarSequencial(arquivo, n);
            log("Etapa 2 - leitura " + tamanho);
            Estatistica seqL = bench.medir(() -> sumidouro += leitor.lerSequencial(arquivo).size());
            linhas = new ArrayList<>();
            linhas.add(linhaEtapa("Sequencial", seqL, seqL));
            for (int t : THREADS) {
                Estatistica c = bench.medir(() -> sumidouro += leitor.lerConcorrente(arquivo, t).size());
                linhas.add(linhaEtapa("Concorrente, " + t + (t == 1 ? " thread" : " threads"), c, seqL));
            }
            secEtapa2.append(String.format(Locale.ROOT, "### %s — %,d registros%n%n", tamanho.name(), n));
            tabelaEtapa(secEtapa2, linhas);
            salvar();
        }
    }

    private static String[] linhaEtapa(String modo, Estatistica e, Estatistica seq) {
        return new String[] {modo, f2(e.mediaMs()), f2(e.desvioMs()),
                f2(ExecutorBenchmark.speedup(seq.mediaMs(), e.mediaMs())) + "×"};
    }

    private static void tabelaEtapa(StringBuilder sb, List<String[]> linhas) {
        sb.append("| Modo | Média (ms) | Desvio padrão (ms) | Speedup |\n|---|---:|---:|---:|\n");
        for (String[] l : linhas) {
            sb.append("| ").append(String.join(" | ", l)).append(" |\n");
        }
        sb.append('\n');
    }

    // ------------------------------------------------------------ Etapa 3: operações individuais

    private void operacoesIndividuais() throws IOException {
        log("Etapa 3 - operações individuais");
        Map<String, Supplier<Repositorio<Personagem>>> impls = implementacoes(true);
        int n = OPS_INDIVIDUAIS;
        FormatadorRegistro<Personagem> formatador = new FormatadorCsv();

        secOps.append("## 4. Etapa 3 — Tempo das operações individuais (uma única thread)\n\n");
        secOps.append(String.format(Locale.ROOT,
                "Cada execução parte de um repositório novo com %,d personagens. Mede-se, em lote: %,d `buscar` "
                        + "(IDs existentes sorteados), %,d `adicionar` (IDs novos), `salvarEmArquivo` (%,d registros, CSV) e "
                        + "%,d `remover` (os IDs adicionados). Tempos por operação em µs; salvar em ms. "
                        + "%d execuções de aquecimento descartadas e %d medidas (média ± desvio padrão).%n%n",
                n, n, n, 2 * n, n, WARMUP, MEDIDAS));
        secOps.append("| Implementação | buscar (µs/op) | adicionar (µs/op) | remover (µs/op) | salvarEmArquivo (ms) |\n"
                + "|---|---:|---:|---:|---:|\n");

        for (Map.Entry<String, Supplier<Repositorio<Personagem>>> impl : impls.entrySet()) {
            double[] tBus = new double[MEDIDAS];
            double[] tAdd = new double[MEDIDAS];
            double[] tRem = new double[MEDIDAS];
            double[] tSal = new double[MEDIDAS];
            Path destino = dirDados.resolve("ops_" + impl.getKey() + ".txt");
            for (int run = 0; run < WARMUP + MEDIDAS; run++) {
                Random rnd = new Random(42);
                List<Personagem> novos = new ArrayList<>(n);
                for (int i = 1; i <= n; i++) {
                    novos.add(GeradorDadosRPG.criarPersonagemAleatorio(n + i, rnd));
                }
                int[] idsBusca = new int[n];
                for (int i = 0; i < n; i++) {
                    idsBusca[i] = 1 + rnd.nextInt(n);
                }
                Repositorio<Personagem> repo = impl.getValue().get();
                try {
                    for (int i = 1; i <= n; i++) {
                        repo.adicionar(GeradorDadosRPG.criarPersonagemAleatorio(i, rnd));
                    }
                    long t0 = System.nanoTime();
                    int achados = 0;
                    for (int id : idsBusca) {
                        if (repo.buscar(id) != null) {
                            achados++;
                        }
                    }
                    long dBus = System.nanoTime() - t0;
                    sumidouro += achados;

                    t0 = System.nanoTime();
                    for (Personagem p : novos) {
                        repo.adicionar(p);
                    }
                    long dAdd = System.nanoTime() - t0;

                    t0 = System.nanoTime();
                    repo.salvarEmArquivo(destino, formatador);
                    long dSal = System.nanoTime() - t0;

                    t0 = System.nanoTime();
                    int removidos = 0;
                    for (Personagem p : novos) {
                        if (repo.remover(p.getId())) {
                            removidos++;
                        }
                    }
                    long dRem = System.nanoTime() - t0;
                    if (removidos != n || repo.tamanho() != n) {
                        throw new IllegalStateException("inconsistência nas operações individuais em " + impl.getKey());
                    }
                    if (run >= WARMUP) {
                        int k = run - WARMUP;
                        tBus[k] = dBus / 1000.0 / n;
                        tAdd[k] = dAdd / 1000.0 / n;
                        tRem[k] = dRem / 1000.0 / n;
                        tSal[k] = dSal / 1e6;
                    }
                } finally {
                    repo.encerrar();
                }
            }
            secOps.append("| ").append(impl.getKey()).append(" | ").append(mediaDp(tBus, 3)).append(" | ")
                    .append(mediaDp(tAdd, 3)).append(" | ").append(mediaDp(tRem, 3)).append(" | ")
                    .append(mediaDp(tSal, 2)).append(" |\n");
            salvar();
        }
        secOps.append('\n');
        salvar();
    }

    // ------------------------------------------------------------ Etapa 3: simulação concorrente

    private void simulacao() {
        log("Etapa 3 - simulação concorrente");
        Map<String, Supplier<Repositorio<Personagem>>> impls = implementacoes(false);

        secSim.append("## 5. Etapa 3 — Simulação concorrente de carga mista (Locks × Atores Pekko)\n\n");
        secSim.append(String.format(Locale.ROOT,
                "Repositório inicial com %,d personagens; cada thread cliente executa %,d operações "
                        + "(50%% `buscar`, 25%% `adicionar` com IDs exclusivos, 25%% `remover` de IDs sorteados). "
                        + "A carga total cresce com o número de threads. %d execuções de aquecimento descartadas e %d medidas. "
                        + "\"Escalabilidade\" = throughput com N threads ÷ throughput com 1 thread da mesma implementação.%n%n",
                SIM_REGISTROS_INICIAIS, SIM_OPS_POR_THREAD, WARMUP, MEDIDAS));

        Map<String, Map<Integer, double[]>> tempos = new LinkedHashMap<>();
        Map<String, Map<Integer, Double>> throughput = new LinkedHashMap<>();
        Map<String, Map<Integer, ResultadoSimulacao>> ultimos = new LinkedHashMap<>();
        Map<String, Map<Integer, Integer>> consistentes = new LinkedHashMap<>();
        for (String nome : impls.keySet()) {
            tempos.put(nome, new LinkedHashMap<>());
            throughput.put(nome, new LinkedHashMap<>());
            ultimos.put(nome, new LinkedHashMap<>());
            consistentes.put(nome, new LinkedHashMap<>());
        }

        for (int n : THREADS) {
            SimuladorConcorrente sim = new SimuladorConcorrente(SIM_REGISTROS_INICIAIS, n, SIM_OPS_POR_THREAD);
            for (Map.Entry<String, Supplier<Repositorio<Personagem>>> impl : impls.entrySet()) {
                log("  simulação " + impl.getKey() + " com " + n + " thread(s)");
                for (int i = 0; i < WARMUP; i++) {
                    simularUmaVez(sim, impl.getValue());
                }
                double[] t = new double[MEDIDAS];
                double[] ops = new double[MEDIDAS];
                int ok = 0;
                ResultadoSimulacao ultimo = null;
                for (int i = 0; i < MEDIDAS; i++) {
                    System.gc();
                    ultimo = simularUmaVez(sim, impl.getValue());
                    t[i] = ultimo.tempoMs();
                    ops[i] = ultimo.throughputOpsPorSegundo();
                    if (ultimo.consistente()) {
                        ok++;
                    }
                }
                tempos.get(impl.getKey()).put(n, t);
                throughput.get(impl.getKey()).put(n, Estatistica.de(ops).mediaMs());
                ultimos.get(impl.getKey()).put(n, ultimo);
                consistentes.get(impl.getKey()).put(n, ok);
            }
        }

        secSim.append("### 5.1 Desempenho\n\n");
        secSim.append("| Threads | Implementação | Média (ms) | Desvio padrão (ms) | Throughput (ops/s) | Escalabilidade |\n"
                + "|---:|---|---:|---:|---:|---:|\n");
        for (int n : THREADS) {
            for (String nome : impls.keySet()) {
                Estatistica e = Estatistica.de(tempos.get(nome).get(n));
                double thr = throughput.get(nome).get(n);
                secSim.append(String.format(Locale.ROOT, "| %d | %s | %s | %s | %,.0f | %s× |%n", n, nome,
                        f2(e.mediaMs()), f2(e.desvioMs()), thr, f2(thr / throughput.get(nome).get(1))));
            }
        }
        secSim.append("\n### 5.2 Comparativo de throughput\n\n");
        secSim.append("| Threads | Locks (ops/s) | Atores Pekko (ops/s) | Locks ÷ Atores |\n|---:|---:|---:|---:|\n");
        for (int n : THREADS) {
            double locks = throughput.get("Locks (ReadWriteLock)").get(n);
            double atores = throughput.get("Atores Pekko").get(n);
            secSim.append(String.format(Locale.ROOT, "| %d | %,.0f | %,.0f | %s× |%n", n, locks, atores, f2(locks / atores)));
        }
        secSim.append("\n### 5.3 Prova de consistência (`Inicial + Adicionados − Removidos = Final`)\n\n");
        secSim.append("Valores da última execução medida de cada configuração; a última coluna conta as execuções "
                + "medidas consistentes.\n\n");
        secSim.append("| Threads | Implementação | Inicial | Adicionados | Removidos | Esperado | Final real | Consistente | Execuções consistentes |\n"
                + "|---:|---|---:|---:|---:|---:|---:|:---:|---:|\n");
        for (int n : THREADS) {
            for (String nome : impls.keySet()) {
                ResultadoSimulacao r = ultimos.get(nome).get(n);
                secSim.append(String.format(Locale.ROOT, "| %d | %s | %,d | %,d | %,d | %,d | %,d | %s | %d/%d |%n",
                        n, nome, r.tamanhoInicial(), r.adicionadosReais(), r.removidosReais(), r.tamanhoEsperado(),
                        r.tamanhoReal(), r.consistente() ? "Sim" : "NÃO", consistentes.get(nome).get(n), MEDIDAS));
            }
        }
        secSim.append('\n');
        try {
            salvar();
        } catch (IOException e) {
            throw new IllegalStateException("falha ao gravar o relatório", e);
        }
    }

    private static ResultadoSimulacao simularUmaVez(SimuladorConcorrente sim, Supplier<Repositorio<Personagem>> fabrica) {
        Repositorio<Personagem> repo = fabrica.get();
        try {
            return sim.simular(repo);
        } finally {
            repo.encerrar();
        }
    }

    // ------------------------------------------------------------ Utilitários

    private static Map<String, Supplier<Repositorio<Personagem>>> implementacoes(boolean comSequencial) {
        Map<String, Supplier<Repositorio<Personagem>>> m = new LinkedHashMap<>();
        if (comSequencial) {
            m.put("Sequencial", RepositorioSequencial::new);
        }
        m.put("Locks (ReadWriteLock)", RepositorioConcorrenteLocks::new);
        m.put("Atores Pekko", RepositorioAtoresPekko::new);
        return m;
    }

    private String montarCabecalho() {
        Runtime rt = Runtime.getRuntime();
        List<String> jvmArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
        StringBuilder sb = new StringBuilder();
        sb.append("# Dados experimentais — RPG com concorrência (Java / Apache Pekko)\n\n");
        sb.append("Gerado automaticamente por `Main --batch` em ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")))
                .append(".\n\n## 1. Ambiente de execução\n\n| Item | Valor |\n|---|---|\n");
        sb.append("| Núcleos lógicos disponíveis (`availableProcessors`) | ").append(rt.availableProcessors()).append(" |\n");
        sb.append("| Heap máximo da JVM | ").append(rt.maxMemory() / (1024 * 1024)).append(" MB |\n");
        sb.append("| Java | ").append(System.getProperty("java.version")).append(" (")
                .append(System.getProperty("java.vendor")).append(") |\n");
        sb.append("| JVM | ").append(System.getProperty("java.vm.name")).append(" ")
                .append(System.getProperty("java.vm.version")).append(" |\n");
        sb.append("| Sistema operacional | ").append(System.getProperty("os.name")).append(' ')
                .append(System.getProperty("os.version")).append(" (").append(System.getProperty("os.arch")).append(") |\n");
        sb.append("| Argumentos da JVM | `").append(String.join(" ", jvmArgs)).append("` |\n");
        sb.append("| Metodologia | ").append(WARMUP).append(" execuções de aquecimento descartadas + ").append(MEDIDAS)
                .append(" execuções medidas; tempos com `System.nanoTime()`; desvio padrão amostral (n−1); "
                        + "speedup = tempo sequencial ÷ tempo concorrente; `System.gc()` antes de cada medição |\n");
        sb.append("| Formato dos arquivos | CSV, UTF-8, 1 registro por linha |\n\n");
        return sb.toString();
    }

    private void salvar() throws IOException {
        String conteudo = cabecalho + secEtapa1 + secEtapa2 + secOps + secSim;
        Path pai = arquivoMd.toAbsolutePath().getParent();
        if (pai != null) {
            Files.createDirectories(pai);
        }
        Files.writeString(arquivoMd, conteudo, StandardCharsets.UTF_8);
    }

    private void limparDados() {
        if (!Files.isDirectory(dirDados)) {
            return;
        }
        try (Stream<Path> arquivos = Files.list(dirDados)) {
            for (Path p : (Iterable<Path>) arquivos::iterator) {
                Files.deleteIfExists(p);
            }
            Files.deleteIfExists(dirDados);
        } catch (IOException e) {
            System.err.println("Aviso: não foi possível limpar " + dirDados + ": " + e.getMessage());
        }
    }

    private static String mediaDp(double[] v, int casas) {
        Estatistica e = Estatistica.de(v);
        return String.format(Locale.ROOT, "%." + casas + "f ± %." + casas + "f", e.mediaMs(), e.desvioMs());
    }

    private static String f2(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static void log(String msg) {
        System.out.println("[batch] " + msg);
    }
}
