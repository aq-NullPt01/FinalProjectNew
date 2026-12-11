
package project.server;

import java.net.InetSocketAddress;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

import project.process.DataStorageAPI;
import project.process.DataStorageAPIImpl;

/**
 * Starts the independent gRPC data storage server.
 */
public class DataStorageServer {

    private static final String HOST = "127.0.0.1";
    private static final int PORT = 50052;

    /**
     * Starts the storage server.
     *
     * @param args command-line arguments
     * @throws Exception if the server cannot start
     */
    public static void main(String[] args) throws Exception {

        DataStorageAPI storage = new DataStorageAPIImpl();

        Server server = NettyServerBuilder
                .forAddress(new InetSocketAddress(HOST, PORT))
                .addService(new DataStorageGrpcService(storage))
                .build()
                .start();

        Runtime.getRuntime().addShutdownHook(
                new Thread(server::shutdown));

        System.out.println(
                "Data storage server started on port " + PORT);

        System.out.println(
                "Waiting for storage requests...");

        server.awaitTermination();
    }
}

