package dev.omatheusmesmo.demos.fourskies.web;

import java.util.List;

import io.quarkus.arc.All;
import io.quarkus.runtime.StartupEvent;
import jakarta.annotation.Priority;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Singleton;
import jakarta.interceptor.Interceptor;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@Singleton
public class ProvisionOnStartup {

    void start(@Observes @Priority(Interceptor.Priority.LIBRARY_BEFORE) StartupEvent event, @All List<Provisioner> provisioners,
            @ConfigProperty(name = "four-skies.provision", defaultValue = "false") boolean enabled) {
        if (enabled) {
            provisioners.forEach(Provisioner::provision);
        }
    }
}
