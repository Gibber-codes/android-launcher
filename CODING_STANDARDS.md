# Coding standards

Read by the reviewer (`matt-code-review`), not the builder. Made from the rules `CLAUDE.md` already states; `/retro` adds to it.
Checks that can be automatic live in `.github/workflows/`.

- **Domain words.** Names, comments and on-screen text use the words in `GLOSSARY.md`, not the words
  it lists under _Avoid_.
- **Two apps.** `:app` (the launcher) and `:phone` (People) build apart, each by its own workflow in
  `.github/workflows/`. A change to one doesn't reach into the other; what both need goes in a
  shared module, as updating does in `:updates`. The `modules` check in `check-docs.yml` makes sure
  each module's tests run and that People rebuilds when a module it uses changes.
- **Checks run on GitHub.** The job branch's build compiles and runs the unit tests
  (`app/src/test`, `phone/src/test`, `updates/src/test`); it is the only compile where `java` isn't on the PATH, so a
  change is checked there before merging.

## From the GWS-216 retro (2026-12-16)

- **Code that tries several sources in turn takes its reader as a parameter**, so a test can give a
  stand-in and check the order, the paging and when it gives up, not only the parsing. (GWS-216's
  first version tested how each page is read, but not that the API comes before the pages.)

## From the GWS-221, 223, 225 retro (2026-12-16)

- **One copy of a rule from several that differ.** Write down each copy's condition first. Keep the
  strictest edge, unless a caller needs the looser one; then give that edge a test. (GWS-225 turned
  `size == 1` into `size < 2`, and a screen with no number yet would have crashed.)
- **No forwarders left after a move.** Once logic moves to its new home, callers use it directly.
  Delete the old one-line function that only passes the call on.
- **A doc comment stays on its own declaration.** Add new code above the comment, not between the
  comment and the function it describes.
- **JSON text fields.** Read a field that may be `null` through a helper that checks `isNull` first.
  The unit tests use json-java, where `optString` on a null gives `""`; the phone's org.json gives
  `"null"`. A passing test doesn't cover that difference.
- **Test files.** Each test class sits in a file of its own name. `TestFilesTest` in each app checks this.

## From the GWS-212, 211 retro (2026-12-16)

- **A test checks what the code works out, not the text it builds.** A test that rebuilds the same
  template as the code (`"http://$ADDRESS:$PORT"` against a constant made the same way) can't fail;
  drop it. (GWS-212)
- **Code that reads an outside feed or page is tested on a copy of the real thing, in each form it
  comes in**, such as a feed's full links and a web page's links without the host. Where the card's plan
  assumed something about that source, the card's notes say it was checked against the live source. (GWS-211)
