package com.pluralsight.dealership.repository;

import com.pluralsight.dealership.model.Vehicle;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, String>,
        JpaSpecificationExecutor<Vehicle>, VehicleInsert {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vehicle v where v.vin = :vin")
    Optional<Vehicle> findForUpdate(@Param("vin") String vin);

    @Modifying
    @Query(value = "DELETE FROM inventory WHERE VIN = :vin", nativeQuery = true)
    void removeInventoryLink(@Param("vin") String vin);
}
