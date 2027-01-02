// Copyright 2026 Tobias Hofmann
// SPDX-License-Identifier: Apache-2.0

package de.itsfullofstars.sipoc.server.service;

import de.itsfullofstars.sipoc.server.dto.GoDtos.*;
import de.itsfullofstars.sipoc.server.mapper.GoMapper;
import de.itsfullofstars.sipoc.server.model.Go;
import de.itsfullofstars.sipoc.server.model.GoCustomProperty;
import de.itsfullofstars.sipoc.server.model.Lipok;
import de.itsfullofstars.sipoc.server.repository.GoRepository;
import de.itsfullofstars.sipoc.server.repository.LipokRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * CRUD, custom properties, and hierarchy queries for {@link Go} taxonomy nodes. Note this is
 * unrelated to {@code ProcessStep} despite both being "steps" in a hierarchy/sequence sense.
 */
@Service
public class GoService {

    private final GoRepository repo;
    private final LipokRepository lipokRepository;

    public GoService(GoRepository repo, LipokRepository lipokRepository) {
        this.repo = repo;
        this.lipokRepository = lipokRepository;
    }

    public Page<Go> list(int page, int size, List<String> sort) {
        Sort s = Sort.unsorted();
        if (sort != null && !sort.isEmpty()) {
            List<Sort.Order> orders = new ArrayList<>();
            for (String spec : sort) {
                String[] parts = spec.split(",");
                if (parts.length == 2) orders.add(new Sort.Order(Sort.Direction.fromString(parts[1]), parts[0]));
                else orders.add(new Sort.Order(Sort.Direction.ASC, parts[0]));
            }
            s = Sort.by(orders);
        }
        Pageable p = PageRequest.of(page, size, s);
        return repo.findAll(p);
    }

    /** Rejects duplicate {@code customProperties} keys before creating; each key must be unique per Go. */
    @Transactional
    public Go create(GoCreateDto dto) {
        Go e = GoMapper.toEntity(dto);
        if (dto.parentId != null) e.setParent(findParent(dto.parentId));
        if (dto.customProperties != null) {
            addCustomProperties(e, dto.customProperties);
        }
        return repo.save(e);
    }

    /** Adds {@code properties} to a new Go; also used when a Go is created directly on a Lipok. */
    static void addCustomProperties(Go go, List<CustomPropertyDto> properties) {
        validateUniqueKeys(properties);
        for (CustomPropertyDto p : properties) {
            go.getCustomProperties().add(GoMapper.toCustomProperty(go, p));
        }
    }

    @Transactional(readOnly = true)
    public Optional<GoDetailDto> findDetailById(String id) {
        return repo.findById(id).map(go -> {
            GoDetailDto dto = GoMapper.toDetail(go);
            dto.lipokUsages = findLipokUsages(id);
            return dto;
        });
    }

    private Go findParent(String parentId) {
        return repo.findById(parentId).orElseThrow(() -> new IllegalArgumentException("Parent Go not found: " + parentId));
    }

    @Transactional(readOnly = true)
    public List<LipokUsageDto> findLipokUsages(String goId) {
        List<Lipok> lipoks = lipokRepository.findDistinctByGos_Go_Id(goId);
        return lipoks.stream().map(lipok -> {
            LipokUsageDto dto = new LipokUsageDto();
            dto.lipokId = lipok.getId();
            dto.lipokName = lipok.getName();
            return dto;
        }).collect(Collectors.toList());
    }

    /** The full hierarchy tree (from the top-most ancestor down) this Go belongs to, or empty if it's standalone (no parent, no children). */
    @Transactional(readOnly = true)
    public List<GoTreeNodeDto> buildHierarchyFor(String goId) {
        Go go = repo.findById(goId).orElseThrow(() -> new NoSuchElementException("Go not found"));
        if (go.getParent() == null && go.getChildren().isEmpty()) {
            return List.of();
        }
        Go root = go;
        Set<String> visited = new HashSet<>();
        while (root.getParent() != null) {
            // Cycles are rejected on write, but older data may still contain one.
            if (!visited.add(root.getId())) throw new IllegalStateException("Go hierarchy contains a cycle");
            root = root.getParent();
        }
        return List.of(GoMapper.toTreeNode(root));
    }

