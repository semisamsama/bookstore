import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;

public class BookstoreApp {

    // Domain classes

    // Base class
    public static class Book {
        protected String title;
        protected String author;
        protected String isbn;

        public Book(String title, String author, String isbn) {
            this.title = title.trim();
            this.author = author.trim();
            this.isbn = isbn == null ? "" : isbn.trim();
        }

        public String getTitle() { return title; }
        public String getAuthor() { return author; }
        public String getIsbn() { return isbn; }

        @Override
        public String toString() {
            return String.format("%s — %s (ISBN: %s)", title, author, isbn.isEmpty() ? "N/A" : isbn);
        }
    }

    // Ebook subclass
    public static class Ebook extends Book {
        private double fileSizeMB; // file size in MB

        public Ebook(String title, String author, String isbn, double fileSizeMB) {
            super(title, author, isbn);
            this.fileSizeMB = fileSizeMB;
        }

        public double getFileSizeMB() { return fileSizeMB; }

        @Override
        public String toString() {
            return String.format("[EBOOK] %s — %s (%.2fMB)", title, author, fileSizeMB);
        }
    }

    // Audiobook subclass
    public static class Audiobook extends Book {
        private int durationSeconds; // duration in seconds

        public Audiobook(String title, String author, String isbn, int durationSeconds) {
            super(title, author, isbn);
            this.durationSeconds = durationSeconds;
        }

        public int getDurationSeconds() { return durationSeconds; }

        @Override
        public String toString() {
            int mins = durationSeconds / 60;
            int secs = durationSeconds % 60;
            return String.format("[AUDIO] %s — %s (%d:%02d)", title, author, mins, secs);
        }
    }

    // ------------ Application (UI + logic)  */

    private JFrame frame;
    private DefaultListModel<String> listModel;
    private JList<String> displayList;

    // Inventory uses ArrayList<Book> (dynamic, flexible)
    private final java.util.List<Book> inventory = new ArrayList<>();

    // Comparator for title-based sorting (case-insensitive)
    private final Comparator<Book> TITLE_COMPARATOR = (b1, b2) -> {
        if (b1 == null && b2 == null) return 0;
        if (b1 == null) return -1;
        if (b2 == null) return 1;
        return b1.getTitle().compareToIgnoreCase(b2.getTitle());
    };

    public BookstoreApp() {
        // Check if running in headless mode
        if (GraphicsEnvironment.isHeadless()) {
            seedSampleData();
            System.out.println("Running in headless mode. UI disabled.");
            printInventory();
            return;
        }
        initializeUI();
        seedSampleData();
        refreshDisplay();
    }

