;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.editor.core
  "Top-level tabbed UIx unit editor shell with optional Live Preview and pluggable extra tabs."
  (:require [bulma-uix.core :as b]
            [learning-units.editor.content :as content]
            [learning-units.editor.info :as info]
            [learning-units.editor.labels :as labels]
            [learning-units.player.core :as player]
            [uix.core :as uix :refer [defui $]]))

(defui ^:private live-preview-tab
  [{:keys [unit preview-props lang]}]
  (let [[player-state set-player-state!] (uix/use-state {})]
    ($ player/unit-player
       (merge {:lang lang}
              preview-props
              {:unit unit
               :state player-state
               :on-state-change set-player-state!}))))

(defui unit-editor
  "Tabbed learning unit editor combining metadata (`main`), outline + page editing (`content`),
   optional interactive live preview (`preview`), and any host-supplied `:extra-tabs`."
  [{:keys [unit active-tab default-active-tab on-tab-change
           extra-tabs show-live-preview? preview-props
           render-info-tab render-content-tab
           on-unit-change on-save-info on-discard-info
           labels lang]
    :or {default-active-tab "main"}
    :as props}]
  (let [info-content (if render-info-tab
                       (render-info-tab unit)
                       ($ b/box
                          ($ info/unit-info-editor
                             (assoc props
                                    :on-save (or on-save-info
                                                 (when on-unit-change
                                                   (fn [updated] (on-unit-change updated))))
                                    :on-discard on-discard-info))))
        content-body (if render-content-tab
                       (render-content-tab unit)
                       ($ content/unit-content-editor props))
        base-items [{:id "main"
                     :label (labels/label labels :tab-info lang)
                     :content info-content}
                    {:id "content"
                     :label (labels/label labels :tab-content lang)
                     :content content-body}]
        with-preview (if show-live-preview?
                       (conj base-items
                             {:id "preview"
                              :label (labels/label labels :tab-preview lang)
                              :content ($ live-preview-tab
                                          {:unit unit
                                           :preview-props preview-props
                                           :lang lang})})
                       base-items)
        items (into with-preview extra-tabs)]
    ($ :div.section.is-fullwidth
       ($ b/tab-panels
          (cond-> {:items items
                   :default-active-tab default-active-tab}
            (contains? props :active-tab) (assoc :active-tab active-tab)
            on-tab-change (assoc :on-tab-change on-tab-change))))))
