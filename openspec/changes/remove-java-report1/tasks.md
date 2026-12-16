# Tasks

## 1. PR 1 - Make the Function-backed monthly report the default

- [x] 1.1 Remove the legacy action from `ReportsView` and give the remaining link-based action the standard monthly label and state identifier. Update `ReportsView.test.tsx` to verify one monthly action, the request for the selected project and start month, the pending state, the returned URL opening on success, and no fallback on failure. Run the focused component tests and confirm neither backend nor the other report actions changed.
- [x] 1.2 Deploy PR 1 before starting PR 2. From the deployed Reports page, use a supported browser to download the ZIP for a known project and month, verify it opens and contains the expected PDFs, and spot-check the summary and customer-list actions.

Task 1.3 (legacy-caller verification) was explicitly waived after the production UI smoke test. The Function-backed route was observed in Application Insights, but legacy REST/RPC callers were not ruled out. Any remaining legacy clients may break after PR 2.

## 2. PR 2 - Remove the legacy Java generator

- [x] 2.1 Delete the legacy WebAPI REST handler and its gRPC-only port, adapter, and configuration. Replace legacy controller cases with a route-retirement assertion and retain coverage for data assembly and the Function-backed `{url, expires_at}` response. Run the focused WebAPI tests and verify Reports 2 and 3 still have their routes.
- [x] 2.2 Delete the TimeEntries Report1 RPC server and rendering/packing code, the corresponding legacy Cucumber steps and helpers, and the `Reports` service declaration from `reports1.proto`. Preserve the message types and shared report code; update any stale documentation reference to the removed generator. Regenerate and install `lib_api-java`, then build TimeEntries and WebAPI against it and run the affected tests.
- [ ] 2.3 Deploy WebAPI before TimeEntries as specified in the design. Verify the legacy REST handler and RPC are no longer served, and repeat the ZIP download and other-report smoke checks on the already-deployed frontend.
