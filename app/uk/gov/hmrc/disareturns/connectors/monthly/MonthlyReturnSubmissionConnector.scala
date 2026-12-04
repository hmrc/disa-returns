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

package uk.gov.hmrc.disareturns.connectors.monthly

import cats.data.EitherT
import org.apache.pekko.stream.scaladsl.Source
import org.apache.pekko.util.ByteString
import play.api.http.HeaderNames.AUTHORIZATION
import play.api.http.Status.{BAD_REQUEST, INTERNAL_SERVER_ERROR}
import play.api.libs.json.Json
import play.api.libs.ws.{BodyWritable, SourceBody}
import uk.gov.hmrc.disareturns.config.AppConfig
import uk.gov.hmrc.disareturns.connectors.BaseConnector
import uk.gov.hmrc.disareturns.models.common.Month.Month
import uk.gov.hmrc.disareturns.models.monthly.{MonthlyReportingNilReturn, MonthlyReturn}
import uk.gov.hmrc.disareturns.utils.Constants.NdjsonContentType
import uk.gov.hmrc.http.HttpReads.Implicits.*
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.*
import play.api.libs.ws.JsonBodyWritables.writeableOf_JsValue

import java.util.UUID
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class MonthlyReturnSubmissionConnector @Inject() (
  httpClient:      HttpClientV2,
  appConfig:       AppConfig
)(implicit val ec: ExecutionContext)
    extends BaseConnector {

  private implicit val ndjsonBodyWritable: BodyWritable[Source[ByteString, _]] =
    BodyWritable(SourceBody(_), NdjsonContentType)

  def sendDeclaration(zReference: String, taxYear: String, month: Month, nilReturnReported: Boolean)(implicit
    hc:                           HeaderCarrier
  ): EitherT[Future, UpstreamErrorResponse, HttpResponse] = {
    val url = s"${appConfig.submissionBaseUrl}/disa-returns-submission/monthly/$zReference/$taxYear/${month.id}/declarations"
    EitherT(
      httpClient
        .post(url"$url")
        .setHeader(authorizationHeader)
        .withBody(Json.toJson(MonthlyReportingNilReturn(nilReturn = nilReturnReported)))
        .executeOrFail
        .map { response =>
          if (response.status >= BAD_REQUEST) {
            logger.warn(s"[MonthlyReturnSubmissionConnector][sendDeclaration] Received error status ${response.status} with body: ${response.body}")
            Left(UpstreamErrorResponse(response.body, response.status, response.status))
          } else {
            Right(response)
          }
        }
        .recover {
          case upstream: UpstreamErrorResponse => Left(upstream)
          case ex =>
            logger.error(s"[MonthlyReturnSubmissionConnector][sendDeclaration] Unexpected error: ${ex.getMessage}", ex)
            Left(UpstreamErrorResponse(s"Unexpected error: ${ex.getMessage}", INTERNAL_SERVER_ERROR, INTERNAL_SERVER_ERROR))
        }
    )
  }

  def ensureMonthlyReturnExists(zReference: String, taxYear: String, month: Month, nilReturn: Boolean)(implicit
    hc:                                     HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, HttpResponse]] = {
    val url = s"${appConfig.submissionBaseUrl}/disa-returns-submission/monthly/$zReference/$taxYear/${month.id}"
    httpClient
      .post(url"$url")
      .setHeader(authorizationHeader)
      .withBody(Json.toJson(MonthlyReportingNilReturn(nilReturn = nilReturn)))
      .executeOrFail
      .map { response =>
        if (response.status >= BAD_REQUEST) {
          logger.warn(
            s"[MonthlyReturnSubmissionConnector][ensureMonthlyReturnExists] Received error status ${response.status} with body: ${response.body}"
          )
          Left(UpstreamErrorResponse(response.body, response.status, response.status))
        } else {
          Right(response)
        }
      }
      .recover {
        case upstream: UpstreamErrorResponse => Left(upstream)
        case ex =>
          logger.error(s"[MonthlyReturnSubmissionConnector][ensureMonthlyReturnExists] Unexpected error: ${ex.getMessage}", ex)
          Left(UpstreamErrorResponse(s"Unexpected error: ${ex.getMessage}", INTERNAL_SERVER_ERROR, INTERNAL_SERVER_ERROR))
      }
  }

  def sendSubmission(
    zReference:   String,
    taxYear:      String,
    month:        Month,
    submissionId: UUID,
    source:       Source[ByteString, _]
  )(implicit
    hc: HeaderCarrier
  ): Future[Either[UpstreamErrorResponse, Unit]] = {
    val url =
      s"${appConfig.submissionBaseUrl}/disa-returns-submission/monthly/$zReference/$taxYear/${month.id}/submissions/$submissionId"
    httpClient
      .put(url"$url")
      .setHeader(authorizationHeader)
      .withBody(source)
      .executeOrFail
      .map { response =>
        if (response.status >= BAD_REQUEST) {
          logger.warn(s"[MonthlyReturnSubmissionConnector][sendSubmission] Received error status ${response.status} with body: ${response.body}")
          Left(UpstreamErrorResponse(response.body, response.status, response.status))
        } else {
          Right(())
        }
      }
      .recover {
        case upstream: UpstreamErrorResponse => Left(upstream)
        case ex =>
          logger.error(s"[MonthlyReturnSubmissionConnector][sendSubmission] Unexpected error: ${ex.getMessage}", ex)
          Left(UpstreamErrorResponse(s"Unexpected error: ${ex.getMessage}", INTERNAL_SERVER_ERROR, INTERNAL_SERVER_ERROR))
      }
  }

  def getMonthlyReturn(zReference: String, taxYear: String, month: Month)(implicit hc: HeaderCarrier): Future[Option[MonthlyReturn]] = {
    val url = s"${appConfig.submissionBaseUrl}/disa-returns-submission/monthly/$zReference/$taxYear/${month.id}"
    httpClient
      .get(url"$url")
      .setHeader(authorizationHeader)
      .execute[Option[MonthlyReturn]]
  }

  def getMonthlyReturnReportingStatus(zReference: String)(implicit hc: HeaderCarrier): EitherT[Future, UpstreamErrorResponse, HttpResponse] = {
    val url = s"${appConfig.submissionBaseUrl}/disa-returns-submission/monthly/$zReference/reporting-status"
    read(
      httpClient
        .get(url"$url")
        .setHeader(authorizationHeader)
        .executeOrFail
        .map(Right(_)),
      context = "[MonthlyReturnSubmissionConnector][getMonthlyReturnReportingStatus]"
    )
  }

  private def authorizationHeader: (String, String) =
    AUTHORIZATION -> appConfig.internalAuthToken
}
