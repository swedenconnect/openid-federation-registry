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

package se.swedenconnect.oidf.registry.guioperations;

import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.openid.connect.sdk.federation.entities.EntityID;
import com.nimbusds.openid.connect.sdk.federation.entities.EntityStatement;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
import se.swedenconnect.oidf.registry.entity.dto.HostedEntityDto;
import se.swedenconnect.oidf.registry.entity.service.EntityConfigService;
import se.swedenconnect.oidf.registry.guioperations.dto.JwksLoadedDto;
import se.swedenconnect.oidf.registry.infrastructure.validation.CleanInput;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Service that makes OIDF service operation calls.
 *
 * @author Per Fredrik Plars
 */
@Service
public class OidfService {
  final OidfServiceIntegration oidfServiceIntegration;
  final EntityConfigService entityConfigService;

  /**
   * Constructor.
   *
   * @param oidfServiceIntegration OIDF service integration
   * @param entityConfigService entity config service
   */
  public OidfService(final OidfServiceIntegration oidfServiceIntegration,
      final EntityConfigService entityConfigService) {
    this.oidfServiceIntegration = oidfServiceIntegration;
    this.entityConfigService = entityConfigService;
  }

  /**
   * Resolve entitystatement from database, if there is a ec_location on that entity it will be used. If there is not
   * loading entitystatment from standard location will be done.
   *
   * If multable entries is found they will be returned.
   *
   * @param entityID the entity ID to resolve
   * @return List of jwks
   */
  public List<JwksLoadedDto> loadJwks(final EntityID entityID) {
    final List<JwksLoadedDto> hostedJwks = this.loadJwksFromHostedEntity(entityID);
    if (hostedJwks.isEmpty()) {
      return List.of(this.loadJwksFromStandardLocation(entityID));
    }
    return hostedJwks;
  }

  /**
   * Loads the entitystatement for an entity. If the entity exists in the database as a hosted entity with an
   * ec_location, the entitystatement is loaded from that location. Otherwise it is loaded from the standard location.
   * It will verify that JWKS is included and that it is properly signed.
   *
   * @param entityID EntityId of the entitystatement to load
   * @return EntityStatement with all the data needed.
   */
  public EntityStatement loadEntityStatement(final EntityID entityID) {
    return this.hostedEntityStatementUri(entityID)
        .map(this.oidfServiceIntegration::callEntityStatementAndVerifyJwks)
        .orElseGet(() -> this.oidfServiceIntegration.entityConfigurationOnStandardLocation(entityID));
  }

  /**
   * Loads the subordinate statement that an issuer has published about a subject.
   *
   * @param issuer the Trust Anchor or Intermediate that issued the statement
   * @param subject the entity the statement is about
   * @return the signed subordinate statement
   */
  public SignedJWT loadSubordinateStatement(final EntityID issuer, final EntityID subject) {
    return this.oidfServiceIntegration.fetchSubordinateStatement(this.loadEntityStatement(issuer), subject);
  }

  /**
   * Loads the Trust Mark that an issuer has issued for a subject.
   *
   * @param issuer the Trust Mark Issuer
   * @param trustMarkType the Trust Mark type
   * @param subject the entity the Trust Mark is about
   * @return the signed Trust Mark
   */
  public SignedJWT loadTrustMark(final EntityID issuer, final String trustMarkType, final EntityID subject) {
    return this.oidfServiceIntegration.fetchTrustMark(this.loadEntityStatement(issuer), trustMarkType, subject);
  }

  private Optional<URI> hostedEntityStatementUri(final EntityID entityID) {
    return this.entityConfigService.listHostedEntity(entityID.toString()).stream()
        .map(HostedEntityDto::getEffectiveEcLocation)
        .filter(Objects::nonNull)
        .findFirst()
        .map(OidfService::entityStatementUri);
  }

  /**
   * The ec_location of a hosted entity is the base location. The entitystatement is served below it.
   */
  private static URI entityStatementUri(final String ecLocation) {
    // Plain concatenation, since building the URI from components would encode the '%' of an already encoded
    // ec_location a second time.
    return URI.create(ecLocation.replaceAll("/+$", "") + "/.well-known/openid-federation");
  }

  private List<JwksLoadedDto> loadJwksFromHostedEntity(final EntityID entityID) {
    final List<HostedEntityDto> hostedEntityDtos = this.entityConfigService.listHostedEntity(entityID.toString());
    return hostedEntityDtos.stream()
        .filter(hostedEntityDto -> hostedEntityDto.getEffectiveEcLocation() != null)
        .map(dto -> {

          final String effectiveEcLocation = dto.getEffectiveEcLocation();
          final EntityStatement entityStatement =
              this.oidfServiceIntegration.callEntityStatementAndVerifyJwks(entityStatementUri(effectiveEcLocation));
          final JwksLoadedDto jwksLoadedDto = new JwksLoadedDto();
          jwksLoadedDto.setEntityId(entityID.toString());
          jwksLoadedDto.setJwks(this.removeExpIatNbfInJwks(entityStatement));
          jwksLoadedDto.setEcLocation(effectiveEcLocation);
          return jwksLoadedDto;
        }).toList();
  }

  /**
   * Loading entitystatement from standard location https://{entityid}/.well-known/openid-federation then extract the
   * jwks
   *
   * @param entityID EntityId used to load entitystatement
   * @return a representation of the loaded
   */
  public JwksLoadedDto loadJwksFromStandardLocation(final EntityID entityID) {
    final UriComponentsBuilder uriBuilder = UriComponentsBuilder.fromUri(entityID.toURI())
        .path("/.well-known/openid-federation");
    final URI uri = uriBuilder.build().toUri();
    final EntityStatement entityStatement = this.oidfServiceIntegration.callEntityStatementAndVerifyJwks(uri);
    final Map<String, Object> jwks = this.removeExpIatNbfInJwks(entityStatement);
    final JwksLoadedDto jwksLoadedDto = new JwksLoadedDto();
    jwksLoadedDto.setEntityId(entityID.toString());
    jwksLoadedDto.setJwks(jwks);
    jwksLoadedDto.setEcLocation(uri.toString());
    return jwksLoadedDto;
  }

  private Map<String, Object> removeExpIatNbfInJwks(final EntityStatement entityStatement) {
    final Map<String, Object> jwks = entityStatement.getClaimsSet().getJWKSet().toJSONObject();
    return CleanInput.removeExpIatNbfFromJwks(jwks);
  }


}
