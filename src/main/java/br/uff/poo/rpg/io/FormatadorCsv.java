package br.uff.poo.rpg.io;

/** Formato CSV: colunas separadas por ',' e itens do inventário por ';'. */
public class FormatadorCsv extends FormatadorDelimitado {

    public FormatadorCsv() {
        super(",");
    }
}
