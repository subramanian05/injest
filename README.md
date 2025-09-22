# injest

A Spring Boot service (Gradle) that bulk-upserts vessel records from Oracle into AWS OpenSearch using HTTPS basic auth and an asynchronous BulkProcessor.

## Prerequisites
- JDK 21+ (project uses Java toolchain 21 for Spring Boot 3.3.x compatibility)
- Gradle (wrapper included once you run `./gradlew`)
- OpenSearch domain endpoint and master username/password

## Configure
Edit `src/main/resources/application.yml`:

```
opensearch:
  host: "your-domain.us-east-1.es.amazonaws.com"
  port: 443
  scheme: https
  username: "MASTER_USERNAME"
  password: "MASTER_PASSWORD"
```

## Build
```
./gradlew build -x test
```

## Components
- `com.example.injest.config.OpenSearchConfig` — RestHighLevelClient with basic auth, gzip; `BulkProcessor` with retries
- `com.example.injest.service.VesselIndexWriter` — transforms Oracle columns to a flat document, computes id and version, and enqueues upserts/deletes

### Document ID strategy
- Prefer `MMSI_NBR`; fallback `IMO_NBR`; fallback `CALL_SIGN_NBR`.

### External version
- Uses `DTTM_UTC_NBR` (seconds) × 1000, else `ETL_DTTM` epoch millis to avoid stale overwrites.

### Geo
- Builds `position` `{lat, lon}` from `LATUD_MEAS` and `LNGTUD_MEAS`.

## Usage example (wire from your updater)
```java
@Autowired VesselIndexWriter writer;

List<Map<String, Object>> changedRows = fetchChangedFromOracle();
writer.upsertRows(changedRows);
```

For deletes when you detect them:
```java
writer.deleteById("mmsi:123456789");
```

## Index mapping
Create an index (or template) with appropriate field types (numbers, dates with `epoch_millis`, `geo_point` for `position`). Point alias `vessels-write` to the current write index.
