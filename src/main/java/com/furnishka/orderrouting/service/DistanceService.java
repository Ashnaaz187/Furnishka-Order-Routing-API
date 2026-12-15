package com.furnishka.orderrouting.service;
import org.springframework.stereotype.Service;
@Service
public class DistanceService {
    private static final double EARTH_RADIUS_KM=6371.0;
    public double haversine(double lat1,double lon1,double lat2,double lon2) {
        double p1=Math.toRadians(lat1), p2=Math.toRadians(lat2);
        double dp=Math.toRadians(lat2-lat1), dl=Math.toRadians(lon2-lon1);
        double a=Math.sin(dp/2)*Math.sin(dp/2)+Math.cos(p1)*Math.cos(p2)*Math.sin(dl/2)*Math.sin(dl/2);
        return 2*EARTH_RADIUS_KM*Math.atan2(Math.sqrt(a),Math.sqrt(1-a));
    }
}
