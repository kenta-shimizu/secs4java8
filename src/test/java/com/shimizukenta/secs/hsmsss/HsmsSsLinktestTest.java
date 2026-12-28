package com.shimizukenta.secs.hsmsss;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.shimizukenta.secs.hsms.HsmsConnectionMode;

class HsmsSsLinktestTest {
	
	private static final byte SELECT_REQ = (byte)1;
	private static final byte LINKTEST_REQ = (byte)5;
	
	private static HsmsSsCommunicatorConfig config(ServerSocket server) {
		HsmsSsCommunicatorConfig config = new HsmsSsCommunicatorConfig();
		config.connectionMode(HsmsConnectionMode.ACTIVE);
		config.socketAddress(server.getLocalSocketAddress());
		config.isEquip(false);
		config.sessionId(10);
		config.timeout().t6(0.5F);
		config.linktest(0.3F);
		return config;
	}
	
	/* Raw passive peer, always replies Select.rsp, replies Linktest.rsp only if doReplyLinktest. */
	private static void runPeer(ServerSocket server, boolean doReplyLinktest, CountDownLatch linktestReceived) {
		
		Thread th = new Thread(() -> {
			
			try (
					Socket socket = server.accept();
					DataInputStream in = new DataInputStream(socket.getInputStream());
					) {
				
				for ( ;; ) {
					
					/* Control messages only, length-4-bytes and header-10-bytes. */
					byte[] bs = new byte[14];
					in.readFully(bs);
					
					byte sType = bs[9];
					
					if ( sType == LINKTEST_REQ ) {
						linktestReceived.countDown();
					}
					
					if ( sType == SELECT_REQ || (sType == LINKTEST_REQ && doReplyLinktest) ) {
						bs[9] = (byte)(sType + 1);
						socket.getOutputStream().write(bs);
						socket.getOutputStream().flush();
					}
				}
			}
			catch ( IOException ignore ) {
				/* Closed */
			}
		});
		
		th.setDaemon(true);
		th.start();
	}
	
	@Test
	@DisplayName("Linktest.req is sent repeatedly while linktest is enabled")
	void testLinktestRepeated() throws Exception {
		
		try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			
			CountDownLatch linktestReceived = new CountDownLatch(3);
			runPeer(server, true, linktestReceived);
			
			try (HsmsSsCommunicator comm = HsmsSsCommunicator.newInstance(config(server))) {
				comm.openAndWaitUntilCommunicatable(5L, TimeUnit.SECONDS);
				
				assertTrue(linktestReceived.await(5L, TimeUnit.SECONDS));
				assertTrue(comm.isCommunicatable());
			}
		}
	}
	
	@Test
	@DisplayName("Not communicatable if the peer does not reply Linktest.rsp")
	void testLinktestNoReply() throws Exception {
		
		try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			
			CountDownLatch linktestReceived = new CountDownLatch(1);
			runPeer(server, false, linktestReceived);
			
			try (HsmsSsCommunicator comm = HsmsSsCommunicator.newInstance(config(server))) {
				comm.openAndWaitUntilCommunicatable(5L, TimeUnit.SECONDS);
				comm.waitUntilNotCommunicatable(5L, TimeUnit.SECONDS);
				
				assertTrue(linktestReceived.await(0L, TimeUnit.SECONDS));
			}
		}
	}
	
}
