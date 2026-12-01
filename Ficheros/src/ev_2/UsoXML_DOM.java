package ev_2;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class UsoXML_DOM {

	public static void main(String[] args) {
		
		try {
			// 1º CREAR LA ESTRUCTURA ÁRBOL DEL DOM
			DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
			DocumentBuilder builder = factory.newDocumentBuilder();
			Document doc = builder.newDocument();
			
			// 2º crear elementos
			Element root = doc.createElement("alumnos");
			doc.appendChild(root);
			
			
			
			
			
			
			
			
			
			
			
			
		} catch (ParserConfigurationException e) {
			e.printStackTrace();
		}

	}

}
