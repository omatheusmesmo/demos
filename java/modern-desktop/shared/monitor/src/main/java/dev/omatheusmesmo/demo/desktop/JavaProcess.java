package dev.omatheusmesmo.demo.desktop;

public record JavaProcess(long pid, String name, int memoryMb, double cpuPercent, int threads) {
}
