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

import org.apache.pekko.stream.scaladsl.Source
import org.apache.pekko.util.ByteString
import play.api.http.Status._
import play.api.test.Helpers.await
import uk.gov.hmrc.http.UpstreamErrorResponse
import uk.gov.hmrc.disareturns.connectors.monthly.MonthlyReturnSubmissionConnector
import uk.gov.hmrc.disareturns.models.common.Month
import uk.gov.hmrc.disareturns.models.monthly.*
import uk.gov.hmrc.disareturns.utils.BaseIntegrationSpec
import uk.gov.hmrc.disareturns.utils.Constants.NdjsonContentType
import uk.gov.hmrc.disareturns.utils.WiremockHelper._

import java.util.UUID

class MonthlyReturnSubmissionConnectorISpec extends BaseIntegrationSpec {

  private val taxYear      = "2026-27"
  private val month        = Month.SEP
  private val monthInt     = month.id
  private val submissionId = UUID.fromString("11111111-1111-4111-8111-111111111111")

  private val declarationsUrl    = s"/disa-returns-submission/monthly/$validZReference/$taxYear/$monthInt/declarations"
  private val createUrl          = s"/disa-returns-submission/monthly/$validZReference/$taxYear/$monthInt"
  private val submissionsUrl     = s"/disa-returns-submission/monthly/$validZReference/$taxYear/$monthInt/submissions/$submissionId"
  private val reportingStatusUrl = s"/disa-returns-submission/monthly/$validZReference/reporting-status"

  private val connector: MonthlyReturnSubmissionConnector = inject[MonthlyReturnSubmissionConnector]

  "MonthlyReturnSubmissionConnector.sendDeclaration" should {

    "return Right(HttpResponse) when disa-returns-submission returns 200 OK" in {
      stubPost(declarationsUrl, OK, "")

      val response = await(connector.sendDeclaration(validZReference, taxYear, month, nilReturnReported = false).value).value

      response.status shouldBe OK
    }

    "return Left(UpstreamErrorResponse) preserving 422 status when disa-returns-submission returns 422" in {
      val body = """{"code":"NO_SUBMISSION_DATA","error":"Cannot declare with nilReturn as false when no monthly return data has been submitted"}"""
      stubPost(declarationsUrl, UNPROCESSABLE_ENTITY, body)

      val err = await(connector.sendDeclaration(validZReference, taxYear, month, nilReturnReported = false).value).left.value

      err.statusCode shouldBe UNPROCESSABLE_ENTITY
      err.message      should include(body)
    }

    "return Left(UpstreamErrorResponse) when disa-returns-submission returns 500" in {
      stubPost(declarationsUrl, INTERNAL_SERVER_ERROR, """{"error":"Internal server error"}""")

      val err = await(connector.sendDeclaration(validZReference, taxYear, month, nilReturnReported = false).value).left.value

      err.statusCode shouldBe INTERNAL_SERVER_ERROR
    }
  }

  "MonthlyReturnSubmissionConnector.ensureMonthlyReturnExists" should {

    "return Right(HttpResponse) with the created submissionId when disa-returns-submission returns 201 Created" in {
      stubPost(createUrl, CREATED, """{"submissionId":"abc-123"}""")

      val response = await(connector.ensureMonthlyReturnExists(validZReference, taxYear, month, nilReturn = false)).value

      response.status                             shouldBe CREATED
      (response.json \ "submissionId").as[String] shouldBe "abc-123"
    }

    "return Left(UpstreamErrorResponse) preserving 409 status when disa-returns-submission returns 409 Conflict" in {
      stubPost(createUrl, CONFLICT, """{"submissionId":"existing-id"}""")

      val err = await(connector.ensureMonthlyReturnExists(validZReference, taxYear, month, nilReturn = false)).left.value

      err.statusCode shouldBe CONFLICT
      verifyPost(createUrl, count = 1)
    }

    "return Left(UpstreamErrorResponse) when disa-returns-submission returns 503" in {
      stubPost(createUrl, SERVICE_UNAVAILABLE, "")

      val err = await(connector.ensureMonthlyReturnExists(validZReference, taxYear, month, nilReturn = false)).left.value

      err.statusCode shouldBe SERVICE_UNAVAILABLE
      verifyPost(createUrl, count = 1)
    }
  }

