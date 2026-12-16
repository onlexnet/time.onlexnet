# monthly-invoice-attachments Specification

## Purpose

Let users download a monthly ZIP of PDF invoice attachments for the selected project from the Reports page.

## Requirements

### Requirement: Single monthly invoice attachments action
The Reports page SHALL show exactly one monthly invoice-attachments action, labeled `Raport miesięczny - załączniki do faktur`. It SHALL remain unavailable until a start year and month are selected.

#### Scenario: Reports page with a selected month
- **WHEN** a user opens the Reports page with a start month selected
- **THEN** the page shows the standard monthly action without a separate legacy or experimental action
- **AND** the summary and customer-list actions remain available as before

#### Scenario: Missing start period
- **WHEN** the start year or start month is not selected
- **THEN** the monthly action is disabled

### Requirement: Download the selected month's ZIP
The monthly action SHALL use the Function-backed WebAPI route for the current project and selected start year and month. The WebAPI route SHALL continue to return a time-limited ZIP download link as `{url, expires_at}`.

#### Scenario: Successful link request
- **WHEN** a user chooses the monthly action and the link request succeeds
- **THEN** the browser opens the returned URL for the selected project's monthly ZIP
- **AND** the action shows progress while waiting for the link

#### Scenario: Failed link request
- **WHEN** the request for the ZIP link fails
- **THEN** the page reports the failure and restores the action so the user can retry
- **AND** the browser does not open a download URL or fall back to the legacy report
