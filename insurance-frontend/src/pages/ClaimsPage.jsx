import { useEffect, useMemo, useState } from "react";
import {
  assessClaim,
  createClaimPayout,
  decideClaim,
  downloadClaimDocument,
  fetchClaimDocuments,
  fetchClaims,
  submitClaim,
  updateClaimStatus,
  uploadClaimDocument
} from "../api/claimApi";
import { mapApiError } from "../api/httpClient";
import { useAuth } from "../app/AuthProvider";
import { isStaffRole } from "../app/roleUtils";
import LoadingSpinner from "../components/LoadingSpinner";
import StatusBadge from "../components/StatusBadge";

const EMPTY_CLAIM = {
  customerId: "",
  policyId: "",
  description: "",
  claimAmount: "",
  incidentDate: ""
};

export default function ClaimsPage() {
  const { authUser } = useAuth();
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [claims, setClaims] = useState([]);
  const [selectedDocumentsClaimId, setSelectedDocumentsClaimId] = useState(null);
  const [claimDocuments, setClaimDocuments] = useState([]);
  const [formData, setFormData] = useState(EMPTY_CLAIM);
  const [documentData, setDocumentData] = useState({ claimId: "", category: "CLAIM_PROOF", file: null });
  const [assessmentData, setAssessmentData] = useState({ claimId: "", notes: "", recommendedSettlementAmount: "" });
  const [decisionData, setDecisionData] = useState({ claimId: "", decision: "APPROVED", reason: "", approvedAmount: "" });
  const [payoutData, setPayoutData] = useState({ claimId: "", payoutAmount: "", currency: "INR", paymentMethod: "BANK_TRANSFER", paymentDestinationReference: "" });

  const isStaff = isStaffRole(authUser?.role);
  const resolvedCustomerId = useMemo(() => {
    if (authUser?.customer?.id) return Number(authUser.customer.id);
    if (authUser?.username && /^\d+$/.test(authUser.username)) return Number(authUser.username);
    return null;
  }, [authUser]);

  const loadClaims = async () => {
    setLoading(true);
    setErrorMessage("");

    try {
      const customerIdForCustomerRole = authUser?.role === "CUSTOMER" ? resolvedCustomerId : null;
      const data = await fetchClaims(authUser, customerIdForCustomerRole);
      setClaims(Array.isArray(data) ? data : []);
    } catch (error) {
      setErrorMessage(error.message || mapApiError(error));
      setClaims([]);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadClaims();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [authUser, resolvedCustomerId]);

  const onInputChange = (event) => {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const onSubmitClaim = async (event) => {
    event.preventDefault();
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");

    try {
      const payload = {
        customerId: authUser?.role === "CUSTOMER" ? resolvedCustomerId : Number(formData.customerId),
        policyId: Number(formData.policyId),
        description: formData.description,
        claimAmount: Number(formData.claimAmount),
        incidentDate: formData.incidentDate
      };

      await submitClaim(payload, authUser, resolvedCustomerId);
      setSuccessMessage("Claim submitted successfully.");
      setFormData((prev) => ({ ...prev, policyId: "", description: "", claimAmount: "", incidentDate: "" }));
      await loadClaims();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onUpdateStatus = async (claimId, status) => {
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");

    try {
      await updateClaimStatus(claimId, status, authUser);
      setSuccessMessage(`Claim status updated to ${status}.`);
      await loadClaims();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onDocumentFieldChange = (event) => {
    const { name, value } = event.target;
    setDocumentData((prev) => ({ ...prev, [name]: value }));
  };

  const onUploadDocument = async (event) => {
    event.preventDefault();
    if (!documentData.file) {
      setErrorMessage("Please choose a file to upload.");
      return;
    }

    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      await uploadClaimDocument(
        Number(documentData.claimId),
        documentData.file,
        documentData.category,
        authUser,
        resolvedCustomerId
      );
      setSuccessMessage("Document uploaded successfully.");
      setDocumentData((prev) => ({ ...prev, file: null }));
      await loadClaims();
      await onLoadClaimDocuments(Number(documentData.claimId));
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onLoadClaimDocuments = async (claimId) => {
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      const customerIdForCustomerRole = authUser?.role === "CUSTOMER" ? resolvedCustomerId : null;
      const documents = await fetchClaimDocuments(claimId, authUser, customerIdForCustomerRole);
      setSelectedDocumentsClaimId(claimId);
      setClaimDocuments(Array.isArray(documents) ? documents : []);
    } catch (error) {
      setErrorMessage(mapApiError(error));
      setClaimDocuments([]);
    } finally {
      setSubmitting(false);
    }
  };

  const onDownloadClaimDocument = async (claimId, documentId) => {
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      const customerIdForCustomerRole = authUser?.role === "CUSTOMER" ? resolvedCustomerId : null;
      const file = await downloadClaimDocument(claimId, documentId, authUser, customerIdForCustomerRole);

      const blobUrl = window.URL.createObjectURL(new Blob([file.blob], { type: file.contentType }));
      const link = window.document.createElement("a");
      link.href = blobUrl;
      link.download = file.fileName;
      window.document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(blobUrl);

      setSuccessMessage("Document downloaded successfully.");
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onAssessClaim = async (event) => {
    event.preventDefault();
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      await assessClaim(Number(assessmentData.claimId), {
        notes: assessmentData.notes,
        recommendedSettlementAmount: Number(assessmentData.recommendedSettlementAmount)
      }, authUser);
      setSuccessMessage("Claim assessed successfully.");
      await loadClaims();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onDecideClaim = async (event) => {
    event.preventDefault();
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      await decideClaim(Number(decisionData.claimId), {
        decision: decisionData.decision,
        reason: decisionData.reason,
        approvedAmount: Number(decisionData.approvedAmount)
      }, authUser);
      setSuccessMessage("Claim decision saved successfully.");
      await loadClaims();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onCreatePayout = async (event) => {
    event.preventDefault();
    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");
    try {
      await createClaimPayout(Number(payoutData.claimId), {
        payoutAmount: Number(payoutData.payoutAmount),
        currency: payoutData.currency,
        paymentMethod: payoutData.paymentMethod,
        paymentDestinationReference: payoutData.paymentDestinationReference
      }, authUser);
      setSuccessMessage("Payout initiated from claim workflow.");
      await loadClaims();
    } catch (error) {
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const sortedClaims = useMemo(
    () => [...claims].sort((a, b) => (b.id || 0) - (a.id || 0)),
    [claims]
  );

  if (loading) {
    return <LoadingSpinner label="Loading claims..." />;
  }

  return (
    <section>
      <h2>Claims</h2>
      {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}
      {successMessage ? <div className="alert alert-success">{successMessage}</div> : null}

      <div className="panel">
        <h3>Submit New Claim</h3>
        <form className="basic-form" onSubmit={onSubmitClaim}>
          <label htmlFor="claim-customer-id">Customer ID</label>
          <input
            id="claim-customer-id"
            name="customerId"
            value={authUser?.role === "CUSTOMER" ? (resolvedCustomerId || "") : formData.customerId}
            onChange={onInputChange}
            disabled={authUser?.role === "CUSTOMER"}
            required
          />

          <label htmlFor="claim-policy-id">Policy ID</label>
          <input id="claim-policy-id" name="policyId" value={formData.policyId} onChange={onInputChange} required />

          <label htmlFor="claim-incident-date">Incident Date</label>
          <input
            id="claim-incident-date"
            name="incidentDate"
            type="date"
            value={formData.incidentDate}
            onChange={onInputChange}
            required
          />

          <label htmlFor="claim-description">Description</label>
          <textarea
            id="claim-description"
            name="description"
            value={formData.description}
            onChange={onInputChange}
            required
            rows={3}
          />

          <label htmlFor="claim-claim-amount">Claim Amount</label>
          <input
            id="claim-claim-amount"
            name="claimAmount"
            type="number"
            step="0.01"
            value={formData.claimAmount}
            onChange={onInputChange}
            required
          />

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              Submit Claim
            </button>
            {authUser?.role === "CUSTOMER" ? (
              <button type="button" className="btn btn-light" onClick={loadClaims} disabled={submitting}>
                Load My Claims
              </button>
            ) : null}
          </div>
        </form>
      </div>

      <div className="panel">
        <h3>Upload Claim Document</h3>
        <form className="basic-form" onSubmit={onUploadDocument}>
          <label htmlFor="doc-claim-id">Claim ID</label>
          <input
            id="doc-claim-id"
            name="claimId"
            value={documentData.claimId}
            onChange={onDocumentFieldChange}
            required
          />

          <label htmlFor="doc-category">Category</label>
          <input
            id="doc-category"
            name="category"
            value={documentData.category}
            onChange={onDocumentFieldChange}
            required
          />

          <label htmlFor="doc-file">File</label>
          <input
            id="doc-file"
            type="file"
            onChange={(event) => setDocumentData((prev) => ({ ...prev, file: event.target.files?.[0] || null }))}
            required
          />

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting}>Upload Document</button>
          </div>
        </form>
      </div>

      {isStaff ? (
        <div className="panel">
          <h3>Claim Assessment</h3>
          <form className="basic-form" onSubmit={onAssessClaim}>
            <label htmlFor="assessment-claim-id">Claim ID</label>
            <input id="assessment-claim-id" value={assessmentData.claimId} onChange={(e) => setAssessmentData((prev) => ({ ...prev, claimId: e.target.value }))} required />

            <label htmlFor="assessment-notes">Assessment Notes</label>
            <textarea id="assessment-notes" rows={3} value={assessmentData.notes} onChange={(e) => setAssessmentData((prev) => ({ ...prev, notes: e.target.value }))} required />

            <label htmlFor="assessment-amount">Recommended Settlement Amount</label>
            <input id="assessment-amount" type="number" step="0.01" value={assessmentData.recommendedSettlementAmount} onChange={(e) => setAssessmentData((prev) => ({ ...prev, recommendedSettlementAmount: e.target.value }))} required />

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={submitting}>Save Assessment</button>
            </div>
          </form>
        </div>
      ) : null}

      {isStaff ? (
        <div className="panel">
          <h3>Claim Decision</h3>
          <form className="basic-form" onSubmit={onDecideClaim}>
            <label htmlFor="decision-claim-id">Claim ID</label>
            <input id="decision-claim-id" value={decisionData.claimId} onChange={(e) => setDecisionData((prev) => ({ ...prev, claimId: e.target.value }))} required />

            <label htmlFor="decision-type">Decision</label>
            <select id="decision-type" value={decisionData.decision} onChange={(e) => setDecisionData((prev) => ({ ...prev, decision: e.target.value }))}>
              <option value="APPROVED">APPROVED</option>
              <option value="PARTIAL">PARTIAL</option>
              <option value="REJECTED">REJECTED</option>
            </select>

            <label htmlFor="decision-reason">Reason</label>
            <textarea id="decision-reason" rows={2} value={decisionData.reason} onChange={(e) => setDecisionData((prev) => ({ ...prev, reason: e.target.value }))} required />

            <label htmlFor="decision-amount">Approved Amount</label>
            <input id="decision-amount" type="number" step="0.01" value={decisionData.approvedAmount} onChange={(e) => setDecisionData((prev) => ({ ...prev, approvedAmount: e.target.value }))} required />

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={submitting}>Save Decision</button>
            </div>
          </form>
        </div>
      ) : null}

      {isStaff ? (
        <div className="panel">
          <h3>Trigger Payout</h3>
          <form className="basic-form" onSubmit={onCreatePayout}>
            <label htmlFor="payout-claim-id">Claim ID</label>
            <input id="payout-claim-id" value={payoutData.claimId} onChange={(e) => setPayoutData((prev) => ({ ...prev, claimId: e.target.value }))} required />

            <label htmlFor="payout-amount">Payout Amount</label>
            <input id="payout-amount" type="number" step="0.01" value={payoutData.payoutAmount} onChange={(e) => setPayoutData((prev) => ({ ...prev, payoutAmount: e.target.value }))} required />

            <label htmlFor="payout-currency">Currency</label>
            <input id="payout-currency" value={payoutData.currency} onChange={(e) => setPayoutData((prev) => ({ ...prev, currency: e.target.value }))} maxLength={3} required />

            <label htmlFor="payout-method">Payment Method</label>
            <input id="payout-method" value={payoutData.paymentMethod} onChange={(e) => setPayoutData((prev) => ({ ...prev, paymentMethod: e.target.value }))} required />

            <label htmlFor="payout-destination">Payment Destination Reference</label>
            <input id="payout-destination" value={payoutData.paymentDestinationReference} onChange={(e) => setPayoutData((prev) => ({ ...prev, paymentDestinationReference: e.target.value }))} required />

            <div className="form-actions">
              <button type="submit" className="btn btn-primary" disabled={submitting}>Create Payout</button>
            </div>
          </form>
        </div>
      ) : null}

      <div className="panel">
        <h3>Claim Documents</h3>
        {selectedDocumentsClaimId ? (
          <p className="muted-text">Showing documents for claim ID: {selectedDocumentsClaimId}</p>
        ) : (
          <p className="muted-text">Click "View Docs" from Claim List to load claim documents.</p>
        )}

        {claimDocuments.length === 0 ? (
          <p className="muted-text">No documents loaded.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Document ID</th>
                  <th>Code</th>
                  <th>Category</th>
                  <th>File Name</th>
                  <th>Scan Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {claimDocuments.map((document) => (
                  <tr key={document.id}>
                    <td>{document.id}</td>
                    <td>{document.documentCode || "-"}</td>
                    <td>{document.category || "-"}</td>
                    <td>{document.originalFileName || "-"}</td>
                    <td><StatusBadge status={document.malwareScanStatus || "UNKNOWN"} /></td>
                    <td>
                      <button
                        type="button"
                        className="btn btn-light"
                        disabled={submitting}
                        onClick={() => onDownloadClaimDocument(selectedDocumentsClaimId, document.id)}
                      >
                        Download
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="panel">
        <h3>Claim List</h3>
        {sortedClaims.length === 0 ? (
          <p className="muted-text">No claims available for current role/context.</p>
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Claim ID</th>
                  <th>Claim Number</th>
                  <th>Customer ID</th>
                  <th>Policy ID</th>
                  <th>Amount</th>
                  <th>Incident Date</th>
                  <th>Status</th>
                    <th>Approved Amount</th>
                  <th>Description</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {sortedClaims.map((claim) => (
                  <tr key={claim.id}>
                    <td>{claim.id}</td>
                    <td>{claim.claimNumber}</td>
                    <td>{claim.customerId}</td>
                    <td>{claim.policyId}</td>
                    <td>{claim.claimAmount}</td>
                    <td>{claim.incidentDate}</td>
                    <td><StatusBadge status={claim.status} /></td>
                    <td>{claim.approvedAmount ?? "-"}</td>
                    <td>{claim.description}</td>
                    <td>
                      {isStaff ? (
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn btn-light"
                            disabled={submitting}
                            onClick={() => onLoadClaimDocuments(claim.id)}
                          >
                            View Docs
                          </button>
                          <button
                            type="button"
                            className="btn btn-light"
                            disabled={submitting}
                            onClick={() => onUpdateStatus(claim.id, "APPROVED")}
                          >
                            Approve
                          </button>
                          <button
                            type="button"
                            className="btn btn-light"
                            disabled={submitting}
                            onClick={() => onUpdateStatus(claim.id, "REJECTED")}
                          >
                            Reject
                          </button>
                        </div>
                      ) : (
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn btn-light"
                            disabled={submitting}
                            onClick={() => onLoadClaimDocuments(claim.id)}
                          >
                            View Docs
                          </button>
                        </div>
                      )}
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
