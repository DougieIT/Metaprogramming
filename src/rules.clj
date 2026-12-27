(ns rules
  (:require [interpreter :as interpreter]))

;; Automatic offers

(def five-off-rule
  [:>= :full-price-pence 5000])

(def ten-percent-rule
  [:>= :full-price-pence 10000])

(def vip-rule
  [:and
   [:vip?]
   [:> :full-price-pence 10000]])

(def book-rule
  [:>= [:count :book-prices] 3])

;; Coupons

(def welcome-rule
  [:and
   [:= :coupon-code "WELCOME"]
   [:first-order?]
   [:>= :full-price-pence 4000]])

(def clearance-rule
  [:and
   [:= :coupon-code "CLEARANCE"]
   [:> :clearance-pence 0]])

;; Delivery

(def free-delivery-rule
  [:and
   [:= :delivery :standard]
   [:>= :delivery-eligible-pence 6000]])

(def digital-only-rule
  [:digital-only?])

;; Promotions

(def five-off-promotion
  {:name "£5 off"
   :condition five-off-rule
   :action [:fixed 500]})

(def ten-percent-promotion
  {:name "10% off"
   :condition ten-percent-rule
   :action [:percentage :full-price-pence 10]})

(def vip-promotion
  {:name "VIP Discount"
   :condition vip-rule
   :action [:percentage :full-price-pence 20]})

(def book-promotion
  {:name "Book Discount"
   :condition book-rule
   :action [:cheapest-free :book-prices 3]})

(def welcome-promotion
  {:name "Welcome Discount"
   :condition welcome-rule
   :action [:fixed 1000]})

(def clearance-promotion
  {:name "Clearance Discount"
   :condition clearance-rule
   :action [:percentage :clearance-pence 15]})

;; Keep existing REPL and test calls working after the namespace split.
(def evaluate interpreter/evaluate)
(def interpret-action interpreter/interpret-action)
(def calculate-discount interpreter/calculate-discount)
