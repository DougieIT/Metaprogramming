(ns data)

;; Each product records the price of one unit as displayed at checkout.
(def shirt
  {:name "Linen shirt" :category :clothing :price-pence 4000 :clearance? false})

(def scarf
  {:name "Wool scarf" :category :clothing :price-pence 2000 :clearance? true})

(def field-guide
  {:name "British Birds" :category :book :price-pence 2000 :clearance? false})

(def pocket-atlas
  {:name "Pocket Atlas" :category :book :price-pence 1000 :clearance? false})

(def gift-card
  {:name "Digital gift card" :category :digital-gift-card :price-pence 2500 :clearance? false})

;; Keep the coupon exactly as entered. nil means no code was supplied.
;; Timestamps are UTC instants. The zone determines the local checkout date.
(def first-order
  {:customer {:customer-name "Doug" :vip? true :order-history [{:order-items [{:product scarf :quantity 1}] :status :completed}]  }
   :cart {:order-items [{:product shirt :quantity 5}
                        {:product scarf :quantity 2}] 
          :delivery :express 
          :coupon-code "4STUDENTS"} 
   :day :sunday
   })