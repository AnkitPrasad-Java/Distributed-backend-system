package com.selfhealing.node.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/debug")
@Slf4j
public class FailureSimulationController {

    private final List<byte[]> memoryLeakList = new ArrayList<>();
    private final ExecutorService fixedThreadPool = Executors.newFixedThreadPool(10);

    @GetMapping("/cpu-spike")
    public String cpuSpike(@RequestParam(defaultValue = "10") int seconds) {
        log.info("Simulating CPU spike for {} seconds", seconds);
        long end = System.currentTimeMillis() + (seconds * 1000L);
        new Thread(() -> {
            while (System.currentTimeMillis() < end) {
                // High CPU work
                Math.sqrt(Math.random());
            }
            log.info("CPU spike simulation finished");
        }).start();
        return "CPU spike simulation started for " + seconds + " seconds";
    }

    @GetMapping("/memory-leak")
    public String memoryLeak(@RequestParam(defaultValue = "100") int megabytes) {
        log.info("Simulating memory leak of {} MB", megabytes);
        byte[] leak = new byte[megabytes * 1024 * 1024];
        memoryLeakList.add(leak);
        return "Added " + megabytes + " MB to heap. Total leaks: " + memoryLeakList.size();
    }

    @GetMapping("/thread-exhaustion")
    public String threadExhaustion(@RequestParam(defaultValue = "20") int seconds) {
        log.info("Simulating thread exhaustion for {} seconds", seconds);
        for (int i = 0; i < 15; i++) {
            fixedThreadPool.submit(() -> {
                try {
                    log.info("Thread {} is busy sleeping", Thread.currentThread().getName());
                    TimeUnit.SECONDS.sleep(seconds);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        return "Submitted 15 blocking tasks to a 10-thread pool for " + seconds + " seconds";
    }

    @GetMapping("/crash")
    public void crash() {
        log.error("Simulating service crash via System.exit(1)");
        System.exit(1);
    }
}
