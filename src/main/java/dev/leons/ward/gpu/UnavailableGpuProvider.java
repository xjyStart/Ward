package dev.leons.ward.gpu;

import java.util.Optional;

/**
 * UnavailableGpuProvider is a no-op provider used when GPU monitoring is not supported
 */
public class UnavailableGpuProvider implements GpuMetricsProvider
{
    /**
     * @return always false
     */
    @Override
    public boolean isAvailable()
    {
        return false;
    }

    /**
     * @return always empty
     */
    @Override
    public Optional<GpuSnapshot> sample()
    {
        return Optional.empty();
    }
}
