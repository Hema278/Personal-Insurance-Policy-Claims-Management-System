import { Navigate, createBrowserRouter } from "react-router-dom";
import AppShell from "./AppShell";
import ProtectedRoute from "./ProtectedRoute";
import ClaimsPage from "../pages/ClaimsPage";
import DashboardPage from "../pages/DashboardPage";
import LoginPage from "../pages/LoginPage";
import MyPoliciesPage from "../pages/MyPoliciesPage";
import PolicyProductsPage from "../pages/PolicyProductsPage";
import PolicyQuotePage from "../pages/PolicyQuotePage";
import PoliciesPage from "../pages/PoliciesPage";
import PayoutsPage from "../pages/PayoutsPage";

export const router = createBrowserRouter([
  {
    path: "/login",
    element: <LoginPage />
  },
  {
    path: "/",
    element: (
      <ProtectedRoute>
        <AppShell />
      </ProtectedRoute>
    ),
    children: [
      { index: true, element: <DashboardPage /> },
      { path: "policies", element: <PoliciesPage /> },
      { path: "policies/products", element: <PolicyProductsPage /> },
      { path: "policies/quote", element: <PolicyQuotePage /> },
      { path: "policies/my", element: <MyPoliciesPage /> },
      { path: "claims", element: <ClaimsPage /> },
      { path: "payouts", element: <PayoutsPage /> }
    ]
  },
  {
    path: "*",
    element: <Navigate to="/" replace />
  }
]);
