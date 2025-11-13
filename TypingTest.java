import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TypingTest extends JFrame {

    private JTextArea txtParagraph, txtInput;
    private JLabel lblTimer, lblWPM, lblAccuracy;
    private JButton btnStart, btnReset, btnSave;
    private JProgressBar progressBar;

    private String[] paragraphs = {
            "Typing is a skill that improves with practice. Focus on accuracy first and speed will follow with time.",
            "The quick brown fox jumps over the lazy dog. Practice daily to increase speed and accuracy.",
            "Learning to type fast helps you save time and become more productive in coding and writing tasks."
    };

    private int paragraphIndex = -1;
    private String currentParagraph = "";
    private int timeLimit = 60; // seconds
    private int timeLeft;
    private Timer timer;
    private boolean running = false;
    private long startTime; // actual start time in ms
    private final String CSV_FILE = "results.csv";

    public TypingTest() {
        setTitle("Typing Speed Tester");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);
        initComponents();
        prepareCSV();
    }

    private void initComponents() {
        // Top panel
        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel title = new JLabel("Typing Speed Tester", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        topPanel.add(title, BorderLayout.NORTH);

        lblTimer = new JLabel("Time: 60s", SwingConstants.CENTER);
        lblTimer.setFont(new Font("SansSerif", Font.PLAIN, 16));
        topPanel.add(lblTimer, BorderLayout.SOUTH);

        // Paragraph area
        txtParagraph = new JTextArea(5, 60);
        txtParagraph.setLineWrap(true);
        txtParagraph.setWrapStyleWord(true);
        txtParagraph.setEditable(false);
        txtParagraph.setFont(new Font("Serif", Font.PLAIN, 16));
        txtParagraph.setBorder(BorderFactory.createTitledBorder("Paragraph"));

        // Input area
        txtInput = new JTextArea(8, 60);
        txtInput.setLineWrap(true);
        txtInput.setWrapStyleWord(true);
        txtInput.setFont(new Font("Monospaced", Font.PLAIN, 14));
        txtInput.setBorder(BorderFactory.createTitledBorder("Type here"));
        txtInput.setEnabled(false);

        // Buttons and results
        btnStart = new JButton("Start Test");
        btnReset = new JButton("Reset");
        btnSave = new JButton("Save Result");
        btnSave.setEnabled(false);

        lblWPM = new JLabel("WPM: 0");
        lblAccuracy = new JLabel("Accuracy: 0%");

        progressBar = new JProgressBar(0, timeLimit);
        progressBar.setValue(timeLimit);
        progressBar.setStringPainted(true);

        // Center panel
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.add(new JScrollPane(txtParagraph), BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(txtInput), BorderLayout.CENTER);

        // South panel
        JPanel southPanel = new JPanel();
        southPanel.setLayout(new BoxLayout(southPanel, BoxLayout.Y_AXIS));

        JPanel buttonsPanel = new JPanel();
        buttonsPanel.add(btnStart);
        buttonsPanel.add(btnReset);
        buttonsPanel.add(btnSave);
        southPanel.add(buttonsPanel);

        JPanel resultsPanel = new JPanel();
        resultsPanel.add(lblWPM);
        resultsPanel.add(lblAccuracy);
        southPanel.add(resultsPanel);

        southPanel.add(progressBar);

        // Add to frame
        getContentPane().setLayout(new BorderLayout(10, 10));
        getContentPane().add(topPanel, BorderLayout.NORTH);
        getContentPane().add(centerPanel, BorderLayout.CENTER);
        getContentPane().add(southPanel, BorderLayout.SOUTH);

        // Event handlers
        btnStart.addActionListener(e -> startTest());
        btnReset.addActionListener(e -> resetTest());
        btnSave.addActionListener(e -> saveResultDialog());

        // Key listener for instant WPM calculation
        txtInput.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                if (!running) return;

                String typed = txtInput.getText();
                double accuracy = calculateAccuracy(currentParagraph, typed);

                long currentTime = System.currentTimeMillis();
                double secondsTaken = (currentTime - startTime) / 1000.0;

                int wpm = calculateWPM(typed, (int) secondsTaken);
                lblWPM.setText("WPM: " + wpm);
                lblAccuracy.setText(String.format("Accuracy: %.2f%%", accuracy));

                // ✅ Instant stop if paragraph complete
                if (typed.trim().length() >= currentParagraph.trim().length()) {
                    running = false;
                    txtInput.setEnabled(false);
                    if (timer != null && timer.isRunning()) timer.stop();
                    btnSave.setEnabled(true);
                }
            }
        });

        pickNextParagraph();
    }

    private void pickNextParagraph() {
        paragraphIndex = (paragraphIndex + 1) % paragraphs.length;
        currentParagraph = paragraphs[paragraphIndex];
        txtParagraph.setText(currentParagraph);
        txtInput.setText("");
        lblWPM.setText("WPM: 0");
        lblAccuracy.setText("Accuracy: 0%");
        progressBar.setValue(timeLimit);
        btnSave.setEnabled(false);
    }

    private void startTest() {
        if (running) return;
        running = true;
        txtInput.setEnabled(true);
        txtInput.requestFocus();
        timeLeft = timeLimit;
        progressBar.setMaximum(timeLimit);
        progressBar.setValue(timeLimit);
        lblTimer.setText("Time: " + timeLeft + "s");

        startTime = System.currentTimeMillis();

        timer = new Timer(1000, e -> {
            timeLeft--;
            progressBar.setValue(timeLeft);
            lblTimer.setText("Time: " + timeLeft + "s");
            if (timeLeft <= 0) {
                timer.stop();
                running = false;
                txtInput.setEnabled(false);
                btnSave.setEnabled(true);
                Toolkit.getDefaultToolkit().beep();
            }
        });
        timer.start();
    }

    private void resetTest() {
        if (timer != null && timer.isRunning()) timer.stop();
        running = false;
        pickNextParagraph();
        txtInput.setEnabled(false);
        lblTimer.setText("Time: " + timeLimit + "s");
    }

    private int calculateWPM(String typed, int secondsTaken) {
        if (typed == null || typed.trim().isEmpty() || secondsTaken <= 0) return 0;
        String[] words = typed.trim().split("\\s+");
        double minutes = secondsTaken / 60.0;
        return (int)Math.round(words.length / minutes);
    }

    private double calculateAccuracy(String original, String typed) {
        if (typed == null || typed.length() == 0) return 0.0;
        int correct = 0;
        int len = Math.min(original.length(), typed.length());
        for (int i = 0; i < len; i++) {
            if (original.charAt(i) == typed.charAt(i)) correct++;
        }
        int total = typed.length();
        return (correct * 100.0) / total;
    }

    private void saveResultDialog() {
        String name = JOptionPane.showInputDialog(this, "Enter your name:");
        if (name == null || name.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Name required to save result.");
            return;
        }

        String wpmText = lblWPM.getText().replace("WPM: ", "");
        String accText = lblAccuracy.getText().replace("Accuracy: ", "").replace("%", "");
        long currentTime = System.currentTimeMillis();
        double secondsTaken = (currentTime - startTime) / 1000.0;
        if (secondsTaken == 0) secondsTaken = timeLimit;

        writeToCSV(name.trim(), wpmText, accText, String.valueOf((int)secondsTaken));
        JOptionPane.showMessageDialog(this, "Result saved to " + CSV_FILE);
        btnSave.setEnabled(false);

        pickNextParagraph();
        txtInput.setEnabled(false);
        lblTimer.setText("Time: " + timeLimit + "s");
    }

    private void prepareCSV() {
        File f = new File(CSV_FILE);
        if (!f.exists()) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(f, true))) {
                pw.println("Name,Speed(WPM),Accuracy(%),Time(sec),DateTime");
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }

    private void writeToCSV(String name, String speed, String accuracy, String timeSec) {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        String now = LocalDateTime.now().format(dtf);
        try (PrintWriter pw = new PrintWriter(new FileWriter(CSV_FILE, true))) {
            pw.println(name.replace(",", " ") + "," + speed + "," + accuracy + "," + timeSec + "," + now);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Failed to save result: " + ex.getMessage());
            ex.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            TypingTest app = new TypingTest();
            app.setVisible(true);
        });
    }
}