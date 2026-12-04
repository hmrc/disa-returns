
# disa-returns

This application is responsible for receiving monthly and annual returns from ISA Managers.

This application acts as a protected zone service to support the frontend UI journey where ISA Managers can upload their
returns using Upscan, as well as providing API platforms endpoints for ISA Managers who have chosen to integrate with
the API instead.

### Before running the app

This repository relies on having mongodb running locally. You can start it with:

```bash
# first check to see if mongo is already running
docker ps | grep mongodb

# if not, start it
docker run --restart unless-stopped --name mongodb -p 27017:27017 -d percona/percona-server-mongodb:7.0 --replSet rs0
```

Reference instructions for [setting up docker](https://docs.tax.service.gov.uk/mdtp-handbook/documentation/developer-set-up/install-docker.html) and [running mongodb](https://docs.tax.service.gov.uk/mdtp-handbook/documentation/developer-set-up/set-up-mongodb.html#install-mongodb-applesilicon-mac).

### Running the app

```bash
sbt run -Dapplication.router=testOnlyDoNotUseInAppConf.Routes
```

```bash
# Run the app locally with service manager
sm2 --start DISA_RETURNS_ALL
```

```bash
curl http://localhost:1200/api/definition
```

### Performance tests

Run with test-only routes, extended Z-references, and enrolment matching disabled:

```bash
sbt -Dplay.http.router=testOnlyDoNotUseInAppConf.Routes -Dapplication.router=testOnlyDoNotUseInAppConf.Routes -Dfeatures.enrolment-verification-enabled=false -Dfeatures.strict-z-reference-validation-enabled=false run
```

### Enrolment verification

The `features.enrolment-verification-enabled` flag controls whether authenticated API requests must have an active
`HMRC-DISA-ORG` enrolment whose `ZREF` identifier matches the Z-reference in the request path. It defaults to `true`.
When disabled, requests must still be authenticated, but the DISA enrolment and Z-reference match are not checked. The
deployment configuration disables enrolment verification in External Test.

### Z-reference validation

The `features.strict-z-reference-validation-enabled` flag controls the accepted Z-reference length. It defaults to
`true`, which accepts `Z` followed by four or six digits. When disabled, loose validation accepts references containing
between four and eight digits. Validation is case-insensitive and valid references are normalized to uppercase.

### Monthly return error limit

The `monthly-return.maxErrors` setting caps the number of record validation errors returned in a single monthly return
submission response. It defaults to `200`. Every issue found in each record is reported. If the limit is changed, the `200` stated in the API specification
(`resources/public/api/conf/1.0/application.yaml`) should be updated to match.

### Running the test suite

To run the unit tests:

```bash
sbt test
```

To run the integration tests:

```bash
sbt it/test
```

#### Delete Reconciliation Report Ready Callback Data

```text
POST /test-only/monthly
Content-Type: application/json
```

```json
{
  "zReferences": ["Z1000", "Z1001"]
}
```

The endpoint deletes reconciliation-report-ready callback data only for the supplied normalized Z-references. It returns
`204 No Content` on success and `400 Bad Request` for an empty or invalid body. It must not run during active traffic for
those Z-references.

### Notification contexts

The `notificationContext` collection stores one recipient context per `(zReference, notificationType)`.
`MonthlyReturn` is the only supported type.

### API Paths

Monthly-return API paths are periodless. The current routes are:

- `POST /monthly/:zReference`
- `POST /monthly/:zReference/declaration`
- `GET /monthly/:zReference/results?cursor=:cursor&limit=:limit`
- `POST /callback/monthly/:zReference` (reconciliation report ready callback)

Tax year and month are derived by the service rather than supplied as path parameters.
The reconciliation report ready callback does not accept a request body.

The reconciliation results endpoint uses cursor pagination. Both query parameters are optional: `limit` defaults to 200,
while `cursor` is the opaque `nextCursor` value from the previous response. Responses
contain `returnResults` and include an encrypted, URL-safe `nextCursor` only when more results are available.
If a custom limit is used, the same limit must be supplied with each subsequent cursor request.

With the production router, the previous monthly reporting period is always derived from this service's system clock.
When the test-only router is enabled, the service reads the optional clock override from
`GET /disa-returns-submission/test-only/overrides/:zReference` in `disa-returns-submission`. It uses the override's
`clock.date` when present and its local system clock when `clock` is absent or null. An unavailable or invalid response
still fails the request. Reporting-window status continues to use its dedicated endpoint.

### Before you commit

This service leverages scalaFmt to ensure that the code is formatted correctly.

Before you commit, please run the following commands to check that the code is formatted correctly:

```bash
# checks all source files are correctly formatted
sbt scalafmtCheckAll

# checks all sbt files are correctly formatted
sbt scalafmtSbtCheck

# if checks fail, you can format with the following commands

# formats all source files
sbt scalafmtAll

# formats all sbt files
sbt scalafmtSbt

# formats just the main source files (excludes test and configuration files)
sbt scalafmt
```

## Viewing the API specifications

*For internal HMRC developers.*

This repository contains API definitions for the DSA Returns API, deployed to the API platform.

To view and test this documentation locally, follow the instructions below.

```zsh
# Run the API platform devhub preview locally with service manager
sm2 -start DEVHUB_PREVIEW_OPENAPI

# Run disa returns locally with test-only routes enabled
sbt run -Dapplication.router=testOnlyDoNotUseInAppConf.Routes

# Open the API platform devhub preview in your browser
open http://localhost:9680/api-documentation/docs/openapi/preview/
```

From this page, you can enter the fully qualified url of the documentation you wish to view, for example:

```
http://localhost:1200/api/conf/1.0/application.yaml
```

### Further documentation

You can view further information regarding this service via our [service guide](#).

### License

This code is open source software licensed under the [Apache 2.0 License]("http://www.apache.org/licenses/LICENSE-2.0.html").
