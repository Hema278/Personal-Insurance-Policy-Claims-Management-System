const STAFF_ROLES = new Set(["ADMIN", "AGENT", "STAFF"]);

export function isStaffRole(role) {
  return typeof role === "string" && STAFF_ROLES.has(role.toUpperCase());
}
