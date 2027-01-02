// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

/** Request/response DTOs for {@link de.itsfullofstars.sipoc.server.model.Input}. */
public class InputDtos {

    public static class InputListItemDto {
        public String id;
        public String name;
        public Instant updatedAt;
    }

    public static class LinkedPartnerDto {
        public String id;
        public String name;
    }

    public static class InputDto {
        public String id;
        public String name;
        public String description;
        public String type;
        public String linkUrl;
        public java.util.List<LinkedPartnerDto> partners;
        public GoDtos.AuditDto audit;
    }

    public static class InputCreateDto {
        @NotBlank @Size(max = 255) public String name;
        @Size(max = 2000) public String description;
        @NotNull public String type;
        @Size(max = 2000) public String linkUrl;
    }

    public static class InputUpdateDto {
        @Size(min = 1, max = 255) public String name;
        @Size(max = 2000) public String description;
        public String type;
        @Size(max = 2000) public String linkUrl;
    }

    public static class PageInputListItemDto extends GoDtos.PageMetaDto {
        public java.util.List<InputListItemDto> content;
    }
}
