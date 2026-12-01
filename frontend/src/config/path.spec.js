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

import {describe, expect, it} from 'vitest';
import {entityConfigurationViewTarget} from '@/config/path';

// The query parameters have to be named as the registry's view endpoints read them, so they are asserted by name.
const TENANT = 'Swedenconnect';
const ORG_NUMBER = '5520001263';
const SUBJECT = 'https://www.polisen.se/op/sverigeid';
const ISSUER = 'https://www.pm.se/oidf/tmi';
const TRUST_MARK_TYPE = 'https://www.pm.se/oidf/trustmark/loa3';

function target(extra) {
    return entityConfigurationViewTarget({
        tenant: TENANT,
        orgNumber: ORG_NUMBER,
        entityId: SUBJECT,
        ...extra,
    });
}

function query(url) {
    return Object.fromEntries(new URLSearchParams(url.substring(url.indexOf('?') + 1)));
}

describe('entityConfigurationViewTarget', () => {

    it('takes the entity configuration when there is no issuer', () => {
        const {mode, url} = target({});

        expect(mode).toBe('entityConfiguration');
        expect(url).toBe(`/registry/v1/${TENANT}/${ORG_NUMBER}/entityconfiguration/view`);
    });

    it('takes the subordinate statement from the issuer', () => {
        const {mode, url} = target({issuer: ISSUER});

        expect(mode).toBe('subordinateStatement');
        expect(url).toContain(`/registry/v1/${TENANT}/${ORG_NUMBER}/entityconfiguration/subordinate-statement/view?`);
        expect(query(url)).toEqual({issuer: ISSUER, sub: SUBJECT});
    });

    it('takes the Trust Mark with its type and the subject', () => {
        const {mode, url} = target({issuer: ISSUER, trustMarkType: TRUST_MARK_TYPE});

        expect(mode).toBe('trustMark');
        expect(url).toContain(`/registry/v1/${TENANT}/${ORG_NUMBER}/entityconfiguration/trust-mark/view?`);
        expect(query(url)).toEqual({issuer: ISSUER, trust_mark_type: TRUST_MARK_TYPE, sub: SUBJECT});
    });

    it('a Trust Mark type takes precedence over the subordinate statement', () => {
        expect(target({issuer: ISSUER, trustMarkType: TRUST_MARK_TYPE}).mode).toBe('trustMark');
        expect(target({issuer: ISSUER}).mode).toBe('subordinateStatement');
    });
});
