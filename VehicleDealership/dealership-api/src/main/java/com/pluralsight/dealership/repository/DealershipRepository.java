package com.pluralsight.dealership.repository;

import com.pluralsight.dealership.model.Dealership;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DealershipRepository extends JpaRepository<Dealership, Integer> {
}
