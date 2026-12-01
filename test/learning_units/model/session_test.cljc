;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.model.session-test
  (:require [clojure.string :as str]
            [learning-units.model.session :as session]
            [learning-units.model.unit-test :refer [sample-unit]]
            #?(:clj [clojure.test :refer [deftest is testing]]
               :cljs [cljs.test :refer-macros [deftest is testing]])))

(deftest session-lifecycle-with-injected-hooks-test
  (let [hooks {:build-exercise (fn [ex] (assoc ex :solution "42"))
               :prepare-exercise (fn [ex] (dissoc ex :solution))
               :check-exercise (fn [ex answer]
                                 {:correct? (= answer (:solution ex))
                                  :points (if (= answer (:solution ex)) 1 0)})}
        atoms (get-in sample-unit [:data :atoms])
        sess (session/create-session sample-unit atoms hooks)]
    (testing "create-session generates ID, builds exercises, and strips secrets when preparing atoms"
      (is (str/includes? (:id sess) "sess"))
      (is (= "u-1" (:unit sess)))
      (is (= :new (:status sess)))
      (is (= 2 (count (:exercises sess))))
      (is (= 2 (count (get-in sess [:state :unit-exercises]))))
      (is (= "42" (get-in sess [:exercises "a2" :solution])))
      (is (nil? (get-in sess [:atoms "a2" :solution])))
      (is (true? (get-in sess [:atoms "a2" :prepared]))))

    (testing "check-exercise-answer and check-exercises use injected checker"
      (let [sess2 (session/check-exercise-answer sess "a2" "42" hooks)]
        (is (= "42" (get-in sess2 [:state :exercises "a2" :answer])))
        (is (= {:correct? true :points 1}
               (get-in sess2 [:state :exercises "a2" :result])))
        (is (= {:correct? true :points 1}
               (get (session/check-exercises sess2 hooks) "a2")))))

    (testing "update-exercise clears old exercise state"
      (let [sess2 (session/check-exercise-answer sess "a2" "42" hooks)
            sess3 (session/update-exercise sess2 "a2" hooks)]
        (is (nil? (get-in sess3 [:state :exercises "a2"])))))))
