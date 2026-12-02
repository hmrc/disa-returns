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

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import play.api.libs.json._
import uk.gov.hmrc.disareturns.models.common._
import uk.gov.hmrc.disareturns.models.isaAccounts.IsaType
import uk.gov.hmrc.disareturns.utils.JsonValidation

import java.time.LocalDate

class JsonValidationSpec extends AnyWordSpec with Matchers {

  "JsonValidation.firstLevelValidatorExtractNinoAndAccount" should {

    "return Right when both nino and accountNumber are valid non-empty strings" in {
      val json   = Json.obj("nino" -> "AB123456C", "accountNumber" -> "ACC123")
      val result = JsonValidation.firstLevelValidatorExtractNinoAndAccount(json)
      result shouldBe Right(("AB123456C", "ACC123"))
    }

    "return Left(NinoOrAccountNumMissingErr) when nino field is missing" in {
      val json   = Json.obj("accountNumber" -> "ACC123")
      val result = JsonValidation.firstLevelValidatorExtractNinoAndAccount(json)
      result shouldBe Left(NinoOrAccountNumMissingErr)
    }

    "return Left(NinoOrAccountNumMissingErr) when accountNumber field is missing" in {
      val json   = Json.obj("nino" -> "AB123456C")
      val result = JsonValidation.firstLevelValidatorExtractNinoAndAccount(json)
      result shouldBe Left(NinoOrAccountNumMissingErr)
    }

    "return Left(NinoOrAccountNumInvalidErr) when one of the fields is empty string" in {
      val json   = Json.obj("nino" -> "", "accountNumber" -> "ACC123")
      val result = JsonValidation.firstLevelValidatorExtractNinoAndAccount(json)
      result shouldBe Left(NinoOrAccountNumInvalidErr)
    }

    "return Left(NinoOrAccountNumInvalidErr) when both fields are empty" in {
      val json   = Json.obj("nino" -> "", "accountNumber" -> "")
      val result = JsonValidation.firstLevelValidatorExtractNinoAndAccount(json)
      result shouldBe Left(NinoOrAccountNumInvalidErr)
    }
  }

  "JsonValidation.ensureValidNDJson" should {

    "return Right[JsValue] when passed a valid NDJson line" in {
      val line   = """{"accountNumber":"STD000001","nino":"AB000001C"}"""
      val result = JsonValidation.ensureValidNDJson(line)

      result shouldBe Right(Json.parse(line))
    }

    "return Right[JsValue] when passed a valid NDJson line with trailing whitespace tokens" in {
      val line   = """{"accountNumber":"STD000001","nino":"AB000001C"}    """
      val result = JsonValidation.ensureValidNDJson(line)

      result shouldBe Right(Json.parse(line))
    }

    "return Right[JsValue] with normalisation when passed numerical values" in {
      val line   = """{"number1":1000.00,"number2": 999.10, "number3":1.23}"""
      val result = JsonValidation.ensureValidNDJson(line)

      result shouldBe Right(Json.parse(line))
    }

    "return Right[JsValue] when there are leading whitespace tokens" in {
      val line   = """    {"accountNumber":"STD000001","nino":"AB000001C"}"""
      val result = JsonValidation.ensureValidNDJson(line)

      result shouldBe Right(Json.parse(line))
    }

    "return Left[MalformedJsonErr] when passed an empty line" in {
      val line   = ""
      val result = JsonValidation.ensureValidNDJson(line)

      result shouldBe Left(MalformedJsonFailureErr(message = "One of the NDJson lines contains malformed JSON"))
    }

    "return Left[MalformedJsonErr] when there are concatenated NDJson lines" in {
      val line   = """{"accountNumber":"STD000001","nino":"AB000001C"}{"accountNumber":"STD000001","nino":"AB000001C"}"""
      val result = JsonValidation.ensureValidNDJson(line)

      result shouldBe Left(MalformedJsonFailureErr(message = "One of the NDJson lines contains malformed JSON"))
    }

    "return Left[MalformedJsonErr] when there are trailing non-whitespace tokens" in {
      val line   = """{"accountNumber":"STD000001","nino":"AB000001C"}09vfd"""
      val result = JsonValidation.ensureValidNDJson(line)

      result shouldBe Left(MalformedJsonFailureErr(message = "One of the NDJson lines contains malformed JSON"))
    }
  }

