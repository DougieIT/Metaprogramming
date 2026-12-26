# Metaprogramming Explained

I first became interested in language design at the University of Edinburgh, where [Philip Wadler](https://royalsociety.org/people/philip-wadler-36242/) taught me Haskell. What stuck with me was the difference between describing a calculation as a sequence of changes to state and describing it as a composition of functions.

That distinction reminded me of two fundamental models of computation, Alan Turing’s Turing machine and Alonzo Church’s lambda calculus. They describe computation in very different ways, yet [both can compute the same class of functions](https://plato.stanford.edu/entries/church-turing/).

There is another fork in the road in the history of programming languages that I find equally interesting. You can see it in two of the oldest high-level languages still in widespread use, FORTRAN (1957) and Lisp (1958). John Backus and his team at IBM developed [FORTRAN](https://www.computerhistory.org/timeline/software-languages/) to make it easier to express mathematical calculations. [John McCarthy developed Lisp](https://pages.cs.wisc.edu/~horwitz/CS704-NOTES/PAPERS/mccarthy.pdf) to explore symbolic computation and artificial intelligence.

One design decision in Lisp particularly interests me. Lisp uses familiar data structures such as lists and symbols to represent the structure of its own code. This property is known as **homoiconicity**.

## What is metaprogramming?

**Metaprogramming is writing programs that inspect, generate or transform other programs, including themselves.** A tool that adds logging to every function in a file is doing metaprogramming.

This requires no new model of computation. The interesting question is how easily a programmer can get hold of the structure of a program and work with it. I’ll use Clojure, a dialect of Lisp, because the examples are short enough to see what’s happening.

## How programming languages represent code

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

## From functions to a domain-specific language

A **domain-specific language (DSL)** is a vocabulary and a set of rules for combining it to express ideas in one field. Functional languages are particularly good at this. Imagine defining a few functions that combine eligibility checks for the [discount engine](project.md).

```clojure
;; Illustrative API. Each check is a function that accepts a basket.
(all-of vip? weekend? (spend-over 10000))
```

If `all-of` returns a function that tests a basket, you already have a small language for writing promotions. You can build it entirely from ordinary functions.

The difficulty appears when someone asks **“Can we explain this promotion before we have a basket?”** If all you kept was a function that returns true or false, calling it won’t reliably tell you which checks it contains. You could design those functions to retain that information. Another option is to keep the rule as a tree.

```clojure
[:and
 [:vip?]
 [:weekend?]
 [:> :full-price-pence 10000]]
```

The square brackets are ordinary Clojure vectors. We give them meaning by agreeing that the first item names an operation and the remaining items are its arguments. For example, `:and` requires every child rule to pass. That agreement gives us a small language that a program can read.

### One rule, several interpretations

> **Evaluation is an interpretation of an expression according to a particular set of semantics.** Programming languages provide a default set of evaluation semantics. By representing computations as data, we can define our own interpreters, each evaluating the same structure according to a different set of rules.

Think of the number `10000`. A price formatter can display it as £100.00 and a calculator can add it to a subtotal. Both use the same value. We can do something similar with a description of a computation.

![An evaluator, explainer and validator each read the same VIP weekend eligibility tree.](diagrams/one-rule-three-interpreters.svg)

Consider a VIP spending exactly £100 on Saturday. The evaluator returns `false`. The explainer can tell the customer why, because the tree preserves the distinction between **over £100** and **at least £100**. The validator can check that the comparison makes sense before anyone places an order.

**Functions let us reuse computations. Interpreters let us reuse interpretations.**

Wherever `:and` appears, the evaluator checks whether all its child rules pass. The explainer joins their descriptions with “and”. Once each interpreter knows how to handle `:and`, it can apply that same logic to new combinations of familiar rules.

## Choosing an approach

- Use an ordinary function when you need a result and the arguments can be evaluated up front.
- Keep an explicit representation when you need to inspect, explain, validate or translate the same rule.
- Consider a macro when callers need new syntax or control over which expressions run.

[Lessons for General Languages](lessons-for-general-languages.md) explores how these ideas apply in Python, TypeScript, Go, Rust and Clojure.

---

## 💡 Quick Checklist for Applying These Ideas
When designing a new module or feature, ask:
1. *Can this complex branching logic be expressed as a plain data table or tree instead?*
2. *If I store this logic as data, which other tools could reuse it?*
3. *Am I keeping pure data transformation separate from side effects (I/O, database calls, network requests)?*

## Conclusion

What interested me about Haskell was the idea that I could pass a computation to another function and let it decide when to run it. Lisp prompted a further question. What could I do if I could take that computation apart?

A checkout can use a rule to decide whether a customer qualifies. With the rule’s structure available, we can also explain why £100 falls short, change the threshold or generate the code that performs the check.

Once we choose the words people can use to express a rule, how those words fit together and what they mean, we’re making the same decisions a language designer makes.
