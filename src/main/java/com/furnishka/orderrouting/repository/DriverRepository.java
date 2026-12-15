package com.furnishka.orderrouting.repository;
import com.furnishka.orderrouting.entity.Driver;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import jakarta.persistence.LockModeType;
import java.util.List;
public interface DriverRepository extends JpaRepository<Driver,String> {
    List<Driver> findByOnDutyTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Driver d")
    List<Driver> findAllForUpdate();
}
