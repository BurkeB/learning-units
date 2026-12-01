;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.editor.unit-tree
  "Unit sequence outline tree with inline renaming, child addition, deletion,
   edit/preview switching, and drag/click-to-move reordering."
  (:require [bulma-uix.core :as b]
            [learning-units.editor.labels :as labels]
            [learning-units.editor.treeview :as tv]
            [learning-units.model.path :as upath]
            [uix.core :as uix :refer [defui $]]))

(defn default-render-icon
  "Default FontAwesome icon renderer for unit tree items and actions."
  [icon-key]
  (case icon-key
    :atom ($ b/class-icon {:icon-class "fas fa-atom"})
    :page ($ b/class-icon {:icon-class "fas fa-file-alt"})
    :delete ($ b/icon ($ b/class-icon {:icon-class "fas fa-trash"}))
    :add ($ b/icon ($ b/class-icon {:icon-class "fas fa-plus"}))
    :edit ($ b/icon ($ b/class-icon {:icon-class "far fa-edit"}))
    :preview ($ b/icon ($ b/class-icon {:icon-class "far fa-play-circle"}))
    (tv/default-render-icon icon-key)))

(defui unit-tree
  "Renders an editable unit `:sequence` outline tree."
  [{:keys [sequence selected-path view-mode on-select on-rename on-add-child
           on-remove on-move on-edit-atom confirm-fn render-icon labels lang]
    :as props}]
  (let [icon-fn (if (contains? props :render-icon) render-icon default-render-icon)
        page-node? (fn [node]
                     (or (upath/page? node)
                         (upath/referenced-page? node)))]
    ($ tv/treeview
       {:tree-data sequence
        :on-move on-move
        :render-icon icon-fn
        :labels labels
        :lang lang
        :render-title
        (fn [{:keys [node path]}]
          (let [type-icon (when icon-fn
                            (cond
                              (upath/atom-ref? node) (icon-fn :atom)
                              (page-node? node) (icon-fn :page)
                              :else nil))]
            ($ b/field {:style {:marginTop "0px" :marginBottom "0px"}}
               ($ b/control {:icon-left type-icon}
                  ($ b/input
                     {:type "text"
                      :value (or (:title node) "")
                      :style {:marginTop "0px" :marginBottom "0px"}
                      :on-select (fn [_]
                                   (when (and (page-node? node) on-select)
                                     (on-select {:path path
                                                 :page-id (:reference-id node)
                                                 :view-mode :edit})))
                      :on-value-change (fn [v]
                                         (when on-rename
                                           (on-rename path v)))})))))
        :render-actions
        (fn [{:keys [node path]}]
          ($ :div
             ($ :a.left.btn-treeview
                {:href "#"
                 :aria-label (labels/label labels :delete-node lang)
                 :on-click (fn [e]
                             (.preventDefault e)
                             (let [msg (labels/label labels :confirm-delete-node lang
                                                     (or (:title node) "")
                                                     (pr-str path))
                                   ok? (if confirm-fn
                                         (confirm-fn msg)
                                         (if (exists? js/confirm)
                                           (js/confirm msg)
                                           true))]
                               (when (and ok? on-remove)
                                 (on-remove path))))}
                (when icon-fn (icon-fn :delete)))
             ($ :a.left.btn-treeview
                {:href "#"
                 :aria-label (labels/label labels :add-child lang)
                 :on-click (fn [e]
                             (.preventDefault e)
                             (when on-add-child
                               (on-add-child path)))}
                (when icon-fn (icon-fn :add)))
             (cond
               (upath/atom-ref? node)
               ($ :a.left.btn-treeview
                  {:href "#"
                   :aria-label (labels/label labels :edit-node lang)
                   :on-click (fn [e]
                               (.preventDefault e)
                               (when on-edit-atom
                                 (on-edit-atom {:node node
                                                :path path
                                                :atom-id (:atom-id node)})))}
                  (when icon-fn (icon-fn :edit)))

               (page-node? node)
               ($ :<>
                  (let [editing-this? (and (= selected-path path) (= view-mode :edit))
                        previewing-this? (and (= selected-path path) (= view-mode :preview))]
                    ($ :<>
                       ($ :a.left.btn-treeview
                          (cond-> {:aria-label (labels/label labels :edit-node lang)}
                            editing-this? (assoc :disabled true
                                                 :aria-disabled true
                                                 :style {:pointerEvents "none" :opacity 0.5})
                            (not editing-this?)
                            (assoc :href "#"
                                   :on-click (fn [e]
                                               (.preventDefault e)
                                               (when on-select
                                                 (on-select {:path path
                                                             :page-id (:reference-id node)
                                                             :view-mode :edit})))))
                          (when icon-fn (icon-fn :edit)))
                       ($ :a.left.btn-treeview
                          (cond-> {:aria-label (labels/label labels :preview-node lang)}
                            previewing-this? (assoc :disabled true
                                                    :aria-disabled true
                                                    :style {:pointerEvents "none" :opacity 0.5})
                            (not previewing-this?)
                            (assoc :href "#"
                                   :on-click (fn [e]
                                               (.preventDefault e)
                                               (when on-select
                                                 (on-select {:path path
                                                             :page-id (:reference-id node)
                                                             :view-mode :preview})))))
                          (when icon-fn (icon-fn :preview))))))

               :else
               ($ :p "ERROR"))))})))
