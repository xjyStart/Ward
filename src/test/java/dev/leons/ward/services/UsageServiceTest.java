package dev.leons.ward.services;

import dev.leons.ward.Ward;
import dev.leons.ward.dto.UsageDto;
import dev.leons.ward.gpu.GpuMetricsProvider;
import dev.leons.ward.gpu.GpuSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import oshi.SystemInfoFFM;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.FileSystem;
import oshi.software.os.OperatingSystem;
import oshi.util.Util;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class UsageServiceTest {

    private MockedStatic<Ward> mockedWard;

    private MockedStatic<Util> mockedUtil;

    @Mock
    private SystemInfoFFM systemInfo;

    @Mock
    private GpuMetricsProvider gpuMetricsProvider;

    @Mock
    private HardwareAbstractionLayer hardware;

    @Mock
    private CentralProcessor processor;

    @Mock
    private GlobalMemory memory;

    @Mock
    private OperatingSystem operatingSystem;

    @Mock
    private FileSystem fileSystem;

    @InjectMocks
    private UsageService usageService;

    @BeforeEach
    void setUp() {
        mockedWard = Mockito.mockStatic(Ward.class);
        mockedWard.when(Ward::isFirstLaunch).thenReturn(false);
        mockedUtil = Mockito.mockStatic(Util.class);

        when(systemInfo.getHardware()).thenReturn(hardware);
        when(systemInfo.getOperatingSystem()).thenReturn(operatingSystem);
        when(hardware.getProcessor()).thenReturn(processor);
        when(hardware.getMemory()).thenReturn(memory);
        when(operatingSystem.getFileSystem()).thenReturn(fileSystem);
        when(processor.getSystemCpuLoadTicks()).thenReturn(new long[CentralProcessor.TickType.values().length]);
        when(memory.getTotal()).thenReturn(0L);
        when(memory.getAvailable()).thenReturn(0L);
        when(fileSystem.getFileStores()).thenReturn(Collections.emptyList());
    }

    @AfterEach
    void tearDown() {
        if (mockedWard != null) {
            mockedWard.close();
        }
        if (mockedUtil != null) {
            mockedUtil.close();
        }
    }

    @Test
    void testGetUsageWithGpu() throws Exception {
        // Arrange
        GpuSnapshot snapshot = new GpuSnapshot(
                "NVIDIA GeForce RTX 4090",
                1,
                "550.54.15",
                42,
                25769803776L, // 24 GiB
                4294967296L, // 4 GiB
                65);
        when(gpuMetricsProvider.sample()).thenReturn(Optional.of(snapshot));

        // Act
        UsageDto result = usageService.getUsage();

        // Assert
        assertNotNull(result);
        assertEquals(42, result.getGpu());
    }

    @Test
    void testGetUsageWithoutGpu() throws Exception {
        // Arrange
        when(gpuMetricsProvider.sample()).thenReturn(Optional.empty());

        // Act
        UsageDto result = usageService.getUsage();

        // Assert
        assertNotNull(result);
        assertEquals(0, result.getGpu());
    }
}
