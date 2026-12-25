import { apiClients } from "./httpClient";

export async function createPayout(payload) {
  const response = await apiClients.payout.post("/api/payouts", payload);
  return response.data;
}

export async function fetchPayoutById(id) {
  const response = await apiClients.payout.get(`/api/payouts/${id}`);
  return response.data;
}

export async function fetchPayoutByReference(payoutReference) {
  const response = await apiClients.payout.get(`/api/payouts/reference/${payoutReference}`);
  return response.data;
}

export async function fetchPayoutsByClaimId(claimId) {
  const response = await apiClients.payout.get(`/api/payouts/claim/${claimId}`);
  return response.data;
}

export async function fetchPayoutStatus(id) {
  const response = await apiClients.payout.get(`/api/payouts/${id}/status`);
  return response.data;
}
