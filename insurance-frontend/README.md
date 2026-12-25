# insurance-frontend (Phase 1)

Basic React.js 19 frontend prototype for the **Personal Insurance Policy & Claims Management System**.

This frontend is created for STS workspace demo and implements only Phase 1 screens:
- Login
- Dashboard
- Policies
- Claims
- Payouts

## Stack
- React 19
- Vite
- JavaScript
- React Router
- Axios
- CSS

## Project Structure

```text
insurance-frontend
|-- public
|-- src
|   |-- app
|   |   |-- App.jsx
|   |   |-- router.jsx
|   |   |-- AuthProvider.jsx
|   |   |-- ProtectedRoute.jsx
|   |   |-- AppShell.jsx
|   |
|   |-- api
|   |   |-- httpClient.js
|   |   |-- authApi.js
|   |   |-- policyApi.js
|   |   |-- claimApi.js
|   |   |-- payoutApi.js
|   |
|   |-- components
|   |   |-- Navbar.jsx
|   |   |-- Sidebar.jsx
|   |   |-- StatusBadge.jsx
|   |   |-- LoadingSpinner.jsx
|   |
|   |-- pages
|   |   |-- LoginPage.jsx
|   |   |-- DashboardPage.jsx
|   |   |-- PoliciesPage.jsx
|   |   |-- ClaimsPage.jsx
|   |   |-- PayoutsPage.jsx
|   |
|   |-- styles
|   |   |-- layout.css
|   |   |-- forms.css
|   |
|   |-- main.jsx
|-- index.html
|-- package.json
|-- vite.config.js
|-- .env.example
|-- README.md
```

## Backend API Mappings Used

### Ports discovered from backend `application.properties`
- Policy Service: `http://localhost:8084`
- Claims Service: `http://localhost:8083`
- Payout Service: `http://localhost:8085`
- Document Service: `http://localhost:8086`

### Endpoints used in Phase 1

#### Login Validation (HTTP Basic)
- `GET /api/payouts/claim/0` (payout-service, protected endpoint)

#### Role Behavior Check (temporary)
- `GET /api/documents/customer/1` (document-service)

#### Policy
- `GET /api/policies`
- `GET /api/policies/{id}`
- `POST /api/policies`
- `PUT /api/policies/{id}`
- `DELETE /api/policies/{id}`

#### Claims
- `POST /api/claims`
- `GET /api/claims` (requires `X-User-Role`)
- `GET /api/claims/customer/{customerId}` (requires `X-User-Role`, for customer also `X-User-Customer-Id`)
- `PATCH /api/claims/{id}/status` (requires `X-User-Role`)

#### Payout
- `POST /api/payouts`
- `GET /api/payouts/{id}`
- `GET /api/payouts/reference/{payoutReference}`
- `GET /api/payouts/claim/{claimId}`
- `GET /api/payouts/{id}/status`

## Environment Setup

1. Copy `.env.example` to `.env`
2. Adjust targets only if your ports are different

Example `.env`:

```env
VITE_POLICY_API_URL=/policy-api
VITE_CLAIMS_API_URL=/claims-api
VITE_PAYOUT_API_URL=/payout-api
VITE_DOCUMENT_API_URL=/document-api

VITE_POLICY_API_TARGET=http://localhost:8084
VITE_CLAIMS_API_TARGET=http://localhost:8083
VITE_PAYOUT_API_TARGET=http://localhost:8085
VITE_DOCUMENT_API_TARGET=http://localhost:8086
```

## Run from STS Terminal

```powershell
Set-Location C:\Users\10879760\git\Personal-Insurance-Policy-Claims-Management-System\insurance-frontend
Copy-Item .env.example .env
npm install
npm run build
npm run dev
```

Open: `http://localhost:5173`

## Demo Credentials

From `document-service` and `payout-service` `SecurityConfig`:
- `admin / admin123`
- `agent / agent123`
- `customer / customer123`

Credentials are kept in React memory only and are cleared on logout.

## Known Missing Backend Contracts

1. No dedicated authenticated user endpoint (for example `/api/me`) to return:
   - authenticated username
   - exact role(s)
   - customerId mapping for customer users

2. Because of missing `/me` contract, frontend role display is based on backend behavior check and uses:
   - `STAFF` (admin/agent behavior)
   - `CUSTOMER` (customer behavior)

3. Claims customer listing needs `X-User-Customer-Id`; frontend currently relies on manually entered customer ID in Claims page when required.

## Phase 1 Demo Flow

1. Login with HTTP Basic credentials.
2. Open Dashboard and review real counts where available.
3. Go to Policies:
   - list policies
   - view details
   - create/update/cancel (staff)
4. Go to Claims:
   - submit claim
   - list claims
   - approve/reject (staff)
5. Go to Payouts:
   - lookup payout by claim/id/reference
   - initiate payout (staff)
   - refresh payout status

## Notes

- This is a prototype UI for capstone demonstration.
- Backend authorization remains enforced in services.
- No backend business logic is modified.
