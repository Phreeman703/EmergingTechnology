'use strict';

const fs = require('fs');
const os = require('os');
const path = require('path');
const { spawnSync } = require('child_process');

const token = required('MODRINTH_API_TOKEN');
const projectId = required('MODRINTH_PROJECT_ID');
const tag = required('RELEASE_TAG');
const version = required('VERSION');
const repository = required('GITHUB_REPOSITORY');
const ghCommand = process.env.GH_COMMAND || 'gh';
const ghScript = process.env.GH_SCRIPT;
const dist = process.env.DIST_DIR || 'dist';
const apiBase = process.env.MODRINTH_API_BASE || 'https://api.modrinth.com/v2';
const gameVersion = process.env.MODRINTH_GAME_VERSION || '26.2';
const status = process.env.MODRINTH_STATUS || 'draft';
const updateExisting = process.env.MODRINTH_UPDATE_EXISTING === 'true';

const jeiDependency = { project_id: 'u6dRKJwZ', dependency_type: 'optional' };
const reiDependency = { project_id: 'nfn13YXA', dependency_type: 'optional' };
const fabricApiDependency = { project_id: 'P7dR8mSH', dependency_type: 'required' };
const energyDependency = { file_name: 'energy-5.0.0.jar', dependency_type: 'required' };

if (tag !== `v${version}`) throw new Error(`Tag ${tag} does not match version ${version}`);
if (!['draft', 'listed', 'unlisted'].includes(status)) {
    throw new Error(`Unsupported MODRINTH_STATUS: ${status}`);
}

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

async function upload(loader, jar, dependencies) {
    const metadata = {
        name: `Emerging Technology ${version} (${loader.name})`,
        version_number: version,
        changelog: `[GitHub Release ${tag}](https://github.com/${repository}/releases/tag/${tag})`,
        dependencies,
        game_versions: [gameVersion],
        version_type: releaseType(),
        loaders: [loader.id],
        featured: true,
        status,
        project_id: projectId,
        file_parts: ['file'],
        primary_file: 'file',
        environment: 'client_and_server',
    };
    const form = new FormData();
    form.append('data', JSON.stringify(metadata));
    form.append('file', new Blob([fs.readFileSync(jar)], { type: 'application/java-archive' }), path.basename(jar));

    const response = await fetch(`${apiBase}/version`, {
        method: 'POST',
        headers: {
            Authorization: token,
            'User-Agent': 'EmergingTechnology-GitHubActions',
        },
        body: form,
    });
    const text = await response.text();
    if (!response.ok) {
        const error = new Error(`Modrinth ${loader.name} upload failed (${response.status}): ${text}`);
        error.httpStatus = response.status;
        throw error;
    }
    let result;
    try {
        result = JSON.parse(text);
    } catch {
        throw new Error(`Modrinth ${loader.name} returned invalid JSON: ${text}`);
    }
    if (typeof result.id !== 'string' || result.id.length === 0) {
        throw new Error(`Modrinth ${loader.name} response has no valid version id: ${text}`);
    }
    return { versionId: result.id, metadata };
}

async function updateExistingVersion(temp, tag, receiptName, versionStatus) {
    const existingDir = path.join(temp, `${receiptName}-existing`);
    gh(['release', 'download', tag, '--pattern', receiptName, '--repo', repository, '--dir', existingDir]);
    const receiptPath = path.join(existingDir, receiptName);
    const receipt = JSON.parse(fs.readFileSync(receiptPath, 'utf8'));
    if (receipt.status === versionStatus) {
        console.log(`${receiptName}: status already ${versionStatus}, skipping`);
        return;
    }

    const response = await fetch(`${apiBase}/version/${receipt.versionId}`, {
        method: 'PATCH',
        headers: {
            Authorization: token,
            'Content-Type': 'application/json',
            'User-Agent': 'EmergingTechnology-GitHubActions',
        },
        body: JSON.stringify({status: versionStatus}),
    });
    const text = await response.text();
    if (!response.ok) {
        throw new Error(`${receiptName}: status update failed (${response.status}): ${text}`);
    }

    receipt.status = versionStatus;
    const updatedPath = path.join(temp, receiptName);
    fs.writeFileSync(updatedPath, JSON.stringify(receipt, null, 2) + '\n');
    gh(['release', 'upload', tag, updatedPath, '--repo', repository, '--clobber']);
    console.log(`${receiptName}: status updated to ${versionStatus}`);
}

