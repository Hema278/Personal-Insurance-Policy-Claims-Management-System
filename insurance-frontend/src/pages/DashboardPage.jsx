import { useEffect, useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { fetchMyPolicies, fetchPolicies } from "../api/policyApi";
import { fetchClaims } from "../api/claimApi";
import { fetchPayoutsByClaimId } from "../api/payoutApi";
import { mapApiError } from "../api/httpClient";
import { useAuth } from "../app/AuthProvider";
import LoadingSpinner from "../components/LoadingSpinner";

function formatCountValue(value) {
  if (value === null || value === undefined) {
    return "Not available";
  }
  return value;
}

export default function DashboardPage() {
  const { authUser } = useAuth();
  const resolvedCustomerId = authUser?.role === "CUSTOMER"
    ? Number(authUser?.customer?.id || authUser?.username) || null
    : null;
  const customerName = authUser?.customer?.name || "Customer";
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState("");
  const [counts, setCounts] = useState({
    totalPolicies: null,
    totalClaims: null,
    approvedClaims: null,
    completedPayouts: null
  });

  useEffect(() => {
    let mounted = true;

    const loadDashboard = async () => {
      setLoading(true);
      setErrorMessage("");

      const nextCounts = {
        totalPolicies: null,
        totalClaims: null,
        approvedClaims: null,
        completedPayouts: null
      };

      try {
        const policies = authUser?.role === "CUSTOMER"
          ? await fetchMyPolicies()
          : await fetchPolicies();
        nextCounts.totalPolicies = Array.isArray(policies) ? policies.length : null;
      } catch {
        nextCounts.totalPolicies = null;
      }

      try {
        const claims = await fetchClaims(authUser, resolvedCustomerId);
        if (Array.isArray(claims)) {
          nextCounts.totalClaims = claims.length;
          nextCounts.approvedClaims = claims.filter((claim) => claim.status === "APPROVED").length;

          // Payout service currently provides lookup by claimId, so aggregate payouts from loaded claims.
          const approvedClaimIds = claims
            .filter((claim) => claim.status === "APPROVED")
            .map((claim) => claim.id)
            .filter(Boolean);

          if (approvedClaimIds.length > 0) {
            let payouts = [];
            for (const claimId of approvedClaimIds) {
              // eslint-disable-next-line no-await-in-loop
              const claimPayouts = await fetchPayoutsByClaimId(claimId);
              if (Array.isArray(claimPayouts)) {
                payouts = payouts.concat(claimPayouts);
              }
            }
            nextCounts.completedPayouts = payouts.filter((payout) => payout.payoutStatus === "SUCCESS").length;
          } else {
            nextCounts.completedPayouts = 0;
          }
        }
      } catch (error) {
        nextCounts.totalClaims = null;
        nextCounts.approvedClaims = null;
        nextCounts.completedPayouts = null;
        setErrorMessage(mapApiError(error));
      }

      if (mounted) {
        setCounts(nextCounts);
        setLoading(false);
      }
    };

    loadDashboard();

    return () => {
      mounted = false;
    };
  }, [authUser, resolvedCustomerId]);

  const cards = useMemo(
    () => [
      { title: "Total Policies", value: formatCountValue(counts.totalPolicies) },
      { title: "Total Claims", value: formatCountValue(counts.totalClaims) },
      { title: "Approved Claims", value: formatCountValue(counts.approvedClaims) },
      { title: "Completed Payouts", value: formatCountValue(counts.completedPayouts) }
    ],
    [counts]
  );

  if (loading) {
    return <LoadingSpinner label="Loading dashboard..." />;
  }

  return (
    <section>
      <div className="page-heading-row">
        <div>
          <h2>Dashboard</h2>
          {authUser?.role === "CUSTOMER" ? (
            <p>Welcome {customerName} (Customer ID: {resolvedCustomerId || "Not available"})</p>
          ) : (
            <p>Welcome {authUser?.username}. Role: {authUser?.role}</p>
          )}
          {authUser?.roleNote ? <p className="muted-text">{authUser.roleNote}</p> : null}
        </div>
      </div>

      {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}

      <div className="dashboard-grid">
        {cards.map((card) => (
          <article key={card.title} className="metric-card">
            <h3>{card.title}</h3>
            <p>{card.value}</p>
          </article>
        ))}
      </div>

      <div className="quick-actions">
        <Link to={authUser?.role === "CUSTOMER" ? "/policies/products" : "/policies"} className="btn btn-primary">
          {authUser?.role === "CUSTOMER" ? "Browse Products" : "View Policies"}
        </Link>
        <Link to="/claims" className="btn btn-primary">Submit Claim</Link>
        <Link to="/claims" className="btn btn-light">View Claims</Link>
        <Link to="/payouts" className="btn btn-light">View Payouts</Link>
      </div>
    </section>
  );
}
