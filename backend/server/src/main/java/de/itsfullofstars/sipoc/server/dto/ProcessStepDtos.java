// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Request/response DTOs for {@link de.itsfullofstars.sipoc.server.model.ProcessStep}. */
public class ProcessStepDtos {

    public static class ProcessStepListItemDto {
        public String id;
        public String name;
        public Instant updatedAt;
    }

    public static class ProcessStepDto {
        public String id;
        public String name;
        public String description;
        public GoDtos.AuditDto audit;
    }

    public static class ProcessStepCreateDto {
        @NotBlank @Size(max = 255) public String name;
        @Size(max = 2000) public String description;
    }

    public static class ProcessStepUpdateDto {
        @Size(min = 1, max = 255) public String name;
        @Size(max = 2000) public String description;
    }

    public static class PageProcessStepListItemDto extends GoDtos.PageMetaDto {
        public java.util.List<ProcessStepListItemDto> content;
    }
}

