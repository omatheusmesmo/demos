package dev.omatheusmesmo.demos.fourskies.stage;

import java.net.URI;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutorService;
import java.util.function.Consumer;

import dev.omatheusmesmo.demos.fourskies.stage.Step.Outcome;
import io.quarkus.virtual.threads.VirtualThreads;
import io.smallrye.mutiny.Multi;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.jboss.resteasy.reactive.RestStreamElementType;

@Path("/skies")
public class FlightResource {

    public enum Flight {
        deliver,
        crash,
        hijack,
        peek
    }

    private final Skies skies;
    private final Traveller traveller;
    private final ExecutorService executor;

    FlightResource(Skies skies, Traveller traveller, @VirtualThreads ExecutorService executor) {
        this.skies = skies;
        this.traveller = traveller;
        this.executor = executor;
    }

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Set<String> skies() {
        return new TreeSet<>(skies.skies().keySet());
    }

    @GET
    @Path("/{sky}/{flight}")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON)
    public Multi<Step> fly(String sky, Flight flight) {
        URI application = skies.skies().get(sky);
        if (application == null) {
            throw new NotFoundException();
        }
        return Multi.createFrom().<Step> emitter(emitter -> {
            fly(application, flight, emitter::emit);
            emitter.complete();
        }).runSubscriptionOn(executor);
    }

    private void fly(URI application, Flight flight, Consumer<Step> steps) {
        try {
            switch (flight) {
                case deliver -> traveller.deliver(application, steps);
                case crash -> traveller.crash(application, steps);
                case hijack -> traveller.hijack(application, steps);
                case peek -> traveller.peek(application, steps);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            steps.accept(new Step("the flight stopped", Outcome.FAILED, String.valueOf(e.getMessage()), 0));
        }
    }
}
