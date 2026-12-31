package br.uff.poo.rpg.model;

import java.time.LocalDate;

public class Mago extends Personagem {

    private final double bonusInteligencia;

    public Mago(int id, String nome, Raca raca, int nivel, double xp, LocalDate dataCriacao,
                double bonusInteligencia) {
        super(id, nome, raca, nivel, xp, dataCriacao);
        if (bonusInteligencia < 0) {
            throw new IllegalArgumentException("bonusInteligencia deve ser >= 0");
        }
        this.bonusInteligencia = bonusInteligencia;
    }

    public double getBonusInteligencia() {
        return bonusInteligencia;
    }

    @Override
    public String getTipo() {
        return "MAGO";
    }

    @Override
    public double getAtributoEspecifico() {
        return bonusInteligencia;
    }

    @Override
    public double calcularPoderCombate() {
        return (getRaca().getInteligencia() + bonusInteligencia) * getNivel() * 1.5
                + getRaca().getVida() * 0.05
                + inventario.size() * 3.0;
    }
}
