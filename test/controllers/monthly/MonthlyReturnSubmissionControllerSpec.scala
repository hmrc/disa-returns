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

package controllers.monthly

import org.apache.pekko.stream.scaladsl.Source
import org.apache.pekko.util.ByteString
import org.mockito.ArgumentMatchers.{eq => eqTo, _}
import org.mockito.Mockito._
import play.api.http.HeaderNames.CONTENT_TYPE
import play.api.libs.json._
import play.api.mvc.Request
import play.api.test.FakeRequest
import play.api.test.Helpers._
import uk.gov.hmrc.disareturns.controllers.monthly.MonthlyReturnSubmissionController
import uk.gov.hmrc.disareturns.models.common._
import uk.gov.hmrc.disareturns.models.monthly.*
import uk.gov.hmrc.disareturns.utils.Constants.NdjsonContentType
import utils.BaseUnitSpec

import play.api.libs.Files.{SingletonTemporaryFileCreator, TemporaryFile}
import java.time.Duration
import scala.concurrent.Future

class MonthlyReturnSubmissionControllerSpec extends BaseUnitSpec {

  val controller: MonthlyReturnSubmissionController = inject[MonthlyReturnSubmissionController]

  val metrics         = MonthlySubmissionValidationMetrics(numberOfEntries = 1L, requestSize = 300L, requestValidationTime = Duration.ofMillis(5))
  val reportingPeriod = MonthlyReportingPeriod(validTaxYear, validMonth)

  def invalidSubmission(error: MonthlyReturnSecondLevelValidationFailure): MonthlyInvalidSubmission =
    MonthlyInvalidSubmission(
      error,
      error.errors.groupBy(_.code).map { case (code, errs) => MonthlySubmissionErrorVolume(code, errs.size) }.toSeq,
      metrics
    )

  val ndJsonLine =
    """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

  def fakeRequestWithStream(ndJsonString: String = ndJsonLine): Request[Source[ByteString, _]] = FakeRequest()
    .withBody(Source.single(ByteString(ndJsonString + "\n")))
    .withHeaders(CONTENT_TYPE -> NdjsonContentType)

  "ReturnsSubmissionController#submit" should {

    "return 204 when processing is successful" in {
      val tempFile: TemporaryFile = SingletonTemporaryFileCreator.create("test-submit-", ".ndjson")

      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(Future.successful(Right(MonthlyValidatedSubmission(tempFile, metrics))))
      when(mockSubmissionService.submitMonthlyReturn(any(), any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(Right(())))

      val result = controller.submit(validZReference)(fakeRequestWithStream())

      status(result) shouldBe NO_CONTENT
      verify(mockReportingPeriodSource).get(eqTo(validZReference))(any())
      verify(mockMonthlyReturnEligibilityService).validateSubmissionEligibility(eqTo(validZReference))(any(), any())

      val auditThenSubmit = org.mockito.Mockito.inOrder(mockAuditService, mockSubmissionService)
      auditThenSubmit
        .verify(mockAuditService)
        .auditApiValidation(
          eqTo(validZReference),
          any(),
          eqTo(reportingPeriod),
          eqTo(metrics),
          eqTo(Seq.empty)
        )(any())
      auditThenSubmit.verify(mockSubmissionService).submitMonthlyReturn(any(), any(), any(), any(), any())(any())
    }

    "return 204 when auditing APIValidation fails" in {
      val tempFile: TemporaryFile = SingletonTemporaryFileCreator.create("test-submit-", ".ndjson")

      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(Future.successful(Right(MonthlyValidatedSubmission(tempFile, metrics))))
      when(mockSubmissionService.submitMonthlyReturn(any(), any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(Right(())))
      when(mockAuditService.auditApiValidation(any(), any(), any(), any(), any())(any()))
        .thenReturn(Future.failed(new RuntimeException("audit failed")))

      val result = controller.submit(validZReference)(fakeRequestWithStream())

      status(result) shouldBe NO_CONTENT
    }

    "return 400 for FirstLevelValidationException - missing accountNumber" in {
      val ndJsonLineError =
        """{"nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(
          Future.successful(Left(MonthlyInvalidSubmission(MonthlyReturnFirstLevelValidationFailure(NinoOrAccountNumMissingErr), Seq.empty, metrics)))
        )

      val result = controller.submit(validZReference).apply(fakeRequestWithStream(ndJsonLineError))

