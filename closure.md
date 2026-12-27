# Clojure fundamentals

## Reading an expression

```clojure
(+ 2 (* 3 4))  ; => 14
```

Read the first item inside each pair of parentheses as the operation. Everything that follows is an argument. Clojure evaluates `(* 3 4)` to get `12`, then adds `2`. This is called *prefix notation*.

```clojure
(+ 1 2 3 4)  ; => 10
(- 5)        ; => -5
(- 10 3)     ; => 7
```

A complete piece of syntax that Clojure can read is called a *form*. A single number is a form, as is an entire function definition. A semicolon starts a comment. In these examples, `; =>` shows the result you'd see in the REPL.

## Basic values

| Example | Meaning |
| --- | --- |
| `42` | Integer |
| `3.14` | Double-precision floating-point number |
| `3.14M` | Arbitrary-precision decimal |
| `2/3` | Exact ratio |
| `\a` | Character |
| `"hello"` | String |
| `true`, `false` | Booleans |
| `nil` | Absence of a value |
| `:name` | Keyword |
| `name` | Symbol |

Division between integers can produce a ratio. Use `quot` for the integer quotient and `rem` for the remainder.

```clojure
(/ 7 2)      ; => 7/2
(/ 7 2.0)    ; => 3.5
(quot 7 2)   ; => 3
(rem 7 2)    ; => 1
(str "a" 1)  ; => "a1"
```

## Symbols, keywords and quoting

A symbol usually refers to something by name. A keyword evaluates to itself. A leading single quote tells Clojure to return the following form without evaluating it.

```clojure
(def colour "blue")

colour      ; => "blue"
:colour     ; => :colour
'colour     ; => colour
(+ 1 2)     ; => 3
'(+ 1 2)    ; => (+ 1 2)
```

The last result is a list containing the symbol `+` and two numbers. You can take it apart with ordinary collection functions.

```clojure
(first '(+ 1 2))  ; => +
(rest '(+ 1 2))   ; => (1 2)
```

## Collections

| Collection | Example | Typical use |
| --- | --- | --- |
| List | `'(1 2 3)` | Work from the front |
| Vector | `[1 2 3]` | Look up items by position |
| Map | `{:x 2 :y 3}` | Look up values by key |
| Set | `#{1 2 3}` | Test membership |

Vectors use zero-based indexing. Commas count as whitespace, so `[1, 2, 3]` and `[1 2 3]` mean the same thing.

```clojure
(nth [10 20 30] 1)         ; => 20
(get {:x 2 :y 3} :x)       ; => 2
(:x {:x 2 :y 3})           ; => 2
(get {:x 2} :y 0)          ; => 0
(contains? #{1 2 3} 2)     ; => true
```

Clojure's standard collections are immutable. An update returns a new value and leaves the original available. Where the new item goes depends on the collection.

```clojure
(def numbers [1 2 3])

(conj numbers 4)      ; => [1 2 3 4]
(conj '(1 2 3) 4)     ; => (4 1 2 3)
(assoc numbers 0 9)   ; => [9 2 3]
numbers               ; => [1 2 3]
```

## Names and scope

`def` gives a value a name in the current namespace. `let` introduces local bindings. Each binding can use the ones above it.

```clojure
(let [width  4
      height (+ width 2)]
  (* width height))  ; => 24
```

You can pick apart a collection while binding names. This is called *destructuring*.

```clojure
(let [[x y] [3 4]]
  (+ x y))  ; => 7

(let [{:keys [x y]} {:x 3 :y 4}]
  (+ x y))  ; => 7
```

The `&` means **bind all remaining elements to the following name**.

```clojure
(let [[op & args] [:> :full-price-pence 10000]]
  [op args])  ; => [:> (:full-price-pence 10000)]
```

## Conditions

Only `false` and `nil` count as false in a condition. Zero, an empty string and an empty collection all count as true.

```clojure
(if 0 :yes :no)       ; => :yes
(if nil :yes :no)     ; => :no
(= 2 (+ 1 1))         ; => true
(< 1 2 3)             ; => true
(and true 42)         ; => 42
(or nil false "ok")   ; => "ok"
```

`if` is a special form. It evaluates only the selected branch. An ordinary function evaluates all its arguments before its body runs.

```clojure
(if true 42 (/ 1 0))  ; => 42
```

For several alternatives, `cond` checks each test in order and returns the result for the first one that succeeds. By convention, `:else` is the final catch-all test. It works because keywords are truthy.

```clojure
(let [n -3]
  (cond
    (neg? n) :negative
    (pos? n) :positive
    :else    :zero))  ; => :negative
```

## Functions

`fn` creates a function. The vector holds its parameters. The last expression in the body supplies the return value.

```clojure
((fn [x] (* x x)) 5)  ; => 25

(defn square [x]
  (* x x))

(square 5)  ; => 25
```

`defn` is a macro. In this example it gives us a shorter way to write `(def square (fn [x] (* x x)))`. Macros receive forms and produce replacement forms before evaluation.

Functions can return other functions. A function that keeps access to local bindings from where it was created is called a *closure*.

```clojure
(defn adder [n]
  (fn [x] (+ x n)))

(def add-ten (adder 10))
(add-ten 3)  ; => 13
```

The call to `adder` has finished by the time we call `add-ten`. The inner function still has access to `n`, which was bound to `10`.

## Sequences

A sequence lets you work through items in order. Many functions accept any collection that can supply a sequence.

```clojure
(map square [1 2 3 4])      ; => (1 4 9 16)
(filter odd? [1 2 3 4])     ; => (1 3)
(reduce + 0 [1 2 3 4])      ; => 10
```

`map` applies a function to each item. `filter` keeps items that pass a test. `reduce` carries a result from one step to the next. Here the running total starts at zero.

`map` and `filter` return lazy sequences. You can even work with an infinite input if you only ask for a finite part of the result.

```clojure
(take 5 (map square (range)))  ; => (0 1 4 9 16)
```

For a short anonymous function, `#(* % %)` means the same thing as `(fn [x] (* x x))`. Use `%1` and `%2` for the first two arguments.

## Repetition with loop and recur

`loop` sets up local bindings. `recur` jumps back to the start with new values for those bindings, in the same order.

```clojure
(loop [n 5
       total 0]
  (if (zero? n)
    total
    (recur (dec n) (+ total n))))  ; => 15
```

After the first pass, `n` is `4` and `total` is `5`. Once `n` reaches zero, the loop returns the total. A call to `recur` must be in tail position, meaning there's no more work to do in that branch after the jump.
