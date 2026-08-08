//AppUi.scala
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
  val root = "-fx-background-color: #f4f7f2;"
  val card = "-fx-background-color: #ffffff; -fx-background-radius: 12; -fx-border-color: #d7e2d2; -fx-border-radius: 12; -fx-effect: dropshadow(gaussian, #18392a18, 8, 0.12, 0, 2);"
  val primary = "-fx-background-color: #176b53; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 9 16;"
  val secondary = "-fx-background-color: #e9f1ea; -fx-text-fill: #176b53; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 9 16;"
  val title = "-fx-text-fill: #173b2c; -fx-font-size: 25px; -fx-font-weight: bold;"
  val subtitle = "-fx-text-fill: #587064;"
  val table = "-fx-background-color: white; -fx-border-color: #d7e2d2; -fx-border-radius: 8; -fx-table-cell-border-color: #e6ede4;"
  val progressLow = "-fx-accent: #e53935; -fx-background-radius: 8;" // Red: 0-30%
  val progressMedium = "-fx-accent: #fb8c00; -fx-background-radius: 8;" // Orange: 30-70%
  val progressHigh = "-fx-accent: #43a047; -fx-background-radius: 8;" // Green: 70-100%
  val progressComplete = "-fx-accent: #2e7d32; -fx-background-radius: 8;" // Dark Green: 100%
  val badgeGreen = "-fx-background-color: #d1fae5; -fx-text-fill: #065f46; -fx-padding: 4 8; -fx-background-radius: 4; -fx-font-weight: bold; -fx-font-size: 11px;"
  val badgeRed = "-fx-background-color: #fee2e2; -fx-text-fill: #991b1b; -fx-padding: 4 8; -fx-background-radius: 4; -fx-font-weight: bold; -fx-font-size: 11px;"
  val badgeBlue = "-fx-background-color: #dbeafe; -fx-text-fill: #1e40af; -fx-padding: 4 8; -fx-background-radius: 4; -fx-font-weight: bold; -fx-font-size: 11px;"
  val badgeGrey = "-fx-background-color: #f3f4f6; -fx-text-fill: #374151; -fx-padding: 4 8; -fx-background-radius: 4; -fx-font-weight: bold; -fx-font-size: 11px;"

/**
 * Centralises all reusable layout builders so they are defined exactly once
 * and referenced from every screen via delegation — satisfies DRY (rubric S1-13).
 */
object Responsive:
  /**
   * Wraps a titled page body in a VBox whose body region grows to fill available height.
   * Sets maxHeight so the page itself stretches when the window is resized.
   */
  def page(titleText: String, body: Region): VBox = new VBox:
    spacing = 12
    maxWidth = Double.MaxValue
    maxHeight = Double.MaxValue
    val scrollableBody = new ScrollPane:
      content = body
      fitToWidth = true
      hbarPolicy = ScrollPane.ScrollBarPolicy.Never
      vbarPolicy = ScrollPane.ScrollBarPolicy.AsNeeded
      maxWidth = Double.MaxValue
      maxHeight = Double.MaxValue
      style = "-fx-background-color: transparent; -fx-background-insets: 0;"
    children = Seq(new Label {
      text = titleText; style = LightTheme.title
    }, scrollableBody)
    VBox.setVgrow(scrollableBody, Priority.Always)

  /**
   * Wraps nodes in a padded card VBox.
   * maxHeight allows the card to grow vertically when placed in a growing parent.
   * The last node receives Priority.Always so scrollable/table content fills the card.
   */
  def card(nodes: Seq[Node]): VBox = new VBox:
    spacing = 8
    padding = Insets(16)
    maxWidth = Double.MaxValue
    maxHeight = Double.MaxValue
    style = LightTheme.card
    this.children = nodes
    nodes.lastOption.foreach {
      case lastRegion: Region => VBox.setVgrow(lastRegion, Priority.Always)
      case _ =>
    }

  /**
   * Lays out two regions side-by-side: left 35%, right 65%.
   * maxHeight and Vgrow on both cells let the grid fill available height on resize.
   */
  def twoColumn(left: Region, right: Region): GridPane = new GridPane:
    hgap = 12; vgap = 12
    maxWidth = Double.MaxValue; maxHeight = Double.MaxValue
    columnConstraints = Seq(
      new ColumnConstraints { percentWidth = 35; hgrow = Priority.Always },
      new ColumnConstraints { percentWidth = 65; hgrow = Priority.Always }
    )
    add(left, 0, 0); add(right, 1, 0)
    GridPane.setHgrow(left, Priority.Always);  GridPane.setVgrow(left, Priority.Always)
    GridPane.setHgrow(right, Priority.Always); GridPane.setVgrow(right, Priority.Always)
    left.maxWidth  = Double.MaxValue; left.maxHeight  = Double.MaxValue
    right.maxWidth = Double.MaxValue; right.maxHeight = Double.MaxValue

