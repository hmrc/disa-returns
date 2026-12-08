/*
 * Copyright 2026 HM Revenue & Customs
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

case object ReportNotFoundErr extends ErrorResponse {
  val code    = "REPORT_NOT_FOUND"
  val message = "Report not found"
}

case object ObligationClosed extends ErrorResponse {
  val code    = "OBLIGATION_CLOSED"
  val message = "Obligation closed"
}

case object ReportingWindowClosed extends ErrorResponse {
  val code    = "REPORTING_WINDOW_CLOSED"
  val message = "Reporting window has been closed"
}

case object NinoOrAccountNumMissingErr extends ErrorResponse {
  val code    = "NINO_OR_ACC_NUM_MISSING"
  val message = "All models sent must include an account number and nino in order to process correctly"
}

case object NinoOrAccountNumInvalidErr extends ErrorResponse {
  val code    = "NINO_OR_ACC_NUM_INVALID"
  val message = "All models sent must include a valid account number and nino in order to process correctly"
}

case object EmptyPayload extends ErrorResponse {
  val code    = "EMPTY_PAYLOAD"
  val message = "NDJSON payload is empty. Please ensure the request body contains a valid NDJSON payload before resubmitting."
}

case object DuplicateNilReturnField extends ErrorResponse {
  val code    = "DUPLICATE_FIELD"
  val message = "Duplicate Nil Return field provided"
}

case object MissingNilReturn extends ErrorResponse {
  val code    = "MISSING_NIL_RETURN"
  val message = "Nil return field is missing from the request body"
}

case object MonthlyReturnNotSubmitted extends ErrorResponse {
  val code    = "MONTHLY_RETURN_NOT_SUBMITTED"
  val message = "Cannot declare with nilReturn as false when no monthly return data has been submitted"
}

case class SecondLevelValidationResponse(
  code:    String = "VALIDATION_FAILURE",
  message: String = "One or more models failed validation",
  errors:  Seq[SecondLevelValidationError]
) extends ErrorResponse

object SecondLevelValidationResponse {
  implicit val format: OFormat[SecondLevelValidationResponse] = Json.format[SecondLevelValidationResponse]
}

case class SecondLevelValidationError(
  nino:          String,
  accountNumber: String,
  code:          String,
  message:       String
) extends ErrorResponse

object SecondLevelValidationError {
  implicit val format: OFormat[SecondLevelValidationError] = Json.format[SecondLevelValidationError]
}
