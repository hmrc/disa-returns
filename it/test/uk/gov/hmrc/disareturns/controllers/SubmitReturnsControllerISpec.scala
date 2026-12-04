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

package uk.gov.hmrc.disareturns.controllers

import com.github.tomakehurst.wiremock.client.WireMock.*
import play.api.http.HeaderNames.{AUTHORIZATION, CONTENT_TYPE}
import play.api.http.Status.*
import play.api.libs.json.*
import play.api.libs.ws.DefaultBodyWritables.writeableOf_String
import play.api.libs.ws.WSResponse
import play.api.test.Helpers.await
import uk.gov.hmrc.disareturns.models.common.*
import uk.gov.hmrc.disareturns.utils.BaseIntegrationSpec

class SubmitReturnsControllerISpec extends BaseIntegrationSpec {

  val testTaxYear = "2026-27"

  override val testHeaders: Seq[(String, String)] = Seq(
    "X-Client-ID" -> testClientId,
    AUTHORIZATION -> "mock-bearer-token",
    CONTENT_TYPE  -> "application/x-ndjson"
  )

  val validLifetimeIsaSubscription =
    """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":"MiddleA","lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.01,"amountTransferredOut": 2500.21,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.31,"marketValueOfAccount":10000.31,"lisaQualifyingAddition":-5000.31,"lisaBonusClaim":5000.31}"""
  val validLifetimeIsaClosure =
    """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstB","middleName":"MiddleB","lastName":"LastB","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":-5000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01"}"""
  val validStandardIsaSubscription =
    """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstC","middleName":"MiddleC","lastName":"LastC","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""
  val validStandardIsaClosure =
    """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstD","lastName":"LastD","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.99,"amountTransferredOut": 2500.99,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.99,"marketValueOfAccount":10000.99,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""

  "POST /monthly/:zReference" should {

    "return 204 for successful submission - LifetimeIsaSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturnWithBodyAssert(OK, validZReference, testTaxYear, 9, validLifetimeIsaSubscription)

      val result = submitMonthlyReturnRequest(validLifetimeIsaSubscription)
      result.status shouldBe NO_CONTENT
    }

    "return 204 for successful submission - LifetimeIsaClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturnWithBodyAssert(OK, validZReference, testTaxYear, 9, validLifetimeIsaClosure)

