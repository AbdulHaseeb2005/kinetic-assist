package com.kineticassist.backend.repository;

import com.kineticassist.backend.entity.RequestStatusHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequestStatusHistoryRepository extends JpaRepository<RequestStatusHistory, Long> {

    List<RequestStatusHistory> findByRequestIdOrderByCreatedAtAscIdAsc(Long requestId);
}
