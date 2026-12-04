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

package utils

import org.scalacheck.Gen
import play.api.libs.json.{JsObject, Json}
import uk.gov.hmrc.disareturns.models.common.{Month, UserDetails}
import uk.gov.hmrc.disareturns.models.monthly.MonthlyReconciliationReportReadyNotification

trait TestData {

  val zReferenceGen: Gen[String] =
    Gen.listOfN(4, Gen.numChar).map(digits => s"Z${digits.mkString}")

  val validZReference: String      = zReferenceGen.sample.get
  val validTaxYear:    String      = "2026-27"
  val validMonth:      Month.Value = Month.SEP
  val validMonthStr:   String      = "SEP"

  val testGroupId:        String = "testGroupId-8d181856-2103-4183-bbda-b4d37a400d12"
  val testCredId:         String = "5053588723516092"
  val testCredentialRole: String = "User"
  val testAgentId:        String = "8d181856-2103-4183-bbda-b4d37a400d1"
  val testAgentName:      String = "testAgent"

  val testIsaManagerDetails: UserDetails.IsaManager = UserDetails.IsaManager(testGroupId, testCredId, testCredentialRole)
  val testAgentDetails:      UserDetails.Agent      = UserDetails.Agent(testGroupId, testAgentId, testAgentName)
  val reconciliationReportReadyNotification: MonthlyReconciliationReportReadyNotification =
    MonthlyReconciliationReportReadyNotification(returnResultsLocation = "some-location")

  val lifetimeIsaSubscriptionJson: JsObject = Json.obj(
    "accountNumber"                       -> "STD000001",
    "nino"                                -> "AB000001C",
    "firstName"                           -> "FirstA",
    "middleName"                          -> "MiddleA",
    "lastName"                            -> "LastA",
    "dateOfBirth"                         -> "1980-01-02",
    "isaType"                             -> "LIFETIME",
    "amountTransferredIn"                 -> 2500.11,
    "amountTransferredOut"                -> 2500.11,
    "dateOfFirstSubscription"             -> "2025-06-01",
    "dateOfLastSubscription"              -> "2025-06-01",
    "totalCurrentYearSubscriptionsToDate" -> 2500.11,
    "marketValueOfAccount"                -> 10000.11,
    "lisaQualifyingAddition"              -> -5000.11,
    "lisaBonusClaim"                      -> 5000.11
  )

  val lifetimeIsaClosureJson: JsObject = Json.obj(
    "accountNumber"                       -> "STD000001",
    "nino"                                -> "AB000001C",
    "firstName"                           -> "FirstA",
    "middleName"                          -> "MiddleA",
    "lastName"                            -> "LastA",
    "dateOfBirth"                         -> "1980-01-02",
    "isaType"                             -> "LIFETIME",
    "amountTransferredIn"                 -> 2500.11,
    "amountTransferredOut"                -> 2500.11,
    "dateOfFirstSubscription"             -> "2025-06-01",
    "dateOfLastSubscription"              -> "2025-06-01",
    "totalCurrentYearSubscriptionsToDate" -> 2500.11,
    "marketValueOfAccount"                -> 10000.11,
    "lisaQualifyingAddition"              -> 5000.11,
    "lisaBonusClaim"                      -> -5000.11,
    "reasonForClosure"                    -> "CANCELLED",
    "closureDate"                         -> "2025-06-01"
  )

  val standardIsaSubscriptionJson: JsObject = Json.obj(
    "accountNumber"                       -> "STD000001",
    "nino"                                -> "AB000001C",
    "firstName"                           -> "FirstA",
    "middleName"                          -> "MiddleA",
    "lastName"                            -> "LastA",
    "dateOfBirth"                         -> "1980-01-02",
    "isaType"                             -> "STOCKS_AND_SHARES",
    "amountTransferredIn"                 -> 2500.11,
    "amountTransferredOut"                -> 2500.11,
    "dateOfLastSubscription"              -> "2025-06-01",
    "totalCurrentYearSubscriptionsToDate" -> 2500.11,
    "marketValueOfAccount"                -> 10000.11,
    "flexibleIsa"                         -> false
  )

  val standardIsaClosureJson: JsObject = Json.obj(
    "accountNumber"                       -> "STD000001",
    "nino"                                -> "AB000001C",
    "firstName"                           -> "FirstA",
    "middleName"                          -> "MiddleA",
    "lastName"                            -> "LastA",
    "dateOfBirth"                         -> "1980-01-02",
    "isaType"                             -> "STOCKS_AND_SHARES",
    "amountTransferredIn"                 -> 2500.11,
    "amountTransferredOut"                -> 2500.11,
    "dateOfLastSubscription"              -> "2025-06-01",
    "totalCurrentYearSubscriptionsToDate" -> 2500.11,
    "marketValueOfAccount"                -> 10000.11,
    "reasonForClosure"                    -> "CANCELLED",
    "closureDate"                         -> "2025-06-01",
    "flexibleIsa"                         -> false
  )
}
