;; Copyright © 2026 Bruno Burke
;; Copyright © 2020-2026 FH Münster and contributors
;;
;; This program and the accompanying materials are made available under the
;; terms of the Eclipse Public License 2.0 which is available at
;; https://www.eclipse.org/legal/epl-2.0/
;;
;; SPDX-License-Identifier: EPL-2.0

(ns learning-units.editor.core-test
  (:require ["@testing-library/react" :as rtl]
            [cljs.test :refer [deftest is testing use-fixtures]]
            [learning-units.editor.content :refer [unit-content-editor]]
            [learning-units.editor.core :refer [unit-editor]]
            [learning-units.editor.info :refer [unit-info-editor]]
            [learning-units.editor.unit-tree :refer [unit-tree]]
            [learning-units.model.unit :as munit]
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
  {:id "u-edit-1"
   :title "Test Unit"
   :tags #{"cljs"}
   :description "Initial description"
   :sequence [{:id "n1"
               :title "Kapitel 1"
               :type :page-reference
               :reference-id "p1"
               :children [{:id "n1-1"
                           :title "Unterkapitel"
                           :type :page-reference
                           :reference-id "p2"}]}
              {:id "n2"
               :title "Aufgabe"
               :type :atom-reference
               :atom-id "a1"}]
   :data {:pages {"p1" {:id "p1" :title "P1" :text "Inhalt 1"}
                  "p2" {:id "p2" :title "P2" :text "Inhalt 2"}}}})

(defui ^:private tree-harness [{:keys [initial-seq events]}]
  (let [[s set-s!] (uix/use-state initial-seq)]
    ($ unit-tree
       {:sequence s
        :selected-path ["n1"]
        :view-mode :edit
        :confirm-fn (fn [_] true)
        :on-select #(swap! events conj [:select %])
        :on-rename (fn [path title]
                     (swap! events conj [:rename path title])
                     (set-s! #(-> {:sequence %} (munit/rename-sequence-node path title) :sequence)))
        :on-add-child #(swap! events conj [:add-child %])
        :on-remove (fn [path]
                     (swap! events conj [:remove path])
                     (set-s! #(-> {:sequence %} (munit/remove-sequence-node path) :sequence)))
        :on-move (fn [{:keys [from-path to-parent-path position]}]
                   (swap! events conj [:move from-path to-parent-path position])
                   (set-s! #(-> {:sequence %}
                                (munit/move-sequence-node from-path to-parent-path {:position position})
                                :sequence)))
        :on-edit-atom #(swap! events conj [:edit-atom %])})))

(deftest unit-tree-and-treeview-interactions-test
  (let [events (atom [])
        res (rtl/render ($ tree-harness {:initial-seq (:sequence sample-unit)
                                         :events events}))
        container (.-container res)]
    (testing "renders nested nodes and renames inline"
      (let [inputs (array-seq (.querySelectorAll container "input[type='text']"))]
        (is (= ["Kapitel 1" "Unterkapitel" "Aufgabe"] (mapv #(.-value %) inputs)))
        (rtl/fireEvent.change (first inputs) #js {:target #js {:value "Kapitel Eins"}})
        (is (= [:rename ["n1"] "Kapitel Eins"] (last @events)))))

    (testing "blocks dropping inside own subtree (cycle guard) and moves to root"
      (let [move-btns (.querySelectorAll container "a[aria-label='Verschieben']")]
        (rtl/fireEvent.click (aget move-btns 0))
        (let [invalid-el (.querySelector container "[data-id='n1'].invalid-drop-target")
              child-invalid (.querySelector container "[data-id='n1-1'].invalid-drop-target")
              root-drops (.querySelectorAll container "a.treeview-drop-button[data-drop-path='[]']")]
          (is (some? invalid-el))
          (is (some? child-invalid))
          (is (pos? (.-length root-drops)))
          (rtl/fireEvent.click (aget root-drops (dec (.-length root-drops))))
          (is (= [:move ["n1"] [] 1] (last @events)))
          (let [inputs-after (array-seq (.querySelectorAll container "input[type='text']"))]
            (is (= ["Aufgabe" "Kapitel Eins" "Unterkapitel"]
                   (mapv #(.-value %) inputs-after)))))))

    (testing "delete confirmation triggers on-remove"
      (let [del-btns (.querySelectorAll container "a[aria-label='Entfernen']")]
        (rtl/fireEvent.click (aget del-btns 0))
        (is (= [:remove ["n2"]] (last @events)))))))

(defui ^:private content-harness []
  (let [[u set-u!] (uix/use-state sample-unit)]
    ($ unit-content-editor
       {:unit u
        :on-unit-change set-u!
        :render-page-editor (fn [{:keys [page on-change]}]
                              ($ :div {:data-testid "page-editor"}
                                 ($ :span (:text page))
                                 ($ :button {:data-testid "save-page-btn"
                                             :on-click #(on-change (assoc page :text "Geändert"))}
                                    "SavePage")))
        :render-page-preview (fn [{:keys [page]}]
                               ($ :div {:data-testid "page-preview"}
                                  (:text page)))})))

(deftest unit-content-editor-pure-state-test
  (let [res (rtl/render ($ content-harness))
        container (.-container res)]
    (testing "shows hint initially, opens page editor, saves page, and switches to preview"
      (is (re-find #"Bitte wählen Sie eine Seite" (.-textContent container)))
      (let [edit-btns (.querySelectorAll container "a[aria-label='Bearbeiten']")]
        (rtl/fireEvent.click (aget edit-btns 0))
        (is (= "Inhalt 1" (.-textContent (.querySelector container "[data-testid='page-editor'] span"))))
        (rtl/fireEvent.click (.querySelector container "[data-testid='save-page-btn']")))
      (let [preview-btns (.querySelectorAll container "a[aria-label='Vorschau']")]
        (rtl/fireEvent.click (aget preview-btns 0))
        (is (= "Geändert" (.-textContent (.querySelector container "[data-testid='page-preview']")))))
      (let [add-root-btn (first (filter #(re-find #"Element hinzufügen" (.-textContent %))
                                        (array-seq (.querySelectorAll container "a.button"))))]
        (rtl/fireEvent.click add-root-btn)
        (is (= 4 (.-length (.querySelectorAll container "input[type='text']"))))))))

(deftest unit-info-editor-validation-and-save-test
  (let [saved (atom nil)
        discarded (atom 0)
        res (rtl/render ($ unit-info-editor
                           {:unit {:id "u1" :title "" :tags #{"tag1"} :description "Desc"}
                            :on-save #(reset! saved %)
                            :on-discard #(swap! discarded inc)}))
        container (.-container res)]
    (let [save-btn (first (filter #(= "Bestätigen" (.-textContent %))
                                  (array-seq (.querySelectorAll container "a.button"))))
          discard-btn (first (filter #(= "Verwerfen" (.-textContent %))
                                     (array-seq (.querySelectorAll container "a.button"))))
          title-input (.querySelector container "input[type='text']")]
      (rtl/fireEvent.click save-btn)
      (is (nil? @saved))
      (is (some? (.querySelector container ".notification.is-danger")))

      (rtl/fireEvent.change title-input #js {:target #js {:value "Neue Einheit"}})
      (rtl/fireEvent.click save-btn)
      (is (= "Neue Einheit" (:title @saved)))
      (is (= #{"tag1"} (:tags @saved)))

      (rtl/fireEvent.click discard-btn)
      (is (= 1 @discarded)))))

(defui ^:private editor-harness []
  (let [[u set-u!] (uix/use-state sample-unit)]
    ($ unit-editor
       {:unit u
        :on-unit-change set-u!
        :show-live-preview? true
        :preview-props {:render-page (fn [page _]
                                       ($ :div {:data-testid "live-page"} (:text page)))}
        :extra-tabs [{:id "custom"
                      :label "KI-Assistent"
                      :content ($ :div {:data-testid "extra-tab-body"} "Extra Content")}]})))

(deftest unit-editor-tabs-and-live-preview-test
  (let [res (rtl/render ($ editor-harness))
        container (.-container res)]
    (testing "renders standard tabs, live preview tab, and extra tabs"
      (let [tabs (array-seq (.querySelectorAll container ".tabs li a"))]
        (is (= ["Allgemein Angaben" "Inhalt" "Vorschau" "KI-Assistent"]
               (mapv #(.-textContent %) tabs)))
        (rtl/fireEvent.click (nth tabs 2))
        (is (some? (.querySelector container "#unit-sidenav")))
        (is (= "Inhalt 1" (.-textContent (.querySelector container "[data-testid='live-page']"))))
        (rtl/fireEvent.click (nth tabs 3))
        (is (= "Extra Content" (.-textContent (.querySelector container "[data-testid='extra-tab-body']"))))))))
