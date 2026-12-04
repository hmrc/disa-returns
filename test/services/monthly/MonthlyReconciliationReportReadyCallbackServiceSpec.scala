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

package services.monthly

import org.mockito.ArgumentMatchers.{any, argThat}
import org.mockito.Mockito.*
import play.api.test.Helpers.await
import uk.gov.hmrc.disareturns.models.common.InternalServerErr
import uk.gov.hmrc.disareturns.models.monthly.{MonthlyReconciliationReportReady, MonthlyReconciliationReportReadyNotification}
import uk.gov.hmrc.disareturns.services.monthly.MonthlyReconciliationReportReadyCallbackService
import utils.BaseUnitSpec

import scala.concurrent.Future

class MonthlyReconciliationReportReadyCallbackServiceSpec extends BaseUnitSpec {
  private val service = new MonthlyReconciliationReportReadyCallbackService(mockReconciliationReportReadyRepository, mockAppConfig)

  override def beforeEach(): Unit = reset(mockReconciliationReportReadyRepository)

  "buildNotification" should {
    "return a notification with a periodless results location" in {
      when(mockReconciliationReportReadyRepository.findByZReference(any))
        .thenReturn(Future.successful(Some(MonthlyReconciliationReportReady(validZReference))))
      when(mockAppConfig.selfHost).thenReturn("localhost")

      await(service.buildNotification(validZReference)) shouldBe
        Right(MonthlyReconciliationReportReadyNotification(s"localhost/monthly/$validZReference/results"))
    }

    "return an internal error when callback data is missing" in {
      when(mockReconciliationReportReadyRepository.findByZReference(any)).thenReturn(Future.successful(None))
      await(service.buildNotification(validZReference)) shouldBe Left(InternalServerErr())
    }

    "handle repository failures" in {
      when(mockReconciliationReportReadyRepository.findByZReference(any)).thenReturn(Future.failed(new Exception("fubar")))
      await(service.buildNotification(validZReference)) shouldBe Left(InternalServerErr())
    }
  }

  "save" should {
    "upsert a readiness marker" in {
      when(mockReconciliationReportReadyRepository.upsert(any[MonthlyReconciliationReportReady])).thenReturn(Future.successful(()))
      await(service.save(MonthlyReconciliationReportReady(validZReference))) shouldBe Right(())
      verify(mockReconciliationReportReadyRepository).upsert(
        argThat[MonthlyReconciliationReportReady](_.zRef == validZReference)
      )
    }

    "map repository failures" in {
      when(mockReconciliationReportReadyRepository.upsert(any[MonthlyReconciliationReportReady])).thenReturn(Future.failed(new Exception("fail")))
      await(service.save(MonthlyReconciliationReportReady(validZReference))) shouldBe Left(InternalServerErr())
    }
  }
}
