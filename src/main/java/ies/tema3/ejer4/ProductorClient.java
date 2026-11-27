package ies.tema3.ejer4;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class ProductorClient {

    public static void main(String[] args) {
        try {
            Socket socketCliente = new Socket("localhost", 4444);
            System.out.println("Conectado al servidor.");

            PrintWriter salida = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socketCliente.getOutputStream())), true);
            BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream()));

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

            while (true) {
                salida.println("producir");
                Thread.sleep(2500);
            }

        } catch (IOException e) {
            System.err.println("Error de conexión con el servidor: " + e.getMessage());
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }
}