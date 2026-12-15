# WebAPI access control

## Purpose

Protect browser-facing WebAPI operations with resource-scoped access tokens and restrict project report downloads to users authorized for the project.

## ADDED Requirements

### Requirement: Protected routes authenticate WebAPI access tokens

Protected WebAPI routes SHALL require an OAuth bearer access token with a valid signature and lifetime, issued by the configured B2C issuer and policy for the WebAPI audience. Migrated routes SHALL NOT accept an ID token, a platform session, or principal headers as an alternative credential.

#### Scenario: Valid access token establishes identity

- **GIVEN** a caller has a valid WebAPI access token from the configured issuer and policy
- **WHEN** the caller sends the token in the Authorization header
- **THEN** WebAPI authenticates the request and evaluates its permissions

#### Scenario: Missing or unacceptable credential

- **WHEN** the bearer token is missing, malformed, expired, not yet valid, signed by an untrusted key, issued under the wrong issuer or policy, or intended for a different audience, including a SPA ID token
- **THEN** WebAPI responds with HTTP 401 before dispatching the protected operation

#### Scenario: Legacy credentials alone are insufficient

- **WHEN** a caller presents only an Easy Auth session or principal headers to a migrated route
- **THEN** WebAPI responds with HTTP 401

### Requirement: Protected operations require delegated permission

WebAPI SHALL require its configured delegated scope before executing a protected operation on behalf of a user.

#### Scenario: Access token missing the required scope

- **GIVEN** a valid WebAPI access token without the required delegated scope
- **WHEN** the caller requests a protected operation
- **THEN** WebAPI responds with HTTP 403 before dispatching the operation

### Requirement: Project reports require project permission

WebAPI SHALL resolve the caller to an application account and authorize the requested project before reading report data, invoking generation, or issuing a download link.

#### Scenario: Project access denied before report generation

- **GIVEN** the caller has a valid, scoped access token but no verified account mapping or no permission for the requested project
- **WHEN** the caller requests a project report
- **THEN** WebAPI responds with HTTP 403
- **AND** no report data is read, no generator is called, and no download link is issued

#### Scenario: Authorized monthly report remains downloadable

- **GIVEN** the caller has a valid, scoped access token and permission for the requested project
- **WHEN** the caller requests the retained monthly Report1
- **THEN** WebAPI returns a time-limited download link
- **AND** the browser can retrieve the ZIP using that link without sending the WebAPI access token to storage

### Requirement: Browser uses resource-scoped credentials

The SPA SHALL use a WebAPI access token for protected GraphQL and report requests and SHALL NOT send its sign-in ID token to WebAPI.

#### Scenario: Subsequent request after token expiration

- **GIVEN** the SPA session is active and its cached WebAPI access token has expired
- **WHEN** the user starts a protected operation
- **THEN** the SPA obtains a fresh scoped token before sending the request or requests reauthentication if required
- **AND** it does not fall back to the ID token or silently send an unauthenticated request
