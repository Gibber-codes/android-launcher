# Coding standards

Read by the reviewer. Made from the rules `CLAUDE.md` already states; `/retro` adds to it.

- **Domain words.** Names, comments and on-screen text use the words in `GLOSSARY.md`, not the words
  it lists under _Avoid_.
- **Two apps.** `:app` (the launcher) and `:phone` (People) build apart, each by its own workflow in
  `.github/workflows/`. A change to one doesn't reach into the other.
- **Checks run on GitHub.** The job branch's build compiles and runs the unit tests
  (`app/src/test`, `phone/src/test`); it is the only compile where `java` isn't on the PATH, so a
  change is checked there before merging.
