#!/bin/sh
set -eu

project_root="$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)"
rendered="$(mktemp)"
trap 'rm -f "$rendered"' EXIT

cmp "$project_root/database/migrations/001_initial_schema.sql" \
  "$project_root/infrastructure/kubernetes/base/migrations/001_initial_schema.sql"
cmp "$project_root/database/migrations/002_demo_seed.sql" \
  "$project_root/infrastructure/kubernetes/base/migrations/002_demo_seed.sql"

kubectl kustomize "$project_root/infrastructure/kubernetes/base" >"$rendered"

ruby -ryaml - "$rendered" <<'RUBY'
documents = YAML.load_stream(File.read(ARGV.fetch(0))).compact
raise "expected Kubernetes resources" if documents.length < 15

deployments = documents.select { |document| document["kind"] == "Deployment" }
hpas = documents.select { |document| document["kind"] == "HorizontalPodAutoscaler" }
stateful_sets = documents.select { |document| document["kind"] == "StatefulSet" }

expected_deployments = %w[transaction-service market-data-service analytics-service dashboard]
actual_deployments = deployments.map { |document| document.dig("metadata", "name") }.sort
raise "deployment set mismatch: #{actual_deployments}" unless actual_deployments == expected_deployments.sort
raise "expected PostgreSQL and Kafka StatefulSets" unless stateful_sets.length == 2
raise "expected three autoscalers" unless hpas.length == 3

deployments.each do |deployment|
  container = deployment.dig("spec", "template", "spec", "containers", 0)
  name = deployment.dig("metadata", "name")
  raise "#{name} is missing readinessProbe" unless container["readinessProbe"]
  raise "#{name} is missing livenessProbe" unless container["livenessProbe"]
  raise "#{name} is missing CPU request" unless container.dig("resources", "requests", "cpu")
  raise "#{name} is missing memory limit" unless container.dig("resources", "limits", "memory")
end

puts "Kubernetes validation passed: #{documents.length} rendered resources, #{deployments.length} deployments, #{hpas.length} HPAs."
RUBY

if command -v kubeconform >/dev/null 2>&1; then
  kubeconform -strict -summary "$rendered"
fi

