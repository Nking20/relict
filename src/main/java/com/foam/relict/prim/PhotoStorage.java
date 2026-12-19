package com.foam.relict.prim;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** One bounded, serial file worker per server; it must only receive detached data and Paths. */
final class PhotoStorage implements AutoCloseable {
    private final ThreadPoolExecutor worker;

    PhotoStorage() {
        worker=new ThreadPoolExecutor(1,1,30,TimeUnit.SECONDS,new ArrayBlockingQueue<>(16),task->{
            var thread=new Thread(task,"Relict photo storage");
            thread.setDaemon(true);
            return thread;
        });
        worker.allowCoreThreadTimeOut(true);
    }

    boolean submit(Runnable task) {
        try {
            worker.execute(task);
            return true;
        } catch(RejectedExecutionException busy) {
            return false;
        }
    }

    static void write(Path file,byte[] pixels)throws IOException {
        Files.createDirectories(file.getParent());
        var temp=Files.createTempFile(file.getParent(),"print-",".tmp");
        try {
            try(var out=new GZIPOutputStream(Files.newOutputStream(temp))){
                out.write(pixels);
            }
            Files.move(temp,file);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    static byte[] read(Path file,int limit)throws IOException {
        try(var in=new GZIPInputStream(Files.newInputStream(file))){
            return in.readNBytes(limit);
        }
    }

    @Override public void close() {
        worker.shutdownNow();
    }
}
