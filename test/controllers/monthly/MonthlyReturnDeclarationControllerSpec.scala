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

import cats.data.EitherT
import org.apache.pekko.stream.Materializer
import org.mockito.ArgumentMatchers.{any, eq => eqTo}
import org.mockito.Mockito.*
import play.api.libs.json.{JsValue, Json}
import play.api.test.FakeRequest
import play.api.test.Helpers._
import uk.gov.hmrc.disareturns.controllers.monthly.MonthlyReturnDeclarationController
import uk.gov.hmrc.disareturns.models.common._
import uk.gov.hmrc.disareturns.models.monthly.*
import uk.gov.hmrc.disareturns.models.ppns.NotificationType
import uk.gov.hmrc.http.HttpResponse
import utils.BaseUnitSpec

import scala.concurrent.Future

class MonthlyReturnDeclarationControllerSpec extends BaseUnitSpec {

  val controller:            MonthlyReturnDeclarationController = inject[MonthlyReturnDeclarationController]
  implicit val materializer: Materializer                       = app.materializer

  val clientId          = "client-id"
  val boxId             = "box-123"
  val invalidZReference = "Z12345454"

  val nilReturnBody: JsValue = Json.toJson(MonthlyReportingNilReturn(nilReturn = false))

  "MonthlyReturnDeclarationController.declare" should {

    "return 200 OK when the declaration is successful" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      val httpResponse: HttpResponse = HttpResponse(200, "")
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.rightT[Future, ErrorResponse](httpResponse))
      when(mockPpnsService.getBoxId(any())(any()))
        .thenReturn(Future.successful(Right(Some(boxId))))
      when(mockNotificationContextService.saveContext(any(), any(), any(), any()))
        .thenReturn(Future.successful(Right((): Unit)))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      val result = call(controller.declare(validZReference), request)

