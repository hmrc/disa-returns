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

package models.helpers

import uk.gov.hmrc.disareturns.models.common.*
import uk.gov.hmrc.disareturns.utils.{RegexZReferenceValidator, ValidationHelper}
import utils.BaseUnitSpec

class ValidationHelperSpec extends BaseUnitSpec {
  private val validationHelper = new ValidationHelper(new RegexZReferenceValidator)

  "ValidationHelper.validateZReference" should {
    "normalise a valid lowercase Z-reference" in {
      validationHelper.validateZReference(validZReference.toLowerCase) shouldBe Right(validZReference)
    }

    "reject invalid and null Z-references" in {
      Seq("Invalid", "|1234", " Z1234 ", null).foreach { zReference =>
        validationHelper.validateZReference(zReference) shouldBe Left(InvalidZReference)
      }
    }

    "accept Z followed by four or six digits" in {
      Seq("Z1234", "Z123456").foreach { zReference =>
        validationHelper.validateZReference(zReference) shouldBe Right(zReference)
      }
    }

    "reject references with other lengths" in {
      Seq("Z123", "Z12345", "Z1234567", "Z12345678").foreach { zReference =>
        validationHelper.validateZReference(zReference) shouldBe Left(InvalidZReference)
      }
    }
  }

  "ValidationHelper.validatePaginationParams" should {
    "use the default limit when one is not supplied" in {
      validationHelper.validatePaginationParams(validZReference, None, 200, 1000) shouldBe Right((validZReference, 200))
    }

    "accept a positive limit up to the maximum" in {
      validationHelper.validatePaginationParams(validZReference, Some("1000"), 200, 1000) shouldBe Right((validZReference, 1000))
    }

    "reject non-numeric, zero, negative, and over-maximum limits" in {
      Seq("nope", "0", "-1", "1001").foreach { limit =>
        validationHelper.validatePaginationParams(validZReference, Some(limit), 200, 1000) shouldBe Left(InvalidLimitErr)
      }
    }

    "aggregate invalid Z-reference and limit errors" in {
      validationHelper.validatePaginationParams("1234", Some("-1"), 200, 1000) shouldBe
        Left(MultipleErrorResponse(code = "BAD_REQUEST", errors = Seq(InvalidZReference, InvalidLimitErr)))
    }
  }
}
