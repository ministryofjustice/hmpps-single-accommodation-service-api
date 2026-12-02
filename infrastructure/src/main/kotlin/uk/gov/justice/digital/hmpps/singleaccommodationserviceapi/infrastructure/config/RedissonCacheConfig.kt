package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.config

import org.redisson.Redisson
import org.redisson.api.RedissonClient
import org.redisson.config.Config
import org.redisson.spring.cache.CacheConfig
import org.redisson.spring.cache.RedissonSpringCacheManager
import org.springframework.beans.factory.annotation.Value
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.EnableCaching
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Profile
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.FULL_CASE_LIST
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS1_REFERRAL
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS2_REFERRAL
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS3_REFERRAL
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CASE
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_1_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_1_RESIDENCE
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_1_URL_TEMPLATES
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_2_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_2_URL_TEMPLATES
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_APPLICATION
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_CURRENT_PREMISES
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CAS_3_URL_TEMPLATES
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CORE_PERSON_RECORD_BY_CRN
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CORE_PERSON_RECORD_BY_PRISON_NUMBER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_CRS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_NOMIS_USER_DETAIL
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_PRISONER
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_SEXUAL_OFFENCE_REGISTRATIONS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_STAFF_DETAIL
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_STAFF_FOR_TEAMS
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys.GET_TIER_V3
import java.time.Duration

@Configuration
@Profile("dev", "preprod", "prod")
open class RedissonMasterSlaveServersConfig {

  @Bean(name = ["redissonClient"], destroyMethod = "shutdown")
  open fun redissonClient(
    @Value($$"${redis.host}") redisHost: String,
    @Value($$"${redis.replica.host}") redisReplicaHost: String,
    @Value($$"${redis.port}") redisPort: Int,
    @Value($$"${redis.auth.token}") authToken: String,
    @Value($$"${redisson.timeout}") redissonTimeout: Int,
    @Value($$"${redisson.retry.attempts}") redissonRetryAttempts: Int,
    @Value($$"${redisson.retry.interval}") redissonRetryInterval: Int,
    @Value($$"${redisson.connection.pool-size}") redissonConnectionPoolSize: Int,
    @Value($$"${redisson.connection.minimum-idle-size}") redissonConnectionMinimumIdleSize: Int,
  ): RedissonClient {
    val masterAddress = "rediss://$redisHost:$redisPort"
    val replicaAddress = "rediss://$redisReplicaHost:$redisPort"
    val config = Config()
    config.useMasterSlaveServers()
      .setMasterAddress(masterAddress)
      .addSlaveAddress(replicaAddress)
      .setPassword(authToken)
      .setTimeout(redissonTimeout)
      .setRetryAttempts(redissonRetryAttempts)
      .setRetryInterval(redissonRetryInterval)
      .setMasterConnectionPoolSize(redissonConnectionPoolSize)
      .setMasterConnectionMinimumIdleSize(redissonConnectionMinimumIdleSize)
      .setSlaveConnectionPoolSize(redissonConnectionPoolSize)
      .setSlaveConnectionMinimumIdleSize(redissonConnectionMinimumIdleSize)
    return Redisson.create(config)
  }
}

@Configuration
@Profile("local")
open class RedissonLocalConfig {

  @Bean(name = ["redissonClient"], destroyMethod = "shutdown")
  open fun redissonLocalClient(
    @Value($$"${redis.host}") redisHost: String,
    @Value($$"${redis.port}") redisPort: Int,
    @Value($$"${redisson.timeout}") redissonTimeout: Int,
    @Value($$"${redisson.retry.interval}") redissonRetryInterval: Int,
    @Value($$"${redisson.retry.attempts}") redissonRetryAttempts: Int,
    @Value($$"${redisson.connection.pool-size}") redissonConnectionPoolSize: Int,
    @Value($$"${redisson.connection.minimum-idle-size}") redissonConnectionMinimumIdleSize: Int,
  ): RedissonClient {
    val config = Config()
    config
      .useSingleServer()
      .setAddress("redis://$redisHost:$redisPort")
      .setPassword(null)
      .setConnectionPoolSize(redissonConnectionPoolSize)
      .setConnectionMinimumIdleSize(redissonConnectionMinimumIdleSize)
      .setTimeout(redissonTimeout)
      .setRetryAttempts(redissonRetryAttempts)
      .setRetryInterval(redissonRetryInterval)

    return Redisson.create(config)
  }
}

@Configuration
@EnableCaching
@Profile(value = ["preprod", "prod"])
class RedissonCacheConfig {

  @Bean
  fun cacheManager(redissonClient: RedissonClient) = commonCacheManager(
    redissonClient = redissonClient,
    casTtl = PROD_CAS_TTL,
    casMaxIdle = PROD_CAS_MAX_IDLE,
  )
}

@Configuration
@EnableCaching
@Profile(value = ["local", "dev"])
class RedissonCacheConfigDev {

  @Bean
  fun cacheManager(redissonClient: RedissonClient) = commonCacheManager(
    redissonClient = redissonClient,
    casTtl = DEV_CAS_TTL,
    casMaxIdle = DEV_CAS_MAX_IDLE,
  )
}

private val PROD_CAS_TTL: Duration = Duration.ofSeconds(60)
private val PROD_CAS_MAX_IDLE: Duration = Duration.ofSeconds(30)
private val DEV_CAS_TTL: Duration = Duration.ofSeconds(5)
private val DEV_CAS_MAX_IDLE: Duration = Duration.ofSeconds(5)

private fun commonCacheManager(
  redissonClient: RedissonClient,
  casTtl: Duration,
  casMaxIdle: Duration,
): CacheManager {
  val configs = mapOf(
    GET_STAFF_DETAIL to CacheConfig(600_000, 300_000),
    GET_STAFF_FOR_TEAMS to CacheConfig(600_000, 300_000),
    GET_SEXUAL_OFFENCE_REGISTRATIONS to CacheConfig(600_000, 300_000),
    GET_CASE to CacheConfig(60_000, 30_000),
    GET_CORE_PERSON_RECORD_BY_CRN to CacheConfig(500, 250),
    GET_CORE_PERSON_RECORD_BY_PRISON_NUMBER to CacheConfig(60_000, 30_000),
    GET_TIER_V3 to CacheConfig(60_000, 30_000),
    GET_CAS1_REFERRAL to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS2_REFERRAL to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS3_REFERRAL to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS_1_CURRENT_APPLICATION to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS_1_RESIDENCE to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS_2_CURRENT_APPLICATION to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS_3_CURRENT_PREMISES to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS_3_CURRENT_APPLICATION to CacheConfig(casTtl.toMillis(), casMaxIdle.toMillis()),
    GET_CAS_1_URL_TEMPLATES to CacheConfig(86_400_000, 43_200_000),
    GET_CAS_2_URL_TEMPLATES to CacheConfig(86_400_000, 43_200_000),
    GET_CAS_3_URL_TEMPLATES to CacheConfig(86_400_000, 43_200_000),
    FULL_CASE_LIST to CacheConfig(600_000, 600_000),
    GET_CRS to CacheConfig(60_000, 30_000),
    GET_PRISONER to CacheConfig(60_000, 30_000),
    GET_NOMIS_USER_DETAIL to CacheConfig(600_000, 600_000),
  )
  return RedissonSpringCacheManager(redissonClient, configs)
}
