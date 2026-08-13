/**loan validator*/

package util

import models.*
import scala.util.Try

/** Validates user-entered details before immutable domain objects are created. */
object LoanValidator:
  private def nonBlank(value: String, label: String): Either[Throwable, String] =
    Option(value.trim).filter(_.nonEmpty).toRight(IllegalArgumentException(s"$label is required."))

  private def decimal(value: String, label: String): Either[Throwable, Double] =
    Try(value.trim.toDouble).toEither.left.map(_ => IllegalArgumentException(s"$label must be a number."))

  // ai-assisted: #7
  // why: I asked AI to generate contact validation.
  /** Converts display formatting into one canonical phone value for validation and duplicate checks. */
  def normaliseContact(contact: String): String = contact.filter(_.isDigit)

  // ai-assisted: #3
  // why: I asked AI to remove manual ID format validation since IDs are now auto-generated, never user-typed.

  // ai-assisted: #4
  // why: I asked AI to validate contact numbers, then rewrote the regex to match Malaysian mobile format instead of the generic check it gave.
  def borrower(name: String, id: String, contact: String, income: String): Either[Throwable, Borrower] =
    for
      validName <- nonBlank(name, "Name")
      validContact <- nonBlank(normaliseContact(contact), "Contact")
      validIncome <- nonBlank(income, "Income bracket")
      formatContact <- Either.cond(validContact.matches("^(01[0-9]{8,9}|0[3-9][0-9]{7,8})$"), validContact, IllegalArgumentException("Invalid phone number format. Example: 0123456789."))
    yield Borrower(id, validName, formatContact, validIncome)

  def loan(loanType: String, loanId: String, borrowerId: String, officerId: String, amountText: String, rateText: String, termText: String, date: String): Either[Throwable, Loan] =
    for
      amount <- decimal(amountText, "Loan amount")
      rate <- decimal(rateText, "Interest rate")
      term <- Try(termText.trim.toInt).toEither.left.map(_ => IllegalArgumentException("Term must be a whole number."))
      validAmount <- Either.cond(amount > 0 && amount <= 25000, amount, InvalidLoanAmountException("Loan amount must be between RM0.01 and RM25,000."))
      validRate <- Either.cond(rate >= 0 && rate <= 0.30, rate, IllegalArgumentException("Interest rate must be from 0 to 0.30."))
      validTerm <- Either.cond(term > 0 && term <= 60, term, IllegalArgumentException("Term must be from 1 to 60 months."))
      validLoan <- loanType match
        case "Emergency" if validAmount > 2000 => Left(InvalidLoanAmountException("Emergency loans cannot exceed RM2,000."))
        case "Emergency" => Right(EmergencyLoan(loanId, borrowerId, officerId, validAmount, validRate, validTerm, 0, date))
        case _ => Right(MicroBusinessLoan(loanId, borrowerId, officerId, validAmount, validRate, validTerm, 0, date))
    yield validLoan

  def repayment(amountText: String, loan: Loan): Either[Throwable, Double] =
    decimal(amountText, "Repayment amount").flatMap { amount =>
      Either.cond(amount > 0 && amount <= loan.remainingBalance, amount,
        InsufficientFundsException("Repayment must be positive and no more than the remaining balance."))
    }
