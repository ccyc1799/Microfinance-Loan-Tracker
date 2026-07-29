import scalafx.application.{JFXApp3, Platform}
import scalafx.scene.Scene
import ui.AppUi
import util.Persistence

/** Starts the ScalaFX Microfinance Loan Tracker window. */
object Main extends JFXApp3:
  override def start(): Unit =
    (for
      _ <- Persistence.initialize()
      borrowers <- Persistence.loadBorrowers()
      loans <- Persistence.loadLoans()
      officers <- Persistence.loadOfficers()
    yield (borrowers, loans, officers)).fold(
      problem => { Console.err.println(s"Could not start the application: ${problem.getMessage}"); Platform.exit() },
      repositories => stage = new JFXApp3.PrimaryStage:
        title = "Microfinance Loan Tracker"
        minWidth = 850; minHeight = 560
        scene = new Scene(1100, 720):
          root = new AppUi(repositories._1, repositories._2, repositories._3).mainLayout
    )
