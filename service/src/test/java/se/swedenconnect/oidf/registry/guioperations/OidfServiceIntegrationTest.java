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

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.nimbusds.openid.connect.sdk.federation.entities.EntityID;
import com.nimbusds.openid.connect.sdk.federation.entities.EntityStatement;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;
import se.swedenconnect.oidf.registry.infrastructure.audit.RegistryAuditService;

import java.net.URI;
import java.util.Date;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.configureFor;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests the fetching of a Trust Mark from the Trust Mark Issuer.
 *
 * @author Per Fredrik Plars
 */
@ExtendWith(MockitoExtension.class)
class OidfServiceIntegrationTest {

  private static final String ISSUER = "https://www.pm.se/oidf/tmi";
  private static final String SUBJECT = "https://www.polisen.se/op/sverigeid";
  private static final String TRUST_MARK_TYPE = "https://www.pm.se/oidf/trustmark/loa3";

  @Mock
  private RegistryAuditService auditLogger;

  private com.github.tomakehurst.wiremock.WireMockServer wireMockServer;
  private OidfServiceIntegration integration;
  private RSAKey signingKey;

  @BeforeEach
  void setUp() throws Exception {
    this.wireMockServer = new com.github.tomakehurst.wiremock.WireMockServer(
        com.github.tomakehurst.wiremock.core.WireMockConfiguration.options().dynamicPort());
    this.wireMockServer.start();
    configureFor("localhost", this.wireMockServer.port());

    this.integration = new OidfServiceIntegration(RestClient.create(), this.auditLogger);
    this.signingKey = new RSAKeyGenerator(2048).keyID("tmi-key").generate();
  }

  @AfterEach
  void tearDown() {
    this.wireMockServer.stop();
  }

  @Test
  @DisplayName("Trust Mark is fetched from the issuer's trust mark endpoint with the type and the subject")
  void trustMarkIsFetched() throws Exception {
    final String trustMark = this.trustMark(OidfServiceIntegration.TRUST_MARK_JWT);
    stubFor(get(urlPathEqualTo("/trust_mark"))
        .withQueryParam("trust_mark_type", equalTo(TRUST_MARK_TYPE))
        .withQueryParam("sub", equalTo(SUBJECT))
        .willReturn(aResponse().withBody(trustMark)));

    final SignedJWT fetched =
        this.integration.fetchTrustMark(this.withTrustMarkEndpoint(), TRUST_MARK_TYPE, new EntityID(SUBJECT));

    assertThat(fetched.serialize()).isEqualTo(trustMark);
    assertThat(fetched.getJWTClaimsSet().getSubject()).isEqualTo(SUBJECT);
    assertThat(fetched.getJWTClaimsSet().getStringClaim("trust_mark_type")).isEqualTo(TRUST_MARK_TYPE);
    verify(this.auditLogger).resolveJwks(URI.create(this.trustMarkEndpoint()
        + "?trust_mark_type=" + TRUST_MARK_TYPE + "&sub=" + SUBJECT));
  }

  @Test
  @DisplayName("Issuer without a trust mark endpoint - the Trust Mark is not fetched")
  void issuerWithoutTrustMarkEndpoint() throws Exception {
    final EntityStatement withoutEndpoint = this.issuerConfiguration(Map.of());

    assertThatThrownBy(() -> this.integration.fetchTrustMark(withoutEndpoint, TRUST_MARK_TYPE, new EntityID(SUBJECT)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("federation_trust_mark_endpoint");
  }

  @Test
  @DisplayName("Token that is not a trust mark - the Trust Mark is rejected")
  void wrongTokenType() throws Exception {
    stubFor(get(urlPathEqualTo("/trust_mark"))
        .willReturn(aResponse().withBody(this.trustMark("entity-statement+jwt"))));

    assertThatThrownBy(() ->
        this.integration.fetchTrustMark(this.withTrustMarkEndpoint(), TRUST_MARK_TYPE, new EntityID(SUBJECT)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(OidfServiceIntegration.TRUST_MARK_JWT);
  }

  @Test
  @DisplayName("Trust Mark signed with another key - the Trust Mark is rejected")
  void signedWithUnknownKey() throws Exception {
    final RSAKey otherKey = new RSAKeyGenerator(2048).keyID("other-key").generate();
    stubFor(get(urlPathEqualTo("/trust_mark"))
        .willReturn(aResponse().withBody(this.sign(otherKey, OidfServiceIntegration.TRUST_MARK_JWT))));

    assertThatThrownBy(() ->
        this.integration.fetchTrustMark(this.withTrustMarkEndpoint(), TRUST_MARK_TYPE, new EntityID(SUBJECT)))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("Unable to find key");
  }

  private EntityStatement withTrustMarkEndpoint() throws Exception {
    return this.issuerConfiguration(Map.of("federation_trust_mark_endpoint", this.trustMarkEndpoint()));
  }

  private String trustMarkEndpoint() {
    return "http://localhost:" + this.wireMockServer.port() + "/trust_mark";
  }

  /**
   * The entity configuration of the issuer, carrying the given federation_entity metadata and the public signing key.
   */
  private EntityStatement issuerConfiguration(final Map<String, Object> federationEntity) throws Exception {
    final JWTClaimsSet claims = new JWTClaimsSet.Builder()
        .issuer(ISSUER)
        .subject(ISSUER)
        .claim("metadata", Map.of("federation_entity", federationEntity))
        .claim("jwks", Map.of("keys", java.util.List.of(this.signingKey.toPublicJWK().toJSONObject())))
        .build();
    final SignedJWT signedJWT = new SignedJWT(
        new JWSHeader.Builder(JWSAlgorithm.RS256)
            .keyID(this.signingKey.getKeyID())
            .type(new JOSEObjectType("entity-statement+jwt"))
            .build(),
        claims);
    signedJWT.sign(new RSASSASigner(this.signingKey));

    final EntityStatement statement = mock(EntityStatement.class);
    when(statement.getSignedStatement()).thenReturn(signedJWT);
    return statement;
  }

  private String trustMark(final String type) throws Exception {
    return this.sign(this.signingKey, type);
  }

  private String sign(final RSAKey key, final String type) throws Exception {
    final SignedJWT signedJWT = new SignedJWT(
        new JWSHeader.Builder(JWSAlgorithm.RS256)
            .keyID(key.getKeyID())
            .type(new JOSEObjectType(type))
            .build(),
        new JWTClaimsSet.Builder()
            .issuer(ISSUER)
            .subject(SUBJECT)
            .claim("trust_mark_type", TRUST_MARK_TYPE)
            .issueTime(new Date())
            .build());
    signedJWT.sign(new RSASSASigner(key));
    return signedJWT.serialize();
  }
}
