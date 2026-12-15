package com.furnishka.orderrouting.service;

import com.furnishka.orderrouting.dto.OrderRequest;
import com.furnishka.orderrouting.dto.RouteResult;
import com.furnishka.orderrouting.entity.Driver;
import com.furnishka.orderrouting.entity.Truck;
import com.furnishka.orderrouting.repository.AssignmentRepository;
import com.furnishka.orderrouting.repository.DriverRepository;
import com.furnishka.orderrouting.repository.TruckRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OrderRoutingServiceTest {
    private DriverRepository drivers;
    private TruckRepository trucks;
    private AssignmentRepository assignments;
    private OrderRoutingService service;

    @BeforeEach void setup() {
        drivers=mock(DriverRepository.class); trucks=mock(TruckRepository.class);
        assignments=mock(AssignmentRepository.class);
        service=new OrderRoutingService(drivers,trucks,assignments,new DistanceService());
        when(assignments.findById(any())).thenReturn(Optional.empty());
        when(assignments.existsByDriverIdAndStatus(any(),eq("ASSIGNED"))).thenReturn(false);
        when(assignments.existsByTruckIdAndStatus(any(),eq("ASSIGNED"))).thenReturn(false);
        when(assignments.save(any())).thenAnswer(inv->inv.getArgument(0));
        when(drivers.save(any())).thenAnswer(inv->inv.getArgument(0));
        when(drivers.findById(any())).thenReturn(Optional.empty());
    }

    private OrderRequest order() {
        OrderRequest o=new OrderRequest(); o.setOrderId("UNIT-1"); o.setCustomer("Unit");
        OrderRequest.Location p=new OrderRequest.Location(); p.setLat(12.9716); p.setLon(77.5946);
        OrderRequest.Location d=new OrderRequest.Location(); d.setLat(12.9716); d.setLon(77.5946);
        o.setPickup(p); o.setDrop(d); o.setWeightKg(100.0); o.setVolumeM3(1.0);
        o.setPriority("standard"); return o;
    }
    private Driver driver() { return new Driver("D-1","Test Driver","HMV",true,"BLR",0,true,4.5); }
    private Truck truck() { return new Truck("T-1","lcv",1000,10,4500,false,true,"BLR","available"); }
    private RouteResult run(OrderRequest o,Driver d,Truck t) {
        when(drivers.findAllForUpdate()).thenReturn(List.of(d)); when(trucks.findAllForUpdate()).thenReturn(List.of(t));
        return service.route(o);
    }
    private void assertBlocked(RouteResult r) { assertEquals("UNROUTABLE",r.status()); assertFalse(r.blockingReasons().isEmpty()); }

    @Test void acceptsValidPair() { assertEquals("ASSIGNED",run(order(),driver(),truck()).status()); }
    @Test void rejectsTruckNotAvailable() { assertBlocked(run(order(),driver(),new Truck("T-1","lcv",1000,10,4500,false,true,"BLR","maintenance"))); }
    @Test void rejectsDriverOffDuty() { Driver d=new Driver("D-1","Test","HMV",true,"BLR",0,false,4.5); assertBlocked(run(order(),d,truck())); }
    @Test void rejectsAlreadyAssignedDriver() {
        when(assignments.existsByDriverIdAndStatus("D-1","ASSIGNED")).thenReturn(true);
        assertBlocked(run(order(),driver(),truck()));
    }
    @Test void rejectsAlreadyAssignedTruck() {
        when(assignments.existsByTruckIdAndStatus("T-1","ASSIGNED")).thenReturn(true);
        assertBlocked(run(order(),driver(),truck()));
    }
    @Test void rejectsInsufficientWeightCapacity() {
        OrderRequest o=order(); o.setWeightKg(1200.0); assertBlocked(run(o,driver(),truck()));
    }
    @Test void rejectsInsufficientVolumeCapacity() {
        OrderRequest o=order(); o.setVolumeM3(11.0); assertBlocked(run(o,driver(),truck()));
    }
    @Test void rejectsTemperatureOrderWithoutReefer() {
        OrderRequest o=order(); o.setTempControlled(true); assertBlocked(run(o,driver(),truck()));
    }
    @Test void rejectsHazmatWithoutApprovedTruck() {
        OrderRequest o=order(); o.setHazmat(true);
        Truck t=new Truck("T-1","lcv",1000,10,4500,false,false,"BLR","available");
        assertBlocked(run(o,driver(),t));
    }
    @Test void rejectsHazmatWithoutCertifiedDriver() {
        OrderRequest o=order(); o.setHazmat(true);
        Driver d=new Driver("D-1","Test","HMV",false,"BLR",0,true,4.5);
        assertBlocked(run(o,d,truck()));
    }
    @Test void rejectsHeavyTruckForLmvDriver() {
        Driver d=new Driver("D-1","Test","LMV",true,"BLR",0,true,4.5);
        Truck t=new Truck("T-1","20ft",7000,38,12000,false,true,"BLR","available");
        assertBlocked(run(order(),d,t));
    }
    @Test void rejectsDifferentDepots() {
        Truck t=new Truck("T-1","lcv",1000,10,4500,false,true,"DEL","available");
        assertBlocked(run(order(),driver(),t));
    }
    @Test void rejectsPickupBeyondOneHundredKm() {
        OrderRequest o=order(); o.getPickup().setLat(13.9); o.getPickup().setLon(77.5946);
        assertBlocked(run(o,driver(),truck()));
    }
    @Test void rejectsTripThatWouldExceedNineHours() {
        Driver d=new Driver("D-1","Test","HMV",true,"BLR",8.6,true,4.5);
        assertBlocked(run(order(),d,truck()));
    }
}
