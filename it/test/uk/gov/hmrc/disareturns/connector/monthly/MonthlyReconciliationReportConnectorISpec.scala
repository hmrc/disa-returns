/*
 * Copyright 2025 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.disareturns.connector.monthly

import play.api.http.Status.*
import play.api.test.Helpers.await
import uk.gov.hmrc.disareturns.connectors.monthly.MonthlyReconciliationReportConnector
import uk.gov.hmrc.disareturns.models.common.Month
import uk.gov.hmrc.disareturns.utils.BaseIntegrationSpec
import uk.gov.hmrc.disareturns.utils.WiremockHelper._

class MonthlyReconciliationReportConnectorISpec extends BaseIntegrationSpec {

  private val taxYear   = "2026-27"
  private val month     = Month.JAN
  private val connector = inject[MonthlyReconciliationReportConnector]

  "MonthlyReconciliationReportConnector.retrieveReconciliationReport" should {

    val rawCursor          = "raw-cursor"
    val limit              = 200
    val reportRetrievalUrl = s"/monthly/$validZReference/$taxYear/${month.toString}/results?limit=$limit&cursor=$rawCursor"
    val reconciliationReport =
      """
            |{
            | "returnResults": {
            |   "accountNumber": 123,
            |   "nino": ABC123,
            |   "issueIdentified": {
            |     "code": "OVER_SUBSCRIBED",
            |     "amount": 1823.76
            |   }
            | }
            |}
        """.stripMargin

    "return Right(HttpResponse) when Reporting returns 200 OK" in {
      stubGet(reportRetrievalUrl, OK, reconciliationReport)

      val response =
        await(connector.retrieveReconciliationReport(validZReference, taxYear, month, Some(rawCursor), limit).value).value

      response.status shouldBe OK
      response.body   shouldBe reconciliationReport
    }

    "return Left(UpstreamErrorResponse) when Reporting returns an error status (401)" in {
      stubGet(reportRetrievalUrl, UNAUTHORIZED, """{"error":"Not authorised"}""")

      val err =
        await(connector.retrieveReconciliationReport(validZReference, taxYear, month, Some(rawCursor), limit).value).left.value

      err.statusCode shouldBe UNAUTHORIZED
      err.message      should include("Not authorised")
      verifyGet(reportRetrievalUrl, count = 1)
    }

    "return a server error after one request" in {
      stubGet(reportRetrievalUrl, INTERNAL_SERVER_ERROR, "failed")
      await(
        connector.retrieveReconciliationReport(validZReference, taxYear, month, Some(rawCursor), limit).value
      ).left.value.statusCode shouldBe INTERNAL_SERVER_ERROR
      verifyGet(reportRetrievalUrl, count = 1)
    }

    "return Left(UpstreamErrorResponse) when the call fails with an unexpected exception" in {
      val err =
        await(connector.retrieveReconciliationReport("non-existent", "nope", month, Some(rawCursor), limit).value).left.value

      err.statusCode shouldBe NOT_FOUND
      err.message      should include("No response could be served as there are no stub mappings in this WireMock instance.")
    }
  }
}
