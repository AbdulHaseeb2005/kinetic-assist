package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    List<Vehicle> findByCustomerIdOrderByIsDefaultDescIdAsc(Long customerId);

    Optional<Vehicle> findByIdAndCustomerId(Long id, Long customerId);

    boolean existsByPlateNumberIgnoreCase(String plateNumber);

    long countByCustomerId(Long customerId);

    List<Vehicle> findByCustomerIdAndIsDefaultTrue(Long customerId);
}
