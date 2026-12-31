package br.uff.poo.rpg.repository;

import br.uff.poo.rpg.model.Personagem;
import br.uff.poo.rpg.repository.ComandoRepositorio.AdicionarCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.BuscarCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.ListarTodosCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.RemoverCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.ResultadoSalvar;
import br.uff.poo.rpg.repository.ComandoRepositorio.SalvarArquivoCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.TamanhoCmd;

import org.apache.pekko.actor.typed.Behavior;
import org.apache.pekko.actor.typed.DispatcherSelector;
import org.apache.pekko.actor.typed.javadsl.AbstractBehavior;
import org.apache.pekko.actor.typed.javadsl.ActorContext;
import org.apache.pekko.actor.typed.javadsl.Behaviors;
import org.apache.pekko.actor.typed.javadsl.Receive;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Ator dono exclusivo do mapa de personagens. Processa uma mensagem de cada vez,
 * por isso o mapa nunca é acedido concorrentemente e não há locks.
 */
public class RepositorioActor extends AbstractBehavior<ComandoRepositorio> {

    private final Map<Integer, Personagem> dados = new HashMap<>();

    public static Behavior<ComandoRepositorio> create() {
        return Behaviors.setup(RepositorioActor::new);
    }

    private RepositorioActor(ActorContext<ComandoRepositorio> contexto) {
        super(contexto);
    }

    @Override
    public Receive<ComandoRepositorio> createReceive() {
        return newReceiveBuilder()
                .onMessage(AdicionarCmd.class, this::onAdicionar)
                .onMessage(RemoverCmd.class, this::onRemover)
                .onMessage(BuscarCmd.class, this::onBuscar)
                .onMessage(ListarTodosCmd.class, this::onListarTodos)
                .onMessage(TamanhoCmd.class, this::onTamanho)
                .onMessage(SalvarArquivoCmd.class, this::onSalvar)
                .build();
    }

    private Behavior<ComandoRepositorio> onAdicionar(AdicionarCmd cmd) {
        boolean novo = dados.put(cmd.item().getId(), cmd.item()) == null;
        cmd.replyTo().tell(novo);
        return this;
    }

    private Behavior<ComandoRepositorio> onRemover(RemoverCmd cmd) {
        cmd.replyTo().tell(dados.remove(cmd.id()) != null);
        return this;
    }

    private Behavior<ComandoRepositorio> onBuscar(BuscarCmd cmd) {
        cmd.replyTo().tell(Optional.ofNullable(dados.get(cmd.id())));
        return this;
    }

    private Behavior<ComandoRepositorio> onListarTodos(ListarTodosCmd cmd) {
        cmd.replyTo().tell(List.copyOf(dados.values()));
        return this;
    }

    private Behavior<ComandoRepositorio> onTamanho(TamanhoCmd cmd) {
        cmd.replyTo().tell(dados.size());
        return this;
    }

    /**
     * Tira um snapshot imutável do estado (dentro do ator) e delega a gravação, que é I/O bloqueante,
     * ao dispatcher de bloqueio do Pekko. Assim a mailbox continua a ser processada durante a escrita.
     */
    private Behavior<ComandoRepositorio> onSalvar(SalvarArquivoCmd cmd) {
        List<Personagem> snapshot = List.copyOf(dados.values());
        Executor executorIo = getContext().getSystem().dispatchers().lookup(DispatcherSelector.blocking());
        CompletableFuture.runAsync(() -> {
            try {
                ArquivoRepositorio.gravar(snapshot, cmd.caminho(), cmd.formatador());
                cmd.replyTo().tell(new ResultadoSalvar(snapshot.size(), null));
            } catch (IOException | RuntimeException e) {
                cmd.replyTo().tell(new ResultadoSalvar(0, e.toString()));
            }
        }, executorIo);
        return this;
    }
}
