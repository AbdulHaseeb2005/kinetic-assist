package com.kineticassist.backend.controller;

import com.kineticassist.backend.dto.service.ServiceCategoryDto;
import com.kineticassist.backend.repository.ServiceCategoryRepository;
import com.kineticassist.backend.service.DtoMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/services")
public class ServiceCatalogController {

    private final ServiceCategoryRepository categoryRepository;
    private final DtoMapper mapper;

    public ServiceCatalogController(ServiceCategoryRepository categoryRepository, DtoMapper mapper) {
        this.categoryRepository = categoryRepository;
        this.mapper = mapper;
    }

    @GetMapping
    public List<ServiceCategoryDto> activeServices() {
        return categoryRepository.findByActiveTrueOrderByNameAsc()
                .stream().map(mapper::toCategoryDto).toList();
    }
}
