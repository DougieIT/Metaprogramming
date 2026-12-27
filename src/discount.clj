(ns discount
  (:require [clojure.string :as str]))

;; Item predicates

(defn clearance? [item]
  (get-in item [:product :clearance?]))

(defn gift-card? [item]
  (= (get-in item [:product :category]) :digital-gift-card))

(defn book? [item]
  (= (get-in item [:product :category]) :book))

(defn full-price? [item]
  (and (not (gift-card? item)) (not (clearance? item))))

;; Price calculations in pence

(defn items-price [item]
  (* (:quantity item) (get-in item [:product :price-pence])))

(defn unit-prices [item]
  (repeat (:quantity item) (get-in item [:product :price-pence])))

(defn total [items]
  (reduce + 0 (map items-price items)))

;; Basket facts

(defn digital-only? [items]
  (and (not (empty? items)) (every? gift-card? items)))

(defn book-prices [items]
  (let [books (filter book? (filter full-price? items))]
    (vec (apply concat (map unit-prices books)))))

(defn full-price-total [items]
  (total (filter full-price? items)))

(defn clearance-total [items]
  (total (filter clearance? items)))

(defn delivery-eligible-total [items]
  (total (remove gift-card? items)))

;; Customer history facts

(defn completed? [order]
  (= (:status order) :completed))

(defn first-order? [completed-pred order-history]
  (not (some completed-pred order-history)))

;; Coupon normalisation

(defn coupon-code [code]
  (some-> code str/trim str/upper-case))

;; Evaluation environment

(defn order-facts
  "Build the facts used to evaluate discount rules, with all prices in pence."
  [{:keys [customer cart]}]
  (let [items (:order-items cart)]
    {:full-price-pence        (full-price-total items)
     :clearance-pence         (clearance-total items)
     :delivery-eligible-pence (delivery-eligible-total items)
     :vip?                    (:vip? customer)
     :first-order?            (first-order? completed? (:order-history customer))
     :coupon-code             (coupon-code (:coupon-code cart))
     :digital-only?           (digital-only? items)
     :delivery                (:delivery cart)
     :book-prices             (book-prices items)}))
