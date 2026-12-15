# Proposal

## Why

The SPA uses its sign-in ID token for some WebAPI requests and relies on a different authentication path for some downloads. WebAPI trusts platform principal headers today, so existing local tests do not exercise the token contract that protects production requests.

## What Changes

- Give WebAPI a separate B2C registration and delegated scope. Provision staging first and keep identity infrastructure in a separately applied Terraform root.
- Prove Spring Security JWT validation on an isolated read-only canary before moving production traffic. Migrate GraphQL and retained reports in independently deployable releases.
- Resolve the authenticated user to an application account and enforce project permission before generating a report or issuing a download link.
- **BREAKING:** After a measured transition, protected WebAPI routes will no longer accept SPA ID tokens, Easy Auth sessions alone, or platform principal headers as credentials.
- Keep the Java Report1 retirement, B2C user-flow changes, and WebAPI-to-Python authentication out of scope.

## Capabilities

### New Capabilities

- `webapi-access-control`: Scoped OAuth access tokens for protected WebAPI operations and authorization for project reports.

### Modified Capabilities

None.

## Impact

- `app_time`: MSAL token acquisition, Apollo requests, and authenticated report downloads.
- `svc_webapi`: Spring Security resource-server configuration, application identity resolution, report authorization, and validation tests.
- `infra`: B2C application registration and rollout configuration; staging verification of Container Apps ingress behavior.
