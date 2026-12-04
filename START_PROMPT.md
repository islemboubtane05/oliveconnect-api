# Prompt to paste in Antigravity (Step 0)

Read @OLIVECONNECT_AGENT_SPEC.md completely, and follow the workspace rules in .agent/rules/oliveconnect.md.
Inspect the existing code first and detect the real base package.
Execute ONLY Step 0 now (baseline, tracking, Atlas-ready mongo config, test guard).
A local .env exists at the repo root (git-ignored): load it only to run the app, never print its values or commit it. Before the first commit, make sure .env is in .gitignore.
Run ./mvnw test, commit with the message given in the spec, update PROGRESS.md,
then STOP and show me: the diff summary, test results, and the commit hash.
Do not start Step 1 until I approve.
