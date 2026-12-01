![Sweden Connect](images/sweden-connect.png)

# OIDF Registry - Release Notes

[![License](https://img.shields.io/badge/License-Apache%202.0-blue.svg)](https://opensource.org/licenses/Apache-2.0)

---

### Version 1.0.5

- A "View TM" button on the Edit Trust Mark Subject view fetches the Trust Mark from the Trust Mark Issuer and shows
  it ([#448](https://github.com/swedenconnect/openid-federation-registry/issues/448)).


### Version 1.0.4

- The frontend build no longer logs warnings as errors, and its development dependencies are updated
  ([#442](https://github.com/swedenconnect/openid-federation-registry/issues/442)).
- A trust mark without a validity duration is issued without an expiry instead of expiring after seven days
  ([#421](https://github.com/swedenconnect/openid-federation-registry/issues/421)).


### Version 1.0.3

- A trust mark the registry has granted a hosted entity is published in its Entity Configuration, and a registration
  that asks for no trust marks no longer withdraws the ones the entity holds
  ([#433](https://github.com/swedenconnect/openid-federation-registry/issues/433)).


### Version 1.0.2

- New federation service endpoint `/changes` for reading changes in a sequence.
- An entity identifier that ends with a slash is refused instead of stored
  ([#100](https://github.com/swedenconnect/openid-federation-registry/issues/100)).
  ([#408](https://github.com/swedenconnect/openid-federation-registry/issues/408)).
- `signed_jwks_uri` is removed in the metadata policy of a hosted Relying Party
  ([#426](https://github.com/swedenconnect/openid-federation-registry/issues/426)).
- Submitting, resubmitting and deleting a registration request is written to the audit log, and a record of the
  registry's own decline names the account that submitted the request
  ([#371](https://github.com/swedenconnect/openid-federation-registry/issues/371)).
- A change to a registration flow, or to the assignment of a flow, is written to the audit log
  ([#370](https://github.com/swedenconnect/openid-federation-registry/issues/370)).


### Version 1.0.1

- An instance can be configured to let the authority hints of an entity include superiors in the other
  organizations of the instance ([#409](https://github.com/swedenconnect/openid-federation-registry/issues/409)).


### Version 1.0.0

- Subordinates have entity types and can be marked as Intermediate Entity, which are sent to the federation services
  and can be edited in the GUI ([#400](https://github.com/swedenconnect/openid-federation-registry/issues/400)).
- Subordinate statements only contain `ec_location` for Relying Parties and hosted entities, not for OpenID Providers
  ([#402](https://github.com/swedenconnect/openid-federation-registry/issues/402)).


### Version 0.9.13

**Date:** 26-11-10

- `value: null` in a metadata policy is stored, returned and published instead of being turned into `{}`
  ([#395](https://github.com/swedenconnect/openid-federation-registry/issues/395)).


### Version 0.9.12
**Date:** 2026-11-04
  
  
- A change that is rolled back no longer leaves an audit record
  ([#332](https://github.com/swedenconnect/openid-federation-registry/issues/332)).
- A write conflict between concurrent requests is answered with 409 instead of 500
  ([#332](https://github.com/swedenconnect/openid-federation-registry/issues/332)).
- Records deleted together with their parent record are audited
  ([#369](https://github.com/swedenconnect/openid-federation-registry/issues/369)).
- Renaming an entity updates the subordinates, trust mark subjects, trust mark sources, trust mark issuers and
  resolvers of the own organization that refer to it ([#326](https://github.com/swedenconnect/openid-federation-registry/issues/326)).
- Authority hints set on a hosted entity or federation entity are sent to the federation services together with the
  calculated ones, and can be edited in the GUI.
- The save button of an already configured module on the federation entity page says Save instead of Add
  ([#348](https://github.com/swedenconnect/openid-federation-registry/issues/348)).
- The GUI uses the same words for the same things, and empty lists say how to add an item
  ([#353](https://github.com/swedenconnect/openid-federation-registry/issues/353),
  [#354](https://github.com/swedenconnect/openid-federation-registry/issues/354),
  [#358](https://github.com/swedenconnect/openid-federation-registry/issues/358),
  [#359](https://github.com/swedenconnect/openid-federation-registry/issues/359),
  [#361](https://github.com/swedenconnect/openid-federation-registry/issues/361),
  [#363](https://github.com/swedenconnect/openid-federation-registry/issues/363)).
- GUI sessions are stored in the database, so the registry can run on several instances
  ([#384](https://github.com/swedenconnect/openid-federation-registry/issues/384)).
- `value: null` in a subordinate's metadata policy is sent to the federation services
  ([#342](https://github.com/swedenconnect/openid-federation-registry/issues/342)).
- An invalid metadata policy is refused with 400 that names the parameter
  ([#342](https://github.com/swedenconnect/openid-federation-registry/issues/342)).
- The error of a failed save stays visible in the GUI
  ([#342](https://github.com/swedenconnect/openid-federation-registry/issues/342)).
- The configuration documentation names `notification_active`, the property that enables notifications to the
  federation services ([#375](https://github.com/swedenconnect/openid-federation-registry/issues/375)).
- Every Leaf Entity gets `ec_location` in its Subordinate Statement, also when its Entity Configuration is published
  at its own entity identifier ([#376](https://github.com/swedenconnect/openid-federation-registry/issues/376)).
- The validity duration of an issued trust mark is set per trust mark instead of on the trust mark issuer, and is at
  least five minutes. Existing trust marks keep the duration of their issuer. Until the federation services read the
  duration per trust mark, trust marks are issued with a validity of seven days
  ([#272](https://github.com/swedenconnect/openid-federation-registry/issues/272)).
- Organizations, Registrations, Trustmarks, Trustmark Subjects and Registration Flows can be searched, sorted by
  column and paged like Hosted Entities and Subordinates
  ([#352](https://github.com/swedenconnect/openid-federation-registry/issues/352)).
- The GUI confirms when something is added, saved or deleted, and Edit Federation Entity stays where it was after
  a save ([#343](https://github.com/swedenconnect/openid-federation-registry/issues/343)).
- When the signing keys cannot be loaded, the GUI says so at the Signing Key field instead of in a general error
  banner ([#364](https://github.com/swedenconnect/openid-federation-registry/issues/364)).
- The GUI asks before leaving a form with unsaved changes
  ([#346](https://github.com/swedenconnect/openid-federation-registry/issues/346)).
- MariaDB driver upgraded to 3.5.11, which no longer exposes the database password through connection metadata (#365).
- Deleting a hosted entity or a registration also removes its subordinate statements and trust mark subjects
  ([#367](https://github.com/swedenconnect/openid-federation-registry/issues/367)).
- Metadata policies are read with `se.swedenconnect.oidf:nimbus-extensions`: `value: null` and `one_of` with numbers
  or booleans are supported, and are no longer left out of policy templates.

---

### Version 0.9.11
**Date:** 26-11-02

- New Metadata Policy Creation check `lists_redirect_uris`: the URL resolves to a JSON array listing all the entity's
  `redirect_uris`. The Sweden Connect registration template checks `sector_identifier_uri` with it.
- Images and JSON documents of a self-hosted entity are fetched from the host of its entity identifier, and hosts
  under it, without a validated domain. Rejected fetches are logged with the reason.

---

### Version 0.9.10 
**Date:** 26-10-20

- CSRF protection for requests from the GUI. Logout is a `POST`, and the session cookie is sent with `SameSite=Lax`.
- The registry does not start when `spring.security.oauth2.resourceserver.jwt.jwk-set-uri` is set without
  `spring.security.oauth2.resourceserver.jwt.issuer-uri`, since the `iss` claim of access tokens is then not checked.
- Only the actuator endpoints `health` and `info` are exposed and open without authentication.
- The session cookie is marked `Secure` also behind the TLS proxy (#322).
- Content-Security-Policy, Referrer-Policy and Permissions-Policy headers. The icon font is no longer loaded from a CDN (#324).
- API: `Registration` has `pinnedMetadata` for a self-managed entity: the parameters and keys its subordinate statement
  pins.
- Resubmitting an approved self-managed entity passes its review steps when no pinned value or key changes. When one
  changes, it waits for review and the federation keeps the published values until it is approved.
- API: a resubmission of a self-managed entity that both adds and removes keys is refused with `400` (key rollover:
  add the new key first, remove the old one in a later resubmission).
- Flow steps that can pause for review have `manualreviewforupdate`: the step also reviews a resubmission that changes
  no pinned value or key. API: `pinnedMetadata.reviewOnUpdate` is set when a step of the flow has it. GUI: a checkbox
  in the flow builder.
- API: an entity review has `update`, set when the entity is already in the federation. GUI: an **Update** chip on
  the entity, and the Metadata Review step shows the changes to the values published in the federation.
- API: `POST /registration/v1/{tenant}/{orgNumber}/{joinId}/dry-run` runs a flow's metadata steps without storing
  anything, and returns the pinned values, the overridden values and the errors.

### Version 0.9.9 


- The `ec_location` that is calculated for a hosted entity now has a `hosted` path segment, for example `https://registry.example.se/oidf/hosted/www_example_org`
  instead of `https://registry.example.se/oidf/www_example_org`. **The location changes for existing hosted entities**
  and for subordinates that resolve it automatically. The segment is set with
  `openid.federation.registry.hosted-path-segment`, and an empty value leaves it out.
- The trust mark issuers of a trust anchor are now exported to oidf-service as `trust_mark_issuers`. **Breaking change in
  the API:** `trustMarkIssuers` of a trust anchor is a list of entries `{issuer, auto, trustMarkTypes}` instead of a list
  of entity identifiers. With `auto` set, every trust mark of the issuer is included and the trust mark types are read
  from the issuer when oidf-service fetches its configuration, so new and removed trust marks are followed without
  changing the trust anchor. The issuer has to be a trust mark issuer of the same organization, otherwise the request
  is rejected with 400, and an issuer that has been removed or deactivated since is left out with a warning in the log.
  Without `auto`, `trustMarkTypes` lists the trust mark types and the issuer can be any entity. Database migration V32
  moves the issuers that are stored today to entries with `auto` set. The trust anchor panel in the GUI has a row per
  issuer with the auto option, suggestions, a status for each row and the list of trust mark types that are trusted.
- A trust anchor can also export trust mark types with issuers outside the organization, in `externalTrustMarks`
  `{trustMarkType, allowAll, issuers}`. With `allowAll` anyone may issue the trust mark type, and it is exported with an
  empty list of issuers. The trust anchor panel in the GUI has a section for them.
- Exporting of metrics and traces is now off by default: `management.prometheus.metrics.export.enabled`,
  `management.otlp.metrics.export.enabled` and `management.tracing.export.enabled` are `false` in `application.yml`.
  Set them to `true` to turn the export on.
- A failed login, for example when the tokens can not be exchanged, now sends the user to the login page with a message.
  The error code from Spring Security or the identity provider, such as `invalid_token_response`, is shown as the reason. A login that is denied or cancelled has a message of its own. The redirect keeps the context path, so it also works
  when the registry is not served from the root.
- New entity review API under `/registration-admin/v1/{tenant}/{orgNumber}/entity-reviews`: list, get, `start` and
  `decisions`. Open to tenant operators (`operator_organizations`).
- Removed `GET /registration-admin/v1/{tenant}/{orgNumber}/count`.
- `Registration` has new fields `createdDate`, `reviewedBy` and `reviewedAt`. `StepExecutionRecord` has new fields
  `preview`, `reviewedBy` and `reviewedAt`.
- New audit events `REGISTRATION_STEP_APPROVED` and `REGISTRATION_REJECTED`.
- GUI: registrations are reviewed per entity in a shared session, with a preview of each paused step.
- New step **Metadata Review**.
- **Metadata Policy Creation** uses a configurable template per entity type. Subordinate statements publish `metadata`.
- Fixed: approving a paused registration lost its keys and metadata policy.
- A registration or trust mark request whose automated step fails is now declined automatically (`REJECTED`, with the
  failed step as `rejectionReason`) instead of staying pending.
- A requested trust mark with no usable registration flow is no longer skipped and left pending. It is `APPROVED` if
  the entity already holds the trust mark, otherwise `REJECTED` with the reason.
- GUI and API: a flow step can be shown for the user (`showforuser`), with a display name and description in Swedish
  and English that are then required. The step results of a registration carry them as `displayName`,
  `displayNameSv`, `displayDescription` and `displayDescriptionSv`.
- Templates can be configured under `openid.federation.registry.templates` (`step` or `policy`) and are listed by
  `GET /registry/v1/{tenant}/{orgNumber}/templates`. GUI: **Load template** in the Metadata Policy Creation step.
- API: Trust Anchors and Intermediates have `metadataPolicy`, combined with each subordinate's own policy in every
  subordinate statement. A policy that cannot be combined is refused with `400`. GUI: **Metadata policy for
  subordinates** with **Load template**.
- API: a trust mark in `statusTrustmarks` has `rejectionReason` when it is `REJECTED`.
- A flow step can set `userdeclinereason`, the reason the member sees when the step fails. Automatic decline reasons
  have no technical details.
- API: the registration admin API has `technicalReason` for an automatic decline. GUI: **Technical Reason** on the
  registration.
- API: step issues have `type`, `VALIDATION` or `TECHNICAL`. GUI: the issue type on the registration.
- A registration whose entity configuration cannot be fetched or is not valid is declined, instead of the request
  failing.
- API: only a hosted entity's identifier has to be on a registered domain of the organization; a self-managed entity
  needs no domain claim.
- GUI: list views have previous/next pagination, and subordinates can be searched, sorted and paged (#310).
- GUI: federation entities show icons for their active modules and no Resolver button (#310).
- GUI: the edit page of a subordinate has a button that fetches and shows its subordinate statement, and the entity
  configuration check and button are also on the create page.
- GUI: a trustmark subject is opened by clicking its row, and is deleted from its edit view (#310).
- API: a trust mark in `statusTrustmarks` has `steps`, its own step results; also in the response to a registration
  request.
- API: `PUT /registry/v1/{tenant}/{orgNumber}/subordinates/metadata-policy` sets a policy on all subordinates of a
  Trust Anchor or Intermediate. GUI: after loading a template on a Trust Anchor or Intermediate, an offer to apply it
  to all its subordinates.
- GUI: **Load template** on a subordinate's metadata policy.

---

### Version 0.9.8
**Date:** 2026-10-09

- `ec_location` is no longer added to `crit` for hosted entities whose entity identifier lies outside the registry's
  entity prefix. The location is still calculated and used to fetch the entity configuration.
- The Entity menu item is replaced by **Federation** (operators) and **Hosted Entities**. Federation entities are
  shown as cards with a link to the entity configuration, an edit button and one button per role (Subordinates,
  Trustmarks, Resolver). The hosted entities are shown as a sortable list with a search field on the entity
  identifier. Deleting an entity, a trustmark or a subordinate is done from its edit page.
- Federation entities have an optional `name`, set in the create and edit forms and exposed in the API. The entity
  identifier is shown when no name is set. Database migration V31 adds the column.
- Fixed `GET .../entities?type=federation|hosted`, which rejected the documented values with a 400 error.
- In the trustmark list a click on a row opens its subjects and a cog icon opens the edit page. In the subordinate list a
  click on a row opens the edit page.
- Creating a subordinate checks automatically that the entity configuration of the entered entity can be loaded, and
  shows a green check or a red cross.
- Creating a trustmark subject suggests the hosted entities of the organization.
- The trustmark sources of a hosted entity suggest the trustmark issuers of the organization and their trustmarks,
  and mark whether the trustmark is assigned to the entity.
- `DELETE .../entities/hosted/{entityId}` takes an optional `deleteTrustmarkSubjects` flag (default `false`). When set,
  the entity is also removed as subject of the trustmarks pointed out by its trustmark sources, as far as those
  trustmarks belong to the same organization.
- The no-access page now explains that the account has no function group supported by the registry, and offers a
  logout button.
- The frontend shows an error with retry and logout when the user's permissions cannot be loaded, instead of an empty
  page.
- A superuser in a tenant without registered organizations now sees an explanatory message, and the selected tenant is
  kept across page loads.
- The frontend is now built by the frontend-maven-plugin as part of the Maven build and copied into the static resources
  of the service. The built frontend files are no longer checked into git, and the GitHub Actions workflows no longer
  build the frontend by hand. Use `-Dfrontend.skip=true` to leave the frontend out of a build.

---

### Version 0.9.7

**Date:** 2026-10-07

- The `/submodules` response no longer contains null values or empty objects and arrays.

---

### Version 0.9.6

**Date:** 2026-10-06

- Fixed Flyway failing with a checksum mismatch on V28 when a second node or a restart used a database created by a
  fresh install.
- Subordinate statements can now carry constraints.
- The validity duration of trust mark issuers is now optional.
- The frontend shows a clear message for 403 responses and a no-access page.
- The release script now tags on the release branch and sets the next development version there.

---

Copyright &copy; 2026, [Myndigheten för digital förvaltning - Swedish Agency for
Digital Government (DIGG)](https://www.digg.se). Licensed under version 2.0 of the
[Apache License](https://www.apache.org/licenses/LICENSE-2.0).
