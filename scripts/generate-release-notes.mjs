import { execSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';

const gradlePath = path.resolve('app/build.gradle.kts');
const gradleContent = fs.readFileSync(gradlePath, 'utf8');

const versionNameMatch = gradleContent.match(/versionName\s*=\s*"([^"]+)"/);
const versionCodeMatch = gradleContent.match(/versionCode\s*=\s*(\d+)/);

const version = versionNameMatch ? versionNameMatch[1] : '1.0';
const versionCode = versionCodeMatch ? versionCodeMatch[1] : '1';

let previousTag = '';
try {
  previousTag = execSync('git describe --tags --abbrev=0 HEAD^', { encoding: 'utf8', stdio: ['pipe', 'pipe', 'ignore'] }).trim();
} catch {
  previousTag = '';
}

const commitRange = previousTag ? `${previousTag}..HEAD` : 'HEAD~20..HEAD';
let rawCommits = '';
try {
  rawCommits = execSync(`git log ${commitRange} --pretty=format:"- %s (%h)"`, {
    encoding: 'utf8',
    stdio: ['pipe', 'pipe', 'ignore'],
  }).trim();
} catch {
  try {
    rawCommits = execSync('git log -n 15 --pretty=format:"- %s (%h)"', { encoding: 'utf8' }).trim();
  } catch {
    rawCommits = '- Rilis awal aplikasi MotoLog';
  }
}

const changelogPath = path.resolve('CHANGELOG.md');
let changelogSection = '';
if (fs.existsSync(changelogPath)) {
  const fullChangelog = fs.readFileSync(changelogPath, 'utf8');
  const escapedVer = version.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
  const sectionRegex = new RegExp(`## \\[${escapedVer}\\][\\s\\S]*?(?=\\n## \\[|$)`);
  const match = fullChangelog.match(sectionRegex);
  if (match) {
    changelogSection = match[0].trim();
  }
}

const releaseNotes = [
  `# MotoLog v${version} (Build ${versionCode})`,
  '',
  '## What\'s New',
  changelogSection || `Pembaruan MotoLog versi ${version} dengan peningkatan stabilitas dan performa.`,
  '',
  `## Changelog${previousTag ? ` (sejak ${previousTag})` : ''}`,
  rawCommits || '- Pembaruan internal',
  '',
  '---',
  'Diunduh dan dipasang langsung melalui fitur Auto-Update di dalam aplikasi **MotoLog**.',
].join('\n');

fs.writeFileSync(path.resolve('release_notes.md'), releaseNotes, 'utf8');

const githubOutput = process.env.GITHUB_OUTPUT;
if (githubOutput) {
  fs.appendFileSync(githubOutput, `version=${version}\nversion_code=${versionCode}\n`, 'utf8');
}

console.log(`Generated release_notes.md for MotoLog v${version} (build ${versionCode})`);
