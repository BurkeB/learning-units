;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.player.navtree
  "Hierarchical navigation tree and action buttons for the unit player."
  (:require [bulma-uix.core :as b]
            [clj-helper.tree :as tree]
            [learning-units.player.labels :as labels]
            [uix.core :as uix :refer [defui $]]))

(defn default-render-icon
  "Default FontAwesome icon renderer compatible with Bulma 0.9 & 1.0."
  [icon-key]
  (when-let [icon-cls (case icon-key
                        :evaluate "fas fa-flag-checkered"
                        :feedback "far fa-comment-alt"
                        :close "far fa-window-close"
                        nil)]
    ($ b/icon
       ($ b/class-icon {:icon-class icon-cls}))))

(defui tree-list
  "Recursive Bulma `.menu-list` for a unit `:sequence`."
  [{:keys [nodes active-path remaining-path prefix-path minimal? on-select]}]
  (let [rpath (if (some? remaining-path) remaining-path active-path)
        prefix (vec (or prefix-path []))]
    ($ b/menu-list {:class (if minimal? "unit-tree-minimal" "unit-tree")}
       (for [node nodes
             :let [new-path (conj prefix (:id node))
                   part? (tree/id=? (first rpath) (:id node))
                   active? (and (= (count active-path) (count new-path))
                                (tree/ancestor-path? new-path active-path))
                   title (if minimal? "█" (:title node))
                   children (:children node)
                   sub-menu (when (seq children)
                              ($ tree-list {:nodes children
                                            :active-path active-path
                                            :remaining-path (rest rpath)
                                            :prefix-path new-path
                                            :minimal? minimal?
                                            :on-select on-select}))]]
         ($ b/menu-item
            {:key (pr-str new-path)
             :as :a
             :class (str "sidenav-close "
                         (cond
                           active? "blue-text"
                           part? "blue-text text-lighten-2"
                           :else "grey-text text-darken-3"))
             :active? active?
             :style {:cursor "pointer"}
             :on-click (fn [e]
                         (.preventDefault e)
                         (when on-select
                           (on-select new-path)))
             :sub-menu sub-menu}
            (if (or part? active?)
              ($ :b title)
              title))))))

(defui navigation-tree
  "Sidebar/drawer navigation menu with unit table of contents and action buttons."
  [{:keys [unit active-path minimal? labels lang
           on-select-path on-item-click on-check on-close close-href
           show-evaluate? show-feedback? show-close? render-icon]
    :as props}]
  (let [seq-path (if (sequential? active-path) active-path [])
        eval? (if (contains? props :show-evaluate?) show-evaluate? (boolean on-check))
        fb? (if (contains? props :show-feedback?) show-feedback? false)
        close? (if (contains? props :show-close?) show-close? (boolean (or on-close close-href)))
        icon-fn (if (contains? props :render-icon) render-icon default-render-icon)]
    ($ b/menu {:class "px-3 py-3"}
       ($ :div.unit-sidenav-content
          ($ b/menu-label ($ :b (labels/label labels :content-heading lang)))
          ($ tree-list {:nodes (:sequence unit)
                        :active-path seq-path
                        :minimal? minimal?
                        :on-select (fn [new-path]
                                     (when on-item-click (on-item-click new-path))
                                     (when on-select-path (on-select-path new-path)))}))
       (when (or eval? fb? close?)
         ($ :div.unit-sidenav-actions
            ($ b/menu-label ($ :b (labels/label labels :actions-heading lang)))
            (when eval?
              ($ b/button
                 {:as :a
                  :color :success
                  :fullwidth? true
                  :class "sidenav-close mb-2"
                  :on-click (fn [e]
                              (.preventDefault e)
                              (when on-item-click (on-item-click :complete))
                              (when on-check (on-check)))}
                 (when icon-fn (icon-fn :evaluate))
                 (when-not minimal?
                   ($ :span (labels/label labels :evaluate lang)))))
            (when fb?
              ($ b/button
                 {:as :a
                  :color :info
                  :fullwidth? true
                  :class "sidenav-close mb-2"
                  :on-click (fn [e]
                              (.preventDefault e)
                              (when on-item-click (on-item-click :feedback))
                              (when on-select-path (on-select-path :feedback)))}
                 (when icon-fn (icon-fn :feedback))
                 (when-not minimal?
                   ($ :span (labels/label labels :feedback lang)))))
            (when close?
              ($ b/button
                 (cond-> {:as :a
                          :fullwidth? true
                          :class "sidenav-close"
                          :on-click (fn [_]
                                      (when on-item-click (on-item-click :cancel))
                                      (when on-close (on-close)))}
                   close-href (assoc :href close-href))
                 (when icon-fn (icon-fn :close))
                 (when-not minimal?
                   ($ :span (labels/label labels :close lang))))))))))
