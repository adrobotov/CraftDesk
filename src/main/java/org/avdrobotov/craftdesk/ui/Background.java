package org.avdrobotov.craftdesk.ui;

import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * Запуск фоновых задач (обращений к БД) с возвратом результата в EDT.
 *
 * В Swing все обращения к базе выполняются вне EDT, иначе интерфейс
 * перестаёт отвечать на время запроса к Firebird.
 */
public final class Background {

    private Background() {}

    public static <T> void run(Callable<T> task, Consumer<T> onSuccess, Consumer<Exception> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception e) {
                    onError.accept(unwrap(e));
                }
            }
        }.execute();
    }

    /**
     * SwingWorker оборачивает исключение в ExecutionException — снимаем обёртку.
     */
    private static Exception unwrap(Exception e) {
        Throwable cause = e.getCause();
        return cause instanceof Exception ex ? ex : e;
    }
}