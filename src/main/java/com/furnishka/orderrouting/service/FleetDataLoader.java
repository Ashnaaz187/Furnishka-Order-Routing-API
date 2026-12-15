package com.furnishka.orderrouting.service;

import com.furnishka.orderrouting.entity.*;
import com.furnishka.orderrouting.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
public class FleetDataLoader implements CommandLineRunner {
    private final DriverRepository drivers; private final TruckRepository trucks;
    public FleetDataLoader(DriverRepository drivers,TruckRepository trucks){this.drivers=drivers;this.trucks=trucks;}
    @Override @Transactional public void run(String... args) throws Exception {
        if(drivers.count()==0) loadDrivers();
        if(trucks.count()==0) loadTrucks();
    }
    private List<String[]> rows(String path) throws IOException {
        try(BufferedReader br=new BufferedReader(new InputStreamReader(new ClassPathResource(path).getInputStream(),StandardCharsets.UTF_8))) {
            List<String[]> out=new ArrayList<>(); String line; boolean header=true;
            while((line=br.readLine())!=null){if(header){header=false;continue;} if(line.isBlank())continue; out.add(line.split(",",-1));}
            return out;
        }
    }
    private void loadDrivers() throws IOException {
        for(String[] r:rows("data/drivers.csv")) {
            if(r.length!=8) continue;
            try { drivers.save(new Driver(r[0].trim(),r[1].trim(),r[2].trim(),Boolean.parseBoolean(r[3].trim()),
                r[4].trim(),Double.parseDouble(r[5].trim()),Boolean.parseBoolean(r[6].trim()),Double.parseDouble(r[7].trim()))); }
            catch(RuntimeException ignored) { /* malformed source row is skipped rather than preventing startup */ }
        }
    }
    private void loadTrucks() throws IOException {
        for(String[] r:rows("data/trucks.csv")) {
            if(r.length!=9) continue;
            try { trucks.save(new Truck(r[0].trim(),r[1].trim(),Double.parseDouble(r[2].trim()),Double.parseDouble(r[3].trim()),
                Double.parseDouble(r[4].trim()),Boolean.parseBoolean(r[5].trim()),Boolean.parseBoolean(r[6].trim()),
                r[7].trim(),r[8].trim())); }
            catch(RuntimeException ignored) { /* malformed source row is skipped rather than preventing startup */ }
        }
    }
}
