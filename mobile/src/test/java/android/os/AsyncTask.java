package android.os;

import java.util.concurrent.Executor;

/** Runs the task on the executor it is given. The one in Android's library for tests does nothing. */
@SuppressWarnings("unchecked")
public abstract class AsyncTask<Params, Progress, Result> {
    /** Runs each task at once, in the thread of the test. */
    public static final Executor THREAD_POOL_EXECUTOR = Runnable::run;

    protected abstract Result doInBackground(Params... params);

    @SafeVarargs
    public final AsyncTask<Params, Progress, Result> executeOnExecutor(Executor executor, Params... params) {
        executor.execute(() -> doInBackground(params));
        return this;
    }

    @SafeVarargs
    public final AsyncTask<Params, Progress, Result> execute(Params... params) {
        throw new UnsupportedOperationException();
    }
}
