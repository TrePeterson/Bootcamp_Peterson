package com.pluralsight.dealership.model;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public record VehicleSearch(
        @PositiveOrZero BigDecimal minPrice, @PositiveOrZero BigDecimal maxPrice,
        String make, String model,
        @PositiveOrZero Integer minYear, @PositiveOrZero Integer maxYear,
        String color, @PositiveOrZero Integer minMiles, @PositiveOrZero Integer maxMiles,
        String type
) {
    @AssertTrue(message = "minPrice must be at most maxPrice")
    public boolean isPriceRangeValid() {
        return ordered(minPrice, maxPrice);
    }

    @AssertTrue(message = "minYear must be at most maxYear")
    public boolean isYearRangeValid() {
        return ordered(minYear, maxYear);
    }

    @AssertTrue(message = "minMiles must be at most maxMiles")
    public boolean isMileageRangeValid() {
        return ordered(minMiles, maxMiles);
    }

    private static <T extends Comparable<T>> boolean ordered(T min, T max) {
        return min == null || max == null || min.compareTo(max) <= 0;
    }

    public Specification<Vehicle> toSpecification() {
        return (vehicle, query, sql) -> {
            List<Predicate> filters = new ArrayList<>();
            addRange(filters, sql, vehicle.get("price"), minPrice, maxPrice);
            addRange(filters, sql, vehicle.get("year"), minYear, maxYear);
            addRange(filters, sql, vehicle.get("mileage"), minMiles, maxMiles);
            addText(filters, sql, vehicle.get("make"), make);
            addText(filters, sql, vehicle.get("model"), model);
            addText(filters, sql, vehicle.get("color"), color);
            addText(filters, sql, vehicle.get("vehicleType"), type);
            return sql.and(filters.toArray(Predicate[]::new));
        };
    }

    private static <T extends Comparable<T>> void addRange(List<Predicate> filters,
            CriteriaBuilder sql, Path<T> column, T min, T max) {
        if (min != null) {
            filters.add(sql.greaterThanOrEqualTo(column, min));
        }
        if (max != null) {
            filters.add(sql.lessThanOrEqualTo(column, max));
        }
    }

    private static void addText(List<Predicate> filters, CriteriaBuilder sql,
            Path<String> column, String value) {
        if (value != null && !value.isBlank()) {
            filters.add(sql.equal(sql.lower(column), value.strip().toLowerCase(Locale.ROOT)));
        }
    }
}
