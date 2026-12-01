;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.model.unit
  "Pure cross-platform helpers for reading, navigating, and mutating learning units."
  (:require [clj-helper.string :as shelper]
            [clj-helper.tree :as tree]
            [clojure.set :refer [union]]))

;; ---------------------------------------------------------------------------
;; Read helpers
;; ---------------------------------------------------------------------------

(defn get-pages
  "Returns the map of pages stored under `[:data :pages]`."
  [unit]
  (get-in unit [:data :pages]))

(defn get-exercise
  "Returns the exercise stored under `[:exercises id]`."
  [unit id]
  (get-in unit [:exercises id]))

(defn get-page-exercises
  "Returns a map `{id element}` for inline `:exercise` elements on `page`."
  [page]
  (into {}
        (comp (filter #(and (= (some-> % :type keyword) :exercise) (:id %)))
              (map (juxt :id identity)))
        (:elements page)))

(defn get-unit-exercises
  "Returns a sequence of all `:exercise` atoms in `atoms` plus inline exercises
   across all pages of `unit`."
  [unit atoms]
  (let [inline-exercises (apply merge (map get-page-exercises (vals (get-pages unit))))]
    (concat (filter #(= (:type %) :exercise) (vals atoms))
            (vals inline-exercises))))

(defn get-first-page-path
  "Returns the single-element path to the first root entry in `:sequence`,
   or `nil` if the unit sequence is empty."
  [unit]
  (when-let [id (-> unit :sequence first :id)]
    [id]))

(defn get-next-path
  "Returns the next sibling path after `path` (defaulting to the first page path)."
  [unit path]
  (let [path (or path (get-first-page-path unit))]
    (tree/next-sibling-path (:sequence unit) path)))

(defn get-previous-path
  "Returns the previous sibling path before `path` (defaulting to the first page path)."
  [unit path]
  (let [path (or path (get-first-page-path unit))]
    (tree/prev-sibling-path (:sequence unit) path)))

(defn get-parent-path
  "Returns the parent path of `path` (defaulting to the first page path)."
  [unit path]
  (let [path (or path (get-first-page-path unit))]
    (tree/parent-path path)))

(defn get-deeper-path
  "Returns the first child path of `path` (defaulting to the first page path)."
  [unit path]
  (let [path (or path (get-first-page-path unit))]
    (tree/first-child-path (:sequence unit) path)))

(defn collect-sequence-atoms
  "Returns a nested structure of `[:atom-id children-atoms]` for `sequence`."
  [sequence]
  (map (juxt :atom-id (comp collect-sequence-atoms :children)) sequence))

(defn get-page-elements
  "Returns all content elements on `page` across legacy and current keys."
  [page]
  (concat (get-in page [:elements])
          (get-in page [:content])
          (get-in page [:content-elements])))

(defn collect-page-atoms
  "Returns the set of `:atom-id` values referenced directly on `page`."
  [page]
  (into #{}
        (keep #(when (= (:type %) :atom)
                 (:atom-id %)))
        (get-page-elements page)))

(defn get-atom-ids
  "Returns the set of all atom IDs referenced by pages in `unit`.
   Optionally accepts `{:related-atoms-fn (fn [page] #{...})}` to inspect nested
   content elements such as inline exercises."
  ([unit] (get-atom-ids unit nil))
  ([unit {:keys [related-atoms-fn]}]
   (let [page-atoms-fn (or related-atoms-fn collect-page-atoms)]
     (apply union (map page-atoms-fn (vals (get-pages unit)))))))

;; ---------------------------------------------------------------------------
;; Pure unit mutations
;; ---------------------------------------------------------------------------

(defn new-page
  "Creates a new empty page map with a unique ID."
  ([] (new-page nil))
  ([{:keys [id title tags elements]
     :or {title "" tags #{} elements []}}]
   {:id (or id (shelper/get-unique-id "p"))
    :tags tags
    :title title
    :elements elements}))

(defn add-sequence-node
  "Inserts `node` into `unit`'s `:sequence` under `parent-path` (or root when nil/empty).
   Supports optional `:position` in `opts`."
  ([unit parent-path node] (add-sequence-node unit parent-path node nil))
  ([unit parent-path node opts]
   (update unit :sequence tree/insert-node parent-path node opts)))

(defn add-page-node
  "Creates a new page (or uses `page`), stores it in `[:data :pages]`, and inserts a
   corresponding `:page-reference` node under `parent-path`.
   Returns `{:unit updated-unit :page page :node node}`."
  ([unit parent-path] (add-page-node unit parent-path (new-page)))
  ([unit parent-path page]
   (let [page (if (:id page) page (assoc page :id (shelper/get-unique-id "p")))
         page-id (:id page)
         node {:id (shelper/get-unique-id (str page-id "-"))
               :title (:title page "")
               :type :page-reference
               :reference-id page-id}
         updated-unit (-> unit
                          (add-sequence-node parent-path node)
                          (assoc-in [:data :pages page-id] page))]
     {:unit updated-unit
      :page page
      :node node})))

(defn add-atom-node
  "Inserts an `:atom-reference` node for `atom-summary` (`{:id :title}`) under `parent-path`."
  ([unit parent-path atom-summary] (add-atom-node unit parent-path atom-summary nil))
  ([unit parent-path atom-summary opts]
   (let [atom-id (:id atom-summary)
         node {:id (shelper/get-unique-id (str atom-id "-"))
               :title (:title atom-summary "")
               :type :atom-reference
               :atom-id atom-id}]
     (add-sequence-node unit parent-path node opts))))

(defn update-sequence-node
  "Applies `f` to the sequence node at `path`."
  [unit path f]
  (update unit :sequence tree/update-node path f))

(defn rename-sequence-node
  "Sets `:title` of the sequence node at `path`."
  [unit path title]
  (update-sequence-node unit path #(assoc % :title title)))

(defn remove-sequence-node
  "Removes the sequence node at `path` from `unit`'s `:sequence`."
  [unit path]
  (update unit :sequence tree/remove-node path))

(defn move-sequence-node
  "Moves the sequence node at `from-path` to `target-parent-path` (with optional `:position` in `opts`)."
  ([unit from-path target-parent-path]
   (move-sequence-node unit from-path target-parent-path nil))
  ([unit from-path target-parent-path opts]
   (update unit :sequence tree/move-node from-path target-parent-path opts)))

(defn save-page
  "Saves `page` under `[:data :pages page-id]` with `:type :page`."
  [unit page-id page]
  (assoc-in unit [:data :pages page-id] (assoc page :type :page)))
