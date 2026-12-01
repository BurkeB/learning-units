;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.player.labels
  "Default bilingual UI labels (:de / :en) for the learning-units player."
  (:require [clj-helper.i18n :as i18n]))

(def default-labels
  {:content-heading   {:i18n true :de "Inhalt:" :en "Contents:"}
   :actions-heading   {:i18n true :de "Aktionen:" :en "Actions:"}
   :evaluate          {:i18n true :de "Auswerten" :en "Evaluate"}
   :feedback          {:i18n true :de "Feedback" :en "Feedback"}
   :close             {:i18n true :de "Beenden" :en "Exit"}
   :toc               {:i18n true :de "Inhaltsverzeichnis" :en "Table of Contents"}
   :invalid-unit      {:i18n true :de "Ungültige Lerneinheit" :en "Invalid unit"}
   :no-page-renderer  {:i18n true :de "Kein Seiten-Renderer verfügbar." :en "No page renderer available."}
   :complete-fallback {:i18n true :de "Abgeschlossen" :en "Completed"}
   :feedback-fallback {:i18n true :de "Feedback" :en "Feedback"}})

(defn label
  "Resolves UI label `k` from `overrides` first, then `default-labels` for `lang` (default `:de`)."
  ([k] (label nil k :de))
  ([overrides k] (label overrides k :de))
  ([overrides k lang]
   (or (get overrides k)
       (when-let [entry (get default-labels k)]
         (i18n/i18n-get entry (or lang :de)))
       (name k))))
