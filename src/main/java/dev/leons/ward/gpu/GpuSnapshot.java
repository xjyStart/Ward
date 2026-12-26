package dev.leons.ward.gpu;

/**
 * GpuSnapshot is an immutable snapshot of aggregated GPU metrics
 *
 * @param name graphics card name
 * @param cardCount number of detected graphics cards
 * @param driverVersion graphics driver version
 * @param utilizationPercent aggregated graphics card utilization in percent
 * @param vramTotalBytes total video memory in bytes
 * @param vramUsedBytes used video memory in bytes
 * @param temperatureCelsius aggregated graphics card temperature in celsius, negative if unavailable
 */
public record GpuSnapshot(
        String name,
        int cardCount,
        String driverVersion,
        int utilizationPercent,
        long vramTotalBytes,
        long vramUsedBytes,
        int temperatureCelsius)
{
}
