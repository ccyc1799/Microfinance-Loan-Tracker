package util

import models.*

/**
 * Utility object for validating borrower details, loan applications, and repayments.
 */
object LoanValidator {

  /**
   * Validates borrower registration details.
   */
  def validateBorrower(
      name: String,
      id: String,
      contact: String,
      incomeBracket: String
  ): Either[Throwable, Borrower] = {
    if (name.trim.isEmpty) {
      Left(new IllegalArgumentException("Borrower name cannot be empty."))
    } else if (id.trim.isEmpty) {
      Left(new IllegalArgumentException("Borrower ID cannot be empty."))
    } else if (contact.trim.isEmpty) {
      Left(new IllegalArgumentException("Contact number cannot be empty."))
    } else if (incomeBracket.trim.isEmpty) {
      Left(new IllegalArgumentException("Income bracket cannot be empty."))
    } else {
      Right(Borrower(id.trim, name.trim, contact.trim, incomeBracket.trim))
    }
  }

  /**
   * Validates loan request details and creates the appropriate Loan instance.
   */
  def validateLoan(
      loanType: String,
      loanId: String,
      borrowerId: String,
      amountStr: String,
      interestRateStr: String,
      termMonthsStr: String,
      disbursedDate: String
  ): Either[Throwable, Loan] = {
    for {
      amount <- scala.util.Try(amountStr.toDouble).toEither.left.map(exception =>
        new InvalidLoanAmountException("Loan amount must be a valid number.")
      )
      interestRate <- scala.util.Try(interestRateStr.toDouble).toEither.left.map(exception =>
        new IllegalArgumentException("Interest rate must be a valid number.")
      )
      termMonths <- scala.util.Try(termMonthsStr.toInt).toEither.left.map(exception =>
        new IllegalArgumentException("Term must be a valid number of months.")
      )
      validatedAmount <- {
        if (amount <= 0.0) {
          Left(new InvalidLoanAmountException("Loan amount must be greater than zero."))
        } else if (loanType == "EmergencyLoan" && amount > 2000.0) {
          Left(new InvalidLoanAmountException("Emergency Loan amount cannot exceed $2,000."))
        } else if (loanType == "MicroBusinessLoan" && amount > 25000.0) {
          Left(new InvalidLoanAmountException("Micro-Business Loan amount cannot exceed $25,000."))
        } else {
          Right(amount)
        }
      }
      validatedRate <- {
        if (interestRate < 0.0 || interestRate > 1.0) {
          Left(new IllegalArgumentException("Interest rate must be between 0.0 and 1.0 (e.g., 0.08 for 8%)."))
        } else {
          Right(interestRate)
        }
      }
      validatedTerm <- {
        if (termMonths <= 0) {
          Left(new IllegalArgumentException("Loan term must be at least 1 month."))
        } else {
          Right(termMonths)
        }
      }
    } yield {
      if (loanType == "EmergencyLoan") {
        EmergencyLoan(loanId, borrowerId, validatedAmount, validatedRate, validatedTerm, 0.0, disbursedDate)
      } else {
        MicroBusinessLoan(loanId, borrowerId, validatedAmount, validatedRate, validatedTerm, 0.0, disbursedDate)
      }
    }
  }

  /**
   * Validates a loan repayment transaction.
   */
  def validateRepayment(
      amountStr: String,
      loan: Loan,
      availableWalletBalance: Double
  ): Either[Throwable, Double] = {
    for {
      amount <- scala.util.Try(amountStr.toDouble).toEither.left.map(exception =>
        new IllegalArgumentException("Repayment amount must be a valid number.")
      )
      validatedAmount <- {
        if (amount <= 0.0) {
          Left(new IllegalArgumentException("Repayment amount must be positive."))
        } else if (amount > loan.remainingBalance) {
          Left(new InsufficientFundsException("Repayment amount exceeds the remaining loan balance."))
        } else if (amount > availableWalletBalance) {
          Left(new InsufficientFundsException("Repayment amount exceeds the borrower's wallet balance."))
        } else {
          Right(amount)
        }
      }
    } yield validatedAmount
  }
}
