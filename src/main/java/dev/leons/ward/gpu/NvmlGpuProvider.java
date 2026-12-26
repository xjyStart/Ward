package dev.leons.ward.gpu;

import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * NvmlGpuProvider collects GPU metrics from NVIDIA Management Library (NVML)
 * Monitoring automatically stops when NVML is not available or keeps failing
 */
@Slf4j
public class NvmlGpuProvider implements GpuMetricsProvider
{
    /**
     * Library names to probe, ordered from the most to the least common location
     */
    private static final String[] NVML_LIBRARY_CANDIDATES = {
        "nvidia-ml",
        "libnvidia-ml.so.1",
        "/usr/lib/x86_64-linux-gnu/libnvidia-ml.so.1",
        "/usr/lib/aarch64-linux-gnu/libnvidia-ml.so.1",
        "/usr/lib64/libnvidia-ml.so.1",
        "/usr/lib/libnvidia-ml.so.1",
        "/usr/local/nvidia/lib64/libnvidia-ml.so.1"
    };

    private static final int NVML_SUCCESS = 0;

    private static final int MAX_NAME_LENGTH = 96;

    private static final int MAX_VERSION_LENGTH = 80;

    private static final int GPU_TEMPERATURE_SENSOR = 0;

    private static final int MAX_CONSECUTIVE_FAILURES = 3;

    private final NvmlLibrary nvml;

    private final List<Pointer> deviceHandles;

    private final String name;

    private final String driverVersion;

    private int consecutiveFailures;

    private boolean disabled;

    private boolean closed;

    NvmlGpuProvider(NvmlLibrary nvml, List<Pointer> deviceHandles, String name, String driverVersion)
    {
        this.nvml = nvml;
        this.deviceHandles = List.copyOf(deviceHandles);
        this.name = name;
        this.driverVersion = driverVersion;
    }

    /**
     * Probes NVML and creates a provider if at least one GPU is usable
     * Never throws: any native or platform error disables GPU monitoring
     *
     * @return provider or empty if NVML is unavailable
     */
    public static Optional<GpuMetricsProvider> tryCreate()
    {
        for (String libraryName : NVML_LIBRARY_CANDIDATES)
        {
            try
            {
                NvmlLibrary nvml = Native.load(libraryName, NvmlLibrary.class);

                if (nvml.nvmlInit_v2() != NVML_SUCCESS)
                {
                    continue;
                }

                boolean created = false;

                try
                {
                    Optional<GpuMetricsProvider> provider = createProvider(nvml);

                    if (provider.isPresent())
                    {
                        created = true;
                        return provider;
                    }
                }
                finally
                {
                    if (!created)
                    {
                        safeShutdown(nvml);
                    }
                }
            }
            catch (Throwable throwable)
            {
                log.debug("NVIDIA NVML library {} is not usable: {}", libraryName, throwable.toString());
            }
        }

        return Optional.empty();
    }

    private static Optional<GpuMetricsProvider> createProvider(NvmlLibrary nvml)
    {
        IntByReference countReference = new IntByReference();

        if (nvml.nvmlDeviceGetCount_v2(countReference) != NVML_SUCCESS || countReference.getValue() <= 0)
        {
            return Optional.empty();
        }

        List<Pointer> handles = new ArrayList<>();

        for (int index = 0; index < countReference.getValue(); index++)
        {
            PointerByReference handleReference = new PointerByReference();

            if (nvml.nvmlDeviceGetHandleByIndex_v2(index, handleReference) == NVML_SUCCESS
                    && handleReference.getValue() != null)
            {
                handles.add(handleReference.getValue());
            }
        }

        if (handles.isEmpty())
        {
            return Optional.empty();
        }

        String name = readName(nvml, handles.get(0));
        String driverVersion = readDriverVersion(nvml);

        return Optional.of(new NvmlGpuProvider(nvml, handles, name, driverVersion));
    }

    private static String readName(NvmlLibrary nvml, Pointer handle)
    {
        byte[] buffer = new byte[MAX_NAME_LENGTH];

        if (nvml.nvmlDeviceGetName(handle, buffer, buffer.length) != NVML_SUCCESS)
        {
            return "NVIDIA GPU";
        }

        String name = toString(buffer);

        return name.isEmpty() ? "NVIDIA GPU" : name;
    }

