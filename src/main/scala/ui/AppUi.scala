package ui

import scalafx.application.Platform
import scalafx.collections.ObservableBuffer
import scalafx.Includes.*
import scalafx.geometry.Insets
import scalafx.scene.control.*
import scalafx.scene.layout.*
import scalafx.beans.property.{ObjectProperty, StringProperty}
import scalafx.beans.binding.Bindings
import models.*
import util.*

/**
 * Modern CSS-based style configuration values used across the application.
 */
object StyleConfig {
  val windowBackground: String = "-fx-background-color: #1a202c;"
  val sidebarBackground: String = "-fx-background-color: #2d3748;"
  val cardBackground: String = "-fx-background-color: #2d3748; -fx-background-radius: 8px;"
  val textSecondary: String = "-fx-text-fill: #a0aec0;"
  val buttonPrimary: String = "-fx-background-color: #3182ce; -fx-text-fill: #ffffff; -fx-font-weight: bold; -fx-background-radius: 4px; -fx-padding: 8 16 8 16;"
  val textFieldStyle: String = "-fx-background-color: #1a202c; -fx-text-fill: #ffffff; -fx-prompt-text-fill: #718096; -fx-border-color: #4a5568; -fx-border-radius: 4px; -fx-background-radius: 4px; -fx-padding: 6;"
}

/**
 * Handles the generation of the user interface for the Microfinance Loan Tracker application.
 * Manages view transitions and triggers validations/persistence on form submission.
 */
