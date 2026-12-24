#!/usr/bin/env node
/**
 * Leak gate for the public web/ site (AGENTS.md "Never" rules):
 * no personal device names, Git commit hashes, branch/PR names, or internal CI notes.
 * Fails (exit 1) when any forbidden marker is found.
 */
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const webRoot = join(dirname(fileURLToPath(import.meta.url)), "..");
const files = ["index.html", "styles.css", "app.js"];

const forbidden = [
  { name: "workspace/branch namespace", pattern: /arena\//i },
  { name: "repo owner handle", pattern: /saturogojo777/i },
  { name: "code hosting site", pattern: /github|gitlab|bitbucket/i },
  { name: "commit hash (full hex)", pattern: /\b[0-9a-f]{40}\b/i },
  { name: "commit hash (short hex7+)", pattern: /\b[0-9a-f]{7,12}\b/ },
  { name: "pull request reference", pattern: /pull request|\bPR\s*#?\d+/i },
  { name: "branch/merge workflow words", pattern: /\bbranch\b|\bmerged?\b/i },
  { name: "internal build notes", pattern: /gradle|\bCI\b|workflow|actions\//i },
  { name: "device identifiers", pattern: /\bpixel\s?\d|galaxy\s?s\d|sm-[a-z0-9]+/i }
];

let failures = 0;

for (const file of files) {
  const path = join(webRoot, file);
  const text = readFileSync(path, "utf8");
  for (const rule of forbidden) {
    const match = text.match(rule.pattern);
    if (match) {
      failures += 1;
      const line = text.slice(0, match.index).split("\n").length;
      console.error(`LEAK ${file}:${line} — ${rule.name}: "${match[0]}"`);
    }
  }
}

if (failures > 0) {
  console.error(`\n${failures} leak(s) found. The public site must stay clean.`);
  process.exit(1);
}

console.log("check-no-leaks: OK — no personal/internal markers in web/.");
