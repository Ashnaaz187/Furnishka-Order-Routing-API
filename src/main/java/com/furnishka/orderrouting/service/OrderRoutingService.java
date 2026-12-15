package com.furnishka.orderrouting.service;

import com.furnishka.orderrouting.dto.*;
import com.furnishka.orderrouting.entity.*;
import com.furnishka.orderrouting.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderRoutingService {
    private static final double MAX_DUTY_HOURS=9.0, MAX_PICKUP_KM=100.0, SPEED_KMPH=40.0, HANDLING_HOURS=0.5;
    private static final Map<String,double[]> DEPOTS=Map.of(
        "DEL",new double[]{28.6139,77.2090}, "BOM",new double[]{19.0760,72.8777},
        "BLR",new double[]{12.9716,77.5946}, "HYD",new double[]{17.3850,78.4867});
    private final DriverRepository drivers; private final TruckRepository trucks;
    private final AssignmentRepository assignments; private final DistanceService distance;
    public OrderRoutingService(DriverRepository drivers,TruckRepository trucks,AssignmentRepository assignments,DistanceService distance){
        this.drivers=drivers;this.trucks=trucks;this.assignments=assignments;this.distance=distance;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RouteResult route(OrderRequest order) {
        Optional<Assignment> previous=assignments.findById(order.getOrderId());
        if(previous.isPresent()) {
            Assignment a=previous.get();
            if("ASSIGNED".equals(a.getStatus())) return toResult(a,"Idempotent retry: the existing assignment was returned; no second resource was reserved.");
            return failed(order.getOrderId(),"Order already has a terminal assignment: "+a.getStatus(),List.of("This order ID has already been "+a.getStatus().toLowerCase()+". Use a new order_id for a new order."));
        }
        // Lock fleet rows until the transaction commits so concurrent requests cannot reserve the same resources.
        List<Driver> driverList=drivers.findAllForUpdate();
        List<Truck> truckList=trucks.findAllForUpdate();
        List<Candidate> candidates=new ArrayList<>();
        Set<String> blockers=new LinkedHashSet<>();
        for(Driver d:driverList) for(Truck t:truckList) {
            List<String> reasons=check(order,d,t);
            if(reasons.isEmpty()) {
                double[] depot=DEPOTS.get(d.getDepot());
                double depotPickup=distance.haversine(depot[0],depot[1],order.getPickup().getLat(),order.getPickup().getLon());
                double pickupDrop=distance.haversine(order.getPickup().getLat(),order.getPickup().getLon(),order.getDrop().getLat(),order.getDrop().getLon());
                double hours=(depotPickup+pickupDrop)/SPEED_KMPH+HANDLING_HOURS;
                candidates.add(new Candidate(d,t,depotPickup,pickupDrop,hours,score(order,d,t)));
            } else if(d.getDepot().equals(t.getDepot())) blockers.addAll(reasons);
        }
        if(candidates.isEmpty()) {
            if(blockers.isEmpty()) blockers.add("No driver and truck are available together at the same depot.");
            return failed(order.getOrderId(),"Order could not be routed. No valid driver/truck pair was found.",new ArrayList<>(blockers));
        }
        candidates.sort(Comparator.comparingDouble(Candidate::score).reversed()
            .thenComparing(c->c.driver().getId()).thenComparing(c->c.truck().getId()));
        Candidate best=candidates.get(0);
        String reason=String.format(Locale.ROOT,
            "%s priority: selected the valid pair with the highest score (%.3f), balancing driver rating and truck capacity fit. Pickup is %.2f km from depot; estimated driving plus handling time is %.2f hours.",
            order.getPriority().toUpperCase(Locale.ROOT),best.score(),best.depotPickupKm(),best.hours());
        Assignment a=new Assignment(order.getOrderId(),order.getCustomer(),best.driver().getId(),best.truck().getId(),
            best.hours(),best.depotPickupKm(),best.pickupDropKm(),best.depotPickupKm()+best.pickupDropKm(),reason,order.getPriority().toUpperCase(Locale.ROOT));
        assignments.save(a);
        return toResult(a,null);
    }

    private List<String> check(OrderRequest o,Driver d,Truck t) {
        List<String> e=new ArrayList<>();
        if(!"available".equalsIgnoreCase(t.getStatus())) e.add("Truck "+t.getId()+" is not available.");
        if(!d.isOnDuty()) e.add("Driver "+d.getId()+" is not on duty.");
        if(assignments.existsByDriverIdAndStatus(d.getId(),"ASSIGNED")) e.add("Driver "+d.getId()+" is already assigned to an open order.");
        if(assignments.existsByTruckIdAndStatus(t.getId(),"ASSIGNED")) e.add("Truck "+t.getId()+" is already assigned to an open order.");
        if(!d.getDepot().equals(t.getDepot())) e.add("Driver and truck are not at the same depot.");
        if(t.getCapacityKg()<o.getWeightKg()) e.add("Truck "+t.getId()+" has insufficient weight capacity.");
        if(t.getCapacityM3()<o.getVolumeM3()) e.add("Truck "+t.getId()+" has insufficient volume capacity.");
        if(o.isTempControlled()&&!t.isRefrigerated()) e.add("Order requires a refrigerated truck.");
        if(o.isHazmat()&&!t.isHazmatApproved()) e.add("Order requires a hazmat-approved truck.");
        if(o.isHazmat()&&!d.isHazmatCertified()) e.add("Order requires a hazmat-certified driver.");
        if(t.getGvwKg()>7500&&! "HMV".equalsIgnoreCase(d.getLicenceClass())) e.add("Truck GVW exceeds 7,500 kg; driver must hold an HMV licence.");
        double[] depot=DEPOTS.get(d.getDepot());
        if(depot==null) e.add("Unknown depot for driver "+d.getId()+".");
        else {
            double dp=distance.haversine(depot[0],depot[1],o.getPickup().getLat(),o.getPickup().getLon());
            double pd=distance.haversine(o.getPickup().getLat(),o.getPickup().getLon(),o.getDrop().getLat(),o.getDrop().getLon());
            if(dp>MAX_PICKUP_KM) e.add("Pickup is "+String.format(Locale.ROOT,"%.2f",dp)+" km from depot; maximum is 100 km.");
            double trip=(dp+pd)/SPEED_KMPH+HANDLING_HOURS;
            if(d.getHoursDrivenToday()+trip>MAX_DUTY_HOURS) e.add("Driver "+d.getId()+" would exceed the 9-hour daily driving limit.");
        }
        return e;
    }

    // Higher is better. Express: driver rating is weighted more; standard: truck utilization is weighted more.
    private double score(OrderRequest o,Driver d,Truck t) {
        double utilization=Math.max(o.getWeightKg()/t.getCapacityKg(),o.getVolumeM3()/t.getCapacityM3());
        double rating=d.getRating()/5.0;
        return "express".equalsIgnoreCase(o.getPriority()) ? 0.70*rating+0.30*utilization : 0.35*rating+0.65*utilization;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<RouteResult> routeBatch(List<OrderRequest> orders) {
        List<OrderRequest> sorted=new ArrayList<>(orders);
        sorted.sort(Comparator.comparing((OrderRequest o)->!"express".equalsIgnoreCase(o.getPriority()))
            .thenComparing(Comparator.comparingDouble((OrderRequest o)->o.getWeightKg()==null?0:o.getWeightKg()).reversed()));
        return sorted.stream().map(this::route).collect(Collectors.toList());
    }
    @Transactional(readOnly=true)
    public List<RouteResult> assignments(){return assignments.findAll().stream().map(a->toResult(a,null)).toList();}
    @Transactional(readOnly=true)
    public Optional<RouteResult> assignment(String id){return assignments.findById(id).map(a->toResult(a,null));}
    @Transactional
    public synchronized boolean cancel(String id) {
        Assignment a=assignments.findById(id).orElse(null);
        if(a==null||!"ASSIGNED".equals(a.getStatus())) return false;
        a.cancel(); assignments.save(a); return true;
    }
    @Transactional
    public synchronized boolean complete(String id) {
        Assignment a=assignments.findById(id).orElse(null);
        if(a==null||!"ASSIGNED".equals(a.getStatus())) return false;
        Driver d=drivers.findById(a.getDriverId()).orElseThrow();
        d.addDrivingHours(a.getEstimatedHours()); drivers.save(d);
        a.complete(); assignments.save(a); return true;
    }
    @Transactional(readOnly=true)
    public List<Driver> drivers(boolean availableOnly) {
        List<Driver> list=availableOnly?drivers.findByOnDutyTrue():drivers.findAll();
        return availableOnly?list.stream().filter(d->!assignments.existsByDriverIdAndStatus(d.getId(),"ASSIGNED")).toList():list;
    }
    @Transactional(readOnly=true)
    public List<Truck> trucks(boolean availableOnly) {
        List<Truck> list=availableOnly?trucks.findByStatusIgnoreCase("available"):trucks.findAll();
        return availableOnly?list.stream().filter(t->!assignments.existsByTruckIdAndStatus(t.getId(),"ASSIGNED")).toList():list;
    }
    private RouteResult toResult(Assignment a,String overrideReason) {
        Driver d=drivers.findById(a.getDriverId()).orElse(null); Truck t=trucks.findById(a.getTruckId()).orElse(null);
        RouteResult.DriverView dv=d==null?null:new RouteResult.DriverView(d.getId(),d.getName(),d.getLicenceClass(),d.getDepot(),d.getRating(),d.getHoursDrivenToday());
        RouteResult.TruckView tv=t==null?null:new RouteResult.TruckView(t.getId(),t.getType(),t.getCapacityKg(),t.getCapacityM3(),t.getDepot());
        return new RouteResult(a.getOrderId(),a.getStatus(),dv,tv,a.getEstimatedHours(),a.getDepotToPickupKm(),a.getPickupToDropKm(),
            a.getTotalDistanceKm(),overrideReason==null?a.getReason():overrideReason,List.of());
    }
    private RouteResult failed(String id,String message,List<String> reasons) {
        return new RouteResult(id,"UNROUTABLE",null,null,null,null,null,null,message,reasons);
    }
    private record Candidate(Driver driver,Truck truck,double depotPickupKm,double pickupDropKm,double hours,double score) {}
}