      status(result)                               shouldBe OK
      (contentAsJson(result) \ "boxId").as[String] shouldBe boxId
      verify(mockReportingPeriodSource).get(eqTo(validZReference))(any())
      verify(mockMonthlyReturnEligibilityService).validateSubmissionEligibility(eqTo(validZReference))(any(), any())
      verify(mockNotificationContextService).saveContext(clientId, Some(boxId), validZReference, NotificationType.MonthlyReturn)
    }

    "return 200 OK when the declaration is successful but no boxId has been retrieved from PPNS" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      val httpResponse: HttpResponse = HttpResponse(200, "")
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.rightT[Future, ErrorResponse](httpResponse))
      when(mockPpnsService.getBoxId(any())(any()))
        .thenReturn(Future.successful(Right(None)))
      when(mockNotificationContextService.saveContext(any(), any(), any(), any()))
        .thenReturn(Future.successful(Right((): Unit)))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      val result = call(controller.declare(validZReference), request)

      status(result) shouldBe OK
    }

    "return 400 BadRequest when validation fails for zReference" in {
      authorizationForZRef()
      val request = FakeRequest(POST, s"/monthly/$invalidZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)
      val result = call(controller.declare(invalidZReference), request)
      status(result)        shouldBe BAD_REQUEST
      contentAsJson(result) shouldBe Json.toJson(InvalidZReference)

    }

    "return 400 BadRequest when the clientId is missing from the header" in {
      authorizationForZRef()
      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withJsonBody(nilReturnBody)
      val result = call(controller.declare(validZReference), request)
      status(result) shouldBe BAD_REQUEST
      val json = contentAsJson(result)
      (json \ "code").as[String]    shouldBe "BAD_REQUEST"
      (json \ "message").as[String] shouldBe "Missing required header: X-Client-ID"
    }

    "return 400 BadRequest when the request body fails validation" in {
      authorizationForZRef()
      val invalidBody = Json.obj("invalid" -> "field")
      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(invalidBody)
      val result = call(controller.declare(validZReference), request)
      status(result) shouldBe BAD_REQUEST
      val json = contentAsJson(result)
      (json \ "code").as[String]    shouldBe "MALFORMED_JSON"
      (json \ "message").as[String] shouldBe "Request body contains malformed JSON"
    }

    "return 403 Forbidden when the reporting window is closed" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Left(ReportingWindowClosed)))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      val result = call(controller.declare(validZReference), request)

      status(result) shouldBe FORBIDDEN
      val json = contentAsJson(result)
      (json \ "code").as[String]    shouldBe "REPORTING_WINDOW_CLOSED"
      (json \ "message").as[String] shouldBe "Reporting window has been closed"

    }

    "return 403 Forbidden when the obligation is closed" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Left(ObligationClosed)))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      val result = call(controller.declare(validZReference), request)

      status(result) shouldBe FORBIDDEN
      val json = contentAsJson(result)
      (json \ "code").as[String]    shouldBe "OBLIGATION_CLOSED"
      (json \ "message").as[String] shouldBe "Obligation closed"

    }

    "return 500 Internal Server Error when the call to PPNS fails" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      val httpResponse: HttpResponse = HttpResponse(200, "")
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.rightT[Future, ErrorResponse](httpResponse))
      when(mockPpnsService.getBoxId(any())(any()))
        .thenReturn(Future.successful(Left(InternalServerErr())))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      val result = call(controller.declare(validZReference), request)

      status(result) shouldBe INTERNAL_SERVER_ERROR
      val json = contentAsJson(result)
      (json \ "code").as[String]    shouldBe "INTERNAL_SERVER_ERROR"
      (json \ "message").as[String] shouldBe "There has been an issue processing your request"

    }

    "return 500 Internal Server Error when there is a failure whilst saving the notification context" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      val httpResponse: HttpResponse = HttpResponse(200, "")
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.rightT[Future, ErrorResponse](httpResponse))
      when(mockPpnsService.getBoxId(any())(any()))
        .thenReturn(Future.successful(Right(Some(boxId))))
      when(mockNotificationContextService.saveContext(any(), any(), any(), any()))
        .thenReturn(Future.successful(Left(InternalServerErr())))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      val result = call(controller.declare(validZReference), request)

      status(result)        shouldBe INTERNAL_SERVER_ERROR
      contentAsJson(result) shouldBe Json.toJson(InternalServerErr())

    }

    "audit APIDeclarationSubmitted as a success when the declaration is successful" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.rightT[Future, ErrorResponse](HttpResponse(200, "")))
      when(mockPpnsService.getBoxId(any())(any()))
        .thenReturn(Future.successful(Right(Some(boxId))))
      when(mockNotificationContextService.saveContext(any(), any(), any(), any()))
        .thenReturn(Future.successful(Right((): Unit)))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(Json.toJson(MonthlyReportingNilReturn(nilReturn = true)))

      status(call(controller.declare(validZReference), request)) shouldBe OK
      verify(mockAuditService).auditApiDeclarationSubmitted(
        eqTo(validZReference),
        any[UserDetails](),
        eqTo(MonthlyReportingPeriod(validTaxYear, validMonth)),
        eqTo(true),
        eqTo(None)
      )(any())
    }

    "audit APIDeclarationSubmitted as a success when the declaration is successful but a later step fails" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.rightT[Future, ErrorResponse](HttpResponse(200, "")))
      when(mockPpnsService.getBoxId(any())(any()))
        .thenReturn(Future.successful(Left(InternalServerErr())))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      status(call(controller.declare(validZReference), request)) shouldBe INTERNAL_SERVER_ERROR
      verify(mockAuditService).auditApiDeclarationSubmitted(any(), any(), any(), eqTo(false), eqTo(None))(any())
    }

    "audit APIDeclarationSubmitted as a failure when the submission service rejects the declaration" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.leftT[Future, HttpResponse](MonthlyReturnNotSubmitted: ErrorResponse))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      call(controller.declare(validZReference), request).futureValue
      verify(mockAuditService).auditApiDeclarationSubmitted(
        eqTo(validZReference),
        any[UserDetails](),
        eqTo(MonthlyReportingPeriod(validTaxYear, validMonth)),
        eqTo(false),
        eqTo(Some(MonthlyReturnNotSubmitted.message))
      )(any())
      verify(mockPpnsService, never()).getBoxId(any())(any())
    }

    "audit APIDeclarationSubmitted as a failure when the reporting window is closed" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Left(ReportingWindowClosed)))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      status(call(controller.declare(validZReference), request)) shouldBe FORBIDDEN
      verify(mockAuditService).auditApiDeclarationSubmitted(any(), any(), any(), any(), eqTo(Some(ReportingWindowClosed.message)))(any())
    }

    "still return 200 OK when auditing APIDeclarationSubmitted fails" in {
      authorizationForZRef()
      when(mockMonthlyReturnEligibilityService.validateSubmissionEligibility(any())(any(), any()))
        .thenReturn(Future.successful(Right(())))
      when(mockSubmissionService.declare(any(), any(), any(), any())(any()))
        .thenReturn(EitherT.rightT[Future, ErrorResponse](HttpResponse(200, "")))
      when(mockPpnsService.getBoxId(any())(any()))
        .thenReturn(Future.successful(Right(Some(boxId))))
      when(mockNotificationContextService.saveContext(any(), any(), any(), any()))
        .thenReturn(Future.successful(Right((): Unit)))
      when(mockAuditService.auditApiDeclarationSubmitted(any(), any(), any(), any(), any())(any()))
        .thenReturn(Future.failed(new RuntimeException("audit failed")))

      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(nilReturnBody)

      status(call(controller.declare(validZReference), request)) shouldBe OK
    }

    "not audit APIDeclarationSubmitted when the request body fails validation" in {
      authorizationForZRef()
      val request = FakeRequest(POST, s"/monthly/$validZReference/declaration")
        .withHeaders("X-Client-ID" -> clientId)
        .withJsonBody(Json.obj("invalid" -> "field"))

      status(call(controller.declare(validZReference), request)) shouldBe BAD_REQUEST
      verify(mockAuditService, never()).auditApiDeclarationSubmitted(any(), any(), any(), any(), any())(any())
    }
  }
}
