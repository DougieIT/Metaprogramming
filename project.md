# Project: Marketing Rule & Discount Engine (Clojure)

## The Problem Statement
E-commerce and SaaS marketing teams constantly create, combine, and tweak promotional rules—for example:
> *"Give 20% off if the cart total is over £100, the customer is a VIP, and it's the weekend—unless they already applied a clearance coupon."*

Hardcoding these promotions as nested `if/else` statements quickly becomes unmaintainable:
* Marketing rules cannot be easily inspected or explained to customers at checkout.
* Contradictory or broken rules aren't caught until a customer hits a bug in production.
* Adding a new promotion requires redeploying core checkout code.

**Our Goal:** Build a **data-driven marketing rule engine in Clojure** where promotional rules are defined as plain Clojure data structures, evaluated against shopping carts, explained in plain English, statically validated, and eventually compiled into fast native functions using Clojure macros.
