# Gibber Launcher

- Domain words: `GLOSSARY.md`. What each screen does and how a build reaches the phone: `README.md`.
- Two apps: `:app` (the launcher) and `:phone` (People), each built by its own workflow in `.github/workflows/`. Both use `:updates`, the updater they share, so both workflows watch it.
- A job is one SilkBoards card (GWS board): a worktree at `.claude/worktrees/<card key>`, on a branch `GWS-<n>-<slug>` cut from `main`.
- Checks run on GitHub: push the job branch and read its build, which compiles and runs the unit tests. Where `java` isn't on the PATH, that build is the only compile.
- Before merging, review the branch with `matt-code-review` against its card.
- Merging into `main` (`--no-ff`, in card order) and pushing `main` are Gabriel's word: every push to `main` posts a release the phone's Update button installs, unless the pushed head commit's message (the merge's) holds `[no release]`.
- Before asking to push `main`, run `git fetch` and `git log origin/main..main`: every commit it lists ships with the push, so name them all when asking (GWS-258 pushed GWS-216's unpushed merges unasked).
