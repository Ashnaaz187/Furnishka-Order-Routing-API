package com.furnishka.orderrouting.repository;
import com.furnishka.orderrouting.entity.Truck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.List;
public interface TruckRepository extends JpaRepository<Truck,String> {
    List<Truck> findByStatusIgnoreCase(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Truck t")
    List<Truck> findAllForUpdate();
}
