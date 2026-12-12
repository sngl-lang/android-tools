import java.io.IOException;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.Enumeration;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Writes a reflect-config.json naming every extension point's type in the
 * compiler jar, so a native image can look each one up by name.
 *
 * <pre>java -cp &lt;compiler classpath&gt; ExtensionPoints.java &lt;kotlin-compiler.jar&gt; &lt;out.json&gt;</pre>
 *
 * IntelliJ's core registers an extension point under its type's name and,
 * the first time anything asks for its extensions, loads that type with
 * Class.forName and makes an array of it. A native image answers either only
 * for a class its reflection config names, and the tracing agent only sees
 * the extension points a traced compile happens to reach: a library whose
 * Java packages carry annotations reaches JvmElementProvider, which sngl's
 * examples never did. An extension point is declared as a static
 * ExtensionPointName&lt;T&gt; (or ProjectExtensionPointName&lt;T&gt;) field, so
 * every such field's T, and T[], is named here, reached or not.
 */
public class ExtensionPoints {
    public static void main(String[] args) throws IOException {
        ClassLoader loader = ExtensionPoints.class.getClassLoader();
        TreeSet<String> types = new TreeSet<>();
        try (JarFile jar = new JarFile(args[0])) {
            for (Enumeration<JarEntry> e = jar.entries(); e.hasMoreElements(); ) {
                String entry = e.nextElement().getName();
                if (!entry.endsWith(".class") || entry.startsWith("META-INF/")) {
                    continue;
                }
                String name = entry.substring(0, entry.length() - ".class".length()).replace('/', '.');
                Field[] fields;
                try {
                    fields = Class.forName(name, false, loader).getDeclaredFields();
                } catch (Throwable t) {
                    // A class whose dependencies this classpath lacks (an IDE
                    // or another platform's) declares nothing a compile uses.
                    continue;
                }
                for (Field f : fields) {
                    if (!Modifier.isStatic(f.getModifiers())) {
                        continue;
                    }
                    String raw = f.getType().getName();
                    if (!raw.endsWith(".ExtensionPointName") && !raw.endsWith(".ProjectExtensionPointName")) {
                        continue;
                    }
                    Type g;
                    try {
                        g = f.getGenericType();
                    } catch (Throwable t) {
                        continue;
                    }
                    if (g instanceof ParameterizedType p && p.getActualTypeArguments()[0] instanceof Class<?> c) {
                        types.add(c.getName());
                    }
                }
            }
        }
        try (PrintWriter out = new PrintWriter(args[1])) {
            out.println("[");
            String sep = "";
            for (String t : types) {
                out.printf("%s{\"name\":\"%s\"},%n{\"name\":\"[L%s;\"}", sep, t, t);
                sep = ",\n";
            }
            out.println();
            out.println("]");
        }
        System.err.println("extension points: " + types.size());
    }
}
