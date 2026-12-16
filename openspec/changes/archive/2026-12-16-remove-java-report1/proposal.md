# Proposal

## Why

The Reports page offers two ways to download monthly invoice attachments even though the Python Function already generates the replacement ZIP. Making that path the default before removing the Java generator gives users one clear choice and keeps the UI cutover reversible until the replacement is verified in production.

## What Changes

- **PR 1:** Remove the legacy monthly report action and display the Python-backed action as `Raport miesięczny - załączniki do faktur`. Keep both backend routes available during the UI cutover. Leave the other reports unchanged.
- **PR 2:** After the UI rollout is verified, remove the Java Report1 generator and its legacy REST and gRPC paths. **BREAKING** for callers of those retired endpoints. Legacy-caller verification was explicitly waived; remaining callers have not been ruled out.
- Keep the WebAPI route that assembles report data and calls `fun_report1`, along with its signed ZIP download response. Do not change report authentication, the Function's API, or report contents as part of this change.

## Capabilities

### New Capabilities

- `monthly-invoice-attachments`: A single monthly invoice-attachments action that downloads the selected project's Python-generated ZIP.

### Modified Capabilities

None.

## Impact

- `app_time`: Reports page and component tests.
- `svc_webapi`: Legacy Report1 REST route, gRPC adapter, and tests; the Function-backed route remains.
- `svc_timeentries`, `res_schema`, and `lib_api-java`: Retire Report1 RPC generation and serving while retaining the message types used by the Function-backed WebAPI flow.
- Release order: deploy and verify the UI first, then deploy WebAPI without the legacy route before removing the TimeEntries RPC service.
