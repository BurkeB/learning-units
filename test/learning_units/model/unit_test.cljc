;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.model.unit-test
  (:require [learning-units.model.path :as upath]
            [learning-units.model.unit :as munit]
            #?(:clj [clojure.test :refer [deftest is testing]]
               :cljs [cljs.test :refer-macros [deftest is testing]])))

(def sample-unit
  {:id "u-1"
   :title "Demo Unit"
   :sequence [{:id "n1"
               :title "Intro"
               :type :page-reference
               :reference-id "p1"
               :children [{:id "n1-1"
                           :title "Section Atom"
                           :type :atom-reference
                           :atom-id "a1"}]}
              {:id "n2"
               :title "Exercise"
               :type :atom-reference
               :atom-id "a2"}]
   :data {:pages {"p1" {:id "p1"
                        :title "Intro Page"
                        :elements [{:type :section :value "Hello"}
                                   {:type :atom :atom-id "a-inline"}
                                   {:type :exercise :id "ex-inline"}]}}
          :atoms {"a1" {:id "a1" :type :section :core {:value "Core text"}}
                  "a2" {:id "a2" :type :exercise :core {:type :single-choice}}}}})

(deftest path-resolution-test
  (testing "parse-unit-path resolves referenced pages, core atoms, and exercise atoms"
    (is (= {:id "p1"
            :title "Intro Page"
            :elements [{:type :section :value "Hello"}
                       {:type :atom :atom-id "a-inline"}
                       {:type :exercise :id "ex-inline"}]
            :type :page}
           (upath/parse-unit-path sample-unit ["n1"])))
    (is (= {:value "Core text" :type :section}
           (upath/parse-unit-path sample-unit ["n1" "n1-1"])))
    (is (= {:id "a2" :type :exercise :core {:type :single-choice}}
           (upath/parse-unit-path sample-unit ["n2"])))
    (is (nil? (upath/parse-unit-path sample-unit ["missing"])))))

(deftest read-and-navigation-helpers-test
  (testing "read helpers and path navigation"
    (is (= ["n1"] (munit/get-first-page-path sample-unit)))
    (is (= ["n2"] (munit/get-next-path sample-unit ["n1"])))
    (is (= ["n1"] (munit/get-previous-path sample-unit ["n2"])))
    (is (= ["n1" "n1-1"] (munit/get-deeper-path sample-unit ["n1"])))
    (is (= ["n1"] (munit/get-parent-path sample-unit ["n1" "n1-1"])))
    (is (= #{"a-inline"} (munit/get-atom-ids sample-unit)))
    (is (= 2 (count (munit/get-unit-exercises sample-unit (get-in sample-unit [:data :atoms])))))))

(deftest unit-mutation-helpers-test
  (testing "add-page-node, rename, move, save-page, and remove"
    (let [{:keys [unit page node]} (munit/add-page-node sample-unit ["n1"] {:title "Child Page" :elements []})
          child-path ["n1" (:id node)]
          renamed (munit/rename-sequence-node unit child-path "Renamed Child")
          saved (munit/save-page renamed (:id page) (assoc page :title "Saved"))
          moved (munit/move-sequence-node saved child-path [] {:position 0})
          removed (munit/remove-sequence-node moved [(:id node)])]
      (is (= "Renamed Child" (:title (upath/follow-path (:sequence renamed) child-path))))
      (is (= :page (get-in saved [:data :pages (:id page) :type])))
      (is (= (:id node) (-> moved :sequence first :id)))
      (is (nil? (upath/follow-path (:sequence removed) [(:id node)]))))))
