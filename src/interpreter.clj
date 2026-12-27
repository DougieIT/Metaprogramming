(ns interpreter)

(declare evaluate)

(defn- compare-operands [comparison [left right] facts]
  ;; A bare left operand names a fact. A bare right operand is a literal.
  (let [left-value (if (vector? left) (evaluate left facts) (get facts left))
        right-value (if (vector? right) (evaluate right facts) right)]
    (comparison left-value right-value)))

(defn evaluate
  "Evaluate a rule against order facts, returning a Boolean or a count."
  [[op & args] facts]
  (case op
    :>  (compare-operands > args facts)
    :>= (compare-operands >= args facts)
    :=  (compare-operands = args facts)

    :count (count (get facts (first args)))
    :and (every? (fn [child] (evaluate child facts)) args)

    :vip? (:vip? facts)
    :first-order? (:first-order? facts)
    :digital-only? (:digital-only? facts)))

;; Discount actions

(defn cheapest-free [prices group-size]
  (let [free-count (quot (count prices) group-size)]
    (reduce + 0 (take free-count (sort prices)))))

(defn interpret-action
  "Calculate an eligible action’s saving in pence."
  [[op & args] facts]
  (case op
    :fixed
    (first args)

    :percentage
    (let [[field percentage] args
          amount (get facts field)]
      ;; Round once, half up, for non-negative pence and whole percentages.
      (quot (+ (* amount percentage) 50) 100))

    :cheapest-free
    (let [[field group-size] args
          prices (get facts field)]
      (cheapest-free prices group-size))))

(defn calculate-discount
  "Return the saving in pence for one promotion, or zero if ineligible."
  [promotion facts]
  (if (evaluate (:condition promotion) facts)
    (interpret-action (:action promotion) facts)
    0))

(comment
  (require '[data :as data]
           '[discount :as discount]
           '[rules :as rules])

  (def facts (discount/order-facts data/sample-order))
  (evaluate rules/vip-rule facts)
  (calculate-discount rules/vip-promotion facts))
