package com.furnishka.orderrouting.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public class OrderRequest {
    @NotBlank private String orderId;
    @NotBlank private String customer;
    @NotNull @Valid private Location pickup;
    @NotNull @Valid private Location drop;
    @NotNull @DecimalMin(value="0.000001") private Double weightKg;
    @NotNull @DecimalMin(value="0.000001") private Double volumeM3;
    private boolean tempControlled;
    private boolean hazmat;
    @NotBlank @Pattern(regexp="(?i)express|standard", message="priority must be express or standard")
    private String priority;

    public static class Location {
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") private Double lat;
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") private Double lon;
        public Double getLat(){return lat;} public void setLat(Double lat){this.lat=lat;}
        public Double getLon(){return lon;} public void setLon(Double lon){this.lon=lon;}
    }
    public String getOrderId(){return orderId;} public void setOrderId(String v){orderId=v;}
    public String getCustomer(){return customer;} public void setCustomer(String v){customer=v;}
    public Location getPickup(){return pickup;} public void setPickup(Location v){pickup=v;}
    public Location getDrop(){return drop;} public void setDrop(Location v){drop=v;}
    public Double getWeightKg(){return weightKg;} public void setWeightKg(Double v){weightKg=v;}
    public Double getVolumeM3(){return volumeM3;} public void setVolumeM3(Double v){volumeM3=v;}
    public boolean isTempControlled(){return tempControlled;} public void setTempControlled(boolean v){tempControlled=v;}
    public boolean isHazmat(){return hazmat;} public void setHazmat(boolean v){hazmat=v;}
    public String getPriority(){return priority;} public void setPriority(String v){priority=v;}
}
