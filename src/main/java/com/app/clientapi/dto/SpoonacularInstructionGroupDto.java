package com.app.clientapi.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SpoonacularInstructionGroupDto(
        String name,
        List<SpoonacularInstructionStepDto> steps
) {}
