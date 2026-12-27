# Metaprogramming in Clojure: A Discount Rule Engine

I built a small language in Clojure so a retailer can change a promotion without rewriting the checkout logic. Each promotion describes who qualifies and how to calculate the saving.

Here’s the rule for a 20% VIP discount on full-price items. The customer must spend **more than £100** on those items.

```clojure
(def vip-rule
  [:and
   [:vip?]
   [:> :full-price-pence 10000]])
```

At exactly £100, a VIP misses out on this offer. At £100.01, they save £20. If the offer should include customers spending exactly £100, I can change `:>` to `:>=` in the rule and leave the interpreter untouched.

The same distinction matters to whoever writes the offer on the checkout page. Because the rule preserves the comparison, a program could use it to choose between “over £100” and “£100 or more”.

## How it works

A recursive interpreter checks each condition against the facts of an order. If the customer qualifies, it evaluates the promotion’s action to calculate the saving in pence.

```mermaid
flowchart LR
    A[Order] --> B[Order facts]
    B --> C[Interpreter]
    D[Promotion] --> C
    C --> E[Saving in pence]
```

### Try it in the REPL

Run `clojure` from the repository root. The sample customer is a VIP with £200 of full-price shirts and £40 of clearance items. Only the shirts count towards the VIP offer.

```clojure
(require '[data :as data]
         '[discount :as discount]
         '[rules :as rules]
         '[interpreter :as interpreter])

(def facts (discount/order-facts data/sample-order))

(interpreter/evaluate rules/vip-rule facts)                 ;; => true
(interpreter/calculate-discount rules/vip-promotion facts)  ;; => 4000
```

The VIP offer saves **£40**. This example evaluates one promotion. Selecting the best combination of offers and calculating delivery charges are still to come.

## Project structure

| Source | Role in the language |
|---|---|
| [data.clj](src/data.clj) | Sample input, including the order above |
| [discount.clj](src/discount.clj) | Builds the evaluation environment from the order |
| [rules.clj](src/rules.clj) | Shows the language’s syntax through promotion definitions |
| [interpreter.clj](src/interpreter.clj) | Defines what each condition and action means |

[Business requirements](project.md) · [Interpreter tests](test/rules_test.clj)

## Why I chose Clojure

