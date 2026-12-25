import { useEffect, useMemo, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { createPolicyQuote, fetchPolicyProducts, purchasePolicyByQuote } from "../api/policyApi";
import { mapApiError } from "../api/httpClient";
import { useAuth } from "../app/AuthProvider";
import LoadingSpinner from "../components/LoadingSpinner";

export default function PolicyQuotePage() {
  const { authUser } = useAuth();
  const [searchParams] = useSearchParams();
  const preselectedProductId = searchParams.get("productId") || "";

  const [loadingProducts, setLoadingProducts] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState("");
  const [successMessage, setSuccessMessage] = useState("");
  const [products, setProducts] = useState([]);
  const [quote, setQuote] = useState(null);
  const [purchaseResult, setPurchaseResult] = useState(null);

  const resolvedCustomerId = useMemo(() => {
    if (authUser?.customer?.id) return Number(authUser.customer.id);
    if (authUser?.username && /^\d+$/.test(authUser.username)) return Number(authUser.username);
    return null;
  }, [authUser]);

  const [formData, setFormData] = useState({
    productId: preselectedProductId,
    coverageAmount: ""
  });

  useEffect(() => {
    const loadProducts = async () => {
      setLoadingProducts(true);
      setErrorMessage("");
      try {
        const data = await fetchPolicyProducts();
        const normalized = Array.isArray(data) ? data : [];
        setProducts(normalized);

        if (!formData.productId && normalized.length > 0) {
          setFormData((prev) => ({ ...prev, productId: normalized[0].productId }));
        }
      } catch (error) {
        setErrorMessage(mapApiError(error));
      } finally {
        setLoadingProducts(false);
      }
    };

    loadProducts();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    if (preselectedProductId) {
      setFormData((prev) => ({ ...prev, productId: preselectedProductId }));
    }
  }, [preselectedProductId]);

  const selectedProduct = products.find((item) => item.productId === formData.productId) || null;

  const onInputChange = (event) => {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const onGenerateQuote = async (event) => {
    event.preventDefault();
    if (!resolvedCustomerId) {
      setErrorMessage("Authenticated customer identity not available.");
      return;
    }

    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");
    setPurchaseResult(null);

    try {
      const payload = {
        customerId: resolvedCustomerId,
        productId: formData.productId,
        coverageAmount: Number(formData.coverageAmount)
      };

      const result = await createPolicyQuote(payload);
      setQuote(result);
      setSuccessMessage("Quote generated successfully.");
    } catch (error) {
      setQuote(null);
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  const onPurchase = async () => {
    if (!quote?.quoteId) return;

    setSubmitting(true);
    setErrorMessage("");
    setSuccessMessage("");

    try {
      const result = await purchasePolicyByQuote({ quoteId: quote.quoteId });
      setPurchaseResult(result);
      setSuccessMessage("Policy purchased successfully.");
    } catch (error) {
      setPurchaseResult(null);
      setErrorMessage(mapApiError(error));
    } finally {
      setSubmitting(false);
    }
  };

  if (loadingProducts) {
    return <LoadingSpinner label="Loading quote screen..." />;
  }

  return (
    <section>
      <h2>Get Quote</h2>
      <p className="muted-text">Generate an estimated premium and then purchase with one click.</p>

      {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}
      {successMessage ? <div className="alert alert-success">{successMessage}</div> : null}

      <div className="panel">
        <form className="basic-form" onSubmit={onGenerateQuote}>
          <label htmlFor="quote-customer-id">Customer ID</label>
          <input id="quote-customer-id" value={resolvedCustomerId || ""} disabled />

          <label htmlFor="quote-product-id">Insurance Product</label>
          <select id="quote-product-id" name="productId" value={formData.productId} onChange={onInputChange} required>
            <option value="" disabled>Select product</option>
            {products.map((product) => (
              <option key={product.productId} value={product.productId}>
                {product.name} ({product.productId})
              </option>
            ))}
          </select>

          <label htmlFor="quote-coverage">Coverage Amount</label>
          <input
            id="quote-coverage"
            name="coverageAmount"
            type="number"
            step="0.01"
            min={selectedProduct?.minCoverageAmount || 1000}
            max={selectedProduct?.maxCoverageAmount || undefined}
            value={formData.coverageAmount}
            onChange={onInputChange}
            required
          />

          {selectedProduct ? (
            <p className="muted-text">
              Allowed range: {selectedProduct.minCoverageAmount} - {selectedProduct.maxCoverageAmount}
            </p>
          ) : null}

          <div className="form-actions">
            <button type="submit" className="btn btn-primary" disabled={submitting || !resolvedCustomerId}>
              Generate Quote
            </button>
            <Link to="/policies/products" className="btn btn-light">Back to Products</Link>
          </div>
        </form>
      </div>

      {quote ? (
        <div className="panel">
          <h3>Quote Details</h3>
          <p><strong>Quote ID:</strong> {quote.quoteId}</p>
          <p><strong>Product:</strong> {quote.productName} ({quote.productId})</p>
          <p><strong>Coverage Amount:</strong> {quote.coverageAmount}</p>
          <p><strong>Estimated Premium:</strong> {quote.estimatedPremium}</p>
          <p><strong>Assumptions:</strong> {quote.assumptions}</p>
          <p><strong>Expires At:</strong> {quote.expiresAt}</p>

          <div className="form-actions">
            <button type="button" className="btn btn-primary" onClick={onPurchase} disabled={submitting}>
              Purchase Policy
            </button>
          </div>
        </div>
      ) : null}

      {purchaseResult ? (
        <div className="panel">
          <h3>Purchase Result</h3>
          <p><strong>Policy Number:</strong> {purchaseResult.policyNumber}</p>
          <p><strong>Status:</strong> {purchaseResult.status}</p>
          <p><strong>Payment:</strong> {purchaseResult.paymentStatus}</p>
          <p><strong>Policy Period:</strong> {purchaseResult.startDate} to {purchaseResult.endDate}</p>
          <div className="form-actions">
            <Link to="/policies/my" className="btn btn-primary">Go to My Policies</Link>
          </div>
        </div>
      ) : null}
    </section>
  );
}
