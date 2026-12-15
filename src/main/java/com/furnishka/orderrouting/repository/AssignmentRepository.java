package com.furnishka.orderrouting.repository;
import com.furnishka.orderrouting.entity.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AssignmentRepository extends JpaRepository<Assignment,String> {
    List<Assignment> findByStatus(String status);
    boolean existsByDriverIdAndStatus(String driverId,String status);
    boolean existsByTruckIdAndStatus(String truckId,String status);
}
