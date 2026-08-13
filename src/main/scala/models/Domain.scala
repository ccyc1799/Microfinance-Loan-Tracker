//Domain.scala
package models

// ai-assisted: #1
// why: I used AI to generate initial Scala 3/ScalaFX domain model from my full spec, including a sealed Loan trait with concrete subclasses that override calculateInterest.
//sealed trait Loan extends Identified, Repayable:

trait Identified:
  def id: String

trait Repayable:
  def amount: Double
  def repaidAmount: Double
  def remainingBalance: Double = math.max(0.0, totalDue - repaidAmount)
  def isFullyRepaid: Boolean = remainingBalance <= 0.001
  def totalDue: Double

abstract class Person extends Identified:
  def name: String
  def contact: String

case class Borrower(id: String, name: String, contact: String, incomeBracket: String)
    extends Person

case class LoanOfficer(id: String, name: String, contact: String, serviceArea: String)
    extends Person

case class RepaymentScheduleEntry(monthNumber: Int, amountDue: Double)

sealed trait Loan extends Identified, Repayable:
  def loanId: String
  def id: String = loanId
  def borrowerId: String
  def officerId: String
  def amount: Double
  def interestRate: Double
  def termMonths: Int
  def repaidAmount: Double
  def disbursedDate: String
  def calculateInterest: Double
  def totalDue: Double = amount + calculateInterest
  def repaymentSchedule: List[RepaymentScheduleEntry]
  def isAtRisk: Boolean = !isFullyRepaid && (remainingBalance > amount * 0.65 || interestRate >= 0.15)

// Charges simple annual interest for income-generating micro-business loans.
case class MicroBusinessLoan(
    loanId: String, borrowerId: String, officerId: String, amount: Double, interestRate: Double,
    termMonths: Int, repaidAmount: Double, disbursedDate: String
) extends Loan:
  override def calculateInterest: Double = amount * interestRate * termMonths.toDouble / 12.0
  override def repaymentSchedule: List[RepaymentScheduleEntry] =
    InterestCalculator.equalSchedule(totalDue, termMonths)

// Charges a small emergency fee plus interest only after its three-month grace period.
case class EmergencyLoan(
    loanId: String, borrowerId: String, officerId: String, amount: Double, interestRate: Double,
    termMonths: Int, repaidAmount: Double, disbursedDate: String
) extends Loan:
  override def calculateInterest: Double =
    amount * 0.02 + amount * interestRate * math.max(0, termMonths - 3).toDouble / 12.0
  override def repaymentSchedule: List[RepaymentScheduleEntry] =
    InterestCalculator.equalSchedule(totalDue, termMonths)

object InterestCalculator:
  def equalSchedule(totalAmount: Double, months: Int): List[RepaymentScheduleEntry] =
    Option.when(months > 0)((1 to months).toList.map(monthNumber => RepaymentScheduleEntry(monthNumber, totalAmount / months)))
      .getOrElse(List.empty)
  def currency(amount: Double): String = f"RM$amount%.2f"

class InvalidLoanAmountException(message: String) extends Exception(message)

class InsufficientFundsException(message: String) extends Exception(message)

// ai-assisted: #1
// why: My initial prompt to AI also required a generic class for parametric polymorphism
case class Repository[ItemType](
    // Private so callers cannot mutate the stored collection outside repository operations.
    private val items: List[ItemType] = List.empty
):
  def all: List[ItemType] = items
  def add(item: ItemType): Repository[ItemType] = Repository(items :+ item)
  def find(predicate: ItemType => Boolean): Option[ItemType] = items.find(predicate)
  def replace(predicate: ItemType => Boolean, updated: ItemType): Repository[ItemType] =
    Repository(items.map(item => if predicate(item) then updated else item))

object RecordFinder:
  def findById[ItemType <: Identified](items: List[ItemType], targetId: String): Option[ItemType] =
    items.find(item => item.id.equalsIgnoreCase(targetId.trim))

// ai-assisted: #3
// why: I asked AI to move ID generation out of the UI layer and make it reusable across borrowers and loans.
object IdGenerator:
  def next[ItemType](repository: Repository[ItemType], prefix: String, idOf: ItemType => String): String =
    val largestExistingNumber = repository.all.flatMap { item =>
      scala.util.Try(idOf(item).stripPrefix(prefix).toInt).toOption
    }.maxOption.getOrElse(0)
    f"$prefix${largestExistingNumber + 1}%03d"
