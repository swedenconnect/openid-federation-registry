/*
 * Copyright 2026 Sweden Connect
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
 *  limitations under the License.
 */
package se.swedenconnect.oidf.registry.guioperations.controller;

import com.nimbusds.oauth2.sdk.ParseException;
import com.nimbusds.openid.connect.sdk.federation.entities.EntityID;
import com.nimbusds.openid.connect.sdk.federation.entities.EntityStatement;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.parameters.P;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import se.swedenconnect.oidf.registry.entity.model.EntityType;
import se.swedenconnect.oidf.registry.guioperations.JwksKeysCacheService;
import se.swedenconnect.oidf.registry.guioperations.OidfService;
import se.swedenconnect.oidf.registry.guioperations.OidfServiceIntegration;
import se.swedenconnect.oidf.registry.guioperations.dto.EntityConfigurationViewDto;
import se.swedenconnect.oidf.registry.guioperations.dto.JwksLoadedDto;
import se.swedenconnect.oidf.registry.guioperations.dto.JwksPayloadDto;
import se.swedenconnect.oidf.registry.infrastructure.auth.domain.OrganizationRecord;

import java.util.List;

/**
 * Controller that handle operations on the entitystatmend for a specific entityid
 *
 * @author Per Fredrik Plars
 */
@Slf4j
@RestController
@RequestMapping("/registry/v1/{tenant}/{orgNumber}/entityconfiguration")
@Tag(name = "EntityConfigurationController", description = "Loading entity configurations")
public class EntityConfigurationController {

  final OidfServiceIntegration oidfServiceIntegration;
  final OidfService oidfService;
  final JwksKeysCacheService jwksKeysCacheService;

  /**
   * Constructor
   *
   * @param oidfServiceIntegration OIDF integration
   * @param oidfService OIDF service
   * @param jwksKeysCacheService cache service for signing keys
   */
  public EntityConfigurationController(final OidfServiceIntegration oidfServiceIntegration,
      final OidfService oidfService,
      final JwksKeysCacheService jwksKeysCacheService) {
    this.oidfServiceIntegration = oidfServiceIntegration;
    this.oidfService = oidfService;
    this.jwksKeysCacheService = jwksKeysCacheService;
  }

  /**
   * Returns the available signing key names for the given entity type, sourced from the {@code name} claim of the
   * oidf-service {@code /jwks} JWT.
   *
   * @param tenant the tenant identifier
   * @param orgNumber the organization number
   * @param type FEDERATION_ENTITY or HOSTED_ENTITY
   * @param organizationRecord the authenticated organisation used to resolve the correct instance
   * @return ordered list of signing key names
   */
  @GetMapping(path = "/signing-keys")
  @PreAuthorize("@orgRightsService.canRead(authentication, #orgNumber, #tenant)")
  public List<String> listSigningKeys(
      @PathVariable("tenant") @P("tenant") final String tenant,
      @PathVariable("orgNumber") @P("orgNumber") final String orgNumber,
      @RequestParam("type") final EntityType type,
      @Parameter(hidden = true) final OrganizationRecord organizationRecord) {
    return this.jwksKeysCacheService.getPayload(organizationRecord)
        .map(payload -> this.namesForType(type, payload))
        .orElse(List.of());
  }

  private List<String> namesForType(final EntityType type, final JwksPayloadDto payload) {
    return switch (type) {
      case FEDERATION_ENTITY -> payload.names().federation();
      case HOSTED_ENTITY -> payload.names().hosted();
      default -> List.of();
    };
  }

  /**
   * Endpoint to load JWKS from entityconfiguration
   *
   * @param tenant the tenant identifier
   * @param orgNumber the organization number
   * @param entityId EntityId that will be used to resolve JWKS
   * @return JWKS
   */
  @PostMapping(path = "/jwks")
  @PreAuthorize("@orgRightsService.canRead(authentication, #orgNumber, #tenant)")
  public List<JwksLoadedDto> loadJwksFromEntityConfiguration(
      @PathVariable("tenant") @P("tenant") final String tenant,
      @PathVariable("orgNumber") @P("orgNumber") final String orgNumber,
      @RequestBody final String entityId) {
    log.debug("Start loading jwks from entitystatement {}", entityId);
    try {
      final List<JwksLoadedDto> jwks = this.oidfService.loadJwks(EntityID.parse(entityId));

      if (jwks.isEmpty()) {
        throw new IllegalArgumentException("There is no jwks for entity id " + entityId);
      }

      return jwks;
    }
    catch (final ParseException e) {
      throw new IllegalArgumentException("Invalid entity ID: " + entityId, e);

    }
    catch (final HttpClientErrorException | HttpServerErrorException e) {
      log.info("Error loading jwks from entitystatement {}", entityId, e);
      throw new IllegalArgumentException("Unable to get entity configuration, "
          + "target server gave httpStatus:" + e.getStatusCode(), e);

    }
    catch (final SecurityException | ResourceAccessException e) {
      log.info("Error loading jwks from entitystatement {}", entityId, e);
      throw new IllegalArgumentException("Unable to get entity configuration.", e);
    }

  }

