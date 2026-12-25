import { apiClients, buildBasicAuthHeader } from "./httpClient";

function extractBackendMessage(error) {
  const data = error?.response?.data;
  if (!data) return "";
  if (typeof data === "string") return data;
  return data.message || data.error || "";
}

function parseRole(authorities) {
  if (!Array.isArray(authorities) || authorities.length === 0) {
    return "UNKNOWN";
  }

  const firstRole = authorities.find((authority) => typeof authority === "string" && authority.startsWith("ROLE_"));
  if (!firstRole) {
    return "UNKNOWN";
  }

  return firstRole.replace("ROLE_", "");
}

async function validateBasicCredentials(username, password) {
  const headers = {
    Authorization: buildBasicAuthHeader(username, password)
  };

  // Customer usernames are numeric IDs
  const isCustomer = /^\d+$/.test(username.trim());

  if (isCustomer) {

    const response = await apiClients.auth.get(
      "/api/customers/me",
      { headers }
    );

    const customer = response.data;

    return {
      username: String(customer.id),
      password,
      role: "CUSTOMER",
      authorities: ["ROLE_CUSTOMER"],
      claimsRoleHeader: "CUSTOMER",
      customer
    };
  }

  // Admin and Agent authentication
  const response = await apiClients.auth.get(
    "/api/auth/me",
    { headers }
  );

  const backendUsername = response?.data?.username;
  const authorities = response?.data?.authorities;
  const role = parseRole(authorities);

  return {
    username: backendUsername || username,
    password,
    role,
    authorities,
    claimsRoleHeader: role
  };
}

export async function loginWithBasicAuth(username, password) {
  try {
    return await validateBasicCredentials(username, password);
  } catch (error) {
    const status = error?.response?.status;
    if (status === 401) {
      throw new Error("Invalid username or password.");
    }

    if (status === 403) {
      throw new Error("Access denied.");
    }

    if (!error.response) {
      throw new Error("Unable to connect to backend.");
    }

    const backendMessage = extractBackendMessage(error);
    throw new Error(backendMessage || "Unable to validate login with backend.");
  }
}
