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

package uk.gov.hmrc.disareturns.config

import play.api.Configuration
import uk.gov.hmrc.play.bootstrap.config.ServicesConfig

import javax.inject.{Inject, Singleton}

@Singleton
class AppConfig @Inject() (configuration: Configuration, config: ServicesConfig) {

  lazy val ppnsBaseUrl:          String = config.baseUrl(serviceName = "ppns")
  lazy val disaReportingBaseUrl: String = config.baseUrl(serviceName = "disa-reporting")
  lazy val submissionBaseUrl:    String = config.baseUrl(serviceName = "disa-returns-submission")
  lazy val internalAuthUrl:      String = config.baseUrl(serviceName = "internal-auth")
  lazy val selfHost:             String = config.baseUrl(serviceName = "self")
  lazy val disaAccountBaseUrl:   String = config.baseUrl(serviceName = "disa-account")

  lazy val appName: String = configuration.get[String]("appName")

  lazy val internalAuthToken: String = configuration.get[String]("internal-auth.token")

  lazy val timeToLive: Int = config.getInt("mongodb.timeToLive")

  lazy val returnResultsDefaultLimit: Int = config.getInt("returnResults.defaultLimit")
  lazy val returnResultsMaxLimit:     Int = config.getInt("returnResults.maxLimit")

  lazy val monthlyReturnMaxErrors: Int = config.getInt("monthly-return.maxErrors")

  lazy val agentAuthenticationEnabled: Boolean = config.getBoolean("features.agent-authentication-enabled")
}
