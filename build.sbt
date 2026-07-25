ThisBuild / scalaVersion := "3.3.4"

lazy val root = (project in file("."))
  .settings(
    name := "microfinance-loan-tracker",
    fork := true,
    libraryDependencies += "org.scalafx" %% "scalafx" % "21.0.0-R32",
    scalacOptions ++= Seq("-Wunused:all", "-deprecation")
  )

// JavaFX platform-specific native libraries
libraryDependencies ++= {
  val osName = System.getProperty("os.name") match {
    case n if n.startsWith("Linux") => "linux"
    case n if n.startsWith("Mac")   => "mac"
    case n if n.startsWith("Windows") => "win"
    case _ => throw new Exception("Unknown platform!")
  }
  Seq("base", "controls", "fxml", "graphics", "media", "swing", "web")
    .map(m => "org.openjfx" % s"javafx-$m" % "21.0.2" classifier osName)
}