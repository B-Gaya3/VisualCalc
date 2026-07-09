# VisualCalc

A JavaFX desktop application combining a **scientific calculator** with a
**polynomial graph visualizer**, built with a hand-written expression
parser (no JavaScript engine) and a clean MVC architecture.

## Tech Stack
- Java 21
- JavaFX 21 (javafx-controls, javafx-graphics)
- Maven
- No Spring Boot, no Scene Builder — UI built 100% programmatically

## Architecture

```
Main -> CalculatorView -> CalculatorController -> Calculator (model)
                                               -> ExpressionEvaluator
                                               -> GraphGenerator
```

| Layer | File | Responsibility |
|---|---|---|
| Entry point | `Main.java` | Launch JavaFX, create Scene/Stage |
| View | `view/CalculatorView.java` | Build UI nodes only, no logic |
| Controller | `controller/CalculatorController.java` | All event handling, wiring |
| Model | `model/Calculator.java` | Business logic (add, factorial, memory...) |
| Utils | `utils/ExpressionEvaluator.java` | Manual recursive-descent parser |
| Utils | `utils/GraphGenerator.java` | Samples polynomial into (x,y) points |

## Features
- Basic + scientific operations: `+ - * / ^ sqrt() ! % ()`
- Expression history
- Memory operations: MC, MR, M+, M-
- Keyboard shortcut: Enter to evaluate
- Polynomial graphing with zoom in/out (e.g. `x^2`, `2*x+5`, `x^3-4*x`)
- Light / Dark theme toggle

## Running the project

```bash
mvn clean javafx:run
```

> Requires a JDK 21 with JavaFX modules available on the network (Maven
> will download `javafx-controls` and `javafx-graphics` from Maven Central
> on first build).

## Example expressions
```
2+3*4
10/5
2^5
sqrt(25)
5!
50%
```

## Example graph inputs
```
x^2
2*x+5
x^3-4*x
```
