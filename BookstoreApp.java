import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;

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
            System.out.println("Running in headless mode. UI disabled.\n");
            headlessInteractive();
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
        JButton searchButton = new JButton("Search");
        JButton clearButton = new JButton("Clear Selection");
        JButton exportButton = new JButton("Export JSON");

        // Search controls
        JTextField searchField = new JTextField();
        JComboBox<String> searchType = new JComboBox<>(new String[]{
            "Title (exact)",
            "Title (contains)",
            "Author (contains)",
            "ISBN (exact)"
        });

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

        // Search panel (type + field + button)
        JPanel searchPanel = new JPanel(new BorderLayout(6, 6));
        searchPanel.add(searchType, BorderLayout.WEST);
        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(searchButton, BorderLayout.EAST);
        controls.add(searchPanel);
        controls.add(Box.createVerticalStrut(8));
        controls.add(clearButton);
        controls.add(Box.createVerticalStrut(8));
        controls.add(exportButton);

        // Note / tips
        JTextArea tips = new JTextArea(
            "Tips:\n" +
            "- Use type 'Ebook' and provide file size in MB (e.g. 3.5)\n" +
            "- Use type 'Audiobook' and provide duration in seconds (e.g. 3600)\n" +
            "- Use the search type dropdown to pick Title (exact/contains), Author, or ISBN\n" +
            "- For exact title searches use 'Title (exact)' and press 'Sort Inventory' first."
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
        displayList.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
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

        exportButton.addActionListener(e -> {
            try {
                Path out = Paths.get("webapp", "inventory.json");
                saveInventoryJson(out);
                statusLabel.setText("Exported JSON to " + out.toString());
                JOptionPane.showMessageDialog(frame, "Exported inventory to " + out.toString(), "Export", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(frame, "Failed to export JSON: " + ex.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        searchButton.addActionListener(e -> {
            String query = searchField.getText().trim();
            if (query.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Enter a query to search.", "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String mode = (String) searchType.getSelectedItem();
            java.util.List<Integer> matches = new ArrayList<>();

            if ("Title (exact)".equals(mode)) {
                // exact title search using binary search (requires sort)
                Collections.sort(inventory, TITLE_COMPARATOR);
                Book key = new Book(query, "", "");
                int idx = Collections.binarySearch(inventory, key, TITLE_COMPARATOR);
                if (idx >= 0) matches.add(idx);
            } else if ("Title (contains)".equals(mode)) {
                String q = query.toLowerCase();
                for (int i = 0; i < inventory.size(); i++) {
                    if (inventory.get(i).getTitle().toLowerCase().contains(q)) matches.add(i);
                }
            } else if ("Author (contains)".equals(mode)) {
                String q = query.toLowerCase();
                for (int i = 0; i < inventory.size(); i++) {
                    if (inventory.get(i).getAuthor().toLowerCase().contains(q)) matches.add(i);
                }
            } else if ("ISBN (exact)".equals(mode)) {
                for (int i = 0; i < inventory.size(); i++) {
                    if (!inventory.get(i).getIsbn().isEmpty() && inventory.get(i).getIsbn().equalsIgnoreCase(query)) matches.add(i);
                }
            }

            if (matches.isEmpty()) {
                statusLabel.setText("No matches for: " + query);
                JOptionPane.showMessageDialog(frame, "No matches found.", "Search Result", JOptionPane.INFORMATION_MESSAGE);
            } else {
                int[] ids = matches.stream().mapToInt(Integer::intValue).toArray();
                displayList.setSelectedIndices(ids);
                displayList.ensureIndexIsVisible(matches.get(0));
                statusLabel.setText("Found " + matches.size() + " match(es).");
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
        // Generate a larger set (about a dozen per category) for interactive demos
        String[] ebookTitles = new String[]{
                "Clean Code", "Effective Java", "Java: The Complete Reference", "You Don't Know JS",
                "Learning Python", "Practical Vim", "The Rust Programming Language", "Kotlin in Action",
                "Modern C++ Cookbook", "Domain-Driven Design", "Test-Driven Development", "Patterns of Design"
        };
        String[] ebookAuthors = new String[]{
                "Robert C. Martin", "Joshua Bloch", "Herbert Schildt", "Kyle Simpson",
                "Mark Lutz", "Drew Neil", "Steve Klabnik", "Dmitry Jemerov",
                "Marius Bancila", "Eric Evans", "Kent Beck", "Gamma et al"
        };

        for (int i = 0; i < ebookTitles.length; i++) {
            inventory.add(new Ebook(ebookTitles[i], ebookAuthors[i], "", 2.0 + i));
        }

        String[] audioTitles = new String[]{
                "The Pragmatic Programmer", "Java Concurrency in Practice", "Clean Architecture", "Refactoring (Audio)",
                "The Mythical Man-Month", "Design Patterns (Audio)", "Continuous Delivery", "Peopleware",
                "The Phoenix Project", "Accelerate", "Working Effectively with Legacy Code", "Release It!"
        };
        String[] audioAuthors = new String[]{
                "Andrew Hunt", "Brian Goetz", "Robert C. Martin", "Martin Fowler",
                "Frederick P. Brooks Jr.", "Erich Gamma", "Jez Humble", "Tom DeMarco",
                "Gene Kim", "Nicole Forsgren", "Michael Feathers", "Michael T. Nygard"
        };
        for (int i = 0; i < audioTitles.length; i++) {
            inventory.add(new Audiobook(audioTitles[i], audioAuthors[i], "", 3600 * (4 + i % 8)));
        }

        String[] bookTitles = new String[]{
                "Design Patterns", "Refactoring", "Head First Design Patterns", "Patterns of Enterprise Application Architecture",
                "Domain-Driven Design", "Clean Architecture", "The Mythical Man-Month", "Continuous Delivery",
                "Agile Software Development", "Working Effectively with Legacy Code", "The Pragmatic Programmer", "Test-Driven Development"
        };
        String[] bookAuthors = new String[]{
                "Erich Gamma", "Martin Fowler", "Eric Freeman", "Martin Fowler",
                "Eric Evans", "Robert C. Martin", "Frederick P. Brooks Jr.", "Jez Humble",
                "Robert C. Martin", "Michael Feathers", "Andrew Hunt", "Kent Beck"
        };
        for (int i = 0; i < bookTitles.length; i++) {
            inventory.add(new Book(bookTitles[i], bookAuthors[i], "ISBN-" + (1000 + i)));
        }
        // Not sorted initially to show sorting step
    }

    // Headless interactive browsing/menu for environments without a display
    private void headlessInteractive() {
        Scanner scanner = new Scanner(System.in);
        final String[] categories = new String[]{"Ebook", "Audiobook", "Generic Book", "All"};
        while (true) {
            System.out.println("Select a category to browse (enter number):");
            for (int i = 0; i < categories.length; i++) {
                System.out.printf("%d) %s\n", i + 1, categories[i]);
            }
            System.out.println("5) Export JSON to webapp/inventory.json");
            System.out.println("0) Exit");
            System.out.print("Choice: ");
            String line = scanner.nextLine().trim();
            int choice;
            try {
                choice = Integer.parseInt(line);
            } catch (NumberFormatException ex) {
                System.out.println("Invalid choice. Try again.\n");
                continue;
            }
            if (choice == 0) {
                System.out.println("Exiting.");
                break;
            }
            if (choice == 5) {
                try {
                    Path out = Paths.get("webapp", "inventory.json");
                    saveInventoryJson(out);
                    System.out.println("Exported JSON to " + out.toString() + "\n");
                } catch (IOException ex) {
                    System.out.println("Failed to export JSON: " + ex.getMessage() + "\n");
                }
                continue;
            }
            if (choice < 1 || choice > categories.length) {
                System.out.println("Invalid category. Try again.\n");
                continue;
            }

            String cat = categories[choice - 1];
            java.util.List<Book> items = getItemsByCategory(cat);
            if (items.isEmpty()) {
                System.out.println("No items in this category.\n");
                continue;
            }

            int perPage = 8;
            int page = 0;
            while (true) {
                int start = page * perPage;
                if (start >= items.size()) {
                    System.out.println("No more items. Returning to categories.\n");
                    break;
                }
                int end = Math.min(start + perPage, items.size());
                System.out.printf("\nShowing %s items %d-%d of %d\n", cat, start + 1, end, items.size());
                for (int i = start; i < end; i++) {
                    System.out.printf("%d) %s\n", (i - start) + 1, items.get(i).toString());
                }
                System.out.println("0) Back  9) Next page");
                System.out.print("Select 1-" + (end - start) + ", 9 next, 0 back: ");
                String sel = scanner.nextLine().trim();
                int v;
                try {
                    v = Integer.parseInt(sel);
                } catch (NumberFormatException ex) {
                    System.out.println("Invalid input. Please enter a number.\n");
                    continue;
                }
                if (v == 0) {
                    System.out.println();
                    break; // back to category selection
                } else if (v == 9) {
                    if (end >= items.size()) {
                        System.out.println("Already at last page.\n");
                    } else {
                        page++;
                    }
                    continue;
                } else if (v >= 1 && v <= (end - start)) {
                    int idx = start + (v - 1);
                    Book b = items.get(idx);
                    System.out.println("\n--- Item Details ---");
                    System.out.println(fullBookInfo(b));
                    System.out.println("Press Enter to continue...");
                    scanner.nextLine();
                    continue;
                } else {
                    System.out.println("Invalid selection.\n");
                }
            }
        }
        scanner.close();
    }

    private java.util.List<Book> getItemsByCategory(String cat) {
        java.util.List<Book> res = new ArrayList<>();
        for (Book b : inventory) {
            if ("Ebook".equals(cat) && b instanceof Ebook) res.add(b);
            else if ("Audiobook".equals(cat) && b instanceof Audiobook) res.add(b);
            else if ("Generic Book".equals(cat) && !(b instanceof Ebook) && !(b instanceof Audiobook)) res.add(b);
            else if ("All".equals(cat)) res.add(b);
        }
        return res;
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
    
    // Save inventory to a JSON file (simple writer compatible with the web UI)
    private void saveInventoryJson(Path out) throws IOException {
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < inventory.size(); i++) {
            Book b = inventory.get(i);
            sb.append("{\n");
            String type = b instanceof Ebook ? "Ebook" : b instanceof Audiobook ? "Audiobook" : "Generic Book";
            sb.append("  \"type\": \"").append(escapeJson(type)).append("\",\n");
            sb.append("  \"title\": \"").append(escapeJson(b.getTitle())).append("\",\n");
            sb.append("  \"author\": \"").append(escapeJson(b.getAuthor())).append("\",\n");
            sb.append("  \"isbn\": \"").append(escapeJson(b.getIsbn())).append("\"");
            if (b instanceof Ebook) {
                sb.append(",\n  \"fileSizeMB\": ").append(((Ebook) b).getFileSizeMB());
            } else if (b instanceof Audiobook) {
                sb.append(",\n  \"durationSeconds\": ").append(((Audiobook) b).getDurationSeconds());
            }
            sb.append("\n}");
            if (i < inventory.size() - 1) sb.append(",\n");
        }
        sb.append("\n]");
        Files.write(out, sb.toString().getBytes(StandardCharsets.UTF_8), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }
    
    private String escapeJson(String s) {
        if (s == null) return "";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': out.append("\\\""); break;
                case '\\': out.append("\\\\"); break;
                case '\b': out.append("\\b"); break;
                case '\f': out.append("\\f"); break;
                case '\n': out.append("\\n"); break;
                case '\r': out.append("\\r"); break;
                case '\t': out.append("\\t"); break;
                default:
                    if (c < 0x20) out.append(String.format("\\u%04x", (int) c));
                    else out.append(c);
            }
        }
        return out.toString();
    }

    /* ------------ Main ------------- */

    public static void main(String[] args) {
        // Launch on Event Dispatch Thread
        SwingUtilities.invokeLater(BookstoreApp::new);
    }
}