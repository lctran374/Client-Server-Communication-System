/**
 * EchoClientCombined.java 
 *
 * This GUI-based client chat app connects to a server using sockets. It supports:
 * - Public and private messaging
 * - User list dropdown
 * - Typing indicators
 * - Theme switching
 * - Saving chat logs
 * 
 * GROUP: MYRIAM BOUAYAD, LINH TRAN, YASHASWI SHRESTHA
 * @author Myriam Bouayad, Linh Tran, Yashaswi Shrestha
 * 
 */

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import javax.swing.Timer; 

public class EchoClientCombined extends JFrame {
    /** Server IP input field */
    /** Username input field */
    /** Chat message input field */
    private JTextField ipField, nameField, inputField;
    /** Area to display incoming/outgoing messages */
    private JTextArea chatArea;
    /** Connect button */
    /** Send message button */
    /** Save chat log button */
    /** Switch theme button */
    private JButton connectButton, sendButton, saveButton, themeButton;
    /** Status label to show connection status */
    /** Typing indicator label */
    private JLabel statusLabel, typingLabel;
    /** Dropdown menu to select message recipients */
    private JComboBox<String> recipientBox;
    /** Profile picture label */
    private JLabel profilePicLabel;
    /** Socket connection to the server */
    private Socket socket;
    /** Input stream from server */
    private BufferedReader in;
    /** Output stream to server */
    private PrintWriter out;
    /** This client's username */
    private String userName = "";
    /** List of currently connected users */
    private Set<String> userList = new HashSet<>();
    /** Timer for hiding typing indicator */
    private Timer typingTimer;
    /** Primary pastel pink theme */
    private Color pastelPink = new Color(255, 192, 203);
    /** Alternate sakura theme */
    private Color sakura = new Color(255, 240, 245);
    /** Current theme toggle state */
    private boolean pinkTheme = true;

    /**
     * Constructor: initializes the GUI window and layout.
     */
    public EchoClientCombined() {
        setTitle("🌸 Client Chat 🌸");
        setSize(800, 700);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLookAndFeel();
        setupUI();
    }

