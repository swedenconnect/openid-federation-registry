<!--
  - Copyright 2026 Sweden Connect
  -
  - Licensed under the Apache License, Version 2.0 (the "License");
  - you may not use this file except in compliance with the License.
  - You may obtain a copy of the License at
  -
  -     http://www.apache.org/licenses/LICENSE-2.0
  -
  - Unless required by applicable law or agreed to in writing, software
  - distributed under the License is distributed on an "AS IS" BASIS,
  - WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
  - See the License for the specific language governing permissions and
  -  limitations under the License.
  -->

<template>
  <div>
    <v-btn
        v-if="iconOnly"
        :id="buttonId"
        :icon="buttonIcon"
        variant="text"
        size="small"
        :loading="loading"
        :aria-label="'View ' + label.toLowerCase()"
        :title="'View ' + label.toLowerCase()"
        @click="open"
    ></v-btn>
    <v-btn
        v-else
        :id="buttonId"
        color="secondary"
        variant="outlined"
        size="small"
        :loading="loading"
        @click="open"
    >
      {{ buttonLabel }}
    </v-btn>

    <v-dialog v-model="dialog" max-width="860" scrollable aria-labelledby="ec-dialog-title">
      <v-card>
        <v-card-title id="ec-dialog-title" class="d-flex align-center">
          <span>{{ label }}</span>
          <v-spacer></v-spacer>
          <span class="text-body-2 text-grey text-truncate" style="max-width: 420px;">
            {{ entityId }}
          </span>
        </v-card-title>

        <v-divider></v-divider>

        <v-card-text style="max-height: 72vh; overflow-y: auto;">
          <div v-if="loading" role="status" aria-live="polite" class="text-center py-12">
            <v-progress-circular indeterminate color="primary" size="48" aria-hidden="true"></v-progress-circular>
            <p class="mt-4 text-grey">Fetching {{ label.toLowerCase() }}…</p>
          </div>

          <v-alert
              v-else-if="errorMessage"
              type="error"
              role="alert"
              aria-live="assertive"
              variant="tonal"
              class="mt-2"
          >
            {{ errorMessage }}
          </v-alert>

          <template v-else-if="ecData">
            <p class="text-overline text-grey mb-1 mt-2">Header</p>
            <pre class="json-block mb-6">{{ JSON.stringify(ecData.header, null, 2) }}</pre>

            <p class="text-overline text-grey mb-1">Payload</p>
            <pre class="json-block">{{ JSON.stringify(ecData.payload, null, 2) }}</pre>
          </template>
        </v-card-text>

        <v-divider></v-divider>
        <v-card-actions>
          <v-spacer></v-spacer>
          <v-btn id="btn-ec-close" variant="text" @click="dialog = false">Close</v-btn>
        </v-card-actions>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import {computed, ref} from 'vue';
import {useErrorStore} from '@/stores/errorStore';
import {entityConfigurationViewPath, subordinateStatementViewPath, trustMarkViewPath} from '@/config/path';
import {useUserStore} from '@/stores/userStore';
import {csrfHeaders} from '@/api/composables/fetch';

const props = defineProps({
  entityId: {
    type: String,
    required: true,
  },
  // Entity identifier of the issuer. When set, the subordinate statement the issuer has published about entityId is
  // shown instead of the entity configuration of entityId.
  issuer: {
    type: String,
    default: null,
  },
  // Trust Mark type. When set, together with issuer, the Trust Mark the issuer has issued for entityId is shown.
  trustMarkType: {
    type: String,
    default: null,
  },
  // Compact icon button, for use in a card header.
  iconOnly: {
    type: Boolean,
    default: false,
  },
});

const errorStore = useErrorStore();
const userStore = useUserStore();

// The Trust Mark is fetched from the issuer, so it takes both issuer and trustMarkType.
const mode = computed(() => {
  if (props.trustMarkType) return 'trustMark';
  return props.issuer ? 'subordinateStatement' : 'entityConfiguration';
});

const label = computed(() => ({
  trustMark: 'Trust Mark',
  subordinateStatement: 'Subordinate Statement',
  entityConfiguration: 'Entity Configuration',
}[mode.value]));

const buttonLabel = computed(() => ({
  trustMark: 'View TM',
  subordinateStatement: 'View SS',
  entityConfiguration: 'View EC',
}[mode.value]));

const buttonId = computed(() => ({
  trustMark: 'btn-view-tm',
  subordinateStatement: 'btn-view-ss',
  entityConfiguration: 'btn-view-ec',
}[mode.value]));

const buttonIcon = computed(() => ({
  trustMark: 'mdi-seal-variant',
  subordinateStatement: 'mdi-file-certificate-outline',
  entityConfiguration: 'mdi-file-document-outline',
}[mode.value]));

// A Trust Mark is missing when it has not been issued for the subject, which is not a problem with the issuer.
const fetchErrorMessage = computed(() => (mode.value === 'trustMark'
    ? 'Could not fetch the Trust Mark. It may not be issued for the subject, or the issuer is unreachable.'
    : `Could not fetch ${label.value.toLowerCase()}. The entity may be unreachable or the response is invalid.`));

const dialog = ref(false);
const loading = ref(false);
const ecData = ref(null);
const errorMessage = ref(null);

function fetchView() {
  if (mode.value === 'trustMark') {
    return fetch(`${trustMarkViewPath(userStore.selectedTenant, userStore.orgNumber)}?${new URLSearchParams({
      issuer: props.issuer,
      trust_mark_type: props.trustMarkType,
      sub: props.entityId,
    })}`, {credentials: 'include'});
  }
  if (mode.value === 'subordinateStatement') {
    return fetch(`${subordinateStatementViewPath(userStore.selectedTenant, userStore.orgNumber)}?${new URLSearchParams({
      issuer: props.issuer,
      sub: props.entityId,
    })}`, {credentials: 'include'});
  }
  return fetch(entityConfigurationViewPath(userStore.selectedTenant, userStore.orgNumber), {
    method: 'POST',
    credentials: 'include',
    headers: {'Content-Type': 'text/plain', ...csrfHeaders()},
    body: props.entityId,
  });
}

async function open() {
  dialog.value = true;
  ecData.value = null;
  errorMessage.value = null;
  loading.value = true;

  try {
    const response = await fetchView();

    if (response.ok) {
      ecData.value = await response.json();
    } else {
      errorMessage.value = fetchErrorMessage.value;
    }
  } catch (e) {
    errorMessage.value = fetchErrorMessage.value;
    errorStore.setError(e.message);
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.json-block {
  background: #f5f5f5;
  border-radius: 4px;
  padding: 16px;
  font-family: monospace;
  font-size: 0.82rem;
  white-space: pre-wrap;
  word-break: break-all;
  overflow: auto;
}
</style>
