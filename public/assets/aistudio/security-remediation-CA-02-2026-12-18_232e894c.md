# VetLink CA-02 dependency remediation — 18 December 2026

## Outcome

The four production advisory instances named in CA-02 are no longer present in the production dependency graph. `pnpm audit --prod --json` now exits successfully with zero advisories. CA-02 is **resolved for its four specified production instances**. The broader, unfiltered audit still reports development/toolchain advisories, which were not remediated in this phase.

No database was accessed. No deployment or commit was made. Work remained inside `/home/ubuntu/vetlink`, and unrelated dirty changes were preserved. No PA-01 or other remediation was started.

## Investigation findings

Before the changes, `pnpm audit --prod --json` reported four affected package instances across three advisories:

| Dependency path | Before | After | Advisory and impact |
|---|---:|---:|---|
| `streamdown > react-markdown > mdast-util-to-hast` | 13.2.0 | 13.2.2 | GHSA-4fh9-h7wg-q85m / CVE-2025-66400. Character references could inject extra unprefixed classes into rendered code markup. Patched from 13.2.1. |
| `streamdown > mermaid > uuid` | 11.1.0 | 11.1.1 | GHSA-w5hq-g745-h8pq / CVE-2026-41907. UUID v3/v5/v6 buffer writes lacked bounds validation. Patched from 11.1.1. |
| `streamdown > katex` | 0.16.25 | 0.18.2 | GHSA-238p-pmpm-9mq7 / CVE-2026-103923. Inherited settings could bypass KaTeX trust restrictions in the presence of prototype pollution. Patched from 0.18.2. |
| `streamdown > mermaid > katex` | 0.16.47 | 0.18.2 | Same KaTeX advisory. |

`streamdown` was a direct production dependency. `pnpm why` confirmed these were transitive production dependencies through Streamdown’s Markdown, math, and Mermaid stack.

The user-content path is real. `client/src/components/AIChatBox.tsx` passes assistant message content to `<Streamdown>`. `client/src/pages/ComponentShowcase.tsx` also places the submitted chat text inside its displayed demo response, which is then rendered as Markdown. Markdown, math expressions, and Mermaid diagram blocks can therefore contain user-influenced content. Streamdown 1.6.11 adds `rehype-sanitize` to its dependency set. Streamdown’s Mermaid renderer inserts generated SVG through `dangerouslySetInnerHTML`; diagram generation remains an input surface, so the Markdown sanitizer should not be taken as proof of separate diagram isolation.

## Remediation applied

- Updated the declared Streamdown range in `package.json` from `^1.4.0` to `^1.6.11`. This stays within Streamdown major version 1 and adds its sanitization dependency.
- Added targeted pnpm workspace overrides in `pnpm-workspace.yaml`:
  - `mdast-util-to-hast: 13.2.2`
  - `uuid: 11.1.1`
  - `katex: 0.18.2`
- Regenerated and installed using pnpm. `pnpm-lock.yaml` now records only patched instances for these three packages. `pnpm why` confirms all relevant paths resolve to the patched versions.
- Added `server/markdownRendering.test.ts` with focused checks against class injection in fenced code, active attributes/raw scripts, and unsafe JavaScript links in untrusted KaTeX expressions.

The lockfile changed by 350 lines (229 additions and 127 removals). Most movement is the Streamdown 1.6.11 dependency subtree, including added sanitization/CJK support packages and updated `rehype-harden`. The old `react-markdown` path was removed. The pre-existing `tailwindcss>nanoid: 3.3.7` workspace override remains unchanged.

`package.json` already had unrelated user work (`predev: pnpm db:migrate`) before this phase. That entry was preserved; the only CA-02 manifest change is the Streamdown version range.

## Verification results

| Check | Result |
|---|---|
| Baseline `pnpm audit --prod --json` | **Failed as expected before remediation:** 2 low and 2 moderate advisory instances. |
| Final `pnpm audit --prod --json` | **PASS:** exit code 0; 0 info, low, moderate, high, or critical advisories. |
| Final unfiltered `pnpm audit --json` | **Findings remain outside CA-02:** 70 advisory records across development/tooling paths (1 low, 24 moderate, 44 high, 1 critical). Paths are through packages such as pnpm, Tailwind tooling, Vite/Babel, PostCSS, and tar. No finding path included Streamdown, KaTeX, uuid, or mdast-util-to-hast. The unfiltered audit was not captured before the change, so the exact before/after delta for those development advisories is unknown. |
| Markdown/math regressions | **PASS:** 3/3 tests in `server/markdownRendering.test.ts`. |
| Full Vitest suite | **PASS:** 8 test files, 121 tests passed, run with `manus-webdev-test run --empty-db --setup 'pnpm db:migrate' -- pnpm test`. |
| Isolated direct HTTP security audit | **PASS:** all assertions passed using isolated empty DB, migrated test server, and test auth roles. No shared/production DB used. |
| `pnpm check` | **PASS:** `tsc --noEmit`. |
| `pnpm build` | **PASS:** client and server bundles built. Existing Vite notices remain for the platform config script and large client chunk. |

## Compatibility and remaining risks

The Streamdown upgrade stays within major version 1, and the existing `<Streamdown>{message.content}</Streamdown>` usage passes TypeScript checks, the production build, and the Markdown/math regressions.

The KaTeX security fix requires 0.18.2, which is outside the `^0.16` ranges declared by the current Streamdown, Mermaid, and rehype-katex packages. The workspace override is therefore a deliberate transitive compatibility override, not a version admitted by those parents’ declared ranges. The exercised math render and build passed. KaTeX 0.18 also prefixes internal CSS classes, a documented breaking styling change; visual rendering across browsers was not tested in this run. This is the main compatibility risk to validate in browser Preview before release.

The post-change all-dependencies audit reports development/toolchain advisories. They were not remediated because CA-02 targets the four production instances and prohibits unrelated remediation. Since a full audit baseline was not recorded before editing, this phase cannot establish whether every non-production advisory was already present or whether any changed in the lockfile update. Production audit is clear for the requested scope.

## Final status

**CA-02: Fully resolved for the four requested production advisory instances.** The production audit reports zero remaining findings for the audited dependency graph. Browser visual validation of KaTeX’s prefixed CSS classes and work on separate development/toolchain advisories remain outside this phase.

No PA-01 or other remediation was started. The work stops here pending approval.