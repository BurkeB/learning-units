;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.showcase
  "Standalone showcase demonstrating both `learning-units.player.core/unit-player`
   and `learning-units.editor.core/unit-editor`."
  (:require [bulma-uix.core :as b]
            [learning-units.editor.core :refer [unit-editor]]
            [learning-units.player.core :refer [unit-player]]
            [uix.core :as uix :refer [defui $]]
            [uix.dom :as uix-dom]))

(defonce ^:private root-atom (atom nil))

(def sample-unit
  {:id "demo-unit-1"
   :title "Modular Learning Units"
   :tags #{"uix" "bulma"}
   :description "Standalone unit showcase supporting both player and editor."
   :sequence [{:id "intro"
               :title "1. Overview"
               :type :page-reference
               :reference-id "p-intro"
               :children [{:id "arch"
                           :title "1.1 Architecture"
                           :type :page-reference
                           :reference-id "p-arch"}]}
              {:id "summary"
               :title "2. Summary"
               :type :page-reference
               :reference-id "p-summary"}]
   :data {:pages {"p-intro" {:title "1. Overview"
                             :text "This player runs standalone with Bulma + UIx and zero legacy dependencies."}
                  "p-arch" {:title "1.1 Architecture"
                            :text "Pure .cljc models in learning-units.model.* paired with callback-driven UIx views."}
                  "p-summary" {:title "2. Summary"
                               :text "Ready for both Leukipp (React 18 / Bulma 0.9) and LASKI (React 19 / Bulma 1.0)."}}}})

(defui app []
  (let [[mode set-mode!] (uix/use-state :player)
        [unit set-unit!] (uix/use-state sample-unit)
        [player-state set-player-state!] (uix/use-state {})]
    ($ b/section
       ($ b/level {:class "mb-4"}
          ($ b/level-left
             ($ b/level-item ($ b/title {:size 4} (:title unit))))
          ($ b/level-right
             ($ b/level-item
                ($ b/buttons {:addons? true}
                   ($ b/button {:color (when (= mode :player) :primary)
                                :on-click #(set-mode! :player)}
                      "Player")
                   ($ b/button {:color (when (= mode :editor) :primary)
                                :on-click #(set-mode! :editor)}
                      "Editor")))))
       (if (= mode :player)
         ($ unit-player
            {:unit unit
             :state player-state
             :debug-toggle? true
             :on-state-change set-player-state!
             :on-check #(set-player-state! (fn [s] (assoc s :active-path :complete)))
             :render-page (fn [page _]
                            ($ b/content
                               ($ b/title {:size 4} (:title page))
                               ($ :p (:text page))))
             :render-complete (fn [_]
                                ($ b/notification {:color :success}
                                   "Unit evaluated!"))
             :render-feedback (fn [_]
                                ($ b/notification {:color :info}
                                   "Feedback placeholder."))
             :render-footer (fn [u]
                              ($ :p (str "Unit: " (:title u))))})
         ($ unit-editor
            {:unit unit
             :lang :en
             :on-unit-change set-unit!
             :show-live-preview? true
             :preview-props {:render-page (fn [page _]
                                            ($ b/content
                                               ($ b/title {:size 4} (:title page))
                                               ($ :p (:text page))))}
             :render-page-editor (fn [{:keys [page on-change]}]
                                   ($ :div
                                      ($ b/field {:label "Page text"}
                                         ($ b/textarea {:value (or (:text page) "")
                                                        :on-value-change #(on-change (assoc page :text %))}))))
             :render-page-preview (fn [{:keys [page]}]
                                    ($ b/content
                                       ($ b/title {:size 4} (:title page))
                                       ($ :p (:text page))))})))))

(defn render []
  (when-let [root @root-atom]
    (uix-dom/render-root ($ app) root)))

(defn ^:export init []
  (when-let [el (.getElementById js/document "app")]
    (reset! root-atom (uix-dom/create-root el))
    (render)))
