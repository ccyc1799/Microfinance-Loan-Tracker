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
    yield (borrowers, loans)).fold(
      problem => { Console.err.println(s"Could not start the application: ${problem.getMessage}"); Platform.exit() },
      repositories => stage = new JFXApp3.PrimaryStage:
        title = "Microfinance Loan Tracker | SDG 1"
        minWidth = 850; minHeight = 560
        scene = new Scene(1100, 720):
          root = new AppUi(repositories._1, repositories._2).mainLayout
    )
