/**persistence*/

package util

import java.nio.charset.StandardCharsets
import java.nio.file.{Files, Path, Paths}
import models.*
import scala.jdk.CollectionConverters.*
import scala.util.Try

/** Reads and writes the application's small CSV data files using guarded operations. */
object Persistence:
  private val resourceFolder: Path = Paths.get("src", "main", "resources")
  private val borrowersPath: Path = resourceFolder.resolve("borrowers.csv")
  private val loansPath: Path = resourceFolder.resolve("loans.csv")
  private val officersPath: Path = resourceFolder.resolve("officers.csv")

  def initialize(): Either[Throwable, Unit] = Try(Files.createDirectories(resourceFolder)).map(_ => ()).toEither

  def loadBorrowers(): Either[Throwable, Repository[Borrower]] =
    read(borrowersPath).map(lines => Repository(lines.drop(1).flatMap(parseBorrower)))

  def loadLoans(): Either[Throwable, Repository[Loan]] =
    read(loansPath).map(lines => Repository(lines.drop(1).flatMap(parseLoan)))

  def loadOfficers(): Either[Throwable, Repository[LoanOfficer]] =
    read(officersPath).map(lines => Repository(lines.drop(1).flatMap(parseOfficer)))

  def saveBorrowers(repository: Repository[Borrower]): Either[Throwable, Unit] =
    write(borrowersPath, "id,name,contact,incomeBracket" :: repository.all.map(borrower => s"${borrower.id},${borrower.name},${borrower.contact},${borrower.incomeBracket}"))

  def saveLoans(repository: Repository[Loan]): Either[Throwable, Unit] =
    write(loansPath, "loanType,loanId,borrowerId,officerId,amount,interestRate,termMonths,repaidAmount,disbursedDate" :: repository.all.map(loan =>
      s"${loanType(loan)},${loan.loanId},${loan.borrowerId},${loan.officerId},${loan.amount},${loan.interestRate},${loan.termMonths},${loan.repaidAmount},${loan.disbursedDate}"))

  private def read(path: Path): Either[Throwable, List[String]] =
    Try(Option.when(Files.exists(path))(Files.readAllLines(path, StandardCharsets.UTF_8).asScala.toList).getOrElse(List.empty)).toEither

  private def write(path: Path, lines: List[String]): Either[Throwable, Unit] =
    Try(Files.write(path, lines.asJava, StandardCharsets.UTF_8)).map(_ => ()).toEither

  private def parseBorrower(line: String): Option[Borrower] = line.split(",", -1).toList match
    case id :: name :: contact :: income :: Nil => LoanValidator.borrower(name, id, contact, income).toOption
    case _ => None

  private def parseOfficer(line: String): Option[LoanOfficer] = line.split(",", -1).toList match
    case id :: name :: contact :: area :: Nil => Some(LoanOfficer(id, name, contact, area))
    case _ => None

  private def parseLoan(line: String): Option[Loan] = line.split(",", -1).toList match
    case loanKind :: loanId :: borrowerId :: officerId :: amount :: rate :: term :: repaid :: date :: Nil =>
      for
        loan <- LoanValidator.loan(if loanKind == "EmergencyLoan" then "Emergency" else "MicroBusiness", loanId, borrowerId, officerId, amount, rate, term, date).toOption
        paid <- Try(repaid.toDouble).toOption
      yield withRepayment(loan, paid)
    case loanKind :: loanId :: borrowerId :: amount :: rate :: term :: repaid :: date :: Nil =>
      parseLoan(s"$loanKind,$loanId,$borrowerId,O001,$amount,$rate,$term,$repaid,$date")
    case _ => None

  private def withRepayment(loan: Loan, paid: Double): Loan = loan match
    case business: MicroBusinessLoan => business.copy(repaidAmount = paid)
    case emergency: EmergencyLoan => emergency.copy(repaidAmount = paid)

  private def loanType(loan: Loan): String = loan match
    case _: MicroBusinessLoan => "MicroBusinessLoan"
    case _: EmergencyLoan => "EmergencyLoan"
