# App icon sources

The launcher icon is "Boo": a friendly ghost with an @ on its belly, on the
app's blue (`#2E5E9E`). It was option A of six concepts.

- `gen.py` draws all six concepts as SVGs on Android's 108 × 108 adaptive-icon
  grid, each with a monochrome (themed-icon) layer, plus a preview sheet. Run
  `python3 design/icon/gen.py` to write them to `design/icon/out/`.
- `make_launcher.py` turns concept A into the app's vector drawables,
  `ic_launcher_foreground.xml` and `ic_launcher_monochrome.xml`, and renders
  them back to `design/icon/out/launcher-check.png` to check them:

  ```sh
  python3 design/icon/make_launcher.py app/src/main/res/drawable
  ```

Both need `pip install cairosvg pillow`. The background layer,
`ic_launcher_background.xml`, is a plain colour and is edited by hand.

The `@` is the Material Icons "alternate_email" glyph (Apache 2.0).
