;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.player.mobilenav
  "Mobile collapsible navbar drawer for the unit navigation tree."
  (:require [bulma-uix.core :as b]
            [learning-units.model.player :as player-model]
            [learning-units.player.labels :as labels]
            [learning-units.player.navtree :refer [navigation-tree]]
            [uix.core :as uix :refer [defui $]]))

(defui mobilenav
  "Mobile fixed-top navbar drawer (`is-hidden-tablet`) for navigating a learning unit."
  [{:keys [unit state on-state-change labels lang]
    :as props}]
  (let [[open? set-open!] (uix/use-state false)
        path (player-model/active-path unit state)]
    ($ b/navbar {:fixed :top
                 :class "is-hidden-tablet"
                 :menu-open? open?
                 :on-menu-open-change set-open!}
       ($ b/navbar-brand
          ($ b/navbar-item {:as :a
                            :active? open?
                            :on-click (fn [e]
                                        (.preventDefault e)
                                        (set-open! not))}
             ($ :span (labels/label labels :toc lang)))
          ($ b/navbar-burger
             ($ :span {:aria-hidden true})
             ($ :span {:aria-hidden true})
             ($ :span {:aria-hidden true})))
       ($ b/navbar-menu
          ($ b/navbar-start {:class "is-hidden-tablet"}
             ($ navigation-tree
                (assoc props
                       :active-path path
                       :on-item-click (fn [_] (set-open! false))
                       :on-select-path (fn [next-path]
                                         (when on-state-change
                                           (on-state-change (assoc (or state {}) :active-path next-path)))))))))))
