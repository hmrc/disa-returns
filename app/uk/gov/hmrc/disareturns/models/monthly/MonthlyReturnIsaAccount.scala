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
import uk.gov.hmrc.disareturns.models.monthly.MonthlyReturnIsaType.{LIFETIME, MonthlyReturnIsaType}

import java.time.LocalDate

trait MonthlyReturnIsaAccount {
  def accountNumber:                       String
  def nino:                                String
  def firstName:                           String
  def middleName:                          Option[String]
  def lastName:                            String
  def dateOfBirth:                         LocalDate
  def isaType:                             MonthlyReturnIsaType
  def dateOfLastSubscription:              LocalDate
  def totalCurrentYearSubscriptionsToDate: BigDecimal
  def marketValueOfAccount:                BigDecimal
  def amountTransferredIn:                 BigDecimal
  def amountTransferredOut:                BigDecimal
}

object MonthlyReturnIsaAccount {

  implicit val reads: Reads[MonthlyReturnIsaAccount] = Reads { json =>
    val closureDatePath      = (__ \ "closureDate").read[JsValue].reads(json).asOpt
    val lisaBonusClaimPath   = (__ \ "lisaBonusClaim").read[JsValue].reads(json).asOpt
    val flexibleIsaPath      = (__ \ "flexibleIsa").read[JsValue].reads(json).asOpt
    val reasonForClosurePath = (__ \ "reasonForClosure").read[JsValue].reads(json).asOpt
    val isaTypePath          = (__ \ "isaType").read[MonthlyReturnIsaType].reads(json)
    val isaTypeOpt           = isaTypePath.asOpt

    def handleIsaTypeError: JsError = isaTypePath match {
      case JsError(errors) => JsError(errors)
      case _               => JsError((__ \ "isaType"), JsonValidationError("error.expected.lifetime.isatype", "Isa type is not formatted correctly"))

    }

    def validateByClosureReasonAndDate(
      subscriptionReads: Reads[_ <: MonthlyReturnIsaAccount],
      closureReads:      Reads[_ <: MonthlyReturnIsaAccount]
    ): JsResult[MonthlyReturnIsaAccount] =
      (closureDatePath, reasonForClosurePath) match {
        case (None, None) => json.validate(subscriptionReads)
        case _            => json.validate(closureReads)
      }

    (isaTypeOpt, lisaBonusClaimPath, flexibleIsaPath) match {
      case (Some(LIFETIME), _, None) | (_, Some(_), None) =>
        validateByClosureReasonAndDate(MonthlyReturnLifetimeIsaSubscription.reads, MonthlyReturnLifetimeIsaClosure.reads)

      case (Some(isaType), None, _) if isaType != LIFETIME =>
        validateByClosureReasonAndDate(MonthlyReturnStandardIsaSubscription.reads, MonthlyReturnStandardIsaClosure.reads)

      case _ => handleIsaTypeError
    }
  }

  implicit val writes: Writes[MonthlyReturnIsaAccount] = new Writes[MonthlyReturnIsaAccount] {
    def writes(report: MonthlyReturnIsaAccount): JsValue = report match {
      case lis: MonthlyReturnLifetimeIsaSubscription =>
        Json.toJson(lis)(MonthlyReturnLifetimeIsaSubscription.writes)
      case lic: MonthlyReturnLifetimeIsaClosure => Json.toJson(lic)(MonthlyReturnLifetimeIsaClosure.writes)
      case sis: MonthlyReturnStandardIsaSubscription =>
        Json.toJson(sis)(MonthlyReturnStandardIsaSubscription.writes)
      case sic: MonthlyReturnStandardIsaClosure => Json.toJson(sic)(MonthlyReturnStandardIsaClosure.writes)
      case other =>
        throw new MatchError(s"Unhandled MonthlyReturnIsaAccount subtype: ${other.getClass.getSimpleName}")
    }
  }

  implicit val format: Format[MonthlyReturnIsaAccount] = Format(reads, writes)
}
