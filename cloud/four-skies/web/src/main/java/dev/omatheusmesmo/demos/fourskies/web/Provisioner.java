package dev.omatheusmesmo.demos.fourskies.web;

/**
 * Creates what the application needs in an emulator. It accepts what already exists. On a real cloud this is the job of
 * Terraform or its like, so it only runs with {@code four-skies.provision=true}.
 */
public interface Provisioner {

    void provision();
}
