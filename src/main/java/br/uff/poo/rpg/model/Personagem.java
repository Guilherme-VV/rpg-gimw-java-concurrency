package br.uff.poo.rpg.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Personagem {

    private final int id;
    private final String nome;
    private final Raca raca;
    private final int nivel;
    private final double xp;
    private final LocalDate dataCriacao;
    protected List<String> inventario;

    protected Personagem(int id, String nome, Raca raca, int nivel, double xp, LocalDate dataCriacao) {
        if (id <= 0) {
            throw new IllegalArgumentException("id deve ser > 0");
        }
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("nome não pode ser nulo ou vazio");
        }
        if (raca == null) {
            throw new IllegalArgumentException("raca não pode ser nula");
        }
        if (nivel < 1) {
            throw new IllegalArgumentException("nivel deve ser >= 1");
        }
        if (xp < 0) {
            throw new IllegalArgumentException("xp deve ser >= 0");
        }
        if (dataCriacao == null) {
            throw new IllegalArgumentException("dataCriacao não pode ser nula");
        }
        this.id = id;
        this.nome = nome;
        this.raca = raca;
        this.nivel = nivel;
        this.xp = xp;
        this.dataCriacao = dataCriacao;
        this.inventario = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Raca getRaca() {
        return raca;
    }

    public int getNivel() {
        return nivel;
    }

    public double getXp() {
        return xp;
    }

    public LocalDate getDataCriacao() {
        return dataCriacao;
    }

    public List<String> getInventario() {
        return Collections.unmodifiableList(inventario);
    }

    public void adicionarItem(String item) {
        if (item == null || item.isBlank()) {
            throw new IllegalArgumentException("item não pode ser nulo ou vazio");
        }
        inventario.add(item);
    }

    /** Nome do tipo do personagem (ex.: "GUERREIRO"), usado na serialização. */
    public abstract String getTipo();

    /** Valor do atributo específico da subclasse (bônus ou poder de cura), usado na serialização. */
    public abstract double getAtributoEspecifico();

    public abstract double calcularPoderCombate();
}
