package com.redsocial.broker;

import static spark.Spark.*;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class BrokerREST {

    private static List<Integer> servidores =
            Arrays.asList(5000, 5001, 5002);

    private static AtomicInteger index = new AtomicInteger(0);

    public static void main(String[] args) {

        port(8080);

        staticFiles.externalLocation("pwa");

        //get("/", (req, res) -> "API REST activa");

        post("/publicar", (req, res) -> {

            String usuario = req.queryParams("usuario");
            String mensaje = req.queryParams("mensaje");

            if (usuario == null || mensaje == null ||
                usuario.isEmpty() || mensaje.isEmpty()) {
                res.status(400);
                return "Faltan datos";
            }

            for (int i = 0; i < servidores.size(); i++) {

                int puerto = servidores.get(
                        Math.floorMod(index.getAndIncrement(), servidores.size())
                );

                try (
                    Socket socket = new Socket()
                ) {
                    socket.connect(new InetSocketAddress("localhost", puerto), 2000);

                    PrintWriter out = new PrintWriter(socket.getOutputStream(), true);

                    out.println("POST|" + usuario + "|" + mensaje);

                    return "OK → servidor " + puerto;

                } catch (Exception e) {
                    // intenta siguiente
                }
            }

            return "Error: ningún servidor disponible";
        });

        System.out.println("Broker REST en http://localhost:8080");
    }
}