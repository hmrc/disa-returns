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

sealed trait MonthlyReturnResultIssue {
  def code: String
}

case class MonthlyIssueWithMessage(
  code:    String,
  message: String
) extends MonthlyReturnResultIssue

case class MonthlyIssueOverSubscribed(
  code:                 String,
  overSubscribedAmount: BigDecimal
) extends MonthlyReturnResultIssue

object MonthlyReturnResultIssue {
  implicit val messageFormat: OFormat[MonthlyIssueWithMessage] =
    Json.format[MonthlyIssueWithMessage]

  implicit val overSubscribedFormat: OFormat[MonthlyIssueOverSubscribed] =
    Json.format[MonthlyIssueOverSubscribed]

  implicit val format: Format[MonthlyReturnResultIssue] = new Format[MonthlyReturnResultIssue] {
    override def reads(json: JsValue): JsResult[MonthlyReturnResultIssue] =
      (json \ "code").validate[String].flatMap {
        case "OVER_SUBSCRIBED" => json.validate[MonthlyIssueOverSubscribed]
        case _                 => json.validate[MonthlyIssueWithMessage]
      }

    override def writes(issue: MonthlyReturnResultIssue): JsValue = issue match {
      case overSubscribed: MonthlyIssueOverSubscribed => overSubscribedFormat.writes(overSubscribed)
      case message:        MonthlyIssueWithMessage    => messageFormat.writes(message)
    }
  }
}