async function main() {
    const existingAssetsText = gh([
        'release', 'view', tag, '--repo', repository,
        '--json', 'assets', '--jq', '.assets[].name',
    ]);
    const existingAssets = new Set(existingAssetsText.split(/\r?\n/).filter(Boolean));
    const temp = fs.mkdtempSync(path.join(os.tmpdir(), 'et-modrinth-'));

    try {
        for (const entry of [
            { platform: 'forge', loader: { id: 'forge', name: 'Forge' }, dependencies: [] },
            {
                platform: 'neoforge',
                loader: { id: 'neoforge', name: 'NeoForge' },
                dependencies: [jeiDependency, reiDependency],
            },
            {
                platform: 'fabric',
                loader: { id: 'fabric', name: 'Fabric' },
                dependencies: [fabricApiDependency, energyDependency, jeiDependency, reiDependency],
            },
        ]) {
            const receiptName = `modrinth-${entry.platform}-${version}.json`;
            if (existingAssets.has(receiptName)) {
                if (updateExisting) {
                    await updateExistingVersion(temp, tag, receiptName, status);
                } else {
                    console.log(`${entry.loader.name}: receipt ${receiptName} already exists, skipping`);
                }
                continue;
            }
            const pendingName = `${receiptName}.pending`;
            if (existingAssets.has(pendingName)) {
                throw new Error(`${entry.loader.name}: ${pendingName} indicates an interrupted upload. `
                    + 'Check the Modrinth project before retrying.');
            }

            const jarName = `emergingtechnology-${entry.platform}-${version}.jar`;
            const jar = path.join(dist, jarName);
            if (!fs.existsSync(jar)) throw new Error(`Missing ${entry.loader.name} JAR: ${jar}`);
            const pendingPath = path.join(temp, pendingName);
            fs.writeFileSync(pendingPath, JSON.stringify({
                status: 'uploading', platform: entry.platform, version, jar: jarName,
            }, null, 2) + '\n');
            gh(['release', 'upload', tag, pendingPath, '--repo', repository]);
            existingAssets.add(pendingName);

            let result;
            try {
                result = await upload(entry.loader, jar, entry.dependencies);
            } catch (error) {
                if (error.httpStatus) {
                    gh(['release', 'delete-asset', tag, pendingName, '--repo', repository, '--yes']);
                    existingAssets.delete(pendingName);
                }
                throw error;
            }
            console.log(`${entry.loader.name}: received Modrinth version ${result.versionId}; saving receipt`);
            const receipt = {
                projectId,
                versionId: result.versionId,
                platform: entry.platform,
                loader: entry.loader.name,
                version,
                jar: jarName,
                gameVersions: result.metadata.game_versions,
                releaseType: result.metadata.version_type,
                status: result.metadata.status,
                dependencies: result.metadata.dependencies,
            };
            const receiptPath = path.join(temp, receiptName);
            fs.writeFileSync(receiptPath, JSON.stringify(receipt, null, 2) + '\n');
            try {
                gh(['release', 'upload', tag, receiptPath, '--repo', repository]);
            } catch (error) {
                throw new Error(`${entry.loader.name}: Modrinth version ${result.versionId} was uploaded, `
                    + `but saving ${receiptName} failed. ${pendingName} prevents an automatic duplicate. `
                    + error.message);
            }
            existingAssets.add(receiptName);
            gh(['release', 'delete-asset', tag, pendingName, '--repo', repository, '--yes']);
            existingAssets.delete(pendingName);
            console.log(`${entry.loader.name}: Modrinth version ${result.versionId}; receipt ${receiptName}`);
        }
    } finally {
        fs.rmSync(temp, { recursive: true, force: true });
    }

    console.log(`Modrinth uploads completed with status: ${status}`);
}

main().catch(error => {
    console.error(error.message);
    process.exitCode = 1;
});
