package hse.java.practice.echochat;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class EchoChatServer {
  private static final Map<String, PrintWriter> activeClients = new ConcurrentHashMap<>();
  private static final ExecutorService pool = Executors.newCachedThreadPool();

  public static void main(String[] args) {
    int port = Integer.parseInt(args[0]);

    try (ServerSocket server = new ServerSocket(port)) {
      while (true) {
        try {
          Socket clientSocket = server.accept();
          clientSocket.setSoTimeout(10000);
          pool.execute(() -> handleClient(clientSocket));
        } catch (IOException _) {
        }
      }
    } catch (IOException _) {
    } finally {
      pool.shutdown();
    }
  }

  private static void handleClient(Socket socket) {
    String name = null;
    try (
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
    ) {
      while (true) {
        out.println("Введите никнейм: ");
        out.flush();
        name = in.readLine();

        if (name == null) {
          return;
        }

        name = name.trim();
        if (!name.isEmpty() && !activeClients.containsKey(name)) {
          break;
        }
      }

      activeClients.put(name, out);
      int currentSize = activeClients.size();

      sendAll(String.format("[Сервер] %s вошёл в чат. Участников: %d", name, currentSize), null);

      String msg;
      while ((msg = in.readLine()) != null) {
        if (msg.trim().isEmpty()) {
          continue;
        }
        sendAll(String.format("[%s] %s", name, msg), name);
      }

    } catch (IOException _) {
    } finally {
      if (name != null && activeClients.containsKey(name)) {
        activeClients.remove(name);
        sendAll(String.format("[Сервер] %s покинул чат", name), null);
      }
      try {
        socket.close();
      } catch (IOException _) {
      }
    }
  }

  private static void sendAll(String message, String sender) {
    for (Map.Entry<String, PrintWriter> client : activeClients.entrySet()) {
      if (client.getKey().equals(sender)) {
        continue;
      }
      try {
        client.getValue().println(message);
      } catch (Exception _) {
      }
    }
  }
}
