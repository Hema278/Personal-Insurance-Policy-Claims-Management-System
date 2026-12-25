import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import {
  createPolicy,
  deletePolicy,
  fetchPolicies,
  fetchPolicyById,
  updatePolicy
} from "../api/policyApi";
import { mapApiError } from "../api/httpClient";
import { useAuth } from "../app/AuthProvider";
import { isStaffRole } from "../app/roleUtils";
import LoadingSpinner from "../components/LoadingSpinner";

const EMPTY_POLICY = {
  customerId: "",
  policyNumber: "",
  policyType: "",
  premiumAmount: "",
  startDate: "",
  endDate: "",
  status: "ACTIVE"
};

export default function PoliciesPage() {
  const { authUser } = useAuth();
  const canEdit = isStaffRole(authUser?.role);

  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [policies, setPolicies] = useState([]);
  const [selectedPolicy, setSelectedPolicy] = useState(null);
  const [formData, setFormData] = useState(EMPTY_POLICY);

  const loadPolicies = async () => {
    setLoading(true);
    setErrorMessage("");
    try {
      const data = await fetchPolicies();
      setPolicies(Array.isArray(data) ? data : []);
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadPolicies();
  }, []);

  const onInputChange = (event) => {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const clearForm = () => {
    setFormData(EMPTY_POLICY);
    setSelectedPolicy(null);
  };

  const onCreate = async (event) => {
    event.preventDefault();
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");

    try {
      const payload = {
        customerId: Number(formData.customerId),
        policyNumber: formData.policyNumber,
        policyType: formData.policyType,
        premiumAmount: Number(formData.premiumAmount),
        startDate: formData.startDate,
        endDate: formData.endDate,
        status: formData.status
      };

      await createPolicy(payload);
      setSuccessMessage("Policy created successfully.");
      clearForm();
      await loadPolicies();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onViewDetails = async (id) => {
    setErrorMessage("");
    try {
      const policy = await fetchPolicyById(id);
      setSelectedPolicy(policy);
      setFormData({
        customerId: policy.customerId || "",
        policyNumber: policy.policyNumber || "",
        policyType: policy.policyType || "",
        premiumAmount: policy.premiumAmount || "",
        startDate: policy.startDate || "",
        endDate: policy.endDate || "",
        status: policy.status || "ACTIVE"
      });
    } catch (error) {
      setErrorMessage(mapApiError(error));
    }
  };

  const onUpdate = async () => {
    if (!selectedPolicy?.id) return;

    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");

    try {
      const payload = {
        customerId: Number(formData.customerId),
        policyNumber: formData.policyNumber,
        policyType: formData.policyType,
        premiumAmount: Number(formData.premiumAmount),
        startDate: formData.startDate,
        endDate: formData.endDate,
        status: formData.status
      };

      await updatePolicy(selectedPolicy.id, payload);
      setSuccessMessage("Policy updated successfully.");
      await loadPolicies();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onDelete = async (id) => {
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");

    try {
      await deletePolicy(id);
      setSuccessMessage("Policy cancelled successfully.");
      if (selectedPolicy?.id === id) {
        clearForm();
      }
      await loadPolicies();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) {
    return <LoadingSpinner label="Loading policies..." />;
  }

  if (!canEdit) {
    return (
      <section>
        <h2>Policies</h2>
        <p className="muted-text">Use the customer policy flow to browse products, generate a quote, and purchase.</p>
        <div className="quick-actions">
          <Link to="/policies/products" className="btn btn-primary">Insurance Products</Link>
          <Link to="/policies/quote" className="btn btn-light">Get Quote</Link>
          <Link to="/policies/my" className="btn btn-light">My Policies</Link>
        </div>
      </section>
    );
  }

  return (
    <section>
      <h2>Policies</h2>

      {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}
      {successMessage ? <div className="alert alert-success">{successMessage}</div> : null}

      <div className="panel">
        <h3>{selectedPolicy ? `Policy #${selectedPolicy.id}` : "Create Policy"}</h3>
        <form className="basic-form" onSubmit={onCreate}>
          <label htmlFor="policy-customer-id">Customer ID</label>
          <input id="policy-customer-id" name="customerId" value={formData.customerId} onChange={onInputChange} required />

          <label htmlFor="policy-number">Policy Number</label>
          <input id="policy-number" name="policyNumber" value={formData.policyNumber} onChange={onInputChange} required />

          <label htmlFor="policy-type">Policy Type</label>
          <input id="policy-type" name="policyType" value={formData.policyType} onChange={onInputChange} required />

          <label htmlFor="policy-premium-amount">Premium Amount</label>
          <input id="policy-premium-amount" name="premiumAmount" type="number" step="0.01" value={formData.premiumAmount} onChange={onInputChange} required />

          <label htmlFor="policy-start-date">Start Date</label>
          <input id="policy-start-date" name="startDate" type="date" value={formData.startDate} onChange={onInputChange} required />

          <label htmlFor="policy-end-date">End Date</label>
          <input id="policy-end-date" name="endDate" type="date" value={formData.endDate} onChange={onInputChange} required />

          <label htmlFor="policy-status">Status</label>
          <input id="policy-status" name="status" value={formData.status} onChange={onInputChange} required />

          <div className="form-actions">
            {canEdit ? (
              <>
                <button type="submit" className="btn btn-primary" disabled={submitting || !!selectedPolicy}>
                  Create
                </button>
                <button type="button" className="btn btn-light" onClick={onUpdate} disabled={submitting || !selectedPolicy}>
                  Renew / Update
                </button>
                <button type="button" className="btn btn-light" onClick={clearForm} disabled={submitting}>
                  Reset
                </button>
              </>
            ) : (
              <p className="muted-text">Create/renew/cancel actions are hidden because role is not staff.</p>
            )}
          </div>
        </form>
      </div>

      <div className="panel">
        <h3>Policy List</h3>
        {policies.length === 0 ? (
          <p className="muted-text">No policies available.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Policy ID</th>
                  <th>Policy Number</th>
                  <th>Customer ID</th>
                  <th>Policy Type</th>
                  <th>Premium Amount</th>
                  <th>Start Date</th>
                  <th>End Date</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {policies.map((policy) => (
                  <tr key={policy.id}>
                    <td>{policy.id}</td>
                    <td>{policy.policyNumber}</td>
                    <td>{policy.customerId}</td>
                    <td>{policy.policyType}</td>
                    <td>{policy.premiumAmount}</td>
                    <td>{policy.startDate}</td>
                    <td>{policy.endDate}</td>
                    <td>{policy.status}</td>
                    <td>
                      <div className="row-actions">
                        <button type="button" className="btn btn-light" onClick={() => onViewDetails(policy.id)}>
                          View
                        </button>
                        {canEdit ? (
                          <button
                            type="button"
                            className="btn btn-light"
                            onClick={() => onDelete(policy.id)}
                            disabled={submitting}
                          >
                            Cancel
                          </button>
                        ) : null}
                      </div>
                    </td>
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
