package br.uff.poo.rpg.repository;

import br.uff.poo.rpg.io.FormatadorRegistro;
import br.uff.poo.rpg.model.FabricaPersonagem;
import br.uff.poo.rpg.model.Personagem;
import br.uff.poo.rpg.repository.ComandoRepositorio.AdicionarCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.BuscarCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.ListarTodosCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.RemoverCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.ResultadoSalvar;
import br.uff.poo.rpg.repository.ComandoRepositorio.SalvarArquivoCmd;
import br.uff.poo.rpg.repository.ComandoRepositorio.TamanhoCmd;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;
import org.apache.pekko.actor.typed.ActorRef;
import org.apache.pekko.actor.typed.ActorSystem;
import org.apache.pekko.actor.typed.javadsl.AskPattern;
import org.apache.pekko.japi.function.Function;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Fachada {@link Repositorio} sobre um ator Pekko Typed. Cada chamada envia uma mensagem
 * ao {@link RepositorioActor} via {@link AskPattern} e bloqueia até a resposta.
 */
public class RepositorioAtoresPekko implements Repositorio<Personagem> {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);
    private static final Duration TIMEOUT_SALVAR = Duration.ofMinutes(5);
    private static final long TIMEOUT_ENCERRAR_S = 10;
    private static final Config CONFIG = ConfigFactory.parseString(String.join("\n",
            "pekko.loglevel = \"WARNING\"",
            "pekko.stdout-loglevel = \"WARNING\"",
            "pekko.log-dead-letters = off",
            "pekko.log-dead-letters-during-shutdown = off"))
            .withFallback(ConfigFactory.load());

    private final ActorSystem<ComandoRepositorio> sistema;
    private final AtomicBoolean encerrado = new AtomicBoolean(false);

    public RepositorioAtoresPekko() {
        this.sistema = ActorSystem.create(RepositorioActor.create(), "repositorio-personagens", CONFIG);
    }

    @Override
    public void adicionar(Personagem item) {
        ArquivoRepositorio.validar(item);
        // Cópia defensiva: o chamador não consegue alterar o estado guardado no ator depois do envio.
        Personagem copia = FabricaPersonagem.copiar(item);
        this.<Boolean>perguntar(replyTo -> new AdicionarCmd(copia, replyTo), TIMEOUT);
    }

    @Override
    public boolean remover(int id) {
        return perguntar(replyTo -> new RemoverCmd(id, replyTo), TIMEOUT);
    }

    @Override
    public Personagem buscar(int id) {
        Optional<Personagem> r = perguntar(replyTo -> new BuscarCmd(id, replyTo), TIMEOUT);
        // Cópia defensiva: o chamador recebe um objeto próprio, nunca o que pertence ao ator.
        return r.map(FabricaPersonagem::copiar).orElse(null);
    }

    @Override
    public List<Personagem> listarTodos() {
        List<Personagem> snapshot = perguntar(ListarTodosCmd::new, TIMEOUT);
        List<Personagem> copias = new ArrayList<>(snapshot.size());
        for (Personagem p : snapshot) {
            copias.add(FabricaPersonagem.copiar(p));
        }
        return copias;
    }

    @Override
    public int tamanho() {
        return perguntar(TamanhoCmd::new, TIMEOUT);
    }

    @Override
    public void salvarEmArquivo(Path caminho, FormatadorRegistro<Personagem> formatador) throws IOException {
        ArquivoRepositorio.validar(caminho, formatador);
        ResultadoSalvar r = perguntar(replyTo -> new SalvarArquivoCmd(caminho, formatador, replyTo), TIMEOUT_SALVAR);
        if (r.erro() != null) {
            throw new IOException("falha ao salvar no ator: " + r.erro());
        }
    }

    @Override
    public void encerrar() {
        if (!encerrado.compareAndSet(false, true)) {
            return;
        }
        sistema.terminate();
        try {
            sistema.getWhenTerminated().toCompletableFuture().get(TIMEOUT_ENCERRAR_S, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            System.err.println("Aviso: ActorSystem não terminou corretamente: " + e);
        }
    }

    private <R> R perguntar(Function<ActorRef<R>, ComandoRepositorio> fabrica, Duration timeout) {
        if (encerrado.get()) {
            throw new IllegalStateException("repositório de atores já foi encerrado");
        }
        try {
            return AskPattern.ask(sistema, fabrica, timeout, sistema.scheduler()).toCompletableFuture().get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("operação interrompida", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("falha na comunicação com o ator", e.getCause());
        }
    }
}
