;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.player.core-test
  (:require ["@testing-library/react" :as rtl]
            [cljs.test :refer [deftest is testing use-fixtures]]
            [learning-units.player.core :refer [unit-player]]
            [uix.core :as uix :refer [defui $]]))

(defonce ^:private console-issues (atom []))
(defonce ^:private orig-error (.-error js/console))
(defonce ^:private orig-warn (.-warn js/console))

(use-fixtures :each
  {:before (fn []
             (reset! console-issues [])
             (set! (.-error js/console)
                   (fn [& args]
                     (swap! console-issues conj {:level :error :args args})
                     (.apply orig-error js/console (into-array args))))
             (set! (.-warn js/console)
                   (fn [& args]
                     (swap! console-issues conj {:level :warn :args args})
                     (.apply orig-warn js/console (into-array args)))))
   :after (fn []
            (rtl/cleanup)
            (set! (.-error js/console) orig-error)
            (set! (.-warn js/console) orig-warn)
            (let [issues @console-issues]
              (reset! console-issues [])
              (is (empty? issues)
                  (str "Unexpected console warnings/errors: " (pr-str issues)))))})

(def sample-unit
  {:id "u-1"
   :title "Grundlagen"
   :sequence [{:id "p1-node"
               :title "Einführung"
               :type :page-reference
               :reference-id "p1"
               :children [{:id "p1-sub"
                           :title "Vertiefung"
                           :type :page-reference
                           :reference-id "p2"}]}]
   :data {:pages {"p1" {:id "p1" :title "Seite 1" :body "Erster Inhalt"}
                  "p2" {:id "p2" :title "Seite 2" :body "Zweiter Inhalt"}}}})

(defui ^:private controlled-harness [{:keys [on-check on-close]}]
  (let [[state set-state!] (uix/use-state {})]
    ($ unit-player
       {:unit sample-unit
        :state state
        :on-state-change set-state!
        :on-check (fn []
                    (when on-check (on-check))
                    (set-state! #(assoc % :active-path :complete)))
        :on-close on-close
        :render-page (fn [page _]
                       ($ :div {:data-testid "rendered-page"} (:body page)))
        :render-complete (fn [_]
                           ($ :div {:data-testid "complete-page"} "Auswertung fertig"))
        :render-feedback (fn [_]
                           ($ :div {:data-testid "feedback-page"} "Feedback Form"))
        :render-footer (fn [u]
                         ($ :div {:data-testid "unit-footer"} (:title u)))})))

(deftest unit-player-rendering-and-navigation-test
  (let [checked (atom 0)
        closed (atom 0)
        res (rtl/render ($ controlled-harness
                           {:on-check #(swap! checked inc)
                            :on-close #(swap! closed inc)}))
        container (.-container res)]
    (testing "renders initial page, footer, and desktop sidenav"
      (is (= "Erster Inhalt" (.-textContent (.querySelector container "[data-testid='rendered-page']"))))
      (is (= "Grundlagen" (.-textContent (.querySelector container "[data-testid='unit-footer']"))))
      (is (some? (.querySelector container "#unit-sidenav"))))

    (testing "clicking nested nav item navigates to child page"
      (let [sidenav (.querySelector container "#unit-sidenav")
            links (array-seq (.querySelectorAll sidenav "ul.menu-list a"))
            sub-link (first (filter #(= "Vertiefung" (.-textContent %)) links))]
        (is (some? sub-link))
        (rtl/fireEvent.click sub-link)
        (is (= "Zweiter Inhalt" (.-textContent (.querySelector container "[data-testid='rendered-page']"))))))

    (testing "clicking Auswerten inside #unit-sidenav invokes on-check and shows complete view"
      (let [sidenav (.querySelector container "#unit-sidenav")
            buttons (array-seq (.querySelectorAll sidenav ".unit-sidenav-actions a.button"))
            eval-btn (first (filter #(re-find #"Auswerten" (.-textContent %)) buttons))
            fb-btn (first (filter #(re-find #"Feedback" (.-textContent %)) buttons))
            close-btn (first (filter #(re-find #"Beenden" (.-textContent %)) buttons))]
        (is (some? eval-btn))
        (rtl/fireEvent.click eval-btn)
        (is (= 1 @checked))
        (is (= "Auswertung fertig" (.-textContent (.querySelector container "[data-testid='complete-page']"))))

        (is (some? fb-btn))
        (rtl/fireEvent.click fb-btn)
        (is (= "Feedback Form" (.-textContent (.querySelector container "[data-testid='feedback-page']"))))

        (is (some? close-btn))
        (rtl/fireEvent.click close-btn)
        (is (= 1 @closed))))

    (testing "mobile navbar burger toggles active menu class"
      (let [burger (.querySelector container ".navbar-burger")
            menu (.querySelector container ".navbar-menu")]
        (is (not (.contains (.-classList menu) "is-active")))
        (rtl/fireEvent.click burger)
        (is (.contains (.-classList menu) "is-active"))
        (rtl/fireEvent.click burger)
        (is (not (.contains (.-classList menu) "is-active")))))))

(deftest unit-player-nil-unit-and-i18n-test
  (let [res (rtl/render ($ unit-player {:unit nil :state {} :lang :en}))
        container (.-container res)]
    (is (re-find #"Invalid unit" (.-textContent container)))))
