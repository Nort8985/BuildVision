import java.io.IOException;
import java.io.PrintWriter;
import java.io.Writer;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Developer tool: prints the exact 1.21.11 API surface of selected Minecraft/Fabric classes so the mod can be
 * written against real signatures. Run with {@code gradlew dumpApi}. Never shipped in the mod jar.
 */
public final class DumpApi {
	public static void main(String[] args) throws Exception {
		Path out = Path.of(args.length > 0 ? args[0] : "ci/api.txt");
		List<String> classes = new ArrayList<>();
		List<String> packages = new ArrayList<>();

		for (int i = 1; i < args.length; i++) {
			if (args[i].startsWith("-pkg:")) {
				packages.add(args[i].substring(5));
			} else {
				classes.add(args[i]);
			}
		}

		Files.createDirectories(out.getParent());
		try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(out, StandardCharsets.UTF_8))) {
			for (String pkg : packages) {
				for (String name : scanPackage(pkg)) {
					classes.add(name);
				}
			}
			Collections.sort(classes);
			for (String name : classes) {
				dump(writer, name);
			}
		}
		System.out.println("wrote " + out.toAbsolutePath());
	}

	private static List<String> scanPackage(String prefix) throws Exception {
		List<String> result = new ArrayList<>();
		String resource = prefix.replace('.', '/');
		ClassLoader loader = DumpApi.class.getClassLoader();

		URL self = Class.forName("net.minecraft.client.Minecraft", false, loader).getProtectionDomain().getCodeSource().getLocation();
		try (JarFile jar = new JarFile(Path.of(self.toURI()).toFile())) {
			Enumeration<JarEntry> entries = jar.entries();
			while (entries.hasMoreElements()) {
				String entry = entries.nextElement().getName();
				if (entry.startsWith(resource + "/") && entry.endsWith(".class") && !entry.contains("$")) {
					result.add(entry.substring(0, entry.length() - 6).replace('/', '.'));
				}
			}
		}
		// fabric api jars as well
		for (Enumeration<URL> it = loader.getResources(resource); it.hasMoreElements();) {
			URL url = it.nextElement();
			if ("file".equals(url.getProtocol())) {
				Path dir = Path.of(url.toURI());
				try (var stream = Files.list(dir)) {
					stream.filter(p -> p.toString().endsWith(".class") && !p.getFileName().toString().contains("$"))
							.forEach(p -> {
								String simple = p.getFileName().toString().replace(".class", "");
								result.add(prefix + "." + simple);
							});
				}
			}
		}
		return result;
	}

	private static void dump(Writer writer, String className) {
		try {
			Class<?> type = Class.forName(className, false, DumpApi.class.getClassLoader());
			StringBuilder sb = new StringBuilder();
			sb.append("=== ").append(type.getName()).append(type.isInterface() ? " (interface)" : "").append(" ===\n");
			if (type.getSuperclass() != null && type.getSuperclass() != Object.class) {
				sb.append("  extends ").append(type.getSuperclass().getName()).append('\n');
			}
			for (Class<?> itf : type.getInterfaces()) {
				sb.append("  implements ").append(itf.getName()).append('\n');
			}
			for (Constructor<?> ctor : type.getDeclaredConstructors()) {
				sb.append("  CTOR ").append(params(ctor.getParameterTypes())).append('\n');
			}
			List<String> members = new ArrayList<>();
			for (Method method : type.getMethods()) {
				if (method.getDeclaringClass() == Object.class) {
					continue;
				}
				String flags = (Modifier.isStatic(method.getModifiers()) ? " static" : "")
						+ (method.isDefault() ? " default" : "")
						+ (Modifier.isAbstract(method.getModifiers()) ? " abstract" : "");
				members.add("  METHOD" + flags + " " + simple(method.getReturnType()) + " " + method.getName()
						+ "(" + params(method.getParameterTypes()) + ")");
			}
			for (Field field : type.getFields()) {
				members.add("  FIELD " + (Modifier.isStatic(field.getModifiers()) ? "static " : "")
						+ simple(field.getType()) + " " + field.getName());
			}
			Collections.sort(members);
			for (String member : members) {
				sb.append(member).append('\n');
			}
			sb.append('\n');
			writer.write(sb.toString());
		} catch (Throwable throwable) {
			try {
				writer.write("=== " + className + " === MISSING/ERROR: " + throwable + "\n\n");
			} catch (IOException ignored) {
				// nothing we can do
			}
		}
	}

	private static String params(Class<?>[] types) {
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < types.length; i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append(simple(types[i]));
		}
		return sb.toString();
	}

	private static String simple(Class<?> type) {
		if (type.isArray()) {
			return simple(type.getComponentType()) + "[]";
		}
		return type.getSimpleName();
	}
}
