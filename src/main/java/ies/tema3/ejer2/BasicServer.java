package ies.tema3.ejer2;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.CopyOnWriteArrayList;

public class BasicServer {

    public static final int PORT = 4444;
    // Lista segura para hilos que guarda el canal de salida de cada cliente conectado
    public static List<PrintWriter> clientesConectados = new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        ServerSocket socketServidor = null;

        try {
            socketServidor = new ServerSocket(PORT);
            System.out.println("Servidor escuchando en el puerto " + PORT);
        } catch (IOException e) {
            System.out.println("No puede escuchar en el puerto: " + PORT);
            System.exit(-1);
        }

        // HILO 1: Escucha el teclado del servidor y envía el mensaje a TODOS los clientes
        new Thread(() -> {
            Scanner stdIn = new Scanner(System.in);
            while (true) {
                String mensajeServidor = stdIn.nextLine();
                for (PrintWriter salidaCliente : clientesConectados) {
                    salidaCliente.println("[SERVIDOR]: " + mensajeServidor);
                }
            }
        }).start();

        // HILO PRINCIPAL: Acepta nuevos clientes sin bloquearse nunca por el teclado
        while (true) {
            try {
                Socket socketCliente = socketServidor.accept();
                System.out.println("Nueva conexión aceptada: " + socketCliente);

                ClientHandler clienteHilo = new ClientHandler(socketCliente);
                new Thread(clienteHilo).start();
            } catch (IOException e) {
                System.out.println("Error al aceptar una conexión: " + e.getMessage());
            }
        }
    }
}

class ClientHandler implements Runnable {
    private Socket socketCliente;
    private PrintWriter salida;

    public ClientHandler(Socket socket) {
        this.socketCliente = socket;
    }

    @Override
    public void run() {
        try (
                BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream()))
        ) {
            salida = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socketCliente.getOutputStream())), true);

            // Registramos al cliente en la lista global al conectarse
            BasicServer.clientesConectados.add(salida);

            while (true) {
                String str = entrada.readLine();

                if (str == null || str.equalsIgnoreCase("Adios")) {
                    System.out.println("Cliente desconectado: " + socketCliente);
                    break;
                }

                // Mostramos en la consola del servidor lo que dice el cliente
                System.out.println("Cliente [" + socketCliente.getPort() + "]: " + str);

                // Opcional: confirmar recepción al propio cliente (o puedes quitar esta línea si no quieres eco)
                salida.println("Eco: " + str);
            }
        } catch (IOException e) {
            System.out.println("Conexión perdida con el cliente: " + e.getMessage());
        } finally {
            // MUY IMPORTANTE: Si el cliente se va, lo sacamos de la lista y cerramos su canal
            if (salida != null) {
                BasicServer.clientesConectados.remove(salida);
                salida.close();
            }
            try {
                socketCliente.close();
            } catch (IOException e) {
                System.out.println("Error al cerrar socket: " + e.getMessage());
            }
        }
    }
}