    private void initializeUI() {
        frame = new JFrame("Simple Bookstore Backend (Demo)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(820, 520);
        frame.setLocationRelativeTo(null);

        // Main layout
        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Left: controls
        JPanel controls = new JPanel();
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        controls.setPreferredSize(new Dimension(360, 0));

        // Input fields
        JTextField titleField = new JTextField();
        JTextField authorField = new JTextField();
        JTextField isbnField = new JTextField();
        String[] types = {"Ebook", "Audiobook", "Generic Book"};
        JComboBox<String> typeCombo = new JComboBox<>(types);
        JTextField extraField = new JTextField(); // file size or duration
        JLabel extraLabel = new JLabel("Extra (MB or seconds):");

        // Buttons
        JButton addButton = new JButton("Add Book");
        JButton sortButton = new JButton("Sort Inventory (by title)");
        JButton searchButton = new JButton("Search (binary search by title)");
        JButton clearButton = new JButton("Clear Selection");

        // Search text
        JTextField searchField = new JTextField();

        // Arrange controls
        controls.add(new JLabel("Title:"));
        controls.add(titleField);
        controls.add(Box.createVerticalStrut(6));
        controls.add(new JLabel("Author:"));
        controls.add(authorField);
        controls.add(Box.createVerticalStrut(6));
        controls.add(new JLabel("ISBN:"));
        controls.add(isbnField);
        controls.add(Box.createVerticalStrut(6));
        controls.add(new JLabel("Type:"));
        controls.add(typeCombo);
        controls.add(Box.createVerticalStrut(6));
        controls.add(extraLabel);
        controls.add(extraField);
        controls.add(Box.createVerticalStrut(10));
        controls.add(addButton);
        controls.add(Box.createVerticalStrut(8));
        controls.add(sortButton);
        controls.add(Box.createVerticalStrut(8));

        // Search panel
        JPanel searchPanel = new JPanel(new BorderLayout(6, 6));
        searchPanel.add(new JLabel("Search title:"), BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(searchButton, BorderLayout.EAST);
        controls.add(searchPanel);
        controls.add(Box.createVerticalStrut(8));
        controls.add(clearButton);

        // Note / tips
        JTextArea tips = new JTextArea(
                "Tips:\n" +
                "- Use type 'Ebook' and provide file size in MB (e.g. 3.5)\n" +
                "- Use type 'Audiobook' and provide duration in seconds (e.g. 3600)\n" +
                "- After adding, press 'Sort Inventory' before using 'Search' for reliable results\n" +
                "- Binary search requires the inventory to be sorted by title (case-insensitive)."
        );
        tips.setEditable(false);
        tips.setLineWrap(true);
        tips.setWrapStyleWord(true);
        tips.setBackground(controls.getBackground());
        tips.setBorder(BorderFactory.createTitledBorder("Notes"));
        controls.add(Box.createVerticalStrut(10));
        controls.add(tips);

        // Right: display
        JPanel displayPanel = new JPanel(new BorderLayout(6,6));
        listModel = new DefaultListModel<>();
        displayList = new JList<>(listModel);
        JScrollPane scroll = new JScrollPane(displayList);
        displayPanel.add(scroll, BorderLayout.CENTER);

        // Bottom: status
        JLabel statusLabel = new JLabel("Ready.");
        displayPanel.add(statusLabel, BorderLayout.SOUTH);

        // Add left and right
        main.add(controls, BorderLayout.WEST);
        main.add(displayPanel, BorderLayout.CENTER);

        // Wire actions

        // Update extra label on type selection
        typeCombo.addActionListener(e -> {
            String sel = (String) typeCombo.getSelectedItem();
            if ("Ebook".equals(sel)) extraLabel.setText("File size (MB):");
            else if ("Audiobook".equals(sel)) extraLabel.setText("Duration (seconds):");
            else extraLabel.setText("Extra (MB or seconds):");
        });

        addButton.addActionListener(e -> {
            String title = titleField.getText().trim();
            String author = authorField.getText().trim();
            String isbn = isbnField.getText().trim();
            String type = (String) typeCombo.getSelectedItem();
            String extra = extraField.getText().trim();

            if (title.isEmpty() || author.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Title and author are required.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }

            try {
                if ("Ebook".equals(type)) {
                    double size = extra.isEmpty() ? 0.0 : Double.parseDouble(extra);
                    inventory.add(new Ebook(title, author, isbn, size));
                } else if ("Audiobook".equals(type)) {
                    int duration = extra.isEmpty() ? 0 : Integer.parseInt(extra);
                    inventory.add(new Audiobook(title, author, isbn, duration));
                } else {
                    inventory.add(new Book(title, author, isbn));
                }
                statusLabel.setText("Added: " + title);
                refreshDisplay();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(frame, "Extra field must be a number for Ebook/Audiobook.", "Parse Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        sortButton.addActionListener(e -> {
            Collections.sort(inventory, TITLE_COMPARATOR);
            statusLabel.setText("Inventory sorted by title.");
            refreshDisplay();
        });

        searchButton.addActionListener(e -> {
            String query = searchField.getText().trim();
            if (query.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Enter a title to search.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            // Ensure sorted before binary search: we auto-sort here (safer for demo)
            Collections.sort(inventory, TITLE_COMPARATOR);

            // For binarySearch we need a key Book with the query title
            Book key = new Book(query, "", "");
            int idx = Collections.binarySearch(inventory, key, TITLE_COMPARATOR);
            if (idx >= 0) {
                Book found = inventory.get(idx);
                // Select and scroll to item in the displayList
                selectInventoryItem(found);
                statusLabel.setText("Found: " + found.getTitle());
            } else {
                statusLabel.setText("Not found: " + query);
                JOptionPane.showMessageDialog(frame, "Title not found in inventory.", "Search Result", JOptionPane.INFORMATION_MESSAGE);
            }
            refreshDisplay();
        });

        clearButton.addActionListener(e -> {
            displayList.clearSelection();
            statusLabel.setText("Selection cleared.");
        });

        // Double-click to see details
        displayList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int index = displayList.locationToIndex(evt.getPoint());
                    if (index >= 0 && index < inventory.size()) {
                        Book b = inventory.get(index);
                        JOptionPane.showMessageDialog(frame, fullBookInfo(b), "Book Details", JOptionPane.INFORMATION_MESSAGE);
                    }
                }
            }
        });

        frame.setContentPane(main);
        frame.setVisible(true);
    }

    // Show full info for a book in a dialog
    private String fullBookInfo(Book b) {
        StringBuilder sb = new StringBuilder();
        sb.append("Title: ").append(b.getTitle()).append("\n");
        sb.append("Author: ").append(b.getAuthor()).append("\n");
        sb.append("ISBN: ").append(b.getIsbn().isEmpty() ? "N/A" : b.getIsbn()).append("\n");
        if (b instanceof Ebook) {
            sb.append("Type: Ebook\n");
            sb.append("File size (MB): ").append(((Ebook) b).getFileSizeMB()).append("\n");
        } else if (b instanceof Audiobook) {
            sb.append("Type: Audiobook\n");
            int sec = ((Audiobook) b).getDurationSeconds();
            sb.append("Duration: ").append(sec / 60).append("m ").append(sec % 60).append("s\n");
        } else {
            sb.append("Type: Generic Book\n");
        }
        return sb.toString();
    }

    // Select the first matching inventory item in the JList visualization
    private void selectInventoryItem(Book target) {
        if (target == null) return;
        // Find matching by identity (or title)
        for (int i = 0; i < inventory.size(); i++) {
            Book b = inventory.get(i);
            if (TITLE_COMPARATOR.compare(b, target) == 0) {
                displayList.setSelectedIndex(i);
                displayList.ensureIndexIsVisible(i);
                return;
            }
        }
    }

    // Refresh the list model display to reflect current inventory order
    private void refreshDisplay() {
        listModel.clear();
        for (Book b : inventory) {
            listModel.addElement(b.toString());
        }
    }

    private void seedSampleData() {
        inventory.add(new Ebook("Clean Code", "Robert C. Martin", "9780132350884", 4.7));
        inventory.add(new Audiobook("The Pragmatic Programmer", "Andrew Hunt", "9780135974445", 3600 * 10));
        inventory.add(new Book("Design Patterns", "Erich Gamma", "9780201633610"));
        // Not sorted initially to show sorting step
    }

    private void printInventory() {
        System.out.println("\n=== Current Inventory ===");
        if (inventory.isEmpty()) {
            System.out.println("(empty)");
        } else {
            for (int i = 0; i < inventory.size(); i++) {
                System.out.println((i + 1) + ". " + inventory.get(i));
            }
        }
        System.out.println();
    }

    /* ------------ Main ------------- */

    public static void main(String[] args) {
        // Launch on Event Dispatch Thread
        SwingUtilities.invokeLater(BookstoreApp::new);
    }
}
