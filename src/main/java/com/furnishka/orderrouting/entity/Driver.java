package com.furnishka.orderrouting.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "drivers")
public class Driver {
    @Id @Column(name="driver_id", length=20) private String id;
    private String name;
    @Column(name="licence_class") private String licenceClass;
    private boolean hazmatCertified;
    private String depot;
    private double hoursDrivenToday;
    private boolean onDuty;
    private double rating;

    protected Driver() {}
    public Driver(String id, String name, String licenceClass, boolean hazmatCertified, String depot,
                  double hoursDrivenToday, boolean onDuty, double rating) {
        this.id=id; this.name=name; this.licenceClass=licenceClass; this.hazmatCertified=hazmatCertified;
        this.depot=depot; this.hoursDrivenToday=hoursDrivenToday; this.onDuty=onDuty; this.rating=rating;
    }
    public String getId(){return id;} public String getName(){return name;}
    public String getLicenceClass(){return licenceClass;} public boolean isHazmatCertified(){return hazmatCertified;}
    public String getDepot(){return depot;} public double getHoursDrivenToday(){return hoursDrivenToday;}
    public boolean isOnDuty(){return onDuty;} public double getRating(){return rating;}
    public void addDrivingHours(double hours){this.hoursDrivenToday += hours;}
    public void setOnDuty(boolean value){this.onDuty=value;}
}
