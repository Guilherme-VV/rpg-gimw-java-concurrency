package br.uff.poo.rpg.io;

/** Formato Pipe: colunas separadas por '|' e itens do inventário por ';'. */
public class FormatadorPipe extends FormatadorDelimitado {

    public FormatadorPipe() {
        super("|");
    }
}
