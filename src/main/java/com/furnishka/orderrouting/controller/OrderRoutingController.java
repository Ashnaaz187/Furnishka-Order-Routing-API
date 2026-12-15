package com.furnishka.orderrouting.controller;

import com.furnishka.orderrouting.dto.*;
import com.furnishka.orderrouting.entity.*;
import com.furnishka.orderrouting.service.OrderRoutingService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.*;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@Validated
public class OrderRoutingController {
    private final OrderRoutingService service;
    public OrderRoutingController(OrderRoutingService service){this.service=service;}

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String,String>>> health(){
        return ResponseEntity.ok(ApiResponse.ok("Service is healthy",Map.of("status","UP")));
    }
    @GetMapping("/drivers")
    public ApiResponse<List<Driver>> drivers(@RequestParam(defaultValue="false") boolean availableOnly){
        return ApiResponse.ok("Drivers retrieved",service.drivers(availableOnly));
    }
    @GetMapping("/trucks")
    public ApiResponse<List<Truck>> trucks(@RequestParam(defaultValue="false") boolean availableOnly){
        return ApiResponse.ok("Trucks retrieved",service.trucks(availableOnly));
    }
    @PostMapping("/orders/route")
    public ResponseEntity<ApiResponse<RouteResult>> route(@Valid @RequestBody OrderRequest request){
        RouteResult result=service.route(request);
        if("UNROUTABLE".equals(result.status()))
            return ResponseEntity.unprocessableEntity().body(ApiResponse.fail(result.reason(),result.blockingReasons()));
        return ResponseEntity.ok(ApiResponse.ok("Order routed",result));
    }
    @PostMapping("/orders/route-batch")
    public ResponseEntity<ApiResponse<List<RouteResult>>> routeBatch(
            @RequestBody @NotEmpty List<@Valid OrderRequest> requests){
        List<RouteResult> results=service.routeBatch(requests);
        return ResponseEntity.ok(ApiResponse.ok("Batch processed. Results are returned in dispatch order.",results));
    }
    @GetMapping("/assignments")
    public ApiResponse<List<RouteResult>> assignments(){return ApiResponse.ok("Assignments retrieved",service.assignments());}
    @GetMapping("/assignments/{orderId}")
    public ResponseEntity<ApiResponse<RouteResult>> assignment(@PathVariable String orderId){
        return service.assignment(orderId).map(r->ResponseEntity.ok(ApiResponse.ok("Assignment retrieved",r)))
            .orElseGet(()->ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.fail("Assignment not found",List.of("No assignment exists for order_id "+orderId))));
    }
    @DeleteMapping("/assignments/{orderId}")
    public ResponseEntity<ApiResponse<Map<String,String>>> cancel(@PathVariable String orderId){
        if(!service.cancel(orderId)) return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ApiResponse.fail("Assignment cannot be cancelled",List.of("Assignment does not exist or is not currently ASSIGNED.")));
        return ResponseEntity.ok(ApiResponse.ok("Assignment cancelled; driver and truck are released.",Map.of("orderId",orderId,"status","CANCELLED")));
    }
    @PostMapping("/assignments/{orderId}/complete")
    public ResponseEntity<ApiResponse<Map<String,String>>> complete(@PathVariable String orderId){
        if(!service.complete(orderId)) return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(ApiResponse.fail("Assignment cannot be completed",List.of("Assignment does not exist or is not currently ASSIGNED.")));
        return ResponseEntity.ok(ApiResponse.ok("Order completed; driver hours updated and resources released.",Map.of("orderId",orderId,"status","COMPLETED")));
    }
}
