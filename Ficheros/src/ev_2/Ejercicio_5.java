package ev_2;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class Ejercicio_5 {
	public static void main(String[] args) {

		try {
			// 1º CREAR LA ESTRUCTURA ÁRBOL DEL DOM
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			DocumentBuilder builder = factory.newDocumentBuilder();
			Document doc = builder.newDocument();

			// 2º crear elementos
			
			Element root = doc.createElement("colegio");
			doc.appendChild(root);
			
			Element alumno = doc.createElement("alumno");
			alumno.setAttribute("id", "1");
			doc.appendChild(root);

			Element nombre = doc.createElement("nombre");
			nombre.setTextContent("Juan");
			doc.appendChild(root);
			
		} catch (Exception e) {
			// TODO: handle exception
		}

	}
}
