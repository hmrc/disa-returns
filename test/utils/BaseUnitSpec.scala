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

package utils

import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.{reset, when}
import org.apache.pekko.actor.ActorSystem
import org.scalatest.*
import org.scalatest.concurrent.ScalaFutures
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import org.scalatestplus.mockito.MockitoSugar
import org.scalatestplus.play.guice.GuiceOneAppPerSuite
import play.api.Application
import com.typesafe.config.Config
import play.api.inject.bind
import play.api.inject.guice.{GuiceApplicationBuilder, GuiceableModule}
import play.api.test.DefaultAwaitTimeout
import uk.gov.hmrc.auth.core.AuthConnector
import uk.gov.hmrc.disareturns.config.AppConfig
import uk.gov.hmrc.disareturns.connectors.*
import uk.gov.hmrc.disareturns.connectors.monthly.{MonthlyReconciliationReportConnector, MonthlyReturnSubmissionConnector}
import uk.gov.hmrc.disareturns.models.monthly.MonthlyReportingPeriod
import uk.gov.hmrc.disareturns.repositories.NotificationContextRepository
import uk.gov.hmrc.disareturns.repositories.monthly.MonthlyReconciliationReportReadyRepository
import uk.gov.hmrc.disareturns.services.{NotificationContextService, PpnsService}
import uk.gov.hmrc.disareturns.services.monthly.*
import uk.gov.hmrc.disareturns.utils.UuidGenerator
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.http.client.{HttpClientV2, RequestBuilder}

import scala.concurrent.ExecutionContext.Implicits.global
import scala.concurrent.ExecutionContext
import scala.concurrent.Future
import java.time.{Clock, Instant, ZoneOffset}

abstract class BaseUnitSpec
    extends AnyWordSpec
    with Matchers
    with BeforeAndAfterEach
    with BeforeAndAfterAll
    with EitherValues
    with ScalaFutures
    with MockitoSugar
    with DefaultAwaitTimeout
    with GuiceOneAppPerSuite
    with InjectorSupport
    with TestMocks
    with MockAuthConnector
    with utils.TestData {

  implicit val ec:              ExecutionContext = global
  implicit val hc:              HeaderCarrier    = HeaderCarrier()
  lazy val retryConfig:         Config           = app.configuration.underlying
  lazy val actorSystem:         ActorSystem      = app.actorSystem
  val testReportingPeriod:      Instant          = Instant.parse("2026-10-15T12:00:00Z")
  val testReportingPeriodClock: Clock            = Clock.fixed(testReportingPeriod, ZoneOffset.UTC)

  override def beforeEach(): Unit = {
    super.beforeEach()
    reset[AnyRef](
      mockAuthConnector,
      mockMonthlyReturnEligibilityService,
      mockReconciliationReportService,
      mockPpnsService,
      mockSubmissionConnector,
      mockSubmissionService,
      mockUuidGenerator,
      mockNotificationContextService,
      mockReconciliationReportReadyCallbackService,
      mockReportingStatusService,
      mockReportingPeriodSource,
      mockAuditService
    )
    when(mockReportingPeriodSource.get(any())(any()))
      .thenReturn(Future.successful(MonthlyReportingPeriod(validTaxYear, validMonth)))
    when(mockAuditService.auditApiDeclarationSubmitted(any(), any(), any(), any(), any())(any()))
      .thenReturn(Future.successful(()))
    when(mockAuditService.auditApiValidation(any(), any(), any(), any(), any())(any()))
      .thenReturn(Future.successful(()))
  }

  //MOCKS
  val mockHttpClient:                      HttpClientV2                        = mock[HttpClientV2]
  val mockAppConfig:                       AppConfig                           = mock[AppConfig]
  val mockRequestBuilder:                  RequestBuilder                      = mock[RequestBuilder]
  val mockPpnsService:                     PpnsService                         = mock[PpnsService]
  val mockPpnsConnector:                   PpnsConnector                       = mock[PpnsConnector]
  val mockMonthlyReturnEligibilityService: MonthlyReturnEligibilityService     = mock[MonthlyReturnEligibilityService]
  val mockBaseConnector:                   BaseConnector                       = mock[BaseConnector]
  val mockStreamingParserService:          MonthlyReturnStreamingParserService = mock[MonthlyReturnStreamingParserService]
  val mockReconciliationReportReadyCallbackService: MonthlyReconciliationReportReadyCallbackService =
    mock[MonthlyReconciliationReportReadyCallbackService]
  val mockReconciliationReportReadyRepository = mock[MonthlyReconciliationReportReadyRepository]
  val mockReconciliationReportConnector       = mock[MonthlyReconciliationReportConnector]
  val mockReconciliationReportService: MonthlyReconciliationReportService = mock[MonthlyReconciliationReportService]
  val mockSubmissionConnector:         MonthlyReturnSubmissionConnector   = mock[MonthlyReturnSubmissionConnector]
  val mockSubmissionService:           MonthlyReturnSubmissionService     = mock[MonthlyReturnSubmissionService]
  val mockUuidGenerator:               UuidGenerator                      = mock[UuidGenerator]
  val mockNotificationContextRepository = mock[NotificationContextRepository]
  val mockNotificationContextService: NotificationContextService          = mock[NotificationContextService]
  val mockReportingStatusService:     MonthlyReturnReportingStatusService = mock[MonthlyReturnReportingStatusService]
  val mockReportingPeriodSource:      MonthlyReportingPeriodSource        = mock[MonthlyReportingPeriodSource]
  val mockAuditService:               MonthlyReturnAuditService           = mock[MonthlyReturnAuditService]

  override def fakeApplication(): Application = GuiceApplicationBuilder()
    .configure(
      "create-internal-auth-token-on-start" -> false,
      "http-verbs.retries.intervals"        -> List("1ms", "1ms", "1ms"),
      "cursor.encryption.key"               -> "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY="
    )
    .overrides(
      bind[AuthConnector].toInstance(mockAuthConnector),
      bind[MonthlyReturnEligibilityService].toInstance(mockMonthlyReturnEligibilityService),
      bind[PpnsService].toInstance(mockPpnsService),
      bind[MonthlyReturnStreamingParserService].toInstance(mockStreamingParserService),
      bind[AppConfig].toInstance(mockAppConfig),
      bind[MonthlyReconciliationReportReadyCallbackService].toInstance(mockReconciliationReportReadyCallbackService),
      bind[MonthlyReconciliationReportReadyRepository].toInstance(mockReconciliationReportReadyRepository),
      bind[MonthlyReconciliationReportService].toInstance(mockReconciliationReportService),
      bind[MonthlyReturnSubmissionService].toInstance(mockSubmissionService),
      bind[NotificationContextService].toInstance(mockNotificationContextService),
      bind[MonthlyReportingPeriodSource].toInstance(mockReportingPeriodSource),
      bind[MonthlyReturnAuditService].toInstance(mockAuditService),
      bind[Clock].toInstance(testReportingPeriodClock)
    )
    .build()

  def app(overrides: GuiceableModule*): Application = GuiceApplicationBuilder().overrides(overrides: _*).build()
}
