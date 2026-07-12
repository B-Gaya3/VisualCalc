# VisualCalc

A JavaFX desktop application combining a **scientific calculator** with a **graph
visualizer** for expressions, equations, and inequalities. Built with a
hand-written recursive-descent parser (no JavaScript engine) and a clean MVC
architecture.

![VisualCalc logo](src/main/resources/images/logo.png)

## Tech Stack

| Item | Value |
|------|-------|
| Language | Java 21 |
| UI | JavaFX 21 (`javafx-controls`, `javafx-graphics`) |
| Build | Maven |
| Architecture | MVC — View / Controller / Model + utils |
| Parsing | Custom recursive-descent interpreter (no external math library) |

## Features

### Scientific calculator
- Basic operations: `+` `-` `*` `/` `^` `()` `%`
- Functions: `sqrt()`, `sin()`, `cos()`, `tan()` (radians)
- Factorial: `5!`
- Percent: `50%` → `0.5`
- Implicit multiplication: `9(3+1)` → `36`
- Expression history
- Memory: MC, MR, M+, M−
- Keyboard: **Enter** to evaluate
- Light / dark theme toggle
- Full error messages (wrap instead of truncating)

### Graph visualizer
Open the graph panel with **View Graph**. The graph field accepts three kinds of
input:

| Input type | Example | What it does |
|------------|---------|--------------|
| **Expression** | `x^2`, `2*sin(y)`, `sin(t)` | Plots output vs the variable used |
| **Equation** | `x^2=9`, `9*x+x^4=90`, `9x+8y=90` | Plots curves; marks intersections (1 var) or traces the solution line (2 vars) |
| **Inequality** | `x^2<9`, `2>x`, `x+y<10` | Shades intervals (1 var) or regions (2 vars) |

### Variables
- Any single-letter variable works: `x`, `y`, `z`, `t`, `u`, …
- **One variable** → plot `f(var)` vs that variable
- **Two variables in an equation** → draw the solution curve (e.g. `9x+8y=90`)
- **Two variables in an inequality** → shade the region where it holds
- **Three or more variables** → not supported on a flat 2D graph

### Desktop app (offline)
Package as a standalone Windows app with bundled Java runtime — no Maven or
JDK needed to run after building.

## Architecture

```
Main
 └── CalculatorView          (UI layout only)
 └── CalculatorController    (events, drawing, wiring)
      ├── Calculator         (memory register)
      ├── ExpressionEvaluator (tokenizer + recursive-descent parser)
      ├── GraphGenerator      (samples curves for the canvas)
      ├── EquationSolver      (sign-flip scan + bisection for roots)
      ├── InequalityEvaluator (interval / region shading)
      └── VariableHelper      (detects variables, picks graph mode)
```

| Layer | File | Responsibility |
|-------|------|----------------|
| Entry | `Main.java` | Launch JavaFX, set window icon |
| View | `view/CalculatorView.java` | Build UI nodes, themes, logo |
| Controller | `controller/CalculatorController.java` | Keypad, graph drawing, errors |
| Model | `model/Calculator.java` | Memory (MC/MR/M+/M−) |
| Utils | `utils/ExpressionEvaluator.java` | Parse & evaluate expressions |
| Utils | `utils/GraphGenerator.java` | Sample (x, y) points and implicit curves |
| Utils | `utils/EquationSolver.java` | Numerical root-finding for equations |
| Utils | `utils/InequalityEvaluator.java` | Find intervals / regions for inequalities |
| Utils | `utils/VariableHelper.java` | Variable detection and axis selection |

### Parser design

`ExpressionEvaluator` uses a two-stage interpreter:

1. **Tokenizer** — string → tokens (numbers, operators, functions, variables)
2. **Recursive-descent parser** — tokens → `double`

Grammar (simplified):

```
expression := term (('+' | '-') term)*
term       := factor (('*' | '/' | '%') factor)*   // + implicit multiplication
factor     := unary ('^' factor)?                    // right-associative
unary      := '-' unary | postfix
postfix    := primary ('!' | '%')*
primary    := NUMBER | VARIABLE | '(' expression ')' | FUNC '(' expression ')'
```

