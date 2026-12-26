package dev.leons.ward.gpu;

import java.util.Optional;

/**
 * GpuMetricsProvider provides GPU metrics
 * Implementations must never throw: when GPU monitoring is unavailable or fails,
 * empty results are returned instead
 */
public interface GpuMetricsProvider extends AutoCloseable
{
    /**
     * Checks whether GPU metrics can be sampled
     *
     * @return true if GPU monitoring is active
     */
    boolean isAvailable();

    /**
     * Samples current GPU metrics
     *
     * @return GPU snapshot or empty if GPU monitoring is unavailable or sampling failed
     */
    Optional<GpuSnapshot> sample();

    @Override
    default void close()
    {
    }
}
