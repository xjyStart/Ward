package dev.leons.ward.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * GraphicsDto is a values container for presenting graphics card principal information
 *
 * @author Rudolf Barbu
 * @version 1.0.0
 */
@Getter
@Setter
public class GraphicsDto
{
    /**
     * Graphics card name field
     */
    private String name;

    /**
     * Video memory usage field in used/total format
     */
    private String vramUsage;

    /**
     * Graphics driver version field
     */
    private String driverVersion;

    /**
     * Graphics card temperature field
     */
    private String temperature;
}
