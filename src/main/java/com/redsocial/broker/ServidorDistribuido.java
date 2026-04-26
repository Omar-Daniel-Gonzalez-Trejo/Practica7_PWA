package com.redsocial.broker;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicLong;

public class ServidorDistribuido {

    private String nombre;
    private int puertoClientes;
    private int puertoServidores;

    private ExecutorService poolClientes = Executors.newFixedThreadPool(20);
    private ExecutorService poolReplica = Executors.newFixedThreadPool(10);
    private ExecutorService poolNotificaciones = Executors.newFixedThreadPool(10);

    private BlockingQueue<String> cola = new LinkedBlockingQueue<>();
    private List<InetSocketAddress> otrosServidores = new CopyOnWriteArrayList<>();

    private ConcurrentHashMap<String, PrintWriter> clientes = new ConcurrentHashMap<>();
    private Set<String> mensajesProcesados = ConcurrentHashMap.newKeySet();

    private AtomicLong idGenerator = new AtomicLong(0);

    public ServidorDistribuido(String nombre, int pc, int ps) {
        this.nombre = nombre;
        this.puertoClientes = pc;
        this.puertoServidores = ps;
    }

    public void agregarServidor(String host, int puerto) {
        otrosServidores.add(new InetSocketAddress(host, puerto));
    }

    public void iniciar() {
        new Thread(this::escucharClientes).start();
        new Thread(this::escucharServidores).start();

        new Thread(() -> {
            while (true) {
                try {
                    String msg = cola.take();
                    procesar(msg);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }).start();
    }

    private void escucharClientes() {
        try (ServerSocket ss = new ServerSocket(puertoClientes)) {
            while (true) {
                Socket s = ss.accept();
                poolClientes.execute(() -> manejarCliente(s));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void escucharServidores() {
        try (ServerSocket ss = new ServerSocket(puertoServidores)) {
            while (true) {
                Socket s = ss.accept();
                poolReplica.execute(() -> manejarReplica(s));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void manejarCliente(Socket s) {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
            PrintWriter out = new PrintWriter(s.getOutputStream(), true)
        ) {
            String usuario = "User-" + s.getPort();
            clientes.put(usuario, out);

            String linea;
            while ((linea = in.readLine()) != null) {
                cola.put("LOCAL|" + linea);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void manejarReplica(Socket s) {
        try (
            BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()))
        ) {
            String linea;
            while ((linea = in.readLine()) != null) {
                cola.put("REPLICA|" + linea);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void procesar(String msg) {

        if (mensajesProcesados.contains(msg)) return;
        mensajesProcesados.add(msg);

        long id = idGenerator.incrementAndGet();

        String finalMsg = "[" + nombre + " ID " + id + "] " + msg;
        System.out.println(finalMsg);

        poolNotificaciones.execute(() -> notificar(finalMsg));

        if (msg.startsWith("LOCAL")) {
            replicar(msg);
        }
    }

    private void notificar(String msg) {
        for (Iterator<Map.Entry<String, PrintWriter>> it = clientes.entrySet().iterator(); it.hasNext();) {
            Map.Entry<String, PrintWriter> entry = it.next();
            try {
                entry.getValue().println("Nueva publicación: " + msg);
            } catch (Exception e) {
                it.remove();
            }
        }
    }

    private void replicar(String msg) {
        for (InetSocketAddress servidor : otrosServidores) {
            poolReplica.execute(() -> {
                try (
                    Socket s = new Socket()
                ) {
                    s.connect(servidor, 2000);
                    PrintWriter out = new PrintWriter(s.getOutputStream(), true);
                    out.println(msg);
                } catch (Exception e) {
                    System.out.println("Error replicando a " + servidor);
                }
            });
        }
    }

    public static void main(String[] args) {

        ServidorDistribuido n1 = new ServidorDistribuido("Nodo1", 5000, 6000);
        ServidorDistribuido n2 = new ServidorDistribuido("Nodo2", 5001, 6001);
        ServidorDistribuido n3 = new ServidorDistribuido("Nodo3", 5002, 6002);

        n1.agregarServidor("localhost", 6001);
        n1.agregarServidor("localhost", 6002);

        n2.agregarServidor("localhost", 6000);
        n2.agregarServidor("localhost", 6002);

        n3.agregarServidor("localhost", 6000);
        n3.agregarServidor("localhost", 6001);

        n1.iniciar();
        n2.iniciar();
        n3.iniciar();

        System.out.println("=== SERVIDORES LISTOS ===");
    }
}