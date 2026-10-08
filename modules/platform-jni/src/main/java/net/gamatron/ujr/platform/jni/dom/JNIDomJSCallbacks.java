package net.gamatron.ujr.platform.jni.dom;

import net.gamatron.ujr.api.dom.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;

/** Native callback entry. Return/throw handles are consumed; callback arguments are borrowed. */
public final class JNIDomJSCallbacks {
    private JNIDomJSCallbacks() {}
    public static JNIDomJSConstructionResult construct(Object handler, long contextHandle, long[] arguments) {
        var construction = new java.util.concurrent.atomic.AtomicReference<DomJSConstruction>();
        long[] result = call((Function<DomJSCall, DomJSValue>) invocation -> {
            @SuppressWarnings("unchecked") var callback = (Function<DomJSCall, DomJSConstruction>) handler;
            construction.set(callback.apply(invocation)); return null;
        }, contextHandle, 0, arguments);
        var value = construction.get();
        return new JNIDomJSConstructionResult(value == null ? 0 : value.instance(), value == null ? null : value.holder(), result[1]);
    }
    public static long[] classMethod(Object handler, long instance, long contextHandle, long thisHandle, long[] arguments) {
        @SuppressWarnings("unchecked") var callback = (Function<DomJSInstanceCall, DomJSValue>) handler;
        return call((Function<DomJSCall, DomJSValue>) invocation -> callback.apply(new DomJSInstanceCall(instance, invocation)), contextHandle, thisHandle, arguments);
    }
    public static long[] classGet(Object handler, long instance, long contextHandle) {
        return call((Function<DomJSCall, DomJSValue>) invocation -> ((JNIDomJSClassProperty)handler).getter().apply(
                new DomJSInstanceContext(instance, invocation.context())), contextHandle, 0, new long[0]);
    }
    public static long[] classSet(Object handler, long instance, long contextHandle, long valueHandle) {
        var accepted = new AtomicBoolean();
        long[] result = call((Function<DomJSCall, DomJSValue>) invocation -> {
            accepted.set(((JNIDomJSClassProperty)handler).setter().test(new DomJSInstanceContext(instance, invocation.context()), invocation.arguments()[0])); return null;
        }, contextHandle, 0, new long[]{valueHandle});
        result[0] = accepted.get() ? 1 : 0; return result;
    }
    public static DomJSClassObject wrapClassObject(long value, boolean taken) {
        DomJSValue wrapped = null;
        try { wrapped = JNIDomJSValue.wrap(value); return new DomJSClassObject(wrapped, taken); }
        catch (Throwable failure) { if (wrapped != null) wrapped.close(); else if (value != 0) destroyPromiseValue(value); throw failure; }
    }
    public static long[] eventArgs(Object handler, long contextHandle, int capacity) throws Throwable {
        var active = new AtomicBoolean(true);
        DomJSValue[] values = null;
        long[] handles = null;
        Throwable failure = null;
        try (var context = JNIDomJSContext.borrowScoped(contextHandle, active::get)) {
            @SuppressWarnings("unchecked") var callback = (Function<DomJSContext, DomJSValue[]>) handler;
            try {
                values = callback.apply(context);
                if (values == null) handles = new long[0];
                else {
                    if (values.length > capacity) throw new IllegalArgumentException("Too many event arguments");
                    handles = new long[values.length];
                    for (int i = 0; i < values.length; i++) if (values[i] != null)
                        handles[i] = ((JNIDomJSValue)values[i]).retainHandleForCallback();
                }
            } catch (Throwable problem) { failure = problem; }
            finally {
                active.set(false);
                if (values != null) for (var value : values) if (value != null) {
                    try { value.close(); }
                    catch (Throwable cleanup) { if (failure == null) failure = cleanup; else if (failure != cleanup) failure.addSuppressed(cleanup); }
                }
            }
            if (failure != null) {
                if (handles != null) for (long handle : handles) if (handle != 0) destroyPromiseValue(handle);
                throw failure;
            }
            return handles;
        }
    }
    public static long[] propertyGet(Object handler, long contextHandle) {
        return complete(((JNIDomJSProperty) handler).getter(), contextHandle);
    }
    public static long[] propertySet(Object handler, long contextHandle, long valueHandle) {
        var accepted = new AtomicBoolean();
        long[] result = call((Function<DomJSCall, DomJSValue>) invocation -> {
            accepted.set(((JNIDomJSProperty) handler).setter().test(invocation.context(), invocation.arguments()[0]));
            return null;
        }, contextHandle, 0, new long[]{valueHandle});
        result[0] = accepted.get() ? 1 : 0;
        return result;
    }
    public static void async(Object handler, long contextHandle, long thisHandle, long[] arguments, DomJSPromiseResolver resolver) {
        try {
            call((Function<DomJSCall, DomJSValue>) invocation -> {
                @SuppressWarnings("unchecked") var callback = (java.util.function.Consumer<DomJSAsyncCall>) handler;
                try { callback.accept(new DomJSAsyncCall(invocation, resolver)); }
                catch (DomJSThrow rejected) {
                    try (var reason = rejected.value()) { resolver.reject(reason); }
                    finally { resolver.close(); }
                }
                return null;
            }, contextHandle, thisHandle, arguments);
        } catch (Throwable failure) {
            try { resolver.close(); } catch (Throwable cleanup) { if (cleanup != failure) failure.addSuppressed(cleanup); }
            throw failure;
        }
    }
    public static long[] complete(Object handler, long contextHandle) {
        @SuppressWarnings("unchecked") var callback = (Function<DomJSContext, DomJSValue>) handler;
        return call((Function<DomJSCall, DomJSValue>) invocation -> callback.apply(invocation.context()), contextHandle, 0, new long[0]);
    }
    public static void settled(Object handler, long contextHandle, long resultHandle, boolean rejected) {
        var active = new AtomicBoolean(true);
        try (var context = JNIDomJSContext.borrowScoped(contextHandle, active::get);
             var result = JNIDomJSValue.borrowScoped(resultHandle, active::get)) {
            @SuppressWarnings("unchecked") var callback = (java.util.function.Consumer<DomJSPromiseSettled>) handler;
            try { callback.accept(new DomJSPromiseSettled(context, result, rejected)); } finally { active.set(false); }
        }
    }
    public static DomJSPromise wrapPromise(long value, long resolver) {
        DomJSValue wrappedValue = null;
        DomJSPromiseResolver wrappedResolver = null;
        try {
            wrappedValue = JNIDomJSValue.wrap(value);
            wrappedResolver = JNIDomJSPromiseResolver.wrap(resolver);
            return new DomJSPromise(wrappedValue, wrappedResolver);
        } catch (Throwable failure) {
            if (wrappedValue != null) wrappedValue.close(); else destroyPromiseValue(value);
            if (wrappedResolver != null) wrappedResolver.close(); else destroyPromiseResolver(resolver);
            throw failure;
        }
    }
    private static native void destroyPromiseValue(long handle);
    private static native void destroyPromiseResolver(long handle);
    public static void contextTask(Object handler, long contextHandle) {
        var active = new AtomicBoolean(true);
        try (var context = JNIDomJSContext.borrowScoped(contextHandle, active::get)) {
            @SuppressWarnings("unchecked") var callback = (java.util.function.Consumer<DomJSContext>) handler;
            try { callback.accept(context); } finally { active.set(false); }
        }
    }
    public static long[] call(Object handler, long contextHandle, long thisHandle, long[] arguments) {
        var active = new AtomicBoolean(true);
        var context = JNIDomJSContext.borrowScoped(contextHandle, active::get);
        var receiver = JNIDomJSValue.borrowScoped(thisHandle, active::get);
        var values = new DomJSValue[arguments.length];
        var result = new long[2];
        try {
            for (int i = 0; i < values.length; i++) values[i] = JNIDomJSValue.borrowScoped(arguments[i], active::get);
            @SuppressWarnings("unchecked") var callback = (Function<DomJSCall, DomJSValue>) handler;
            try (var returned = callback.apply(new DomJSCall(context, receiver, values))) {
                if (returned != null) result[0] = ((JNIDomJSValue) returned).retainHandleForCallback();
            } catch (DomJSThrow thrown) {
                try (var value = thrown.value()) { result[1] = ((JNIDomJSValue) value).retainHandleForCallback(); }
            }
            return result;
        } finally {
            active.set(false);
            for (var value : values) if (value != null) value.close();
            if (receiver != null) receiver.close();
            if (context != null) context.close();
        }
    }
}
