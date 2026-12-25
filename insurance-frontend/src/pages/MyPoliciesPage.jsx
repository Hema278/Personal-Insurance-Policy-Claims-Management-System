import { useEffect, useState } from "react";
import { fetchMyPolicies } from "../api/policyApi";
import { mapApiError } from "../api/httpClient";
import LoadingSpinner from "../components/LoadingSpinner";

export default function MyPoliciesPage() {
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState("");
  const [policies, setPolicies] = useState([]);

  useEffect(() => {
    const loadMyPolicies = async () => {
      setLoading(true);
      setErrorMessage("");

      try {
        const data = await fetchMyPolicies();
        setPolicies(Array.isArray(data) ? data : []);
      } catch (error) {
        setErrorMessage(mapApiError(error));
      } finally {
        setLoading(false);
      }
    };

    loadMyPolicies();
  }, []);

  if (loading) {
    return <LoadingSpinner label="Loading your policies..." />;
  }

  return (
    <section>
      <h2>My Policies</h2>
      <p className="muted-text">Policies visible here are restricted to the authenticated customer.</p>

      {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}

      <div className="panel">
        {policies.length === 0 ? (
          <p className="muted-text">No policies available.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Policy Number</th>
                  <th>Type</th>
                  <th>Premium</th>
                  <th>Start Date</th>
                  <th>End Date</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {policies.map((policy) => (
                  <tr key={policy.id || policy.policyNumber}>
                    <td>{policy.policyNumber}</td>
                    <td>{policy.policyType}</td>
                    <td>{policy.premiumAmount}</td>
                    <td>{policy.startDate}</td>
                    <td>{policy.endDate}</td>
                    <td>{policy.status}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}
