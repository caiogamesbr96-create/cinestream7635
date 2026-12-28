#!/usr/bin/env node
/**
 * Codemagic REST API automation script for CineStream iOS (.ipa).
 *
 * Environment variables required (never hardcode secrets):
 *   CODEMAGIC_API_TOKEN  - Personal/Team token from Codemagic -> User/Team settings -> Integrations -> Codemagic API
 * Optional:
 *   GITHUB_REPO_URL      - Defaults to https://github.com/caiogamesbr96-create/cinestream.git
 *   CODEMAGIC_BRANCH     - Defaults to main
 *   CODEMAGIC_WORKFLOW   - Defaults to cinestream-ios-ipa
 *   CODEMAGIC_APP_ID     - Skip lookup/registration if you already know the Codemagic app ID
 *   IPA_OUTPUT_PATH      - Defaults to ./build-outputs/CineStream-iOS.ipa
 */

import fs from 'node:fs';
import path from 'node:path';

const API_BASE = 'https://api.codemagic.io';
const TOKEN = process.env.CODEMAGIC_API_TOKEN?.trim();
const REPO_URL =
  process.env.GITHUB_REPO_URL?.trim() || 'https://github.com/caiogamesbr96-create/cinestream7635.git';
const BRANCH = process.env.CODEMAGIC_BRANCH?.trim() || 'main';
const WORKFLOW_ID = process.env.CODEMAGIC_WORKFLOW?.trim() || 'cinestream-ios-ipa';
const OUTPUT_PATH = process.env.IPA_OUTPUT_PATH?.trim() || './build-outputs/CineStream-iOS.ipa';
const POLL_MS = 15_000;
const MAX_WAIT_MS = 50 * 60 * 1000;

if (!TOKEN) {
  console.error(
    'ERRO: CODEMAGIC_API_TOKEN não definido. Configure no painel Secrets do AI Studio ou no ambiente antes de executar.',
  );
  process.exit(1);
}

async function cmFetch(endpoint, options = {}) {
  const res = await fetch(`${API_BASE}${endpoint}`, {
    ...options,
    headers: {
      'x-auth-token': TOKEN,
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    },
  });
  const text = await res.text();
  let json;
  try {
    json = text ? JSON.parse(text) : {};
  } catch {
    json = { raw: text };
  }
  if (!res.ok) {
    throw new Error(`Codemagic API ${endpoint} falhou (${res.status}): ${JSON.stringify(json)}`);
  }
  return json;
}

function normalizeRepo(url) {
  return url.toLowerCase().replace(/\.git$/, '').replace(/\/+$/, '');
}

async function findOrRegisterApp() {
  if (process.env.CODEMAGIC_APP_ID?.trim()) {
    return process.env.CODEMAGIC_APP_ID.trim();
  }

  console.log('Listando apps cadastrados no Codemagic...');
  const listRes = await cmFetch('/apps');
  const apps = listRes.applications || [];
  const target = normalizeRepo(REPO_URL);
  const existing = apps.find((app) => {
    const htmlUrl = app.repository?.htmlUrl || '';
    const cloneUrl = app.repository?.cloneUrl || '';
    const name = (app.appName || '').toLowerCase();
    return (
      normalizeRepo(htmlUrl) === target ||
      normalizeRepo(cloneUrl) === target ||
      name === 'cinestream'
    );
  });

  if (existing?._id) {
    console.log(`App encontrado no Codemagic: ${existing.appName} (${existing._id})`);
    return existing._id;
  }

  console.log(`Registrando repositório ${REPO_URL} no Codemagic...`);
  const created = await cmFetch('/apps', {
    method: 'POST',
    body: JSON.stringify({
      repositoryUrl: REPO_URL,
    }),
  });
  const appId = created._id || created.application?._id;
  if (!appId) {
    throw new Error(`Não foi possível obter _id após cadastrar app: ${JSON.stringify(created)}`);
  }
  console.log(`App cadastrado com ID: ${appId}`);
  return appId;
}

