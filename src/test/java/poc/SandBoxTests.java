package poc;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;

import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.EventExecutorGroup;
import io.netty.util.concurrent.ScheduledFuture;

@SpringBootTest
class SandBoxTests {

	private final Logger log = LoggerFactory.getLogger(SandBoxTests.class);

	class MyTask implements Runnable {

		private final Logger log = LoggerFactory.getLogger(MyTask.class);

		private final String name;

		private boolean run = false;

		public MyTask(String name) {
			this.name = name;
		}

		public boolean isRun() {
			return run;
		}

		@Override
		public void run() {
			log.info("Task is run: {}", name);
			run = true;
		}
	}


	@Test
	void testIfScheduledTaskIsCancelled() {

		EventExecutorGroup execGroup = new DefaultEventExecutorGroup(2);

		MyTask myTask = new MyTask("Dummy Task");
		Duration delay = Duration.ofSeconds(5);

		ScheduledFuture<?> future = execGroup.schedule(myTask, delay.getSeconds(), TimeUnit.SECONDS);

		execGroup.shutdownGracefully().syncUninterruptibly();
		log.info("Scheduler isShuttingDown: {}", execGroup.isShuttingDown());

		await().until(execGroup::isShutdown);

		log.info("Scheduler isShuttingDown: {}", execGroup.isShuttingDown());
		log.info("Task isCancelled: {}", future.isCancelled());

		assertEquals(false, myTask.isRun());

	}

	@Test
	void test() {

		EventExecutorGroup execGroup = new DefaultEventExecutorGroup(4);

		MyTask task1 = new MyTask("Task 1");
		MyTask task2 = new MyTask("Task 2");
		MyTask task3 = new MyTask("Task 3");
		MyTask task4 = new MyTask("Task 4");
		Duration delay = Duration.ofSeconds(5);

		execGroup.schedule(task1, delay.getSeconds(), TimeUnit.SECONDS);
		execGroup.schedule(task2, delay.getSeconds(), TimeUnit.SECONDS);
		execGroup.schedule(task3, delay.getSeconds(), TimeUnit.SECONDS);
		execGroup.schedule(task4, delay.getSeconds(), TimeUnit.SECONDS);

		await().pollDelay(delay).until(task1::isRun);
		await().until(task2::isRun);
		await().until(task3::isRun);
		await().until(task4::isRun);

		execGroup.shutdownGracefully().syncUninterruptibly();
		await().until(execGroup::isShutdown);
	}

}
