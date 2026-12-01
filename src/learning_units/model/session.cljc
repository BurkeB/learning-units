;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.model.session
  "Decoupled unit-session lifecycle and exercise checking.
   Exercise-specific operations (`:build-exercise`, `:prepare-exercise`,
   `:check-exercise`) are injected via an options map."
  (:require [clj-helper.string :as shelper]
            [learning-units.model.unit :as munit]))

(defn build-exercise
  "Builds an `:exercise` item using `:build-exercise` from `opts` (default `identity`),
   attaching `:built true` and `:scaffold-hash`."
  ([exercise] (build-exercise exercise nil))
  ([exercise {:keys [build-exercise] :or {build-exercise identity}}]
   (if (= :exercise (:type exercise))
     (assoc (build-exercise exercise)
            :built true
            :scaffold-hash (hash exercise))
     exercise)))

(defn prepare-exercise
  "Prepares a built `:exercise` for frontend rendering using `:prepare-exercise`
   from `opts` (default `identity`), attaching `:prepared true`."
  ([exercise] (prepare-exercise exercise nil))
  ([exercise {:keys [prepare-exercise] :or {prepare-exercise identity}}]
   (if (= :exercise (:type exercise))
     (assoc (prepare-exercise exercise) :prepared true)
     exercise)))

(defn prepare-exercises
  "Applies `prepare-exercise` to every value in the `exercises` map."
  ([exercises] (prepare-exercises exercises nil))
  ([exercises opts]
   (into {} (map (fn [[k v]] [k (prepare-exercise v opts)])) exercises)))

(defn get-built-unit-exercises
  "Extracts and builds all exercises from `unit` and `atoms` into a `{id built-exercise}` map."
  ([unit atoms] (get-built-unit-exercises unit atoms nil))
  ([unit atoms opts]
   (into {}
         (map (juxt :id #(build-exercise % opts)))
         (munit/get-unit-exercises unit atoms))))

(defn prepare-session
  "Populates `:unit-exercises` in `[:state]` and merges prepared exercises into `:atoms`."
  ([session] (prepare-session session nil))
  ([session opts]
   (let [built-exercises (:exercises session)
         prepared-exercises (prepare-exercises built-exercises opts)]
     (-> session
         (assoc-in [:state :unit-exercises] (keys built-exercises))
         (update :atoms merge prepared-exercises)))))

(defn create-session
  "Creates and prepares a new unit session for `unit` and `atoms`."
  ([unit atoms] (create-session unit atoms nil))
  ([unit atoms {:keys [mode session-id]
                :or {mode :complete}
                :as opts}]
   (let [sid (or session-id (shelper/get-unique-id "sess"))
         unit-id (:id unit)
         built-exercises (get-built-unit-exercises unit atoms opts)
         init-session {:id sid
                       :unit unit-id
                       :mode mode
                       :data unit
                       :status :new
                       :exercises built-exercises
                       :atoms atoms
                       :state {:session-id sid}}]
     (prepare-session init-session opts))))

(defn update-exercise
  "Rebuilds and re-prepares `exercise-id` inside `session`, clearing its previous state."
  ([session exercise-id] (update-exercise session exercise-id nil))
  ([session exercise-id opts]
   (let [unit-data (or (:data session) (:unit session))
         built-exercise (-> unit-data
                            (get-built-unit-exercises (:atoms session) opts)
                            (select-keys [exercise-id]))
         prepared-exercise (prepare-exercises built-exercise opts)]
     (-> session
         (update :exercises merge built-exercise)
         (update :atoms merge prepared-exercise)
         (update-in [:state :exercises] dissoc exercise-id)))))

(defn check-exercise
  "Evaluates `answer` for `exercise-id` in `session` using `:check-exercise` from `opts`."
  ([session exercise-id answer] (check-exercise session exercise-id answer nil))
  ([session exercise-id answer {:keys [check-exercise]}]
   (let [exercise (get-in session [:exercises exercise-id])]
     (when check-exercise
       (check-exercise exercise answer)))))

(defn check-exercises
  "Evaluates all exercises in `session` against their answers stored in `[:state :exercises]`."
  ([session] (check-exercises session nil))
  ([session opts]
   (into {}
         (map (fn [[exercise-id _]]
                (let [answer (get-in session [:state :exercises exercise-id :answer])]
                  [exercise-id (check-exercise session exercise-id answer opts)])))
         (:exercises session))))

(defn check-exercise-answer
  "Stores `answer` and its evaluated `:result` for `exercise-id` inside `session`."
  ([session exercise-id answer] (check-exercise-answer session exercise-id answer nil))
  ([session exercise-id answer opts]
   (-> session
       (assoc-in [:state :exercises exercise-id :answer] answer)
       (assoc-in [:state :exercises exercise-id :result]
                 (check-exercise session exercise-id answer opts)))))
