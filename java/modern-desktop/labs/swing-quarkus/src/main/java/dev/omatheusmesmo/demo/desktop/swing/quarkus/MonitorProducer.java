package dev.omatheusmesmo.demo.desktop.swing.quarkus;

import dev.omatheusmesmo.demo.desktop.Monitor;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;

class MonitorProducer {

    @Produces
    @Singleton
    Monitor monitor() {
        return Monitor.started();
    }
}
