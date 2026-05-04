package dev.bagel.bagelrtp.backend;

@FunctionalInterface
public interface CancellableTask {
    void cancel();
}
