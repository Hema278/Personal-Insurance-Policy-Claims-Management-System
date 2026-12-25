import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { fetchPolicyProducts } from "../api/policyApi";
import { mapApiError } from "../api/httpClient";
import LoadingSpinner from "../components/LoadingSpinner";

export default function PolicyProductsPage() {
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState("");
  const [products, setProducts] = useState([]);

  useEffect(() => {
    const loadProducts = async () => {
      setLoading(true);
      setErrorMessage("");
      try {
        const data = await fetchPolicyProducts();
        setProducts(Array.isArray(data) ? data : []);
      } catch (error) {
        setErrorMessage(mapApiError(error));
      } finally {
        setLoading(false);
      }
    };

    loadProducts();
  }, []);

  if (loading) {
    return <LoadingSpinner label="Loading products..." />;
  }

  return (
    <section>
      <h2>Insurance Products</h2>
      <p className="muted-text">Choose a product to get an instant premium estimate.</p>

      {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}

      <div className="dashboard-grid">
        {products.map((product) => (
          <article key={product.productId} className="metric-card">
            <h3>{product.name}</h3>
            <p className="muted-text">Product ID: {product.productId}</p>
            <p><strong>Coverage Range:</strong> {product.minCoverageAmount} - {product.maxCoverageAmount}</p>
            <p><strong>Premium Info:</strong> {product.premiumInformation}</p>
            <p><strong>Coverage Limits:</strong> {product.coverageLimits}</p>
            <p><strong>Exclusions:</strong> {(product.exclusions || []).join(", ")}</p>
            <div className="form-actions">
              <button
                type="button"
                className="btn btn-primary"
                onClick={() => navigate(`/policies/quote?productId=${encodeURIComponent(product.productId)}`)}
              >
                Get Quote
              </button>
            </div>
          </article>
        ))}
      </div>
    </section>
  );
}
