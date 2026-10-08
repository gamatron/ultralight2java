package net.gamatron.ujr.platform.jni.dom;

/** Work errors travel with this task, then propagate on the renderer's completion boundary. */
public final class JNIDomJSWorker {
    private final Runnable work;
    private final Runnable complete;
    private volatile Throwable failure;
    public JNIDomJSWorker(Runnable work, Runnable complete) {
        this.work = java.util.Objects.requireNonNull(work, "work"); this.complete = complete;
    }
    public void run() {
        try { work.run(); } catch (Throwable problem) { failure = problem; }
    }
    public void finish() throws Throwable {
        Throwable problem = failure;
        try { if (complete != null) complete.run(); }
        catch (Throwable completionFailure) {
            if (problem == null) problem = completionFailure;
            else if (problem != completionFailure) problem.addSuppressed(completionFailure);
        }
        if (problem != null) throw problem;
    }
}
