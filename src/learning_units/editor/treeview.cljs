;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.editor.treeview
  "Generic UIx + bulma-uix hierarchical treeview with click-to-move/reparent support."
  (:require [bulma-uix.core :as b]
            [clj-helper.tree :as tree]
            [learning-units.editor.labels :as labels]
            [uix.core :as uix :refer [defui $]]))

(defn default-render-icon
  "Default FontAwesome icon renderer for treeview controls."
  [icon-key]
  (when-let [icon-cls (case icon-key
                        :move "fas fa-arrows-alt"
                        :cancel-move "fas fa-times"
                        :drop "far fa-plus-square"
                        nil)]
    ($ b/icon ($ b/class-icon {:icon-class icon-cls}))))

(defui ^:private drop-marker
  [{:keys [target-parent drop-index drag-selection set-drag-selection! on-move icon-fn]}]
  ($ :div {:style {:width "100%"}}
     ($ :a.button.treeview-drop-button
        {:href "#"
         :data-drop-path (pr-str target-parent)
         :data-drop-index drop-index
         :on-click (fn [e]
                     (.preventDefault e)
                     (let [{:keys [id path]} drag-selection]
                       (when on-move
                         (on-move {:node-id id
                                   :from-path path
                                   :to-parent-path target-parent
                                   :position drop-index}))
                       (set-drag-selection! nil)))}
        (when icon-fn (icon-fn :drop)))))

(defui ^:private tree-node
  [{:keys [node generation parent-path node-index id-key children-key
           render-title render-actions drag-selection set-drag-selection!
           on-move icon-fn labels lang]}]
  (let [node-id (get node id-key)
        children (get node children-key)
        node-path (conj (vec parent-path) node-id)
        invalid-target? (boolean
                         (and drag-selection
                              (tree/ancestor-path? (:path drag-selection) node-path)))
        selected-node? (boolean
                        (and drag-selection
                             (= (:path drag-selection) node-path)))
        drop-allowed? (boolean (and drag-selection (not invalid-target?)))]
    ($ :div.list-group-item
       {:class (str (when (>= generation 1) "tree-view-child-node")
                    (when invalid-target? " invalid-drop-target"))
        :data-id (str node-id)
        :draggable false}
       ($ :div.is-vcentered
          {:style {:margin "0px"
                   :marginTop "5px"
                   :paddingTop "5px"
                   :paddingBottom "5px"
                   :borderBottom "1px dashed gray"
                   :borderTop "1px dashed gray"}}
          ($ :div {:style {:padding "0px"}}
             (when render-title
               (render-title {:node node :path node-path})))
          ($ :div {:style {:paddingLeft "5px"}}
             ($ :div.is-flex
                ($ :span.lxevel-item
                   (when (and (not drag-selection) render-actions)
                     (render-actions {:node node :path node-path})))
                ($ :span.lexvel-item
                   (if drag-selection
                     (when selected-node?
                       ($ :a.handle.btn-small.btn-treeview
                          {:href "#"
                           :aria-label (labels/label labels :cancel-move lang)
                           :style {:paddingTop "5px"}
                           :on-click (fn [e]
                                       (.preventDefault e)
                                       (set-drag-selection! nil))}
                          (when icon-fn (icon-fn :cancel-move))))
                     ($ :a.btn-treeview
                        {:href "#"
                         :aria-label (labels/label labels :move-node lang)
                         :on-click (fn [e]
                                     (.preventDefault e)
                                     (set-drag-selection! {:id node-id
                                                           :path node-path
                                                           :idx node-index}))}
                        (when icon-fn (icon-fn :move)))))))
          (when (or (pos? (count children)) drag-selection)
            ($ :div.column.is-12.list-group.nested-sortable
               {:data-path (pr-str node-path)
                :style {:marginLeft "10px"
                        :paddingLeft "15px"
                        :minHeight "15px"
                        :borderLeftStyle "solid"
                        :borderLeftWidth "2px"}}
               (when drop-allowed?
                 ($ drop-marker {:target-parent node-path
                                 :drop-index 0
                                 :drag-selection drag-selection
                                 :set-drag-selection! set-drag-selection!
                                 :on-move on-move
                                 :icon-fn icon-fn}))
               (when (pos? (count children))
                 (for [[idx child] (map-indexed vector children)
                       :let [child-id (get child id-key)
                             drop-index (if (and drag-selection
                                                 (= (vec (pop (:path drag-selection))) node-path)
                                                 (<= (:idx drag-selection) idx))
                                          idx
                                          (inc idx))]]
                   ($ :div {:key (str idx "-" (pr-str child-id))}
                      ($ tree-node {:node child
                                    :generation (inc generation)
                                    :parent-path node-path
                                    :node-index idx
                                    :id-key id-key
                                    :children-key children-key
                                    :render-title render-title
                                    :render-actions render-actions
                                    :drag-selection drag-selection
                                    :set-drag-selection! set-drag-selection!
                                    :on-move on-move
                                    :icon-fn icon-fn
                                    :labels labels
                                    :lang lang})
                      (when drop-allowed?
                        ($ drop-marker {:target-parent node-path
                                        :drop-index drop-index
                                        :drag-selection drag-selection
                                        :set-drag-selection! set-drag-selection!
                                        :on-move on-move
                                        :icon-fn icon-fn})))))))))))

(defui treeview
  "Hierarchical editable tree component with click-to-move/reparent drop markers."
  [{:keys [id tree-data id-key children-key render-title render-actions
           on-move render-icon labels lang]
    :or {id "treeview" id-key :id children-key :children}
    :as props}]
  (let [[drag-selection set-drag-selection!] (uix/use-state nil)
        icon-fn (if (contains? props :render-icon) render-icon default-render-icon)]
    ($ :div.list-group.nested-sortable {:id id :data-path "[]"}
       (when drag-selection
         ($ drop-marker {:target-parent []
                         :drop-index 0
                         :drag-selection drag-selection
                         :set-drag-selection! set-drag-selection!
                         :on-move on-move
                         :icon-fn icon-fn}))
       (for [[idx node] (map-indexed vector tree-data)
             :let [node-id (get node id-key)
                   drop-index (if (and drag-selection
                                       (= (vec (pop (:path drag-selection))) [])
                                       (<= (:idx drag-selection) idx))
                                idx
                                (inc idx))]]
         ($ :div {:key (str idx "-" (pr-str node-id))}
            ($ tree-node {:node node
                          :generation 0
                          :parent-path []
                          :node-index idx
                          :id-key id-key
                          :children-key children-key
                          :render-title render-title
                          :render-actions render-actions
                          :drag-selection drag-selection
                          :set-drag-selection! set-drag-selection!
                          :on-move on-move
                          :icon-fn icon-fn
                          :labels labels
                          :lang lang})
            (when drag-selection
              ($ drop-marker {:target-parent []
                              :drop-index drop-index
                              :drag-selection drag-selection
                              :set-drag-selection! set-drag-selection!
                              :on-move on-move
                              :icon-fn icon-fn})))))))
