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

package uk.gov.hmrc.disareturns.services

import play.api.Logging
import play.api.libs.json.JsValue
import uk.gov.hmrc.disareturns.connectors.PpnsConnector
import uk.gov.hmrc.disareturns.models.common.{ErrorResponse, InternalServerErr}
import uk.gov.hmrc.disareturns.models.ppns.NotificationType.NotificationType
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class PpnsService @Inject() (ppnsConnector: PpnsConnector, notificationContextService: NotificationContextService)(implicit ec: ExecutionContext)
    extends Logging {

  def getBoxId(clientId: String)(implicit hc: HeaderCarrier): Future[Either[ErrorResponse, Option[String]]] = {
    logger.info(s"[PpnsService][getBoxId] Getting boxId for clientId: [$clientId]")
    ppnsConnector.getBox(clientId).map {
      case Right(boxOpt) => Right(boxOpt)
      case Left(_)       => Left(InternalServerErr())
    }
  }

  def sendNotification(
    zReference:       String,
    notificationType: NotificationType,
    payload:          JsValue
  )(implicit hc:      HeaderCarrier): Future[Unit] =
    retrieveBoxId(zReference, notificationType).flatMap {
      case Some(boxId) => ppnsConnector.sendNotification(boxId, payload)
      case None =>
        logger.warn(s"[PpnsService][sendNotification] Unable to send $notificationType notification: no boxId found for $zReference")
        Future.successful(())
    }

  private def retrieveBoxId(
    zReference:       String,
    notificationType: NotificationType
  )(implicit hc:      HeaderCarrier): Future[Option[String]] =
    notificationContextService.retrieveContext(zReference, notificationType).flatMap {
      case None =>
        logger.warn(s"[PpnsService][retrieveBoxId] No $notificationType notification context found for Z-reference: $zReference")
        Future.successful(None)
      case Some(notificationContext) =>
        notificationContext.boxId match {
          case Some(boxId) => Future.successful(Some(boxId))
          case None =>
            getBoxId(notificationContext.clientId).map {
              case Right(Some(boxId)) => Some(boxId)
              case Right(None) =>
                logger.warn(
                  s"[PpnsService][retrieveBoxId] No boxId found for clientId: ${notificationContext.clientId} and zReference: ${notificationContext.zReference}"
                )
                None
              case Left(err) =>
                logger.warn(s"[PpnsService][retrieveBoxId] Failed to a retrieve boxId: $err")
                None
            }
        }
    }

}
