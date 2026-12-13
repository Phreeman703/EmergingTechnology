'use strict';

const fs = require('fs');
const os = require('os');
const path = require('path');
const { spawnSync } = require('child_process');

const token = required('CURSEFORGE_API_TOKEN');
const projectId = required('CURSEFORGE_PROJECT_ID');
const tag = required('RELEASE_TAG');
const version = required('VERSION');
const repository = required('GITHUB_REPOSITORY');
const ghCommand = process.env.GH_COMMAND || 'gh';
const ghScript = process.env.GH_SCRIPT;
const dist = process.env.DIST_DIR || 'dist';
const apiBase = process.env.CURSEFORGE_API_BASE || 'https://minecraft.curseforge.com';
const gameVersion = process.env.CURSEFORGE_GAME_VERSION || '26.2';
const manualRelease = process.env.CURSEFORGE_MANUAL_RELEASE !== 'false';

if (!/^\d+$/.test(projectId)) throw new Error('CURSEFORGE_PROJECT_ID must be numeric');
if (tag !== `v${version}`) throw new Error(`Tag ${tag} does not match version ${version}`);

function required(name) {
    const value = process.env[name];
    if (!value) throw new Error(`${name} is not set`);
    return value;
}

function gh(args) {
    const commandArgs = ghScript ? [ghScript, ...args] : args;
    const result = spawnSync(ghCommand, commandArgs, { encoding: 'utf8', env: process.env });
    if (result.error) throw result.error;
    if (result.status !== 0) {
        throw new Error(`gh ${args.join(' ')} failed: ${result.stderr || result.stdout}`);
    }
    return result.stdout.trim();
}

function releaseType() {
    if (/-alpha(?:[.-]|$)/.test(version)) return 'alpha';
    if (/-beta(?:[.-]|$)/.test(version)) return 'beta';
    return 'release';
}

async function fabricRelations() {
    const response = await fetch(`${apiBase}/api/game/dependencies`, {
        headers: {
            'X-Api-Token': token,
            'User-Agent': 'EmergingTechnology-GitHubActions',
        },
    });
    const text = await response.text();
    if (!response.ok) throw new Error(`CurseForge dependencies lookup failed (${response.status}): ${text}`);
    let dependencies;
    try {
        dependencies = JSON.parse(text);
    } catch {
        throw new Error(`CurseForge dependencies lookup returned invalid JSON: ${text}`);
    }
    if (!Array.isArray(dependencies)) throw new Error('CurseForge dependencies response is not an array');

    const normalize = value => String(value).toLowerCase().replace(/[^a-z0-9]/g, '');
    const fabricApi = dependencies.find(dependency => dependency.slug === 'fabric-api');
    const energy = dependencies.find(dependency =>
        normalize(dependency.slug) === 'teamrebornenergy' || normalize(dependency.name) === 'teamrebornenergy');
    if (!fabricApi) throw new Error('CurseForge dependency fabric-api was not found');
    if (!energy) {
        const candidates = dependencies
            .filter(dependency => normalize(dependency.name).includes('energy') || normalize(dependency.slug).includes('energy'))
            .map(dependency => `${dependency.name} (${dependency.slug})`)
            .join(', ');
        throw new Error(`TeamReborn Energy dependency was not found. Energy projects: ${candidates || 'none'}`);
    }
    console.log(`Fabric dependencies: fabric-api + ${energy.slug}`);
    return [
        { slug: fabricApi.slug, type: 'requiredDependency' },
        { slug: energy.slug, type: 'requiredDependency' },
    ];
}

