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

import play.api.libs.functional.syntax.toFunctionalBuilderOps
import play.api.libs.json.*
import uk.gov.hmrc.disareturns.models.monthly.MonthlyReturnIsaType.MonthlyReturnIsaType
import uk.gov.hmrc.disareturns.models.monthly.MonthlyReturnLisaReasonForClosure.MonthlyReturnLisaReasonForClosure
import uk.gov.hmrc.disareturns.utils.JsonValidation.*

import java.time.LocalDate

case class MonthlyReturnLifetimeIsaClosure(
  accountNumber:                       String,
  nino:                                String,
  firstName:                           String,
  middleName:                          Option[String],
  lastName:                            String,
  dateOfBirth:                         LocalDate,
  amountTransferredIn:                 BigDecimal,
  amountTransferredOut:                BigDecimal,
  dateOfFirstSubscription:             LocalDate,
  dateOfLastSubscription:              LocalDate,
  totalCurrentYearSubscriptionsToDate: BigDecimal,
  marketValueOfAccount:                BigDecimal,
  isaType:                             MonthlyReturnIsaType,
  closureDate:                         LocalDate,
  reasonForClosure:                    MonthlyReturnLisaReasonForClosure,
  lisaQualifyingAddition:              BigDecimal,
  lisaBonusClaim:                      BigDecimal
) extends MonthlyReturnIsaAccount

object MonthlyReturnLifetimeIsaClosure {

  implicit val reads: Reads[MonthlyReturnLifetimeIsaClosure] = (
    (__ \ "accountNumber").read(accountNumberReads) and
      (__ \ "nino").read(ninoReads) and
      (__ \ "firstName").read(nameReads) and
      (__ \ "middleName").readNullable(nameReads) and
      (__ \ "lastName").read(surnameReads) and
      (__ \ "dateOfBirth").read[LocalDate] and
      (__ \ "amountTransferredIn").read(twoDecimalNumNonNegative) and
      (__ \ "amountTransferredOut").read(twoDecimalNumNonNegative) and
      (__ \ "dateOfFirstSubscription").read[LocalDate] and
      (__ \ "dateOfLastSubscription").read[LocalDate] and
      (__ \ "totalCurrentYearSubscriptionsToDate").read(twoDecimalNumNonNegative) and
      (__ \ "marketValueOfAccount").read(twoDecimalNumNonNegative) and
      (__ \ "isaType").read(lifetimeIsaTypeReads) and
      (__ \ "closureDate").read[LocalDate] and
      (__ \ "reasonForClosure").read[MonthlyReturnLisaReasonForClosure] and
      (__ \ "lisaQualifyingAddition").read(twoDecimalNum) and
      (__ \ "lisaBonusClaim").read(twoDecimalNum)
  )(MonthlyReturnLifetimeIsaClosure.apply _)

  implicit val writes: OWrites[MonthlyReturnLifetimeIsaClosure] = (
    (__ \ "accountNumber").write[String] and
      (__ \ "nino").write[String] and
      (__ \ "firstName").write[String] and
      (__ \ "middleName").writeNullable[String] and
      (__ \ "lastName").write[String] and
      (__ \ "dateOfBirth").write[LocalDate] and
      (__ \ "amountTransferredIn").write(twoDecimalWrites) and
      (__ \ "amountTransferredOut").write(twoDecimalWrites) and
      (__ \ "dateOfFirstSubscription").write[LocalDate] and
      (__ \ "dateOfLastSubscription").write[LocalDate] and
      (__ \ "totalCurrentYearSubscriptionsToDate").write(twoDecimalWrites) and
      (__ \ "marketValueOfAccount").write(twoDecimalWrites) and
      (__ \ "isaType").write[MonthlyReturnIsaType] and
      (__ \ "closureDate").write[LocalDate] and
      (__ \ "reasonForClosure").write[MonthlyReturnLisaReasonForClosure] and
      (__ \ "lisaQualifyingAddition").write(twoDecimalWrites) and
      (__ \ "lisaBonusClaim").write(twoDecimalWrites)
  )((x: MonthlyReturnLifetimeIsaClosure) =>
    (
      x.accountNumber,
      x.nino,
      x.firstName,
      x.middleName,
      x.lastName,
      x.dateOfBirth,
      x.amountTransferredIn,
      x.amountTransferredOut,
      x.dateOfFirstSubscription,
      x.dateOfLastSubscription,
      x.totalCurrentYearSubscriptionsToDate,
      x.marketValueOfAccount,
      x.isaType,
      x.closureDate,
      x.reasonForClosure,
      x.lisaQualifyingAddition,
      x.lisaBonusClaim
    )
  )
}
