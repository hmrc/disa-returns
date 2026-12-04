/*
 * Copyright 2023 HM Revenue & Customs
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

package services

import org.mockito.Mockito.*
import play.api.libs.json.Json
import uk.gov.hmrc.disareturns.models.common.InternalServerErr
import uk.gov.hmrc.disareturns.models.ppns.{NotificationContext, NotificationType}
import uk.gov.hmrc.disareturns.services.PpnsService
import uk.gov.hmrc.http.UpstreamErrorResponse
import utils.BaseUnitSpec

import scala.concurrent.Future

class PpnsServiceSpec extends BaseUnitSpec {

  private val testClientId     = "123456"
  private val testBoxId        = "Box1"
  private val notificationType = NotificationType.MonthlyReturn
  private val payload          = Json.toJson(reconciliationReportReadyNotification)

  val service                     = new PpnsService(mockPpnsConnector, mockNotificationContextService)
  private val notificationContext = NotificationContext(testClientId, None, validZReference, notificationType)

  "PpnsService.getBoxId" should {

    "return Right(Some(boxId)) when ppnsConnector returns a box successfully" in {

      when(mockPpnsConnector.getBox(testClientId))
        .thenReturn(Future.successful(Right(Some(testBoxId))))

      val result = service.getBoxId(testClientId).futureValue

      result shouldBe Right(Some(testBoxId))
    }

    "return Right(None) when ppnsConnector returns no box" in {
      when(mockPpnsConnector.getBox(testClientId))
        .thenReturn(Future.successful(Right(None)))

      val result = service.getBoxId(testClientId).futureValue

      result shouldBe Right(None)
    }

    "return Left(InternalServerErr) when ppnsConnector returns an error" in {
      val error = UpstreamErrorResponse("Internal Server Error", 500)

      when(mockPpnsConnector.getBox(testClientId))
        .thenReturn(Future.successful(Left(error)))

      val result = service.getBoxId(testClientId).futureValue

      result shouldBe Left(InternalServerErr())
    }
  }

  "PpnsService.sendNotification" should {

    "successfully send a notification" in {
      when(mockNotificationContextService.retrieveContext(validZReference, notificationType))
        .thenReturn(Future.successful(Some(notificationContext.copy(boxId = Some(testBoxId)))))
      when(mockPpnsConnector.sendNotification(testBoxId, payload))
        .thenReturn(Future.successful(()))
      service.sendNotification(validZReference, notificationType, payload).futureValue shouldBe ()
      verify(mockPpnsConnector).sendNotification(testBoxId, payload)
    }

    "successfully send a notification after retrieving the boxId from ppns" in {
      when(mockNotificationContextService.retrieveContext(validZReference, notificationType))
        .thenReturn(Future.successful(Some(notificationContext)))
      when(mockPpnsConnector.getBox(notificationContext.clientId))
        .thenReturn(Future.successful(Right(Some(testBoxId))))
      when(mockPpnsConnector.sendNotification(testBoxId, payload))
        .thenReturn(Future.successful(()))
      service.sendNotification(validZReference, notificationType, payload).futureValue shouldBe ()

    }

    "not send a notification when no notification context exists" in {
      when(mockNotificationContextService.retrieveContext(validZReference, notificationType))
        .thenReturn(Future.successful(None))
      service.sendNotification(validZReference, notificationType, payload).futureValue shouldBe ()
    }

    "not send a notification after failing to retrieving a boxId is from ppns" in {
      when(mockNotificationContextService.retrieveContext(validZReference, notificationType))
        .thenReturn(Future.successful(Some(notificationContext)))
      when(mockPpnsConnector.getBox(notificationContext.clientId))
        .thenReturn(Future.successful(Right(None)))
      service.sendNotification(validZReference, notificationType, payload).futureValue shouldBe ()

    }

    "not send a notification if ppns returns an upstream error response when attempting to retrieve a boxId" in {
      when(mockNotificationContextService.retrieveContext(validZReference, notificationType))
        .thenReturn(Future.successful(Some(notificationContext)))
      when(mockPpnsConnector.getBox(notificationContext.clientId))
        .thenReturn(Future.successful(Left(UpstreamErrorResponse("Internal Server Error", 500))))
      service.sendNotification(validZReference, notificationType, payload).futureValue shouldBe ()

    }
  }
}
