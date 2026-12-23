# Language Design & Metaprogramming Concepts for General-Purpose Software

This document captures core principles from **Lisp / Clojure** and **language-oriented programming**, framed specifically so they can be applied inside everyday general-purpose languages (like Python, TypeScript, Go, or Rust) as well as Clojure.

> **Goal for AI / Codex Assistants:** When helping build or refactor code in this repository, prioritize **data-driven design**, **explicit AST/rule structures**, and **separating intent (data) from execution (interpreters)** rather than hiding business logic inside deeply nested `if/else` chains or rigid class hierarchies.

---

## 1. Code as Data (Homoiconicity)
* **Core Idea:** In Lisp, code and data share the exact same structure (nested lists). In general-purpose languages, you achieve this by representing complex business logic, workflows, or rules as **plain data structures** (dictionaries, maps, vectors, JSON/EDN) instead of imperative control flow.
* **Why It Matters:**
  * Code locked inside `if/else` blocks can only be *executed*.
  * Logic stored as plain data can be **executed, inspected, logged, serialized to a database, diffed, validated, or translated into human-readable text**.
* **In Practice:**
  * *Instead of:* 200 lines of branching conditionals for pricing, permissions, or state transitions.
  * *Do this:* A declarative data structure describing the rules, paired with small functions that process that structure.

---

## 2. Separating Syntax from Semantics (The Interpreter Pattern)
* **Core Idea:** Language designers split a system into two distinct layers:
  1. **The AST / Data Representation:** *What* the instructions are (pure data, zero side effects).
  2. **The Evaluator / Interpreter:** *How* those instructions are executed.
* **The "Multiple Interpreters" Superpower:** Once your logic is modeled as clean data, you can write multiple independent interpreters over the exact same data structure:
  * **Interpreter A (Evaluator):** Runs the rule against live data (e.g., calculates a shopping cart discount).
  * **Interpreter B (Explainer):** Walks the exact same tree to generate a plain-English explanation for users or audit logs.
  * **Interpreter C (Static Analyzer):** Inspects the tree before execution to catch invalid states, typos, or impossible conditions (e.g., `x > 100 AND x < 50`).

---

## 3. Compile-Time Transformation (Macros vs. Functions)
* **Core Idea:** Standard functions evaluate all their arguments *before* running. Macros (and compile-time code generators) intercept raw, unevaluated syntax trees and rewrite them into optimized code *before* the program runs.
* **When to Use a Macro vs. a Function:**
  * **Rule of Least Power:** *Never use a macro when a standard function or plain data structure will do.*
  * **Reach for macros only when you need to:**
    1. **Control evaluation order** (e.g., short-circuiting, lazy execution, retry blocks, or resource cleanup without forcing callers to wrap everything in `lambda` callbacks).
    2. **Eliminate repetitive boilerplate** by compiling high-level declarative data into fast, specialized native functions at compile time.
    3. **Introduce new binding/scoping rules** tailored to a specific domain.

---

## 4. Domain-Specific Languages (DSLs) vs. Function Composition
* **Function Composition:** Combining standard functions within the host language's existing rules (`filter`, `map`, pipe operators `|>`). Every argument evaluates normally.
* **Embedded DSLs:** Shaping syntax, data structures, or fluent APIs so the code reads directly like the problem domain.
* **Key Design Guardrail:** Keep DSLs small, transparent, and backed by plain data. Avoid "clever" invisible magic that breaks stack traces, IDE tooling, or team readability.

---

## 5. Parse, Don't Validate
* **Core Idea:** Compilers never operate directly on messy raw input strings; they parse input once at the system boundary into a strict, well-formed internal tree (AST) where illegal states cannot be represented.
* **In Practice:**
  * Validate and normalize external JSON, user forms, or rule definitions at the **outer edge** of the application.
  * Keep internal evaluators and business logic clean, pure, and free of defensive `null`/type checks.

---

## 6. Composition Over Configuration (Small Combinators)
* **Core Idea:** Instead of building one monolithic function packed with boolean flags (`process(data, retry=True, log=True, dry_run=False)`), build **tiny, single-purpose functions or wrappers** that snap together cleanly.
* **In Practice:** Each operator or middleware step should do one job, take predictable inputs, and return predictable outputs so new behaviors are created by *combining* existing pieces rather than modifying core logic.

---

## 💡 Quick Checklist for Applying These Ideas
When designing a new module or feature, ask:
1. *Can this complex branching logic be expressed as a plain data table or tree instead?*
2. *If I store this logic as data, what second "interpreter" (explainer, validator, visualizer, compiler) becomes trivial to build?*
3. *Am I keeping pure data transformation separate from side effects (I/O, database calls, network requests)?*
