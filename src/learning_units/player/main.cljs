;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.player.main
  "Main content area for the unit player, rendering active pages, complete/feedback
   views, optional header slot, and optional debug state inspector."
  (:require [bulma-uix.core :as b]
            [learning-units.model.player :as player-model]
            [learning-units.player.labels :as labels]
            [uix.core :as uix :refer [defui $]]))

(defui main-panel
  "Renders the currently active unit page, completion view, or feedback view."
  [{:keys [unit state render-page render-complete render-feedback render-header
           debug-toggle? labels lang]}]
  (let [[debug? set-debug!] (uix/use-state false)]
    ($ :div.unit
       (when render-header
         (render-header))
       (if-not unit
         ($ b/subtitle (labels/label labels :invalid-unit lang))
         (let [path (player-model/active-path unit state)
               page (player-model/active-page unit state)]
           ($ :div.row
              ($ :div.col.s12
                 (case path
                   :complete
                   (if render-complete
                     (render-complete state)
                     ($ :p (labels/label labels :complete-fallback lang)))

                   :feedback
                   (if render-feedback
                     (render-feedback state)
                     ($ :p (labels/label labels :feedback-fallback lang)))

                   ($ :div.container {:key (pr-str path)}
                      ($ :div.card-panel
                         (when page
                           (if render-page
                             (render-page page {:path path :unit unit :state state})
                             ($ b/notification {:color :danger}
                                (labels/label labels :no-page-renderer lang)))))))
                 (when debug-toggle?
                   (if debug?
                     ($ b/box {:class "mt-3"}
                        ($ b/button {:class "is-pulled-right"
                                     :on-click #(set-debug! false)}
                           ($ b/icon ($ b/class-icon {:icon-class "fas fa-times"})))
                        ($ b/subtitle {:size 5} "State:")
                        ($ :pre (pr-str state)))
                     ($ b/button {:style {:opacity 0.05}
                                  :aria-label "Toggle debug state"
                                  :on-click #(set-debug! true)}
                        ($ b/icon ($ b/class-icon {:icon-class "fas fa-bug"}))))))))))))
