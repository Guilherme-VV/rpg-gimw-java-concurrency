package br.uff.poo.rpg.io;

public enum TamanhoArquivo {
    PEQUENO("pequeno.txt", 5_000),
    MEDIO("medio.txt", 100_000),
    GRANDE("grande.txt", 1_000_000),
    GIGANTE("gigante.txt", 3_000_000);

    private final String nomeArquivo;
    private final int quantidadeRegistros;

    TamanhoArquivo(String nomeArquivo, int quantidadeRegistros) {
        this.nomeArquivo = nomeArquivo;
        this.quantidadeRegistros = quantidadeRegistros;
    }

    public String getNomeArquivo() {
        return nomeArquivo;
    }

    public int getQuantidadeRegistros() {
        return quantidadeRegistros;
    }
}
