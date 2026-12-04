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

package uk.gov.hmrc.disareturns.models.monthly

import play.api.libs.json.*

case class MonthlyReconciliationReport(returnResults: Seq[MonthlyReturnResult], nextCursor: Option[String])

object MonthlyReconciliationReport {
  private val reads = Json.reads[MonthlyReconciliationReport]
  private val writes: OWrites[MonthlyReconciliationReport] = OWrites { report =>
    Json.obj("returnResults" -> report.returnResults) ++
      report.nextCursor.fold(Json.obj())(cursor => Json.obj("nextCursor" -> cursor))
  }

  implicit val format: OFormat[MonthlyReconciliationReport] = OFormat(reads, writes)
}