  "JsonValidation.findDuplicateFields" should {

    "return JsSuccess when there are no duplicate fields" in {
      val jsonLine = """{"field1":"value1","field2":"value2"}"""
      val result   = JsonValidation.findDuplicateFields(jsonLine)
      result shouldBe a[JsSuccess[_]]
    }

    "return JsError when a duplicate field is found" in {
      val jsonLine = """{"field1":"value1","field1":"value2"}"""
      val result   = JsonValidation.findDuplicateFields(jsonLine)
      result                                                   shouldBe a[JsError]
      result.asInstanceOf[JsError].errors.head._2.head.message shouldBe "error.duplicateField"
    }
  }

  "JsonValidation.twoDecimalNum" should {

    "return JsSuccess for numbers with exactly two decimal places" in {
      val json = JsNumber(BigDecimal("12.34"))
      JsonValidation.twoDecimalNum.reads(json) shouldBe JsSuccess(BigDecimal("12.34"))
    }

    "return JsError for numbers with more than two decimal places" in {
      val json = JsNumber(BigDecimal("12.345"))
      JsonValidation.twoDecimalNum.reads(json).isError shouldBe true
    }

    "return JsError for numbers with one decimal place" in {
      val json = JsNumber(BigDecimal("12.3"))
      JsonValidation.twoDecimalNum.reads(json).isError shouldBe true
    }

    "return JsError for numbers with no decimal places" in {
      val json = JsNumber(BigDecimal("12"))
      JsonValidation.twoDecimalNum.reads(json).isError shouldBe true
    }

    "return JsError for non-numeric JSON values" in {
      val json = JsString("12.34")
      JsonValidation.twoDecimalNum.reads(json).isError shouldBe true
    }

    "return JsSuccess for the maximum amount" in {
      val json = JsNumber(BigDecimal("99999999999999.98"))
      JsonValidation.twoDecimalNum.reads(json) shouldBe JsSuccess(BigDecimal("99999999999999.98"))
    }

    "return JsError for an amount above the maximum" in {
      val json = JsNumber(BigDecimal("99999999999999.99"))
      JsonValidation.twoDecimalNum.reads(json).isError shouldBe true
    }

    "return JsSuccess for the minimum amount" in {
      val json = JsNumber(BigDecimal("-99999999999999.98"))
      JsonValidation.twoDecimalNum.reads(json) shouldBe JsSuccess(BigDecimal("-99999999999999.98"))
    }

    "return JsError for an amount below the minimum" in {
      val json = JsNumber(BigDecimal("-99999999999999.99"))
      JsonValidation.twoDecimalNum.reads(json).isError shouldBe true
    }
  }

  "JsonValidation.twoDecimalNumNonNegative" should {

    "return JsSuccess for valid non-negative numbers with two decimals" in {
      val json = JsNumber(BigDecimal("99.99"))
      JsonValidation.twoDecimalNumNonNegative.reads(json) shouldBe JsSuccess(BigDecimal("99.99"))
    }

    "return JsError for negative numbers" in {
      val json = JsNumber(BigDecimal("-1.00"))
      JsonValidation.twoDecimalNumNonNegative.reads(json).isError shouldBe true
    }

    "return JsError for numbers with more than two decimal places" in {
      val json = JsNumber(BigDecimal("1.234"))
      JsonValidation.twoDecimalNumNonNegative.reads(json).isError shouldBe true
    }

    "return JsError for numbers with no decimal places" in {
      val json = JsNumber(BigDecimal("1"))
      JsonValidation.twoDecimalNumNonNegative.reads(json).isError shouldBe true
    }

    "return JsError for non-numeric values" in {
      val json = JsString("notANumber")
      JsonValidation.twoDecimalNumNonNegative.reads(json).isError shouldBe true
    }

    "return JsSuccess for zero" in {
      val json = JsNumber(BigDecimal("0.00"))
      JsonValidation.twoDecimalNumNonNegative.reads(json) shouldBe JsSuccess(BigDecimal("0.00"))
    }

    "return JsSuccess for the maximum amount" in {
      val json = JsNumber(BigDecimal("99999999999999.98"))
      JsonValidation.twoDecimalNumNonNegative.reads(json) shouldBe JsSuccess(BigDecimal("99999999999999.98"))
    }

    "return JsError for an amount above the maximum" in {
      val json = JsNumber(BigDecimal("99999999999999.99"))
      JsonValidation.twoDecimalNumNonNegative.reads(json).isError shouldBe true
    }
  }

