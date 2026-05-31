# dScope Camel UBL Component

dscope-camel-ubl is an Apache Camel component for marshaling and unmarshaling UBL 2.1 documents using ph-ubl JAXB models.

## What It Does

- Unmarshal UBL payloads from:
  - XML (type=xml, default)
  - DOM Document (type=dom)
- Marshal UBL payloads to:
  - XML (type=xml, default)
  - DOM Document (type=dom)
- Resolves UBL 2.1 document marshallers from com.helger.ubl21.UBL21Marshaller.

## Maven Coordinates

```xml
<dependency>
  <groupId>io.dscope</groupId>
  <artifactId>dscope-camel-ubl</artifactId>
  <version>1.0.0</version>
</dependency>
```

## Requirements

- Java 21+
- Maven 3.9+
- Apache Camel 4.20.0 (component is built and tested with this version)

## Component URI

```text
ubl:marshal?...    # marshal route endpoint
ubl:unmarshal?...  # unmarshal route endpoint
```

## Endpoint Options

- type (xml | dom, default: xml)
  - Payload format to read/write.
- documentType (example: invoice, creditNote, order)
  - UBL 2.1 document type method to invoke on UBL21Marshaller.
  - Supports normalization from formats like InvoiceType, invoice, credit-note.
- formattedOutput (true | false)
  - Controls pretty-printed XML output.
- useSchema (true | false)
  - Enables/disables UBL XSD schema usage for marshal/unmarshal.
- schemaLocation
  - XML `xsi:schemaLocation` value to emit during marshalling.
- noNamespaceSchemaLocation
  - XML `xsi:noNamespaceSchemaLocation` value to emit during marshalling.
- indentString
  - Indentation string used when `formattedOutput=true`.
- charset (example: UTF-8)
  - Charset to use during marshalling.

## Message Headers

You can pass metadata through Camel headers:

- documentType
- formattedOutput
- useSchema
- schemaLocation
- noNamespaceSchemaLocation
- indentString
- charset

This maps to constant in code:

- UBLProducer.DOCUMENT_TYPE_HEADER
- UBLProducer.FORMATTED_OUTPUT_HEADER
- UBLProducer.USE_SCHEMA_HEADER
- UBLProducer.SCHEMA_LOCATION_HEADER
- UBLProducer.NO_NAMESPACE_SCHEMA_LOCATION_HEADER
- UBLProducer.INDENT_STRING_HEADER
- UBLProducer.CHARSET_HEADER

## Body Behavior

### Marshal

- Input body:
  - UBL JAXB object (for example InvoiceType)
- Output body:
  - XML String (type=xml)
  - org.w3c.dom.Document (type=dom)

### Unmarshal

- Input body:
  - XML String (type=xml)
  - org.w3c.dom.Document (type=dom)
- Output body:
  - UBL JAXB object (for example InvoiceType)

## Java DSL Example

```java
from("direct:unmarshalInvoice")
    .to("ubl:unmarshal?documentType=invoice")
    .to("log:unmarshalled");

from("direct:marshalInvoice")
    .to("ubl:marshal?documentType=invoice")
    .to("log:marshalled");
```

## YAML DSL Example

```yaml
- route:
    id: ubl-invoice-unmarshal-route
    from:
      uri: file:data/input
      parameters:
        noop: true
      steps:
        - to:
            uri: ubl:unmarshal
            parameters:
              documentType: invoice
        - to:
            uri: ubl:marshal
            parameters:
              documentType: invoice
              type: xml
        - to:
            uri: file:data/output
            parameters:
              fileName: "${header.CamelFileName}.out.xml"
```

## Integration Test Sample

A real UBL 2.1 invoice sample is included at:

- src/test/resources/ubl/invoice-2.1.xml

Round-trip test coverage is in:

- src/test/java/io/dscope/camel/ubl/UBLProducerIntegrationTest.java

## Build This Component

```bash
mvn clean verify
```

Install locally:

```bash
mvn clean install
```

