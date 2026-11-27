package ies.tema3.ejer3;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatServer {

    public static final int PORT = 4444;

    // Todos los usuarios que se han registrado alguna vez (son los "contactos" de todos)
    public static final Set<String> registrados = ConcurrentHashMap.newKeySet();
    // Usuarios conectados ahora mismo -> su manejador
    public static final Map<String, ClientHandler> conectados = new ConcurrentHashMap<>();
    // Mensajes para usuarios desconectados, se entregan cuando vuelven
    public static final Map<String, List<String>> pendientes = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        ServerSocket socketServidor = null;

        try {
            socketServidor = new ServerSocket(PORT);
            System.out.println("Servidor escuchando en el puerto " + PORT);
        } catch (IOException e) {
            System.out.println("No puede escuchar en el puerto: " + PORT);
            System.exit(-1);
        }

        // Hilo del teclado del servidor: difunde un aviso a todos los conectados
        new Thread(() -> {
            Scanner stdIn = new Scanner(System.in);
            while (stdIn.hasNextLine()) {
                String msg = stdIn.nextLine();
                for (ClientHandler h : conectados.values()) {
                    h.enviar("[SERVIDOR]: " + msg);
                }
            }
        }).start();

        // Hilo principal: acepta clientes
        while (true) {
            try {
                Socket socketCliente = socketServidor.accept();
                System.out.println("Nueva conexión aceptada: " + socketCliente);
                new Thread(new ClientHandler(socketCliente)).start();
            } catch (IOException e) {
                System.out.println("Error al aceptar una conexión: " + e.getMessage());
            }
        }
    }

    // Registro atómico: evita que dos clientes entren con el mismo nombre a la vez
    public static synchronized String registrar(String nombre, ClientHandler handler) {
        if (conectados.containsKey(nombre)) {
            return "ocupado";
        }
        boolean nuevo = registrados.add(nombre);
        conectados.put(nombre, handler);
        return nuevo ? "nuevo" : "existente";
    }
}

class ClientHandler implements Runnable {
    private final Socket socketCliente;
    private PrintWriter salida;
    private String nombre;
    private volatile String chatActual = null;

    public ClientHandler(Socket socket) {
        this.socketCliente = socket;
    }

    public void enviar(String texto) {
        if (salida != null) {
            salida.println(texto);
        }
    }

    public String getChatActual() {
        return chatActual;
    }

