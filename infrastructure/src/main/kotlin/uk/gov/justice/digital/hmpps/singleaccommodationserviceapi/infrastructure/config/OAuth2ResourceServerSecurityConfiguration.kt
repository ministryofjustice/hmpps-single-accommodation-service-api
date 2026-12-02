package uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.core.convert.converter.Converter
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.authentication.AbstractAuthenticationToken
import org.springframework.security.authentication.InsufficientAuthenticationException
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.annotation.web.invoke
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.core.GrantedAuthority
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter
import org.springframework.security.web.AuthenticationEntryPoint
import org.springframework.security.web.SecurityFilterChain
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.AuthAwareAuthenticationToken
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.ClientCredentialsPrincipal
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.UserPrincipal
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.UserService
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.security.Username
import uk.gov.justice.digital.hmpps.singleaccommodationserviceapi.infrastructure.sentry.SentryService
import uk.gov.justice.hmpps.kotlin.auth.AuthSource

@Configuration
@EnableMethodSecurity
@EnableWebSecurity
class OAuth2ResourceServerSecurityConfiguration(
  private val userService: UserService,
  private val sentryService: SentryService,
) {
  @Bean
  @Throws(Exception::class)
  fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
    http {
      csrf { disable() }
      anonymous { disable() }
      oauth2ResourceServer {
        jwt { jwtAuthenticationConverter = AuthAwareTokenConverter(userService, sentryService) }

        authenticationEntryPoint = AuthenticationEntryPoint { _, response, _ ->
          response.apply {
            status = HttpStatus.UNAUTHORIZED.value()
            contentType = "application/problem+json"
            characterEncoding = "UTF-8"

            writer.write(
              """ {
                "title": "Unauthenticated",
                "status": 401,
                "detail": "A valid HMPPS Auth JWT must be supplied via bearer authentication to access this endpoint"
              }
              """.trimIndent(),
            )
          }
        }
      }

      sessionManagement { sessionCreationPolicy = SessionCreationPolicy.STATELESS }
    }

    return http.build()
  }
}

class AuthAwareTokenConverter(
  private val userService: UserService,
  private val sentryService: SentryService,
) : Converter<Jwt, AbstractAuthenticationToken> {
  private val jwtGrantedAuthoritiesConverter: Converter<Jwt, Collection<GrantedAuthority>> =
    JwtGrantedAuthoritiesConverter()

  override fun convert(jwt: Jwt): AbstractAuthenticationToken = if (jwt.claims.containsKey(CLAIM_USERNAME)) {
    convertForAuthorizationCodeFlow(jwt)
  } else if (jwt.claims.containsKey(CLAIM_CLIENT_ID)) {
    convertForClientCredentialsFlow(jwt)
  } else {
    throw AccessDeniedException("Invalid Token")
  }

  // Converts any user-resolution failure into an authentication failure
  @Suppress("TooGenericExceptionCaught", "TooGenericExceptionThrown")
  private fun convertForAuthorizationCodeFlow(jwt: Jwt): AuthAwareAuthenticationToken {
    val authSource = AuthSource.findBySource(jwt.claims[CLAIM_AUTH_SOURCE] as String)
    val username = findUsername(jwt.claims)
    val principal = try {
      when (authSource) {
        AuthSource.DELIUS -> {
          val user = userService.getAndUpsertDeliusUser(username)
          UserPrincipal(
            sasUserId = user.id,
            username = username,
            authSource = authSource,
          )
        }
        AuthSource.NOMIS -> {
          val user = userService.getAndUpdateNomisUserOrCreate(username)
          UserPrincipal(
            sasUserId = user.id,
            username = username,
            authSource = authSource,
          )
        }
        else ->
          throw RuntimeException(
            "JWT auth_source claim is not appropriate for authorization code flow: $authSource",
          )
      }
    } catch (ex: Exception) {
      sentryService.captureException(ex)
      throw InsufficientAuthenticationException(
        "Failed to resolve '$authSource' user '$username' during authorization flow",
        ex,
      )
    }
    val authorities = extractAuthorities(jwt)
    return AuthAwareAuthenticationToken(
      jwt,
      principal,
      authorities,
    )
  }

  fun convertForClientCredentialsFlow(jwt: Jwt): AbstractAuthenticationToken {
    val claims = jwt.claims
    return AuthAwareAuthenticationToken(
      jwt,
      principal = ClientCredentialsPrincipal(
        clientId = claims[CLAIM_CLIENT_ID] as String,
        authSource = AuthSource.NONE,
      ),
      authorities = extractAuthorities(jwt),
    )
  }

  @Suppress("TooGenericExceptionThrown")
  private fun findUsername(claims: Map<String, Any?>): Username {
    val username = (claims[CLAIM_USERNAME] ?: claims[CLAIM_USER_ID]) as? String
      ?: throw RuntimeException("Unable to find a claim to identify Subject by")

    return Username(username)
  }

  private fun extractAuthorities(jwt: Jwt): Collection<GrantedAuthority> {
    val authorities = mutableListOf<GrantedAuthority>().apply { addAll(jwtGrantedAuthoritiesConverter.convert(jwt)) }
    if (jwt.claims.containsKey(CLAIM_AUTHORITY)) {
      @Suppress("UNCHECKED_CAST")
      val claimAuthorities = when (val claims = jwt.claims[CLAIM_AUTHORITY]) {
        is String -> claims.split(',')
        is Collection<*> -> (claims as Collection<String>).toList()
        else -> emptyList()
      }
      authorities.addAll(claimAuthorities.map(::SimpleGrantedAuthority))
    }
    return authorities.toSet()
  }

  companion object {
    const val CLAIM_GRANT_TYPE = "grant_type"
    const val CLAIM_USERNAME = "user_name"
    const val CLAIM_AUTH_SOURCE = "auth_source"
    const val CLAIM_USER_ID = "user_id"
    const val CLAIM_CLIENT_ID = "client_id"
    const val CLAIM_AUTHORITY = "authorities"
  }
}

enum class GrantType(val type: String) {
  AUTHORIZATION_CODE("authorization_code"),
  CLIENT_CREDENTIALS("client_credentials"),
  ;

  companion object {
    fun findByType(type: String) = entries.firstOrNull { it.type == type }
  }
}
