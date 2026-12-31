package br.uff.poo.rpg.io;

public interface FormatadorRegistro<T> {

    String formatar(T objeto);

    T parsear(String linha);
}
