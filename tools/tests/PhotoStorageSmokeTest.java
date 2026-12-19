package com.foam.relict.prim;

import java.nio.file.Files;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

// Compile with PhotoStorage.java using JDK 21; does not need Minecraft or Gradle.
public final class PhotoStorageSmokeTest {
    public static void main(String[] args) throws Exception {
        var directory=Files.createTempDirectory("relict-photo-smoke");
        try(var storage=new PhotoStorage()){
            var caller=Thread.currentThread();
            for(int size:new int[]{73728,294912,131072,524288}){
                var file=directory.resolve("shot-"+size+".rgb.gz");
                var pixels=new byte[size];
                new Random(size).nextBytes(pixels);
                var done=new CompletableFuture<Void>();
                assertTrue(storage.submit(()->{
                    try{
                        assertTrue(Thread.currentThread()!=caller,"disk work must not run on the caller");
                        PhotoStorage.write(file,pixels);
                        assertTrue(Arrays.equals(pixels,PhotoStorage.read(file,size+1)),"complete gzip round trip");
                        assertTrue(PhotoStorage.read(file,17).length==17,"bounded read");
                        done.complete(null);
                    }catch(Throwable failure){done.completeExceptionally(failure);}
                }),"write starts");
                done.get(5,TimeUnit.SECONDS);
            }
            var started=new CountDownLatch(1);
            var release=new CountDownLatch(1);
            try{
                assertTrue(storage.submit(()->{
                    started.countDown();
                    try{release.await();}
                    catch(InterruptedException interrupted){Thread.currentThread().interrupt();}
                }),"worker starts");
                assertTrue(started.await(5,TimeUnit.SECONDS),"worker is occupied");
                for(int i=0;i<16;i++)assertTrue(storage.submit(()->{}),"bounded queue accepts slot "+i);
                assertTrue(!storage.submit(()->{}),"bounded queue rejects overflow instead of running inline");
            }finally{release.countDown();}
        }finally{
            try(var paths=Files.walk(directory)){
                for(var path:paths.sorted(Comparator.reverseOrder()).toList())Files.deleteIfExists(path);
            }
        }
        System.out.println("PASS: 4 photo sizes, bounded gzip reads, worker thread and queue backpressure");
    }

    private static void assertTrue(boolean value,String message){
        if(!value)throw new AssertionError(message);
    }
}
