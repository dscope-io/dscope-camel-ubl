package io.dscope.tools.karavan;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import com.helger.ubl21.UBL21Marshaller;

import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlElementRef;

/**
 * Generates Karavan model metadata for all UBL 2.1 document types supported by ph-ubl.
 *
 * <p>Enumerates every public static factory method on {@link UBL21Marshaller}
 * (e.g. {@code invoice()}, {@code creditNote()}, {@code order()}, …),
 * introspects the corresponding JAXB class, and writes:
 * <ul>
 *   <li>One JSON file per document type into
 *       {@code src/main/resources/karavan/metadata/model/}
 *       named {@code {documentType}_{ClassName}.json}</li>
 *   <li>A consolidated {@code model-labels.json} with human-friendly field labels</li>
 * </ul>
 *
 * <p>Run via Maven:
 * <pre>mvn -Pkaravan-metadata compile exec:java</pre>
 */
public class UBLKaravanModelGenerator {

    private static final String OUT_DIR    = "src/main/resources/karavan/metadata/model";
    private static final String LABELS_FILE = "src/main/resources/karavan/metadata/model-labels.json";

    public static void main(String[] args) throws Exception {
        ObjectMapper om = new ObjectMapper();
        new File(OUT_DIR).mkdirs();

        Map<String, String> allLabels = new TreeMap<>();
        int processed = 0;
        int skipped   = 0;

        for (Method m : UBL21Marshaller.class.getMethods()) {
            if (!Modifier.isStatic(m.getModifiers())) continue;
            if (m.getParameterCount() != 0) continue;
            if (!m.getReturnType().getSimpleName().equals("UBL21JAXBMarshaller")) continue;

            // Extract the JAXB document class from the generic return type
            Type genericReturn = m.getGenericReturnType();
            if (!(genericReturn instanceof ParameterizedType pt)) continue;
            Type[] typeArgs = pt.getActualTypeArguments();
            if (typeArgs.length == 0) continue;

            String qualifiedClassName = typeArgs[0].getTypeName();
            String documentType = m.getName(); // e.g. "invoice", "creditNote"

            try {
                Class<?> model = Class.forName(qualifiedClassName);

                ObjectNode root = om.createObjectNode();
                root.put("model",        model.getSimpleName());
                root.put("package",      model.getPackageName());
                root.put("qualifiedName", model.getName());
                root.put("documentType", documentType);
                root.put("ublVersion",   "2.1");

                ArrayNode fields = root.putArray("fields");

                // Declared fields first
                for (Field f : model.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;

                    ObjectNode field = fields.addObject();
                    field.put("name",        f.getName());
                    field.put("type",        simplify(f.getGenericType()));
                    field.put("cardinality", cardinality(f));
                    field.put("jaxbElement", isJaxbElementRef(f));
                    field.put("required",    isRequired(f));
                    field.put("description", "");

                    allLabels.put(model.getSimpleName() + "." + f.getName(),
                                  generateLabel(f.getName()));
                }

                // Getter fallback for properties not exposed as declared fields
                for (Method getter : model.getMethods()) {
                    if (getter.getParameterCount() == 0 && getter.getName().startsWith("get")) {
                        String name = decap(getter.getName().substring(3));
                        if (!hasField(fields, name)) {
                            ObjectNode fn = fields.addObject();
                            fn.put("name",        name);
                            fn.put("type",        simplify(getter.getGenericReturnType()));
                            fn.put("cardinality", cardinality(getter.getGenericReturnType()));
                            fn.put("jaxbElement", false);
                            fn.put("required",    false);
                            fn.put("description", "");
                        }
                    }
                }

                String fileName = OUT_DIR + "/" + documentType + "_" + model.getSimpleName() + ".json";
                om.writerWithDefaultPrettyPrinter().writeValue(new File(fileName), root);
                System.out.println("Wrote " + fileName);
                processed++;

            } catch (ClassNotFoundException e) {
                System.err.println("Skipped " + qualifiedClassName + ": class not found");
                skipped++;
            }
        }

        System.out.printf("%nProcessed: %d document types%n", processed);
        System.out.printf("Skipped:   %d%n", skipped);

        System.out.printf("%nGenerating model-labels.json with %d labels...%n", allLabels.size());
        om.writerWithDefaultPrettyPrinter().writeValue(new File(LABELS_FILE), allLabels);
        System.out.println("Wrote " + LABELS_FILE);
    }

    // -------------------------------------------------------------------------
    // Label generation
    // -------------------------------------------------------------------------

    /** Converts a camelCase field name to a human-readable label.
     *  E.g. {@code invoiceTypeCode} → {@code "Invoice Type Code"}. */
    private static String generateLabel(String fieldName) {
        String[] words = fieldName.split("(?<=[a-z])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])");
        StringBuilder label = new StringBuilder();
        for (String word : words) {
            if (label.length() > 0) label.append(" ");
            if (!word.isEmpty()) {
                label.append(Character.toUpperCase(word.charAt(0)));
                if (word.length() > 1) label.append(word.substring(1));
            }
        }
        return label.toString();
    }

    // -------------------------------------------------------------------------
    // Type helpers
    // -------------------------------------------------------------------------

    private static String simplify(Type t) {
        String s = t.getTypeName();
        if (s.startsWith("java.util.List")) {
            int lt = s.indexOf('<'), gt = s.lastIndexOf('>');
            if (lt > 0 && gt > lt) return "List<" + simplifyString(s.substring(lt + 1, gt)) + ">";
        }
        if (s.startsWith("jakarta.xml.bind.JAXBElement")) {
            int lt = s.indexOf('<'), gt = s.lastIndexOf('>');
            if (lt > 0 && gt > lt) return "JAXBElement<" + simplifyString(s.substring(lt + 1, gt)) + ">";
        }
        int lastDot = s.lastIndexOf('.');
        return lastDot > 0 ? s.substring(lastDot + 1) : s;
    }

    private static String simplifyString(String s) {
        int lastDot = s.lastIndexOf('.');
        return lastDot > 0 ? s.substring(lastDot + 1) : s;
    }

    private static String cardinality(Field f) {
        return List.class.isAssignableFrom(f.getType()) ? "0..n" : "0..1";
    }

    private static String cardinality(Type t) {
        return t.getTypeName().startsWith("java.util.List") ? "0..n" : "0..1";
    }

    private static boolean isJaxbElementRef(Field f) {
        return f.getAnnotation(XmlElementRef.class) != null;
    }

    private static boolean isRequired(Field f) {
        XmlElement xe = f.getAnnotation(XmlElement.class);
        return xe != null && xe.required();
    }

    private static boolean hasField(ArrayNode fields, String name) {
        for (var n : fields) if (Objects.equals(n.get("name").asText(), name)) return true;
        return false;
    }

    private static String decap(String s) {
        return s.isEmpty() ? s : Character.toLowerCase(s.charAt(0)) + s.substring(1);
    }
}
