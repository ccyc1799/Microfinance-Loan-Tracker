package util

import models.*
import java.io.{File, PrintWriter}
import scala.util.Try
import scala.io.Source

/**
 * Handles persistence of borrowers and loans to CSV files in the resources directory.
 */
object Persistence {

  private val resourcesDirectoryPath: String = "src/main/resources"
  private val borrowersFile: File = new File(s"$resourcesDirectoryPath/borrowers.csv")
  private val loansFile: File = new File(s"$resourcesDirectoryPath/loans.csv")

  /**
   * Initializes the CSV files with headers and seed data if they do not exist.
   */
  def initialize(): Either[Throwable, Unit] = {
    Try {
      val resourcesDir = new File(resourcesDirectoryPath)
      if (!resourcesDir.exists()) {
        resourcesDir.mkdirs()
      }

      if (!borrowersFile.exists()) {
        val writer = new PrintWriter(borrowersFile)
        try {
          writer.println("id,name,contact,incomeBracket")
          // Seed data
          writer.println("B001,John Doe,+123456789,Low")
          writer.println("B002,Jane Smith,+987654321,Medium")
          writer.println("B003,Bob Johnson,+112233445,Low")
        } finally {
          writer.close()
        }
      }

      if (!loansFile.exists()) {
        val writer = new PrintWriter(loansFile)
        try {
          writer.println("loanType,loanId,borrowerId,amount,interestRate,termMonths,repaidAmount,disbursedDate")
          // Seed data
          writer.println("MicroBusinessLoan,L001,B001,5000.0,0.08,12,1200.0,2026-01-15")
          writer.println("EmergencyLoan,L002,B002,1000.0,0.05,3,1000.0,2026-03-10")
          writer.println("MicroBusinessLoan,L003,B003,12000.0,0.12,24,0.0,2026-06-01")
        } finally {
          writer.close()
        }
      }
    }.toEither
  }

  /**
   * Loads all borrowers from the CSV file.
   */
  def loadBorrowers(): Either[Throwable, Repository[Borrower]] = {
    Try {
      if (!borrowersFile.exists()) {
        Repository[Borrower]()
      } else {
        val source = Source.fromFile(borrowersFile)
        try {
          val lines = source.getLines().toList
          if (lines.isEmpty) {
            Repository[Borrower]()
          } else {
            val dataLines = lines.tail
            val parsedBorrowers = dataLines.flatMap { line =>
              val parts = line.split(",", -1).map(_.trim)
              if (parts.length >= 4) {
                Some(Borrower(parts(0), parts(1), parts(2), parts(3)))
              } else {
                None
              }
            }
            Repository[Borrower](parsedBorrowers)
          }
        } finally {
          source.close()
        }
      }
    }.toEither
  }

  /**
   * Saves all borrowers to the CSV file.
   */
  def saveBorrowers(repository: Repository[Borrower]): Either[Throwable, Unit] = {
    Try {
      val writer = new PrintWriter(borrowersFile)
      try {
        writer.println("id,name,contact,incomeBracket")
        repository.all.foreach { borrower =>
          writer.println(s"${borrower.id},${borrower.name},${borrower.contact},${borrower.incomeBracket}")
        }
      } finally {
        writer.close()
      }
    }.toEither
  }

  /**
   * Loads all loans from the CSV file.
   */
  def loadLoans(): Either[Throwable, Repository[Loan]] = {
    Try {
      if (!loansFile.exists()) {
        Repository[Loan]()
      } else {
        val source = Source.fromFile(loansFile)
        try {
          val lines = source.getLines().toList
          if (lines.isEmpty) {
            Repository[Loan]()
          } else {
            val dataLines = lines.tail
            val parsedLoans = dataLines.flatMap { line =>
              val parts = line.split(",", -1).map(_.trim)
              if (parts.length >= 8) {
                val loanType = parts(0)
                val loanId = parts(1)
                val borrowerId = parts(2)
                val amount = parts(3).toDouble
                val interestRate = parts(4).toDouble
                val termMonths = parts(5).toInt
                val repaidAmount = parts(6).toDouble
                val disbursedDate = parts(7)

                loanType match {
                  case "MicroBusinessLoan" =>
                    Some(MicroBusinessLoan(loanId, borrowerId, amount, interestRate, termMonths, repaidAmount, disbursedDate))
                  case "EmergencyLoan" =>
                    Some(EmergencyLoan(loanId, borrowerId, amount, interestRate, termMonths, repaidAmount, disbursedDate))
                  case _ =>
                    None
                }
              } else {
                None
              }
            }
            Repository[Loan](parsedLoans)
          }
        } finally {
          source.close()
        }
      }
    }.toEither
  }

  /**
   * Saves all loans to the CSV file.
   */
  def saveLoans(repository: Repository[Loan]): Either[Throwable, Unit] = {
    Try {
      val writer = new PrintWriter(loansFile)
      try {
        writer.println("loanType,loanId,borrowerId,amount,interestRate,termMonths,repaidAmount,disbursedDate")
        repository.all.foreach { loan =>
          val loanType = loan match {
            case _: MicroBusinessLoan => "MicroBusinessLoan"
            case _: EmergencyLoan     => "EmergencyLoan"
          }
          writer.println(s"$loanType,${loan.loanId},${loan.borrowerId},${loan.amount},${loan.interestRate},${loan.termMonths},${loan.repaidAmount},${loan.disbursedDate}")
        }
      } finally {
        writer.close()
      }
    }.toEither
  }
}
