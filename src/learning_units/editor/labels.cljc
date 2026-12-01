;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.editor.labels
  "Default bilingual UI labels (:de / :en) for the learning-units editor."
  (:require [clj-helper.i18n :as i18n]))

(def default-labels
  {:outline             {:i18n true :de "Gliederung" :en "Outline"}
   :add-page            {:i18n true :de "Element hinzufügen" :en "Add page"}
   :add-atom            {:i18n true :de "Atom hinzufügen" :en "Add atom"}
   :welcome-empty       {:i18n true
                         :de "Willkommen zu Ihrer neuen Lerneinheit. Fügen Sie links im Inhaltsverzeichnis einen ersten Eintrag hinzu."
                         :en "Welcome to your new learning unit. Add a first entry in the outline on the left."}
   :select-page-hint    {:i18n true
                         :de "Bitte wählen Sie eine Seite über das Menü \"Inhalt\"."
                         :en "Please select a page from the outline."}
   :confirm-delete-node {:i18n true
                         :de "Möchten Sie das Element %s %s und alle untergeordneten Elemente aus dem Inhaltsverzeichnis entfernen?"
                         :en "Remove %s %s and all nested items from the outline?"}
   :tab-info            {:i18n true :de "Allgemein Angaben" :en "General"}
   :tab-content         {:i18n true :de "Inhalt" :en "Content"}
   :tab-preview         {:i18n true :de "Vorschau" :en "Preview"}
   :title               {:i18n true :de "Titel" :en "Title"}
   :title-help          {:i18n true :de "Titel (%s Zeichen übrig)" :en "Title (%s characters remaining)"}
   :tags                {:i18n true :de "Tags" :en "Tags"}
   :tags-placeholder    {:i18n true :de "Mit Enter bestätigen" :en "Press Enter to add"}
   :description         {:i18n true :de "Beschreibung" :en "Description"}
   :discard             {:i18n true :de "Verwerfen" :en "Discard"}
   :save                {:i18n true :de "Bestätigen" :en "Save"}
   :title-required      {:i18n true :de "Bitte geben Sie einen Titel ein." :en "Please enter a title."}
   :no-page-editor      {:i18n true :de "Kein Seiten-Editor konfiguriert." :en "No page editor configured."}
   :no-page-preview     {:i18n true :de "Keine Seiten-Vorschau konfiguriert." :en "No page preview configured."}
   :move-node           {:i18n true :de "Verschieben" :en "Move"}
   :cancel-move         {:i18n true :de "Verschieben abbrechen" :en "Cancel move"}
   :delete-node         {:i18n true :de "Entfernen" :en "Delete"}
   :add-child           {:i18n true :de "Unterelement hinzufügen" :en "Add child"}
   :edit-node           {:i18n true :de "Bearbeiten" :en "Edit"}
   :preview-node        {:i18n true :de "Vorschau" :en "Preview"}})

(defn label
  "Resolves UI label `k` from `overrides` first, then `default-labels` for `lang` (default `:de`),
   optionally formatting `%s` placeholders with `args`."
  ([k] (label nil k :de))
  ([overrides k] (label overrides k :de))
  ([overrides k lang & args]
   (let [raw (or (get overrides k)
                 (when-let [entry (get default-labels k)]
                   (i18n/i18n-get entry (or lang :de)))
                 (name k))]
     (if (seq args)
       (apply i18n/format-str raw args)
       raw))))