      val result = submitMonthlyReturnRequest(validLifetimeIsaClosure)
      result.status shouldBe NO_CONTENT
    }

    "return 204 for successful submission - StandardIsaSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturnWithBodyAssert(OK, validZReference, testTaxYear, 9, validStandardIsaSubscription)

      val result = submitMonthlyReturnRequest(validStandardIsaSubscription)
      result.status shouldBe NO_CONTENT
    }

    "return 204 for successful submission - StandardIsaClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturnWithBodyAssert(OK, validZReference, testTaxYear, 9, validStandardIsaClosure)

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)
      result.status shouldBe NO_CONTENT
    }

    "return 204 for successful submission - StandardIsaClosure when middleName is null" in {
      val validStandardIsaClosureMiddleNameNull =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstD","middleName": null,"lastName":"LastD","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.99,"amountTransferredOut": 2500.99,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.99,"marketValueOfAccount":10000.99,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturnWithBodyAssert(OK, validZReference, testTaxYear, 9, validStandardIsaClosureMiddleNameNull)

      val result = submitMonthlyReturnRequest(validStandardIsaClosureMiddleNameNull)
      result.status shouldBe NO_CONTENT
    }
  }

  "return 204 for NDJSON payload with trailing newline at the end of the payload" in {
    stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
    stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
    stubStoreMonthlyReturn(OK, validZReference, testTaxYear, 9)

    val payload = validStandardIsaSubscription + "\n" + validStandardIsaClosure + "\n"
    val result  = submitMonthlyReturnRequest(payload)

    result.status shouldBe NO_CONTENT
  }

  "return 204 for NDJSON payload without trailing newline at the end of the payload" in {
    stubAuth()
    stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
    stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
    stubStoreMonthlyReturn(OK, validZReference, testTaxYear, 9)

    val result = await(
      ws.url(
        s"http://localhost:$port/monthly/$validZReference"
      ).withFollowRedirects(follow = false)
        .withHttpHeaders(
          testHeaders: _*
        )
        .post(validLifetimeIsaClosure)
    )
    result.status shouldBe NO_CONTENT
  }

  "POST /monthly/:zReference path parameter validation checks" should {

    "return 400 with correct error response when an invalid zReference is provided" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val result = submitMonthlyReturnRequest(zReference = "Invalid", requestBody = validStandardIsaClosure)
      result.json.as[ErrorResponse] shouldBe InvalidZReference
    }

  }

  "POST /monthly/:zReference payload validation checks" should {

    "return 400 with correct error response when request body is missing accountNumber" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)
      result.json.as[ErrorResponse] shouldBe NinoOrAccountNumMissingErr

    }

    "return 400 with correct error response body when request body has invalid accountNumber" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":123,"nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)
      result.json.as[ErrorResponse] shouldBe NinoOrAccountNumInvalidErr

    }

    "return 400 with correct error response body when request body has invalid accountNumber that doesn't match the regex" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"=!","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "=!",
            code = "INVALID_ACCOUNT_NUMBER",
            message = "Account number is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing nino" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)
      result.json.as[ErrorResponse] shouldBe NinoOrAccountNumMissingErr
    }

    "return 400 with correct error response body when request body has invalid nino" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":123,"firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)
      result.json.as[ErrorResponse] shouldBe NinoOrAccountNumInvalidErr

    }

    "return 400 with every error on the line when request body has multiple validation errors - invalid first & last name" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"","middleName":null,"lastName":"","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_FIRST_NAME",
            message = "First name is not formatted correctly"
          ),
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LAST_NAME",
            message = "Last name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid nino that doesn't match the regex" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB",
            accountNumber = "STD000001",
            code = "INVALID_NINO",
            message = "Nino is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid first name" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":123,"middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_FIRST_NAME",
            message = "First name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when first name contains invalid characters" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val standardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean2","middleName":"Peter","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_FIRST_NAME",
            message = "First name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when first name is longer than 99 characters" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val standardIsaSubscription =
        s"""{"accountNumber":"STD000001","nino":"AB000001C","firstName":"${"a" * 100}","middleName":"Peter","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_FIRST_NAME",
            message = "First name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when middle name contains invalid characters" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val standardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"Peter_James","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_MIDDLE_NAME",
            message = "Middle name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when middle name is empty" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val standardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_MIDDLE_NAME",
            message = "Middle name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when last name contains invalid characters" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val standardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"Peter","lastName":"Smith.","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LAST_NAME",
            message = "Last name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when last name is shorter than 2 characters" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val standardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"Peter","lastName":"S","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LAST_NAME",
            message = "Last name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when amount transferred in is above the maximum amount" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val standardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"Peter","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 99999999999999.99,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_AMOUNT_TRANSFERRED_IN",
            message = "Amount transferred in is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when lisa qualifying addition is above the maximum amount" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val lifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"Peter","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":99999999999999.99,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(lifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LISA_QUALIFYING_ADDITION",
            message = "Lisa qualifying addition is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when lisa bonus claim is below the minimum amount" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val lifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"Peter","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":-99999999999999.99}"""

      val result = submitMonthlyReturnRequest(lifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LISA_BONUS_CLAIM",
            message = "Lisa bonus claim is not formatted correctly"
          )
        )
      )
    }

    "return 204 when amounts are at the maximum amount and lisa amounts are at the minimum amount" in {
      val lifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean","middleName":"Peter","lastName":"Smith","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn":99999999999999.98,"amountTransferredOut":99999999999999.98,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":99999999999999.98,"marketValueOfAccount":99999999999999.98,"lisaQualifyingAddition":-99999999999999.98,"lisaBonusClaim":-99999999999999.98}"""
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturnWithBodyAssert(OK, validZReference, testTaxYear, 9, lifetimeIsaSubscription)

      val result = submitMonthlyReturnRequest(lifetimeIsaSubscription)

      result.status shouldBe NO_CONTENT
    }

    "return 204 when names contain spaces, apostrophes and hyphens" in {
      val standardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"Jean-Pierre","middleName":"Peter James","lastName":"O'Neil-Smith","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CREATED, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturnWithBodyAssert(OK, validZReference, testTaxYear, 9, standardIsaSubscription)

      val result = submitMonthlyReturnRequest(standardIsaSubscription)

      result.status shouldBe NO_CONTENT
    }

    "return 400 with correct error response when request body is missing first name" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_FIRST_NAME",
            message = "First name field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid middle name" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":123,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_MIDDLE_NAME",
            message = "Middle name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid last name" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":123,"dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LAST_NAME",
            message = "Last name is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing last name" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidJson =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidJson)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_LAST_NAME",
            message = "Last name field is missing"
          ),
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_AMOUNT_TRANSFERRED_IN",
            message = "Amount transferred in field is missing"
          ),
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_AMOUNT_TRANSFERRED_OUT",
            message = "Amount transferred out field is missing"
          )
        )
      )
    }

    "return 400 with only the configured maximum of 200 errors when 70 records each have 3 errors (missing last name, amount transferred in and amount transferred out)" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val lineWithThreeErrors =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(Seq.fill(70)(lineWithThreeErrors).mkString("\n"))

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] match {
        case response: SecondLevelValidationResponse => response.errors should have size 200
        case other => fail(s"Unexpected error response: $other")
      }
    }

    "return 400 with correct error response body when request body has invalid DOB - wrong format" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-0-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_DATE_OF_BIRTH",
            message = "Date of birth is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid DOB - JsNumber" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":123,"isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_DATE_OF_BIRTH",
            message = "Date of birth is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing DOB" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_DATE_OF_BIRTH",
            message = "Date of birth field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid ISA type" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"INVALID","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_ISA_TYPE",
            message = "Isa type is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has an invalid standard ISA type for LifetimeIsaClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":-5000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01"}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_ISA_TYPE",
            message = "Isa type is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has an invalid standard ISA type for LifetimeIsaSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"INNOVATIVE_FINANCE","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_ISA_TYPE",
            message = "Isa type is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has an invalid lifetime ISA type for StandardIsaSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_ISA_TYPE",
            message = "Isa type is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has an invalid lifetime ISA type for StandardIsaClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"LIFETIME","closureDate":"2025-06-01","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_ISA_TYPE",
            message = "Isa type is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a missing ISA type for LifetimeIsaClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":-5000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01"}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_ISA_TYPE",
            message = "Isa type field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a missing ISA type for LifetimeIsaSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_ISA_TYPE",
            message = "Isa type field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a missing ISA type for StandardIsaSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_ISA_TYPE",
            message = "Isa type field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a missing ISA type for StandardIsaClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"LIFETIME","closureDate":"2025-06-01","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_ISA_TYPE",
            message = "Isa type field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid dateOfLastSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-1","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""
          .strip()

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_DATE_OF_LAST_SUBSCRIPTION",
            message = "Date of last subscription is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing dateOfLastSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_DATE_OF_LAST_SUBSCRIPTION",
            message = "Date of last subscription field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid dateOfFirstSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-1","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_DATE_OF_FIRST_SUBSCRIPTION",
            message = "Date of first subscription is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing amountTransferredIn" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-11","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_AMOUNT_TRANSFERRED_IN",
            message = "Amount transferred in field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid amountTransferredIn" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn":2500.0,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-11","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_AMOUNT_TRANSFERRED_IN",
            message = "Amount transferred in is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a negative amountTransferredIn" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn":-20.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-11","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_AMOUNT_TRANSFERRED_IN",
            message = "Amount transferred in is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing amountTransferredOut" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"dateOfFirstSubscription":"2025-06-11","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_AMOUNT_TRANSFERRED_OUT",
            message = "Amount transferred out field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid amountTransferredOut" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut":2500.0,"dateOfFirstSubscription":"2025-06-11","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_AMOUNT_TRANSFERRED_OUT",
            message = "Amount transferred out is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a negative amountTransferredOut" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn":20.00,"amountTransferredOut": -2500.00,"dateOfFirstSubscription":"2025-06-11","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_AMOUNT_TRANSFERRED_OUT",
            message = "Amount transferred out is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing dateOfFirstSubscription" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_DATE_OF_FIRST_SUBSCRIPTION",
            message = "Date of first subscription field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid totalCurrentYearSubscriptionsToDate" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":"Invalid","marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_TOTAL_CURRENT_YEAR_SUBSCRIPTIONS_TO_DATE",
            message = "Total current year subscriptions to date is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a negative totalCurrentYearSubscriptionsToDate" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":"-20.00","marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_TOTAL_CURRENT_YEAR_SUBSCRIPTIONS_TO_DATE",
            message = "Total current year subscriptions to date is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing totalCurrentYearSubscriptionsToDate" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_TOTAL_CURRENT_YEAR_SUBSCRIPTIONS_TO_DATE",
            message = "Total current year subscriptions to date field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid marketValueOfAccount" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.0,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_MARKET_VALUE_OF_ACCOUNT",
            message = "Market value of account is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has a negative marketValueOfAccount" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":-10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_MARKET_VALUE_OF_ACCOUNT",
            message = "Market value of account is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing marketValueOfAccount" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_MARKET_VALUE_OF_ACCOUNT",
            message = "Market value of account field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid lisaQualifyingAddition" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":"money","lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LISA_QUALIFYING_ADDITION",
            message = "Lisa qualifying addition is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing lisaQualifyingAddition" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaBonusClaim":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_LISA_QUALIFYING_ADDITION",
            message = "Lisa qualifying addition field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid lisaBonusClaim" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":"money"}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_LISA_BONUS_CLAIM",
            message = "Lisa bonus claim is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing lisaBonusClaim" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaSubscription =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaSubscription)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_LISA_BONUS_CLAIM",
            message = "Lisa bonus claim field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid flexibleIsa" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":123}""".stripMargin

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_FLEXIBLE_ISA",
            message = "Flexible isa is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing flexibleIsa" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01"}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_FLEXIBLE_ISA",
            message = "Flexible isa field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid closureDate" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-1","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_CLOSURE_DATE",
            message = "Closure date is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing closureDate" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_CLOSURE_DATE",
            message = "Closure date field is missing"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid reasonForClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"INVALID","closureDate":"2025-06-01","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_REASON_FOR_CLOSURE",
            message = "Reason for closure is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid ALL_FUNDS_WITHDRAWN reasonForClosure for a standard ISA" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"ALL_FUNDS_WITHDRAWN","closureDate":"2025-06-01","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_REASON_FOR_CLOSURE",
            message = "Reason for closure is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid TRANSFERRED_IN_FULL reasonForClosure for a standard ISA" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"TRANSFERRED_IN_FULL","closureDate":"2025-06-01","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_REASON_FOR_CLOSURE",
            message = "Reason for closure is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response body when request body has invalid reasonForClosure for a Lifetime ISA" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidLifetimeIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"LIFETIME","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfFirstSubscription":"2025-06-01","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"lisaQualifyingAddition":5000.00,"lisaBonusClaim":-5000.00,"reasonForClosure":"INVALID","closureDate":"2025-06-01"}"""

      val result = submitMonthlyReturnRequest(invalidLifetimeIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_REASON_FOR_CLOSURE",
            message = "Reason for closure is not formatted correctly"
          )
        )
      )
    }

    "return 400 with correct error response when request body is missing reasonForClosure" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"closureDate":"2025-06-01","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "MISSING_REASON_FOR_CLOSURE",
            message = "Reason for closure field is missing"
          )
        )
      )
    }

    "return 400 with correct error response when request payload is missing/invalid fields on each submitted ISA account" in {
      val invalidStandardIsaClosure1 =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":123,"middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""
      val invalidStandardIsaClosure2 =
        """{"accountNumber":"STD000002","nino":"AB000002C","firstName":"FirstA","middleName":null,"dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure1 + "\n" + invalidStandardIsaClosure2 + "\n")
      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "INVALID_FIRST_NAME",
            message = "First name is not formatted correctly"
          ),
          SecondLevelValidationError(
            nino = "AB000002C",
            accountNumber = "STD000002",
            code = "MISSING_LAST_NAME",
            message = "Last name field is missing"
          )
        )
      )
    }

    "return 400 with correct error response when first NDJSON line has second-level field validation error & second NDJSON line has invalid nino (first level validation) error" in {
      val invalidStandardIsaClosure1 =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":123,"middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""
      val invalidStandardIsaClosure2 =
        """{"accountNumber":"STD000002","nino":233,"firstName":"FirstA","middleName":null, "lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure1 + "\n" + invalidStandardIsaClosure2 + "\n")
      result.status                 shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe NinoOrAccountNumInvalidErr
    }

    "return 400 with correct error response when first NDJSON line has second-level field validation error & second NDJSON line has missing nino (first level validation) error" in {
      val invalidStandardIsaClosure1 =
        """{"accountNumber":"STD000001","nino":"AB000001C","firstName":123,"middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""
      val invalidStandardIsaClosure2 =
        """{"accountNumber":"STD000002","firstName":"FirstA","middleName":null, "lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure1 + "\n" + invalidStandardIsaClosure2 + "\n")
      result.status                 shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe NinoOrAccountNumMissingErr
    }

    "return 400 with correct error response when duplicate nino fields are provided in a single IsaAccount" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidStandardIsaClosure =
        """{"accountNumber":"STD000001","nino":"AB000001C","nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","amountTransferredIn": 2500.00,"amountTransferredOut": 2500.00,"dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"reasonForClosure":"CANCELLED","closureDate":"2025-06-01","flexibleIsa":false}"""

      val result = submitMonthlyReturnRequest(invalidStandardIsaClosure)

      result.status shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe SecondLevelValidationResponse(
        errors = Seq(
          SecondLevelValidationError(
            nino = "AB000001C",
            accountNumber = "STD000001",
            code = "DUPLICATE_NINO",
            message = "Duplicate Nino field detected in this record"
          )
        )
      )
    }

    "return 400 with correct error response body request body when json is malformed" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val invalidJson =
        """{"accountNumber":MALFORMEDJSON,"nino":"AB000001C","firstName":"FirstA","middleName":null,"lastName":"LastA","dateOfBirth":"1980-01-02","isaType":"STOCKS_AND_SHARES","dateOfLastSubscription":"2025-06-01","totalCurrentYearSubscriptionsToDate":2500.00,"marketValueOfAccount":10000.00,"dateOfFirstSubscription":"2025-06-01","closureDate":"2025-06-01", "lisaQualifyingAddition":"10000.00", "lisaBonusClaim":"10000.00"}"""

      val result = submitMonthlyReturnRequest(invalidJson)

      result.status                 shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe MalformedJsonFailureErr(message = "One of the NDJson lines contains malformed JSON")
    }

    "return 400 with correct error response when payload NDJSON lines are not separated by a newline delimiter " in {

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val result = submitMonthlyReturnRequest(validStandardIsaClosure + validStandardIsaSubscription)
      result.status                 shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe MalformedJsonFailureErr(message = "One of the NDJson lines contains malformed JSON")
    }

    "return 400 with correct error response when payload NDJSON lines have non-whitespace trailing tokens" in {

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      val result = submitMonthlyReturnRequest(validStandardIsaClosure + ";dlafj")
      result.status                 shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe MalformedJsonFailureErr(message = "One of the NDJson lines contains malformed JSON")
    }

    "return 400 with correct error response body when NDJSON payload is empty" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)

      val result = submitMonthlyReturnRequest(requestBody = "")

      result.status                 shouldBe BAD_REQUEST
      result.json.as[ErrorResponse] shouldBe EmptyPayload
    }
  }

  "POST /monthly/:zReference error handling" should {

    "return UNAUTHORISED if auth checks fail" in {
      val result = submitMonthlyReturnRequest(validStandardIsaClosure, withAuth = false)
      result.status                 shouldBe UNAUTHORIZED
      result.json.as[ErrorResponse] shouldBe UnauthorisedErr
    }

    "return FORBIDDEN if ETMP obligationAlreadyMet check returns true" in {

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = true)

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)
      result.status                 shouldBe FORBIDDEN
      result.json.as[ErrorResponse] shouldBe ObligationClosed
      verify(
        0,
        putRequestedFor(
          urlPathMatching(
            s"/disa-returns-submission/monthly/$validZReference/$testTaxYear/9/submissions/.*"
          )
        )
      )

    }

    "return FORBIDDEN with ObligationClosed if the monthly return has already been declared" in {

      stubMonthlyReturnReportingStatus(status = OK, monthlyReturnDeclared = true)

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)
      result.status                 shouldBe FORBIDDEN
      result.json.as[ErrorResponse] shouldBe ObligationClosed
      verify(
        0,
        putRequestedFor(
          urlPathMatching(
            s"/disa-returns-submission/monthly/$validZReference/$testTaxYear/9/submissions/.*"
          )
        )
      )

    }

    "return FORBIDDEN if ETMP reportingWindowOpen check returns false" in {

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = false, obligationClosed = false)

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)
      result.status                 shouldBe FORBIDDEN
      result.json.as[ErrorResponse] shouldBe ReportingWindowClosed

    }

    "return FORBIDDEN if ETMP reportingWindowOpen check returns false & obligationAlreadyMet check returns true" in {

      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = false, obligationClosed = true)

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)

      result.status                 shouldBe FORBIDDEN
      result.json.as[ErrorResponse] shouldBe MultipleErrorResponse(code = "FORBIDDEN", errors = Seq(ReportingWindowClosed, ObligationClosed))
    }

    "return FORBIDDEN with ObligationClosed if the monthly return is declared after the eligibility check" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CONFLICT, validZReference, testTaxYear, 9)
      stubFor(
        put(urlPathMatching(s"/disa-returns-submission/monthly/$validZReference/$testTaxYear/9/submissions/.*"))
          .willReturn(
            aResponse()
              .withStatus(CONFLICT)
              .withBody("""{"code":"MONTHLY_RETURN_ALREADY_DECLARED","message":"This monthly return was already declared"}""")
          )
      )

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)

      result.status                 shouldBe FORBIDDEN
      result.json.as[ErrorResponse] shouldBe ObligationClosed
    }

    "return 500 Internal Server Error if storing the submission returns a 409 without the already declared code" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CONFLICT, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturn(CONFLICT, validZReference, testTaxYear, 9)

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)

      result.status shouldBe INTERNAL_SERVER_ERROR
      result.json   shouldBe Json.toJson(InternalServerErr())
    }

    "return FORBIDDEN with ReportingWindowClosed if the reporting window closes after the eligibility check" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubFor(
        post(urlEqualTo(s"/disa-returns-submission/monthly/$validZReference/$testTaxYear/9"))
          .willReturn(
            aResponse()
              .withStatus(UNPROCESSABLE_ENTITY)
              .withBody("""{"code":"DECLARATION_PERIOD_CLOSED","message":"Monthly declaration period is closed."}""")
          )
      )

      val result = submitMonthlyReturnRequest(validStandardIsaClosure)

      result.status                 shouldBe FORBIDDEN
      result.json.as[ErrorResponse] shouldBe ReportingWindowClosed
    }

    "return 500 Internal Server Error when the monthly return reporting status check fails" in {
      stubMonthlyReturnReportingStatus(status = INTERNAL_SERVER_ERROR)
      val result = submitMonthlyReturnRequest(validStandardIsaClosure)

      result.status shouldBe INTERNAL_SERVER_ERROR
      result.json   shouldBe Json.toJson(InternalServerErr())
    }

    "return 500 Internal Server Error when upstream 503 serviceUnavailable returned from disa-returns-submission" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(SERVICE_UNAVAILABLE, validZReference, testTaxYear, 9)
      val result = submitMonthlyReturnRequest(validStandardIsaClosure)

      result.status shouldBe INTERNAL_SERVER_ERROR
      result.json   shouldBe Json.toJson(InternalServerErr())
    }

    "return 204 when upstream 409 conflict returned from create (monthly return already exists for this period)" in {
      stubMonthlyReturnReportingStatus(status = OK, reportingWindowOpen = true, obligationClosed = false)
      stubEnsureMonthlyReturnExists(CONFLICT, validZReference, testTaxYear, 9)
      stubStoreMonthlyReturn(OK, validZReference, testTaxYear, 9)
      val result = submitMonthlyReturnRequest(validStandardIsaClosure)

      result.status shouldBe NO_CONTENT
    }
  }

  def submitMonthlyReturnRequest(
    requestBody: String,
    headers:     Seq[(String, String)] = testHeaders,
    zReference:  String = validZReference,
    withAuth:    Boolean = true
  ): WSResponse = {
    if (withAuth) stubAuth() else stubAuthFail()
    await(
      ws.url(
        s"http://localhost:$port/monthly/$zReference"
      ).withFollowRedirects(follow = false)
        .withHttpHeaders(
          headers: _*
        )
        .post(requestBody + "\n")
    )
  }
}