    private void clearField(Go go, String field) {
        switch (field) {
            case "parentId" -> go.setParent(null);
            case "type" -> go.setType(null);
            case "importance" -> go.setImportance(null);
            case "criticality" -> go.setCriticality(null);
            case null, default -> throw new IllegalArgumentException("Field cannot be cleared: " + field);
        }
    }

    @Transactional
    public GoDetailDto updatePatch(String id, GoUpdateDto dto) {
        Go e = repo.findById(id).orElseThrow(() -> new NoSuchElementException("Go not found"));
        if (dto.name != null) e.setName(dto.name);
        if (dto.description != null) e.setDescription(dto.description);
        if (dto.category != null) e.setCategory(dto.category);
        if (dto.parentId != null) e.setParent(findParent(dto.parentId));
        if (dto.type != null) e.setType(dto.type);
        if (dto.parentId != null) rejectHierarchyCycle(e);
        if (dto.importance != null) e.setImportance(dto.importance);
        if (dto.criticality != null) e.setCriticality(dto.criticality);
        if (dto.clearFields != null) dto.clearFields.forEach(field -> clearField(e, field));
        if (dto.customProperties != null) {
            validateUniqueKeys(dto.customProperties);
            mergeCustomProperties(e, dto.customProperties);
        }
        Go saved = repo.save(e);
        GoDetailDto result = GoMapper.toDetail(saved);
        result.lipokUsages = findLipokUsages(id);
        return result;
    }

    private static void validateUniqueKeys(List<CustomPropertyDto> properties) {
        Set<String> seen = new HashSet<>();
        for (CustomPropertyDto p : properties) {
            if (!seen.add(p.key)) {
                throw new IllegalArgumentException("Duplicate custom property key: " + p.key);
            }
        }
    }

    /** Walks up from {@code go} and fails if the walk leads back to it. */
    private void rejectHierarchyCycle(Go go) {
        Set<String> visited = new HashSet<>();
        for (Go ancestor = go.getParent(); ancestor != null && visited.add(ancestor.getId()); ancestor = ancestor.getParent()) {
            if (ancestor.getId().equals(go.getId())) {
                throw new IllegalArgumentException("A Go cannot be its own ancestor");
            }
        }
    }

    public void delete(String id) { repo.deleteById(id); }

    /** The full forest of Go nodes: every top-level (parentless) Go with its descendants nested underneath. */
    @Transactional(readOnly = true)
    public List<GoTreeNodeDto> buildTree() {
        List<Go> all = repo.findAll();
        Map<String, GoTreeNodeDto> map = new HashMap<>();
        Map<String, List<Go>> childrenMap = new HashMap<>();
        for (Go g : all) {
            childrenMap.computeIfAbsent(g.getParent() == null ? "root" : g.getParent().getId(), k -> new ArrayList<>()).add(g);
        }
        List<GoTreeNodeDto> roots = new ArrayList<>();
        for (Go g : all) {
            if (g.getParent() == null) roots.add(GoMapper.toTreeNode(g));
        }
        return roots;
    }

    /**
     * Makes the Go's properties match {@code properties}. Existing keys are updated in place:
     * Hibernate runs inserts before deletes, so replacing the row of a kept key would violate the
     * unique {@code (go_id, prop_key)} constraint.
     */
    private void mergeCustomProperties(Go go, List<CustomPropertyDto> properties) {
        Map<String, CustomPropertyDto> wanted = new LinkedHashMap<>();
        for (CustomPropertyDto p : properties) wanted.put(p.key, p);

        go.getCustomProperties().removeIf(existing -> !wanted.containsKey(existing.getKey()));
        for (GoCustomProperty existing : go.getCustomProperties()) {
            existing.setValue(wanted.remove(existing.getKey()).value);
        }
        for (CustomPropertyDto added : wanted.values()) {
            go.getCustomProperties().add(GoMapper.toCustomProperty(go, added));
        }
    }
}

