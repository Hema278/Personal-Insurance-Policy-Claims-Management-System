import { useNavigate } from "react-router-dom";
import { useAuth } from "../app/AuthProvider";

export default function Navbar() {
  const { authUser, logout } = useAuth();
  const navigate = useNavigate();

  const isCustomer = authUser?.role === "CUSTOMER";
  const customerId = authUser?.customer?.id || authUser?.username || "Guest";
  const customerName = authUser?.customer?.name || "Customer";

  const onLogout = () => {
    logout();
    navigate("/login", { replace: true });
  };

  return (
    <header className="top-nav">
      <h1>Personal Insurance Policy &amp; Claims</h1>
      <div className="top-nav-right">
        {isCustomer ? (
          <span>{`${customerId} | ${customerName}`}</span>
        ) : (
          <span>{authUser?.username || "Guest"}</span>
        )}
        <span className="role-chip">{authUser?.role || "UNKNOWN"}</span>
        <button type="button" className="btn btn-light" onClick={onLogout}>
          Logout
        </button>
      </div>
    </header>
  );
}
