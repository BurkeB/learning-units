;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.player.core
  "Top-level UIx unit-player component."
  (:require [bulma-uix.core :as b]
            [learning-units.player.main :refer [main-panel]]
            [learning-units.player.mobilenav :refer [mobilenav]]
            [learning-units.player.sidenav :refer [sidenav]]
            [uix.core :as uix :refer [defui $]]))

(defui unit-player
  "Responsive learning unit player with desktop sidebar (`#unit-sidenav`), mobile navbar,
   injected page/complete/feedback/header/footer renderers, and optional i18n `:labels`."
  [{:keys [unit state render-footer] :as props}]
  (let [nav-props (cond-> props
                    (not (contains? props :show-feedback?))
                    (assoc :show-feedback? (boolean (:render-feedback props)))

                    (not (contains? props :show-evaluate?))
                    (assoc :show-evaluate? (boolean (:on-check props)))

                    (not (contains? props :show-close?))
                    (assoc :show-close? (boolean (or (:on-close props) (:close-href props)))))]
    ($ :div.unit-player
       ($ mobilenav nav-props)
       ($ b/columns
          ($ b/column {:class "is-hidden-mobile is-fixed-top"
                       :style {:flexGrow 0}}
             ($ :div {:style {:position "sticky"
                              :left 0
                              :top 0}}
                ($ b/card
                   ($ sidenav nav-props))))
          ($ b/column
             ($ :div.unit-content
                ($ b/box
                   ($ main-panel props)))
             (when render-footer
               ($ b/footer {:style {:opacity 0.75}}
                  (render-footer unit))))))))
