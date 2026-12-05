package project.server;

import java.net.InetSocketAddress;

import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

import project.conceptual.ComputationAPI;
import project.conceptual.ComputationAPIImpl;
import project.network.ComputeEngineAPI;
import project.network.MultiThreadedComputeEngineAPIImpl;
import project.process.DataStorageAPI;
import project.process.DataStorageAPIImpl;

/**
 * Starts the gRPC compute engine server.
 */
public class ComputeServer {

    private static final int PORT = 50051;

    /**
     * Starts the server and waits for computation requests.
     *
     * @param args command-line arguments
     * @throws Exception if the server cannot start
     */
    public static void main(String[] args)
            throws Exception {

        DataStorageAPI storage =
                new DataStorageAPIImpl();

        ComputationAPI computation =
                new ComputationAPIImpl();

        ComputeEngineAPI engine =
                new MultiThreadedComputeEngineAPIImpl(
                        storage, computation);

        Server server = NettyServerBuilder
                .forAddress(new InetSocketAddress(
                        "127.0.0.1", PORT))
                .addService(new ComputeGrpcService(engine))
                .build()
                .start();

        Runtime.getRuntime().addShutdownHook(
                new Thread(server::shutdown));

        System.out.println(
                "Compute server started on port " + PORT);

        System.out.println(
                "Waiting for computation requests...");

        server.awaitTermination();
    }
}
