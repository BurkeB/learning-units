;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.model.player
  "Player state navigation and active-page resolution."
  (:require [clj-helper.tree :as tree]
            [learning-units.model.path :as upath]
            [learning-units.model.unit :as munit]))

(defn active-path
  "Returns `:active-path` from `state`, or falls back to the first page path of `unit`."
  [unit state]
  (or (:active-path state)
      (munit/get-first-page-path unit)))

(defn has-previous?
  "Returns true if the active path has a previous sibling in `unit`'s sequence."
  [{:keys [sequence]} state]
  (let [path (:active-path state)]
    (if (sequential? path)
      (tree/has-prev-sibling? sequence path)
      (boolean (last sequence)))))

(defn has-parent?
  "Returns true if the active path has a parent node in `unit`'s sequence."
  [{:keys [sequence]} state]
  (let [path (:active-path state)]
    (if (sequential? path)
      (tree/has-parent? sequence path)
      false)))

(defn has-child?
  "Returns true if the active path has at least one child node in `unit`'s sequence."
  [{:keys [sequence]} state]
  (let [path (:active-path state)]
    (if (sequential? path)
      (tree/has-children? sequence path)
      false)))

(defn has-next?
  "Returns true if the active path has a next sibling in `unit`'s sequence."
  [{:keys [sequence]} state]
  (let [path (:active-path state)]
    (if (sequential? path)
      (tree/has-next-sibling? sequence path)
      false)))

(defn active-page
  "Resolves the currently active page or special view (`:complete` / `:feedback`)
   for `unit` and `state`."
  [unit state]
  (let [path (active-path unit state)
        default-path (munit/get-first-page-path unit)]
    (if (or (= path :complete)
            (= path :feedback))
      path
      (if (sequential? path)
        (or (upath/parse-unit-path unit path)
            (upath/parse-unit-path unit default-path))
        (upath/parse-unit-path unit default-path)))))