  "JsonValidation.stringPattern" should {

    "return JsSuccess when the string matches the provided regex" in {
      val regex  = "^[A-Z]{3}$".r
      val reader = JsonValidation.stringPattern(regex, "INVALID_CODE")
      reader.reads(JsString("ABC")) shouldBe JsSuccess("ABC")
    }

    "return JsError when the string does not match the regex" in {
      val regex  = "^[A-Z]{3}$".r
      val reader = JsonValidation.stringPattern(regex, "INVALID_CODE")
      val result = reader.reads(JsString("ABCD"))
      result.isError shouldBe true
    }

    "return JsError when value is not a JsString" in {
      val regex  = "^[A-Z]{3}$".r
      val reader = JsonValidation.stringPattern(regex, "INVALID_CODE")
      val result = reader.reads(JsNumber(123))
      result.isError shouldBe true
    }
  }

  "JsonValidation.forenameReads" should {

    "return JsSuccess for a single character name" in {
      JsonValidation.forenameReads.reads(JsString("J")) shouldBe JsSuccess("J")
    }

    "return JsSuccess for a name of 99 characters" in {
      val name = "a" * 99
      JsonValidation.forenameReads.reads(JsString(name)) shouldBe JsSuccess(name)
    }

    "return JsSuccess for a name containing a hyphen" in {
      JsonValidation.forenameReads.reads(JsString("Jean-Pierre")) shouldBe JsSuccess("Jean-Pierre")
    }

    "return JsSuccess for a name containing a space" in {
      JsonValidation.forenameReads.reads(JsString("Peter James")) shouldBe JsSuccess("Peter James")
    }

    "return JsSuccess for a name containing an apostrophe" in {
      JsonValidation.forenameReads.reads(JsString("O'Neil")) shouldBe JsSuccess("O'Neil")
    }

    "return JsError for an empty name" in {
      JsonValidation.forenameReads.reads(JsString("")).isError shouldBe true
    }

    "return JsError for a name containing only spaces" in {
      JsonValidation.forenameReads.reads(JsString("   ")).isError shouldBe true
    }

    "return JsError for a name longer than 99 characters" in {
      JsonValidation.forenameReads.reads(JsString("a" * 100)).isError shouldBe true
    }

    "return JsError for a name containing a digit" in {
      JsonValidation.forenameReads.reads(JsString("Jean2")).isError shouldBe true
    }

    "return JsError for a name containing an accented character" in {
      JsonValidation.forenameReads.reads(JsString("Zoë")).isError shouldBe true
    }

    "return JsError for a name containing an underscore" in {
      JsonValidation.forenameReads.reads(JsString("Jean_Pierre")).isError shouldBe true
    }

    "return JsError when value is not a JsString" in {
      JsonValidation.forenameReads.reads(JsNumber(123)).isError shouldBe true
    }
  }

