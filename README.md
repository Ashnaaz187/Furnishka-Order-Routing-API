# Order Routing API — Java / Spring Boot

A Java 17 + Spring Boot implementation of the supplied Furnishka Order Routing API assignment. Import this Maven project into Spring Tool Suite (STS).

## Requirements

- JDK 17 or newer (the project targets Java 17)
- Spring Tool Suite 4 or newer
- Maven 3.6.3+ (STS can use its embedded Maven integration)
- MySQL 8 (the application configuration uses MySQL). Automated tests use an isolated in-memory H2 database.

## Import into STS

1. Extract `OrderRoutingAPI-Java.zip`.
2. Open STS and choose a workspace.
3. Select **File → Import → Maven → Existing Maven Projects**.
4. Browse to the extracted `OrderRoutingAPI-Java` folder.
5. Ensure `pom.xml` is selected and click **Finish**.
6. Wait for Maven dependencies to download and the project to build.
7. Right-click `OrderRoutingApplication.java` → **Run As → Spring Boot App**.

The first launch imports the supplied driver and truck CSV data into the database. It does not seed the orders CSV because orders are submitted to the API. The source CSVs are retained in `src/main/resources/data/` for traceability.

Default base URL: `http://localhost:8085`

## MySQL setup

1. Start MySQL 8.
2. Create the database `order_routing_db` (or allow the JDBC URL to create it).
3. Set environment variables `DB_USERNAME` (normally `root`) and `DB_PASSWORD` to your own MySQL credentials. Do not put your password in `application.properties` or commit it to Git.
4. In STS, open **Run Configurations → Environment** for the Spring Boot launch and add `DB_USERNAME` and `DB_PASSWORD`.
5. Run `OrderRoutingApplication.java` as a Spring Boot App.

The application listens on port `8085`. The CSV driver and truck data are loaded when their respective database tables are empty.

## API endpoints

All responses use an envelope with `success`, `message`, `data`, and `errors`.

### Health
`GET /health`

### List fleet
- `GET /drivers`
- `GET /drivers?availableOnly=true`
- `GET /trucks`
- `GET /trucks?availableOnly=true`

`availableOnly=true` excludes drivers/trucks already held by an open assignment. Drivers must also be on duty; trucks must have source status `available`.

### Route one order
`POST /orders/route`

```json
{
  "orderId": "ORD-1001",
  "customer": "Example customer",
  "pickup": {"lat": 12.9716, "lon": 77.5946},
  "drop": {"lat": 13.0000, "lon": 77.7000},
  "weightKg": 100,
  "volumeM3": 0.5,
  "tempControlled": false,
  "hazmat": false,
  "priority": "standard"
}
```

Success returns driver, truck, distance legs, estimated hours and the selection reason. If no pair is feasible, the API returns HTTP 422 with the blocking reasons. Invalid input returns HTTP 400.

### Route a batch
`POST /orders/route-batch`

Body is a JSON array of order objects in the same shape as the single-order request. Dispatch order: express orders first, then heavier weight first within each priority. This gives urgent orders first access to scarce fleet resources; weight-descending is a simple deterministic tie-breaker.

### Assignments
- `GET /assignments`
- `GET /assignments/{order_id}`
- `DELETE /assignments/{order_id}` — cancel and release driver/truck.
- `POST /assignments/{order_id}/complete` — mark completed, add estimated trip hours to the driver's daily total, and release resources.

## Routing rules implemented

A candidate pair must satisfy all assignment hard constraints:

1. Truck source status is `available`; driver is `on_duty`; neither has another `ASSIGNED` order.
2. Weight and volume capacities are sufficient.
3. Temperature-controlled orders require a refrigerated truck.
4. Hazmat orders require both hazmat truck approval and driver certification.
5. Trucks with GVW above 7,500 kg require an HMV driver.
6. Driver and truck must share a depot.
7. Driver's current hours plus estimated trip must not exceed 9 hours.
8. Pickup must be within 100 km of depot.

Trip estimate: `(depot-to-pickup km + pickup-to-drop km) / 40 + 0.5 hours`. Haversine distance uses Earth radius 6,371 km and the depot coordinates from the supplied data dictionary.

## Scoring rule

Only candidates passing every hard rule are scored. Utilization is the larger of weight-capacity ratio and volume-capacity ratio (a practical indicator of how much of the truck's limiting capacity is being used); rating is normalized to 0–1.

- Express: `0.70 × normalized driver rating + 0.30 × utilization`
- Standard: `0.35 × normalized driver rating + 0.65 × utilization`

This gives express orders a stronger driver-quality preference while standard orders favour a better-sized truck and avoid wasting large vehicles. Ties are resolved by driver ID, then truck ID for repeatable results.

## Reliability and assumptions

- **Retry:** an existing `ASSIGNED` order ID returns its original assignment rather than reserving another pair. A reused terminal order ID returns an explanatory conflict/unroutable result; use a new ID for a new order.
- **Concurrency:** routing transactions use pessimistic write locks on the fleet rows and READ_COMMITTED isolation. Concurrent requests to the same database therefore wait for the active transaction to commit before checking/reserving fleet resources. For a horizontally scaled production deployment, also consider database constraints/locking at the resource level and load-test the strategy.
- **Batch:** express first, then descending weight. Results are returned in actual dispatch order, not original input order.
- **Bad input:** Bean Validation checks required fields, positive weight/volume, coordinate ranges and priority. Malformed JSON receives HTTP 400.
- **Source data:** drivers and trucks are loaded from CSV only when their respective tables are empty. Rows with malformed field counts/numeric values are skipped. Duplicate driver names are allowed because IDs are unique. The orders CSV has a duplicate `O0001` and a zero-weight row; it is retained as source data but not bulk-loaded. The API rejects zero weight/volume and requires callers to submit unique order IDs.
- **Restart:** MySQL stores fleet state and assignments across application restarts. To reset the demo state, clear the application tables and restart so the CSV fleet data can be loaded again.
- **Scope:** the supplied assignment does not define routing across depots or live road distance; this solution uses the specified straight-line distance and fixed depot coordinates.

## Tests

Run `mvn test` from the project directory, or right-click the project → **Run As → Maven test** in STS. Automated tests use an isolated in-memory H2 database configured under `src/test/resources`, so they do not require your local MySQL credentials. The unit tests exercise the routing constraints; integration tests cover health, invalid zero-weight input, batch routing, route retry/cancellation and delivery completion.

## Further improvements

- Add a comprehensive rule matrix test suite for every hard constraint.
- Use database row-level locking for multi-instance deployments.
- Add authentication, authorization, audit events and observability.
- Introduce configurable speed/handling assumptions and depot master data.
- Add pagination and stronger idempotency payload comparison.
