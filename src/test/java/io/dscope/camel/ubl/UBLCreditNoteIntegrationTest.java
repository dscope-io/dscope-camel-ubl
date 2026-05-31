package io.dscope.camel.ubl;

import java.nio.charset.StandardCharsets;

import org.apache.camel.AsyncCallback;
import org.apache.camel.Exchange;
import org.apache.camel.impl.DefaultCamelContext;
import org.apache.camel.support.DefaultExchange;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

final class UBLCreditNoteIntegrationTest {

    @Test
    void roundTripCreditNoteXmlUnmarshalThenMarshal() throws Exception {
        DefaultCamelContext camelContext = new DefaultCamelContext();

        String xmlInput = new String(
                UBLCreditNoteIntegrationTest.class.getResourceAsStream("/ubl/credit-note-2.1.xml").readAllBytes(),
                StandardCharsets.UTF_8);

        UBLComponent component = new UBLComponent();
        component.setCamelContext(camelContext);

        UBLEndpoint unmarshalEndpoint = new UBLEndpoint("ubl:unmarshal", component);
        unmarshalEndpoint.setMethodType(UBLConfiguration.UNMARSHAL_PREFIX);
        unmarshalEndpoint.setType(UBLConfiguration.XML_TYPE);

        UBLProducer unmarshalProducer = new UBLProducer(unmarshalEndpoint);

        Exchange unmarshalExchange = new DefaultExchange(camelContext);
        unmarshalExchange.getMessage().setBody(xmlInput);

        AsyncCallback callback = doneSync -> {
        };

        unmarshalProducer.process(unmarshalExchange, callback);

        Assertions.assertNull(unmarshalExchange.getException());
        Object unmarshalledBody = unmarshalExchange.getMessage().getBody();
        Assertions.assertNotNull(unmarshalledBody);
        Assertions.assertEquals("creditNote", unmarshalExchange.getMessage().getHeader(UBLProducer.DOCUMENT_TYPE_HEADER));
        Assertions.assertTrue(unmarshalledBody.getClass().getSimpleName().endsWith("CreditNoteType"));

        UBLEndpoint marshalEndpoint = new UBLEndpoint("ubl:marshal", component);
        marshalEndpoint.setMethodType(UBLConfiguration.MARSHAL_PREFIX);
        marshalEndpoint.setType(UBLConfiguration.XML_TYPE);

        UBLProducer marshalProducer = new UBLProducer(marshalEndpoint);

        Exchange marshalExchange = new DefaultExchange(camelContext);
        marshalExchange.getMessage().setBody(unmarshalledBody);

        marshalProducer.process(marshalExchange, callback);

        Assertions.assertNull(marshalExchange.getException());
        String marshalledXml = marshalExchange.getMessage().getBody(String.class);
        Assertions.assertNotNull(marshalledXml);
        Assertions.assertTrue(marshalledXml.contains("CreditNote"));
        Assertions.assertEquals("creditNote", marshalExchange.getMessage().getHeader(UBLProducer.DOCUMENT_TYPE_HEADER));
    }
}