    /**
     * Sets the Nimbus Look and Feel for the GUI.
     */
    private void setLookAndFeel() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {}
    }

    /**
     * Builds and arranges all components on the screen.
     */
    private void setupUI() {
        Font bodyFont = new Font("SansSerif", Font.PLAIN, 14);

        ipField = new JTextField("127.0.0.1");
        nameField = new JTextField();
        connectButton = new JButton("💗 Connect 💗");
        connectButton.setFont(bodyFont);
        statusLabel = new JLabel("Not Connected");
        statusLabel.setForeground(Color.RED);
        statusLabel.setFont(bodyFont);
        saveButton = new JButton("💾 Save Chat");
        saveButton.setFont(bodyFont);
        saveButton.setEnabled(false);
        themeButton = new JButton("🎨 Switch Theme");

        typingLabel = new JLabel(" ");
        typingLabel.setFont(bodyFont);
        typingLabel.setForeground(Color.MAGENTA);

        JPanel connectPanel = new JPanel();
        connectPanel.setLayout(new BoxLayout(connectPanel, BoxLayout.Y_AXIS));
        connectPanel.setBorder(BorderFactory.createTitledBorder("Step 1: Connect"));
        connectPanel.setBackground(pastelPink);
        connectPanel.add(makeRow("🌐 Server IP:", ipField, bodyFont, pastelPink));
        connectPanel.add(makeRow("🧑 Name:", nameField, bodyFont, pastelPink));

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        statusRow.setBackground(pastelPink);
        statusRow.add(connectButton);
        statusRow.add(statusLabel);
        statusRow.add(saveButton);
        statusRow.add(themeButton);
        connectPanel.add(statusRow);

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        chatArea.setFont(bodyFont);
        chatArea.setBackground(Color.WHITE);
        JScrollPane scrollPane = new JScrollPane(chatArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder("💬 Conversation"));

        inputField = new JTextField();
        inputField.setEnabled(false);
        inputField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { showTyping(); }
            public void removeUpdate(DocumentEvent e) { showTyping(); }
            public void changedUpdate(DocumentEvent e) {}
        });

        sendButton = new JButton("💌 Send");
        sendButton.setFont(bodyFont);
        sendButton.setEnabled(false);

        recipientBox = new JComboBox<>();
        recipientBox.addItem("Everyone");
        recipientBox.setEnabled(false);

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.setBorder(BorderFactory.createTitledBorder("Type your message 💖"));
        inputPanel.setBackground(pastelPink);
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        inputPanel.add(typingLabel, BorderLayout.SOUTH);

        JPanel southPanel = new JPanel(new BorderLayout());
        southPanel.setBackground(pastelPink);
        southPanel.add(inputPanel, BorderLayout.CENTER);
        southPanel.add(recipientBox, BorderLayout.EAST);

        profilePicLabel = new JLabel(new ImageIcon(new ImageIcon("default-avatar.png").getImage().getScaledInstance(50, 50, Image.SCALE_SMOOTH)));
        profilePicLabel.setBorder(new TitledBorder("Profile"));

        JPanel topPanel = new JPanel(new BorderLayout());
        topPanel.setBackground(pastelPink);
        topPanel.add(connectPanel, BorderLayout.CENTER);
        topPanel.add(profilePicLabel, BorderLayout.EAST);

        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(pastelPink);
        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(southPanel, BorderLayout.SOUTH);

        connectButton.addActionListener(e -> connectToServer());
        sendButton.addActionListener(e -> sendMessage());
        inputField.addActionListener(e -> sendMessage());
        saveButton.addActionListener(e -> saveChatToFile());
        themeButton.addActionListener(e -> toggleTheme());
    }

    /**
     * Creates a row with a label and a text field.
     * @param label The label text
     * @param field The text field
     * @param font The font for the label and field
     * @param bg The background color for the row
     * @return A JPanel containing the label and text field
     */
    private JPanel makeRow(String label, JTextField field, Font font, Color bg) {
        JPanel row = new JPanel(new BorderLayout(5, 5));
        row.setBackground(bg);
        JLabel l = new JLabel(label);
        l.setFont(font);
        field.setFont(font);
        row.add(l, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    /**
     * Attempts to connect to the server using the IP and username provided.
     * Disables input fields upon successful connection.
     */    
    private void connectToServer() {
        String ip = ipField.getText().trim();
        userName = nameField.getText().trim();
        if (ip.isEmpty() || userName.isEmpty()) {
            chatArea.append("⚠️ Please enter both IP and name.\n");
            return;
        }
        try {
            socket = new Socket(ip, 2222);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            out.println("@name " + userName);

            chatArea.append("🌟 Connected to server as " + userName + " 🌟\n");
            statusLabel.setText("Connected");
            statusLabel.setForeground(new Color(0, 128, 0));
            inputField.setEnabled(true);
            sendButton.setEnabled(true);
            recipientBox.setEnabled(true);
            saveButton.setEnabled(true);
            ipField.setEnabled(false);
            nameField.setEnabled(false);
            connectButton.setEnabled(false);

            new Thread(() -> {
                try {
                    String incomingLine;
                    while ((incomingLine = in.readLine()) != null) {
                        String finalLine = incomingLine;
                        if (finalLine.startsWith("@users ")) updateUserList(finalLine.substring(7));
                        else SwingUtilities.invokeLater(() -> {
                            String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
                            chatArea.append("[" + timestamp + "] " + finalLine + "\n");
                        });
                    }
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> chatArea.append("💔 Disconnected from server.\n"));
                }
            }).start();

        } catch (IOException e) {
            chatArea.append("❌ Connection failed: " + e.getMessage() + "\n");
            statusLabel.setText("Connection Failed");
            statusLabel.setForeground(Color.RED);
        }
    }
    /**
     * Updates the user list dropdown from a CSV string of usernames.
     *
     * @param csv Comma-separated list of usernames
     */
    private void updateUserList(String csv) {
        String[] users = csv.split(",");
        SwingUtilities.invokeLater(() -> {
            userList.clear();
            recipientBox.removeAllItems();
            recipientBox.addItem("Everyone");
            for (String user : users) {
                if (!user.equals(userName)) {
                    recipientBox.addItem(user);
                    userList.add(user);
                }
            }
        });
    }
    /**
 * Sends the input field message to the server (public or private).
 */
private void sendMessage() {
    String msg = inputField.getText().trim();
    String recipient = (String) recipientBox.getSelectedItem();
    if (out != null && !msg.isEmpty()) {
        if (recipient != null && !recipient.equals("Everyone")) {
            out.println("@private " + recipient + " " + msg);
        } else {
            out.println(msg);
        }
        inputField.setText("");
    }
}


    /**
     * Prompts the user to save chat logs to a file using a JFileChooser.
     */
    private void saveChatToFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save Chat As...");
        int userSelection = fileChooser.showSaveDialog(this);
        if (userSelection == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            try (BufferedWriter writer = new BufferedWriter(new FileWriter(fileToSave))) {
                writer.write(chatArea.getText());
                JOptionPane.showMessageDialog(this, "✅ Chat saved to: " + fileToSave.getAbsolutePath());
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "❌ Failed to save chat: " + e.getMessage());
            }
        }
    }
    /**
     * Switches between pastelPink and sakura theme colors.
     */
    private void toggleTheme() {
        pinkTheme = !pinkTheme;
        Color bg = pinkTheme ? pastelPink : sakura;
        getContentPane().setBackground(bg);
        repaint();
    }

    /**
     * Displays a typing message for 3 seconds after input change.
     */
    private void showTyping() {
        typingLabel.setText("💬 " + userName + " is typing...");
        if (typingTimer != null) typingTimer.stop();
        typingTimer = new Timer(3000, e -> typingLabel.setText(" "));
        typingTimer.setRepeats(false);
        typingTimer.start();
    }
    /**
     * Main method to launch the GUI chat client.
     *
     * @param args Command-line arguments
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EchoClientCombined().setVisible(true));
    }
}
