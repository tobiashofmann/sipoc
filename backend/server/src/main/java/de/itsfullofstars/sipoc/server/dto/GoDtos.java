// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import de.itsfullofstars.sipoc.server.model.BoType;
import de.itsfullofstars.sipoc.server.model.Criticality;
import de.itsfullofstars.sipoc.server.model.Importance;

import java.time.Instant;
import java.util.List;

/**
 * Request/response DTOs for {@link de.itsfullofstars.sipoc.server.model.Go}. On {@code GoUpdateDto} a
 * {@code null} field means "leave unchanged" — except {@code customProperties}, where a non-null
 * list fully replaces the existing set (see {@link de.itsfullofstars.sipoc.server.service.GoService#updatePatch}).
 */
public class GoDtos {

    public static class CustomPropertyDto {
        @NotBlank @Size(max = 255) public String key;
        @Size(max = 2000) public String value;
    }

    public static class GoListItemDto {
        public String id;
        public String name;
        public String category;
        public String parentId;
        public Instant updatedAt;
    }

    public static class GoDetailDto {
        public String id;
        public String name;
        public String description;
        public String category;
        public String parentId;
        public BoType type;
        public Importance importance;
        public Criticality criticality;
        public List<CustomPropertyDto> customProperties;
        public List<LipokUsageDto> lipokUsages;
        public AuditDto audit;
    }

    public static class LipokUsageDto {
        public String lipokId;
        public String lipokName;
    }

    public static class GoCreateDto {
        @NotBlank @Size(max = 255) public String name;
        @Size(max = 2000) public String description;
        @Size(max = 255) public String category;
        public String parentId;
        public BoType type;
        public Importance importance;
        public Criticality criticality;
        public List<@Valid CustomPropertyDto> customProperties;
    }

    public static class GoUpdateDto {
        @Size(min = 1, max = 255) public String name;
        @Size(max = 2000) public String description;
        @Size(max = 255) public String category;
        public String parentId;
        /**
         * Fields to reset to {@code null}, which {@code null} itself cannot express. Allowed:
         * {@code parentId}, {@code type}, {@code importance}, {@code criticality}. Text fields are
         * cleared by sending an empty string.
         */
        public List<String> clearFields;
        public BoType type;
        public Importance importance;
        public Criticality criticality;
        public List<@Valid CustomPropertyDto> customProperties;
    }

    public static class GoTreeNodeDto {
        public String id;
        public String name;
        public String description;
        public String category;
        public List<GoTreeNodeDto> children;
    }

    public static class AuditDto {
        public Instant createdAt;
        public String createdBy;
        public Instant updatedAt;
        public String updatedBy;
    }

    public static class PageMetaDto {
        public long totalElements;
        public int totalPages;
        public int size;
        public int number;
        public int numberOfElements;
        public boolean first;
        public boolean last;
        public boolean empty;
    }

    public static class PageGoListItemDto extends PageMetaDto {
        public List<GoListItemDto> content;
    }
}