  "JsonValidation.surnameReads" should {

    "return JsSuccess for a two character name" in {
      JsonValidation.surnameReads.reads(JsString("Li")) shouldBe JsSuccess("Li")
    }

    "return JsSuccess for a name of 99 characters" in {
      val name = "a" * 99
      JsonValidation.surnameReads.reads(JsString(name)) shouldBe JsSuccess(name)
    }

    "return JsSuccess for a name containing spaces and a hyphen" in {
      JsonValidation.surnameReads.reads(JsString("van Cholmondley-warner")) shouldBe JsSuccess("van Cholmondley-warner")
    }

    "return JsSuccess for a name containing an apostrophe" in {
      JsonValidation.surnameReads.reads(JsString("O'Brien")) shouldBe JsSuccess("O'Brien")
    }

    "return JsError for a single character name" in {
      JsonValidation.surnameReads.reads(JsString("S")).isError shouldBe true
    }

    "return JsError for an empty name" in {
      JsonValidation.surnameReads.reads(JsString("")).isError shouldBe true
    }

    "return JsError for a name containing only spaces" in {
      JsonValidation.surnameReads.reads(JsString("  ")).isError shouldBe true
    }

    "return JsError for a name longer than 99 characters" in {
      JsonValidation.surnameReads.reads(JsString("a" * 100)).isError shouldBe true
    }

    "return JsError for a name containing a digit" in {
      JsonValidation.surnameReads.reads(JsString("Smith2")).isError shouldBe true
    }

    "return JsError for a name containing a full stop" in {
      JsonValidation.surnameReads.reads(JsString("Smith.")).isError shouldBe true
    }

    "return JsError when value is not a JsString" in {
      JsonValidation.surnameReads.reads(JsNumber(123)).isError shouldBe true
    }
  }

  "JsonValidation.strictLocalDateReads" should {

    "successfully parse a valid ISO date string" in {
      val json = JsString("2024-12-31")
      JsonValidation.strictLocalDateReads.reads(json) shouldBe JsSuccess(LocalDate.of(2024, 12, 31))
    }

    "return JsError for invalid date format" in {
      val json = JsString("31-12-2024")
      JsonValidation.strictLocalDateReads.reads(json).isError shouldBe true
    }

    "return JsError for non-string values" in {
      val json = JsNumber(12345)
      JsonValidation.strictLocalDateReads.reads(json).isError shouldBe true
    }
  }

  "JsonValidation.nonEmptyStringReads" should {

    "return JsSuccess for a non-empty string" in {
      JsonValidation.nonEmptyStringReads.reads(JsString("abc")) shouldBe JsSuccess("abc")
    }

    "return JsError for an empty string" in {
      JsonValidation.nonEmptyStringReads.reads(JsString("")) shouldBe a[JsError]
    }

    "return JsError for whitespace-only string" in {
      JsonValidation.nonEmptyStringReads.reads(JsString("   ")) shouldBe a[JsError]
    }

    "return JsError for non-string JSON" in {
      JsonValidation.nonEmptyStringReads.reads(JsNumber(123)) shouldBe a[JsError]
    }
  }

  "JsonValidation.nino" should {

    "return JsSuccess for a valid NINO" in {
      JsonValidation.ninoReads.reads(JsString("AB123456C")) shouldBe JsSuccess("AB123456C")
    }

    "return JsSuccess for a valid NINO without a suffix" in {
      JsonValidation.ninoReads.reads(JsString("AB123456")) shouldBe JsSuccess("AB123456")
    }

    "return JsError for an invalid NINO" in {
      val result = JsonValidation.ninoReads.reads(JsString("123456"))
      result.isError                                           shouldBe true
      result.asInstanceOf[JsError].errors.head._2.head.message shouldBe "error.expected"
    }

    "return JsError for a NINO with a suffix outside A to D" in {
      JsonValidation.ninoReads.reads(JsString("AB123456E")).isError shouldBe true
    }

    "return JsError for a NINO with fewer than six digits" in {
      JsonValidation.ninoReads.reads(JsString("AB12345C")).isError shouldBe true
    }

    "return JsError for a lowercase NINO" in {
      JsonValidation.ninoReads.reads(JsString("ab123456c")).isError shouldBe true
    }

    "return JsError for a NINO with O as the second letter" in {
      JsonValidation.ninoReads.reads(JsString("AO123456C")).isError shouldBe true
    }

    "return JsError for a NINO with the BG prefix" in {
      JsonValidation.ninoReads.reads(JsString("BG123456C")).isError shouldBe true
    }

    "return JsError for a NINO with the GB prefix" in {
      JsonValidation.ninoReads.reads(JsString("GB123456C")).isError shouldBe true
    }

    "return JsError for a NINO with the NK prefix" in {
      JsonValidation.ninoReads.reads(JsString("NK123456C")).isError shouldBe true
    }

    "return JsError for a NINO with the KN prefix" in {
      JsonValidation.ninoReads.reads(JsString("KN123456C")).isError shouldBe true
    }

    "return JsError for a NINO with the NT prefix" in {
      JsonValidation.ninoReads.reads(JsString("NT123456C")).isError shouldBe true
    }

    "return JsError for a NINO with the TN prefix" in {
      JsonValidation.ninoReads.reads(JsString("TN123456C")).isError shouldBe true
    }

    "return JsError for a NINO with the ZZ prefix" in {
      JsonValidation.ninoReads.reads(JsString("ZZ123456C")).isError shouldBe true
    }
  }

