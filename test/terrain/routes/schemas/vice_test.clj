(ns terrain.routes.schemas.vice-test
  (:require [clojure.test :refer [deftest is testing]]
            [common-swagger-api.schema.analyses :as analyses-schema]
            [schema.core :as s]
            [terrain.routes.schemas.vice :as vice-schema]))

(def ^:private listing
  {:name              "a1b2c3"
   :namespace         "vice-apps"
   :analysisName      "agent"
   :appName           "Agent"
   :appID             (parse-uuid "ca1cd542-f32e-11f1-9dba-deee21615441")
   :externalID        (parse-uuid "b1a9d919-08e6-48d7-b828-c38b301cf7ca")
   :userID            (parse-uuid "a123ebc5-1e96-4c16-85b3-8d080b58e14f")
   :username          "agenttester"
   :creationTimestamp "2026-12-08T10:00:00Z"})

(def ^:private deployment
  (assoc listing
         :image   "harbor.cyverse.org/vice/jupyter/scipy:latest"
         :port    8888
         :user    1000
         :group   100
         :command ["start-notebook.sh"]))

(def ^:private container-status
  {:name         "analysis"
   :ready        true
   :restartCount 0
   :state        {:running {:startedAt "2026-12-08T10:00:05Z"}}
   :lastState    {}
   :image        "harbor.cyverse.org/vice/jupyter/scipy:latest"
   :imageID      "harbor.cyverse.org/vice/jupyter/scipy@sha256:0123"})

(def ^:private pod
  (assoc listing
         :phase                 "Running"
         :message               ""
         :reason                ""
         :containerStatuses     [container-status]
         :initContainerStatuses []))

(deftest test-deployment-schema
  (doseq [[desc listing valid?]
          [["a vice-operator listing"              deployment                                           true]
           ["a suspended substrate listing"        (assoc deployment
                                                          :command nil
                                                          :state "suspended"
                                                          :suspendedAt "2026-12-08T11:00:00Z")          true]
           ["a listing with an unknown field"      (assoc deployment :bogus true)                       false]]]
    (testing desc
      (is (= valid? (nil? (s/check vice-schema/Deployment listing)))))))

(deftest test-pod-schema
  (doseq [[desc listing valid?]
          [["a vice-operator listing"         pod                                                       true]
           ["a synthesized substrate listing" (assoc pod :containerStatuses nil :initContainerStatuses nil) true]
           ["a listing without a phase"       (dissoc pod :phase)                                       false]]]
    (testing desc
      (is (= valid? (nil? (s/check vice-schema/Pod listing)))))))

(deftest test-time-limit-schemas
  (let [user-schema (merge analyses-schema/AnalysisTimeLimit vice-schema/TimeLimitPause)]
    (doseq [[desc body valid?]
            [["a running clock"   {:time_limit "1765220400"}                                         true]
             ["a paused clock"    {:time_limit "1765220400" :paused true :remaining_seconds 7200}    true]
             ["an unknown field"  {:time_limit "1765220400" :bogus 1}                                false]]
            [schema-name schema] [["admin" vice-schema/TimeLimit] ["user" user-schema]]]
      (testing (str schema-name ": " desc)
        (is (= valid? (nil? (s/check schema body))))))))
