import axios from "axios";

const API_BASES = {
  auth: import.meta.env.VITE_AUTH_API_URL || "/auth-api",
  policy: import.meta.env.VITE_POLICY_API_URL || "/policy-api",
  claims: import.meta.env.VITE_CLAIMS_API_URL || "/claims-api",
  payout: import.meta.env.VITE_PAYOUT_API_URL || "/payout-api",
  document: import.meta.env.VITE_DOCUMENT_API_URL || "/document-api"
};

let getAuthState = () => null;

export function setAuthStateGetter(getterFn) {
  getAuthState = getterFn;
}

export function buildBasicAuthHeader(username, password) {
  return `Basic ${window.btoa(`${username}:${password}`)}`;
}

function createApiClient(baseURL) {
  const client = axios.create({
    baseURL,
    timeout: 15000
  });

  client.interceptors.request.use((config) => {
    const authState = getAuthState();
    if (authState?.username && authState?.password) {
      config.headers.Authorization = buildBasicAuthHeader(authState.username, authState.password);
    }
    return config;
  });

  return client;
}

export const apiClients = {
  auth: createApiClient(API_BASES.auth),
  policy: createApiClient(API_BASES.policy),
  claims: createApiClient(API_BASES.claims),
  payout: createApiClient(API_BASES.payout),
  document: createApiClient(API_BASES.document)
};

export function mapApiError(error) {
  if (!error.response) {
    return "Unable to connect to backend.";
  }

  const status = error.response.status;
  if (status === 400) return "Bad request. Please review input values.";
  if (status === 401) return "Invalid username or password.";
  if (status === 403) return "Access denied.";
  if (status === 404) return "Requested data not found.";
  if (status === 409) return "Conflict detected while processing request.";
  if (status === 502) return "A downstream service call failed. Please verify related services are running.";
  if (status === 503) return "Service unavailable. Please try again later.";
  if (status >= 500) return "Server error occurred. Please try again.";

  return "Request failed.";
}
