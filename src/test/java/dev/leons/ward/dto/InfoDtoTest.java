package dev.leons.ward.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class InfoDtoTest {

    @Test
    void testInfoDtoGettersAndSetters() {
        // Arrange
        InfoDto infoDto = new InfoDto();
        ProcessorDto processorDto = new ProcessorDto();
        MachineDto machineDto = new MachineDto();
        StorageDto storageDto = new StorageDto();
        GraphicsDto graphicsDto = new GraphicsDto();
        
        // Initial state should be null
        assertNull(infoDto.getProcessor());
        assertNull(infoDto.getMachine());
        assertNull(infoDto.getStorage());
        assertNull(infoDto.getGraphics());
        
        // Act - set values
        infoDto.setProcessor(processorDto);
        infoDto.setMachine(machineDto);
        infoDto.setStorage(storageDto);
        infoDto.setGraphics(graphicsDto);
        
        // Assert - getters should return the set values
        assertEquals(processorDto, infoDto.getProcessor());
        assertEquals(machineDto, infoDto.getMachine());
        assertEquals(storageDto, infoDto.getStorage());
        assertEquals(graphicsDto, infoDto.getGraphics());
    }
    
    @Test
    void testInfoDtoWithValues() {
        // Arrange
        ProcessorDto processorDto = new ProcessorDto();
        processorDto.setName("Test Processor");
        processorDto.setCoreCount("4 Cores");
        processorDto.setClockSpeed("3.0 GHz");
        processorDto.setBitDepth("64-bit");
        
        MachineDto machineDto = new MachineDto();
        machineDto.setOperatingSystem("Test OS");
        machineDto.setMemoryUsage("6.0 / 8 GiB RAM");
        machineDto.setRamTypeOrOSBitDepth("64-bit");
        machineDto.setProcCount("1 Processor");
        
        StorageDto storageDto = new StorageDto();
        storageDto.setTotal("1.0 TB");

        GraphicsDto graphicsDto = new GraphicsDto();
        graphicsDto.setName("NVIDIA GeForce RTX 4090");
        graphicsDto.setVramUsage("12.5 / 24 GiB");
        graphicsDto.setDriverVersion("550.54.15");
        graphicsDto.setTemperature("65 °C");
        
        // Act
        InfoDto infoDto = new InfoDto();
        infoDto.setProcessor(processorDto);
        infoDto.setMachine(machineDto);
        infoDto.setStorage(storageDto);
        infoDto.setGraphics(graphicsDto);
        
        // Assert
        assertEquals("Test Processor", infoDto.getProcessor().getName());
        assertEquals("4 Cores", infoDto.getProcessor().getCoreCount());
        assertEquals("3.0 GHz", infoDto.getProcessor().getClockSpeed());
        assertEquals("64-bit", infoDto.getProcessor().getBitDepth());
        
        assertEquals("Test OS", infoDto.getMachine().getOperatingSystem());
        assertEquals("6.0 / 8 GiB RAM", infoDto.getMachine().getMemoryUsage());
        assertEquals("64-bit", infoDto.getMachine().getRamTypeOrOSBitDepth());
        assertEquals("1 Processor", infoDto.getMachine().getProcCount());
        
        assertEquals("1.0 TB", infoDto.getStorage().getTotal());

        assertEquals("NVIDIA GeForce RTX 4090", infoDto.getGraphics().getName());
        assertEquals("12.5 / 24 GiB", infoDto.getGraphics().getVramUsage());
        assertEquals("550.54.15", infoDto.getGraphics().getDriverVersion());
        assertEquals("65 °C", infoDto.getGraphics().getTemperature());
    }
}