import { apiClients } from "./httpClient";

function claimsHeaders(authUser, customerId) {
  const headers = {
    "X-User-Role": authUser?.role || "CUSTOMER"
  };

  if (customerId) {
    headers["X-User-Customer-Id"] = customerId;
  }

  return headers;
}

export async function submitClaim(payload, authUser, customerId) {
  const response = await apiClients.claims.post("/api/claims", payload, {
    headers: claimsHeaders(authUser, customerId)
  });
  return response.data;
}

export async function fetchClaims(authUser, customerId) {
  const headers = claimsHeaders(authUser, customerId);

  if (authUser?.role === "CUSTOMER") {
    if (!customerId) {
      throw new Error("Customer ID is not available for this session.");
    }

    const response = await apiClients.claims.get(`/api/claims/customer/${customerId}`, {
      headers
    });
    return response.data;
  }

  const response = await apiClients.claims.get("/api/claims", { headers });
  return response.data;
}

export async function fetchClaimById(id) {
  const response = await apiClients.claims.get(`/api/claims/${id}`);
  return response.data;
}

export async function trackClaimStatus(id) {
  const response = await apiClients.claims.get(`/api/claims/${id}/status`);
  return response.data;
}

export async function updateClaimStatus(id, status, authUser) {
  const response = await apiClients.claims.patch(
    `/api/claims/${id}/status`,
    { status },
    { headers: claimsHeaders(authUser) }
  );
  return response.data;
}

export async function uploadClaimDocument(claimId, file, category, authUser, customerId) {
  const formData = new FormData();
  formData.append("file", file);
  formData.append("category", category);

  const response = await apiClients.claims.post(`/api/claims/${claimId}/documents`, formData, {
    headers: claimsHeaders(authUser, customerId)
  });
  return response.data;
}

export async function fetchClaimDocuments(claimId, authUser, customerId) {
  const response = await apiClients.claims.get(`/api/claims/${claimId}/documents`, {
    headers: claimsHeaders(authUser, customerId)
  });
  return response.data;
}

export async function downloadClaimDocument(claimId, documentId, authUser, customerId) {
  const response = await apiClients.claims.get(
    `/api/claims/${claimId}/documents/${documentId}/download`,
    {
      headers: claimsHeaders(authUser, customerId),
      responseType: "blob"
    }
  );

  const contentDisposition = response.headers["content-disposition"] || "";
  const fallbackName = `claim-${claimId}-document-${documentId}`;
  const fileNameMatch = contentDisposition.match(/filename\*=UTF-8''([^;]+)|filename=\"?([^\";]+)\"?/i);
  const resolvedName = decodeURIComponent(fileNameMatch?.[1] || fileNameMatch?.[2] || fallbackName);

  return {
    blob: response.data,
    fileName: resolvedName,
    contentType: response.headers["content-type"] || "application/octet-stream"
  };
}

export async function assessClaim(claimId, payload, authUser) {
  const response = await apiClients.claims.post(`/api/claims/${claimId}/assessment`, payload, {
    headers: claimsHeaders(authUser)
  });
  return response.data;
}

export async function decideClaim(claimId, payload, authUser) {
  const response = await apiClients.claims.post(`/api/claims/${claimId}/decision`, payload, {
    headers: claimsHeaders(authUser)
  });
  return response.data;
}

export async function createClaimPayout(claimId, payload, authUser) {
  const response = await apiClients.claims.post(`/api/claims/${claimId}/payouts`, payload, {
    headers: claimsHeaders(authUser)
  });
  return response.data;
}