    @Override
    public void run() {
        try (BufferedReader entrada = new BufferedReader(new InputStreamReader(socketCliente.getInputStream()))) {
            salida = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socketCliente.getOutputStream())), true);

            if (!login(entrada)) {
                return;
            }

            enviar("Escribe /ayuda para ver los comandos.");

            String linea;
            while ((linea = entrada.readLine()) != null) {
                linea = linea.trim();
                if (linea.isEmpty()) continue;

                if (linea.equalsIgnoreCase("/adios") || linea.equalsIgnoreCase("Adios")) {
                    enviar("Hasta luego, " + nombre + "!");
                    break;
                }

                if (linea.startsWith("/")) {
                    procesarComando(linea);
                } else {
                    enviarMensaje(linea);
                }
            }
        } catch (IOException e) {
            System.out.println("Conexión perdida con " + (nombre != null ? nombre : "cliente") + ": " + e.getMessage());
        } finally {
            if (nombre != null) {
                ChatServer.conectados.remove(nombre);
                System.out.println("Cliente desconectado: " + nombre);
                avisarATodos("[SISTEMA] " + nombre + " se ha desconectado.");
            }
            if (salida != null) salida.close();
            try {
                socketCliente.close();
            } catch (IOException e) {
                System.out.println("Error al cerrar socket: " + e.getMessage());
            }
        }
    }

    // Pide el nombre. Si es nuevo, pasa a ser contacto de todos los demás automáticamente.
    private boolean login(BufferedReader entrada) throws IOException {
        while (true) {
            enviar("Bienvenido al chat. Introduce tu nombre:");
            String intento = entrada.readLine();
            if (intento == null) return false;
            intento = intento.trim();

            if (intento.isEmpty() || intento.contains(" ") || intento.startsWith("/")) {
                enviar("Nombre no válido (sin espacios y sin empezar por '/').");
                continue;
            }

            String resultado = ChatServer.registrar(intento, this);
            if (resultado.equals("ocupado")) {
                enviar("Ese usuario ya está conectado. Prueba con otro nombre.");
                continue;
            }

            nombre = intento;
            if (resultado.equals("nuevo")) {
                enviar("Cuenta creada. Ya eres contacto de todos.");
                avisarATodos("[SISTEMA] " + nombre + " se ha unido y ahora es tu contacto.");
            } else {
                enviar("Has vuelto a entrar como " + nombre + ".");
                avisarATodos("[SISTEMA] " + nombre + " se ha conectado.");
            }
            System.out.println("Usuario conectado: " + nombre);

            entregarPendientes();
            return true;
        }
    }

    private void entregarPendientes() {
        List<String> msgs = ChatServer.pendientes.remove(nombre);
        if (msgs != null && !msgs.isEmpty()) {
            enviar("--- Mensajes recibidos mientras no estabas ---");
            for (String m : msgs) enviar(m);
            enviar("----------------------------------------------");
        }
    }

    private void avisarATodos(String texto) {
        for (Map.Entry<String, ClientHandler> e : ChatServer.conectados.entrySet()) {
            if (!e.getKey().equals(nombre)) {
                e.getValue().enviar(texto);
            }
        }
    }

    private void procesarComando(String linea) {
        String[] partes = linea.split("\\s+", 2);
        String cmd = partes[0].toLowerCase();

        switch (cmd) {
            case "/ayuda":
                enviar("Comandos:");
                enviar("  /contactos        Lista de contactos y su estado");
                enviar("  /chat <nombre>    Elegir con quién hablar");
                enviar("  /cerrar           Cerrar el chat actual");
                enviar("  /adios            Salir");
                enviar("Cualquier otro texto se envía al contacto del chat actual.");
                break;

            case "/contactos":
                listarContactos();
                break;

            case "/chat":
                if (partes.length < 2) {
                    enviar("Uso: /chat <nombre>");
                } else {
                    abrirChat(partes[1].trim());
                }
                break;

            case "/cerrar":
                chatActual = null;
                enviar("Chat cerrado. Elige otro con /chat <nombre>.");
                break;

            default:
                enviar("Comando desconocido. Escribe /ayuda.");
        }
    }

    private void listarContactos() {
        List<String> otros = new ArrayList<>(ChatServer.registrados);
        otros.remove(nombre);
        Collections.sort(otros);

        if (otros.isEmpty()) {
            enviar("Aún no tienes contactos. Espera a que se una alguien.");
            return;
        }
        enviar("--- Contactos ---");
        for (String c : otros) {
            boolean online = ChatServer.conectados.containsKey(c);
            enviar("  " + c + (online ? "  (en línea)" : "  (desconectado)"));
        }
    }

    private void abrirChat(String contacto) {
        if (contacto.equals(nombre)) {
            enviar("No puedes chatear contigo mismo.");
        } else if (!ChatServer.registrados.contains(contacto)) {
            enviar("'" + contacto + "' no es uno de tus contactos. Mira /contactos.");
        } else {
            chatActual = contacto;
            boolean online = ChatServer.conectados.containsKey(contacto);
            enviar("Chateando con " + contacto + (online ? " (en línea)" : " (desconectado, recibirá tus mensajes al volver)") + ".");
        }
    }

    private void enviarMensaje(String texto) {
        if (chatActual == null) {
            enviar("No has elegido contacto. Usa /chat <nombre>.");
            return;
        }

        String destino = chatActual;
        ClientHandler receptor = ChatServer.conectados.get(destino);

        if (receptor != null) {
            if (nombre.equals(receptor.getChatActual())) {
                receptor.enviar("[" + nombre + "]: " + texto);
            } else {
                receptor.enviar("[Nuevo mensaje de " + nombre + "]: " + texto + "   (/chat " + nombre + " para responder)");
            }
            enviar("[Tú -> " + destino + "]: " + texto);
        } else {
            ChatServer.pendientes
                    .computeIfAbsent(destino, k -> new CopyOnWriteArrayList<>())
                    .add("[" + nombre + " (offline)]: " + texto);
            enviar("[Tú -> " + destino + "]: " + texto + "   (desconectado, se entregará más tarde)");
        }
        System.out.println(nombre + " -> " + destino + ": " + texto);
    }
}