package ies.tema3.ejer4;

import java.io.*;
import java.net.Socket;

public class ClientHandler implements Runnable {
    private Socket socketCliente;
    private PrintWriter salida;
    private Data data;

    public ClientHandler(Socket socketCliente, Data data) {
        this.socketCliente = socketCliente;
        this.data = data;
    }

    @Override
    public void run() {
        try (
                BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream()))
        ) {
            salida = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socketCliente.getOutputStream())), true);

            // Registramos al cliente en la lista global al conectarse
            BasicServer.clientesConectados.add(salida);

            int cont = 0;
            while (true) {
                String str = entrada.readLine();

                if (str == null) {
                    System.out.println("Cliente desconectado: " + socketCliente);
                    break;
                }

                if (str.equalsIgnoreCase("consumir")) {
                    String msg = data.consumir();
                    salida.println("Consumio: " + msg);
                } else if (str.equalsIgnoreCase("producir")) {
                    cont++;
                    String msg = data.producir("Manzana " + cont);
                    salida.println(msg);
                }

                // Mostramos en la consola del servidor lo que dice el cliente
                System.out.println("Cliente [" + socketCliente.getPort() + "]: " + str);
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