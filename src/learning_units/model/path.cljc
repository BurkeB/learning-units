;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.model.path
  "Sequence path resolution and page/atom extraction for learning units."
  (:require [clj-helper.tree :as tree]))

(defn page?
  "Returns true if the sequence element directly represents a page."
  [element]
  (= (some-> element :type keyword) :page))

(defn referenced-page?
  "Returns true if the sequence element references a page in `[:data :pages]`."
  [element]
  (= (some-> element :type keyword) :page-reference))

(defn atom-ref?
  "Returns true if the sequence element references an atom."
  [element]
  (let [t (some-> element :type keyword)]
    (or (and (:atom-id element) (not (page? element)))
        (= t :atom-reference)
        (= t :atom))))

(defn follow-path
  "Follows an ID path inside a unit `:sequence` tree and returns the matching node, or nil."
  [children path]
  (tree/get-node children path))

(defn prepare-atom
  "Prepares an atom document for display. Exercise atoms are returned as-is;
   other atom types are unwrapped from `:core` with `:type` preserved."
  [atom-doc]
  (when atom-doc
    (case (:type atom-doc)
      :exercise atom-doc
      (-> (:core atom-doc)
          (assoc :type (:type atom-doc))))))

(defn parse-unit-path
  "Resolves `path` in `unit`'s `:sequence` and returns the corresponding page or prepared atom."
  [unit path]
  (when-let [element (follow-path (:sequence unit) path)]
    (cond
      (page? element)
      (get-in unit [:data :pages (:reference-id element)])

      (referenced-page? element)
      (merge (get-in unit [:data :pages (:reference-id element)]) {:type :page})

      (atom-ref? element)
      (prepare-atom (get-in unit [:data :atoms (:atom-id element)]))

      :else nil)))
