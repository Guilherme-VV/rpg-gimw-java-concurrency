package br.uff.poo.rpg.io;

import br.uff.poo.rpg.model.FabricaPersonagem;
import br.uff.poo.rpg.model.Personagem;
import br.uff.poo.rpg.model.Raca;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/**
 * Lógica comum de serialização/desserialização de {@link Personagem} em linhas delimitadas.
 * Ordem: TIPO,ID,NOME,RACA,NIVEL,XP,DATA_CRIACAO,ATRIBUTO_ESPECIFICO,INVENTARIO
 */
abstract class FormatadorDelimitado implements FormatadorRegistro<Personagem> {

    private static final String SEPARADOR_ITENS = ";";
    private static final String INVENTARIO_VAZIO = "VAZIO";
    private static final int NUM_COLUNAS = 9;

    private final String separador;
    private final Pattern padraoSeparador;

    FormatadorDelimitado(String separador) {
        this.separador = separador;
        this.padraoSeparador = Pattern.compile(Pattern.quote(separador));
    }

    @Override
    public String formatar(Personagem p) {
        if (p == null) {
            throw new IllegalArgumentException("personagem não pode ser nulo");
        }
        validarCampo(p.getNome(), "nome");
        String inventario;
        if (p.getInventario().isEmpty()) {
            inventario = INVENTARIO_VAZIO;
        } else {
            for (String item : p.getInventario()) {
                validarCampo(item, "item de inventário");
            }
            inventario = String.join(SEPARADOR_ITENS, p.getInventario());
        }
        return String.join(separador,
                p.getTipo(),
                Integer.toString(p.getId()),
                p.getNome(),
                p.getRaca().name(),
                Integer.toString(p.getNivel()),
                Double.toString(p.getXp()),
                p.getDataCriacao().toString(),
                Double.toString(p.getAtributoEspecifico()),
                inventario);
    }

    @Override
    public Personagem parsear(String linha) {
        if (linha == null || linha.isBlank()) {
            throw new IllegalArgumentException("linha nula ou vazia");
        }
        String[] c = padraoSeparador.split(linha, -1);
        if (c.length != NUM_COLUNAS) {
            throw new IllegalArgumentException(
                    "esperadas " + NUM_COLUNAS + " colunas, encontradas " + c.length + ": " + linha);
        }
        try {
            int id = Integer.parseInt(c[1].trim());
            String nome = c[2];
            Raca raca = Raca.valueOf(c[3].trim());
            int nivel = Integer.parseInt(c[4].trim());
            double xp = Double.parseDouble(c[5].trim());
            LocalDate data = LocalDate.parse(c[6].trim());
            double atributo = Double.parseDouble(c[7].trim());

            Personagem p = FabricaPersonagem.criar(c[0], id, nome, raca, nivel, xp, data, atributo);

            String inv = c[8].trim();
            if (!inv.equals(INVENTARIO_VAZIO) && !inv.isEmpty()) {
                for (String item : inv.split(Pattern.quote(SEPARADOR_ITENS))) {
                    p.adicionarItem(item);
                }
            }
            return p;
        } catch (NumberFormatException | DateTimeParseException e) {
            throw new IllegalArgumentException("linha inválida: " + linha, e);
        }
    }

    private void validarCampo(String valor, String campo) {
        if (valor.contains(separador) || valor.contains(SEPARADOR_ITENS)) {
            throw new IllegalArgumentException(
                    campo + " contém separador reservado ('" + separador + "' ou ';'): " + valor);
        }
    }
}
