package com.shimizukenta.secs.impl;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Utility class providing factory methods for creating default {@link ExecutorService} instances.
 */
public final class DefaultExecutors {
	
	private DefaultExecutors() {
		// Nothing
	}
	
	/**
	 * Creates a new {@link ExecutorService}.
	 *
	 * @implNote This implementation may be updated to use a better {@link ExecutorService}
	 *           in the future.
	 * @return a newly created {@link ExecutorService}
	 */
	public static ExecutorService newExecutorService() {
		return Executors.newCachedThreadPool(r -> {
			Thread th = new Thread(r);
			th.setDaemon(true);
			return th;
		});
	}
	
}
