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

package uk.gov.hmrc.disareturns.repositories

import org.mongodb.scala.bson.conversions.Bson
import org.mongodb.scala.model.*
import uk.gov.hmrc.disareturns.config.AppConfig
import uk.gov.hmrc.disareturns.models.ppns.{NotificationContext, NotificationType}
import uk.gov.hmrc.disareturns.models.ppns.NotificationType.NotificationType
import uk.gov.hmrc.mongo.MongoComponent
import uk.gov.hmrc.mongo.MongoUtils.DuplicateKey
import uk.gov.hmrc.mongo.play.json.PlayMongoRepository

import java.util.concurrent.TimeUnit
import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class NotificationContextRepository @Inject() (mc: MongoComponent, appConfig: AppConfig)(implicit ec: ExecutionContext)
    extends PlayMongoRepository[NotificationContext](
      mongoComponent = mc,
      collectionName = "notificationContext",
      domainFormat = NotificationContext.mongoFormat,
      indexes = Seq(
        IndexModel(
          keys = Indexes.ascending("zReference", "notificationType"),
          indexOptions = IndexOptions().unique(true).name("notificationContextTypeIdx")
        ),
        IndexModel(
          keys = Indexes.ascending("updatedAt"),
          indexOptions = IndexOptions()
            .name("updatedAtTtlIdx")
            .expireAfter(appConfig.timeToLive.toLong, TimeUnit.DAYS)
        )
      ),
      // Keep the old Z-reference-only index while older instances can still write untyped contexts.
      replaceIndexes = false
    ) {

  def findNotificationContext(zReference: String, notificationType: NotificationType): Future[Option[NotificationContext]] =
    initialised.flatMap(_ => collection.find(contextFilter(zReference, notificationType)).headOption())

  def insertNotificationContext(context: NotificationContext): Future[Unit] = {
    val filter = contextFilter(context.zReference, context.notificationType)

    def upsert() = collection.replaceOne(filter, context, ReplaceOptions().upsert(true)).toFuture()

    initialised.flatMap { _ =>
      // A competing upsert can insert the same key first; the next attempt updates that row.
      upsert().recoverWith { case DuplicateKey(_) => upsert() }.map(_ => ())
    }
  }

  private def contextFilter(zReference: String, notificationType: NotificationType): Bson = {
    val hasType = Filters.eq("notificationType", notificationType.toString)
    val matchesType =
      if (notificationType == NotificationType.MonthlyReturn) Filters.or(hasType, Filters.exists("notificationType", false))
      else hasType

    Filters.and(Filters.eq("zReference", zReference), matchesType)
  }
}
