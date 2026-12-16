# Coding standards

Read by the reviewer (`matt-code-review`), not the builder. Each line is a judgement call that no
automatic check can make; checks that can be automatic live in `.github/workflows/`.

- **A test checks what the code works out, not the text it builds.** A test that rebuilds the same
  template as the code (`"http://$ADDRESS:$PORT"` against a constant made the same way) can't fail;
  drop it. (GWS-212)
- **Code that reads an outside feed or page is tested on a copy of the real thing, in each form it
  comes in**, such as a feed's full links and a web page's links without the host. Where the card's plan
  assumed something about that source, the card's notes say it was checked against the live source. (GWS-211)
