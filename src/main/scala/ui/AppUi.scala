package ui

import java.time.LocalDate
import models.*
import scalafx.Includes.*
import scalafx.beans.property.{ObjectProperty, StringProperty}
import scalafx.collections.ObservableBuffer
import scalafx.geometry.Insets
import scalafx.scene.Node
import scalafx.scene.control.*
import scalafx.scene.layout.*
import scalafx.util.StringConverter
import util.{LoanValidator, Persistence}

/** Centralises the light visual language shared by the responsive views. */
object LightTheme:
  val root = "-fx-background-color: #f7f9fc;"
  val card = "-fx-background-color: white; -fx-background-radius: 10; -fx-border-color: #dbe4f0; -fx-border-radius: 10;"
  val primary = "-fx-background-color: #1769aa; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9 14;"
  val title = "-fx-text-fill: #17324d; -fx-font-size: 24px; -fx-font-weight: bold;"
  val subtitle = "-fx-text-fill: #52677d;"

/** Builds the four responsive screens and coordinates UI state with persistence. */
@scala.annotation.nowarn("cat=deprecation")
// ai-assisted: #3
// why: I used AI to simplify the original large UI class into reusable responsive screen-building methods.
class AppUi(initialBorrowers: Repository[Borrower], initialLoans: Repository[Loan]):
  // UI state stays in reactive properties so domain records remain immutable.
  private val borrowersState = ObjectProperty(initialBorrowers)
  private val loansState = ObjectProperty(initialLoans)
  val borrowersBuffer: ObservableBuffer[Borrower] = ObservableBuffer.from(initialBorrowers.all)
  val loansBuffer: ObservableBuffer[Loan] = ObservableBuffer.from(initialLoans.all)
  private val content = new StackPane { padding = Insets(16); style = LightTheme.root }

  val mainLayout: BorderPane = new BorderPane:
    top = navigation()
    center = content
    style = LightTheme.root

  showDashboard()

  private def navigation(): HBox = new HBox:
    spacing = 8
    padding = Insets(12)
    style = "-fx-background-color: white; -fx-border-color: transparent transparent #dbe4f0 transparent;"
    children = Seq(
      new Label { text = "Microfinance Loan Tracker"; style = "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #17324d;" },
      spacer(), navButton("Dashboard", showDashboard()), navButton("Borrowers", showBorrowers()),
      navButton("Loans", showLoans()), navButton("Repayments", showRepayments())
    )

  private def navButton(label: String, action: => Unit): Button = new Button:
    text = label
    onAction = handle { action }

  private def spacer(): Region = new Region:
    HBox.setHgrow(this, Priority.Always)

  private def showDashboard(): Unit = content.children = Seq(dashboard())
  private def showBorrowers(): Unit = content.children = Seq(borrowers())
  private def showLoans(): Unit = content.children = Seq(loans())
  private def showRepayments(): Unit = content.children = Seq(repayments())

  private def page(titleText: String, body: Region): VBox = new VBox:
    spacing = 12
    maxWidth = Double.MaxValue
    maxHeight = Double.MaxValue
    children = Seq(new Label { text = titleText; style = LightTheme.title }, body)
    VBox.setVgrow(body, Priority.Always)

  private def card(nodes: Seq[Node]): VBox = new VBox:
    spacing = 8
    padding = Insets(16)
    style = LightTheme.card
    this.children = nodes

  private def dashboard(): VBox =
    val metrics = new HBox:
      spacing = 12
      children = Seq(metric("Total disbursed", loansState.value.all.map(_.amount).sum), metric("Total repaid", loansState.value.all.map(_.repaidAmount).sum), metric("Active balance", loansState.value.all.map(_.remainingBalance).sum))
    metrics.children.foreach(metricCard => HBox.setHgrow(metricCard, Priority.Always))
    val riskRows = ObservableBuffer.from(loansState.value.all.filter(_.isAtRisk))
    val riskTable = loanTable(riskRows)
    val body = new VBox:
      spacing = 12
      children = Seq(metrics, card(Seq(new Label { text = "Overdue / at-risk loans"; style = "-fx-font-size: 16px; -fx-font-weight: bold;" }, riskTable)))
      VBox.setVgrow(riskTable, Priority.Always)
    page("Community lending overview", body)

  private def metric(label: String, value: Double): VBox = card(Seq(
    new Label { text = label; style = LightTheme.subtitle },
    new Label { text = InterestCalculator.currency(value); style = "-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1769aa;" }
  ))

  private def borrowers(): VBox =
    val nameField = field("Full name")
    val idField = field("Unique borrower ID")
    val contactField = field("Contact number")
    val incomeBox = new ComboBox[String]:
      items = ObservableBuffer("Low", "Lower-middle", "Irregular income")
      value = "Low"
      maxWidth = Double.MaxValue
    val message = messageLabel()
    def submit(): Unit =
      LoanValidator.borrower(nameField.text.value, idField.text.value, contactField.text.value, incomeBox.value.value) match
        case Left(problem) => showError(message, problem.getMessage)
        case Right(borrower) if borrowersState.value.find(_.id.equalsIgnoreCase(borrower.id)).nonEmpty => showError(message, "That borrower ID already exists.")
        case Right(borrower) =>
          val updated = borrowersState.value.add(borrower)
          Persistence.saveBorrowers(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
            borrowersState.value = updated; borrowersBuffer.add(borrower); showSuccess(message, "Borrower registered."); nameField.clear(); idField.clear(); contactField.clear())
    val submitButton = new Button { text = "Register borrower"; style = LightTheme.primary; maxWidth = Double.MaxValue; onAction = handle { submit() } }
    Seq(nameField, idField, contactField).foreach(textField => textField.onAction = handle { submit() })
    val form = card(Seq(sectionLabel("Register borrower"), nameField, idField, contactField, incomeBox, submitButton, message))
    val table = borrowerTable()
    responsive(form, table).pipe(body => page("Borrower management", body))

  private def loans(): VBox =
    val borrowerBox = borrowerSelector()
    val typeBox = new ComboBox[String]:
      items = ObservableBuffer("MicroBusiness", "Emergency")
      value = "MicroBusiness"
      maxWidth = Double.MaxValue
    val idField = field("Loan ID")
    val amountField = field("Principal amount, e.g. 500")
    val rateField = field("Annual rate, e.g. 0.08")
    val termField = field("Term in months")
    val message = messageLabel()
    def submit(): Unit = Option(borrowerBox.value.value) match
      case None => showError(message, "Select a borrower before issuing a loan.")
      case Some(borrower) => LoanValidator.loan(typeBox.value.value, idField.text.value, borrower.id, amountField.text.value, rateField.text.value, termField.text.value, LocalDate.now.toString) match
        case Left(problem) => showError(message, problem.getMessage)
        case Right(loan) if loansState.value.find(_.loanId.equalsIgnoreCase(loan.loanId)).nonEmpty => showError(message, "That loan ID already exists.")
        case Right(loan) =>
          val updated = loansState.value.add(loan)
          Persistence.saveLoans(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
            loansState.value = updated; loansBuffer.add(loan); showSuccess(message, "Loan issued and saved."); idField.clear(); amountField.clear(); rateField.clear(); termField.clear())
    val submitButton = new Button { text = "Issue loan"; style = LightTheme.primary; maxWidth = Double.MaxValue; onAction = handle { submit() } }
    Seq(idField, amountField, rateField, termField).foreach(textField => textField.onAction = handle { submit() })
    val form = card(Seq(sectionLabel("Issue a new loan"), borrowerBox, typeBox, idField, amountField, rateField, termField, submitButton, message))
    responsive(form, loanTable(loansBuffer)).pipe(body => page("Loan portfolio", body))

  private def repayments(): VBox =
    val loanBox = loanSelector()
    val amountField = field("Repayment amount")
    val message = messageLabel()
    val details = new StringProperty(this, "details", "Select a loan to see its balance and repayment schedule.")
    val scheduleRows = ObservableBuffer[RepaymentScheduleEntry]()
    loanBox.value.onChange { (_, _, selectedLoan) =>
      Option(selectedLoan).foreach { loan =>
        details.value = s"${loan.loanId}: ${InterestCalculator.currency(loan.remainingBalance)} remaining of ${InterestCalculator.currency(loan.totalDue)} total due."
        scheduleRows.clear()
        scheduleRows.addAll(loan.repaymentSchedule)
      }
    }
    def submit(): Unit = Option(loanBox.value.value) match
      case None => showError(message, "Select a loan before recording a repayment.")
      case Some(loan) => LoanValidator.repayment(amountField.text.value, loan) match
        case Left(problem) => showError(message, problem.getMessage)
        case Right(paid) =>
          val updatedLoan = updateRepayment(loan, paid)
          val updated = loansState.value.replace(_.loanId == loan.loanId, updatedLoan)
          Persistence.saveLoans(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
            loansState.value = updated; loansBuffer.update(loansBuffer.indexOf(loan), updatedLoan); loanBox.value = updatedLoan; amountField.clear(); showSuccess(message, "Repayment saved; the balance is updated."))
    val submitButton = new Button { text = "Record repayment"; style = LightTheme.primary; maxWidth = Double.MaxValue; onAction = handle { submit() } }
    amountField.onAction = handle { submit() }
    val schedule = scheduleTable(scheduleRows)
    val form = card(Seq(sectionLabel("Record repayment"), loanBox, amountField, submitButton, message))
    val detailCard = card(Seq(sectionLabel("Repayment schedule"), new Label { text <== details; wrapText = true }, schedule))
    VBox.setVgrow(schedule, Priority.Always)
    responsive(form, detailCard).pipe(body => page("Repayments and schedules", body))

  private def responsive(left: Region, right: Region): GridPane = new GridPane:
    hgap = 12; vgap = 12; maxWidth = Double.MaxValue; maxHeight = Double.MaxValue
    columnConstraints = Seq(new ColumnConstraints { percentWidth = 35 }, new ColumnConstraints { percentWidth = 65 })
    add(left, 0, 0); add(right, 1, 0)
    GridPane.setHgrow(left, Priority.Always); GridPane.setHgrow(right, Priority.Always); GridPane.setVgrow(left, Priority.Always); GridPane.setVgrow(right, Priority.Always)

  private def field(prompt: String): TextField = new TextField { promptText = prompt; maxWidth = Double.MaxValue }
  private def sectionLabel(label: String): Label = new Label { text = label; style = "-fx-font-size: 16px; -fx-font-weight: bold;" }
  private def messageLabel(): Label = new Label { wrapText = true; style = LightTheme.subtitle }
  private def showError(label: Label, text: String): Unit = { label.text = text; label.style = "-fx-text-fill: #b42318;" }
  private def showSuccess(label: Label, text: String): Unit = { label.text = text; label.style = "-fx-text-fill: #067647;" }

  private def borrowerSelector(): ComboBox[Borrower] = selector(borrowersBuffer, borrower => s"${borrower.name} (${borrower.id})")
  private def loanSelector(): ComboBox[Loan] = selector(loansBuffer, loan => s"${loan.loanId} - ${InterestCalculator.currency(loan.remainingBalance)} remaining")
  private def selector[ItemType >: Null](choices: ObservableBuffer[ItemType], label: ItemType => String): ComboBox[ItemType] = new ComboBox[ItemType]:
    this.items = choices; maxWidth = Double.MaxValue
    converter = new StringConverter[ItemType]:
      override def toString(item: ItemType): String = Option(item).map(label).getOrElse("")
      override def fromString(value: String): ItemType = choices.find(item => label(item) == value).orNull

  private def borrowerTable(): TableView[Borrower] =
    val table = new TableView[Borrower] { items = borrowersBuffer; columnResizePolicy = TableView.ConstrainedResizePolicy }
    table.columns ++= Seq(column[Borrower]("ID", borrower => borrower.id), column[Borrower]("Name", borrower => borrower.name), column[Borrower]("Contact", borrower => borrower.contact), column[Borrower]("Income", borrower => borrower.incomeBracket))
    table

  private def loanTable(rows: ObservableBuffer[Loan]): TableView[Loan] =
    val table = new TableView[Loan] { items = rows; columnResizePolicy = TableView.ConstrainedResizePolicy }
    table.columns ++= Seq(column[Loan]("Loan ID", loan => loan.loanId), column[Loan]("Borrower", loan => loan.borrowerId), column[Loan]("Type", loan => loan match { case _: EmergencyLoan => "Emergency"; case _ => "Micro-business" }), column[Loan]("Balance", loan => InterestCalculator.currency(loan.remainingBalance)), column[Loan]("Risk", loan => if loan.isAtRisk then "At risk" else "On track"))
    table

  private def scheduleTable(rows: ObservableBuffer[RepaymentScheduleEntry]): TableView[RepaymentScheduleEntry] =
    val table = new TableView[RepaymentScheduleEntry] { items = rows; columnResizePolicy = TableView.ConstrainedResizePolicy }
    table.columns ++= Seq(column[RepaymentScheduleEntry]("Month", entry => entry.monthNumber.toString), column[RepaymentScheduleEntry]("Amount due", entry => InterestCalculator.currency(entry.amountDue)))
    table

  private def column[ItemType](heading: String, extract: ItemType => String): TableColumn[ItemType, String] = new TableColumn[ItemType, String]:
    text = heading
    cellValueFactory = features => new StringProperty(this, heading, extract(features.value))

  private def updateRepayment(loan: Loan, paid: Double): Loan = loan match
    case business: MicroBusinessLoan => business.copy(repaidAmount = business.repaidAmount + paid)
    case emergency: EmergencyLoan => emergency.copy(repaidAmount = emergency.repaidAmount + paid)

extension [ItemType](value: ItemType)
  private def pipe[OutputType](transform: ItemType => OutputType): OutputType = transform(value)
