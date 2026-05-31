package io.dscope.camel.ubl;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Method;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import org.apache.camel.AsyncCallback;
import org.apache.camel.Exchange;
import org.apache.camel.support.DefaultAsyncProducer;
import org.w3c.dom.Document;

import com.helger.ubl21.UBL21Marshaller;
import com.helger.ubl21.UBL21Marshaller.UBL21JAXBMarshaller;

public class UBLProducer extends DefaultAsyncProducer {
    public static final String DOCUMENT_TYPE_HEADER = "documentType";
    public static final String FORMATTED_OUTPUT_HEADER = "formattedOutput";
    public static final String USE_SCHEMA_HEADER = "useSchema";
    public static final String SCHEMA_LOCATION_HEADER = "schemaLocation";
    public static final String NO_NAMESPACE_SCHEMA_LOCATION_HEADER = "noNamespaceSchemaLocation";
    public static final String INDENT_STRING_HEADER = "indentString";
    public static final String CHARSET_HEADER = "charset";

    public UBLProducer(UBLEndpoint endpoint) {
        super(endpoint);
    }

    @Override
    public UBLEndpoint getEndpoint() {
        return (UBLEndpoint) super.getEndpoint();
    }

    @Override
    public boolean process(Exchange exchange, AsyncCallback callback) {
        try {
            String methodType = getEndpoint().getMethodType();

            if (UBLConfiguration.MARSHAL_PREFIX.equals(methodType)) {
                return marshall(exchange, callback);
            }

            if (UBLConfiguration.UNMARSHAL_PREFIX.equals(methodType)) {
                return unmarshall(exchange, callback);
            }

            exchange.setException(new IllegalArgumentException("Unknown method " + methodType));
            callback.done(true);
            return true;
        } catch (Throwable e) {
            exchange.setException(e);
            callback.done(true);
            return true;
        }
    }

    boolean marshall(Exchange exchange, AsyncCallback callback) {
        try {
            String type = getEndpoint().getType();
            Object body = exchange.getIn().getBody();

            String documentType = firstNonBlank(getEndpoint().getDocumentType(),
                    (String) exchange.getMessage().getHeader(DOCUMENT_TYPE_HEADER), inferDocumentTypeFromBody(body));

            UBL21JAXBMarshaller<Object> marshaller = getMarshaller(documentType);
                applyMarshallerOptions(marshaller, exchange);

            if (UBLConfiguration.DOM_TYPE.equals(type)) {
                exchange.getMessage().setBody(marshaller.getAsDocument(body));
            } else {
                exchange.getMessage().setBody(marshaller.getAsString(body));
            }

            exchange.getMessage().setHeader(DOCUMENT_TYPE_HEADER, normalizeDocumentType(documentType));
            callback.done(true);
            return true;
        } catch (Throwable e) {
            exchange.setException(e);
            callback.done(true);
            return true;
        }
    }

    boolean unmarshall(Exchange exchange, AsyncCallback callback) {
        try {
            String type = getEndpoint().getType();
            String documentType = firstNonBlank(getEndpoint().getDocumentType(),
                    (String) exchange.getMessage().getHeader(DOCUMENT_TYPE_HEADER));

            Document document;
            if (UBLConfiguration.DOM_TYPE.equals(type)) {
                document = exchange.getIn().getBody(Document.class);
            } else {
                String xml = exchange.getIn().getBody(String.class);
                document = parseXml(xml);
            }

            if (document == null) {
                throw new IllegalArgumentException("Unable to create XML document from incoming payload");
            }

            if (documentType == null) {
                documentType = inferDocumentTypeFromRoot(document);
            }

            UBL21JAXBMarshaller<Object> marshaller = getMarshaller(documentType);
            applyMarshallerOptions(marshaller, exchange);
            Object ublObject = marshaller.read(document);

            exchange.getMessage().setBody(ublObject);
            exchange.getMessage().setHeader(DOCUMENT_TYPE_HEADER, normalizeDocumentType(documentType));
            callback.done(true);
            return true;
        } catch (Throwable e) {
            exchange.setException(e);
            callback.done(true);
            return true;
        }
    }

    String inferDocumentTypeFromRoot(Document document) {
        if (document == null || document.getDocumentElement() == null) {
            return null;
        }
        return normalizeDocumentType(document.getDocumentElement().getLocalName());
    }

