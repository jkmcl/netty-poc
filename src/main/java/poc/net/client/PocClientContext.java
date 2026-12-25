package poc.net.client;

import java.util.Optional;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.SynchronousQueue;

import io.netty.channel.EventLoopGroup;
import io.netty.util.concurrent.EventExecutorGroup;
import poc.net.Message;

class PocClientContext {

	final BlockingQueue<Optional<Message>> sysMsgQueue = new SynchronousQueue<>();

	final BlockingQueue<Optional<Message>> bizMsgQueue = new SynchronousQueue<>();

	boolean healthCheckEnabled = true;

	EventLoopGroup loopGroup = null;

	EventExecutorGroup execGroup = null;

}
