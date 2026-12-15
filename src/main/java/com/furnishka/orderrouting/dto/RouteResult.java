package com.furnishka.orderrouting.dto;
import java.util.List;
public record RouteResult(String orderId,String status,DriverView driver,TruckView truck,
                          Double estimatedHours,Double depotToPickupKm,Double pickupToDropKm,
                          Double totalDistanceKm,String reason,List<String> blockingReasons) {
    public record DriverView(String driverId,String name,String licenceClass,String depot,double rating,double hoursDrivenToday) {}
    public record TruckView(String truckId,String type,double capacityKg,double capacityM3,String depot) {}
}
