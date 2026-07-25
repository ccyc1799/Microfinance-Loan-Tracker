import scalafx.application.JFXApp3
import scalafx.application.Platform
import scalafx.scene.Scene
import ui.AppUi
import util.Persistence

/**
 * Root entry point for the Microfinance Loan Tracker application.
 * Extends JFXApp3 from ScalaFX.
 */
object Main extends JFXApp3 {

  /**
   * Initializes the application lifecycle, files, and displays the main window stage.
   */
  override def start(): Unit = {
    val initResult = for {
      _ <- Persistence.initialize()
      borrowers <- Persistence.loadBorrowers()
      loans <- Persistence.loadLoans()
    } yield (borrowers, loans)

    initResult match {
      case Left(exception) =>
        println(s"Fatal Error initializing application data: ${exception.getMessage}")
        exception.printStackTrace()
        Platform.exit()
      case Right((borrowers, loans)) =>
        val appUi = new AppUi(borrowers, loans)
        stage = new JFXApp3.PrimaryStage {
          title = "Microfinance Loan Tracker (SDG 1)"
          scene = new Scene(1000, 650) {
            root = appUi.mainLayout
          }
        }
    }
  }
}
