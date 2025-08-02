package chatApp;
import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class ServerGUI extends JFrame {
    private JTextArea logArea;
    private JTextField inputField;
    private DefaultListModel<String> userModel;
    private static final Set<ClientHandler> clients = new HashSet<>();
    private static final Map<String, String> userDatabase = new HashMap<>();
    private static ServerSocket serverSocket;

    public ServerGUI() {
        super("Java Chat Server");
        setSize(600, 500);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        logArea = new JTextArea();
        logArea.setEditable(false);

        inputField = new JTextField();
        JButton sendButton = new JButton("Send");

        sendButton.addActionListener(e -> sendServerMessage());
        inputField.addActionListener(e -> sendServerMessage());

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        userModel = new DefaultListModel<>();
        JList<String> userList = new JList<>(userModel);
        JScrollPane userPane = new JScrollPane(userList);
        userPane.setPreferredSize(new Dimension(120, 0));

        add(new JScrollPane(logArea), BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);
        add(userPane, BorderLayout.EAST);

        setVisible(true);
        startServer();
    }

    private void sendServerMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            broadcast("Server: " + text, null);
            appendLog("You: " + text);
            inputField.setText("");
        }
    }

    private void startServer() {
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(1234);
                appendLog("✅ Server started on port 1234");

                userDatabase.put("alice", "123");
                userDatabase.put("bob", "abc");
                userDatabase.put("charlie", "pass");

                while (true) {
                    Socket socket = serverSocket.accept();
                    ClientHandler client = new ClientHandler(socket);
                    clients.add(client);
                    client.start();
                }
            } catch (IOException e) {
                appendLog("❌ Server error: " + e.getMessage());
            }
        }).start();
    }

    private void appendLog(String msg) {
        SwingUtilities.invokeLater(() -> logArea.append(msg + "\n"));
    }

    private void updateUserList() {
        SwingUtilities.invokeLater(() -> {
            userModel.clear();
            for (ClientHandler c : clients) {
                if (c.username != null) userModel.addElement(c.username);
            }
        });
    }

    public static void broadcast(String message, ClientHandler excludeClient) {
        for (ClientHandler client : clients) {
            if (client != excludeClient) {
                client.sendMessage(message);
            }
        }
    }

    public static void broadcastUserList() {
        StringBuilder userList = new StringBuilder("/users ");
        for (ClientHandler client : clients) {
            userList.append(client.username).append(",");
        }
        for (ClientHandler client : clients) {
            client.sendMessage(userList.toString());
        }
    }

    class ClientHandler extends Thread {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String username;

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        public void sendMessage(String message) {
            out.println(message);
        }

        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

                while (true) {
                    out.println("Username:");
                    String user = in.readLine();
                    out.println("Password:");
                    String pass = in.readLine();

                    if (userDatabase.containsKey(user) && userDatabase.get(user).equals(pass)) {
                        username = user;
                        out.println("Login successful.");
                        break;
                    } else {
                        out.println("Invalid credentials. Try again.");
                    }
                }

                appendLog("👤 " + username + " joined.");
                broadcast(username + " joined the chat.", this);
                broadcastUserList();
                updateUserList();

                String message;
                while ((message = in.readLine()) != null) {
                    if ("exit".equalsIgnoreCase(message)) break;

                    if (message.startsWith("/pm ")) {
                        String[] parts = message.split(" ", 3);
                        if (parts.length >= 3) {
                            String target = parts[1], pm = parts[2];
                            boolean found = false;
                            for (ClientHandler c : clients) {
                                if (c != this && c.username.equals(target)) {
                                    c.sendMessage("[PM from " + username + "]: " + pm);
                                    found = true;
                                    break;
                                }
                            }
                            if (!found) out.println("User not found: " + target);
                        } else {
                            out.println("Use: /pm username message");
                        }
                    } else {
                        appendLog(username + ": " + message);
                        broadcast(username + ": " + message, this);
                    }
                }
            } catch (IOException e) {
                appendLog("❌ Connection lost: " + username);
            } finally {
                try {
                    socket.close();
                    clients.remove(this);
                    appendLog("👤 " + username + " left.");
                    broadcast(username + " left the chat.", this);
                    broadcastUserList();
                    updateUserList();
                } catch (IOException e) {
                    appendLog("❌ Error closing socket.");
                }
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ServerGUI::new);
    }
}
