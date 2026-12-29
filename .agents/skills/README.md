# Tomafier development skills

These project-local skills live under `.agents/skills/`.
Load only the skill relevant to the task.
Project policy in [AGENTS.md](../../AGENTS.md) takes precedence over generic vendor advice.

| Skill | Source | When to load |
| --- | --- | --- |
| [android-cli](android-cli/SKILL.md) | Google | Android documentation, device/UI inspection, SDK and emulator tooling |
| [edge-to-edge](edge-to-edge/SKILL.md) | Google | System bars, safe areas, keyboard/IME insets |
| [jetpack-compose-performance](jetpack-compose-performance/SKILL.md) | Google | Measured Compose performance problems and results-list optimization |
| [android-intent-security](android-intent-security/SKILL.md) | Google | Exported components and incoming Share Sheet intents; not WebView/network security |
| [android-profiler](android-profiler/SKILL.md) | Google | Perfetto, jank, CPU, memory, and leak investigations |
| [tomafier-verify](tomafier-verify/SKILL.md) | Project | Formatting, build/verification gate, and failure triage |
| [tomafier-device-smoke](tomafier-device-smoke/SKILL.md) | Project | Safe, artifact-specific device checks and reporting |

## Official skill maintenance

Installed with Android CLI using `--agent=common --project=.`. To reproduce installation
from the repository root:

```sh
for skill in android-cli edge-to-edge jetpack-compose-performance android-intent-security android-profiler; do
  android skills add "$skill" --agent=common --project=.
done
```

To update, replace `add` with `update` in the loop, then review the diff.
Keep both flags: they avoid global changes and duplicate skill installations.
Do not use `add --all`; most catalog entries are unrelated to this app.

The five Google skills come from [android/skills](https://github.com/android/skills),
installed through the [official Android CLI](https://developer.android.com/tools/agents/android-cli).
They retain upstream authorship metadata and supporting resources. A copy of the upstream
Apache 2.0 `LICENSE.txt` accompanies each official skill because the CLI installation does
not include it. Leave vendor instructions unchanged; preserve licenses during updates.
Keep Tomafier-specific policy and exceptions in AGENTS.md and the custom runbooks.

Some vendor examples target APIs newer than this project's pinned Kotlin/Compose/SDK
versions. Check availability before applying them; do not migrate frameworks or change
build pins just to follow a recipe. Installing these instructions adds no app dependency.
