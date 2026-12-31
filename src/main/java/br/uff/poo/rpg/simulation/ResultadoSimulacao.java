package br.uff.poo.rpg.simulation;

/** Resultado imutável de uma execução do {@link SimuladorConcorrente}. */
public record ResultadoSimulacao(
        String implementacao,
        int numThreads,
        long totalOperacoes,
        double tempoMs,
        double throughputOpsPorSegundo,
        int tamanhoInicial,
        int adicionadosReais,
        int removidosReais,
        int tamanhoEsperado,
        int tamanhoReal) {

    public boolean consistente() {
        return tamanhoEsperado == tamanhoReal;
    }
}