    private static String readDriverVersion(NvmlLibrary nvml)
    {
        byte[] buffer = new byte[MAX_VERSION_LENGTH];

        if (nvml.nvmlSystemGetDriverVersion(buffer, buffer.length) != NVML_SUCCESS)
        {
            return "Unknown";
        }

        String version = toString(buffer);

        return version.isEmpty() ? "Unknown" : version;
    }

    private static String toString(byte[] buffer)
    {
        int length = 0;

        while (length < buffer.length && buffer[length] != 0)
        {
            length++;
        }

        return new String(buffer, 0, length, StandardCharsets.UTF_8).trim();
    }

    private static void safeShutdown(NvmlLibrary nvml)
    {
        try
        {
            nvml.nvmlShutdown();
        }
        catch (Throwable throwable)
        {
            log.debug("NVML shutdown failed: {}", throwable.toString());
        }
    }

    /**
     * @return true while GPU monitoring is active
     */
    @Override
    public boolean isAvailable()
    {
        return !disabled;
    }

    /**
     * Samples all detected GPUs, aggregating utilization by average, video memory by sum and temperature by maximum
     * Never throws: consecutive failures disable GPU monitoring
     *
     * @return aggregated snapshot or empty if sampling failed
     */
    @Override
    public synchronized Optional<GpuSnapshot> sample()
    {
        if (disabled)
        {
            return Optional.empty();
        }

        try
        {
            int utilizationSum = 0;
            long vramTotal = 0;
            long vramUsed = 0;
            int maxTemperature = -1;
            int successfulCards = 0;

            for (Pointer handle : deviceHandles)
            {
                Optional<DeviceSample> deviceSample = sampleDevice(handle);

                if (deviceSample.isEmpty())
                {
                    continue;
                }

                DeviceSample sample = deviceSample.get();
                utilizationSum += sample.utilization();
                vramTotal += sample.vramTotal();
                vramUsed += sample.vramUsed();
                maxTemperature = Math.max(maxTemperature, sample.temperature());
                successfulCards++;
            }

            if (successfulCards == 0)
            {
                registerFailure();
                return Optional.empty();
            }

            consecutiveFailures = 0;

            return Optional.of(new GpuSnapshot(
                    name,
                    deviceHandles.size(),
                    driverVersion,
                    utilizationSum / successfulCards,
                    vramTotal,
                    vramUsed,
                    maxTemperature));
        }
        catch (Throwable throwable)
        {
            log.debug("NVML sampling failed: {}", throwable.toString());
            registerFailure();
            return Optional.empty();
        }
    }

    private Optional<DeviceSample> sampleDevice(Pointer handle)
    {
        NvmlLibrary.NvmlUtilization utilization = new NvmlLibrary.NvmlUtilization();

        if (nvml.nvmlDeviceGetUtilizationRates(handle, utilization) != NVML_SUCCESS)
        {
            return Optional.empty();
        }

        NvmlLibrary.NvmlMemory memory = new NvmlLibrary.NvmlMemory();

        if (nvml.nvmlDeviceGetMemoryInfo(handle, memory) != NVML_SUCCESS)
        {
            return Optional.empty();
        }

        IntByReference temperature = new IntByReference();
        int temperatureValue = nvml.nvmlDeviceGetTemperature(handle, GPU_TEMPERATURE_SENSOR, temperature) == NVML_SUCCESS
                ? temperature.getValue()
                : -1;

        return Optional.of(new DeviceSample(utilization.gpu, memory.total, memory.used, temperatureValue));
    }

    private void registerFailure()
    {
        consecutiveFailures++;

        if (consecutiveFailures >= MAX_CONSECUTIVE_FAILURES)
        {
            disabled = true;
            log.warn("GPU monitoring disabled after {} consecutive NVML sampling failures", consecutiveFailures);
        }
    }

    @Override
    public synchronized void close()
    {
        if (closed)
        {
            return;
        }

        closed = true;
        disabled = true;
        safeShutdown(nvml);
    }

    private record DeviceSample(int utilization, long vramTotal, long vramUsed, int temperature)
    {
    }
}
