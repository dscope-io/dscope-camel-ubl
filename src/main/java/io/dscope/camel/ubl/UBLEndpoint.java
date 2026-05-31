package io.dscope.camel.ubl;

import org.apache.camel.Category;
import org.apache.camel.Consumer;
import org.apache.camel.Processor;
import org.apache.camel.Producer;
import org.apache.camel.spi.Metadata;
import org.apache.camel.spi.UriEndpoint;
import org.apache.camel.spi.UriParam;
import org.apache.camel.spi.UriPath;
import org.apache.camel.support.DefaultEndpoint;
import org.apache.camel.util.UnsafeUriCharactersEncoder;

@UriEndpoint(firstVersion = "1.0.0", scheme = "ubl", syntax = "ubl:operation", title = "UBL 2.1 Document Processor", category = { Category.DOCUMENT })
public class UBLEndpoint extends DefaultEndpoint {

    @UriPath(label = "common", enums = "marshal,unmarshal")
    @Metadata(description = "The type of UBL operation to use", required = true)
    private String methodType;

    @UriParam(label = "common", enums = "xml,dom")
    @Metadata(description = "The payload type. For marshal this controls output format. For unmarshal this controls input format.")
    private String type = UBLConfiguration.XML_TYPE;

    @UriParam(label = "common")
    @Metadata(description = "The UBL document type, for example invoice, creditNote, order")
    private String documentType;

    @UriParam(label = "advanced")
    @Metadata(description = "Enable formatted XML output during marshalling")
    private Boolean formattedOutput;

    @UriParam(label = "advanced")
    @Metadata(description = "Enable XSD schema usage for marshalling and unmarshalling")
    private Boolean useSchema;

    @UriParam(label = "advanced")
    @Metadata(description = "Schema location value to write into marshalled XML")
    private String schemaLocation;

    @UriParam(label = "advanced")
    @Metadata(description = "No-namespace schema location value to write into marshalled XML")
    private String noNamespaceSchemaLocation;

    @UriParam(label = "advanced")
    @Metadata(description = "Indent string used for formatted output")
    private String indentString;

    @UriParam(label = "advanced")
    @Metadata(description = "Output charset used when marshalling XML")
    private String charset;

    public UBLEndpoint(String uri, UBLComponent component) {
        super(UnsafeUriCharactersEncoder.encode(uri), component);
    }

    @Override
    public Producer createProducer() {
        return new UBLProducer(this);
    }

    @Override
    public Consumer createConsumer(Processor processor) {
        return null;
    }

    public String getMethodType() {
        return methodType;
    }

    public void setMethodType(String methodType) {
        this.methodType = methodType;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDocumentType() {
        return documentType;
    }

    public void setDocumentType(String documentType) {
        this.documentType = documentType;
    }

    public Boolean getFormattedOutput() {
        return formattedOutput;
    }

    public void setFormattedOutput(Boolean formattedOutput) {
        this.formattedOutput = formattedOutput;
    }

    public Boolean getUseSchema() {
        return useSchema;
    }

    public void setUseSchema(Boolean useSchema) {
        this.useSchema = useSchema;
    }

    public String getSchemaLocation() {
        return schemaLocation;
    }

    public void setSchemaLocation(String schemaLocation) {
        this.schemaLocation = schemaLocation;
    }

    public String getNoNamespaceSchemaLocation() {
        return noNamespaceSchemaLocation;
    }

    public void setNoNamespaceSchemaLocation(String noNamespaceSchemaLocation) {
        this.noNamespaceSchemaLocation = noNamespaceSchemaLocation;
    }

    public String getIndentString() {
        return indentString;
    }

    public void setIndentString(String indentString) {
        this.indentString = indentString;
    }

    public String getCharset() {
        return charset;
    }

    public void setCharset(String charset) {
        this.charset = charset;
    }
}
