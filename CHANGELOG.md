# Changelog

All notable changes to **learning-units** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [0.1.0] - 2026-12-01

### Added
- Initial extraction and refactoring of the learning unit model and player from Leukipp (`lernmeister`) into `de.bburke/learning-units` under EPL-2.0.
- Pure `.cljc` unit model namespaces (`learning-units.model.path`, `learning-units.model.unit`, `learning-units.model.player`, `learning-units.model.session`) backed by `clj-helper.tree` with injected exercise hooks.
- UIx + `bulma-uix` player components (`learning-units.player.core`, `main`, `sidenav`, `mobilenav`, `navtree`, `labels`) compatible with both Bulma 0.9 / React 18 and Bulma 1.0 / React 19.
- UIx + `bulma-uix` unit editor components (`learning-units.editor.core`, `content`, `info`, `unit_tree`, `treeview`, `labels`) with live preview tab, pluggable `:extra-tabs`, and `unit-editor.css`.
- Standalone showcase and JVM + JSDOM/React Testing Library test suite.
