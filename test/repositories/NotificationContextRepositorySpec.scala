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

package repositories

import com.mongodb.MongoWriteException
import org.mongodb.scala.{ObservableFuture, SingleObservableFuture}
import org.mongodb.scala.bson.collection.immutable.Document
import org.mongodb.scala.model.{IndexOptions, Indexes}
import play.api.test.Helpers.await
import uk.gov.hmrc.disareturns.models.ppns.{NotificationContext, NotificationType}
import uk.gov.hmrc.disareturns.repositories.NotificationContextRepository
import uk.gov.hmrc.mongo.MongoComponent
import uk.gov.hmrc.mongo.MongoUtils.DuplicateKey
import utils.BaseUnitSpec

import scala.concurrent.Future

class NotificationContextRepositorySpec extends BaseUnitSpec {

  private val mongoComponentForTest = MongoComponent("mongodb://127.0.0.1:27017/notification-meta-data-test")
  private val repository            = new NotificationContextRepository(mongoComponentForTest, mockAppConfig)
  private val rawContexts           = mongoComponentForTest.database.getCollection[Document](repository.collectionName)

  private val clientId            = "client-123"
  private val boxId               = "box-456"
  private val notificationType    = NotificationType.MonthlyReturn
  private val notificationContext = NotificationContext(clientId, Some(boxId), validZReference, notificationType)
  private val legacyContext       = Document("clientId" -> clientId, "boxId" -> boxId, "zReference" -> validZReference)
  private val legacyIndexName     = "notificationContextIdx"

  override def beforeEach(): Unit = {
    super.beforeEach()
    await(repository.initialised)
    await(repository.collection.drop().toFuture())
    await(repository.ensureIndexes())
  }

  "findNotificationContext" should {
    "successfully return Some(NotificationContext)" in {
      await(repository.collection.insertOne(notificationContext).toFuture())
      await(repository.findNotificationContext(validZReference, notificationType)) shouldBe Some(notificationContext)
    }

    "return None when no matching notificationContext exists" in {
      await(repository.findNotificationContext(validZReference, notificationType)) shouldBe None
    }
  }

  "insertNotificationContext" should {
    "insert a context without overwriting another notification type for the same Z-reference" in {
      val otherContext = legacyContext ++ Document("notificationType" -> "OtherType")
      await(rawContexts.insertOne(otherContext).toFuture())
      await(repository.findNotificationContext(validZReference, notificationType)) shouldBe None
      await(repository.insertNotificationContext(notificationContext))
      await(repository.findNotificationContext(validZReference, notificationType)) shouldBe Some(notificationContext)
      await(rawContexts.countDocuments(otherContext).toFuture())                   shouldBe 1L
    }

    "read a legacy context as MonthlyReturn and update it in place" in {
      await(rawContexts.createIndex(Indexes.ascending("zReference"), IndexOptions().unique(true).name(legacyIndexName)).toFuture())
      await(repository.ensureIndexes())
      val legacyId = await(rawContexts.insertOne(legacyContext).toFuture()).getInsertedId

      await(repository.findNotificationContext(validZReference, notificationType)) shouldBe Some(notificationContext)
      val updated = notificationContext.copy(boxId = None)
      await(repository.insertNotificationContext(updated))

      await(repository.findNotificationContext(validZReference, notificationType)) shouldBe Some(updated)
      val stored     = await(rawContexts.find().toFuture())
      val indexNames = await(rawContexts.listIndexes().toFuture()).map(_("name").asString().getValue)
      stored                                                should have size 1
      stored.head("_id")                                  shouldBe legacyId
      stored.head("notificationType").asString().getValue shouldBe notificationType.toString
      indexNames                                            should contain(legacyIndexName)
    }

    "store a single complete context when several saves race for the same key" in {
      val contexts = (1 to 20).map(i => notificationContext.copy(clientId = s"client-$i", boxId = Some(s"box-$i")))
      val snapshots = await(Future.traverse(contexts) { context =>
        val save = repository.insertNotificationContext(context)
        val read = repository.findNotificationContext(validZReference, notificationType)
        save.zip(read).map(_._2)
      })

      snapshots.flatten.foreach(snapshot => contexts should contain(snapshot))
      val stored = await(repository.collection.find().toFuture())
      stored                                                                         should have size 1
      contexts                                                                       should contain(stored.head)
      await(repository.findNotificationContext(validZReference, notificationType)) shouldBe Some(stored.head)

      val conflict = intercept[MongoWriteException](await(repository.collection.insertOne(stored.head).toFuture()))
      conflict.getCode shouldBe DuplicateKey.Code
    }
  }
}
