# ISA Returns API Changelog

All notable changes to this API will be documented in this file. Learn about API features, fixes, deprecations and documentation changes.

## 16 December 2026

### Updates

- Added a notification URL field to the API definition.json for receiving push notifications through the Push-Pull Notifications Service. A notification box is now created when an application subscribes to this API.

### What impact does this have?

- Applications that subscribed to this API in the External Test environment before this release do not have a notification box with an associated `boxId`, so cannot test notifications. To setup the notification box, unsubscribe from the API and then subscribe again.

## 4 December 2026

### Updates

- Z-references can now be the letter Z followed by either 4 or 6 digits, for example `Z1234` or `Z123456`.
- National Insurance numbers are now validated against the full NINO prefix rules.
- `firstName` and `middleName` must be 1 to 99 characters and can only contain letters, spaces, apostrophes and hyphens.
- `lastName` must be 2 to 99 characters and can only contain letters, spaces, apostrophes and hyphens.
- All monetary amounts now have a maximum value of 99999999999999.98. `lisaQualifyingAddition` and `lisaBonusClaim` have a minimum value of -99999999999999.98.
- Documented the existing `accountNumber` format: 1 to 20 characters, using letters, numbers, spaces, forward slashes, colons and hyphens.

### What impact does this have?

- ISA managers with a 6-digit Z-reference can now use the API.
- Records with names containing numbers or other special characters, names over 99 characters, or a last name of a single character will now be rejected with `INVALID_FIRST_NAME`, `INVALID_MIDDLE_NAME` or `INVALID_LAST_NAME`.
- Records with a National Insurance number using a prefix HMRC does not issue (`BG`, `GB`, `NK`, `KN`, `NT`, `TN`, `ZZ`, or `O` as the second letter) will now be rejected with `INVALID_NINO`.
- Records with amounts outside the allowed range will now be rejected with the relevant `INVALID_<FIELD>` error code.

## 19 November 2026

### Updates

- Added agent support. Agents can now submit and declare monthly reports and retrieve reconciliation results for an ISA manager they are authorised to act for.
- The `read:isa-returns` and `write:isa-returns` scopes can now be granted to agents.
- Added new error response `AGENT_CLIENT_RELATIONSHIP_NOT_FOUND` (403). It is returned when an agent is not authorised to act for the ISA manager with the requested Z-reference.

### What impact does this have?

- Agents must have an authorised relationship with the ISA manager for the requested Z-reference before calling the submit, declare or get reconciliation results endpoints.
- Consumers should handle the new `AGENT_CLIENT_RELATIONSHIP_NOT_FOUND` error code in their error handling logic.

## 3 September 2026

### Updates

- Removed the `GET /monthly/{zReference}/results/summary` endpoint.
- Removed `returnResultsSummaryLocation` from successful declaration responses.

### What impact does this have?

- Consumers may use the Push-Pull Notifications Service to receive notifications when new reconciliation results are available.

## 14 August 2026

### Updates

- Removed tax year and month from the paths for submitting and declaring monthly reports, retrieving report summaries and reconciliation results, and receiving report summary callbacks.
- The API now automatically applies the previous calendar month and its corresponding tax year to each monthly report in internal calls.

### What impact does this have?

- Consumers must stop including tax year and month in ISA Returns API request paths.

## 25 June 2026

### Updates

- The `nilReturn` field in the declaration endpoint request body is now mandatory. Previously it was optional, requests without a `nilReturn` field will now receive a `400 Bad Request` response.
- Added new error response `MISSING_NIL_RETURN` (400) returned when the `nilReturn` field is not present in the declaration request body.
- Added new error response `MONTHLY_RETURN_NOT_SUBMITTED` (422) returned when a declaration is made with `nilReturn` as `false` but no monthly return data has been submitted.

### What impact does this have?

- Consumers must now include the `nilReturn` boolean field in all declaration requests.
- Consumers should handle the new `MISSING_NIL_RETURN` and `MONTHLY_RETURN_NOT_SUBMITTED` error codes in their error handling logic.