  "MonthlyReturnSubmissionConnector.sendSubmission" should {

    val ndjsonSource: Source[ByteString, _] = Source.single(ByteString("""{"nino":"AB000001C","accountNumber":"STD000001"}""" + "\n"))

    "return Right(()) when disa-returns-submission returns 200 OK" in {
      stubPut(submissionsUrl, OK, "")

      await(connector.sendSubmission(validZReference, taxYear, month, submissionId, ndjsonSource)) shouldBe Right(())
    }

    "return Left(UpstreamErrorResponse) when disa-returns-submission returns 503" in {
      stubPut(submissionsUrl, SERVICE_UNAVAILABLE, "")

      val err = await(connector.sendSubmission(validZReference, taxYear, month, submissionId, ndjsonSource)).left.value

      err.statusCode shouldBe SERVICE_UNAVAILABLE
      verifyPut(submissionsUrl, count = 1)
    }

    "return a client error" in {
      stubPut(submissionsUrl, BAD_REQUEST, "bad request")
      await(connector.sendSubmission(validZReference, taxYear, month, submissionId, ndjsonSource)).left.value.statusCode shouldBe BAD_REQUEST
      verifyPut(submissionsUrl, count = 1)
    }
  }

  "MonthlyReturnSubmissionConnector.getMonthlyReturnReportingStatus" should {
    "return a successful reporting status response" in {
      stubGet(reportingStatusUrl, OK, """{"reportingWindowOpen":true,"obligationClosed":false}""")
      val response = await(connector.getMonthlyReturnReportingStatus(validZReference).value).value
      response.status                                     shouldBe OK
      (response.json \ "reportingWindowOpen").as[Boolean] shouldBe true
      verifyGet(reportingStatusUrl, count = 1)
    }

    "return a server error" in {
      stubGet(reportingStatusUrl, INTERNAL_SERVER_ERROR, "failed")
      await(connector.getMonthlyReturnReportingStatus(validZReference).value).left.value.statusCode shouldBe INTERNAL_SERVER_ERROR
      verifyGet(reportingStatusUrl, count = 1)
    }

    "return a client error" in {
      stubGet(reportingStatusUrl, BAD_REQUEST, "bad request")
      await(connector.getMonthlyReturnReportingStatus(validZReference).value).left.value.statusCode shouldBe BAD_REQUEST
      verifyGet(reportingStatusUrl, count = 1)
    }
  }

  "MonthlyReturnSubmissionConnector.getMonthlyReturn" should {
    "return the monthly return when disa-returns-submission returns 200 OK" in {
      stubGet(
        createUrl,
        OK,
        s"""{
          |  "zReference": "Z1234",
          |  "submissionId": "abc-123",
          |  "taxYear": "2026-27",
          |  "month": 9,
          |  "nilReturn": false,
          |  "submissions": [
          |    {"reference": "ref-1", "status": "STORED", "submissionDetails": {"fileName": "ref-1", "fileMimeType": "$NdjsonContentType", "checksum": "abc", "size": 100, "numberOfEntries": 2}},
          |    {"reference": "ref-2", "status": "CREATED"}
          |  ]
          |}""".stripMargin
      )
      await(connector.getMonthlyReturn(validZReference, taxYear, month)) shouldBe Some(
        MonthlyReturn("abc-123", Seq(MonthlyReturnSubmission(Some(MonthlyReturnSubmissionDetails(2L))), MonthlyReturnSubmission(None)))
      )
    }

    "return None when disa-returns-submission returns 404 Not Found" in {
      stubGet(createUrl, NOT_FOUND, "")
      await(connector.getMonthlyReturn(validZReference, taxYear, month)) shouldBe None
    }

    "fail with UpstreamErrorResponse when disa-returns-submission returns 503" in {
      stubGet(createUrl, SERVICE_UNAVAILABLE, "")
      intercept[UpstreamErrorResponse](await(connector.getMonthlyReturn(validZReference, taxYear, month))).statusCode shouldBe SERVICE_UNAVAILABLE
    }
  }

}
