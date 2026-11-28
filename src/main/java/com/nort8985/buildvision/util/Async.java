package com.nort8985.buildvision.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.client.Minecraft;

/**
 * Single daemon worker used for schematic file IO and parsing. Only pure data work may run here;
 * anything that touches the client world must be scheduled back onto the render thread with
 * {@link #client(Runnable)}.
 */
public final class Async {
	private static final AtomicInteger THREAD_ID = new AtomicInteger();
	private static final ExecutorService WORKER = Executors.newFixedThreadPool(1, new ThreadFactory() {
		@Override
		public Thread newThread(Runnable runnable) {
			Thread thread = new Thread(runnable, "BuildVision-IO-" + THREAD_ID.incrementAndGet());
			thread.setDaemon(true);
			thread.setPriority(Thread.NORM_PRIORITY - 1);
			return thread;
		}
	});

	private Async() {
	}

	public static void submit(Runnable task) {
		WORKER.execute(task);
	}

	public static void client(Runnable task) {
		Minecraft.getInstance().execute(task);
	}
}
