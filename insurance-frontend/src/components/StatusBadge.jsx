const STATUS_CLASS_MAP = {
  SUBMITTED: "status-submitted",
  UNDER_REVIEW: "status-under-review",
  APPROVED: "status-approved",
  REJECTED: "status-rejected",
  CLOSED: "status-closed",
  INITIATED: "status-initiated",
  PROCESSING: "status-processing",
  SUCCESS: "status-success",
  FAILED: "status-failed"
};

export default function StatusBadge({ status }) {
  const normalized = (status || "UNKNOWN").toString().toUpperCase();
  const className = STATUS_CLASS_MAP[normalized] || "status-default";

  return <span className={`status-badge ${className}`}>{normalized}</span>;
}
