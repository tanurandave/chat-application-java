package chatApp;
import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.io.*;
import java.net.*;

public class ClientGUI extends JFrame {
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private JTextPane chatPane;
    private JTextField inputField;
    private JList<String> userList;
    private StyledDocument doc;

    public ClientGUI() {
        super("Java Chat Client");
        setSize(550, 550);
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        chatPane = new JTextPane();
        chatPane.setEditable(false);
        doc = chatPane.getStyledDocument();

        // Input Field + Send Button
        inputField = new JTextField();
        JButton sendButton = new JButton("Send");
        sendButton.addActionListener(e -> sendMessage());

        inputField.addActionListener(e -> sendMessage());

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);

        // Emoji Panel
        JPanel emojiPanel = new JPanel();
        String[] emojis = {"😀", "😂", "❤️", "🔥", "😢", "😎"};
        for (String emoji : emojis) {
            JButton emojiButton = new JButton(emoji);
            emojiButton.setFocusable(false);
            emojiButton.addActionListener(e -> inputField.setText(inputField.getText() + emoji));
            emojiPanel.add(emojiButton);
        }

        // User List
        userList = new JList<>(new DefaultListModel<>());
        JScrollPane userPane = new JScrollPane(userList);
        userPane.setPreferredSize(new Dimension(100, 0));

        // Center Panel (Chat + Users)
        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.add(new JScrollPane(chatPane), BorderLayout.CENTER);
        centerPanel.add(userPane, BorderLayout.EAST);

        // Layout
        add(emojiPanel, BorderLayout.NORTH);
        add(centerPanel, BorderLayout.CENTER);
        add(inputPanel, BorderLayout.SOUTH);

        setVisible(true);
        connect();
    }

    private void sendMessage() {
        String text = inputField.getText().trim();
        if (!text.isEmpty()) {
            out.println(text);
            appendChat("You: " + text, Color.GREEN, StyleConstants.ALIGN_RIGHT);
            inputField.setText("");
            if ("exit".equalsIgnoreCase(text)) System.exit(0);
        }
    }

    private void connect() {
        try {
            socket = new Socket("localhost", 1234);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
            out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);

            while (true) {
                String prompt = in.readLine();
                if ("Username:".equals(prompt)) {
                    String user = JOptionPane.showInputDialog(this, "Username:");
                    out.println(user);
                } else if ("Password:".equals(prompt)) {
                    String pass = JOptionPane.showInputDialog(this, "Password:");
                    out.println(pass);
                } else if ("Login successful.".equals(prompt)) {
                    appendChat("✔ " + prompt, Color.BLUE, StyleConstants.ALIGN_CENTER);
                    break;
                } else {
                    JOptionPane.showMessageDialog(this, prompt);
                    System.exit(0);
                }
            }

            new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.startsWith("/users ")) {
                            String[] users = line.substring(7).split(",");
                            SwingUtilities.invokeLater(() -> {
                                DefaultListModel<String> model = (DefaultListModel<String>) userList.getModel();
                                model.clear();
                                for (String user : users) {
                                    if (!user.isEmpty()) model.addElement(user);
                                }
                            });
                        } else {
                            appendChat(line, Color.DARK_GRAY, StyleConstants.ALIGN_LEFT);
                        }
                    }
                } catch (IOException ignored) {
                    appendChat("Disconnected.", Color.RED, StyleConstants.ALIGN_CENTER);
                }
            }).start();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Cannot connect to server.");
            System.exit(0);
        }
    }

    private void appendChat(String msg, Color color, int align) {
        try {
            Style style = chatPane.addStyle("Style", null);
            StyleConstants.setForeground(style, color);
            StyleConstants.setAlignment(style, align);
            StyleConstants.setFontSize(style, 14);
            doc.setParagraphAttributes(doc.getLength(), 1, style, false);
            doc.insertString(doc.getLength(), msg + "\n", style);
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ClientGUI::new);
    }
}
