/*
 * Copyright 2026 HM Revenue & Customs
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

package uk.gov.hmrc.disareturns.services.monthly

import cats.data.EitherT
import play.api.Logging
import uk.gov.hmrc.disareturns.connectors.monthly.MonthlyReturnSubmissionConnector
import uk.gov.hmrc.disareturns.models.common.{ErrorResponse, InternalServerErr}
import uk.gov.hmrc.disareturns.models.monthly.MonthlyReturnReportingStatus
import uk.gov.hmrc.disareturns.utils.UpstreamErrorMapper.mapToErrorResponse
import uk.gov.hmrc.http.HeaderCarrier

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class MonthlyReturnReportingStatusService @Inject() (connector: MonthlyReturnSubmissionConnector)(implicit ec: ExecutionContext) extends Logging {

  def getReportingStatus(zReference: String)(implicit hc: HeaderCarrier): EitherT[Future, ErrorResponse, MonthlyReturnReportingStatus] = {
    logger.info(s"[MonthlyReturnReportingStatusService][getReportingStatus] Getting monthly return reporting status for IM ref: [$zReference]")
    EitherT {
      connector.getMonthlyReturnReportingStatus(zReference).value.map {
        case Left(upstreamError) => Left(mapToErrorResponse(upstreamError))
        case Right(response) =>
          response.json
            .validate[MonthlyReturnReportingStatus]
            .fold(
              _ => Left(InternalServerErr()),
              reportingStatus => Right(reportingStatus)
            )
      }
    }
  }
}
