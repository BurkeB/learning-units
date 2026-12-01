;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.editor.info
  "Unit metadata editor (title, tags, description) with validation and discard/save actions."
  (:require [bulma-uix.core :as b]
            [clojure.string :as str]
            [learning-units.editor.labels :as labels]
            [uix.core :as uix :refer [defui $]]))

(defn- unit->draft [unit]
  {:title (or (:title unit) "")
   :tags (->> (:tags unit)
              (remove #(or (nil? %) (str/blank? (str %))))
              (map str)
              vec)
   :description (or (:description unit) "")})

(defn default-render-icon
  "Default FontAwesome icon renderer for metadata form fields."
  [icon-key]
  (when-let [icon-cls (case icon-key
                        :title "fas fa-font"
                        nil)]
    ($ b/class-icon {:icon-class icon-cls})))

(defui unit-info-editor
  "Form for editing a unit's `:title`, `:tags`, and `:description`."
  [{:keys [unit tag-suggestions max-title-length validate-fn on-save on-discard
           render-icon labels lang]
    :or {max-title-length 64}
    :as props}]
  (let [[draft set-draft!] (uix/use-state #(unit->draft unit))
        [error set-error!] (uix/use-state nil)
        icon-fn (if (contains? props :render-icon) render-icon default-render-icon)
        unit-id (:id unit)
        unit-ref (uix/use-ref unit)]
    (reset! unit-ref unit)
    (uix/use-effect
     (fn []
       (set-draft! (unit->draft @unit-ref))
       (set-error! nil)
       js/undefined)
     [unit-id])
    (let [title-chars (- max-title-length (count (:title draft)))
          handle-save (fn [e]
                        (.preventDefault e)
                        (let [clean-tags (->> (:tags draft)
                                              (remove str/blank?)
                                              set)
                              candidate (merge unit
                                               {:title (:title draft)
                                                :tags clean-tags
                                                :description (:description draft)})
                              err (if validate-fn
                                    (validate-fn candidate)
                                    (when (str/blank? (:title candidate))
                                      (labels/label labels :title-required lang)))]
                          (if (and err (not (str/blank? (str err))))
                            (set-error! (str err))
                            (do
                              (set-error! nil)
                              (when on-save
                                (on-save candidate))))))]
      ($ :div.update-unit-editor
         (when (and error (not (str/blank? error)))
           ($ b/notification {:color :danger}
              ($ :p ($ :strong "ERROR"))
              (for [[idx line] (map-indexed vector (str/split-lines error))]
                ($ :p {:key idx} line))))
         ($ b/columns {:multiline? true}
            ($ b/column {:size 12}
               ($ b/field {:label (labels/label labels :title lang)
                           :help (labels/label labels :title-help lang title-chars)}
                  ($ b/control {:icon-left (when icon-fn (icon-fn :title))}
                     ($ b/input {:type "text"
                                 :value (:title draft)
                                 :maxLength max-title-length
                                 :on-value-change #(set-draft! (fn [d] (assoc d :title %)))}))))
            ($ b/column {:size 12}
               ($ b/field {:label (labels/label labels :tags lang)}
                  ($ b/tags-input {:value (:tags draft)
                                   :suggestions tag-suggestions
                                   :placeholder (labels/label labels :tags-placeholder lang)
                                   :on-change #(set-draft! (fn [d] (assoc d :tags (vec %))))})))
            ($ b/column {:size 12}
               ($ b/field {:label (labels/label labels :description lang)}
                  ($ b/textarea {:id "unit-description"
                                 :value (:description draft)
                                 :on-value-change #(set-draft! (fn [d] (assoc d :description %)))})))
            ($ b/column {:size 12}
               ($ b/level
                  ($ b/level-item
                     ($ b/button {:as :a
                                  :href "#"
                                  :color :primary
                                  :on-click (fn [e]
                                              (.preventDefault e)
                                              (when on-discard
                                                (on-discard)))}
                        (labels/label labels :discard lang)))
                  ($ b/level-item
                     ($ b/button {:as :a
                                  :href "#"
                                  :color :success
                                  :on-click handle-save}
                        (labels/label labels :save lang))))))))))
