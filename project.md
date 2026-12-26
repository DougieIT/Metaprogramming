# Project: Marketing Rule & Discount Engine (Clojure)

## The Problem Statement
E-commerce and SaaS marketing teams constantly create, combine, and tweak promotional rules—for example:
> *"Give 20% off if the cart total is over £100, the customer is a VIP, and it's the weekend—unless they already applied a clearance coupon."*

Hardcoding these promotions as nested `if/else` statements quickly becomes unmaintainable:
* Marketing rules cannot be easily inspected or explained to customers at checkout.
* Contradictory or broken rules aren't caught until a customer hits a bug in production.
* Adding a new promotion requires redeploying core checkout code.

**Our Goal:** Build a **data-driven marketing rule engine in Clojure** where promotional rules are defined as plain Clojure data structures, evaluated against shopping carts, explained in plain English, statically validated, and eventually compiled into fast native functions using Clojure macros.

## Business rules

### What counts towards an offer?

1. Use the price shown at checkout for each item, multiplied by the quantity ordered. Leave delivery charges and gift card purchases out of all spending thresholds and discounts.
2. Clearance items count towards the free delivery threshold. They don't count towards any other spending threshold. Only the CLEARANCE coupon can reduce their price.
3. Check spending thresholds before applying any discounts. Use UK local time at checkout to decide which day it is.

### Automatic offers

4. Give customers £5 off when they spend at least £50 on full-price items.
5. Give customers 10% off their full-price items when they spend at least £100 on those items.
6. On Saturdays and Sundays, give VIP customers 20% off their full-price items when they spend **more than** £100 on those items. A customer who spends exactly £100 still qualifies for the ordinary 10% offer.
7. When a customer buys three full-price books, give them the cheapest one free. For six books, give them the two cheapest free, and so on. Count individual copies, even if they have the same title.

### Coupon codes

8. Accept one coupon code per order. Ignore capitalisation and spaces at either end of the code. If the customer enters a second code, replace the first and recalculate the order.
9. WELCOME gives £10 off a customer's first order when they spend at least £40 on full-price items. A customer with any previous completed order no longer qualifies. Cancelled orders don't count.
10. CLEARANCE gives an extra 15% off the displayed price of clearance items. If the basket contains no clearance items, the coupon has no effect.
11. If a code is unknown or the customer doesn't qualify, explain why and keep any automatic offers they qualify for.

### Combining offers

12. Apply only the single automatic offer that saves the customer the most money. Compare the book offer with the other offers using the actual price of the free books. If two offers save the same amount, use the one listed first.
13. Compare a valid WELCOME coupon with the best automatic offer. Apply whichever saves more. If the savings are equal, use WELCOME. Tell the customer when an automatic offer saves them more than their coupon.
14. A valid CLEARANCE coupon rules out the VIP weekend offer. Apply the coupon to clearance items and the best remaining automatic offer to full-price items. An invalid code never blocks the VIP offer.
15. Calculate each percentage discount once on the combined price of the items it covers. Round the saving to the nearest penny, rounding half a penny up, before comparing offers.
16. Standard delivery costs £3.95 and is free on orders of £60 or more before discounts. Express delivery always costs £7.95. Orders containing only digital gift cards have no delivery charge.

## Example orders

Assume standard delivery and full-price items unless stated otherwise.

| Order | Expected result | Total including delivery |
| --- | --- | ---: |
| £49.99 of clothing | No discount | £53.94 |
| £50 of clothing | £5 off | £48.95 |
| £60 of clothing | £5 off and free delivery | £55.00 |
| VIP spending £100 on clothing on Sunday | 10% off | £90.00 |
| VIP spending £100.01 on clothing on Sunday | 20% off, rounded to £20 | £80.01 |
| Three books priced at £30, £20 and £10 | The £10 book is free | £50.00 |
| First order, £40 of clothing with WELCOME | £10 off plus £3.95 delivery | £33.95 |
| VIP buying £120 of clothing and £20 of clearance items on Saturday with CLEARANCE | £12 off clothing and £3 off clearance items | £125.00 |
