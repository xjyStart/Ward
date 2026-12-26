package dev.leons.ward.gpu;

import com.sun.jna.Library;
import com.sun.jna.Pointer;
import com.sun.jna.Structure;
import com.sun.jna.Structure.FieldOrder;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;

/**
 * NvmlLibrary is a JNA binding for the subset of NVIDIA Management Library functions used by Ward
 */
public interface NvmlLibrary extends Library
{
    int nvmlInit_v2();

    int nvmlShutdown();

    int nvmlDeviceGetCount_v2(IntByReference deviceCount);

    int nvmlDeviceGetHandleByIndex_v2(int index, PointerByReference device);

    int nvmlDeviceGetName(Pointer device, byte[] name, int length);

    int nvmlDeviceGetUtilizationRates(Pointer device, NvmlUtilization utilization);

    int nvmlDeviceGetMemoryInfo(Pointer device, NvmlMemory memory);

    int nvmlDeviceGetTemperature(Pointer device, int sensorType, IntByReference temperature);

    int nvmlSystemGetDriverVersion(byte[] version, int length);

    /**
     * Utilization rates structure
     */
    @FieldOrder({"gpu", "memory"})
    class NvmlUtilization extends Structure
    {
        public int gpu;

        public int memory;
    }

    /**
     * Memory information structure
     */
    @FieldOrder({"total", "free", "used"})
    class NvmlMemory extends Structure
    {
        public long total;

        public long free;

        public long used;
    }
}
