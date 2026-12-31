package br.uff.poo.rpg.model;

import java.time.LocalDate;

public class Arqueiro extends Personagem {

    private final double bonusAgilidade;

    public Arqueiro(int id, String nome, Raca raca, int nivel, double xp, LocalDate dataCriacao,
                    double bonusAgilidade) {
        super(id, nome, raca, nivel, xp, dataCriacao);
        if (bonusAgilidade < 0) {
            throw new IllegalArgumentException("bonusAgilidade deve ser >= 0");
        }
        this.bonusAgilidade = bonusAgilidade;
    }

    public double getBonusAgilidade() {
        return bonusAgilidade;
    }

    @Override
    public String getTipo() {
        return "ARQUEIRO";
    }

    @Override
    public double getAtributoEspecifico() {
        return bonusAgilidade;
    }

    @Override
    public double calcularPoderCombate() {
        return (getRaca().getAgilidade() + bonusAgilidade) * getNivel() * 1.2
                + getRaca().getForca() * 0.5
                + inventario.size() * 2.5;
    }
}