async function upload(platform, loader, jar, relations) {
    const metadata = {
        changelog: `[GitHub Release ${tag}](https://github.com/${repository}/releases/tag/${tag})`,
        changelogType: 'markdown',
        displayName: `Emerging Technology ${version} (${loader})`,
        gameVersionNames: [gameVersion, loader, 'Client', 'Server'],
        releaseType: releaseType(),
        isMarkedForManualRelease: manualRelease,
    };
    if (relations.length) metadata.relations = { projects: relations };

    const form = new FormData();
    form.append('metadata', JSON.stringify(metadata));
    form.append('file', new Blob([fs.readFileSync(jar)], { type: 'application/java-archive' }), path.basename(jar));

    const response = await fetch(`${apiBase}/api/projects/${projectId}/upload-file`, {
        method: 'POST',
        headers: {
            'X-Api-Token': token,
            'User-Agent': 'EmergingTechnology-GitHubActions',
        },
        body: form,
    });
    const text = await response.text();
    if (!response.ok) {
        const error = new Error(`CurseForge ${loader} upload failed (${response.status}): ${text}`);
        error.httpStatus = response.status;
        throw error;
    }
    let result;
    try {
        result = JSON.parse(text);
    } catch {
        throw new Error(`CurseForge ${loader} returned invalid JSON: ${text}`);
    }
    const fileId = Number(result.id);
    if (!Number.isInteger(fileId) || fileId <= 0) {
        throw new Error(`CurseForge ${loader} response has no valid file id: ${text}`);
    }
    return { fileId, metadata };
}

async function main() {
    const existingAssetsText = gh([
        'release', 'view', tag, '--repo', repository,
        '--json', 'assets', '--jq', '.assets[].name',
    ]);
    const existingAssets = new Set(existingAssetsText.split(/\r?\n/).filter(Boolean));
    const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'et-curseforge-'));

    try {
        for (const entry of [
            { platform: 'forge', loader: 'Forge', relations: [] },
            { platform: 'neoforge', loader: 'NeoForge', relations: [] },
            {
                platform: 'fabric',
                loader: 'Fabric',
                relations: [],
            },
        ]) {
            const receiptName = `curseforge-${entry.platform}-${version}.json`;
            if (existingAssets.has(receiptName)) {
                console.log(`${entry.loader}: receipt ${receiptName} already exists, skipping`);
                continue;
            }
            const pendingName = `${receiptName}.pending`;
            if (existingAssets.has(pendingName)) {
                throw new Error(`${entry.loader}: ${pendingName} indicates an interrupted upload. `
                    + 'Check the CurseForge project before retrying.');
            }

            const jarName = `emergingtechnology-${entry.platform}-${version}.jar`;
            const jar = path.join(dist, jarName);
            if (!fs.existsSync(jar)) throw new Error(`Missing ${entry.loader} JAR: ${jar}`);
            const relations = entry.platform === 'fabric' ? await fabricRelations() : entry.relations;
            const pendingPath = path.join(temp, pendingName);
            fs.writeFileSync(pendingPath, JSON.stringify({
                status: 'uploading', platform: entry.platform, version, jar: jarName,
            }, null, 2) + '\n');
            gh(['release', 'upload', tag, pendingPath, '--repo', repository]);
            existingAssets.add(pendingName);

            let result;
            try {
                result = await upload(entry.platform, entry.loader, jar, relations);
            } catch (error) {
                if (error.httpStatus) {
                    gh(['release', 'delete-asset', tag, pendingName, '--repo', repository, '--yes']);
                    existingAssets.delete(pendingName);
                }
                throw error;
            }
            console.log(`${entry.loader}: received CurseForge file ${result.fileId}; saving receipt`);
            const receipt = {
                projectId: Number(projectId),
                fileId: result.fileId,
                platform: entry.platform,
                loader: entry.loader,
                version,
                jar: jarName,
                gameVersions: result.metadata.gameVersionNames,
                releaseType: result.metadata.releaseType,
                manualRelease,
            };
            const receiptPath = path.join(temp, receiptName);
            fs.writeFileSync(receiptPath, JSON.stringify(receipt, null, 2) + '\n');
            try {
                gh(['release', 'upload', tag, receiptPath, '--repo', repository]);
            } catch (error) {
                throw new Error(`${entry.loader}: CurseForge file ${result.fileId} was uploaded, `
                    + `but saving ${receiptName} failed. ${pendingName} prevents an automatic duplicate. `
                    + error.message);
            }
            existingAssets.add(receiptName);
            gh(['release', 'delete-asset', tag, pendingName, '--repo', repository, '--yes']);
            existingAssets.delete(pendingName);
            console.log(`${entry.loader}: CurseForge file ${result.fileId}; receipt ${receiptName}`);
        }
    } finally {
        fs.rmSync(temp, { recursive: true, force: true });
    }

    if (manualRelease) {
        console.log('CurseForge files are marked for manual release after moderation.');
    }
}

main().catch(error => {
    console.error(error.message);
    process.exitCode = 1;
});