@scala.annotation.nowarn("cat=deprecation")
class AppUi(
    private var borrowersRepo: Repository[Borrower],
    private var loansRepo: Repository[Loan]
) {

  // We convert our immutable repositories to ScalaFX ObservableBuffers to bind them to UI controls
  val borrowersBuffer: ObservableBuffer[Borrower] = ObservableBuffer.from(borrowersRepo.all)
  val loansBuffer: ObservableBuffer[Loan] = ObservableBuffer.from(loansRepo.all)

  // Dynamic buffer for displaying the selected loan's repayment schedule
  private val repaymentScheduleBuffer: ObservableBuffer[RepaymentScheduleEntry] = ObservableBuffer[RepaymentScheduleEntry]()

  // Content area that switches depending on active screen
  private val contentArea: VBox = new VBox {
    spacing = 15
    padding = Insets(15)
    style = StyleConfig.windowBackground
  }

  // The main layout containing sidebar and content area
  val mainLayout: BorderPane = new BorderPane {
    left = buildSidebar()
    center = contentArea
    style = StyleConfig.windowBackground
  }

  // Set the default screen to Dashboard on start
  switchToDashboard()

  private def switchToDashboard(): Unit = {
    contentArea.children = Seq(buildDashboard())
  }

  private def switchToBorrowers(): Unit = {
    contentArea.children = Seq(buildBorrowersScreen())
  }

  private def switchToLoans(): Unit = {
    contentArea.children = Seq(buildLoansScreen())
  }

  private def switchToRepayments(): Unit = {
    contentArea.children = Seq(buildRepaymentsScreen())
  }

  private def createMetricCard(title: String, value: String, valueColor: String): VBox = {
    new VBox {
      spacing = 5
      padding = Insets(12)
      style = StyleConfig.cardBackground + "; -fx-effect: dropshadow(three-pass-box, rgba(0,0,0,0.1), 10, 0, 0, 0);"
      minWidth = 160
      children = Seq(
        new Label {
          text = title
          style = "-fx-text-fill: #a0aec0; -fx-font-size: 11px; -fx-font-weight: bold;"
        },
        new Label {
          text = value
          style = s"-fx-text-fill: $valueColor; -fx-font-size: 20px; -fx-font-weight: bold;"
        }
      )
    }
  }

  private def buildSidebar(): VBox = {
    val titleLabel = new Label {
      text = "Microfinance\nLoan Tracker"
      style = "-fx-text-fill: #ffffff; -fx-font-size: 18px; -fx-font-weight: bold; -fx-text-alignment: center;"
    }

    val dashboardButton = new Button {
      text = "Dashboard"
      maxWidth = Double.MaxValue
      style = "-fx-background-color: transparent; -fx-text-fill: #e2e8f0; -fx-alignment: BASELINE_LEFT; -fx-font-size: 14px; -fx-padding: 10 15 10 15; -fx-background-radius: 4px;"
      onAction = handle { switchToDashboard() }
    }

    val borrowersButton = new Button {
      text = "Borrowers"
      maxWidth = Double.MaxValue
      style = "-fx-background-color: transparent; -fx-text-fill: #e2e8f0; -fx-alignment: BASELINE_LEFT; -fx-font-size: 14px; -fx-padding: 10 15 10 15; -fx-background-radius: 4px;"
      onAction = handle { switchToBorrowers() }
    }

    val loansButton = new Button {
      text = "Loans Portfolio"
      maxWidth = Double.MaxValue
      style = "-fx-background-color: transparent; -fx-text-fill: #e2e8f0; -fx-alignment: BASELINE_LEFT; -fx-font-size: 14px; -fx-padding: 10 15 10 15; -fx-background-radius: 4px;"
      onAction = handle { switchToLoans() }
    }

    val repaymentsButton = new Button {
      text = "Repayments"
      maxWidth = Double.MaxValue
      style = "-fx-background-color: transparent; -fx-text-fill: #e2e8f0; -fx-alignment: BASELINE_LEFT; -fx-font-size: 14px; -fx-padding: 10 15 10 15; -fx-background-radius: 4px;"
      onAction = handle { switchToRepayments() }
    }

    val exitButton = new Button {
      text = "Exit Application"
      maxWidth = Double.MaxValue
      style = "-fx-background-color: transparent; -fx-text-fill: #f56565; -fx-alignment: BASELINE_LEFT; -fx-font-size: 14px; -fx-padding: 10 15 10 15; -fx-background-radius: 4px;"
      onAction = handle { Platform.exit() }
    }

    new VBox {
      spacing = 15
      padding = Insets(20, 15, 20, 15)
      style = StyleConfig.sidebarBackground
      minWidth = 200
      children = Seq(
        titleLabel,
        new Separator { style = "-fx-background-color: #4a5568;" },
        dashboardButton,
        borrowersButton,
        loansButton,
        repaymentsButton,
        new Separator { style = "-fx-background-color: #4a5568;" },
        exitButton
      )
    }
  }

  private def buildDashboard(): VBox = {
    val totalDisbursedValue = loansBuffer.map(_.amount).sum
    val totalRepaidValue = loansBuffer.map(_.repaidAmount).sum
    val remainingBalanceValue = loansBuffer.map(_.remainingBalance).sum
    val atRiskCountValue = loansBuffer.count(_.isAtRisk)

    val statsRow = new HBox {
      spacing = 15
      children = Seq(
        createMetricCard("TOTAL DISBURSED", f"$$$totalDisbursedValue%.2f", "#4299e1"),
        createMetricCard("TOTAL REPAID", f"$$$totalRepaidValue%.2f", "#48bb78"),
        createMetricCard("REMAINING BALANCE", f"$$$remainingBalanceValue%.2f", "#ecc94b"),
        createMetricCard("AT-RISK LOANS", atRiskCountValue.toString, "#f56565")
      )
    }

    val loanIdCol = new TableColumn[Loan, String] {
      text = "Loan ID"
      prefWidth = 100
      cellValueFactory = { features => new StringProperty(this, "loanId", features.value.loanId) }
    }
    val borrowerIdCol = new TableColumn[Loan, String] {
      text = "Borrower ID"
      prefWidth = 100
      cellValueFactory = { features => new StringProperty(this, "borrowerId", features.value.borrowerId) }
    }
    val amountCol = new TableColumn[Loan, String] {
      text = "Principal"
      prefWidth = 120
      cellValueFactory = { features => new StringProperty(this, "amount", f"$$${features.value.amount}%.2f") }
    }
    val remainingCol = new TableColumn[Loan, String] {
      text = "Remaining Balance"
      prefWidth = 140
      cellValueFactory = { features => new StringProperty(this, "remaining", f"$$${features.value.remainingBalance}%.2f") }
    }
    val rateCol = new TableColumn[Loan, String] {
      text = "Interest Rate"
      prefWidth = 100
      cellValueFactory = { features => new StringProperty(this, "rate", f"${features.value.interestRate * 100}%.1f%%") }
    }

    val overdueTable = new TableView[Loan] {
      maxWidth = Double.MaxValue
      maxHeight = 300
      style = "-fx-background-color: #2d3748; -fx-control-inner-background: #2d3748;"
      placeholder = new Label {
        text = "No overdue or at-risk loans detected."
        style = "-fx-text-fill: #a0aec0;"
      }
      columns ++= Seq(loanIdCol, borrowerIdCol, amountCol, remainingCol, rateCol)
      items = ObservableBuffer.from(loansBuffer.filter(_.isAtRisk))
    }

    new VBox {
      spacing = 20
      children = Seq(
        new Label {
          text = "Dashboard Overview"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 24px; -fx-font-weight: bold;"
        },
        statsRow,
        new VBox {
          spacing = 10
          children = Seq(
            new Label {
              text = "Flagged At-Risk Loans (SDG 1 Monitoring)"
              style = "-fx-text-fill: #f56565; -fx-font-size: 16px; -fx-font-weight: bold;"
            },
            overdueTable
          )
        }
      )
    }
  }

  private def buildBorrowersScreen(): VBox = {
    val nameField = new TextField {
      promptText = "Enter full name"
      style = StyleConfig.textFieldStyle
    }
    val idField = new TextField {
      promptText = "Enter unique ID (e.g. B004)"
      style = StyleConfig.textFieldStyle
    }
    val contactField = new TextField {
      promptText = "Enter phone or email"
      style = StyleConfig.textFieldStyle
    }
    val incomeComboBox = new ComboBox[String] {
      items = ObservableBuffer("Low", "Medium", "High")
      value = "Low"
      style = StyleConfig.textFieldStyle
      maxWidth = Double.MaxValue
    }

    val statusLabel = new Label {
      text = ""
      style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
    }

    val idCol = new TableColumn[Borrower, String] {
      text = "ID"
      prefWidth = 80
      cellValueFactory = { features => new StringProperty(this, "id", features.value.id) }
    }
    val nameCol = new TableColumn[Borrower, String] {
      text = "Name"
      prefWidth = 150
      cellValueFactory = { features => new StringProperty(this, "name", features.value.name) }
    }
    val contactCol = new TableColumn[Borrower, String] {
      text = "Contact"
      prefWidth = 130
      cellValueFactory = { features => new StringProperty(this, "contact", features.value.contact) }
    }
    val incomeCol = new TableColumn[Borrower, String] {
      text = "Income Bracket"
      prefWidth = 120
      cellValueFactory = { features => new StringProperty(this, "incomeBracket", features.value.incomeBracket) }
    }

    val borrowerTable = new TableView[Borrower] {
      style = "-fx-background-color: #2d3748; -fx-control-inner-background: #2d3748;"
      placeholder = new Label {
        text = "No borrowers registered."
        style = "-fx-text-fill: #a0aec0;"
      }
      columns ++= Seq(idCol, nameCol, contactCol, incomeCol)
      items = borrowersBuffer
    }

    def registerBorrower(): Unit = {
      val name = nameField.text.value
      val id = idField.text.value
      val contact = contactField.text.value
      val incomeBracket = incomeComboBox.value.value

      val idExists = borrowersBuffer.exists(_.id.equalsIgnoreCase(id.trim))

      if (idExists) {
        statusLabel.text = s"Error: Borrower ID '$id' is already registered."
        statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
      } else {
        LoanValidator.validateBorrower(name, id, contact, incomeBracket) match {
          case Left(exception) =>
            statusLabel.text = s"Error: ${exception.getMessage}"
            statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
          case Right(borrower) =>
            borrowersRepo = borrowersRepo.add(borrower)
            Persistence.saveBorrowers(borrowersRepo) match {
              case Left(err) =>
                statusLabel.text = s"Persistence Error: ${err.getMessage}"
                statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
              case Right(_) =>
                borrowersBuffer.add(borrower)
                statusLabel.text = "Success: Borrower registered successfully!"
                statusLabel.style = "-fx-text-fill: #48bb78; -fx-font-size: 13px; -fx-font-weight: bold;"
                nameField.clear()
                idField.clear()
                contactField.clear()
                incomeComboBox.value = "Low"
            }
        }
      }
    }

    val submitButton = new Button {
      text = "Register Borrower"
      style = StyleConfig.buttonPrimary
      maxWidth = Double.MaxValue
      onAction = handle { registerBorrower() }
    }

    nameField.onAction = handle { registerBorrower() }
    idField.onAction = handle { registerBorrower() }
    contactField.onAction = handle { registerBorrower() }

    val formPane = new VBox {
      spacing = 12
      padding = Insets(15)
      style = StyleConfig.cardBackground
      children = Seq(
        new Label {
          text = "Register New Borrower"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 16px; -fx-font-weight: bold;"
        },
        new Label { text = "Full Name"; style = StyleConfig.textSecondary },
        nameField,
        new Label { text = "Unique ID"; style = StyleConfig.textSecondary },
        idField,
        new Label { text = "Contact Information"; style = StyleConfig.textSecondary },
        contactField,
        new Label { text = "Income Bracket"; style = StyleConfig.textSecondary },
        incomeComboBox,
        submitButton,
        statusLabel
      )
    }

    val mainLayout = new GridPane {
      hgap = 15
      vgap = 15
    }
    val column1 = new ColumnConstraints { percentWidth = 35 }
    val column2 = new ColumnConstraints { percentWidth = 65 }
    mainLayout.columnConstraints = Seq(column1, column2)

    mainLayout.add(formPane, 0, 0)
    mainLayout.add(borrowerTable, 1, 0)

    new VBox {
      spacing = 20
      children = Seq(
        new Label {
          text = "Borrower Management"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 24px; -fx-font-weight: bold;"
        },
        mainLayout
      )
    }
  }

  private def buildLoansScreen(): VBox = {
    val borrowerComboBox = new ComboBox[Borrower] {
      items = borrowersBuffer
      style = StyleConfig.textFieldStyle
      maxWidth = Double.MaxValue
      converter = new scalafx.util.StringConverter[Borrower] {
        override def toString(borrower: Borrower): String = {
          if (borrower == null) "" else s"${borrower.name} (${borrower.id})"
        }
        override def fromString(string: String): Borrower = {
          borrowersBuffer.find(borrower => s"${borrower.name} (${borrower.id})" == string).orNull
        }
      }
    }

    val selectedBorrowerProperty = new ObjectProperty[Borrower]()
    selectedBorrowerProperty <== borrowerComboBox.value

    val contactLabel = new Label {
      text <== Bindings.createStringBinding(
        () => {
          val borrower = selectedBorrowerProperty.value
          if (borrower == null) "No borrower selected"
          else s"Contact: ${borrower.contact} | Bracket: ${borrower.incomeBracket}"
        },
        selectedBorrowerProperty
      )
      style = "-fx-text-fill: #a0aec0; -fx-font-size: 12px; -fx-font-style: italic;"
    }

    val loanTypeComboBox = new ComboBox[String] {
      items = ObservableBuffer("Micro-Business Loan", "Emergency Loan")
      value = "Micro-Business Loan"
      style = StyleConfig.textFieldStyle
      maxWidth = Double.MaxValue
    }

    val loanIdField = new TextField {
      promptText = "Enter Loan ID (e.g. L004)"
      style = StyleConfig.textFieldStyle
    }

    val amountField = new TextField {
      promptText = "Enter amount (e.g. 5000.00)"
      style = StyleConfig.textFieldStyle
    }

    val rateField = new TextField {
      promptText = "Enter annual interest rate (e.g. 0.08)"
      style = StyleConfig.textFieldStyle
    }

    val termField = new TextField {
      promptText = "Enter term in months (e.g. 12)"
      style = StyleConfig.textFieldStyle
    }

    val statusLabel = new Label {
      text = ""
      style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
    }

    val loanIdCol = new TableColumn[Loan, String] {
      text = "ID"
      prefWidth = 60
      cellValueFactory = { features => new StringProperty(this, "loanId", features.value.loanId) }
    }
    val borrowerIdCol = new TableColumn[Loan, String] {
      text = "Borrower"
      prefWidth = 80
      cellValueFactory = { features => new StringProperty(this, "borrowerId", features.value.borrowerId) }
    }
    val typeCol = new TableColumn[Loan, String] {
      text = "Type"
      prefWidth = 110
      cellValueFactory = { features =>
        val loanTypeName = features.value match {
          case _: MicroBusinessLoan => "Business"
          case _: EmergencyLoan     => "Emergency"
        }
        new StringProperty(this, "loanType", loanTypeName)
      }
    }
    val amountCol = new TableColumn[Loan, String] {
      text = "Principal"
      prefWidth = 80
      cellValueFactory = { features => new StringProperty(this, "amount", f"$$${features.value.amount}%.2f") }
    }
    val rateCol = new TableColumn[Loan, String] {
      text = "Rate"
      prefWidth = 60
      cellValueFactory = { features => new StringProperty(this, "rate", f"${features.value.interestRate * 100}%.1f%%") }
    }
    val termCol = new TableColumn[Loan, String] {
      text = "Term"
      prefWidth = 60
      cellValueFactory = { features => new StringProperty(this, "term", s"${features.value.termMonths}m") }
    }
    val remainingCol = new TableColumn[Loan, String] {
      text = "Remaining"
      prefWidth = 90
      cellValueFactory = { features => new StringProperty(this, "remaining", f"$$${features.value.remainingBalance}%.2f") }
    }
    val statusCol = new TableColumn[Loan, String] {
      text = "Status"
      prefWidth = 80
      cellValueFactory = { features =>
        val statusText = if (features.value.isFullyRepaid) "Repaid" else if (features.value.isAtRisk) "At Risk" else "Active"
        new StringProperty(this, "status", statusText)
      }
    }

    val loanTable = new TableView[Loan] {
      style = "-fx-background-color: #2d3748; -fx-control-inner-background: #2d3748;"
      placeholder = new Label {
        text = "No loans issued."
        style = "-fx-text-fill: #a0aec0;"
      }
      columns ++= Seq(loanIdCol, borrowerIdCol, typeCol, amountCol, rateCol, termCol, remainingCol, statusCol)
      items = loansBuffer
    }

    def issueLoan(): Unit = {
      val borrower = borrowerComboBox.value.value
      val loanType = if (loanTypeComboBox.value.value == "Emergency Loan") "EmergencyLoan" else "MicroBusinessLoan"
      val loanId = loanIdField.text.value
      val amountStr = amountField.text.value
      val rateStr = rateField.text.value
      val termStr = termField.text.value
      val todayStr = java.time.LocalDate.now().toString

      if (borrower == null) {
        statusLabel.text = "Error: Please select a borrower."
        statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
      } else {
        val idExists = loansBuffer.exists(_.loanId.equalsIgnoreCase(loanId.trim))
        if (idExists) {
          statusLabel.text = s"Error: Loan ID '$loanId' already exists."
          statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
        } else {
          LoanValidator.validateLoan(loanType, loanId, borrower.id, amountStr, rateStr, termStr, todayStr) match {
            case Left(exception) =>
              statusLabel.text = s"Error: ${exception.getMessage}"
              statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
            case Right(loan) =>
              loansRepo = loansRepo.add(loan)
              Persistence.saveLoans(loansRepo) match {
                case Left(err) =>
                  statusLabel.text = s"Persistence Error: ${err.getMessage}"
                  statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
                case Right(_) =>
                  loansBuffer.add(loan)
                  statusLabel.text = "Success: Loan disbursed successfully!"
                  statusLabel.style = "-fx-text-fill: #48bb78; -fx-font-size: 13px; -fx-font-weight: bold;"
                  loanIdField.clear()
                  amountField.clear()
                  rateField.clear()
                  termField.clear()
              }
          }
        }
      }
    }

    val submitButton = new Button {
      text = "Disburse Loan"
      style = StyleConfig.buttonPrimary
      maxWidth = Double.MaxValue
      onAction = handle { issueLoan() }
    }

    loanIdField.onAction = handle { issueLoan() }
    amountField.onAction = handle { issueLoan() }
    rateField.onAction = handle { issueLoan() }
    termField.onAction = handle { issueLoan() }

    val formPane = new VBox {
      spacing = 10
      padding = Insets(12)
      style = StyleConfig.cardBackground
      children = Seq(
        new Label {
          text = "Issue New Loan"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 16px; -fx-font-weight: bold;"
        },
        new Label { text = "Select Borrower"; style = StyleConfig.textSecondary },
        borrowerComboBox,
        contactLabel,
        new Label { text = "Loan Type"; style = StyleConfig.textSecondary },
        loanTypeComboBox,
        new Label { text = "Loan ID"; style = StyleConfig.textSecondary },
        loanIdField,
        new Label { text = "Principal Amount ($)"; style = StyleConfig.textSecondary },
        amountField,
        new Label { text = "Annual Interest Rate (e.g. 0.08)"; style = StyleConfig.textSecondary },
        rateField,
        new Label { text = "Term (Months)"; style = StyleConfig.textSecondary },
        termField,
        submitButton,
        statusLabel
      )
    }

    val mainLayout = new GridPane {
      hgap = 15
      vgap = 15
    }
    val column1 = new ColumnConstraints { percentWidth = 35 }
    val column2 = new ColumnConstraints { percentWidth = 65 }
    mainLayout.columnConstraints = Seq(column1, column2)

    mainLayout.add(formPane, 0, 0)
    mainLayout.add(loanTable, 1, 0)

    new VBox {
      spacing = 20
      children = Seq(
        new Label {
          text = "Loan Portfolio"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 24px; -fx-font-weight: bold;"
        },
        mainLayout
      )
    }
  }

  private def buildRepaymentsScreen(): VBox = {
    val loanComboBox = new ComboBox[Loan] {
      items = loansBuffer
      style = StyleConfig.textFieldStyle
      maxWidth = Double.MaxValue
      converter = new scalafx.util.StringConverter[Loan] {
        override def toString(loan: Loan): String = {
          if (loan == null) ""
          else {
            val loanTypeLabel = loan match {
              case _: MicroBusinessLoan => "Business"
              case _: EmergencyLoan     => "Emergency"
            }
            s"${loan.loanId} - $loanTypeLabel ($$${loan.amount} - Bal: $$${loan.remainingBalance})"
          }
        }
        override def fromString(string: String): Loan = {
          loansBuffer.find(loan => {
            val loanTypeLabel = loan match {
              case _: MicroBusinessLoan => "Business"
              case _: EmergencyLoan     => "Emergency"
            }
            s"${loan.loanId} - $loanTypeLabel ($$${loan.amount} - Bal: $$${loan.remainingBalance})" == string
          }).orNull
        }
      }
    }

    val repaymentField = new TextField {
      promptText = "Enter amount to repay (e.g. 500.00)"
      style = StyleConfig.textFieldStyle
    }

    val walletField = new TextField {
      text = "5000.00"
      promptText = "Borrower's available cash"
      style = StyleConfig.textFieldStyle
    }

    val statusLabel = new Label {
      text = ""
      style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
    }

    val selectedLoanProperty = new ObjectProperty[Loan]()
    selectedLoanProperty <== loanComboBox.value

    val detailsLabel = new Label {
      text = "Select a loan to view repayment schedule and details."
      style = "-fx-text-fill: #a0aec0; -fx-font-size: 14px;"
      wrapText = true
    }

    val monthCol = new TableColumn[RepaymentScheduleEntry, String] {
      text = "Month"
      prefWidth = 100
      cellValueFactory = { features => new StringProperty(this, "monthNumber", s"Month ${features.value.monthNumber}") }
    }
    val amountDueCol = new TableColumn[RepaymentScheduleEntry, String] {
      text = "Amount Due"
      prefWidth = 180
      cellValueFactory = { features => new StringProperty(this, "amountDue", f"$$${features.value.amountDue}%.2f") }
    }

    val scheduleTable = new TableView[RepaymentScheduleEntry] {
      style = "-fx-background-color: #2d3748; -fx-control-inner-background: #2d3748;"
      placeholder = new Label {
        text = "No schedule available."
        style = "-fx-text-fill: #a0aec0;"
      }
      columns ++= Seq(monthCol, amountDueCol)
    }

    selectedLoanProperty.onChange { (_, _, newLoan) =>
      if (newLoan == null) {
        detailsLabel.text = "Select a loan to view repayment schedule and details."
        repaymentScheduleBuffer.clear()
      } else {
        val totalInterest = newLoan.calculateTotalInterest
        val totalRepayment = newLoan.amount + totalInterest
        val monthlyPayment = if (newLoan.termMonths > 0) totalRepayment / newLoan.termMonths.toDouble else 0.0

        detailsLabel.text = s"Loan ID: ${newLoan.loanId}\n" +
          s"Principal: $$${newLoan.amount}\n" +
          s"Total Interest: $$${totalInterest} (Annual Rate: ${(newLoan.interestRate * 100).toInt}%)\n" +
          s"Total Repayment: $$${totalRepayment}\n" +
          s"Repaid to Date: $$${newLoan.repaidAmount}\n" +
          s"Remaining Balance: $$${newLoan.remainingBalance}\n" +
          s"Standard Monthly Payment: $$${monthlyPayment}"

        repaymentScheduleBuffer.clear()
        repaymentScheduleBuffer.addAll(newLoan.repaymentSchedule)
      }
    }

    scheduleTable.items = repaymentScheduleBuffer

    def recordRepayment(): Unit = {
      val loan = loanComboBox.value.value
      val amountStr = repaymentField.text.value
      val walletStr = walletField.text.value

      if (loan == null) {
        statusLabel.text = "Error: Please select a loan to repay."
        statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
      } else {
        val walletParsed = scala.util.Try(walletStr.toDouble).toEither match {
          case Left(_)      => Left(new IllegalArgumentException("Borrower's available cash must be a valid number."))
          case Right(value) => Right(value)
        }

        val validationResult = for {
          walletBalance <- walletParsed
          repaymentAmount <- LoanValidator.validateRepayment(amountStr, loan, walletBalance)
        } yield repaymentAmount

        validationResult match {
          case Left(exception) =>
            statusLabel.text = s"Error: ${exception.getMessage}"
            statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
          case Right(amountToRepay) =>
            val updatedLoan = loan match {
              case microBus: MicroBusinessLoan =>
                microBus.copy(repaidAmount = microBus.repaidAmount + amountToRepay)
              case emergency: EmergencyLoan =>
                emergency.copy(repaidAmount = emergency.repaidAmount + amountToRepay)
            }

            loansRepo = loansRepo.replace(_.loanId == loan.loanId, updatedLoan)

            Persistence.saveLoans(loansRepo) match {
              case Left(err) =>
                statusLabel.text = s"Persistence Error: ${err.getMessage}"
                statusLabel.style = "-fx-text-fill: #e53e3e; -fx-font-size: 13px; -fx-font-weight: bold;"
              case Right(_) =>
                val index = loansBuffer.indexOf(loan)
                if (index >= 0) {
                  loansBuffer.update(index, updatedLoan)
                }
                loanComboBox.value = updatedLoan

                val remainingWallet = walletField.text.value.toDouble - amountToRepay
                walletField.text = f"$remainingWallet%.2f"

                statusLabel.text = f"Success: Recorded repayment of $$$amountToRepay%.2f."
                statusLabel.style = "-fx-text-fill: #48bb78; -fx-font-size: 13px; -fx-font-weight: bold;"
                repaymentField.clear()
            }
        }
      }
    }

    val submitButton = new Button {
      text = "Record Repayment"
      style = StyleConfig.buttonPrimary
      maxWidth = Double.MaxValue
      onAction = handle { recordRepayment() }
    }

    repaymentField.onAction = handle { recordRepayment() }
    walletField.onAction = handle { recordRepayment() }

    val formPane = new VBox {
      spacing = 10
      padding = Insets(12)
      style = StyleConfig.cardBackground
      children = Seq(
        new Label {
          text = "Record Repayment"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 16px; -fx-font-weight: bold;"
        },
        new Label { text = "Select Active Loan"; style = StyleConfig.textSecondary },
        loanComboBox,
        new Label { text = "Repayment Amount ($)"; style = StyleConfig.textSecondary },
        repaymentField,
        new Label { text = "Borrower Available Cash ($)"; style = StyleConfig.textSecondary },
        walletField,
        submitButton,
        statusLabel
      )
    }

    val detailsPane = new VBox {
      spacing = 15
      padding = Insets(12)
      style = StyleConfig.cardBackground
      children = Seq(
        new Label {
          text = "Loan Repayment Details"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 16px; -fx-font-weight: bold;"
        },
        detailsLabel,
        scheduleTable
      )
    }

    val mainLayout = new GridPane {
      hgap = 15
      vgap = 15
    }
    val column1 = new ColumnConstraints { percentWidth = 35 }
    val column2 = new ColumnConstraints { percentWidth = 65 }
    mainLayout.columnConstraints = Seq(column1, column2)

    mainLayout.add(formPane, 0, 0)
    mainLayout.add(detailsPane, 1, 0)

    new VBox {
      spacing = 20
      children = Seq(
        new Label {
          text = "Repayments & Schedules"
          style = "-fx-text-fill: #ffffff; -fx-font-size: 24px; -fx-font-weight: bold;"
        },
        mainLayout
      )
    }
  }
}
