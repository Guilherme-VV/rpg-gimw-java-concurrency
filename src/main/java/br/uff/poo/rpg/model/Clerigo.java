package br.uff.poo.rpg.model;

import java.time.LocalDate;

public class Clerigo extends Personagem {

    private final double poderCura;

    public Clerigo(int id, String nome, Raca raca, int nivel, double xp, LocalDate dataCriacao,
                   double poderCura) {
        super(id, nome, raca, nivel, xp, dataCriacao);
        if (poderCura < 0) {
            throw new IllegalArgumentException("poderCura deve ser >= 0");
        }
        this.poderCura = poderCura;
    }

    public double getPoderCura() {
        return poderCura;
    }

    @Override
    public String getTipo() {
        return "CLERIGO";
    }

    @Override
    public double getAtributoEspecifico() {
        return poderCura;
    }

    @Override
    public double calcularPoderCombate() {
        return (getRaca().getInteligencia() * 0.5 + poderCura) * getNivel()
                + getRaca().getVida() * 0.1
                + inventario.size() * 1.5;
    }
}
