import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;

public class PasswordStrengthAnalyzer extends JFrame {
    private JPasswordField passwordField;
    private JCheckBox showPasswordCheck;
    private JProgressBar strengthBar;
    private JLabel strengthLabel, tipsLabel, entropyLabel, crackTimeLabel;
    private JButton generateButton, copyButton;
    private JCheckBox includeSymbolsBox;
    private JSpinner lengthSpinner;

    public PasswordStrengthAnalyzer() {
        super("Password Strength Analyzer");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(650, 450);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        applyUIFont(new Font("Segoe UI", Font.PLAIN, 14));
        initializeUI();
    }

    private void initializeUI() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));
        add(panel, BorderLayout.CENTER);

        JLabel title = new JLabel(" Password Strength Analyzer");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        title.setBorder(new EmptyBorder(0, 0, 15, 0));
        panel.add(title);

        passwordField = new JPasswordField(20);
        passwordField.setDocument(new javax.swing.text.PlainDocument() {
            public void insertString(int offs, String str, javax.swing.text.AttributeSet a)
                    throws javax.swing.text.BadLocationException {
                int maxLength = (int) lengthSpinner.getValue();
                if (str == null || (getLength() + str.length()) <= maxLength) {
                    super.insertString(offs, str, a);
                }
            }
        });

        showPasswordCheck = new JCheckBox("Show Password");
        strengthBar = new JProgressBar(0, 100);
        strengthBar.setPreferredSize(new Dimension(400, 25));
        strengthBar.setStringPainted(true);

        strengthLabel = new JLabel("Strength: ");
        tipsLabel = new JLabel("Tips: ");
        entropyLabel = new JLabel("Entropy: ");
        crackTimeLabel = new JLabel("Estimated Crack Time: Not Calculated");

        generateButton = new JButton("Generate Password");
        copyButton = new JButton("Copy");

        includeSymbolsBox = new JCheckBox("Include Symbols", true);
        lengthSpinner = new JSpinner(new SpinnerNumberModel(12, 8, 64, 1));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Password: "));
        top.add(passwordField);
        top.add(showPasswordCheck);
        panel.add(top);

        JPanel barPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        barPanel.add(strengthBar);
        barPanel.add(strengthLabel);
        panel.add(barPanel);

        panel.add(tipsLabel);

        JPanel generatePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        generatePanel.add(generateButton);
        generatePanel.add(copyButton);
        generatePanel.add(new JLabel("Length: "));
        generatePanel.add(lengthSpinner);
        generatePanel.add(includeSymbolsBox);
        panel.add(generatePanel);

        panel.add(crackTimeLabel);
        panel.add(entropyLabel);

        setupListeners();
    }

    private void setupListeners() {
        showPasswordCheck.addActionListener(
                e -> passwordField.setEchoChar(showPasswordCheck.isSelected() ? (char) 0 : '\u2022'));

        passwordField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                analyze();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                analyze();
            }

            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                analyze();
            }
        });

        generateButton.addActionListener(e -> {
            String generated = generatePassword((int) lengthSpinner.getValue(), includeSymbolsBox.isSelected());
            passwordField.setText(generated);
        });

        copyButton.addActionListener(e -> {
            String password = new String(passwordField.getPassword());
            Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(password), null);
            JOptionPane.showMessageDialog(this, "Password copied to clipboard!");
        });

        lengthSpinner.addChangeListener(e -> {
            int maxLength = (int) lengthSpinner.getValue();
            String current = new String(passwordField.getPassword());
            if (current.length() > maxLength) {
                passwordField.setText(current.substring(0, maxLength));
            }
        });
    }

    private void analyze() {
        String password = new String(passwordField.getPassword());

        if (password.isEmpty()) {
            strengthBar.setValue(0);
            strengthLabel.setText("Strength: None");
            entropyLabel.setText("Entropy: 0 bits | Low ❌");
            entropyLabel.setForeground(Color.RED);
            tipsLabel.setText("Tips: Enter a password to analyze.");
            crackTimeLabel.setText("Estimated Crack Time: N/A");
            return;
        }

        int score = 0;
        List<String> tips = new java.util.ArrayList<>();

        if (password.length() >= 8)
            score += 20;
        else
            tips.add("Use at least 8 characters");
        if (password.matches(".*[A-Z].*"))
            score += 20;
        else
            tips.add("Add uppercase letters");
        if (password.matches(".*[a-z].*"))
            score += 20;
        else
            tips.add("Add lowercase letters");
        if (password.matches(".*\\d.*"))
            score += 20;
        else
            tips.add("Add digits");
        if (password.matches(".*[^a-zA-Z0-9].*"))
            score += 20;
        else
            tips.add("Add symbols");

        strengthBar.setValue(score);
        Color strengthColor;
        String strengthText;

        if (score < 40) {
            strengthText = "Weak ";
            strengthColor = Color.RED;
        } else if (score < 60) {
            strengthText = "Moderate ";
            strengthColor = Color.ORANGE;
        } else if (score < 80) {
            strengthText = "Strong ";
            strengthColor = new Color(60, 179, 113);
        } else {
            strengthText = "Excellent ";
            strengthColor = new Color(0, 128, 255);
        }

        strengthLabel.setText("Strength: " + strengthText);
        strengthBar.setForeground(strengthColor);
        tipsLabel.setText("Tips: " + (tips.isEmpty() ? "All good! 🎉" : String.join(", ", tips)));

        double entropy = calculateEntropy(password);
        entropyLabel.setText(String.format("Entropy: %.2f bits", entropy));

        Color entropyColor;
        if (entropy < 40)
            entropyColor = Color.RED;
        else if (entropy < 60)
            entropyColor = Color.ORANGE;
        else if (entropy < 80)
            entropyColor = new Color(60, 179, 113);
        else
            entropyColor = new Color(0, 128, 255);
        entropyLabel.setForeground(entropyColor);

        double guesses = Math.pow(2, entropy) / 2;
        double guessesPerSecond = 1e11;
        double seconds = guesses / guessesPerSecond;

        crackTimeLabel.setText("Estimated Crack Time: " + formatTime(seconds));
        crackTimeLabel.setForeground(entropyColor);
    }

    private double calculateEntropy(String password) {
        if (password.isEmpty())
            return 0;

        int pool = 0;
        if (password.matches(".*[a-z].*"))
            pool += 26;
        if (password.matches(".*[A-Z].*"))
            pool += 26;
        if (password.matches(".*\\d.*"))
            pool += 10;
        if (password.matches(".*[^a-zA-Z0-9].*"))
            pool += 32;
        return password.length() * (Math.log(pool) / Math.log(2));
    }

    private String generatePassword(int length, boolean includeSymbols) {
        String chars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        String symbols = "!@#$%^&*()-_=+[]{}|;:,.<>?/";
        if (includeSymbols)
            chars += symbols;

        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private String formatTime(double seconds) {
        if (seconds < 1)
            return "< 1 second ";

        String[] units = { "sec", "min", "hr", "day", "year", "century" };
        double[] divisors = { 60, 60, 24, 365, 100 };

        int i = 0;
        while (i < divisors.length && seconds >= divisors[i]) {
            seconds /= divisors[i];
            i++;
        }

        return String.format("%.1f %s%s", seconds, units[i], (seconds > 1 ? "s" : ""));
    }

    private void applyUIFont(Font font) {
        java.util.Enumeration<Object> keys = UIManager.getDefaults().keys();
        while (keys.hasMoreElements()) {
            Object key = keys.nextElement();
            Object value = UIManager.get(key);
            if (value instanceof Font) {
                UIManager.put(key, font);
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            PasswordStrengthAnalyzer analyzer = new PasswordStrengthAnalyzer();
            analyzer.setVisible(true);
        });
    }
}