  /**
   * Fetches an entity configuration and returns its decoded header and payload as JSON.
   * The JWT signature is intentionally omitted.
   *
   * @param tenant the tenant identifier
   * @param orgNumber the organization number
   * @param entityId EntityId whose entity configuration will be fetched
   * @return decoded header and payload, or 400 on error
   */
  @PostMapping(path = "/view")
  @PreAuthorize("@orgRightsService.canRead(authentication, #orgNumber, #tenant)")
  public ResponseEntity<EntityConfigurationViewDto> viewEntityConfiguration(
      @PathVariable("tenant") @P("tenant") final String tenant,
      @PathVariable("orgNumber") @P("orgNumber") final String orgNumber,
      @RequestBody final String entityId) {
    log.debug("Fetching entity configuration for view: {}", entityId);
    try {
      final EntityStatement statement = this.oidfService.loadEntityStatement(EntityID.parse(entityId));
      final com.nimbusds.jwt.SignedJWT signedJWT = statement.getSignedStatement();

      final EntityConfigurationViewDto dto = new EntityConfigurationViewDto();
      dto.setHeader(signedJWT.getHeader().toJSONObject());
      dto.setPayload(signedJWT.getPayload().toJSONObject());
      return ResponseEntity.ok(dto);
    }
    catch (final com.nimbusds.oauth2.sdk.ParseException e) {
      log.info("Invalid entity ID for view: {}", entityId);
      return ResponseEntity.badRequest().build();
    }
    catch (final HttpClientErrorException | HttpServerErrorException e) {
      log.info("HTTP error fetching entity configuration for view {}: {}", entityId, e.getStatusCode());
      return ResponseEntity.badRequest().build();
    }
    catch (final SecurityException | ResourceAccessException | IllegalArgumentException | IllegalStateException e) {
      log.info("Error fetching entity configuration for view {}", entityId, e);
      return ResponseEntity.badRequest().build();
    }
  }

  /**
   * Fetches the subordinate statement an issuer has published about a subject and returns its decoded header and
   * payload as JSON. The statement is fetched from the issuer's {@code federation_fetch_endpoint}.
   *
   * @param tenant the tenant identifier
   * @param orgNumber the organization number
   * @param issuer EntityId of the Trust Anchor or Intermediate that issued the statement
   * @param subject EntityId of the subordinate
   * @return decoded header and payload, or 400 on error
   */
  @GetMapping(path = "/subordinate-statement/view")
  @PreAuthorize("@orgRightsService.canRead(authentication, #orgNumber, #tenant)")
  public ResponseEntity<EntityConfigurationViewDto> viewSubordinateStatement(
      @PathVariable("tenant") @P("tenant") final String tenant,
      @PathVariable("orgNumber") @P("orgNumber") final String orgNumber,
      @RequestParam("issuer") final String issuer,
      @RequestParam("sub") final String subject) {
    log.debug("Fetching subordinate statement for view, issuer {} subject {}", issuer, subject);
    try {
      final com.nimbusds.jwt.SignedJWT signedJWT =
          this.oidfService.loadSubordinateStatement(EntityID.parse(issuer), EntityID.parse(subject));

      final EntityConfigurationViewDto dto = new EntityConfigurationViewDto();
      dto.setHeader(signedJWT.getHeader().toJSONObject());
      dto.setPayload(signedJWT.getPayload().toJSONObject());
      return ResponseEntity.ok(dto);
    }
    catch (final ParseException e) {
      log.info("Invalid entity ID for subordinate statement view: {} / {}", issuer, subject);
      return ResponseEntity.badRequest().build();
    }
    catch (final HttpClientErrorException | HttpServerErrorException e) {
      log.info("HTTP error fetching subordinate statement {} / {}: {}", issuer, subject, e.getStatusCode());
      return ResponseEntity.badRequest().build();
    }
    catch (final SecurityException | ResourceAccessException | IllegalArgumentException | IllegalStateException e) {
      log.info("Error fetching subordinate statement {} / {}", issuer, subject, e);
      return ResponseEntity.badRequest().build();
    }
  }

  /**
   * Fetches the Trust Mark an issuer has issued for a subject and returns its decoded header and payload as JSON.
   * The Trust Mark is fetched from the issuer's {@code federation_trust_mark_endpoint}.
   *
   * @param tenant the tenant identifier
   * @param orgNumber the organization number
   * @param issuer EntityId of the Trust Mark Issuer
   * @param trustMarkType the Trust Mark type
   * @param subject EntityId of the subject the Trust Mark is about
   * @return decoded header and payload, or 400 on error
   */
  @GetMapping(path = "/trust-mark/view")
  @PreAuthorize("@orgRightsService.canRead(authentication, #orgNumber, #tenant)")
  public ResponseEntity<EntityConfigurationViewDto> viewTrustMark(
      @PathVariable("tenant") @P("tenant") final String tenant,
      @PathVariable("orgNumber") @P("orgNumber") final String orgNumber,
      @RequestParam("issuer") final String issuer,
      @RequestParam("trust_mark_type") final String trustMarkType,
      @RequestParam("sub") final String subject) {
    log.debug("Fetching trust mark for view, issuer {} type {} subject {}", issuer, trustMarkType, subject);
    try {
      final com.nimbusds.jwt.SignedJWT signedJWT =
          this.oidfService.loadTrustMark(EntityID.parse(issuer), trustMarkType, EntityID.parse(subject));

      final EntityConfigurationViewDto dto = new EntityConfigurationViewDto();
      dto.setHeader(signedJWT.getHeader().toJSONObject());
      dto.setPayload(signedJWT.getPayload().toJSONObject());
      return ResponseEntity.ok(dto);
    }
    catch (final ParseException e) {
      log.info("Invalid entity ID for trust mark view: {} / {}", issuer, subject);
      return ResponseEntity.badRequest().build();
    }
    catch (final HttpClientErrorException | HttpServerErrorException e) {
      log.info("HTTP error fetching trust mark {} / {} / {}: {}", issuer, trustMarkType, subject, e.getStatusCode());
      return ResponseEntity.badRequest().build();
    }
    catch (final SecurityException | ResourceAccessException | IllegalArgumentException | IllegalStateException e) {
      log.info("Error fetching trust mark {} / {} / {}", issuer, trustMarkType, subject, e);
      return ResponseEntity.badRequest().build();
    }
  }

}
