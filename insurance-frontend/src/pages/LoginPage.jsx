import { useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../app/AuthProvider";

export default function LoginPage() {
  const { login, isAuthLoading } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const from = location.state?.from?.pathname || "/";

  const [formData, setFormData] = useState({ username: "", password: "" });
  const [errorMessage, setErrorMessage] = useState("");

  const onChange = (event) => {
    const { name, value } = event.target;
    setFormData((prev) => ({ ...prev, [name]: value }));
  };

  const onSubmit = async (event) => {
    event.preventDefault();
    setErrorMessage("");

    try {
      await login(formData.username.trim(), formData.password);
      setFormData((prev) => ({ ...prev, password: "" }));
      navigate(from, { replace: true });
    } catch (error) {
      setErrorMessage(error.message || "Unable to connect to backend.");
    }
  };

  return (
    <div className="login-page">
      <div className="login-card">
        <h1>Insurance Claims Portal</h1>
        <center><h2>Sign In</h2></center>

        <form onSubmit={onSubmit} className="basic-form">
          <label htmlFor="username">Username</label>
          <input
            id="username"
            name="username"
            type="text"
            value={formData.username}
            onChange={onChange}
            required
            autoComplete="username"
          />

          <label htmlFor="password">Password</label>
          <input
            id="password"
            name="password"
            type="password"
            value={formData.password}
            onChange={onChange}
            required
            autoComplete="current-password"
          />

          {errorMessage ? <div className="alert alert-error">{errorMessage}</div> : null}

          <button type="submit" className="btn btn-primary" disabled={isAuthLoading}>
            {isAuthLoading ? "Logging in..." : "Login"}
          </button>
        </form>
      </div>
    </div>
  );
}
