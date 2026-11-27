package ies.tema3.ejer3;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class ChatClient {

    public static void main(String[] args) {
        try {
            Socket socketCliente = new Socket("localhost", ChatServer.PORT);

            BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream()));
            PrintWriter salida = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socketCliente.getOutputStream())), true);

            // Hilo secundario: muestra todo lo que llega del servidor
            Thread hiloEscucha = new Thread(() -> {
                try {
                    String mensajeRecibido;
                    while ((mensajeRecibido = entrada.readLine()) != null) {
                        System.out.println(mensajeRecibido);
                    }
                } catch (IOException e) {
                    // socket cerrado
                }
                System.out.println("Desconectado del servidor.");
                System.exit(0);
            });
            hiloEscucha.start();

            // Hilo principal: lee el teclado y lo envía al servidor
            Scanner stdIn = new Scanner(System.in);
            while (stdIn.hasNextLine()) {
                String linea = stdIn.nextLine();
                salida.println(linea);

                if (linea.equalsIgnoreCase("/adios") || linea.equalsIgnoreCase("Adios")) {
                    break;
                }
            }

            stdIn.close();
            salida.close();
            entrada.close();
            socketCliente.close();

        } catch (IOException e) {
            System.err.println("Error de conexión con el servidor: " + e.getMessage());
        }
    }
}