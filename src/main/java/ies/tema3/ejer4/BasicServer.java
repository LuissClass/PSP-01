package ies.tema3.ejer4;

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
        Data data = new Data();

        try {
            socketServidor = new ServerSocket(PORT);
            System.out.println("Servidor escuchando en el puerto " + PORT);
        } catch (IOException e) {
            System.out.println("No puede escuchar en el puerto: " + PORT);
            System.exit(-1);
        }

        // HILO PRINCIPAL: Acepta nuevos clientes sin bloquearse nunca por el teclado
        while (true) {
            try {
                Socket socketCliente = socketServidor.accept();
                System.out.println("Nueva conexión aceptada: " + socketCliente);

                ClientHandler clienteHilo = new ClientHandler(socketCliente, data);
                new Thread(clienteHilo).start();
            } catch (IOException e) {
                System.out.println("Error al aceptar una conexión: " + e.getMessage());
            }
        }
    }
}