      status(result)                                 shouldBe BAD_REQUEST
      (contentAsJson(result) \ "code").as[String]    shouldBe "NINO_OR_ACC_NUM_MISSING"
      (contentAsJson(result) \ "message").as[String] shouldBe "All models sent must include an account number and nino in order to process correctly"
    }

    "audit APIValidation failure with error details when validation fails" in {
      val errorVolumes = Seq(MonthlySubmissionErrorVolume(NinoOrAccountNumMissingErr.code, 2), MonthlySubmissionErrorVolume("MISSING_FIRST_NAME", 1))

      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(
          Future.successful(
            Left(MonthlyInvalidSubmission(MonthlyReturnFirstLevelValidationFailure(NinoOrAccountNumMissingErr), errorVolumes, metrics))
          )
        )

      val result = controller.submit(validZReference).apply(fakeRequestWithStream())

      status(result) shouldBe BAD_REQUEST
      verify(mockAuditService).auditApiValidation(
        eqTo(validZReference),
        any(),
        eqTo(reportingPeriod),
        eqTo(metrics),
        eqTo(errorVolumes)
      )(any())
      verify(mockSubmissionService, never()).submitMonthlyReturn(any(), any(), any(), any(), any())(any())
    }

    "return 400 for SecondLevelValidationException - invalid DOB" in {
      val ndJsonLine =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-0-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(
          Future.successful(
            Left(
              invalidSubmission(
                MonthlyReturnSecondLevelValidationFailure(
                  Seq(
                    SecondLevelValidationError(
                      nino = "AB000001C",
                      accountNumber = "STD000001",
                      code = "INVALID_DATE_OF_BIRTH",
                      message = "Date of birth is not formatted correctly"
                    )
                  )
                )
              )
            )
          )
        )

      val result = controller.submit(validZReference).apply(fakeRequestWithStream(ndJsonLine))
      val json   = contentAsJson(result)

      status(result)                shouldBe BAD_REQUEST
      (json \ "code").as[String]    shouldBe "VALIDATION_FAILURE"
      (json \ "message").as[String] shouldBe "One or more models failed validation"

      val errors = (json \ "errors").as[Seq[JsValue]]
      errors should have size 1

      val error = errors.head
      (error \ "nino").as[String]          shouldBe "AB000001C"
      (error \ "accountNumber").as[String] shouldBe "STD000001"
      (error \ "code").as[String]          shouldBe "INVALID_DATE_OF_BIRTH"
      (error \ "message").as[String]       shouldBe "Date of birth is not formatted correctly"
    }

    "return 400 for SecondLevelValidationException - invalid DOB & firstName - should only return first failure for each model" in {
      val ndJsonLine =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"","middleName":null,"lastName":"LastA","dateOfBirth":"1980-0-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(
          Future.successful(
            Left(
              invalidSubmission(
                MonthlyReturnSecondLevelValidationFailure(
                  Seq(
                    SecondLevelValidationError(
                      nino = "AB000001C",
                      accountNumber = "STD000001",
                      code = "INVALID_DATE_OF_BIRTH",
                      message = "Date of birth is not formatted correctly"
                    )
                  )
                )
              )
            )
          )
        )

      val result = controller.submit(validZReference).apply(fakeRequestWithStream(ndJsonLine))
      val json   = contentAsJson(result)

      status(result)                shouldBe BAD_REQUEST
      (json \ "code").as[String]    shouldBe "VALIDATION_FAILURE"
      (json \ "message").as[String] shouldBe "One or more models failed validation"

      val errors = (json \ "errors").as[Seq[JsValue]]
      errors should have size 1

      val error = errors.head
      (error \ "nino").as[String]          shouldBe "AB000001C"
      (error \ "accountNumber").as[String] shouldBe "STD000001"
      (error \ "code").as[String]          shouldBe "INVALID_DATE_OF_BIRTH"
      (error \ "message").as[String]       shouldBe "Date of birth is not formatted correctly"
    }

    "return 400 for SecondLevelValidationException - invalid DOB & firstName in two different models - should report both errors" in {
      val ndJsonLine =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"First","middleName":null,"lastName":"LastA","dateOfBirth":"1980-0-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}
          |{"accountNumber":"STD000002","nino":"AB000002C","firstName":"","middleName":"MiddleB","lastName":"LastB","dateOfBirth":"1980-01-03","isaType":"CASH","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"accountNumberOfTransferringAccount":"OLD000002","amountTransferred":5000.00,"flexibleIsa":true}
          |""".stripMargin

      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(
          Future.successful(
            Left(
              invalidSubmission(
                MonthlyReturnSecondLevelValidationFailure(
                  Seq(
                    SecondLevelValidationError(
                      nino = "AB000001C",
                      accountNumber = "STD000001",
                      code = "INVALID_DATE_OF_BIRTH",
                      message = "Date of birth is not formatted correctly"
                    ),
                    SecondLevelValidationError(
                      nino = "AB000002C",
                      accountNumber = "STD000002",
                      code = "INVALID_FIRST_NAME",
                      message = "First name must not be empty"
                    )
                  )
                )
              )
            )
          )
        )

      val result = controller.submit(validZReference).apply(fakeRequestWithStream(ndJsonLine))
      val json   = contentAsJson(result)

      status(result) shouldBe BAD_REQUEST

      (json \ "code").as[String]    shouldBe "VALIDATION_FAILURE"
      (json \ "message").as[String] shouldBe "One or more models failed validation"

      val errors = (json \ "errors").as[Seq[JsValue]]
      errors should have size 2

      val error1 = errors.find(e => (e \ "nino").as[String] == "AB000001C").get
      (error1 \ "accountNumber").as[String] shouldBe "STD000001"
      (error1 \ "code").as[String]          shouldBe "INVALID_DATE_OF_BIRTH"
      (error1 \ "message").as[String]       shouldBe "Date of birth is not formatted correctly"

      val error2 = errors.find(e => (e \ "nino").as[String] == "AB000002C").get
      (error2 \ "accountNumber").as[String] shouldBe "STD000002"
      (error2 \ "code").as[String]          shouldBe "INVALID_FIRST_NAME"
      (error2 \ "message").as[String]       shouldBe "First name must not be empty"
    }

    "return 401 Unauthorised  when ETMP responds with an unauthorised error" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Left(UnauthorisedErr)))

      val result = controller.submit(validZReference).apply(fakeRequestWithStream())

      status(result)                                 shouldBe UNAUTHORIZED
      (contentAsJson(result) \ "message").as[String] shouldBe "Unauthorised"
      (contentAsJson(result) \ "code").as[String]    shouldBe "UNAUTHORISED"
    }

    "return 403 when ETMP returns ErrorResponse" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Left(ObligationClosed)))

      val result = controller.submit(validZReference).apply(fakeRequestWithStream())

      status(result)                                 shouldBe FORBIDDEN
      (contentAsJson(result) \ "code").as[String]    shouldBe "OBLIGATION_CLOSED"
      (contentAsJson(result) \ "message").as[String] shouldBe "Obligation closed"
      verify(mockAuditService, never()).auditApiValidation(any(), any(), any(), any(), any())(any())
    }

    "return 500 when submission returns unexpected error, having already audited APIValidation as a success" in {
      val tempFile: TemporaryFile = SingletonTemporaryFileCreator.create("test-submit-", ".ndjson")

      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockStreamingParserService.processToTempFile(any()))
        .thenReturn(Future.successful(Right(MonthlyValidatedSubmission(tempFile, metrics))))
      when(mockSubmissionService.submitMonthlyReturn(any(), any(), any(), any(), any())(any()))
        .thenReturn(Future.successful(Left(InternalServerErr())))

      val result = controller.submit(validZReference)(fakeRequestWithStream())

      status(result)        shouldBe INTERNAL_SERVER_ERROR
      contentAsJson(result) shouldBe Json.toJson(InternalServerErr())
      verify(mockAuditService).auditApiValidation(
        eqTo(validZReference),
        any(),
        eqTo(reportingPeriod),
        eqTo(metrics),
        eqTo(Seq.empty)
      )(any())
    }

    "return 500 for unexpected errors" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(
        mockStreamingParserService.processToTempFile(any[Source[ByteString, _]])
      ).thenReturn(Future.failed(new RuntimeException("boom")))

      val result = controller.submit(validZReference).apply(fakeRequestWithStream())
      status(result)        shouldBe INTERNAL_SERVER_ERROR
      contentAsJson(result) shouldBe Json.toJson(InternalServerErr())
    }
  }
}
