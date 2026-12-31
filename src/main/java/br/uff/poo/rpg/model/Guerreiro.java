package br.uff.poo.rpg.model;

import java.time.LocalDate;

public class Guerreiro extends Personagem {

    private final double bonusForca;

    public Guerreiro(int id, String nome, Raca raca, int nivel, double xp, LocalDate dataCriacao,
                     double bonusForca) {
        super(id, nome, raca, nivel, xp, dataCriacao);
        if (bonusForca < 0) {
            throw new IllegalArgumentException("bonusForca deve ser >= 0");
        }
        this.bonusForca = bonusForca;
    }

    public double getBonusForca() {
        return bonusForca;
    }

    @Override
    public String getTipo() {
        return "GUERREIRO";
    }

    @Override
    public double getAtributoEspecifico() {
        return bonusForca;
    }

    @Override
    public double calcularPoderCombate() {
        return (getRaca().getForca() + bonusForca) * getNivel()
                + getRaca().getVida() * 0.1
                + inventario.size() * 2.0;
    }
}
