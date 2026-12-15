package com.furnishka.orderrouting.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="assignments", indexes=@Index(name="idx_assignment_status", columnList="status"))
public class Assignment {
    @Id @Column(name="order_id", length=60) private String orderId;
    private String customer;
    private String driverId;
    private String truckId;
    private double estimatedHours;
    private double depotToPickupKm;
    private double pickupToDropKm;
    private double totalDistanceKm;
    @Column(length=1000) private String reason;
    private String priority;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    protected Assignment() {}
    public Assignment(String orderId, String customer, String driverId, String truckId, double estimatedHours,
                      double depotToPickupKm, double pickupToDropKm, double totalDistanceKm,
                      String reason, String priority) {
        this.orderId=orderId; this.customer=customer; this.driverId=driverId; this.truckId=truckId;
        this.estimatedHours=estimatedHours; this.depotToPickupKm=depotToPickupKm;
        this.pickupToDropKm=pickupToDropKm; this.totalDistanceKm=totalDistanceKm;
        this.reason=reason; this.priority=priority; this.status="ASSIGNED"; this.createdAt=LocalDateTime.now();
    }
    public String getOrderId(){return orderId;} public String getCustomer(){return customer;}
    public String getDriverId(){return driverId;} public String getTruckId(){return truckId;}
    public double getEstimatedHours(){return estimatedHours;} public double getDepotToPickupKm(){return depotToPickupKm;}
    public double getPickupToDropKm(){return pickupToDropKm;} public double getTotalDistanceKm(){return totalDistanceKm;}
    public String getReason(){return reason;} public String getPriority(){return priority;}
    public String getStatus(){return status;} public LocalDateTime getCreatedAt(){return createdAt;}
    public LocalDateTime getCompletedAt(){return completedAt;}
    public void cancel(){status="CANCELLED";}
    public void complete(){status="COMPLETED"; completedAt=LocalDateTime.now();}
}
