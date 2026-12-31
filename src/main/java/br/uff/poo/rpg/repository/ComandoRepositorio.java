package br.uff.poo.rpg.repository;

import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.model.Personagem;

import org.apache.pekko.actor.typed.ActorRef;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Protocolo imutável de mensagens aceites pelo {@link RepositorioActor}. */
public sealed interface ComandoRepositorio {

    /** Resposta: true se o ID era novo, false se substituiu um existente. */
    record AdicionarCmd(Personagem item, ActorRef<Boolean> replyTo) implements ComandoRepositorio {
    }

    record RemoverCmd(int id, ActorRef<Boolean> replyTo) implements ComandoRepositorio {
    }

    /** Optional porque o Pekko não permite enviar null como mensagem. */
    record BuscarCmd(int id, ActorRef<Optional<Personagem>> replyTo) implements ComandoRepositorio {
    }

    record ListarTodosCmd(ActorRef<List<Personagem>> replyTo) implements ComandoRepositorio {
    }

    record TamanhoCmd(ActorRef<Integer> replyTo) implements ComandoRepositorio {
    }

    record SalvarArquivoCmd(Path caminho, FormatadorRegistro<Personagem> formatador,
                            ActorRef<ResultadoSalvar> replyTo) implements ComandoRepositorio {
    }

    /** Resposta ao salvar: {@code erro} é null em caso de sucesso. */
    record ResultadoSalvar(int registros, String erro) {
    }
}
