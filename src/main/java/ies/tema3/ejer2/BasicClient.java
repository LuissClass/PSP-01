package ies.tema3.ejer2;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class BasicClient {

    public static void main(String[] args) {
        try {
            Socket socketCliente = new Socket("localhost", 4444);
            System.out.println("Conectado al servidor. Escribe mensajes (o 'Adios' para salir):");

            BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream()));
            PrintWriter salida = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socketCliente.getOutputStream())), true);

            // HILO SECUNDARIO: Escucha constantemente lo que llega del servidor
            Thread hiloEscucha = new Thread(() -> {
                try {
                    String mensajeRecibido;
                    while ((mensajeRecibido = entrada.readLine()) != null) {
                        System.out.println("\n" + mensajeRecibido);
                    }
                } catch (IOException e) {
                    System.out.println("Desconectado del servidor.");
                }
            });
            hiloEscucha.start();

            // HILO PRINCIPAL: Lee el teclado del cliente y lo envía al servidor
            Scanner stdIn = new Scanner(System.in);
            while (true) {
                String linea = stdIn.nextLine();
                salida.println(linea);

                if (linea.equalsIgnoreCase("Adios")) {
                    break;
                }
            }

            // Cerramos recursos al salir
            stdIn.close();
            salida.close();
            entrada.close();
            socketCliente.close();

        } catch (IOException e) {
            System.err.println("Error de conexión con el servidor: " + e.getMessage());
        }
    }
}