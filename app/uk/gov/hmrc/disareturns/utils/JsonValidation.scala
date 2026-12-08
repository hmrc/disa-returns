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

import com.fasterxml.jackson.databind.{DeserializationFeature, ObjectMapper}
import play.api.Logging
import play.api.libs.json._
import play.api.libs.json.jackson.PlayJsonMapperModule
import uk.gov.hmrc.disareturns.models.common.{ErrorResponse, MalformedJsonFailureErr}
import uk.gov.hmrc.disareturns.models.monthly.*
import uk.gov.hmrc.disareturns.models.monthly.MonthlyReturnIsaType.MonthlyReturnIsaType

import java.time.LocalDate
import scala.math.BigDecimal.RoundingMode
import scala.util.matching.Regex
import scala.util.{Failure, Success, Try}

object JsonValidation extends Logging {

  def firstLevelValidatorExtractNinoAndAccount(json: JsValue): Either[ErrorResponse, (String, String)] = {
    val ninoResult    = (json \ "nino").validate[String](nonEmptyStringReads)
    val accountResult = (json \ "accountNumber").validate[String](nonEmptyStringReads)

    (ninoResult, accountResult) match {
      case (JsSuccess(nino, _), JsSuccess(accountNumber, _)) =>
        Right((nino, accountNumber))
      case (JsError(_), _) | (_, JsError(_)) =>
        if ((json \ "nino").isInstanceOf[JsUndefined] || (json \ "accountNumber").isInstanceOf[JsUndefined])
          Left(NinoOrAccountNumMissingErr)
        else Left(NinoOrAccountNumInvalidErr)
    }
  }

  def ensureValidNDJson(s: String): Either[ErrorResponse, JsValue] = {
    val mapper = new ObjectMapper()
      .registerModule(new PlayJsonMapperModule(JsonConfig.settings))
      .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)

    Try(mapper.readValue(s.trim, classOf[JsValue])) match {
      case Success(value) => Right(value)
      case Failure(ex) =>
        logger.info(s"[JsonValidation][ensureValidNDJson] Unable to parse: [$s] as valid NDJson with exception: [$ex]")
        Left(MalformedJsonFailureErr(message = "One of the NDJson lines contains malformed JSON"))
    }
  }

  def findDuplicateFields(line: String): JsResult[Unit] = {
    val keys = "\"([^\"]+)\"\\s*:".r.findAllMatchIn(line).map(_.group(1)).toList
    keys.diff(keys.distinct).headOption match {
      case Some(dupKey) =>
        JsError(JsPath \ dupKey, JsonValidationError("error.duplicateField", s"Duplicate field detected: $dupKey"))
      case None =>
        JsSuccess(())
    }
  }

  private val maxAmount: BigDecimal = BigDecimal("99999999999999.98")
  private val minAmount: BigDecimal = -maxAmount

  val twoDecimalNum: Reads[BigDecimal] = Reads[BigDecimal] {
    case JsNumber(v) if v.scale == 2 && v >= minAmount && v <= maxAmount => JsSuccess(v)
    case JsNumber(_)                                                     => JsError("error.expected.2decimal.nonnegative")
    case _                                                               => JsError("error.expected.number")
  }

  val twoDecimalNumNonNegative: Reads[BigDecimal] = Reads[BigDecimal] {
    case JsNumber(v) if v.scale == 2 && v >= 0 && v <= maxAmount => JsSuccess(v)
    case JsNumber(_)                                             => JsError("error.expected.2decimal.nonnegative")
    case _                                                       => JsError("error.expected.number")
  }

  implicit val twoDecimalWrites: Writes[BigDecimal] =
    Writes(v => JsNumber(v.setScale(2, RoundingMode.UNNECESSARY)))

  implicit val strictLocalDateReads: Reads[LocalDate] = Reads {
    case JsString(str) =>
      Try(LocalDate.parse(str)).map(JsSuccess(_)).getOrElse(JsError("error.expected.date.iso"))
    case _ => JsError("error.expected.jsstring")
  }

  implicit val nonEmptyStringReads: Reads[String] = Reads[String] {
    case JsString(s) if s.trim.nonEmpty => JsSuccess(s)
    case JsString(_)                    => JsError("error.expected.jsstring")
    case _                              => JsError("error.expected.jsstring")
  }

  val lifetimeIsaTypeReads: Reads[MonthlyReturnIsaType] = Reads[MonthlyReturnIsaType] {
    case JsString(s) if s == MonthlyReturnIsaType.LIFETIME.toString =>
      JsSuccess(MonthlyReturnIsaType.LIFETIME)
    case JsString(_) =>
      JsError("error.expected.lifetime.isatype")
    case _ =>
      JsError("error.expected.lifetime.isatype")
  }

  val standardIsaTypeReads: Reads[MonthlyReturnIsaType] = Reads {
    case JsString(s) =>
      Try(MonthlyReturnIsaType.withName(s)) match {
        case Success(t) if t != MonthlyReturnIsaType.LIFETIME => JsSuccess(t)
        case _                                                => JsError("error.expected.standard.isatype")
      }
    case _ => JsError("error.expected.standard.isatype")
  }

  private val ninoRegex =
    "^((?:[ACEHJLMOPRSWXY][A-CEGHJ-NPR-TW-Z]|B[A-CEHJ-NPR-TW-Z]|G[ACEGHJ-NPR-TW-Z]|[KT][A-CEGHJ-MPR-TW-Z]|N[A-CEGHJL-NPR-SW-Z]|Z[A-CEGHJ-NPR-TW-Y])[0-9]{6}[A-D]?)$".r
  private val accountNumberRegex = "^[A-Za-z0-9 /:-]{1,20}$".r

  def stringPattern(pattern: Regex, errorMsg: String): Reads[String] =
    Reads[String] {
      case JsString(s) if pattern.matches(s) => JsSuccess(s)
      case JsString(_)                       => JsError(errorMsg)
      case _                                 => JsError("error.expected.string")
    }

  val ninoReads:          Reads[String] = stringPattern(ninoRegex, "error.expected")
  val accountNumberReads: Reads[String] = stringPattern(accountNumberRegex, "error.expected")

  private val nameMaxLength = 99

  private def nameReads(minLength: Int): Reads[String] = {
    val nameRegex = s"^[A-Za-z '-]{$minLength,$nameMaxLength}$$".r
    Reads[String] {
      case JsString(s) if s.trim.nonEmpty && nameRegex.matches(s) => JsSuccess(s)
      case JsString(_)                                            => JsError("error.expected")
      case _                                                      => JsError("error.expected.jsstring")
    }
  }

  val nameReads:    Reads[String] = nameReads(minLength = 1)
  val surnameReads: Reads[String] = nameReads(minLength = 2)
}
