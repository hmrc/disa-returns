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

import play.api.libs.json.{Json, OFormat}
import uk.gov.hmrc.disareturns.models.common.ErrorResponse

sealed trait MonthlyReturnValidationError

case class MonthlyReturnFirstLevelValidationFailure(error: ErrorResponse) extends MonthlyReturnValidationError
case class MonthlyReturnSecondLevelValidationFailure(errors: Seq[SecondLevelValidationError]) extends MonthlyReturnValidationError

object MonthlyReturnFirstLevelValidationFailure {
  implicit val format: OFormat[MonthlyReturnFirstLevelValidationFailure] = Json.format[MonthlyReturnFirstLevelValidationFailure]
}

object MonthlyReturnSecondLevelValidationFailure {
  implicit val format: OFormat[MonthlyReturnSecondLevelValidationFailure] = Json.format[MonthlyReturnSecondLevelValidationFailure]
}
