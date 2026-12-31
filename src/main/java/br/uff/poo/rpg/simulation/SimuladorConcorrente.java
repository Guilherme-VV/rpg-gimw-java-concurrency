package br.uff.poo.rpg.simulation;

import br.uff.poo.rpg.benchmark.ExecutorBenchmark.Estatistica;
import br.uff.poo.rpg.io.GeradorDadosRPG;
import br.uff.poo.rpg.model.Personagem;
import br.uff.poo.rpg.repository.Repositorio;
import br.uff.poo.rpg.repository.RepositorioAtoresPekko;
import br.uff.poo.rpg.repository.RepositorioConcorrenteLocks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Dispara N threads clientes com carga mista (50% buscar, 25% adicionar, 25% remover)
 * contra qualquer {@link Repositorio} e valida a consistência do tamanho final.
 */
public class SimuladorConcorrente {

    private static final double NS_POR_MS = 1_000_000.0;
    private static final int PCT_BUSCAR = 50;
    private static final int PCT_ADICIONAR = 25;

    private final int registrosIniciais;
    private final int numThreads;
    private final int operacoesPorThread;

    public SimuladorConcorrente(int registrosIniciais, int numThreads, int operacoesPorThread) {
        if (registrosIniciais < 1) {
            throw new IllegalArgumentException("registrosIniciais deve ser >= 1");
        }
        if (numThreads < 1) {
            throw new IllegalArgumentException("numThreads deve ser >= 1");
        }
        if (operacoesPorThread < 1) {
            throw new IllegalArgumentException("operacoesPorThread deve ser >= 1");
        }
        this.registrosIniciais = registrosIniciais;
        this.numThreads = numThreads;
        this.operacoesPorThread = operacoesPorThread;
    }

    /** Executa a simulação. O repositório deve estar vazio; não é encerrado aqui. */
    public ResultadoSimulacao simular(Repositorio<Personagem> repo) {
        if (repo.tamanho() != 0) {
            throw new IllegalStateException("o repositório deve começar vazio");
        }
        Random seed = new Random();
        for (int id = 1; id <= registrosIniciais; id++) {
            repo.adicionar(GeradorDadosRPG.criarPersonagemAleatorio(id, seed));
        }
        int inicial = repo.tamanho();

        AtomicInteger proximoId = new AtomicInteger(registrosIniciais + 1);
        AtomicInteger adicionados = new AtomicInteger();
        AtomicInteger removidos = new AtomicInteger();
        CountDownLatch largada = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(numThreads);
        long inicio;
        long fim;
        try {
            List<Future<?>> futuros = new ArrayList<>(numThreads);
            for (int t = 0; t < numThreads; t++) {
                futuros.add(executor.submit(() -> {
                    largada.await();
                    ThreadLocalRandom rnd = ThreadLocalRandom.current();
                    for (int i = 0; i < operacoesPorThread; i++) {
                        int sorteio = rnd.nextInt(100);
                        if (sorteio < PCT_BUSCAR) {
                            repo.buscar(rnd.nextInt(1, proximoId.get()));
                        } else if (sorteio < PCT_BUSCAR + PCT_ADICIONAR) {
                            // ID exclusivo: nunca colide com outra thread nem com os iniciais.
                            int id = proximoId.getAndIncrement();
                            repo.adicionar(GeradorDadosRPG.criarPersonagemAleatorio(id, rnd));
                            adicionados.incrementAndGet();
                        } else if (repo.remover(rnd.nextInt(1, proximoId.get()))) {
                            removidos.incrementAndGet();
                        }
                    }
                    return null;
                }));
            }
            inicio = System.nanoTime();
            largada.countDown();
            for (Future<?> f : futuros) {
                f.get();
            }
            fim = System.nanoTime();
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
            throw new IllegalStateException("simulação interrompida", e);
        } catch (ExecutionException e) {
            executor.shutdownNow();
            throw new IllegalStateException("falha numa thread cliente", e.getCause());
        } finally {
            executor.shutdown();
        }

        long totalOps = (long) numThreads * operacoesPorThread;
        double tempoMs = (fim - inicio) / NS_POR_MS;
        int esperado = inicial + adicionados.get() - removidos.get();
        return new ResultadoSimulacao(repo.getClass().getSimpleName(), numThreads, totalOps, tempoMs,
                totalOps / (tempoMs / 1000.0), inicial, adicionados.get(), removidos.get(),
                esperado, repo.tamanho());
    }

    /** Roda a mesma carga contra Locks e Atores Pekko para cada número de threads e imprime a comparação. */
    public static void compararLocksVsAtores(int registrosIniciais, int operacoesPorThread,
                                             int warmupRuns, int measuredRuns, int... threads) {
        Map<String, Supplier<Repositorio<Personagem>>> impls = new LinkedHashMap<>();
        impls.put("Locks (RW)", RepositorioConcorrenteLocks::new);
        impls.put("Atores Pekko", RepositorioAtoresPekko::new);

        System.out.printf(Locale.ROOT,
                "%nSimulação Etapa 3 - %,d iniciais, %,d ops/thread (50%% buscar, 25%% adicionar, 25%% remover)"
                        + " [warm-up=%d, medidas=%d]%n",
                registrosIniciais, operacoesPorThread, warmupRuns, measuredRuns);
        System.out.printf(Locale.ROOT, "%-7s | %-13s | %11s | %11s | %14s | %-15s | %s%n",
                "Threads", "Implementação", "Média (ms)", "Desvio (ms)", "Ops/s (média)", "Esperado/Real", "Consistente");
        System.out.println("-".repeat(100));

        for (int n : threads) {
            SimuladorConcorrente sim = new SimuladorConcorrente(registrosIniciais, n, operacoesPorThread);
            Map<String, Double> throughputs = new LinkedHashMap<>();
            for (Map.Entry<String, Supplier<Repositorio<Personagem>>> impl : impls.entrySet()) {
                for (int i = 0; i < warmupRuns; i++) {
                    executarUmaVez(sim, impl.getValue());
                }
                double[] tempos = new double[measuredRuns];
                double[] ops = new double[measuredRuns];
                boolean todosConsistentes = true;
                ResultadoSimulacao ultimo = null;
                for (int i = 0; i < measuredRuns; i++) {
                    System.gc();
                    ultimo = executarUmaVez(sim, impl.getValue());
                    tempos[i] = ultimo.tempoMs();
                    ops[i] = ultimo.throughputOpsPorSegundo();
                    todosConsistentes &= ultimo.consistente();
                }
                Estatistica est = Estatistica.de(tempos);
                double opsMedia = Estatistica.de(ops).mediaMs();
                throughputs.put(impl.getKey(), opsMedia);
                System.out.printf(Locale.ROOT, "%-7d | %-13s | %11.2f | %11.2f | %,14.0f | %-15s | %s%n",
                        n, impl.getKey(), est.mediaMs(), est.desvioMs(), opsMedia,
                        ultimo.tamanhoEsperado() + "/" + ultimo.tamanhoReal(), todosConsistentes ? "SIM" : "NÃO");
            }
            System.out.printf(Locale.ROOT, "%-7s   Throughput Atores / Locks = %.2fx%n", "",
                    throughputs.get("Atores Pekko") / throughputs.get("Locks (RW)"));
        }
    }

    private static ResultadoSimulacao executarUmaVez(SimuladorConcorrente sim,
                                                     Supplier<Repositorio<Personagem>> fabrica) {
        Repositorio<Personagem> repo = fabrica.get();
        try {
            return sim.simular(repo);
        } finally {
            repo.encerrar();
        }
    }
}
