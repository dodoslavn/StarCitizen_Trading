package eu.dodoslav.sctrading.webcommon;

import jakarta.el.ELContext;
import jakarta.el.ELResolver;
import jakarta.el.PropertyNotWritableException;

import java.beans.FeatureDescriptor;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lets JSP expressions read records and enums written in modern Java style.
 *
 * Jakarta EL 5.0, which Tomcat 10.1 implements, resolves a property by
 * looking for {@code getFoo()}. Records and enums here expose {@code foo()},
 * so {@code ${route.commodity}} or {@code ${urgency.cssClass}} would not
 * resolve. Worse than failing loudly, an unresolved enum property renders as
 * empty text, so a page looks fine while silently losing its colours.
 *
 * Registering this means the domain keeps its natural accessors instead of
 * growing a parallel set of bean getters to satisfy the view layer.
 *
 * Read-only by design: both kinds are immutable.
 */
public final class ValueELResolver extends ELResolver {

    /** Reflection per expression per request would be wasteful. */
    private final Map<Class<?>, Map<String, MethodHandle>> accessors = new ConcurrentHashMap<>();

    @Override
    public Object getValue(ELContext context, Object base, Object property) {
        MethodHandle accessor = accessorFor(base, property);
        if (accessor == null) return null;

        context.setPropertyResolved(base, property);
        try {
            return accessor.invoke(base);
        } catch (Throwable e) {
            throw new IllegalStateException(
                    "Could not read '" + property + "' from " + base.getClass().getName(), e);
        }
    }

    @Override
    public Class<?> getType(ELContext context, Object base, Object property) {
        MethodHandle accessor = accessorFor(base, property);
        if (accessor == null) return null;
        context.setPropertyResolved(base, property);
        return accessor.type().returnType();
    }

    @Override
    public void setValue(ELContext context, Object base, Object property, Object value) {
        if (accessorFor(base, property) == null) return;
        context.setPropertyResolved(base, property);
        throw new PropertyNotWritableException(
                base.getClass().getName() + "." + property + " is read-only");
    }

    @Override
    public boolean isReadOnly(ELContext context, Object base, Object property) {
        if (accessorFor(base, property) == null) return false;
        context.setPropertyResolved(base, property);
        return true;
    }

    @Override
    public Iterator<FeatureDescriptor> getFeatureDescriptors(ELContext context, Object base) {
        return null;
    }

    @Override
    public Class<?> getCommonPropertyType(ELContext context, Object base) {
        return base != null && supported(base) ? String.class : null;
    }

    private MethodHandle accessorFor(Object base, Object property) {
        if (base == null || property == null || !supported(base)) return null;
        return accessors
                .computeIfAbsent(base.getClass(), ValueELResolver::mapAccessors)
                .get(property.toString());
    }

    /**
     * An enum constant with a body is an anonymous subclass, so isEnum() on
     * its class is false; instanceof is the reliable test.
     */
    private static boolean supported(Object base) {
        return base.getClass().isRecord() || base instanceof Enum<?>;
    }

    /**
     * Record components plus any other public no-argument accessor, so a
     * derived value like {@code margin()} reads the same way in a view as a
     * stored one like {@code commodity()}. Whether a figure is held or
     * computed is the type's business, not the template's.
     */
    private static Map<String, MethodHandle> mapAccessors(Class<?> type) {
        Map<String, MethodHandle> handles = new ConcurrentHashMap<>();
        MethodHandles.Lookup lookup = MethodHandles.publicLookup();

        RecordComponent[] components = type.getRecordComponents();
        for (RecordComponent component : components == null ? new RecordComponent[0] : components) {
            try {
                handles.put(component.getName(), lookup.unreflect(component.getAccessor()));
            } catch (IllegalAccessException e) {
                // A non-public record simply stays invisible to the view.
            }
        }

        for (Method method : type.getMethods()) {
            if (method.getParameterCount() != 0) continue;
            if (method.getReturnType() == void.class) continue;
            if (method.getDeclaringClass() == Object.class) continue;
            if (handles.containsKey(method.getName())) continue;
            try {
                handles.put(method.getName(), lookup.unreflect(method));
            } catch (IllegalAccessException e) {
                // Not reachable from here; skip it.
            }
        }
        return handles;
    }
}
