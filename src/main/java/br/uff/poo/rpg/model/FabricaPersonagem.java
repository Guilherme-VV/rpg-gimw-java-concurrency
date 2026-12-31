package br.uff.poo.rpg.model;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Fábrica central de personagens: único ponto que conhece as subclasses concretas. */
public final class FabricaPersonagem {

    public static final List<String> TIPOS = List.of("GUERREIRO", "MAGO", "ARQUEIRO", "CLERIGO");

    private FabricaPersonagem() {
    }

    public static Personagem criar(String tipo, int id, String nome, Raca raca, int nivel, double xp,
                                   LocalDate dataCriacao, double atributoEspecifico) {
        if (tipo == null) {
            throw new IllegalArgumentException("tipo não pode ser nulo");
        }
        return switch (tipo.trim().toUpperCase(Locale.ROOT)) {
            case "GUERREIRO" -> new Guerreiro(id, nome, raca, nivel, xp, dataCriacao, atributoEspecifico);
            case "MAGO" -> new Mago(id, nome, raca, nivel, xp, dataCriacao, atributoEspecifico);
            case "ARQUEIRO" -> new Arqueiro(id, nome, raca, nivel, xp, dataCriacao, atributoEspecifico);
            case "CLERIGO" -> new Clerigo(id, nome, raca, nivel, xp, dataCriacao, atributoEspecifico);
            default -> throw new IllegalArgumentException("tipo desconhecido: " + tipo);
        };
    }

    /** Cópia profunda (inclui o inventário), usada como cópia defensiva entre threads/atores. */
    public static Personagem copiar(Personagem original) {
        if (original == null) {
            throw new IllegalArgumentException("personagem não pode ser nulo");
        }
        Personagem copia = criar(original.getTipo(), original.getId(), original.getNome(), original.getRaca(),
                original.getNivel(), original.getXp(), original.getDataCriacao(), original.getAtributoEspecifico());
        for (String item : original.getInventario()) {
            copia.adicionarItem(item);
        }
        return copia;
    }
}
