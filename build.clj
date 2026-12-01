(ns build
  (:require [clojure.tools.build.api :as b]))

(def lib 'de.bburke/learning-units)
(def version "0.1.0")
(def class-dir "target/classes")
(def jar-file (format "target/%s-%s.jar" (name lib) version))

(defn- make-basis []
  (b/create-basis {:project "deps.edn"}))

(defn clean
  "Deletes build artifacts in target/."
  [_]
  (b/delete {:path "target"}))

(defn jar
  "Builds the library JAR and POM under `de.bburke/learning-units`."
  [_]
  (clean nil)
  (let [basis (make-basis)]
    (b/write-pom {:class-dir class-dir
                  :lib lib
                  :version version
                  :basis basis
                  :src-dirs ["src" "resources"]
                  :pom-data [[:description "Framework-agnostic learning unit model (.cljc) and UIx/bulma-uix player"]
                             [:licenses
                              [:license
                               [:name "Eclipse Public License 2.0"]
                               [:url "https://www.eclipse.org/legal/epl-2.0/"]]]]})
    (b/copy-dir {:src-dirs ["src" "resources"]
                 :target-dir class-dir})
    (b/jar {:class-dir class-dir
            :jar-file jar-file})))

(defn install
  "Installs `de.bburke/learning-units` into the local Maven repository (~/.m2)."
  [_]
  (jar nil)
  (b/install {:basis (make-basis)
              :lib lib
              :version version
              :jar-file jar-file
              :class-dir class-dir}))