Graph-related code shares one substitution path via `evaluateWithVariable()` /
`evaluateWithVariables()` instead of duplicating regex logic.

## Running from source (development)

**Requirements:** JDK 21, Maven

```bash
mvn clean javafx:run
```

Maven downloads JavaFX from Maven Central on first build.

The app opens calculator-only (~400 px wide). Click **View Graph** to expand to
the two-pane layout (~800 px).

## Building a desktop app (Windows)

**Requirements:** JDK 21 **full install** (includes `jpackage`), Maven, PowerShell

### Quick build

From the project root:

```powershell
# Portable app folder (copy anywhere, run offline)
.\package-app.ps1

# Portable app + desktop shortcut with logo
.\package-app.ps1 -DesktopShortcut

# Windows installer (.exe) with Start menu + desktop shortcut
.\package-app.ps1 -Installer
```

### Output

| Mode | Location |
|------|----------|
| Portable app | `target\dist\VisualCalc\VisualCalc.exe` |
| Installer | `target\dist\VisualCalc-1.0.exe` |

The portable folder includes a bundled Java runtime (`runtime\`) and app JARs
(`app\`). **Keep the whole folder together** — do not move only the `.exe`.

### Desktop shortcut

After building with `-DesktopShortcut`, a **VisualCalc** shortcut appears on
your desktop. Double-click to launch offline.

To create one manually: right-click `VisualCalc.exe` → **Send to** →
**Desktop (create shortcut)**.

### Custom app icon

1. Replace `src/main/resources/images/logo.png` with your logo
2. Delete `logo.ico` (or let the script regenerate it from the PNG)
3. Re-run `.\package-app.ps1 -DesktopShortcut`

Windows uses `.ico` for desktop/taskbar icons; the build script creates it
automatically from `logo.png` if missing.

### Troubleshooting packaging

**App does not open when double-clicked**

- The packaged runtime may be incomplete if **Windows Defender** blocked
  `jpackage`. Add an exclusion for the project folder (`D:\VisualCalc`) in
  **Windows Security → Virus & threat protection → Exclusions**, then rebuild:
  ```powershell
  .\package-app.ps1 -DesktopShortcut
  ```
- Verify `target\dist\VisualCalc\runtime\bin\java.exe` exists after building.
  If missing, rebuild with Defender exclusion enabled.

**PowerShell script blocked**

```powershell
Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
# or
powershell -ExecutionPolicy Bypass -File .\package-app.ps1 -DesktopShortcut
```

**No `.exe` visible in File Explorer**

Windows may hide extensions. Enable **View → File name extensions**, or look
for the file named **VisualCalc** with type **Application**.

## Example calculator inputs

```
2+3*4          → 14
2^5            → 32
sqrt(25)       → 5
sin(0)         → 0        (radians)
cos(0)         → 1
5!             → 120
50%            → 0.5
89*4%          → 3.56
```

> **Note:** `sin(67)` uses **radians**, not degrees. For degrees use
> `sin(67*3.14159/180)`.

## Example graph inputs

### Expressions (one variable)
```
x^2
2*x+5
sin(x)
2*sin(y)
sin(u)
```

### Equations
```
x^2=9
9*x+x^4=90
y^2=9
9x+8y=90
```

### Inequalities
```
x^2<9
2>x
y^2<9
x+y<10
```

## Project structure

```
VisualCalc/
├── pom.xml
├── package-app.ps1              # Windows desktop packaging script
├── README.md
└── src/main/
    ├── java/com/visualcalc/
    │   ├── Main.java
    │   ├── controller/CalculatorController.java
    │   ├── model/Calculator.java
    │   ├── view/CalculatorView.java
    │   └── utils/
    │       ├── ExpressionEvaluator.java
    │       ├── GraphGenerator.java
    │       ├── EquationSolver.java
    │       ├── InequalityEvaluator.java
    │       └── VariableHelper.java
    └── resources/images/
        ├── logo.png
        └── logo.ico
```

## License

This project is provided as-is for educational and personal use.
