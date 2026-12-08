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

package uk.gov.hmrc.disareturns.connector

import play.api.http.Status.*
import play.api.libs.json.Json
import play.api.test.Helpers.await
import uk.gov.hmrc.disareturns.utils.Constants
import uk.gov.hmrc.disareturns.connectors.PpnsConnector
import uk.gov.hmrc.disareturns.utils.BaseIntegrationSpec
import uk.gov.hmrc.disareturns.utils.WiremockHelper.*

class PpnsConnectorISpec extends BaseIntegrationSpec {

  lazy val connector: PpnsConnector = inject[PpnsConnector]

  override val testClientId = "test-client-id-12345"
  val url                   = "/box?clientId=test-client-id-12345&boxName=obligations%2Fdeclaration%2Fisa%2Freturn%23%231.0%23%23callbackUrl"

  private val boxId            = "boxId1"
  private val notificationsUrl = s"/box/$boxId/notifications"
  private val payload          = Json.obj("returnResultsLocation" -> "some-location")

  "PpnsConnector.getBox" should {

    "return Right(Some(boxId)) when PPNS returns a 200 with valid Box JSON" in {
      val boxJson =
        s"""
           |{
           |  "boxId": "$boxId",
           |  "boxName": "${Constants.BoxName}",
           |  "boxCreator": {
           |    "clientId": "$testClientId"
           |  },
           |  "applicationId": "applicationId"
           |}
           |""".stripMargin

      stubGet(url = url, status = OK, body = boxJson)

      val result = await(connector.getBox(testClientId))

      result shouldBe Right(Some(boxId))
    }

    "return Right(None) when PPNS returns a 404" in {
      stubGet(url = url, status = NOT_FOUND, body = "")

      val result = await(connector.getBox(testClientId))

      result shouldBe Right(None)
    }

    "return Left(UpstreamErrorResponse) when PPNS returns a 401" in {
      stubGet(url = url, status = UNAUTHORIZED, body = "Unauthorized")

      val result = await(connector.getBox(testClientId))

      result match {
        case Left(error) =>
          error.statusCode shouldBe UNAUTHORIZED
          error.message      should include("Unexpected status from PPNS: 401")
        case _ => fail("Expected Left(UpstreamErrorResponse)")
      }
      verifyGet(url, count = 1)
    }

    "retry a persistent server error four times" in {
      stubGet(url, INTERNAL_SERVER_ERROR, "failed")
      await(connector.getBox(testClientId)).left.value.statusCode shouldBe INTERNAL_SERVER_ERROR
      verifyGet(url, count = 4)
    }
  }

  "PpnsConnector.sendNotification" should {
    "retry server errors using the same notification payload" in {
      stubPost(notificationsUrl, INTERNAL_SERVER_ERROR, "failed")

      await(connector.sendNotification(boxId, payload))

      verifyPost(notificationsUrl, optBody = Some(payload.toString), count = 4)
    }

    "make one request when PPNS rejects the notification with a client error" in {
      stubPost(notificationsUrl, FORBIDDEN, "forbidden")

      await(connector.sendNotification(boxId, payload))

      verifyPost(notificationsUrl, count = 1)
    }
  }

}
