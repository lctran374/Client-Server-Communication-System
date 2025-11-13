/**
 * EchoServer2.java — FINAL VERSION with Private Messaging and User List Broadcast
 *
 * This is a multi-client chat server implementation using threads and sockets.
 * Features:
 * - Public and private messaging
 * - Unique username validation
 * - User list broadcast to clients
 * 
 * 
 * GROUP: MYRIAM BOUAYAD, LINH TRAN, YASHASWI SHRESTHA
 * @author Myriam Bouayad, Linh Tran, Yashaswi Shrestha
 * 
 */
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.*;

public class EchoServer2 {
    /** Port number the server listens on */
    final static int PORT = 2222;
    /** Concurrent map of usernames to their corresponding output streams */
    private static ConcurrentHashMap<String, PrintWriter> userMap = new ConcurrentHashMap<>();

    /**
     * Main method to start the server socket and listen for incoming client connections.
     *
     * @param args Command-line arguments (unused)
     */
    public static void main(String[] args) {
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("✅ Server started on port " + PORT);
            while (true) {
                Socket clientSocket = serverSocket.accept();
                new EchoServerThread(clientSocket).start();
            }
        } catch (IOException e) {
            System.out.println("❌ Could not listen on port " + PORT + ": " + e);
        }
    }

    /**
     * Thread to handle each connected client.
     * Responsible for managing user input, broadcasting messages,
     * handling private messages, and updating the user list.
     */
    static class EchoServerThread extends Thread {
        /** Client socket */
        private Socket socket;
        /** Reader for client input */
        private BufferedReader in;
        /** Writer for sending messages to the client */
        private PrintWriter out;
        /** Username associated with this thread */
        private String userName = "";

        /**
         * Constructor that stores the client's socket.
         *
         * @param socket The client socket
         */
        EchoServerThread(Socket socket) {
            this.socket = socket;
        }
        /**
         * The main execution logic for this client thread.
         * Handles name registration, message handling, and cleanup on disconnect.
         */
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // Expect first message to be @name <username>
                String nameLine = in.readLine();
                if (nameLine != null && nameLine.startsWith("@name ")) {
                    userName = nameLine.substring(6).trim();
                    if (userMap.containsKey(userName)) {
                        out.println("⚠️ Username already taken. Try another.");
                        socket.close();
                        return;
                    }
                    userMap.put(userName, out);
                    broadcastUserList();
                    broadcast("🔔 " + userName + " joined the chat.");
                } else {
                    out.println("⚠️ Invalid connection format.");
                    socket.close();
                    return;
                }

                String inputLine;
                while ((inputLine = in.readLine()) != null) {
                    if (inputLine.startsWith("@private ")) {
                        String[] parts = inputLine.split(" ", 3);
                        if (parts.length == 3) {
                            String recipient = parts[1];
                            String message = parts[2];
                            sendPrivateMessage(recipient, "(private) " + userName + ": " + message);
                        }
                    } else {
                        broadcast(userName + ": " + inputLine);
                    }
                }
            } catch (IOException e) {
                System.out.println("⚠️ Connection error: " + e.getMessage());
            } finally {
                if (!userName.isEmpty()) {
                    userMap.remove(userName);
                    broadcastUserList();
                    broadcast("❌ " + userName + " left the chat.");
                }
                try {
                    socket.close();
                } catch (IOException ignored) {}
            }
        }
        /**
         * Broadcasts a message to all connected clients.
         *
         * @param message The message to broadcast
         */
        private void broadcast(String message) {
            for (PrintWriter writer : userMap.values()) {
                writer.println(message);
                writer.flush();
            }
        }
        /**
         * Sends a private message to a specific recipient.
         * Also echoes the message back to the sender for confirmation.
         *
         * @param recipient Username of the recipient
         * @param message The message to send
         */
        private void sendPrivateMessage(String recipient, String message) {
            PrintWriter pw = userMap.get(recipient);
            if (pw != null) {
                pw.println(message);
                PrintWriter senderOut = userMap.get(userName);
                if (senderOut != null && !recipient.equals(userName)) {
                    senderOut.println(message);
                }
            } else {
                PrintWriter senderOut = userMap.get(userName);
                if (senderOut != null) {
                    senderOut.println("⚠️ User '" + recipient + "' not found.");
                }
            }
        }
        /**
         * Sends the updated list of connected users to all clients.
         * Format: @users user1,user2,...
         */
        private void broadcastUserList() {
            String userList = String.join(",", userMap.keySet());
            for (PrintWriter writer : userMap.values()) {
                writer.println("@users " + userList);
            }
        }
    }
}


