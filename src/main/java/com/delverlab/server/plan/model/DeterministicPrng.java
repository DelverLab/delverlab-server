package com.delverlab.server.plan.model;

import java.util.List;

/**
 * Cross-language deterministic PRNG implementing SplitMix64.
 *
 * <p>Uses 64-bit unsigned arithmetic with identical behavior in Java ({@code long} with {@code >>>})
 * and C# ({@code ulong} with {@code >>}) so server and Unity SDK generate identical session plans.
 */
public final class DeterministicPrng {

	public static final String ALGORITHM = "splitmix64";

	private long state;

	public DeterministicPrng(long seed) {
		this.state = seed;
	}

	public long nextLong() {
		long z = (state += 0x9E3779B97F4A7C15L);
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}

	/**
	 * Unbiased uniform integer in {@code [0, bound)} using unsigned 64-bit rejection sampling.
	 */
	public int nextInt(int bound) {
		if (bound <= 0) {
			throw new IllegalArgumentException("bound must be positive");
		}
		long uBound = Integer.toUnsignedLong(bound);
		long threshold = Long.remainderUnsigned(-uBound, uBound);
		while (true) {
			long r = nextLong();
			if (Long.compareUnsigned(r, threshold) >= 0) {
				return (int) Long.remainderUnsigned(r, uBound);
			}
		}
	}

	public <T> void shuffle(List<T> items) {
		for (int i = items.size() - 1; i > 0; i--) {
			int j = nextInt(i + 1);
			T tmp = items.get(i);
			items.set(i, items.get(j));
			items.set(j, tmp);
		}
	}

}
