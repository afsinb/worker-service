# Worker Service - Sample Background Worker for Self-Healing Monitoring

A background worker service with intentional performance issues for testing self-healing system.

## Features

- Scheduled background job processing
- Prometheus metrics endpoint
- Structured logging
- Intentional issues:
  - Memory leak (grows every 5 seconds)
  - Slow job processing
  - Job failure tracking

## Running Locally

```bash
mvn clean package
java -jar target/worker-service-1.0.0.jar
```

## API Endpoints

- `GET /api/worker/health` - Health check
- `GET /api/worker/stats` - Statistics
- `GET /actuator/prometheus` - Prometheus metrics

## Self-Healing Configuration

```yaml
system:
  name: worker-service

metrics:
  endpoint: http://localhost:8082/actuator/prometheus

logs:
  location: logs/worker-service.log

thresholds:
  memory_percent: 80
  processing_time_ms: 1000
```

## Monitoring

The service will show increasing memory usage over time due to the intentional memory leak.
Self-healing system should detect this and restart the service.

```bash
curl http://localhost:8082/api/worker/health
curl http://localhost:8082/api/worker/stats
```
