import { useState } from "react";
import {
  createPayout,
  fetchPayoutById,
  fetchPayoutByReference,
  fetchPayoutsByClaimId,
  fetchPayoutStatus
} from "../api/payoutApi";
import { mapApiError } from "../api/httpClient";
import { useAuth } from "../app/AuthProvider";
import { isStaffRole } from "../app/roleUtils";
import StatusBadge from "../components/StatusBadge";

const EMPTY_PAYOUT = {
  claimId: "",
  payoutAmount: "",
  currency: "INR",
  paymentMethod: "BANK_TRANSFER",
  paymentDestinationReference: ""
};

export default function PayoutsPage() {
  const { authUser } = useAuth();
  const isStaff = isStaffRole(authUser?.role);

  const [formData, setFormData] = useState(EMPTY_PAYOUT);
  const [payouts, setPayouts] = useState([]);
  const [selectedStatus, setSelectedStatus] = useState(null);
  const [loading, setLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [lookupClaimId, setLookupClaimId] = useState("");
  const [lookupPayoutId, setLookupPayoutId] = useState("");
  const [lookupReference, setLookupReference] = useState("");

  const onInputChange = (event) => {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const onCreatePayout = async (event) => {
    event.preventDefault();
    setLoading(true);
    setErrorMessage("");
    setSuccessMessage("");

    try {
      const payload = {
        claimId: Number(formData.claimId),
        payoutAmount: Number(formData.payoutAmount),
        currency: formData.currency,
        paymentMethod: formData.paymentMethod,
        paymentDestinationReference: formData.paymentDestinationReference
      };

      const created = await createPayout(payload);
      setPayouts((prev) => [created, ...prev]);
      setSuccessMessage("Payout initiated successfully.");
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setLoading(false);
    }
  };

  const onFindByClaim = async () => {
    if (!lookupClaimId) return;
    setLoading(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      const data = await fetchPayoutsByClaimId(Number(lookupClaimId));
      setPayouts(Array.isArray(data) ? data : []);
      setSelectedStatus(null);
    } catch (error) {
      setErrorMessage(mapApiError(error));
      setPayouts([]);
    } finally {
      setLoading(false);
    }
  };

  const onFindById = async () => {
    if (!lookupPayoutId) return;
    setLoading(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      const payout = await fetchPayoutById(Number(lookupPayoutId));
      setPayouts(payout ? [payout] : []);
      setSelectedStatus(null);
    } catch (error) {
      setErrorMessage(mapApiError(error));
      setPayouts([]);
    } finally {
      setLoading(false);
    }
  };

  const onFindByReference = async () => {
    if (!lookupReference) return;
    setLoading(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      const payout = await fetchPayoutByReference(lookupReference.trim());
      setPayouts(payout ? [payout] : []);
      setSelectedStatus(null);
    } catch (error) {
      setErrorMessage(mapApiError(error));
      setPayouts([]);
    } finally {
      setLoading(false);
    }
  };

  const onLoadStatus = async (payoutId) => {
    setLoading(true);
    setErrorMessage("");
    try {
      const status = await fetchPayoutStatus(payoutId);
      setSelectedStatus(status);
    } catch (error) {
      setErrorMessage(mapApiError(error));
      setSelectedStatus(null);
    } finally {
      setLoading(false);
    }
  };

  return (
    <section>
      <h2>Payouts</h2>
      {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}
      {successMessage ? <div className="alert alert-success">{successMessage}</div> : null}

      <div className="panel">
        <h3>Payout Search</h3>
        <div className="search-grid">
          <div>
            <label htmlFor="lookup-claim-id">By Claim ID</label>
            <div className="inline-actions">
              <input id="lookup-claim-id" value={lookupClaimId} onChange={(e) => setLookupClaimId(e.target.value)} />
              <button type="button" className="btn btn-light" onClick={onFindByClaim} disabled={loading}>
                Search
              </button>
            </div>
          </div>

          <div>
            <label htmlFor="lookup-payout-id">By Payout ID</label>
            <div className="inline-actions">
              <input id="lookup-payout-id" value={lookupPayoutId} onChange={(e) => setLookupPayoutId(e.target.value)} />
              <button type="button" className="btn btn-light" onClick={onFindById} disabled={loading}>
                Search
              </button>
            </div>
          </div>

          <div>
            <label htmlFor="lookup-reference">By Payout Reference</label>
            <div className="inline-actions">
              <input id="lookup-reference" value={lookupReference} onChange={(e) => setLookupReference(e.target.value)} />
              <button type="button" className="btn btn-light" onClick={onFindByReference} disabled={loading}>
                Search
              </button>
            </div>
          </div>
        </div>
      </div>

      <div className="panel">
        <h3>Initiate Payout</h3>
        <form className="basic-form" onSubmit={onCreatePayout}>
          <label htmlFor="payout-claim-id">Claim ID</label>
          <input id="payout-claim-id" name="claimId" value={formData.claimId} onChange={onInputChange} required />

          <label htmlFor="payout-amount">Payout Amount</label>
          <input id="payout-amount" name="payoutAmount" type="number" step="0.01" value={formData.payoutAmount} onChange={onInputChange} required />

          <label htmlFor="payout-currency">Currency</label>
          <input id="payout-currency" name="currency" value={formData.currency} onChange={onInputChange} maxLength={3} required />

          <label htmlFor="payout-method">Payment Method</label>
          <input id="payout-method" name="paymentMethod" value={formData.paymentMethod} onChange={onInputChange} required />

          <label htmlFor="payout-destination">Payment Destination Reference</label>
          <input
            id="payout-destination"
            name="paymentDestinationReference"
            value={formData.paymentDestinationReference}
            onChange={onInputChange}
            required
          />

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={loading || !isStaff}>
              Initiate Payout
            </button>
            {!isStaff ? <span className="muted-text">Only staff users can initiate payouts.</span> : null}
          </div>
        </form>
      </div>

      <div className="panel">
        <h3>Payout Results</h3>
        {loading ? <p className="muted-text">Loading...</p> : null}

        {payouts.length === 0 ? (
          <p className="muted-text">No payout data loaded.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Payout ID</th>
                  <th>Payout Reference</th>
                  <th>Claim ID</th>
                  <th>Customer ID</th>
                  <th>Approved Amount</th>
                  <th>Payout Amount</th>
                  <th>Status</th>
                  <th>Transaction Reference</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {payouts.map((payout) => (
                  <tr key={payout.id || payout.payoutReference}>
                    <td>{payout.id}</td>
                    <td>{payout.payoutReference}</td>
                    <td>{payout.claimId}</td>
                    <td>{payout.customerId}</td>
                    <td>{payout.approvedAmount}</td>
                    <td>{payout.payoutAmount}</td>
                    <td><StatusBadge status={payout.payoutStatus} /></td>
                    <td>{payout.transactionReference || "-"}</td>
                    <td>
                      <button type="button" className="btn btn-light" onClick={() => onLoadStatus(payout.id)}>
                        Refresh Status
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {selectedStatus ? (
          <div className="status-box">
            <p>
              Current status for {selectedStatus.payoutReference}: <StatusBadge status={selectedStatus.payoutStatus} />
            </p>
            <p>Transaction Ref: {selectedStatus.transactionReference || "Not available"}</p>
            <p>Failure Reason: {selectedStatus.failureReason || "Not available"}</p>
            <p>Processed At: {selectedStatus.processedAt || "Not available"}</p>
          </div>
        ) : null}
      </div>
    </section>
  );
}
