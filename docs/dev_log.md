# Development log
## 2026-07-24
Accepted the GitHub Classroom assignment and cloned the repo into IntelliJ. Set up project structure - created build.sbt with ScalaFX 21 and Scala 3.3.4,
configured folder layout.

## 2026-07-25
Designed the core domain model: sealed trait Loan with MicroBusinessLoan and EmergencyLoan subclasses, Person abstract class with Borrower and LoanOfficer subclasses, and a generic Repository[ItemType].

## 2026-07-28
Wrote a detailed instruction to prompt AI. Built out LoanValidator with Try/Either-based validation for borrower and loan input, and Persistence for CSV read or write for borrowers and loans. Wired everything into a working AppUi with four screens,including dashboard, borrowers,loans and repayments. Verified sbt clean compile runs warning-free.

## 2026-07-29
Reviewed the design against the rubric and found LoanOfficer was defined but never actually used anywhere. Use AI to add officers into Loans screen and dashboard. Checked validation for borrower contact/ID format,added auto-incrementing
borrower's ID, improved borrower profile edit flow. Noticed the Identified trait was an unused abstraction, added a generic RecordFinder.

## 2026-07-30
Refactored ID generation, moved borrower and loan ID generation out of UI layer into a shared, generic IdGenerator. Fix code where AppUi kept two separate copies of the same data.

## 2026-07-31
Found that duplicate borrowers could still be registered and fixed it. Added an edit loan feature using the existing edit borrower pattern. Fixed the repayment schedule not refreshing immediately after a payment was recorded.

## 2026-08-01
Tightened duplicate checks further, borrowers can no longer be registered with a name or contact that already exists. 