  "JsonValidation.accountNumber" should {

    "return JsSuccess for a valid account number" in {
      JsonValidation.accountNumberReads.reads(JsString("ACC-1234/56")) shouldBe JsSuccess("ACC-1234/56")
    }

    "return JsError for an invalid account number" in {
      val result = JsonValidation.accountNumberReads.reads(JsString("!@#$%^"))
      result.isError                                           shouldBe true
      result.asInstanceOf[JsError].errors.head._2.head.message shouldBe "error.expected"
    }
  }

  "JsonValidation.lifetimeIsaTypeReads" should {

    "return JsSuccess when isaType is LIFETIME" in {
      val json = JsString("LIFETIME")
      JsonValidation.lifetimeIsaTypeReads.reads(json) shouldBe JsSuccess(IsaType.LIFETIME)
    }

    "return JsError when isaType is a different valid IsaType" in {
      val json   = JsString("CASH")
      val result = JsonValidation.lifetimeIsaTypeReads.reads(json)
      result.isError shouldBe true
      result.toString  should include("error.expected.lifetime.isatype")
    }

    "return JsError when isaType is an unrecognised string" in {
      val json   = JsString("UNKNOWN_TYPE")
      val result = JsonValidation.lifetimeIsaTypeReads.reads(json)
      result.isError shouldBe true
      result.toString  should include("error.expected.lifetime.isatype")
    }

    "return JsError when isaType is not a JsString" in {
      val json   = JsNumber(123)
      val result = JsonValidation.lifetimeIsaTypeReads.reads(json)
      result.isError shouldBe true
      result.toString  should include("error.expected.lifetime.isatype")
    }
  }

  "JsonValidation.standardIsaTypeReads" should {

    "return JsSuccess for non-LIFETIME ISA types" in {
      val validTypes = Seq("CASH", "STOCKS_AND_SHARES", "INNOVATIVE_FINANCE")
      validTypes.foreach { t =>
        JsonValidation.standardIsaTypeReads.reads(JsString(t)) shouldBe JsSuccess(IsaType.withName(t))
      }
    }

    "return JsError when isaType is LIFETIME" in {
      val json   = JsString("LIFETIME")
      val result = JsonValidation.standardIsaTypeReads.reads(json)
      result.isError shouldBe true
      result.toString  should include("error.expected.standard.isatype")
    }

    "return JsError for unrecognised isaType strings" in {
      val json   = JsString("UNKNOWN_TYPE")
      val result = JsonValidation.standardIsaTypeReads.reads(json)
      result.isError shouldBe true
      result.toString  should include("error.expected.standard.isatype")
    }

    "return JsError for non-string values" in {
      val json   = JsNumber(123)
      val result = JsonValidation.standardIsaTypeReads.reads(json)
      result.isError shouldBe true
      result.toString  should include("error.expected.standard.isatype")
    }
  }
}
