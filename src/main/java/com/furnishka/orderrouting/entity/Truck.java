package com.furnishka.orderrouting.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "trucks")
public class Truck {
    @Id @Column(name="truck_id", length=20) private String id;
    @Column(name="truck_type") private String type;
    private double capacityKg;
    private double capacityM3;
    private double gvwKg;
    private boolean refrigerated;
    private boolean hazmatApproved;
    private String depot;
    private String status;

    protected Truck() {}
    public Truck(String id, String type, double capacityKg, double capacityM3, double gvwKg,
                 boolean refrigerated, boolean hazmatApproved, String depot, String status) {
        this.id=id; this.type=type; this.capacityKg=capacityKg; this.capacityM3=capacityM3; this.gvwKg=gvwKg;
        this.refrigerated=refrigerated; this.hazmatApproved=hazmatApproved; this.depot=depot; this.status=status;
    }
    public String getId(){return id;} public String getType(){return type;}
    public double getCapacityKg(){return capacityKg;} public double getCapacityM3(){return capacityM3;}
    public double getGvwKg(){return gvwKg;} public boolean isRefrigerated(){return refrigerated;}
    public boolean isHazmatApproved(){return hazmatApproved;} public String getDepot(){return depot;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
}
