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

package uk.gov.hmrc.disareturns.models.common

import play.api.libs.json.*
import uk.gov.hmrc.disareturns.models.monthly.*

trait ErrorResponse {
  def code:    String
  def message: String
}

case class BadRequestErr(message: String) extends ErrorResponse {
  val code = "BAD_REQUEST"
}

case object UnauthorisedErr extends ErrorResponse {
  val code    = "UNAUTHORISED"
  val message = "Unauthorised"
}

case class AgentClientRelationshipNotFound(zReference: String) extends ErrorResponse {
  val code    = "AGENT_CLIENT_RELATIONSHIP_NOT_FOUND"
  val message = s"We are unable to authenticate your access to $zReference"
}

case class InternalServerErr(
  message: String = "There has been an issue processing your request"
) extends ErrorResponse {
  val code = "INTERNAL_SERVER_ERROR"
}

case class MalformedJsonFailureErr(override val message: String) extends ErrorResponse {
  val code = "MALFORMED_JSON"
}

case object InvalidZReference extends ErrorResponse {
  val code    = "INVALID_Z_REFERENCE"
  val message = "Z reference is not formatted correctly"
}

case object InvalidLimitErr extends ErrorResponse {
  val code    = "INVALID_LIMIT"
  val message = "Invalid limit parameter provided"
}

case object InvalidCursorErr extends ErrorResponse {
  val code    = "INVALID_CURSOR"
  val message = "Invalid cursor parameter provided"
}

object ErrorResponse {

  implicit val malformedJsonFailureErrReads: Reads[MalformedJsonFailureErr] = Json.reads[MalformedJsonFailureErr]
  implicit val badRequestErrReads:           Reads[BadRequestErr]           = Json.reads[BadRequestErr]

  implicit val internalServerErrReads: Reads[InternalServerErr] =
    (JsPath \ "message")
      .readWithDefault[String](
        "There has been an issue processing your request"
      )
      .map(InternalServerErr.apply)

  private val singletons: Map[String, ErrorResponse] = Map(
    ObligationClosed.code           -> ObligationClosed,
    ReportingWindowClosed.code      -> ReportingWindowClosed,
    UnauthorisedErr.code            -> UnauthorisedErr,
    NinoOrAccountNumMissingErr.code -> NinoOrAccountNumMissingErr,
    NinoOrAccountNumInvalidErr.code -> NinoOrAccountNumInvalidErr,
    InvalidZReference.code          -> InvalidZReference,
    InvalidLimitErr.code            -> InvalidLimitErr,
    InvalidCursorErr.code           -> InvalidCursorErr,
    EmptyPayload.code               -> EmptyPayload,
    DuplicateNilReturnField.code    -> DuplicateNilReturnField,
    MissingNilReturn.code           -> MissingNilReturn,
    MonthlyReturnNotSubmitted.code  -> MonthlyReturnNotSubmitted
  )

  implicit val format: Format[ErrorResponse] = new Format[ErrorResponse] {
    override def reads(json: JsValue): JsResult[ErrorResponse] =
      (json \ "code").validate[String].flatMap {
        case "FORBIDDEN" =>
          Json.fromJson[MultipleErrorResponse](json)
        case "VALIDATION_FAILURE" if (json \ "errors").validate[Seq[SecondLevelValidationError]].isSuccess =>
          json.validate[SecondLevelValidationResponse]
        case "BAD_REQUEST" =>
          (json \ "errors").toOption match {
            case Some(_) => Json.fromJson[MultipleErrorResponse](json)
            case None    => Json.fromJson[BadRequestErr](json)
          }
        case "INTERNAL_SERVER_ERROR"           => internalServerErrReads.reads(json)
        case "MALFORMED_JSON"                  => malformedJsonFailureErrReads.reads(json)
        case code if singletons.contains(code) => JsSuccess(singletons(code))
        case other                             => JsError(s"Unknown error code: $other")
      }

    override def writes(errorResponse: ErrorResponse): JsValue = errorResponse match {
      case m: MultipleErrorResponse =>
        Json.toJson(m)(MultipleErrorResponse.format)
      case v: FieldValidationError =>
        Json.obj("code" -> v.code, "message" -> v.message, "path" -> v.path)
      case error: ErrorResponse =>
        Json.obj("code" -> error.code, "message" -> error.message)
    }
  }

  implicit def subtypeWrites[A <: ErrorResponse]: Writes[A] =
    format.contramap[A](er => er: ErrorResponse)
}

case class MultipleErrorResponse(
  code:    String,
  message: String = "Multiple issues found regarding your submission",
  errors:  Seq[ErrorResponse]
) extends ErrorResponse

object MultipleErrorResponse {
  implicit val format: OFormat[MultipleErrorResponse] = Json.format[MultipleErrorResponse]
}

case class ValidationFailureResponse(
  code:    String = "VALIDATION_FAILURE",
  message: String = "Bad request",
  errors:  Seq[FieldValidationError]
) extends ErrorResponse

object ValidationFailureResponse {
  implicit val format: OFormat[ValidationFailureResponse] = Json.format[ValidationFailureResponse]

  private def mapJsErrorToResponseCode(message: String): String = message match {
    case "error.path.missing" => "MISSING_FIELD"
    case _                    => "VALIDATION_ERROR"
  }

  private def formatFieldPath(jsPath: JsPath): String = {
    val pathString = jsPath.path
      .map {
        case KeyPathNode(key)     => s"/$key"
        case IdxPathNode(idx)     => s"/$idx"
        case RecursiveSearch(key) => s"//$key"
      }
      .mkString("")

    if (pathString.isEmpty) "/" else pathString
  }

  def createFromJsError(jsError: JsError): ValidationFailureResponse = {

    val fieldErrors: Seq[FieldValidationError] = jsError.errors.toSeq.flatMap { case (path, errors) =>
      errors.map { validationError =>
        FieldValidationError(
          code = mapJsErrorToResponseCode(validationError.message),
          message = validationError.message match {
            case "error.path.missing"            => "This field is required"
            case "error.min"                     => "This field must be greater than or equal to 0"
            case "error.expected.validenumvalue" => "Invalid month provided"
            case "error.expected.enumstring"     => "Invalid month provided must be a string"
            case "error.expected.jsnumber"       => "This field must be greater than or equal to 0"
            case other                           => other
          },
          path = formatFieldPath(path)
        )
      }
    }

    ValidationFailureResponse(errors = fieldErrors)
  }
}

case class FieldValidationError(
  code:    String,
  message: String,
  path:    String
) extends ErrorResponse

object FieldValidationError {
  implicit val format: OFormat[FieldValidationError] = Json.format[FieldValidationError]
}