I first became interested in language design at the University of Edinburgh, where [Philip Wadler](https://royalsociety.org/people/philip-wadler-36242/) taught me Haskell. What stuck with me was the difference between describing a calculation as a sequence of changes to state and describing it as a composition of functions.

In his lectures, Wadler also taught me about Alan Turing’s Turing machine and Alonzo Church’s lambda calculus. These two models describe computation in very different ways, yet [both can compute the same class of functions](https://plato.stanford.edu/entries/church-turing/).

Haskell taught me that I could treat functions as values. Lisp introduced me to the idea that I could treat the structure of a program as a value too.

John Backus and his team at IBM developed [FORTRAN](https://www.computerhistory.org/timeline/software-languages/) to make it easier to express mathematical calculations. [John McCarthy developed Lisp](https://pages.cs.wisc.edu/~horwitz/CS704-NOTES/PAPERS/mccarthy.pdf) to explore symbolic computation and artificial intelligence.

Lisp represents its own code using familiar data structures such as lists and symbols. This property is known as **homoiconicity**. I chose Clojure, a dialect of Lisp, because I can take an expression apart with the same functions I use to process a shopping basket.

<table align="center">
  <tr>
    <td align="center"><img src="diagrams/Lisp_logo.svg.webp" alt="Lisp logo" width="64" height="64"><br><strong>Lisp</strong></td>
    <td align="center"><img src="diagrams/Clojure_logo.svg.webp" alt="Clojure logo" width="64" height="64"><br><strong>Clojure</strong></td>
  </tr>
</table>

## What is metaprogramming?

**Metaprogramming is writing programs that inspect, generate or transform other programs, including themselves.** A tool that adds logging to every function in a file is doing metaprogramming.

Once we have the structure of a computation, we can do three things with it.

1. **Inspect it.** Which operations does it contain?
2. **Transform it.** Can we add logging around an existing calculation?
3. **Interpret it.** What should each operation mean?

The third question motivated this project.

> **One of the fundamentally interesting things about metaprogramming is that by representing computations as data, we gain the ability to define our own evaluation semantics.**

## Representing computations as data

A program can be represented as an **abstract syntax tree (AST)**. In `(+ 2 3)`, the root is the addition operator and its children are `2` and `3`. In Clojure the operation comes first, so this reads as “add 2 and 3”.

### Imperative and functional programming

Both expressions below produce `20`. Change the value of `a` and run them again. Only the one on the left reads that variable. This illustrates a difference in how the examples use state. Either style of program can be represented as a tree.

![Variable references point to mutable state on the left. On the right, the expression reduces to 5 times 4.](diagrams/imperative-vs-functional.svg)

### Functional programming and metaprogramming

#### Passing around an unexecuted computation (a thunk)

Functional programming allows us to abstract over execution by passing functions as values. We can determine when, whether and how often a computation is executed.

In Clojure, a **thunk** is a function with no arguments that wraps a calculation for later. You can pass it to another function just like any other value.

```clojure
(def calculate (fn [] (+ 2 3)))

(defn run-twice [f]
  [(f) (f)])

(calculate)            ;; => 5
(run-twice calculate)  ;; => [5 5]
```

Calling the thunk tells you the answer. Could you tell from that answer whether it added 2 and 3 or subtracted 5 from 10?

#### Passing around the structure of a computation

Metaprogramming allows us to go a step further by separating the representation of a computation from its execution. With access to this representation, we can inspect its structure, transform it or define alternative interpretations of it.

The **structure of a computation** refers to its constituent parts and the relationships between them. In `(+ 2 3)`, the operation is addition and its two arguments are `2` and `3`.

```text
      +          ← Operation
     / \
    2   3        ← Arguments
```

A leading quote in Clojure preserves the expression as data. You can pass that data to an ordinary function such as `first` without running the calculation.

```clojure
(def expression '(+ 2 3))

(first expression)  ;; => +
(rest expression)   ;; => (2 3)
```

For a nested expression like `(* (+ 2 3) 4)`, the first argument to multiplication is itself an addition. You can extract that entire branch and use it in another expression.

![Left, functional programming evaluates the addition to 5. Right, metaprogramming treats the same tree as data.](diagrams/ast-as-data.svg)

### From inspecting code to changing it

The same collection functions work on a shopping list and a quoted expression.

![The same first, rest and count operations work on a shopping list and a quoted calculation.](diagrams/lists-and-quoted-code.svg)

Now suppose you want to print the result of a calculation while debugging a checkout. Five shirts cost 4,000 pence each. You can build the print statement without doing the multiplication.

```clojure
(def form '(* 5 4000))

(first form)          ;; => *
(rest form)           ;; => (5 4000)
(list 'println form)  ;; => (println (* 5 4000))
```

![The original multiplication tree becomes the argument of a new println node.](diagrams/wrapping-an-expression.svg)

The last line **returns a list**. Nothing has been printed yet. How do we get the language to use that list as part of the program?

## Functions and macros

> **Macros allow programmers to introduce abstractions that behave like built-in language constructs.**

Macros provide a mechanism for capturing expressions before their normal evaluation and generating replacement code. This allows programmers to introduce abstractions with evaluation behaviour that would otherwise require special support from the language or explicit cooperation from the caller.

Imagine a checkout that should only print a message when debugging is enabled. Here’s a first attempt using an ordinary function.

```clojure
(defn only-if-fn [condition body]
  (if condition body nil))

(only-if-fn false (println "Hello"))
```

This prints `Hello`. Clojure evaluates the arguments before calling the function. By the time the function checks the condition, `println` has already run and returned `nil`.

A [macro](https://clojure.org/reference/macros) receives the unevaluated forms. It returns a replacement form that the compiler uses in place of the macro call.

```clojure
(defmacro only-if [condition body]
  (list 'if condition body nil))

(macroexpand-1 '(only-if false (println "Hello")))
;; => (if false (println "Hello") nil)

(only-if false (println "Hello"))  ;; => nil, prints nothing
```

The macro puts the print expression inside the true branch of `if`. At runtime, `if` checks the condition and skips that branch. Both calls return `nil`. The difference is whether the message appears.

![The same call treated as a function prints Hello. As a macro it expands into a conditional that skips printing.](diagrams/functional-vs-metaprogramming.svg)

An ordinary function could also delay printing by accepting a zero-argument function, such as `(fn [] (println "Hello"))`, and calling it only when needed. The macro lets callers write the expression directly. For this particular example, Clojure already provides `when`. A custom macro earns its keep when it captures a recurring pattern that would otherwise be awkward to write at every call site.

## What is evaluation?

**Evaluation is the process of determining the value of an expression according to the semantics of a language.**

| Expression | Value |
|---|---|
| `42` | `42` |
| `(+ 2 3)` | `5` |
| `(* (+ 2 3) 4)` | `20` |
| `(+ x 10)` | Depends on the value of `x` |

### The evaluation environment

An **environment** associates names with values. In `(+ x 10)` there are two names to resolve. We usually take the meaning of `+` for granted, but it too names a value, the addition function.

```clojure
(let [x 5]
  (+ x 10))  ;; => 15
```

We can describe a simple evaluator in one line of pseudocode.

```text
eval(expression, environment) → value
```

The **expression** describes the computation. The **environment** supplies the bindings. The **evaluator** decides how to use those bindings to produce a **value**.

### Recursive evaluation

Before we can multiply by four in `(* (+ 2 3) 4)`, we need the value of the first argument. That argument is itself an expression, so we can use the same evaluation procedure again.

```text
       *                  *
      / \                / \
     +   4      →       5   4      →      20
    / \
   2   3
```

For a small arithmetic language, three rules will do.

1. A number evaluates to itself.
2. A symbol evaluates to the value bound to it in the environment.
3. To evaluate a function call, evaluate the operator and its arguments, then apply the resulting function to the argument values.

### The relationship between `eval` and `apply`

```clojure
(+ 2 3)           ;; => 5
(apply + [2 3])   ;; => 5
(eval '(+ 2 3))   ;; => 5
```

The first line is an ordinary function call. On the second line, `apply` already has the addition function and a collection of values. It passes those values as separate arguments. On the third line, `eval` receives a quoted list. It still has to determine what the symbol `+` means.

Here’s how our three rules handle a nested call.

```text
eval((+ (* 2 3) 4))
├── eval(+)             → addition function
├── eval((* 2 3))
│   ├── eval(*)         → multiplication function
│   ├── eval(2)         → 2
│   ├── eval(3)         → 3
│   └── apply(*, [2 3]) → 6
├── eval(4)             → 4
└── apply(+, [6 4])     → 10
```

This trace describes our model. Clojure’s built-in `eval` compiles a form in the current namespace. To experiment with an environment we can pass in as a map, we’ll write our own evaluator.

### Could we write our own evaluator?

First, give our language four arithmetic operations and a variable.

```clojure
(def environment
  {'+ +
   '- -
   '* *
   '/ /
   'x 10})
```

In the first entry, `'+` supplies the symbol we’ll look up. The unquoted `+` supplies the function we’ll find. Each branch of `cond` below implements one of our three evaluation rules.

```clojure
(defn my-eval [expression environment]
  (cond
    (number? expression)
    expression

    (symbol? expression)
    (get environment expression)

    (list? expression)
    (let [operator  (first expression)
          arguments (rest expression)
          operation (my-eval operator environment)
          values    (map #(my-eval % environment) arguments)]
      (apply operation values))))
```

```clojure
(my-eval 42 environment)             ;; => 42
(my-eval 'x environment)             ;; => 10
(my-eval '(+ 2 3) environment)       ;; => 5
(my-eval '(* (+ 2 3) 4) environment) ;; => 20
(my-eval '(* x 5) environment)       ;; => 50
(my-eval '(* x 5) (assoc environment 'x 3)) ;; => 15
```

In the last two calls, the expression stays the same. Changing one binding changes the answer.

This interpreter assumes well-formed arithmetic expressions. Think back to `only-if`. Our function-call rule evaluates every argument, so it would run the very expression we wanted to skip. To support conditionals, we’d need a new rule that evaluates only the selected branch. That choice is ours to make as language designers.

### From arithmetic expressions to business rules

| Concept | Arithmetic language | Discount language |
|---|---|---|
| Expression | `(+ x 10)` | `[:> :full-price-pence 10000]` |
| Environment | `{'x 5, '+ +}` | `{:full-price-pence 12000}` |
| Evaluator | `my-eval` | `interpreter/evaluate` |
| Result | `15` | `true` |

In the arithmetic language, the environment supplies the function bound to `+`. In the discount language, the interpreter itself defines `:>`. The environment only needs to supply facts about the order.

## How does an interpreter differ from a macro?

A **macro** answers “What code should replace this expression?” An **interpreter** answers “What does this expression mean in this context?”

Imagine a promotion that requires more than £100 of full-price items. We’ll write the condition as `[:> :full-price-pence 10000]` and give the same three pieces to a macro and an interpreter.

### A macro builds the comparison

```clojure
(defmacro compile-rule [[op field limit] basket]
  (case op
    :> (list 'clojure.core/> (list field basket) limit)))

(macroexpand-1 '(compile-rule [:> :full-price-pence 10000] cart))
;; => (clojure.core/> (:full-price-pence cart) 10000)
```

We haven’t even defined `cart` yet. The macro can write the comparison because it only needs the **name** that will refer to the basket. The compiler puts the resulting expression where the macro call appeared.

```clojure
(defn qualifies? [cart]
  (compile-rule [:> :full-price-pence 10000] cart))

(qualifies? {:full-price-pence 12000})  ;; => true
```

The macro expands when Clojure compiles `qualifies?`. Each time a customer checks out, the generated comparison runs with that customer’s basket.

### An interpreter performs the comparison

```clojure
(defn interpret [[op field limit] basket]
  (case op
    :> (> (get basket field) limit)))

(def rule [:> :full-price-pence 10000])

(interpret rule {:full-price-pence 12000})  ;; => true
(interpret rule {:full-price-pence 10000})  ;; => false
```

Look at the two `:>` branches. The macro uses `list` to **build an expression containing** `>`. The interpreter **calls** `>` with the actual numbers. That’s why the expansion is code and the interpreter’s result is a Boolean.

Try changing the threshold in `rule`. The next call to `interpret` uses the new value. The compiled `qualifies?` still uses the literal threshold written into its definition. Passing the symbol `rule` to this macro would give it that symbol at expansion time, whereas the function receives the vector it names.

For one fixed comparison, an ordinary function is simpler. The examples deliberately support a single operator so you can see where the work happens.

### Facts as an evaluation environment

Is `x > 100` true? We need a value for `x` to answer. We can use the interpreter above to try the same expression in two environments.

```clojure
(def expression [:> :x 100])

(interpret expression {:x 200})  ;; => true
(interpret expression {:x 100})  ;; => false
```

In the first call, `(get basket field)` becomes `(get {:x 200} :x)`, which returns `200`. The interpreter can now evaluate `(> 200 100)`.

**The facts about an order form the evaluation environment for our discount rules.** Replace `:x` with `:full-price-pence` and the same lookup gives us the amount the customer spent on full-price items. The rule supplies the threshold.

## Designing a language for promotions

A **domain-specific language (DSL)** is a vocabulary and a set of rules for combining it to express ideas in one field. Let’s take one eligibility check from the [discount engine](project.md). A VIP must spend **more than £100** on full-price items to qualify for the 20% offer. We’ll leave coupon interactions and offer selection for later.

### Eligibility as a function

Suppose `order-facts` tells us a VIP spent exactly £100. We only need two facts for this example.

```clojure
(def facts {:vip? true :full-price-pence 10000})

(defn vip-eligible? [facts]
  (and (:vip? facts)
       (> (:full-price-pence facts) 10000)))

(vip-eligible? facts)  ;; => false
```

Calling the function runs the check. Clojure looks up the VIP flag, then evaluates `(> 10000 10000)`. The customer falls a penny short.

Now imagine a colleague asks **“What spending threshold should we display on the promotions page?”** The function’s answer, `false`, doesn’t tell us the threshold. We could give the threshold its own name. What if we also want to know which subtotal to display and whether the threshold is inclusive?

### Eligibility as data

Here’s how I’d answer that question using the rule from [rules.clj](src/rules.clj). Run the following examples in a REPL from the project root.

```clojure
(require '[rules :as rules]
         '[interpreter :as interpreter])

(first rules/vip-rule)  ;; => :and
(nth rules/vip-rule 2)  ;; => [:> :full-price-pence 10000]
```

The third element tells us all three things. The comparison is strict (`:>`), it applies to full-price items (`:full-price-pence`), and the threshold is 10,000 pence. We can read that information before anyone places an order.

I chose a small set of conventions for the language. Each vector starts with an operator, followed by its arguments. The operator determines how to read those arguments.

| Expression | Meaning |
|---|---|
| `[:vip?]` | Read the customer’s VIP status. |
| `[:= :delivery :standard]` | Look up the delivery method and compare it with the literal keyword `:standard`. |
| `[:count :book-prices]` | Count individual full-price books. |
| `[:>= [:count :book-prices] 3]` | Evaluate the nested count and compare it with three. |
| `[:and …]` | Require every child condition to pass. |

## Implementing the interpreter

### How does a vector become a decision?

In [interpreter.clj](src/interpreter.clj), `evaluate` takes the expression apart using `[op & args]`. For `rules/vip-rule`, `op` is `:and` and `args` contains two smaller expressions. The `:and` branch uses `(every? (fn [child] (evaluate child facts)) args)`.

The evaluator calls itself on each child. `every?` stops at the first failure. We can follow the same steps in the REPL for a VIP spending exactly £100.

```clojure
(def at-limit {:vip? true :full-price-pence 10000})

(interpreter/evaluate [:vip?] at-limit)                      ;; => true
(interpreter/evaluate [:> :full-price-pence 10000] at-limit) ;; => false
(interpreter/evaluate rules/vip-rule at-limit)               ;; => false
```

### From eligibility to a saving

What changes when the customer spends one more penny? The answer depends on a second expression, the promotion’s **action**.

```clojure
(:action rules/vip-promotion)  ;; => [:percentage :full-price-pence 20]

(def over-limit (assoc at-limit :full-price-pence 10001))

(interpreter/evaluate rules/vip-rule over-limit)              ;; => true
(interpreter/calculate-discount rules/vip-promotion at-limit)   ;; => 0
(interpreter/calculate-discount rules/vip-promotion over-limit) ;; => 2000
```

`calculate-discount` checks the condition first. If it passes, `interpret-action` calculates 20% of the full-price subtotal. That gives 2,000.2 pence, rounded once to **£20**. The zero at exactly £100 refers only to the VIP offer. The customer still qualifies for the ordinary 10% offer.

### Why the evaluator also returns numbers

The three-for-two book offer revealed a limitation in my first evaluator. I’d assumed that the left side of a comparison would always name a fact. In `[:>= [:count :book-prices] 3]`, the left side is a calculation.

```clojure
(def books {:book-prices [3000 2000 1000]})

(interpreter/evaluate [:count :book-prices] books)           ;; => 3
(interpreter/evaluate rules/book-rule books)                 ;; => true
(interpreter/calculate-discount rules/book-promotion books)  ;; => 1000
```

The evaluator returns `3` to its caller, which can now evaluate `(>= 3 3)`. The action `[:cheapest-free :book-prices 3]` then selects the cheapest copy, saving £10. With six books it would select the two cheapest copies across the whole basket.

## One rule, several interpretations

The engine currently evaluates rules. The diagram shows two more ways I’d like to use the same tree.

![An evaluator, explainer and validator each read the same VIP eligibility tree.](diagrams/one-rule-three-interpreters.svg)

An **explainer** could translate `:>` into “more than” and join the children of `:and` with “and”. A **validator** could flag a misspelt field such as `:full-prce-pence` before checkout. Both could work from the rule alone. Explaining why a particular customer missed out would also require their order facts.

## Interpretation versus compilation

The current interpreter walks the rule tree each time it checks an order. For a promotion that changes rarely, I could instead walk the tree once and generate a function like the `vip-eligible?` function we started with.

The [macro example above](#a-macro-builds-the-comparison) demonstrates this for a single comparison written directly in the source. A macro receives the form at its call site. If I wrote `rules/vip-rule` there, the macro would receive a symbol. For rules loaded at runtime, an ordinary function could take the rule value and build a predicate from it.

I’d keep the interpreter as a reference implementation and check that the generated predicates agree with it, especially at boundaries such as £100 and £100.01.

## Limitations and next steps

The engine calculates savings for one promotion at a time. The next checkout decision is which offers can be combined. For example, a valid CLEARANCE coupon excludes the VIP offer but can still accompany an ordinary full-price discount. The [business requirements](project.md) cover these interactions, tie-breaking and delivery charges.

The [current tests](test/rules_test.clj) cover nested comparisons and selected savings calculations. Offer selection, delivery pricing, English explanations, static validation and a rule compiler remain future work.

[Lessons for General Languages](lessons-for-general-languages.md) explores how these design choices translate to Python, TypeScript, Go and Rust.

## Conclusion

What interested me about Haskell was the idea that I could pass a computation to another function and let it decide when to run it. Lisp prompted a further question. What could I do if I could take that computation apart?

A checkout can use a rule to decide whether a customer qualifies. The same rule records exactly why £100 falls short. Changing a single keyword from `:>` to `:>=` changes the answer without touching the interpreter.

Once we choose the words people can use to express a rule, how those words fit together and what they mean, we’re making the same decisions a language designer makes.

---

[Lisp logo](https://commons.wikimedia.org/wiki/File:Lisp_logo.svg) by Jooja ([CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/)) · [Clojure logo](https://commons.wikimedia.org/wiki/File:Clojure_logo.svg). Both shown in WebP format.
