# Local Kubernetes Runbook

The Kubernetes configuration is a local demonstration environment. It runs the complete platform on one cluster and does not require AWS or another cloud provider.

## What is included

- Deployments and ClusterIP Services for the transaction, market-data, analytics, and dashboard applications.
- StatefulSets and persistent-volume claims for PostgreSQL and single-node Kafka.
- Database initialization and deterministic demo seed data.
- A retrying Job that creates the two six-partition Kafka topics.
- Readiness/liveness probes and CPU/memory requests and limits for every workload.
- CPU-based HorizontalPodAutoscalers for transaction processing, analytics queries, and the dashboard.

The market-data service intentionally remains at one replica because each replica runs a scheduler; scaling it would duplicate simulated ticks without leader election.

## Prerequisites

- A local Kubernetes cluster, such as Kubernetes built into Docker Desktop.
- `kubectl` configured for that cluster.
- The four application images built in the same Docker image store used by the cluster.
- Metrics Server if live HPA metrics and scaling are required. The manifests can otherwise run while HPA metrics remain unavailable.

## Build and deploy

```bash
docker compose build transaction-service market-data-service analytics-service dashboard
./scripts/validate-kubernetes.sh
kubectl apply -k infrastructure/kubernetes/base
kubectl -n portfolio-platform wait --for=condition=ready pod --all --timeout=300s
kubectl -n portfolio-platform get pods,services,hpa
```

For a cluster with a separate image store, load or retag the four local images before applying the manifests. For example, Kind uses `kind load docker-image IMAGE_NAME`.

## Access from the host

The dashboard was built to call the APIs on host ports `8081`–`8083`. Run these port forwards in separate terminals:

```bash
kubectl -n portfolio-platform port-forward service/transaction-service 8081:8081
kubectl -n portfolio-platform port-forward service/market-data-service 8082:8082
kubectl -n portfolio-platform port-forward service/analytics-service 8083:8083
kubectl -n portfolio-platform port-forward service/dashboard 3000:3000
```

Then open `http://localhost:3000` and run `./scripts/smoke-test.sh`.

## Inspect autoscaling

```bash
kubectl -n portfolio-platform get hpa
kubectl -n portfolio-platform describe hpa analytics-service
kubectl -n portfolio-platform top pods
```

The HPAs scale from one replica up to four, six, or eight depending on the service. A 120-second scale-down stabilization window reduces replica churn after a burst.

## Remove the deployment

```bash
kubectl delete -k infrastructure/kubernetes/base
```

Deleting the StatefulSets does not necessarily delete their persistent-volume claims. Review `kubectl -n portfolio-platform get pvc` before deleting storage.

## Demo-only security note

The generated Kubernetes Secret contains the documented local credential `portfolio/portfolio`. It is intentionally suitable only for a local portfolio demonstration. A real deployment should inject credentials from an external secret manager and use managed PostgreSQL and Kafka.

