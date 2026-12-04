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

import play.api.Logging
import play.api.libs.json.Json
import play.api.mvc.*
import uk.gov.hmrc.disareturns.controllers.actionBuilders.AuthAction
import uk.gov.hmrc.disareturns.config.AppConfig
import uk.gov.hmrc.disareturns.services.monthly.{MonthlyReconciliationReportService, MonthlyReportingPeriodSource}
import uk.gov.hmrc.disareturns.utils.{HttpHelper, ValidationHelper}
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import uk.gov.hmrc.play.bootstrap.backend.controller.BackendController

import javax.inject.{Inject, Singleton}
import scala.concurrent.ExecutionContext

@Singleton
class MonthlyReconciliationReportController @Inject() (
  cc:                          ControllerComponents,
  reconciliationReportService: MonthlyReconciliationReportService,
  reportingPeriodSource:       MonthlyReportingPeriodSource,
  authAction:                  AuthAction,
  appConfig:                   AppConfig,
  validationHelper:            ValidationHelper
)(implicit ec:                 ExecutionContext)
    extends BackendController(cc)
    with Logging {

  def retrieveReconciliationReport(zReference: String, cursor: Option[String], limit: Option[String]): Action[AnyContent] =
    validationHelper.validatePaginationParams(zReference, limit, appConfig.returnResultsDefaultLimit, appConfig.returnResultsMaxLimit) match {
      case Left(errors) =>
        Action(_ => BadRequest(Json.toJson(errors)))
      case Right((zReference, validatedLimit)) =>
        (Action andThen authAction(zReference)).async { implicit request =>
          implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequest(request)
          reportingPeriodSource.get(zReference).flatMap { reportingPeriod =>
            reconciliationReportService
              .retrieveMonthlyReconciliationReport(zReference, reportingPeriod.taxYear, reportingPeriod.month, cursor, validatedLimit)
              .map {
                case Left(errorResponse) =>
                  logger.error(
                    s"[MonthlyReconciliationReportController][retrieveReconciliationReport] Failed to retrieve report results for IM ref: [$zReference] for [${reportingPeriod.month}][${reportingPeriod.taxYear}] with error: [$errorResponse]"
                  )
                  HttpHelper.toHttpError(errorResponse)
                case Right(reportPage) =>
                  logger.info(
                    s"[MonthlyReconciliationReportController][retrieveReconciliationReport] Retrieval of report results successful for IM ref: [$zReference] for [${reportingPeriod.month}][${reportingPeriod.taxYear}]"
                  )
                  Ok(Json.toJson(reportPage))
              }
          }
        }
    }
}