    String inferDocumentTypeFromBody(Object body) {
        if (body == null) {
            return null;
        }

        String simpleName = body.getClass().getSimpleName();
        if (simpleName.endsWith("Type") && simpleName.length() > 4) {
            simpleName = simpleName.substring(0, simpleName.length() - 4);
        }

        return normalizeDocumentType(simpleName);
    }

    String normalizeDocumentType(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }

        if (trimmed.endsWith("Type") && trimmed.length() > 4) {
            trimmed = trimmed.substring(0, trimmed.length() - 4);
        }

        if (trimmed.contains("-") || trimmed.contains("_") || trimmed.contains(".") || trimmed.contains(" ")) {
            String[] chunks = trimmed.split("[-_\\.\\s]+");
            if (chunks.length == 0) {
                return null;
            }

            StringBuilder normalized = new StringBuilder(chunks[0].toLowerCase(Locale.ROOT));
            for (int i = 1; i < chunks.length; i++) {
                if (chunks[i].isEmpty()) {
                    continue;
                }
                normalized.append(Character.toUpperCase(chunks[i].charAt(0)));
                if (chunks[i].length() > 1) {
                    normalized.append(chunks[i].substring(1));
                }
            }
            return normalized.toString();
        }

        return Character.toLowerCase(trimmed.charAt(0)) + trimmed.substring(1);
    }

    @SuppressWarnings("unchecked")
    UBL21JAXBMarshaller<Object> getMarshaller(String documentType) throws Exception {
        String normalizedType = normalizeDocumentType(documentType);
        if (normalizedType == null) {
            throw new IllegalArgumentException("UBL documentType must be provided");
        }

        Method method = UBL21Marshaller.class.getMethod(normalizedType);
        Object marshaller = method.invoke(null);

        if (!(marshaller instanceof UBL21JAXBMarshaller<?>)) {
            throw new IllegalStateException("Unsupported marshaller for document type " + normalizedType);
        }

        return (UBL21JAXBMarshaller<Object>) marshaller;
    }

    void applyMarshallerOptions(UBL21JAXBMarshaller<Object> marshaller, Exchange exchange) {
        Boolean formattedOutput = firstNonNull(getEndpoint().getFormattedOutput(),
                asBoolean(exchange.getMessage().getHeader(FORMATTED_OUTPUT_HEADER)));
        if (formattedOutput != null) {
            marshaller.setFormattedOutput(formattedOutput.booleanValue());
        }

        Boolean useSchema = firstNonNull(getEndpoint().getUseSchema(),
                asBoolean(exchange.getMessage().getHeader(USE_SCHEMA_HEADER)));
        if (useSchema != null) {
            marshaller.setUseSchema(useSchema.booleanValue());
        }

        String schemaLocation = firstNonBlank(getEndpoint().getSchemaLocation(),
                asString(exchange.getMessage().getHeader(SCHEMA_LOCATION_HEADER)));
        if (schemaLocation != null) {
            marshaller.setSchemaLocation(schemaLocation);
        }

        String noNamespaceSchemaLocation = firstNonBlank(getEndpoint().getNoNamespaceSchemaLocation(),
                asString(exchange.getMessage().getHeader(NO_NAMESPACE_SCHEMA_LOCATION_HEADER)));
        if (noNamespaceSchemaLocation != null) {
            marshaller.setNoNamespaceSchemaLocation(noNamespaceSchemaLocation);
        }

        String indentString = firstNonBlank(getEndpoint().getIndentString(),
                asString(exchange.getMessage().getHeader(INDENT_STRING_HEADER)));
        if (indentString != null) {
            marshaller.setIndentString(indentString);
        }

        String charset = firstNonBlank(getEndpoint().getCharset(),
                asString(exchange.getMessage().getHeader(CHARSET_HEADER)));
        if (charset != null) {
            marshaller.setCharset(Charset.forName(charset));
        }
    }

    private Document parseXml(String xml) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);

        return factory.newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String asString(Object value) {
        return value == null ? null : value.toString();
    }

    private static Boolean asBoolean(Object value) {
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof String) {
            String text = ((String) value).trim();
            if (text.isEmpty()) {
                return null;
            }
            return Boolean.valueOf(text);
        }
        return null;
    }

    @SafeVarargs
    private static <T> T firstNonNull(T... values) {
        for (T value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }
}
