package poc.net.client;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import poc.net.Message;
import poc.net.Message.Type;
import poc.net.MessageMapper;
import poc.net.PocResponseTimeoutHandler;

public class PocClient {

	public static final int HEALTH_CHECK_INTERVAL_SEC = 4;

	public static final int REQUEST_TIMEOUT_SEC = 3;

	public static final int RECONNECT_INTERVAL_SEC = 10;

	private final Logger log = LoggerFactory.getLogger(PocClient.class);

	private Channel channel = null;

	private final PocClientContext clientContext = new PocClientContext();

	private final MessageMapper mapper = new MessageMapper();

	public void setHealthCheckEnabled(boolean healthCheckEnabled) {
		clientContext.healthCheckEnabled = healthCheckEnabled;
	}

	public void connect(String host, int port) throws InterruptedException {
		clientContext.loopGroup = new MultiThreadIoEventLoopGroup(NioIoHandler.newFactory());
		clientContext.execGroup = new DefaultEventExecutorGroup(2); // for the timeout tasks
		Bootstrap b = new Bootstrap();
		b.group(clientContext.loopGroup);
		b.channel(NioSocketChannel.class);
		b.handler(new PocClientInitializer(clientContext));

		channel = b.connect(host, port).sync().channel();
		log.info("Connected. Netty Channel ID: {}", channel.id());
	}

	public Message send(Message message) throws InterruptedException {
		Type msgType = message.getType();
		String msgTypeStr = msgType.name();

		log.debug("Sending {} request to server", msgTypeStr);
		channel.writeAndFlush(mapper.toString(message)).sync();

		log.debug("Adding read timeout handler");
		channel.pipeline().addBefore(PocClientInboundHandler.NAME, msgTypeStr, new PocResponseTimeoutHandler(msgType, REQUEST_TIMEOUT_SEC));

		log.debug("Waiting for response from server");
		Optional<Message> optionalRes = msgType.equals(Type.SYSTEM) ? clientContext.sysMsgQueue.take() : clientContext.bizMsgQueue.take();

		log.debug("Removing read timeout handler");
		channel.pipeline().remove(msgTypeStr);

		log.debug("Returning response to caller");
		return optionalRes.get();
	}

	public void stop() throws InterruptedException {
		if (clientContext.loopGroup != null) {
			log.info("Shutting down event loop group");
			clientContext.loopGroup.shutdownGracefully().sync();
			log.info("Event loop group shut down");
			clientContext.loopGroup = null;
		}
		if (clientContext.execGroup != null) {
			log.info("Shutting down event execution group");
			clientContext.execGroup.shutdownGracefully().sync();
			log.info("event execution group shut down");
			clientContext.execGroup = null;
		}
	}

}
