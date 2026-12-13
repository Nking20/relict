\# AGENTS.md



This is a Minecraft NeoForge 1.21.1 mod project.



\## Environment

\- Java 21

\- Gradle wrapper

\- Windows

\- Project path: C:\\Users\\潘迈杰\\Desktop\\relict



\## Hard rules

\- Do not run runClient unless I explicitly ask.

\- Do not run long-running commands.

\- Prefer checking with: gradlew compileJava

\- Before editing, first inspect the current diff and explain the plan.

\- No fixed per-turn file-count limit. Modify as many related files as the requested task needs; keep changes scoped and list planned files before editing.

\- Do not rewrite unrelated systems.

\- Do not assume previous Codex changes are correct.

\- If stuck or waiting for network/tool output, stop and report instead of silently working.



## Git commits and pushes

These rules apply to Relict and its pages in the Tidal Research Wiki.

- Create a Git commit only when the user explicitly requests one. Keep routine changes in the working tree.
- Push every commit created at the user's request to the corresponding remote branch in the same task. Report any push failure.

## Update log

- For every completed content or code update, append an entry to `RELICT_UPDATE_LOG.md` with the local date and time (Asia/Shanghai) and a summary of the changes.
- Increment the update log's version by 1 each time. Keep the mod's own version unchanged unless the user separately requests a version bump.

\## Current situation

The previous Codex session froze while working.

Before continuing, inspect the current git diff and summarize what changed.

Do not edit files first.