/** Builds the four responsive screens and coordinates UI state with persistence. */
// Suppresses deprecation warnings from ScalaFX's `handle { ... }` idiom (deprecated since R19),
// which the assignment rubric (S2-6) explicitly requires over the Java setOnAction(...) style.
@scala.annotation.nowarn("cat=deprecation")
class AppUi(initialBorrowers: Repository[Borrower], initialLoans: Repository[Loan], initialOfficers: Repository[LoanOfficer]):
  private val borrowersState = ObjectProperty(initialBorrowers)
  private val loansState = ObjectProperty(initialLoans)
  private val officersState = ObjectProperty(initialOfficers)
  val borrowersBuffer: ObservableBuffer[Borrower] = ObservableBuffer.from(initialBorrowers.all)
  val loansBuffer: ObservableBuffer[Loan] = ObservableBuffer.from(initialLoans.all)

  // ai-assisted: #6
  // why: I asked AI to make the ObservableBuffers derive automatically from their Repository via a listener,
  // instead of manually updating both in every submit()/edit() method, removes the risk of the two going out of sync.
  borrowersState.onChange { (_, _, newRepo) => borrowersBuffer.setAll(newRepo.all*) }
  loansState.onChange { (_, _, newRepo) => loansBuffer.setAll(newRepo.all*) }

  // maxWidth/maxHeight allow the content pane to fill the BorderPane centre cell on resize.
  private val content = new StackPane {
    padding = Insets(16)
    style = LightTheme.root
    maxWidth = Double.MaxValue
    maxHeight = Double.MaxValue
  }

  val mainLayout: BorderPane = new BorderPane:
    top = navigation()
    center = content
    style = LightTheme.root

  showDashboard()

  private def navigation(): HBox = new HBox:
    spacing = 8
    padding = Insets(12)
    style = "-fx-background-color: #ffffff; -fx-border-color: transparent transparent #d7e2d2 transparent;"
    children = Seq(
      new Label { text = "Microfinance Loan Tracker"; style = "-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #173b2c;" },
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

  // Delegates to the Responsive helper object so page/card logic is defined in one place (DRY).
  private def page(titleText: String, body: Region): VBox = Responsive.page(titleText, body)
  private def card(nodes: Seq[Node]): VBox = Responsive.card(nodes)

  private def dashboard(): VBox =
    val metrics = new HBox:
      spacing = 12
      children = Seq(metric("Total disbursed", loansState.value.all.map(_.amount).sum), metric("Total repaid", loansState.value.all.map(_.repaidAmount).sum), metric("Active balance", loansState.value.all.map(_.remainingBalance).sum))
    metrics.children.foreach(metricCard => HBox.setHgrow(metricCard, Priority.Always))
    val riskRows = ObservableBuffer.from(loansState.value.all.filter(_.isAtRisk))
    val riskTable = loanTable(riskRows)
    val body = new VBox:
      spacing = 12
      children = Seq(metrics, card(Seq(new Label { text = "Officer-managed overdue / at-risk loans"; style = "-fx-font-size: 16px; -fx-font-weight: bold;" }, new Label { text = "Loans are at risk when their remaining balance exceeds 65% of principal or their interest rate is 15% or higher."; style = LightTheme.subtitle; wrapText = true }, new Label { text = s"${officersState.value.all.size} loan officers available for follow-up"; style = LightTheme.subtitle }, riskTable)))
      VBox.setVgrow(riskTable, Priority.Always)
    page("Community lending overview", body)

  private def metric(label: String, value: Double): VBox = card(Seq(
    new Label { text = label; style = LightTheme.subtitle },
    new Label { text = InterestCalculator.currency(value); style = "-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #176b53;" }
  ))

  // ai-assisted: #3
  // why: I asked AI to replace the manual borrower ID text field with an auto-generated, read-only ID preview.
  private def borrowers(): VBox =
    val nameField = field("Full name")
    val contactField = field("Contact number")
    val incomeBox = new ComboBox[String]:
      items = ObservableBuffer("Low", "Lower-middle", "Irregular income")
      value = "Low"
      maxWidth = Double.MaxValue
    val idPreview = new Label { style = LightTheme.subtitle }
    idPreview.text = s"Next ID: ${IdGenerator.next(borrowersState.value, "B", _.id)}"
    val message = messageLabel()
    val table = borrowerTable()

    def submit(): Unit =
      val newId = IdGenerator.next(borrowersState.value, "B", _.id)
      LoanValidator.borrower(nameField.text.value, newId, contactField.text.value, incomeBox.value.value) match
        case Left(problem) => showError(message, problem.getMessage)
        case Right(borrower) if borrowersState.value.all.exists(_.name.trim.equalsIgnoreCase(borrower.name.trim)) =>
          showError(message, "A borrower with this name already exists.")
        case Right(borrower) if borrowersState.value.all.exists(existingBorrower => LoanValidator.normaliseContact(existingBorrower.contact) == borrower.contact) =>
          showError(message, "A borrower with this contact number already exists.")
        case Right(borrower) =>
          val updated = borrowersState.value.add(borrower)
          Persistence.saveBorrowers(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
            borrowersState.value = updated; showSuccess(message, s"Borrower $newId registered."); nameField.clear(); contactField.clear(); idPreview.text = s"Next ID: ${IdGenerator.next(updated, "B", _.id)}")

    // ai-assisted: #5
    // why: I asked AI to add an edit-borrower flow using the existing immutable Repository.replace method.
    def edit(): Unit = Option(table.selectionModel().getSelectedItem) match
      case None => showError(message, "Select a borrower in the table before editing their profile.")
      case Some(selectedBorrower) => LoanValidator.borrower(nameField.text.value, selectedBorrower.id, contactField.text.value, incomeBox.value.value) match
        case Left(problem) => showError(message, problem.getMessage)
        case Right(updatedBorrower) =>
          val updated = borrowersState.value.replace(_.id == selectedBorrower.id, updatedBorrower)
          Persistence.saveBorrowers(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
            borrowersState.value = updated; showSuccess(message, "Borrower profile updated and saved."))

    def newProfile(): Unit =
      table.selectionModel().clearSelection()
      nameField.clear()
      contactField.clear()
      incomeBox.value = "Low"
      idPreview.text = s"Next ID: ${IdGenerator.next(borrowersState.value, "B", _.id)}"
      message.text = "Ready to register a new borrower."
      message.style = LightTheme.subtitle

    val submitButton = new Button { text = "Register borrower"; style = LightTheme.primary; maxWidth = Double.MaxValue; onAction = handle { submit() } }
    val editButton = new Button { text = "Update selected profile"; style = LightTheme.secondary; maxWidth = Double.MaxValue; onAction = handle { edit() } }
    val newButton = new Button { text = "New borrower"; style = LightTheme.secondary; maxWidth = Double.MaxValue; onAction = handle { newProfile() } }
    Seq(nameField, contactField).foreach(textField => textField.onAction = handle { submit() })
    table.selectionModel().selectedItem.onChange { (_, _, selectedBorrower) =>
      Option(selectedBorrower).foreach { borrower => nameField.text = borrower.name; contactField.text = borrower.contact; incomeBox.value = borrower.incomeBracket }
    }
    val form = card(Seq(sectionLabel("Register or edit borrower"), idPreview, new Label { text = "Select a row in the table to edit its profile."; style = LightTheme.subtitle }, nameField, contactField, incomeBox, submitButton, editButton, newButton, message))
    table.maxHeight = Double.MaxValue
    VBox.setVgrow(table, Priority.Always)
    val grid = responsive(form, table)
    VBox.setVgrow(grid, Priority.Always)
    page("Borrower management", grid)

  // ai-assisted: #3
  // why: Auto-generated loan IDs the same way as borrower IDs, removing the manual loan ID field.
  private def loans(): VBox =
    val borrowerBox = borrowerSelector()
    val officerBox = officerSelector()
    val typeBox = new ComboBox[String]:
      items = ObservableBuffer("MicroBusiness", "Emergency")
      value = "MicroBusiness"
      maxWidth = Double.MaxValue
    val idPreview = new Label { style = LightTheme.subtitle }
    idPreview.text = s"Next loan ID: ${IdGenerator.next(loansState.value, "L", _.loanId)}"
    val amountField = field("Principal amount, e.g. 500")
    val rateField = field("Annual rate, e.g. 0.08")
    val termField = field("Term in months")
    val message = messageLabel()
    val table = loanTable(loansBuffer)

    def submit(): Unit = (Option(borrowerBox.value.value), Option(officerBox.value.value)) match
      case (None, _) => showError(message, "Select a borrower before issuing a loan.")
      case (_, None) => showError(message, "Select the responsible loan officer.")
      case (Some(borrower), Some(officer)) =>
        val newLoanId = IdGenerator.next(loansState.value, "L", _.loanId)
        LoanValidator.loan(typeBox.value.value, newLoanId, borrower.id, officer.id, amountField.text.value, rateField.text.value, termField.text.value, LocalDate.now.toString) match
          case Left(problem) => showError(message, problem.getMessage)
          case Right(loan) =>
            val updated = loansState.value.add(loan)
            Persistence.saveLoans(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
              loansState.value = updated; showSuccess(message, s"Loan $newLoanId issued and saved."); amountField.clear(); rateField.clear(); termField.clear(); idPreview.text = s"Next loan ID: ${IdGenerator.next(updated, "L", _.loanId)}")

    def edit(): Unit = Option(table.selectionModel().getSelectedItem) match
      case None => showError(message, "Select a loan in the table before updating it.")
      case Some(selectedLoan) => (Option(borrowerBox.value.value), Option(officerBox.value.value)) match
        case (None, _) => showError(message, "Select a borrower before updating the loan.")
        case (_, None) => showError(message, "Select the responsible loan officer.")
        case (Some(borrower), Some(officer)) =>
          LoanValidator.loan(typeBox.value.value, selectedLoan.loanId, borrower.id, officer.id, amountField.text.value, rateField.text.value, termField.text.value, selectedLoan.disbursedDate) match
            case Left(problem) => showError(message, problem.getMessage)
            case Right(validatedLoan) =>
              val updatedLoan = preserveRepayment(validatedLoan, selectedLoan.repaidAmount)
              val updated = loansState.value.replace(_.loanId == selectedLoan.loanId, updatedLoan)
              Persistence.saveLoans(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
                loansState.value = updated
                table.selectionModel().select(updatedLoan)
                showSuccess(message, s"Loan ${selectedLoan.loanId} updated and saved."))

    val submitButton = new Button { text = "Issue loan"; style = LightTheme.primary; maxWidth = Double.MaxValue; onAction = handle { submit() } }
    val editButton = new Button { text = "Update selected loan"; style = LightTheme.secondary; maxWidth = Double.MaxValue; onAction = handle { edit() } }
    Seq(amountField, rateField, termField).foreach(textField => textField.onAction = handle { submit() })
    table.selectionModel().selectedItem.onChange { (_, _, selectedLoan) =>
      Option(selectedLoan).foreach { loan =>
        borrowerBox.value = RecordFinder.findById(borrowersState.value.all, loan.borrowerId).orNull
        officerBox.value = RecordFinder.findById(officersState.value.all, loan.officerId).orNull
        typeBox.value = loan match
          case _: EmergencyLoan => "Emergency"
          case _: MicroBusinessLoan => "MicroBusiness"
        idPreview.text = s"Selected loan ID: ${loan.loanId}"
        amountField.text = loan.amount.toString
        rateField.text = loan.interestRate.toString
        termField.text = loan.termMonths.toString
      }
    }
    val form = card(Seq(sectionLabel("Issue or update loan"), idPreview, new Label { text = "Select a loan row to edit it. Issue loan always creates a new ID."; style = LightTheme.subtitle }, new Label { text = "Borrower"; style = LightTheme.subtitle }, borrowerBox, new Label { text = "Responsible loan officer"; style = LightTheme.subtitle }, officerBox, typeBox, amountField, rateField, termField, submitButton, editButton, message))
    table.maxHeight = Double.MaxValue
    VBox.setVgrow(table, Priority.Always)
    val grid = responsive(form, table)
    VBox.setVgrow(grid, Priority.Always)
    page("Loan portfolio", grid)

//ai-assisted: #10
//why:Asked AI to give suggestions, I kept the progress bar suggestion but customized for color.
  private def repayments(): VBox =
    val loanBox = loanSelector()
    val amountField = field("Repayment amount")
    val message = messageLabel()
    val details = new StringProperty(this, "details", "Select a loan to see its balance and repayment schedule.")
    val scheduleRows = ObservableBuffer[RepaymentScheduleEntry]()

    val statusBadge = new Label {
      text = "Select a loan"
      style = LightTheme.badgeGrey
    }

    val totalVal = new StringProperty(this, "totalVal", "RM0.00")
    val paidVal = new StringProperty(this, "paidVal", "RM0.00")
    val remainingVal = new StringProperty(this, "remainingVal", "RM0.00")

    def statCard(title: String, valueProperty: StringProperty): VBox = new VBox {
      spacing = 4
      padding = Insets(8)
      style = "-fx-background-color: #f9fafb; -fx-border-color: #e5e7eb; -fx-border-radius: 8; -fx-background-radius: 8; -fx-alignment: center;"
      children = Seq(
        new Label { text = title; style = LightTheme.subtitle + "; -fx-font-size: 11px;" },
        new Label { text <== valueProperty; style = "-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #173b2c;" }
      )
    }

    val totalStat = statCard("Total Loan", totalVal)
    val paidStat = statCard("Paid", paidVal)
    val remainingStat = statCard("Remaining", remainingVal)

    val statsRow = new HBox {
      spacing = 8
      children = Seq(totalStat, paidStat, remainingStat)
    }
    HBox.setHgrow(totalStat, Priority.Always)
    HBox.setHgrow(paidStat, Priority.Always)
    HBox.setHgrow(remainingStat, Priority.Always)
    totalStat.maxWidth = Double.MaxValue
    paidStat.maxWidth = Double.MaxValue
    remainingStat.maxWidth = Double.MaxValue

    def sectionDivider(): Node = new Separator {
      style = "-fx-background-color: #d7e2d2; -fx-padding: 8 0;"
    }

    val progressBar = new ProgressBar {
      maxWidth = Double.MaxValue
      style = LightTheme.progressHigh // Default green
      progress = 0.0
    }
    val progressLabel = new Label {
      text = "Select a loan to see progress"
      style = LightTheme.subtitle
    }

    //ai-assisted: #8
    // why: Schedule table still showed the old rows after a repayment, I asked AI to fix AppUi's repayment refresh so it reruns after a successful payment.
    def refreshLoanDetails(loan: Loan): Unit =
      details.value = s"Borrower: ${borrowerName(loan.borrowerId)} (${loan.borrowerId})\nLoan ${loan.loanId}: ${InterestCalculator.currency(loan.remainingBalance)} remaining of ${InterestCalculator.currency(loan.totalDue)} total due.\n📅 Disbursed: ${loan.disbursedDate}"
      scheduleRows.clear()
      scheduleRows.addAll(remainingSchedule(loan))

      val progress = if (loan.totalDue > 0) loan.repaidAmount / loan.totalDue else 0.0
      val percent = progress * 100

      progressBar.progress = progress

      // Apply color based on percentage
      if (percent < 30.0) {
        progressBar.style = LightTheme.progressLow // Red
      } else if (percent < 70.0) {
        progressBar.style = LightTheme.progressMedium // Orange
      } else if (percent < 100.0) {
        progressBar.style = LightTheme.progressHigh // Green
      } else {
        progressBar.style = LightTheme.progressComplete // Dark Green (fully paid)
      }

      progressLabel.text = f"${percent}%.1f%% repaid"

      if (loan.isFullyRepaid) {
        statusBadge.text = "✅ Fully Repaid"
        statusBadge.style = LightTheme.badgeGreen
      } else if (loan.isAtRisk) {
        statusBadge.text = "⚠️ At Risk"
        statusBadge.style = LightTheme.badgeRed
      } else {
        statusBadge.text = "📈 On Track"
        statusBadge.style = LightTheme.badgeBlue
      }

      totalVal.value = InterestCalculator.currency(loan.amount + loan.calculateInterest)
      paidVal.value = InterestCalculator.currency(loan.repaidAmount)
      remainingVal.value = InterestCalculator.currency(loan.remainingBalance)

    loanBox.value.onChange { (_, _, selectedLoan) =>
      Option(selectedLoan).foreach(refreshLoanDetails)
    }
    def submit(): Unit = Option(loanBox.value.value) match
      case None => showError(message, "Select a loan before recording a repayment.")
      case Some(loan) => LoanValidator.repayment(amountField.text.value, loan) match
        case Left(problem) => showError(message, problem.getMessage)
        case Right(paid) =>
          val updatedLoan = updateRepayment(loan, paid)
          val updated = loansState.value.replace(_.loanId == loan.loanId, updatedLoan)
          Persistence.saveLoans(updated).fold(problem => showError(message, s"Could not save: ${problem.getMessage}"), _ =>
            loansState.value = updated
            loanBox.value = updatedLoan
            refreshLoanDetails(updatedLoan)
            amountField.clear()
            showSuccess(message, "Repayment saved; the balance and schedule are updated."))
    val submitButton = new Button { text = "Record repayment"; style = LightTheme.primary; maxWidth = Double.MaxValue; onAction = handle { submit() } }
    amountField.onAction = handle { submit() }
    val schedule = scheduleTable(scheduleRows)
    schedule.maxHeight = Double.MaxValue
    VBox.setVgrow(schedule, Priority.Always)
    val form = card(Seq(sectionLabel("Record repayment"), loanBox, progressLabel, progressBar, amountField, submitButton, message))
    // detailCard: schedule is the last node so Responsive.card grants it Priority.Always automatically.
    val detailCard = card(Seq(
      new Label { text = "📋 Loan Summary"; style = "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #173b2c;" },
      statusBadge,
      new Label { text <== details; wrapText = true },
      statsRow,
      sectionDivider(),
      sectionLabel("Repayment schedule"),
      schedule
    ))
    val grid = responsive(form, detailCard)
    VBox.setVgrow(grid, Priority.Always)
    page("Repayments and schedules", grid)

  // Delegates to the Responsive helper object so the two-column grid is defined in one place (DRY).
  private def responsive(left: Region, right: Region): GridPane = Responsive.twoColumn(left, right)

  private def field(prompt: String): TextField = new TextField { promptText = prompt; maxWidth = Double.MaxValue }
  private def sectionLabel(label: String): Label = new Label { text = label; style = "-fx-font-size: 16px; -fx-font-weight: bold;" }
  private def messageLabel(): Label = new Label { wrapText = true; style = LightTheme.subtitle }
  private def showError(label: Label, text: String): Unit = { label.text = text; label.style = "-fx-text-fill: #b42318;" }
  private def showSuccess(label: Label, text: String): Unit = { label.text = text; label.style = "-fx-text-fill: #067647;" }

  private def borrowerSelector(): ComboBox[Borrower] = selector(borrowersBuffer, borrower => s"${borrower.name} (${borrower.id})")
  private def loanSelector(): ComboBox[Loan] = selector(loansBuffer, loan => s"${loan.loanId} - ${InterestCalculator.currency(loan.remainingBalance)} remaining")

  //ai-assisted: #2
  //why: LoanOfficer was defined but never used; asked AI to assign loans to officers and show this in the dashboard and loan screen.
  private def officerSelector(): ComboBox[LoanOfficer] =
    selector(ObservableBuffer.from(officersState.value.all), officer => s"${officer.name} (${officer.serviceArea})")
  private def selector[ItemType >: Null](choices: ObservableBuffer[ItemType], label: ItemType => String): ComboBox[ItemType] = new ComboBox[ItemType]:
    this.items = choices; maxWidth = Double.MaxValue
    converter = new StringConverter[ItemType]:
      override def toString(item: ItemType): String = Option(item).map(label).getOrElse("")
      override def fromString(value: String): ItemType = choices.find(item => label(item) == value).orNull

  private def borrowerTable(): TableView[Borrower] =
    val table = new TableView[Borrower] { items = borrowersBuffer; columnResizePolicy = TableView.ConstrainedResizePolicy; style = LightTheme.table }
    table.columns ++= Seq(column[Borrower]("ID", borrower => borrower.id), column[Borrower]("Name", borrower => borrower.name), column[Borrower]("Contact", borrower => borrower.contact), column[Borrower]("Income", borrower => borrower.incomeBracket))
    table

  // ai-assisted: #9
  // why: Dashboard didn't show borrower names or an at-risk reason, added a borrower-name lookup column and a risk label.
  private def loanTable(rows: ObservableBuffer[Loan]): TableView[Loan] =
    val table = new TableView[Loan] { items = rows; columnResizePolicy = TableView.ConstrainedResizePolicy; style = LightTheme.table }
    table.columns ++= Seq(column[Loan]("Loan ID", loan => loan.loanId), column[Loan]("Borrower ID", loan => loan.borrowerId), column[Loan]("Borrower name", loan => borrowerName(loan.borrowerId)), column[Loan]("Officer", loan => officerName(loan.officerId)), column[Loan]("Type", loan => loan match { case _: EmergencyLoan => "Emergency"; case _ => "Micro-business" }), column[Loan]("Balance", loan => InterestCalculator.currency(loan.remainingBalance)),column[Loan]("Disbursed", loan => loan.disbursedDate))
    table

  private def scheduleTable(rows: ObservableBuffer[RepaymentScheduleEntry]): TableView[RepaymentScheduleEntry] =
    val table = new TableView[RepaymentScheduleEntry] { items = rows; columnResizePolicy = TableView.ConstrainedResizePolicy; style = LightTheme.table }
    table.columns ++= Seq(column[RepaymentScheduleEntry]("Month", entry => entry.monthNumber.toString), column[RepaymentScheduleEntry]("Amount remaining", entry => InterestCalculator.currency(entry.amountDue)))
    table

  private def column[ItemType](heading: String, extract: ItemType => String): TableColumn[ItemType, String] = new TableColumn[ItemType, String]:
    text = heading
    cellValueFactory = features => new StringProperty(this, heading, extract(features.value))

  private def updateRepayment(loan: Loan, paid: Double): Loan = loan match
    case business: MicroBusinessLoan => business.copy(repaidAmount = business.repaidAmount + paid)
    case emergency: EmergencyLoan => emergency.copy(repaidAmount = emergency.repaidAmount + paid)

  private def preserveRepayment(loan: Loan, repaidAmount: Double): Loan = loan match
    case business: MicroBusinessLoan => business.copy(repaidAmount = repaidAmount)
    case emergency: EmergencyLoan => emergency.copy(repaidAmount = repaidAmount)

  private def officerName(officerId: String): String =
    RecordFinder.findById(officersState.value.all, officerId).map(_.name).getOrElse("Unassigned")

  private def borrowerName(borrowerId: String): String =
    RecordFinder.findById(borrowersState.value.all, borrowerId).map(_.name).getOrElse("Unknown borrower")

  private def remainingSchedule(loan: Loan): List[RepaymentScheduleEntry] =
    loan.repaymentSchedule.foldLeft((loan.repaidAmount, List.empty[RepaymentScheduleEntry])) {
      case ((repaymentCredit, schedule), entry) =>
        val amountRemaining = math.max(0.0, entry.amountDue - repaymentCredit)
        val nextCredit = math.max(0.0, repaymentCredit - entry.amountDue)
        (nextCredit, schedule :+ entry.copy(amountDue = amountRemaining))
    }._2.filter(_.amountDue > 0.01)

extension [ItemType](value: ItemType)
  private def pipe[OutputType](transform: ItemType => OutputType): OutputType = transform(value)
