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

package uk.gov.hmrc.disareturns.controllers.monthly

import cats.data.EitherT
import cats.implicits._
import com.google.inject.Inject
import jakarta.inject.Singleton
import play.api.Logging
import play.api.libs.json.{JsError, JsValue, Json}
import play.api.mvc.{Action, ControllerComponents, Request}
import uk.gov.hmrc.disareturns.controllers.actionBuilders._
import uk.gov.hmrc.disareturns.models.common.*
import uk.gov.hmrc.disareturns.models.monthly.*
import uk.gov.hmrc.disareturns.models.ppns.NotificationType
import uk.gov.hmrc.disareturns.services.{NotificationContextService, PpnsService}
import uk.gov.hmrc.disareturns.services.monthly.*
import uk.gov.hmrc.disareturns.utils.{HttpHelper, ValidationHelper}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import scala.concurrent.{ExecutionContext, Future}
import scala.util.control.NonFatal

@Singleton
class MonthlyReturnDeclarationController @Inject() (
  cc:                         ControllerComponents,
  eligibilityService:         MonthlyReturnEligibilityService,
  ppnsService:                PpnsService,
  submissionService:          MonthlyReturnSubmissionService,
  reportingPeriodSource:      MonthlyReportingPeriodSource,
  notificationContextService: NotificationContextService,
  authAction:                 AuthAction,
  clientIdAction:             ClientIdAction,
  strictJsonBodyParser:       MonthlyDeclarationJsonBodyParser,
  validationHelper:           ValidationHelper,
  auditService:               MonthlyReturnAuditService
)(implicit ec:                ExecutionContext)
    extends BackendController(cc)
    with Logging {

  def declare(zReference: String): Action[JsValue] =
    validationHelper.validateZReference(zReference) match {
      case Left(errors) =>
        Action(strictJsonBodyParser) { (_: Request[JsValue]) =>
          BadRequest(Json.toJson(errors))
        }
      case Right(zReference) =>
        (
          Action(strictJsonBodyParser)
            andThen authAction(zReference)
            andThen clientIdAction
        ).async { implicit request: DeclarationRequest[JsValue] =>
          implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequest(request)
          request.body.validate[MonthlyReportingNilReturn] match {
            case JsError(_) =>
              Future.successful(BadRequest(Json.toJson(MalformedJsonFailureErr(message = "Request body contains malformed JSON"))))
            case _ =>
              val nilReturnReported = request.body.as[MonthlyReportingNilReturn].nilReturn
              reportingPeriodSource.get(zReference).flatMap { reportingPeriod =>
                val declaration = for {
                  _ <- EitherT(eligibilityService.validateSubmissionEligibility(zReference))
                  _ <- submissionService.declare(zReference, reportingPeriod.taxYear, reportingPeriod.month, nilReturnReported)
                } yield ()

                val result = for {
                  _ <- EitherT(declaration.value.map { declarationResult =>
                         auditDeclarationSubmitted(
                           zReference,
                           request.userDetails,
                           reportingPeriod,
                           nilReturnReported,
                           declarationResult.left.toOption.map(_.message)
                         )
                         declarationResult
                       })
                  boxIdResponse <- EitherT(ppnsService.getBoxId(request.clientId))
                } yield boxIdResponse

                result.value.flatMap {
                  case Left(error) =>
                    logger.error(
                      s"[MonthlyReturnDeclarationController][declare] Failed to declare return for IM ref: [$zReference] for [${reportingPeriod.month}][${reportingPeriod.taxYear}] with error: [$error]"
                    )
                    Future.successful(HttpHelper.toHttpError(error))
                  case Right(optBoxId) =>
                    notificationContextService.saveContext(request.clientId, optBoxId, zReference, NotificationType.MonthlyReturn).map {
                      case Left(error) =>
                        logger.error(
                          s"[MonthlyReturnDeclarationController][declare] Failed to save notification context for IM ref: [$zReference] for [${reportingPeriod.month}][${reportingPeriod.taxYear}], error: [$error]"
                        )
                        HttpHelper.toHttpError(error)
                      case Right(_) =>
                        logger
                          .info(
                            s"[MonthlyReturnDeclarationController][declare] Declaration of return successful for IM ref: [$zReference] for [${reportingPeriod.month}][${reportingPeriod.taxYear}]"
                          )
                        Ok(Json.toJson(MonthlyReturnDeclarationResponse(optBoxId)))
                    }
                }
              }
          }
        }
    }

  private def auditDeclarationSubmitted(
    zReference:      String,
    userDetails:     UserDetails,
    reportingPeriod: MonthlyReportingPeriod,
    nilReturn:       Boolean,
    failureReason:   Option[String]
  )(implicit hc:     HeaderCarrier): Unit =
    auditService
      .auditApiDeclarationSubmitted(zReference, userDetails, reportingPeriod, nilReturn, failureReason)
      .recover { case NonFatal(e) =>
        logger.warn(
          s"[MonthlyReturnDeclarationController][auditDeclarationSubmitted] Failed to audit APIDeclarationSubmitted for IM ref: [$zReference]",
          e
        )
      }
}
