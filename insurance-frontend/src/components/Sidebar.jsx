import { NavLink } from "react-router-dom";
import { useAuth } from "../app/AuthProvider";

export default function Sidebar() {
  const { authUser } = useAuth();
  const role = authUser?.role;

  const navLinksByRole = {
    ADMIN: [
      { to: "/policies", label: "Policies" },
      { to: "/claims", label: "Claims" },
      { to: "/payouts", label: "Payouts" }
    ],
    AGENT: [
      { to: "/claims", label: "Claims" },
      { to: "/payouts", label: "Payouts" }
    ],
    CUSTOMER: [
      { to: "/policies/products", label: "Insurance Products" },
      { to: "/policies/quote", label: "Get Quote" },
      { to: "/policies/my", label: "My Policies" },
      { to: "/claims", label: "My Claims" },
      { to: "/payouts", label: "My Payouts" }
    ]
  };

  const navLinks = navLinksByRole[role] || navLinksByRole.CUSTOMER;

  return (
    <aside className="side-nav">
      <NavLink to="/" end className="side-link">
        Dashboard
      </NavLink>
      {navLinks.map((link) => (
        <NavLink key={link.to} to={link.to} className="side-link">
          {link.label}
        </NavLink>
      ))}
    </aside>
  );
}
