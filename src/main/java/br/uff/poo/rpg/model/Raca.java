package br.uff.poo.rpg.model;

public enum Raca {
    HUMANO(12, 12, 110, 12),
    ELFO(16, 8, 90, 17),
    ANAO(8, 16, 140, 7),
    ORC(6, 18, 150, 9);

    private final int inteligencia;
    private final int forca;
    private final int vida;
    private final int agilidade;

    Raca(int inteligencia, int forca, int vida, int agilidade) {
        this.inteligencia = inteligencia;
        this.forca = forca;
        this.vida = vida;
        this.agilidade = agilidade;
    }

    public int getInteligencia() {
        return inteligencia;
    }

    public int getForca() {
        return forca;
    }

    public int getVida() {
        return vida;
    }

    public int getAgilidade() {
        return agilidade;
    }
}
