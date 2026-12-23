package com.kineticassist.backend.controller;

import com.kineticassist.backend.dto.service.ServiceCategoryDto;
import com.kineticassist.backend.entity.ServiceCategory;
import com.kineticassist.backend.repository.ProviderServiceRepository;
import com.kineticassist.backend.repository.ServiceCategoryRepository;
import com.kineticassist.backend.service.DtoMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/services")
public class ServiceCatalogController {

    private final ServiceCategoryRepository categoryRepository;
    private final ProviderServiceRepository providerServiceRepository;
    private final DtoMapper mapper;

    public ServiceCatalogController(ServiceCategoryRepository categoryRepository,
                                    ProviderServiceRepository providerServiceRepository,
                                    DtoMapper mapper) {
        this.categoryRepository = categoryRepository;
        this.providerServiceRepository = providerServiceRepository;
        this.mapper = mapper;
    }

    @GetMapping
    public List<ServiceCategoryDto> activeServices() {
        Map<Long, BigDecimal> providerPrices = new HashMap<>();
        for (ProviderServiceRepository.CategoryPrice entry : providerServiceRepository.findMinEffectivePrices()) {
            providerPrices.put(entry.getCategoryId(), entry.getPrice());
        }
        return categoryRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(category -> mapper.toCategoryDto(category,
                        providerPrices.getOrDefault(category.getId(), category.getBasePrice())))
                .toList();
    }
}
