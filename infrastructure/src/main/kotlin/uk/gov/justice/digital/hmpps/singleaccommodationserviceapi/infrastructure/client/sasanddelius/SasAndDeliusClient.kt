package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.sasanddelius

import org.slf4j.LoggerFactory
import org.springframework.cache.CacheManager
import org.springframework.cache.annotation.Cacheable
import org.springframework.stereotype.Service
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.service.annotation.GetExchange
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.client.ApiCallKeys
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.config.WebClientRetry

interface SasAndDeliusClient {
  @WebClientRetry
  @GetExchange(value = "/case-list/{username}")
  fun getCaseList(
    @PathVariable username: String,
    @RequestParam(required = false) teamCode: String?,
    @RequestParam page: Long,
    @RequestParam size: Long,
  ): CaseList

  @WebClientRetry
  @GetExchange(value = "/team/{teamCode}/case-list")
  fun getCasesByTeamCode(
    @PathVariable teamCode: String,
    @RequestParam page: Long,
    @RequestParam size: Long,
  ): TeamCaseList

  @WebClientRetry
  @GetExchange(value = "/team/staff")
  fun getStaffForTeams(
    @RequestParam teamCodes: List<String>,
    @RequestParam page: Long,
    @RequestParam size: Long,
  ): TeamStaffList

  @WebClientRetry
  @GetExchange(value = "/case/{crn}")
  fun getCase(@PathVariable crn: String): Case

  @WebClientRetry
  @GetExchange(value = "/case/{crn}/sexual-offence-registrations")
  fun getSexualOffenceRegistrations(@PathVariable crn: String): SexualOffenceRegistrations
}

@Service
class SasAndDeliusCachingService(
  val sasAndDeliusClient: SasAndDeliusClient,
  private val cacheManager: CacheManager,
) {
  private val log = LoggerFactory.getLogger(javaClass)

  fun getCaseList(
    username: String,
    teamCode: String?,
    page: Long,
    size: Long,
  ): CaseList {
    log.debug("Calling getCaseList for username: {}, teamCode: {}, size: {}, page: {}", username, teamCode, size, page)
    return sasAndDeliusClient.getCaseList(username = username, teamCode = teamCode, page = page, size = size)
  }

  @Cacheable(ApiCallKeys.GET_STAFF_FOR_TEAMS, sync = true)
  fun getStaffForTeams(teamCodes: List<String>, page: Long, size: Long) = sasAndDeliusClient.getStaffForTeams(
    teamCodes = teamCodes,
    page = page,
    size = size,
  )

  @Cacheable(ApiCallKeys.GET_SEXUAL_OFFENCE_REGISTRATIONS, key = "#crn", sync = true)
  fun getSexualOffenceRegistrations(crn: String) = sasAndDeliusClient.getSexualOffenceRegistrations(crn)

  @Cacheable(ApiCallKeys.GET_CASE, key = "#crn", sync = true)
  fun getCase(crn: String) = sasAndDeliusClient.getCase(crn)

  fun cacheClearOnFullCaseList() {
    cacheManager.getCache(ApiCallKeys.FULL_CASE_LIST)?.clear()
  }
}
