;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.model.player-test
  (:require [learning-units.model.player :as player]
            [learning-units.model.unit-test :refer [sample-unit]]
            #?(:clj [clojure.test :refer [deftest is testing]]
               :cljs [cljs.test :refer-macros [deftest is testing]])))

(deftest player-state-and-navigation-test
  (testing "active-path falls back to first page path"
    (is (= ["n1"] (player/active-path sample-unit {})))
    (is (= ["n2"] (player/active-path sample-unit {:active-path ["n2"]})))
    (is (= :complete (player/active-path sample-unit {:active-path :complete}))))

  (testing "has-* predicates"
    (is (true? (player/has-next? sample-unit {:active-path ["n1"]})))
    (is (false? (player/has-next? sample-unit {:active-path ["n2"]})))
    (is (false? (player/has-previous? sample-unit {:active-path ["n1"]})))
    (is (true? (player/has-previous? sample-unit {:active-path ["n2"]})))
    (is (true? (player/has-child? sample-unit {:active-path ["n1"]})))
    (is (false? (player/has-parent? sample-unit {:active-path ["n1"]})))
    (is (true? (player/has-parent? sample-unit {:active-path ["n1" "n1-1"]}))))

  (testing "active-page handles special paths and fallback on invalid path"
    (is (= :complete (player/active-page sample-unit {:active-path :complete})))
    (is (= :feedback (player/active-page sample-unit {:active-path :feedback})))
    (is (= :page (:type (player/active-page sample-unit {:active-path ["missing"]}))))
    (is (= {:value "Core text" :type :section}
           (player/active-page sample-unit {:active-path ["n1" "n1-1"]})))))
