# learning-units

Framework-agnostic Clojure/ClojureScript (`cljc`) learning unit model and [UIx](https://github.com/pitch-io/uix) + [bulma-uix](https://github.com/BurkeB/bulma-uix) learning unit player.

Designed with **zero dependency on legacy component libraries** (`leukipp.components`, Reagent, or `re-frame`): all content renderers and exercise lifecycle hooks (`build`, `prepare`, `check`) are injected via callbacks and option maps. Compatible with both **Bulma 0.9 / React 18** and **Bulma 1.0 / React 19**.

---

## Features

- **Pure `.cljc` Model (`learning-units.model.*`):**
  - `learning-units.model.path`: sequence path lookup, atom preparation, and unit page/atom resolution (`follow-path`, `prepare-atom`, `parse-unit-path`).
  - `learning-units.model.unit`: unit read helpers, navigation path helpers (`get-first-page-path`, `get-next-path`, `get-previous-path`, `get-parent-path`, `get-deeper-path`), and pure unit sequence/page mutations (`new-page`, `add-page-node`, `add-atom-node`, `move-sequence-node`, `save-page`, etc.).
  - `learning-units.model.player`: player state helpers (`active-path`, `active-page`, `has-previous?`, `has-next?`, `has-parent?`, `has-child?`).
  - `learning-units.model.session`: decoupled session lifecycle and exercise checking (`create-session`, `prepare-session`, `update-exercise`, `check-exercise`, `check-exercises`, `check-exercise-answer`).
- **UIx + `bulma-uix` Player (`learning-units.player.*`):**
  - `learning-units.player.core/unit-player`: responsive layout with sticky desktop sidebar (`#unit-sidenav`), mobile navbar drawer, main content container, optional completion/feedback/footer slots, and optional debug state viewer.
  - `learning-units.player.labels`: configurable `:de` / `:en` UI labels via `clj-helper.i18n`.
- **UIx + `bulma-uix` Editor (`learning-units.editor.*`):**
  - `learning-units.editor.core/unit-editor`: tabbed unit editor combining metadata (`unit-info-editor`), outline + page editing (`unit-content-editor`), optional interactive live preview (`unit-player`), and pluggable `:extra-tabs`.
  - `learning-units.editor.treeview` & `learning-units.editor.unit-tree`: hierarchical sequence outline editor with inline rename, add/remove, edit/preview selection, and click-to-move/reparent with cycle guards.
  - `learning-units.editor.labels`: configurable `:de` / `:en` editor labels via `clj-helper.i18n`.

---

## Installation

### `deps.edn`

```clojure
{:deps {de.bburke/learning-units {:mvn/version "0.1.0"}}}
```

For local development, install into `~/.m2` with:

```bash
clojure -T:build install
```

### Leiningen (`project.clj`)

```clojure
[de.bburke/learning-units "0.1.0"]
```

---

## Development & Verification

```bash
npm install
npm run copy-bulma-css

# Run JVM (.cljc model) and CLJS (React/JSDOM player) tests
npm test

# Start standalone showcase dev server (http://localhost:8081)
npm run dev

# Build production showcase bundle
npm run build:showcase
```

---

## Origin & Attribution

The unit data model, path/session logic, and player architecture in this library were forked and extracted from the **Leukipp** learning platform developed at **FH Münster** under the Eclipse Public License 2.0 (EPL-2.0), and refactored into an independent, component-library-agnostic module by Bruno Burke.

## Usage Notice

Originally developed as part of an experimental research project at FH Münster (2020–2026), this library is now independently maintained and developed further by Bruno Burke.

The software is provided in its current state "as is". Any deployment, hosting, or production use is undertaken entirely at your own risk. Neither the developers nor FH Münster assume any warranty or liability for the stability, security, correctness, or fitness of the software for any particular purpose.

For detailed legal terms and disclaimers, please refer to the accompanying Eclipse Public License 2.0 (EPL-2.0).

## Copyright and License

Copyright © 2026 Bruno Burke  
Copyright © 2020-2026 FH Münster and contributors  

Distributed under the [Eclipse Public License - v 2.0](https://www.eclipse.org/legal/epl-2.0/).
