package models

/**
 * Trait defining the behavior for items that can be repaid.
 * This provides shared, DRY (Don't Repeat Yourself) logic for calculating
 * remaining balances and checking repayment status.
 */
trait Repayable {
  def amount: Double
  def repaidAmount: Double

  /**
   * Calculates the remaining balance on the loan.
   * Ensures that the balance does not fall below zero.
   */
  def remainingBalance: Double = {
    val balance = amount - repaidAmount
    if (balance < 0.0) 0.0 else balance
  }

  /**
   * Checks if the loan is fully repaid.
   */
  def isFullyRepaid: Boolean = remainingBalance <= 0.001
}

/**
 * Abstract class representing a person.
 */
abstract class Person {
  def id: String
  def name: String
  def contact: String
}

/**
 * Case class representing a borrower.
 */
case class Borrower(
    override val id: String,
    override val name: String,
    override val contact: String,
    incomeBracket: String
) extends Person

/**
 * Case class representing a loan officer.
 */
case class LoanOfficer(
    override val id: String,
    override val name: String,
    override val contact: String,
    department: String
) extends Person

/**
 * Case class representing an entry in a loan's repayment schedule.
 */
case class RepaymentScheduleEntry(
    monthNumber: Int,
    amountDue: Double
)

/**
 * Abstract class representing a microfinance loan.
 * Extends the Repayable trait for shared repayment calculations.
 */
abstract class Loan extends Repayable {
  def loanId: String
  def borrowerId: String
  def amount: Double
  def interestRate: Double
  def termMonths: Int
  def repaidAmount: Double
  def disbursedDate: String

  /**
   * Calculates the total interest of this loan.
   */
  def calculateTotalInterest: Double

  /**
   * Generates the list of repayment schedule entries.
   */
  def repaymentSchedule: List[RepaymentScheduleEntry]

  /**
   * Helper to check if a loan is at risk/overdue.
   * A loan is considered at risk if it is not fully repaid and either
   * the principal amount is large or the interest rate is high.
   */
  def isAtRisk: Boolean = {
    !isFullyRepaid && (amount > 10000.0 || interestRate > 0.15)
  }
}

/**
 * Represents a micro-business loan, typically larger amounts with standard flat-rate interest.
 */
case class MicroBusinessLoan(
    override val loanId: String,
    override val borrowerId: String,
    override val amount: Double,
    override val interestRate: Double,
    override val termMonths: Int,
    override val repaidAmount: Double,
    override val disbursedDate: String
) extends Loan {

  /**
   * Calculates standard flat-rate interest based on the loan term.
   */
  override def calculateTotalInterest: Double = {
    amount * interestRate * (termMonths.toDouble / 12.0)
  }

  /**
   * Generates a monthly repayment schedule splitting the principal and interest.
   */
  override def repaymentSchedule: List[RepaymentScheduleEntry] = {
    val totalInterest = calculateTotalInterest
    val totalRepayment = amount + totalInterest
    val monthlyPayment = totalRepayment / termMonths.toDouble
    (1 to termMonths).toList.map { monthNumber =>
      RepaymentScheduleEntry(monthNumber, monthlyPayment)
    }
  }
}

/**
 * Represents an emergency loan, typically smaller amounts with a grace period.
 */
case class EmergencyLoan(
    override val loanId: String,
    override val borrowerId: String,
    override val amount: Double,
    override val interestRate: Double,
    override val termMonths: Int,
    override val repaidAmount: Double,
    override val disbursedDate: String
) extends Loan {

  /**
   * Emergency loans charge a flat fee of 2% of the principal if the term is <= 3 months,
   * otherwise they charge a 2% fee plus simple interest.
   */
  override def calculateTotalInterest: Double = {
    val baseFee = amount * 0.02
    if (termMonths <= 3) {
      baseFee
    } else {
      baseFee + (amount * interestRate * ((termMonths - 3).toDouble / 12.0))
    }
  }

  /**
   * Generates a monthly repayment schedule splitting the principal and interest.
   */
  override def repaymentSchedule: List[RepaymentScheduleEntry] = {
    val totalInterest = calculateTotalInterest
    val totalRepayment = amount + totalInterest
    val monthlyPayment = totalRepayment / termMonths.toDouble
    (1 to termMonths).toList.map { monthNumber =>
      RepaymentScheduleEntry(monthNumber, monthlyPayment)
    }
  }
}

/**
 * Exception thrown when an invalid loan amount is requested.
 */
class InvalidLoanAmountException(message: String) extends Exception(message)

/**
 * Exception thrown when a borrower has insufficient funds or does not meet the repayment conditions.
 */
class InsufficientFundsException(message: String) extends Exception(message)

/**
 * Generic repository class to manage collection operations for any entity type.
 * Implements complete immutability.
 *
 * @param items The internal list of items managed by this repository.
 * @tparam ItemType The type of items in the repository.
 */
case class Repository[ItemType](
    // This private field encapsulates the underlying list of items to prevent direct tampering by external classes and ensure immutability is maintained.
    private val items: List[ItemType] = List.empty
) {

  /**
   * Returns all items currently in the repository.
   */
  def all: List[ItemType] = items

  /**
   * Adds a new item and returns a new Repository instance containing it.
   */
  def add(item: ItemType): Repository[ItemType] = Repository(items :+ item)

  /**
   * Finds an item matching the given predicate.
   */
  def find(predicate: ItemType => Boolean): Option[ItemType] = items.find(predicate)

  /**
   * Filters items based on the given predicate.
   */
  def filter(predicate: ItemType => Boolean): List[ItemType] = items.filter(predicate)

  /**
   * Replaces an item with an updated version based on a predicate, and returns a new Repository.
   */
  def replace(predicate: ItemType => Boolean, updatedItem: ItemType): Repository[ItemType] = {
    val updatedItems = items.map { item =>
      if (predicate(item)) updatedItem else item
    }
    Repository(updatedItems)
  }
}
