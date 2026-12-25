import { apiClients } from "./httpClient";

export async function fetchPolicyProducts() {
  const response = await apiClients.policy.get("/api/policies/products");
  return response.data;
}

export async function createPolicyQuote(payload) {
  const response = await apiClients.policy.post("/api/policies/quotes", payload);
  return response.data;
}

export async function purchasePolicyByQuote(payload) {
  const response = await apiClients.policy.post("/api/policies", payload);
  return response.data;
}

export async function fetchMyPolicies() {
  const response = await apiClients.policy.get("/api/policies/me");
  return response.data;
}

export async function fetchPolicies() {
  const response = await apiClients.policy.get("/api/policies");
  return response.data;
}

export async function fetchPolicyById(id) {
  const response = await apiClients.policy.get(`/api/policies/${id}`);
  return response.data;
}

export async function fetchPoliciesByCustomer(customerId) {
  const response = await apiClients.policy.get(`/api/policies/customer/${customerId}`);
  return response.data;
}

export async function createPolicy(payload) {
  const response = await apiClients.policy.post("/api/policies/legacy", payload);
  return response.data;
}

export async function updatePolicy(id, payload) {
  const response = await apiClients.policy.put(`/api/policies/${id}`, payload);
  return response.data;
}

export async function deletePolicy(id) {
  await apiClients.policy.delete(`/api/policies/${id}`);
}
