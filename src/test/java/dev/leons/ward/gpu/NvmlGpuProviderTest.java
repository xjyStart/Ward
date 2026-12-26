package dev.leons.ward.gpu;

import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class NvmlGpuProviderTest {

    @Mock
    private NvmlLibrary nvml;

    @Test
    void testUnavailableProvider() {
        try (UnavailableGpuProvider provider = new UnavailableGpuProvider())
        {
            assertFalse(provider.isAvailable());
            assertTrue(provider.sample().isEmpty());
        }
    }

    @Test
    void testSampleAggregatesMultipleCards() {
        Pointer handleOne = mock(Pointer.class);
        Pointer handleTwo = mock(Pointer.class);

        when(nvml.nvmlDeviceGetUtilizationRates(eq(handleOne), any(NvmlLibrary.NvmlUtilization.class)))
                .thenAnswer(invocation ->
                {
                    NvmlLibrary.NvmlUtilization utilization = invocation.getArgument(1);
                    utilization.gpu = 40;
                    return 0;
                });
        when(nvml.nvmlDeviceGetUtilizationRates(eq(handleTwo), any(NvmlLibrary.NvmlUtilization.class)))
                .thenAnswer(invocation ->
                {
                    NvmlLibrary.NvmlUtilization utilization = invocation.getArgument(1);
                    utilization.gpu = 60;
                    return 0;
                });

        long vramPerCard = 24L * 1024 * 1024 * 1024;
        long vramUsedPerCard = 8L * 1024 * 1024 * 1024;
        when(nvml.nvmlDeviceGetMemoryInfo(eq(handleOne), any(NvmlLibrary.NvmlMemory.class)))
                .thenAnswer(invocation ->
                {
                    NvmlLibrary.NvmlMemory memory = invocation.getArgument(1);
                    memory.total = vramPerCard;
                    memory.used = vramUsedPerCard;
                    return 0;
                });
        when(nvml.nvmlDeviceGetMemoryInfo(eq(handleTwo), any(NvmlLibrary.NvmlMemory.class)))
                .thenAnswer(invocation ->
                {
                    NvmlLibrary.NvmlMemory memory = invocation.getArgument(1);
                    memory.total = vramPerCard;
                    memory.used = vramUsedPerCard;
                    return 0;
                });

        when(nvml.nvmlDeviceGetTemperature(eq(handleOne), anyInt(), any(IntByReference.class)))
                .thenAnswer(invocation ->
                {
                    IntByReference temperature = invocation.getArgument(2);
                    temperature.setValue(60);
                    return 0;
                });
        when(nvml.nvmlDeviceGetTemperature(eq(handleTwo), anyInt(), any(IntByReference.class)))
                .thenAnswer(invocation ->
                {
                    IntByReference temperature = invocation.getArgument(2);
                    temperature.setValue(70);
                    return 0;
                });

        NvmlGpuProvider provider = new NvmlGpuProvider(
                nvml,
                List.of(handleOne, handleTwo),
                "NVIDIA GeForce RTX 4090",
                "550.54.15");

        Optional<GpuSnapshot> result = provider.sample();

        assertTrue(result.isPresent());
        GpuSnapshot snapshot = result.get();
        assertEquals("NVIDIA GeForce RTX 4090", snapshot.name());
        assertEquals(2, snapshot.cardCount());
        assertEquals("550.54.15", snapshot.driverVersion());
        assertEquals(50, snapshot.utilizationPercent());
        assertEquals(vramPerCard * 2, snapshot.vramTotalBytes());
        assertEquals(vramUsedPerCard * 2, snapshot.vramUsedBytes());
        assertEquals(70, snapshot.temperatureCelsius());
        assertTrue(provider.isAvailable());

        provider.close();
    }

    @Test
    void testStopsMonitoringAfterConsecutiveFailures() {
        Pointer handle = mock(Pointer.class);
        when(nvml.nvmlDeviceGetUtilizationRates(eq(handle), any(NvmlLibrary.NvmlUtilization.class)))
                .thenReturn(15);

        NvmlGpuProvider provider = new NvmlGpuProvider(nvml, List.of(handle), "NVIDIA GPU", "Unknown");

        assertTrue(provider.sample().isEmpty());
        assertTrue(provider.isAvailable());

        assertTrue(provider.sample().isEmpty());
        assertTrue(provider.isAvailable());

        assertTrue(provider.sample().isEmpty());
        assertFalse(provider.isAvailable());

        assertTrue(provider.sample().isEmpty());
        verify(nvml, times(3)).nvmlDeviceGetUtilizationRates(eq(handle), any(NvmlLibrary.NvmlUtilization.class));

        provider.close();
    }

    @Test
    void testCloseShutsDownNvmlOnce() {
        Pointer handle = mock(Pointer.class);
        NvmlGpuProvider provider = new NvmlGpuProvider(nvml, List.of(handle), "NVIDIA GPU", "Unknown");

        provider.close();
        provider.close();

        verify(nvml, times(1)).nvmlShutdown();
        assertFalse(provider.isAvailable());
    }
}
