# LHM Process Treatment Payment

Java implementation of the **Process Treatment Payment** use case of the LH Medical Company (LHM) case study.
Coursework for *Applied Software Engineering* (CP6UA19O), Assignment 2 Element 1, University of West London.

The code follows my Assignment 1 UML design (class, sequence and Bridge pattern diagrams) and adds
OCL business rules (checked at run time) and JUnit 4 unit tests.

## What is in the project

| Folder | Content |
|---|---|
| `src/lhm/model` | Client, Treatment, TreatmentItem and subclasses, Invoice, InsurancePolicy, Insurer, Practitioner |
| `src/lhm/payment` | Payment (Bridge abstraction), ClientPayment, InsurancePayment, PaymentProcessor and the three processors |
| `src/lhm/service` | LHMSystem (system class / facade), notification classes |
| `src/lhm/ocl` | `Ocl` helper and `OclViolationException` (executable OCL pre / post / inv) |
| `src/lhm/app` | `DemoMain` (seed data and demo scenarios) |
| `test/lhm` | 59 JUnit 4 tests |
| `lib` | `junit-4.13.2.jar` and `hamcrest-core.jar` |

## Requirements

JDK 8 or later (tested with JDK 21). No build tool is needed.

## Run in Visual Studio Code

1. Install the *Extension Pack for Java*.
2. Open this folder (File > Open Folder).
3. Run `src/lhm/app/DemoMain.java` (Run above `main`, or F5) to see the demo scenarios.
4. Open the Testing view and choose Run All: 59 tests pass.

## Run from the command line

Linux / macOS (on Windows use `;` instead of `:` in the class path):

```
javac -d bin -cp "lib/*" $(find src test -name "*.java")
java -cp bin lhm.app.DemoMain
java -cp "bin:lib/*" org.junit.runner.JUnitCore lhm.CostCalculationTest lhm.PaymentFlowTest lhm.OclConstraintTest lhm.BridgePatternTest
```
