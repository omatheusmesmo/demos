package dev.omatheusmesmo.demos.fourskies.web;

import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Path("/worker/crashes")
public class CrashResource {

    private final Crashes crashes;
    private final boolean allowed;

    CrashResource(Crashes crashes, @ConfigProperty(name = "four-skies.crashes-allowed", defaultValue = "false") boolean allowed) {
        this.crashes = crashes;
        this.allowed = allowed;
    }

    @PUT
    @Path("/{number}")
    public void plan(int number) {
        if (!allowed) {
            throw new NotFoundException();
        }
        crashes.plan(number);
    }
}
