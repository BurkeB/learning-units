;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.player.sidenav
  "Desktop sidebar wrapper for the unit navigation tree."
  (:require [learning-units.model.player :as player-model]
            [learning-units.player.navtree :refer [navigation-tree]]
            [uix.core :as uix :refer [defui $]]))

(defui sidenav
  "Desktop sidebar containing the unit navigation tree."
  [{:keys [id unit state on-state-change]
    :or {id "unit-sidenav"}
    :as props}]
  (let [path (player-model/active-path unit state)]
    ($ :div {:id id}
       ($ navigation-tree
          (assoc props
                 :active-path path
                 :on-select-path (fn [next-path]
                                   (when on-state-change
                                     (on-state-change (assoc (or state {}) :active-path next-path)))))))))
