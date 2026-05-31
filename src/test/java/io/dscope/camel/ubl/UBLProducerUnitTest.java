package io.dscope.camel.ubl;

import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.camel.impl.DefaultCamelContext;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

final class UBLProducerUnitTest {

    @Test
    void getMarshallerResolvesInvoiceMarshaller() throws Exception {
        UBLProducer producer = createProducer();

        Assertions.assertNotNull(producer.getMarshaller("invoice"));
        Assertions.assertNotNull(producer.getMarshaller("InvoiceType"));
    }

    @Test
    void normalizeDocumentTypeSupportsMultipleFormats() {
        UBLProducer producer = createProducer();

        Assertions.assertEquals("invoice", producer.normalizeDocumentType("Invoice"));
        Assertions.assertEquals("invoice", producer.normalizeDocumentType("InvoiceType"));
        Assertions.assertEquals("creditNote", producer.normalizeDocumentType("credit-note"));
    }

    @Test
    void inferDocumentTypeFromRootUsesXmlLocalName() throws Exception {
        UBLProducer producer = createProducer();
        Document document = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        document.appendChild(document.createElementNS("urn:oasis:names:specification:ubl:schema:xsd:Invoice-2", "Invoice"));

        Assertions.assertEquals("invoice", producer.inferDocumentTypeFromRoot(document));
    }

    private static UBLProducer createProducer() {
        UBLComponent component = new UBLComponent();
        component.setCamelContext(new DefaultCamelContext());

        UBLEndpoint endpoint = new UBLEndpoint("ubl:marshal", component);
        endpoint.setMethodType(UBLConfiguration.MARSHAL_PREFIX);

        return new UBLProducer(endpoint);
    }
}