async function triggerBuild(appId) {
  console.log(`Iniciando workflow "${WORKFLOW_ID}" na branch "${BRANCH}"...`);
  let res;
  try {
    res = await cmFetch('/builds', {
      method: 'POST',
      body: JSON.stringify({
        appId,
        workflowId: WORKFLOW_ID,
        branch: BRANCH,
      }),
    });
  } catch (err) {
    console.warn(`Fallback para API v3 do Codemagic (${err.message})...`);
    res = await cmFetch(`/api/v3/apps/${appId}/builds`, {
      method: 'POST',
      body: JSON.stringify({
        workflow_id: WORKFLOW_ID,
        branch: BRANCH,
      }),
    });
  }
  const buildId = res.buildId || res.build_id || res.id;
  if (!buildId) {
    throw new Error(`Resposta inesperada ao iniciar build: ${JSON.stringify(res)}`);
  }
  console.log(`Build iniciado! buildId = ${buildId}`);
  return buildId;
}

async function waitForBuild(buildId) {
  const start = Date.now();
  let lastStatus = '';

  while (Date.now() - start < MAX_WAIT_MS) {
    const data = await cmFetch(`/builds/${buildId}`);
    const build = data.build || data;
    const status = build.status || 'unknown';
    if (status !== lastStatus) {
      const elapsedSec = Math.round((Date.now() - start) / 1000);
      console.log(`[+${elapsedSec}s] Status do build: ${status}`);
      lastStatus = status;
    }

    if (['finished', 'failed', 'canceled', 'timeout'].includes(status)) {
      return build;
    }
    await new Promise((r) => setTimeout(r, POLL_MS));
  }
  throw new Error(`Tempo limite atingido aguardando build ${buildId}.`);
}

async function downloadArtifact(art) {
  const dir = path.dirname(OUTPUT_PATH);
  fs.mkdirSync(dir, { recursive: true });
  console.log(`Baixando ${art.name || 'IPA'} para ${OUTPUT_PATH}...`);
  const res = await fetch(art.url, {
    headers: { 'x-auth-token': TOKEN },
  });
  if (!res.ok) {
    throw new Error(`Falha ao baixar artifact (${res.status}).`);
  }
  const buf = Buffer.from(await res.arrayBuffer());
  fs.writeFileSync(OUTPUT_PATH, buf);
  console.log(`IPA salvo em ${OUTPUT_PATH} (${(buf.length / (1024 * 1024)).toFixed(2)} MB)`);
}

async function main() {
  const appId = await findOrRegisterApp();
  const buildId = await triggerBuild(appId);
  const build = await waitForBuild(buildId);

  if (build.status !== 'finished') {
    console.error(`Build terminou com status: ${build.status}`);
    if (build.message) console.error(`Mensagem: ${build.message}`);
    const failedActions = (build.buildActions || []).filter((a) => a.status === 'failed');
    for (const action of failedActions) {
      console.error(`Etapa com erro: ${action.name}`);
      const urls = [
        action.logUrl,
        ...(action.subactions || []).map((s) => s.logUrl),
      ].filter(Boolean);
      for (const logUrl of urls) {
        const logText = await fetch(logUrl, { headers: { 'x-auth-token': TOKEN } })
          .then((r) => r.text())
          .catch(() => '');
        if (logText) console.error(logText.slice(-4000));
      }
    }
    process.exit(2);
  }

  const artefacts = build.artefacts || build.artifacts || [];
  const ipa = artefacts.find(
    (a) => a.type === 'ipa' || (a.name || '').toLowerCase().endsWith('.ipa'),
  );
  if (!ipa?.url) {
    console.error('Build finalizou, mas nenhum artifact .ipa foi encontrado:', artefacts);
    process.exit(3);
  }

  await downloadArtifact(ipa);
}

main().catch((err) => {
  console.error(err.message || err);
  process.exit(1);
});
