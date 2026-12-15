# Design

## Context

`AppInProgress` passes MSAL's `idToken` into the SPA session, and the Apollo client and summary-report downloader send it as a bearer token. Other report buttons navigate directly or fetch a report link without an explicit bearer credential. `WebSecurityConfig` installs `CustomAuthenticationFilter`, which builds the current principal from platform headers. GraphQL and some reports depend on the resulting email identity. `Report1Flow` uses internal data lookups and calls `fun_report1`; the Function returns a short-lived Blob download URL.

## Goals / Non-Goals

- Use the same token validators and permission rules locally, in CI, and in Azure, with releases that can be promoted or rolled back independently.
- Do not redesign sign-in, replace B2C, forward user tokens to the Function, or combine this migration with removing the Java Report1 renderer.

## Decisions

1. **Separate identity infrastructure from subscription infrastructure.** Add a B2C-targeted Terraform root under `infra`, with separate state and apply permissions. Use the `azuread` provider for the WebAPI registration, stable delegated scope, and SPA permission declaration. Start with staging. Expose only non-secret identifiers and the scope string to the app configuration. Keep administrator consent a reviewed step rather than granting the regular deployment identity broad directory write access. For production, create the new API registration additively; if adopting the existing SPA registration, require an import and no-change plan before changing its permissions. Do not recreate it or alter its existing redirect URIs.
2. **Spring owns bearer authentication on migrated routes.** Use the existing Spring resource-server dependency with B2C policy discovery and signing keys, explicit allowed issuer, policy and audience validation, timestamp validation, and delegated `scp` enforcement. Configure exact claim names and values from a real staging token; do not infer them from an ID token. Compared with relying on Easy Auth alone, this makes the validation contract executable in CI. Keep Easy Auth out of the canary's enforcement path; if retained later as an ingress gate, verify that it admits the correct bearer token and passes it through to Spring without redirects or a second login. Never let a bearer-validation failure fall back to platform headers.
3. **Map identity before applying domain permissions.** Introduce a single application identity adapter for controllers and GraphQL resolvers instead of spreading JWT claim reads or casts through the application. Resolve the validated issuer and subject to the existing email-keyed account using a trusted mapping. Verify continuity for existing users with staging accounts and do not assume the tokens' email claims are interchangeable; missing or ambiguous mappings fail closed. Enforce the applicable report permission through the authoritative application access model before report data is read. An OAuth scope permits API access, not access to every project.
4. **Use one browser token provider.** MSAL acquires or refreshes the API token for the selected account and scope. Provide it to Apollo and report fetches at request time, and handle interaction-required errors explicitly. Replace direct navigation to protected report-generation URLs with authenticated requests. Preserve the existing file or link behavior; only authorized WebAPI URLs receive the bearer token. WebAPI still calls Python using its service credential, and the browser follows the returned SAS URL without the API token.

## Risks / Trade-offs

- Easy Auth policy or cross-origin preflight may prevent Spring from seeing the request -> isolate the canary and verify ingress and CORS in a real browser before promotion; avoid broadening existing production ingress to test the canary.
- A new token may lack the expected account attributes -> verify mapping with existing users before enabling production traffic; never silently create or infer an account from an unverified claim.
- CI mocks can pass while production token validation fails -> run integration tests using signed test JWTs and local JWKS through the real security chain, plus a real staging sign-in and download. Record route-level outcomes without logging credentials, SAS URLs, or raw user claims.
- GraphQL queries and mutations share `/graphql` -> use a distinct read-only canary route or deployment that cannot dispatch mutations. Move production GraphQL as one route/credential contract; do not select bearer versus legacy trust based on an operation name or auth failure.

## Migration Plan

1. Inventory callers, record the current ingress/settings and baseline route outcomes, and provision the staged registrations without changing production.
2. Deploy the read-only, bearer-only canary. Require signed-token CI results and a real staging sign-in before creating a production dependency on it.
3. Verify and enforce project authorization for report entry points independently of the token migration. On any retained legacy route, use a principal only after verifying the trusted ingress boundary; if that boundary cannot be established, do not promote the route on that basis.
4. Provision the production API registration and migrate the SPA and WebAPI in coordinated releases: GraphQL first, then each retained report path. Ensure a migrated endpoint is bearer-only. During transition, any legacy contract stays on an explicitly separate route or deployment, not as a fallback on the migrated route. Roll back by routing the client back to the last compatible release, not by accepting weaker credentials on a migrated endpoint.
5. After confirming no legacy callers remain, remove platform-header authentication and browser test shims from production code. Verify protected paths reject legacy-only credentials and retain Easy Auth only if the independent ingress check adds value without changing the client contract.
