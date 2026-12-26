
 (defn clearance?  [item] 
   (get-in item [:product :clearance?]
   ))
 
 (defn gift-card? [item]
   (= (get-in item [:product :category]) :digital-gift-card))

 (defn book? [item]
   (= (get-in item [:product :category]) :book))
 
 (defn full-price? [item]
   (and (not (gift-card? item)) (not (clearance? item))))
 
 (defn items-price [item]
   (* (get-in item [:quantity]) (get-in item [:product :price-pence])))
 
 (defn total [items] 
   (reduce + 0 (map  items-price (items)))
   )
