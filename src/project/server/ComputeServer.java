
package project.server;

import java.net.InetSocketAddress;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

import project.conceptual.ComputationAPI;
import project.conceptual.ComputationAPIImpl;

import project.network.ComputeEngineAPI;
import project.network.MultiThreadedComputeEngineAPIImpl;

import project.process.DataStorageAPI;
import project.process.GrpcDataStorageClient;

/**
 * Starts the gRPC compute engine server.
 */
public class ComputeServer {

    private static final String HOST = "127.0.0.1";

    private static final int COMPUTE_PORT = 50051;

    private static final int STORAGE_PORT = 50052;

    /**
     * Starts the compute server using remote data storage.
     *
     * @param args command-line arguments
     * @throws Exception if the server cannot start
     */
    public static void main(String[] args) throws Exception {

        ManagedChannel storageChannel =
                ManagedChannelBuilder
                        .forAddress(HOST, STORAGE_PORT)
                        .usePlaintext()
                        .build();

        try {

            DataStorageAPI storage =
                    new GrpcDataStorageClient(storageChannel);

            ComputationAPI computation =
                    new ComputationAPIImpl();

            ComputeEngineAPI engine =
                    new MultiThreadedComputeEngineAPIImpl(
                            storage, computation);

            Server server = NettyServerBuilder
                    .forAddress(new InetSocketAddress(
                            HOST, COMPUTE_PORT))
                    .addService(new ComputeGrpcService(engine))
                    .build()
                    .start();

            Runtime.getRuntime().addShutdownHook(
                    new Thread(() -> {

                        server.shutdown();
                        storageChannel.shutdownNow();
                    }));

            System.out.println(
                    "Compute server started on port "
                    + COMPUTE_PORT);

            System.out.println(
                    "Remote storage configured at "
                    + HOST + ":" + STORAGE_PORT);

            System.out.println(
                    "Waiting for computation requests...");

            server.awaitTermination();

        } finally {

            storageChannel.shutdownNow();
        }
    }
}
