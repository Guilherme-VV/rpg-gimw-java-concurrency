package br.uff.poo.rpg.benchmark;

import br.uff.poo.rpg.io.FormatadorCsv;
import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.io.GeradorDadosRPG;
import br.uff.poo.rpg.io.LeitorDadosRPG;
import br.uff.poo.rpg.io.TamanhoArquivo;
import br.uff.poo.rpg.model.Personagem;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/** Benchmark das Etapas 1 (geração) e 2 (leitura/parsing): sequencial vs. concorrente. */
public class ExecutorBenchmark {

    private static final int[] THREADS = {1, 2, 4, 8};
    private static final double NS_POR_MS = 1_000_000.0;

    @FunctionalInterface
    public interface Tarefa {
        void executar() throws IOException;
    }

    /** Média e desvio padrão amostral, em milissegundos. */
    public record Estatistica(double mediaMs, double desvioMs) {

        public static Estatistica de(double[] valores) {
            if (valores.length == 0) {
                throw new IllegalArgumentException("sem valores");
            }
            double soma = 0;
            for (double v : valores) {
                soma += v;
            }
            double media = soma / valores.length;
            double variancia = 0;
            for (double v : valores) {
                variancia += (v - media) * (v - media);
            }
            double desvio = valores.length > 1 ? Math.sqrt(variancia / (valores.length - 1)) : 0.0;
            return new Estatistica(media, desvio);
        }
    }

    private final int warmupRuns;
    private final int measuredRuns;
    private final FormatadorRegistro<Personagem> formatador;
    private final GeradorDadosRPG gerador;
    private final LeitorDadosRPG leitor;
    private long sumidouro;

    public ExecutorBenchmark() {
        this(2, 5);
    }

    public ExecutorBenchmark(int warmupRuns, int measuredRuns) {
        if (warmupRuns < 0) {
            throw new IllegalArgumentException("warmupRuns deve ser >= 0");
        }
        if (measuredRuns < 1) {
            throw new IllegalArgumentException("measuredRuns deve ser >= 1");
        }
        this.warmupRuns = warmupRuns;
        this.measuredRuns = measuredRuns;
        this.formatador = new FormatadorCsv();
        this.gerador = new GeradorDadosRPG(formatador);
        this.leitor = new LeitorDadosRPG(formatador);
    }

    public void executarBenchmarkEtapas1e2(Path diretorioSaida) throws IOException {
        executarBenchmarkEtapas1e2(diretorioSaida, TamanhoArquivo.values());
    }

    public void executarBenchmarkEtapas1e2(Path diretorioSaida, TamanhoArquivo... tamanhos) throws IOException {
        for (TamanhoArquivo tamanho : tamanhos) {
            Path arquivo = diretorioSaida.resolve(tamanho.getNomeArquivo());
            int n = tamanho.getQuantidadeRegistros();

            Estatistica seq = medir(() -> gerador.gerarSequencial(arquivo, n));
            imprimirCabecalho("Etapa 1 - Geração", tamanho);
            imprimirLinha("Sequencial", seq, seq);
            for (int t : THREADS) {
                imprimirLinha("Concorrente " + t + "T", medir(() -> gerador.gerarConcorrente(arquivo, n, t)), seq);
            }

            // Garante que o arquivo existe e está íntegro para a etapa de leitura.
            gerador.gerarSequencial(arquivo, n);

            Estatistica seqLeitura = medir(() -> sumidouro += leitor.lerSequencial(arquivo).size());
            imprimirCabecalho("Etapa 2 - Leitura/Parsing", tamanho);
            imprimirLinha("Sequencial", seqLeitura, seqLeitura);
            for (int t : THREADS) {
                Estatistica conc = medir(() -> sumidouro += leitor.lerConcorrente(arquivo, t).size());
                imprimirLinha("Concorrente " + t + "T", conc, seqLeitura);
            }
        }
        System.out.println();
        System.out.println("(controle: " + sumidouro + " registros lidos no total)");
    }

    /** Executa aquecimento (descartado) e execuções medidas, retornando média e desvio padrão. */
    public Estatistica medir(Tarefa tarefa) throws IOException {
        for (int i = 0; i < warmupRuns; i++) {
            tarefa.executar();
        }
        double[] tempos = new double[measuredRuns];
        for (int i = 0; i < measuredRuns; i++) {
            System.gc();
            long inicio = System.nanoTime();
            tarefa.executar();
            tempos[i] = (System.nanoTime() - inicio) / NS_POR_MS;
        }
        return Estatistica.de(tempos);
    }

    public static double speedup(double tempoSequencial, double tempoConcorrente) {
        return tempoSequencial / tempoConcorrente;
    }

    private void imprimirCabecalho(String titulo, TamanhoArquivo tamanho) {
        System.out.println();
        System.out.printf(Locale.ROOT, "%s - %s (%,d registros) [warm-up=%d, medidas=%d]%n",
                titulo, tamanho.name(), tamanho.getQuantidadeRegistros(), warmupRuns, measuredRuns);
        System.out.printf(Locale.ROOT, "%-18s | %12s | %12s | %8s%n", "Modo", "Média (ms)", "Desvio (ms)", "Speedup");
        System.out.println("-".repeat(18) + "-+-" + "-".repeat(12) + "-+-" + "-".repeat(12) + "-+-" + "-".repeat(8));
    }

    private void imprimirLinha(String modo, Estatistica e, Estatistica referencia) {
        System.out.printf(Locale.ROOT, "%-18s | %12.2f | %12.2f | %7.2fx%n",
                modo, e.mediaMs(), e.desvioMs(), speedup(referencia.mediaMs(), e.mediaMs()));
    }
}
