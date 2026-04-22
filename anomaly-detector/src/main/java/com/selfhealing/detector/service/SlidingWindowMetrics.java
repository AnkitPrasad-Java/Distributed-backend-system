package com.selfhealing.detector.service;

import java.util.LinkedList;
import java.util.Queue;

public class SlidingWindowMetrics {
    private final int windowSize;
    private final Queue<Double> values = new LinkedList<>();
    private double sum = 0;
    private double sumSq = 0;

    public SlidingWindowMetrics(int windowSize) {
        this.windowSize = windowSize;
    }

    public synchronized void add(double value) {
        if (values.size() >= windowSize) {
            double oldest = values.poll();
            sum -= oldest;
            sumSq -= (oldest * oldest);
        }
        values.add(value);
        sum += value;
        sumSq += (value * value);
    }

    public synchronized double getAverage() {
        if (values.isEmpty()) return 0;
        return sum / values.size();
    }

    public synchronized double getStandardDeviation() {
        if (values.size() < 2) return 0;
        double mean = getAverage();
        double variance = (sumSq / values.size()) - (mean * mean);
        return Math.sqrt(Math.max(0, variance));
    }

    public synchronized double calculateZScore(double value) {
        double stdDev = getStandardDeviation();
        if (stdDev == 0) return 0;
        return Math.abs(value - getAverage()) / stdDev;
    }

    public synchronized boolean isFull() {
        return values.size() >= windowSize;
    }
}
