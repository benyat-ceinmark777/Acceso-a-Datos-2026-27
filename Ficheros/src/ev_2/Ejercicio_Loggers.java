package ev_2;

import java.io.FileReader;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

public class Ejercicio_Loggers {
	private static Logger LOGGER = Logger.getLogger(Ejercicio_Loggers.class.getName());

	public static void main(String[] args) {

		// 1º configuramos el Logger con FileHandler
		try {
			FileHandler fh = new FileHandler("Log_app.xml");
			LOGGER.addHandler(fh);

			Properties propiedades = new Properties();
			propiedades.load(new FileReader("app.properties"));

			// definimos las propiedades
			int puerto = Integer.parseInt(propiedades.getProperty("puerto", "8080"));
			double timeout = Double.parseDouble(propiedades.getProperty("timeout", "10"));
			boolean debugg_mode = Boolean.parseBoolean(propiedades.getProperty("debugMode", "false"));

			LOGGER.log(Level.INFO, "Configuración cargada: Puerto = " + puerto + "Debug = " + debugg_mode);

		} catch (Exception e) {
			LOGGER.log(Level.SEVERE, "Error al cargar la configuración", e);

		}

	}

}
