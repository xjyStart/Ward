package dev.leons.ward.configurations;

import dev.leons.ward.gpu.GpuMetricsProvider;
import dev.leons.ward.gpu.NvmlGpuProvider;
import dev.leons.ward.gpu.UnavailableGpuProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import oshi.SystemInfoFFM;

/**
 * BeanConfiguration provides bean configuration for classes, which are not components
 *
 * @author Rudolf Barbu
 * @version 1.0.2
 */
@Slf4j
@Configuration
public class BeanConfiguration
{
    /**
     * @return SystemInfo object
     */
    @Bean
    public SystemInfoFFM systemInfo()
    {
        return new SystemInfoFFM();
    }

    /**
     * Creates GPU metrics provider if NVIDIA NVML is usable, otherwise a no-op provider
     *
     * @return GpuMetricsProvider object
     */
    @Bean(destroyMethod = "close")
    public GpuMetricsProvider gpuMetricsProvider()
    {
        return NvmlGpuProvider.tryCreate().orElseGet(() ->
        {
            log.warn("GPU monitoring disabled: NVIDIA NVML is not available on this platform");

            return new UnavailableGpuProvider();
        });
    }
}
