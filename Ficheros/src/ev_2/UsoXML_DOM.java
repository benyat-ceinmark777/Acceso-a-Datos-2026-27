package ev_2;

import java.io.File;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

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
			
			// 3º Pasar lo que hacemos que está en la RAM a disco duro
			TransformerFactory tf = TransformerFactory.newInstance();
			Transformer trans = tf.newTransformer();				
			DOMSource origen = new DOMSource(doc);
			StreamResult destino = new StreamResult(new File("salida.txt"));
			trans.transform(origen, destino);			
			
		} catch (ParserConfigurationException | TransformerException e) {
			e.printStackTrace();
		}

	}

}
