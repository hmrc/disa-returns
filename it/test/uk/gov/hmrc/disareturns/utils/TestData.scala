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

package uk.gov.hmrc.disareturns.utils

import org.scalacheck.Gen

trait TestData {

  val zReferenceGen: Gen[String] =
    Gen.listOfN(4, Gen.numChar).map(digits => s"Z${digits.mkString}")

  val validZReference: String = zReferenceGen.sample.get

  val testCredId:                   String = "5053588723516092"
  val testGroupId:                  String = "testGroupId"
  val testProviderType:             String = "GovernmentGateway"
  val testCredentialRole:           String = "User"
  val testActivatedEnrolmentStatus: String = "Activated"
}
