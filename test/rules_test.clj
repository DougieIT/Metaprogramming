(ns rules-test
  (:require [clojure.test :refer [deftest is]]
            [rules :as r]))

(deftest nested-comparisons
  (let [facts {:book-prices [3000 2000 1000] :delivery :standard}]
    (is (= 3 (r/evaluate [:count :book-prices] facts)))
    (is (r/evaluate [:> [:count :book-prices] 2] facts))
    (is (r/evaluate [:= [:count :book-prices] [:count :book-prices]] facts))
    (is (r/evaluate [:= :delivery :standard] facts))))

(deftest book-savings
  (doseq [[prices saving] [[[] 0]
                           [[1000 2000] 0]
                           [[3000 2000 1000] 1000]
                           [[3000 2000 1000 500 4000 1500] 1500]]]
    (is (= saving (r/calculate-discount r/book-promotion {:book-prices prices})))))

(deftest percentage-savings
  (doseq [[amount saving] [[10000 0] [10001 2000] [10003 2001]]]
    (is (= saving (r/calculate-discount r/vip-promotion
                                        {:vip? true :full-price-pence amount}))))
  (is (= 500 (r/interpret-action [:percentage :clearance-pence 15]
                                {:clearance-pence 3330}))))

(deftest welcome-savings
  (let [facts {:first-order? true :coupon-code "WELCOME" :full-price-pence 4000}]
    (is (= 1000 (r/calculate-discount r/welcome-promotion facts)))
    (is (zero? (r/calculate-discount r/welcome-promotion
                                     (assoc facts :full-price-pence 3999))))))
