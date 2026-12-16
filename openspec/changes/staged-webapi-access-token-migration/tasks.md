# Tasks

## 1. Baseline and staging identity

- [ ] 1.1 Record the deployed WebAPI ingress behavior and callers for `/graphql`, the retained `/api/raporty` routes, and public health endpoints. Verify route-level outcomes against staging and available production configuration or telemetry; record gaps explicitly and exclude raw credentials or download links.
- [ ] 1.2 Add the isolated B2C Terraform root under `infra`, document its state, tenant, deployment identity and admin-consent procedure, and provision staging app registrations. Pass Terraform formatting and validation, review a plan that leaves production untouched, and verify a staging SPA can acquire a token whose `aud` and `scp` match the WebAPI registration.

## 2. Read-only bearer canary

- [ ] 2.1 Configure Spring resource-server JWT and scope validation on a read-only canary that cannot dispatch mutations. Verify with signed JWTs and local JWKS: success, 401 for invalid or legacy-only credentials (including an ID token), and 403 for insufficient scope.
- [ ] 2.2 Resolve the validated issuer and subject to the existing application identity through one adapter. Verify existing staging users resolve to the right account and missing or ambiguous mappings fail closed.
- [ ] 2.3 Deploy the isolated staging canary and document how to check claims locally without sharing tokens. Verify a real B2C access token through browser ingress, CORS preflight, and rejection of missing or legacy-only credentials without altering production Easy Auth.

## 3. Report project authorization

- [ ] 3.1 Apply the existing project-permission model at retained report entry points before any data access or generation. Verify authorized requests succeed and denied requests perform no report data reads or generator calls. Where a legacy route remains, verify its trusted ingress identity boundary before relying on it.

## 4. Production identity and GraphQL cutover

- [ ] 4.1 Provision the production API registration and approve SPA consent as an additive change. If adopting the existing SPA in Terraform, verify an import-only no-change plan first. Confirm production sign-in and the new audience and scope before directing API traffic to the new contract.
- [ ] 4.2 Add request-time MSAL token acquisition to Apollo and migrate production GraphQL as one route contract. Verify a representative query and mutation, token refresh or interaction-required handling, and that ID tokens are never sent on migrated requests.
- [ ] 4.3 Document and exercise rollback to the last compatible client and route or deployment in staging. Verify the migrated route never accepts legacy identity after failed bearer validation.

## 5. Retained report cutovers

- [ ] 5.1 Migrate the retained Python-backed monthly Report1 to the authenticated fetch path. Verify the browser opens the SAS download without sending the access token to Blob Storage; the WebAPI-to-Function credential and ZIP contract remain unchanged.
- [ ] 5.2 Cut over the summary report independently. Verify the scoped bearer request downloads the PDF with the expected filename and an unauthorized project is denied.
- [ ] 5.3 Cut over the customer-list report independently. Verify the scoped bearer request preserves the download and an unauthorized project is denied. Confirm any additional retained report routes from task 1.1 have an equivalent bearer-only release and smoke check.

## 6. Remove legacy authentication

- [ ] 6.1 Confirm no legacy callers remain, then remove platform-header authentication and browser header shims. Use signed-token tests for the security boundary and verify protected GraphQL and report requests reject header-only or session-only credentials after deployment.
- [ ] 6.2 Record the final Easy Auth decision in the deployment runbook. If retaining edge enforcement, verify the production-equivalent setting passes WebAPI bearer requests and preflights without a second sign-in; otherwise verify Spring alone enforces the contract across staging and production ingress.
