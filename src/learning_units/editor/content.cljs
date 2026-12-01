;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.editor.content
  "Split-pane unit outline and page editor/preview component.
   Works either purely via `:on-unit-change` or with granular host callbacks."
  (:require [bulma-uix.core :as b]
            [clj-helper.tree :as tree]
            [learning-units.editor.labels :as labels]
            [learning-units.editor.unit-tree :as utree]
            [learning-units.model.path :as upath]
            [learning-units.model.unit :as munit]
            [uix.core :as uix :refer [defui $]]))

(defn default-render-icon
  "Default FontAwesome icon renderer for content editor toolbar buttons."
  [icon-key]
  (case icon-key
    :add ($ b/icon ($ b/class-icon {:icon-class "fas fa-plus"}))
    (utree/default-render-icon icon-key)))

(defui unit-content-editor
  "Outline tree on the left, selected page editor or preview on the right."
  [{:keys [unit selected-path view-mode on-select-path on-view-mode-change
           on-unit-change on-add-page on-add-atom on-edit-atom
           on-rename-node on-remove-node on-move-node on-save-page
           render-page-editor render-page-preview confirm-fn render-icon
           labels lang]
    :as props}]
  (let [[local-path set-local-path!] (uix/use-state nil)
        [local-mode set-local-mode!] (uix/use-state :edit)
        controlled-path? (contains? props :selected-path)
        controlled-mode? (contains? props :view-mode)
        cur-path (if controlled-path? selected-path local-path)
        cur-mode (if controlled-mode? (or view-mode :edit) local-mode)
        set-path! (fn [p]
                    (when-not controlled-path? (set-local-path! p))
                    (when on-select-path (on-select-path p)))
        set-mode! (fn [m]
                    (when-not controlled-mode? (set-local-mode! m))
                    (when on-view-mode-change (on-view-mode-change m)))
        icon-fn (if (contains? props :render-icon) render-icon default-render-icon)
        seq-tree (:sequence unit)
        selected-node (when (seq cur-path)
                        (upath/follow-path seq-tree cur-path))
        selected-page-id (:reference-id selected-node)
        selected-page (when selected-page-id
                        (get-in unit [:data :pages selected-page-id]))
        handle-add-page (fn [parent-path]
                          (if on-add-page
                            (on-add-page parent-path)
                            (when on-unit-change
                              (let [{updated :unit} (munit/add-page-node unit parent-path)]
                                (on-unit-change updated)))))
        handle-rename (fn [path title]
                        (if on-rename-node
                          (on-rename-node path title)
                          (when on-unit-change
                            (on-unit-change (munit/rename-sequence-node unit path title)))))
        handle-remove (fn [path]
                        (when (and (seq cur-path) (tree/ancestor-path? path cur-path))
                          (set-path! nil))
                        (if on-remove-node
                          (on-remove-node path)
                          (when on-unit-change
                            (on-unit-change (munit/remove-sequence-node unit path)))))
        handle-move (fn [{:keys [from-path to-parent-path position] :as move-info}]
                      (if on-move-node
                        (on-move-node move-info)
                        (when on-unit-change
                          (on-unit-change
                           (munit/move-sequence-node unit from-path to-parent-path
                                                     {:position position})))))
        handle-save-page (fn [page-id updated-page]
                           (if on-save-page
                             (on-save-page page-id updated-page)
                             (when on-unit-change
                               (on-unit-change (munit/save-page unit page-id updated-page)))))]
    ($ :div.is-flex.is-fullwidth
       ($ :div {:style {:flexBasis "min-content"}}
          ($ b/card
             ($ b/card-header
                ($ b/card-header-title (labels/label labels :outline lang)))
             ($ b/card-content
                ($ :div.content
                   ($ :div.buttons
                      ($ b/button
                         {:as :a
                          :href "#"
                          :on-click (fn [e]
                                      (.preventDefault e)
                                      (set-path! nil)
                                      (handle-add-page nil))}
                         (when icon-fn (icon-fn :add))
                         ($ :span (labels/label labels :add-page lang)))
                      (when on-add-atom
                        ($ b/button
                           {:as :a
                            :href "#"
                            :on-click (fn [e]
                                        (.preventDefault e)
                                        (on-add-atom cur-path))}
                           (when icon-fn (icon-fn :add))
                           ($ :span (labels/label labels :add-atom lang)))))
                   ($ utree/unit-tree
                      {:sequence seq-tree
                       :selected-path cur-path
                       :view-mode cur-mode
                       :on-select (fn [{:keys [path view-mode]}]
                                    (set-mode! view-mode)
                                    (set-path! path))
                       :on-rename handle-rename
                       :on-add-child (fn [parent-path]
                                       (set-path! parent-path)
                                       (handle-add-page parent-path))
                       :on-remove handle-remove
                       :on-move handle-move
                       :on-edit-atom (fn [atom-info]
                                       (set-path! (:path atom-info))
                                       (when on-edit-atom
                                         (on-edit-atom atom-info)))
                       :confirm-fn confirm-fn
                       :render-icon icon-fn
                       :labels labels
                       :lang lang})))))
       ($ :div {:style {:paddingLeft "0.5rem" :flexGrow 1}}
          (cond
            (empty? seq-tree)
            ($ b/box
               ($ :p ($ :strong (labels/label labels :welcome-empty lang))))

            (nil? selected-page-id)
            ($ b/box
               ($ :p (labels/label labels :select-page-hint lang)))

            :else
            ($ b/box {:key (str selected-page-id "-" (name cur-mode))}
               (case cur-mode
                 :edit
                 (if render-page-editor
                   (render-page-editor {:unit unit
                                        :page selected-page
                                        :page-id selected-page-id
                                        :path cur-path
                                        :on-change #(handle-save-page selected-page-id %)})
                   ($ b/notification {:color :warning}
                      (labels/label labels :no-page-editor lang)))

                 :preview
                 (if render-page-preview
                   (render-page-preview {:unit unit
                                         :page selected-page
                                         :page-id selected-page-id
                                         :path cur-path})
                   ($ b/notification {:color :warning}
                      (labels/label labels :no-page-preview lang)))

                 ($ b/notification {:color :danger}
                    "Invalid view mode"))))))))
