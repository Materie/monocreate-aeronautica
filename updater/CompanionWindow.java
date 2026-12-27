/* Original Materie/AI-assisted interface and vector artwork, 2026-12-05.
 * MIT; see LICENSE. JDK Swing/AWT only; no bundled fonts or third-party assets.
 */
package dev.materie.monocreate.setup;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Separate companion view. The controller alone decides eligibility/consent.
 * Create/open on EDT; construct controller off EDT. Completion is delivered on EDT
 * once, true only for CONTINUE. Caller owns backend executor and platform gate.
 */
public final class CompanionWindow {
    static final Color INK = new Color(231, 240, 245), MUTED = new Color(168, 187, 201),
            BG = new Color(14, 24, 37), CARD = new Color(23, 39, 55),
            ACCENT = new Color(112, 225, 204), GOLD = new Color(255, 204, 128);
    final JFrame frame = new JFrame("MonoCreate Aeronautica · Launch companion");
    final CompanionController controller;
    final Consumer<Boolean> completion;
    final ScheduledExecutorService bridge = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "companion-view-bridge"); t.setDaemon(true); return t;
    });
    final JLabel headline = label("Preparing your flight", 27, INK),
            status = label("Reading installation state…", 14, MUTED),
            installed = label("—", 15, INK), offered = label("—", 15, INK);
    final JCheckBox checking = check("Check for updates on startup"),
            stopped = check("Minecraft and other updaters for this instance are closed");
    final JButton primary = button("Install", true), play = button("Play", false),
            launchAnyway = button("Launch anyway…", false),
            notNow = button("Not now", false), retry = button("Check again", false),
            cancelReview = button("Back", false), accept = button("Install & continue", true),
            details = button("Details & recovery", false);
    final JProgressBar progress = new JProgressBar();
    final JTextArea review = textArea(), diagnostics = textArea();
    final JPanel reviewPanel = new JPanel(new BorderLayout(0, 12));
    final JPanel consentPanel = new JPanel(new BorderLayout(0, 8));
    final JLabel reviewTitle = label("Review changes", 18, INK);
    volatile boolean closed;
    boolean delivered, pending;
    CompanionController.View current;
    String previewToken;
    final javax.swing.Timer terminalDelay;

    public CompanionWindow(CompanionController controller, Consumer<Boolean> completion) {
        if (!SwingUtilities.isEventDispatchThread()) throw new IllegalStateException("Use EDT");
        this.controller = Objects.requireNonNull(controller);
        this.completion = Objects.requireNonNull(completion);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { close(); }
        });
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(BG); root.setBorder(new EmptyBorder(24, 28, 20, 28));
        root.add(new FlightHeader(), BorderLayout.NORTH);
        JPanel body = new ScrollBody(); body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        JPanel versions = new JPanel(new GridLayout(1, 2, 16, 0)); versions.setOpaque(false);
        versions.add(versionCard("INSTALLED", installed)); versions.add(versionCard("AVAILABLE", offered));
        versions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        body.add(versions); body.add(Box.createVerticalStrut(18));
        JPanel state = new JPanel(new BorderLayout(0, 10)); state.setOpaque(false);
        state.add(headline, BorderLayout.NORTH);
        status.setVerticalAlignment(SwingConstants.TOP);
        state.add(status, BorderLayout.CENTER);
        progress.setForeground(ACCENT); progress.setBackground(CARD);
        progress.setBorderPainted(false); progress.setPreferredSize(new Dimension(100, 4));
        state.add(progress, BorderLayout.SOUTH);
        state.setMaximumSize(new Dimension(Integer.MAX_VALUE, 112));
        body.add(state); body.add(Box.createVerticalStrut(14));
        checking.setMnemonic(KeyEvent.VK_C); checking.setName("checking");
        checking.setToolTipText("Saved for this instance. Checking never accepts an installation.");
        checking.setAlignmentX(Component.LEFT_ALIGNMENT); body.add(checking);
        body.add(Box.createVerticalStrut(14));
        reviewPanel.setBackground(CARD); reviewPanel.setBorder(new EmptyBorder(14, 16, 14, 16));
        reviewPanel.add(reviewTitle, BorderLayout.NORTH);
        JScrollPane scroll = scroll(review); scroll.setPreferredSize(new Dimension(680, 175));
        reviewPanel.add(scroll, BorderLayout.CENTER);
        consentPanel.setOpaque(false);
        stopped.setName("stopped"); stopped.setOpaque(false);
        consentPanel.add(stopped, BorderLayout.NORTH);
        JPanel reviewActions = row(); reviewActions.add(cancelReview); reviewActions.add(accept);
        consentPanel.add(reviewActions, BorderLayout.SOUTH);
        body.add(reviewPanel);
        for (Component child : body.getComponents())
            if (child instanceof JComponent c) c.setAlignmentX(Component.LEFT_ALIGNMENT);
        // Outer scrolling keeps review/actions usable on smaller screens and high DPI.
        JScrollPane bodyScroll = scroll(body); bodyScroll.setOpaque(false);
        bodyScroll.getViewport().setOpaque(false); bodyScroll.setBorder(null);
        bodyScroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        root.add(bodyScroll, BorderLayout.CENTER);
        JPanel footer = new JPanel(new BorderLayout(0, 12)); footer.setOpaque(false);
        JPanel actions = row();
        for (JButton b : List.of(details, retry, notNow, play, launchAnyway, primary)) actions.add(b);
        footer.add(consentPanel, BorderLayout.NORTH);
        footer.add(actions, BorderLayout.CENTER);
        footer.add(label("Separate pack companion · Closing this window cancels launch", 12, MUTED),
                BorderLayout.SOUTH);
        root.add(footer, BorderLayout.SOUTH);
        frame.setContentPane(root);
        frame.setMinimumSize(new Dimension(720, 570)); frame.setSize(860, 900);
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        frame.setSize(Math.min(frame.getWidth(), usable.width), Math.min(frame.getHeight(), usable.height));
        frame.setLocationRelativeTo(null);
        primary.setName("primary"); play.setName("play"); notNow.setName("not-now");
        retry.setName("retry"); cancelReview.setName("back"); accept.setName("accept"); details.setName("details");
        play.setMnemonic(KeyEvent.VK_P); primary.setMnemonic(KeyEvent.VK_U);
        checking.addActionListener(e -> {
            boolean selected = checking.isSelected();
            event(() -> controller.checking(selected));
        });
        primary.addActionListener(e -> event(controller::preview));
        retry.addActionListener(e -> event(controller::check));
        play.addActionListener(e -> event(() -> controller.play()));
        launchAnyway.setName("launch-anyway");
        launchAnyway.addActionListener(e -> {
            var changes = current == null ? null : current.localChanges();
            if (changes == null || pending || closed) return;
            Object[] choices = {"Cancel", "Launch anyway"};
            int choice = JOptionPane.showOptionDialog(frame,
                    "Some installed pack files were changed or removed.\n"
                    + "The game may crash or behave differently. Nothing will be repaired or updated.\n"
                    + "Updates remain unavailable until the original files are restored.\n\n"
                    + String.join("\n", changes.paths().stream().limit(8).toList())
                    + (changes.paths().size() > 8 ? "\n…and more" : "")
                    + "\n\nLaunch these modified files for this launch only?",
                    "Locally modified installation", JOptionPane.DEFAULT_OPTION,
                    JOptionPane.WARNING_MESSAGE, null, choices, choices[0]);
            if (choice == 1) event(() -> controller.launchAnyway(changes.digest()));
        });
        notNow.addActionListener(e -> event(() -> controller.notNow()));
        cancelReview.addActionListener(e -> event(controller::dismissPreview));
        stopped.addActionListener(e -> accept.setEnabled(!pending && stopped.isSelected() && previewToken != null));
        accept.addActionListener(e -> {
            String token = previewToken;
            boolean confirmed = stopped.isSelected();
            event(() -> controller.consent(token, confirmed));
        });
        details.addActionListener(e -> showDetails());
        frame.getRootPane().registerKeyboardAction(e -> {
            if (current != null && current.phase() == CompanionController.Phase.CONSENT)
                event(controller::dismissPreview);
            else close();
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        // Brief terminal acknowledgement; not a simulated install progress percentage.
        terminalDelay = new javax.swing.Timer(350, e -> finish());
        terminalDelay.setRepeats(false);
    }

    public void open() {
        frame.setVisible(true);
        bridge.execute(() -> { controller.start(); publish(); });
        bridge.scheduleWithFixedDelay(this::publish, 60, 120, TimeUnit.MILLISECONDS);
    }
    @FunctionalInterface interface Action { void run() throws Exception; }
    private void event(Action action) {
        if (closed || pending) return;
        pending = true; disableActions();
        bridge.execute(() -> {
            String error = null;
            try { action.run(); } catch (Exception e) { error = e.getMessage(); }
            var view = controller.view();
            String failure = error;
            SwingUtilities.invokeLater(() -> {
                if (closed) return;
                pending = false; render(view);
                if (failure != null) {
                    status.setText(html("Action not accepted: " + failure));
                    status.setForeground(GOLD);
                }
            });
        });
    }
    private void publish() {
        if (closed) return;
        var view = controller.view(); // Never perform controller/disk work on EDT.
        SwingUtilities.invokeLater(() -> { if (!closed && !pending) render(view); });
    }
    private void disableActions() {
        for (AbstractButton b : List.of(checking, stopped, primary, play, launchAnyway, notNow, retry, cancelReview, accept))
            b.setEnabled(false);
    }
    void render(CompanionController.View v) {
        current = v;
        boolean applying = v.phase() == CompanionController.Phase.APPLYING;
        boolean terminal = v.phase() == CompanionController.Phase.CONTINUE || v.phase() == CompanionController.Phase.CLOSED;
        boolean consent = v.phase() == CompanionController.Phase.CONSENT;
        installed.setText(html(v.installedVersion()));
        installed.setToolTipText(v.installed() == null ? "No verified installation" : identity(v.installed()));
        offered.setText(html(v.offeredVersion() == null ? "No offer selected" : v.offeredVersion()));
        offered.setToolTipText(v.offered() == null
                ? v.offeredVersion() == null ? null : "Discovered release; verification is still in progress"
                : identity(v.offered()));
        checking.setSelected(v.checkingEnabled()); checking.setEnabled(!applying && !terminal);
        primary.setText(v.install() ? "Install" : "Update now");
        primary.setVisible((v.install() || v.update()) && !consent);
        primary.setEnabled(!applying && !terminal && !consent
                && v.phase() != CompanionController.Phase.PREVIEWING
                && v.phase() != CompanionController.Phase.CHECKING && v.phase() != CompanionController.Phase.VERIFYING);
        play.setVisible(v.play()); play.setEnabled(v.play());
        launchAnyway.setVisible(v.localChanges() != null && !consent);
        launchAnyway.setEnabled(v.localChanges() != null && !consent);
        notNow.setVisible(v.notNow()); notNow.setEnabled(v.notNow());
        retry.setVisible(!applying && !terminal && !consent && v.checkingEnabled()
                && v.phase() == CompanionController.Phase.READY);
        retry.setEnabled(retry.isVisible());
        progress.setIndeterminate(applying || v.phase() == CompanionController.Phase.CHECKING
                || v.phase() == CompanionController.Phase.VERIFYING
                || v.phase() == CompanionController.Phase.PREVIEWING);
        progress.setVisible(progress.isIndeterminate());
        String title = switch (v.phase()) {
            case READY -> v.play() ? "Ready for takeoff" : v.install() ? "Your adventure starts here" : "Let's get you back in the air";
            case CHECKING -> "Checking the flight plan";
            case VERIFYING -> v.installed() != null && !v.installed().release().equals(v.offeredVersion())
                    ? "New release found" : "Verifying the release";
            case OFFER -> v.install() ? "Ready to install" : "A new horizon awaits";
            case PREVIEWING -> "Preparing your change preview";
            case CONSENT -> "Your changes, before you commit";
            case APPLYING -> "Getting everything flight-ready";
            case CONTINUE -> "Cleared for takeoff";
            case CLOSED -> "Launch cancelled";
        };
        headline.setText(title);
        String description = switch (v.phase()) {
            case READY -> v.play() ? "Your verified installation is ready. Play without changing it."
                    : v.install() ? "Install the pack into this new instance to begin."
                    : v.localChanges() != null ? "Local pack files differ. You can review a warning and launch anyway."
                    : "Play is unavailable until the installation is verified. See Details & recovery.";
            case CHECKING -> v.play() ? "Looking for an update. You can Play now and disregard this check."
                    : "Looking for a complete installation target. Nothing is being installed.";
            case VERIFYING -> "Checking compatibility and downloading/verifying release files before offering "
                    + "an update. Nothing is being installed."
                    + (v.play() ? " You can still Play without updating." : "");
            case OFFER -> "Review the exact target before any installation changes.";
            case PREVIEWING -> "Reading required settings and affected files. No installation changes yet.";
            case CONSENT -> "Review the settings below. Only the confirmation button accepts this exact target.";
            case APPLYING -> "Installing and verifying the accepted target. Launch waits for verified success.";
            case CONTINUE -> "The companion approved continuation. The launcher still checks the required platform.";
            case CLOSED -> "No game launch will be requested.";
        };
        String warning = v.message();
        if (!v.play() && !v.install() && v.observation() != null && !applying && !terminal
                && !warning.contains(v.observation().reason()))
            warning = join(warning, v.observation().reason());
        String summary = warning.length() > 220 ? warning.substring(0, 217) + "…" : warning;
        status.setText("<html><body style='width:" + Math.max(380, frame.getWidth() - 135) + "px'>"
                + html(description + (summary.isBlank() ? "" : "\n" + summary)).replace("<html>", "").replace("</html>", "")
                + "</body></html>");
        status.setForeground(warning.isBlank() || applying || terminal ? MUTED : GOLD);
        reviewPanel.setVisible(consent);
        consentPanel.setVisible(consent);
        if (consent && v.preview() != null) {
            var p = v.preview();
            if (!p.token().equals(previewToken)) {
                previewToken = p.token(); stopped.setSelected(false);
                review.setText(previewText(p)); review.setCaretPosition(0);
            }
            reviewTitle.setText(p.action().equals("install") ? "Install · review changes" : "Update · review changes");
            accept.setText(p.action().equals("install") ? "Install & continue" : "Update & continue");
            stopped.setEnabled(true); cancelReview.setEnabled(true);
            accept.setEnabled(stopped.isSelected());
        } else { previewToken = null; stopped.setSelected(false); accept.setEnabled(false); }
        diagnostics.setText(detailsText(v)); diagnostics.setCaretPosition(0);
        frame.getRootPane().setDefaultButton(null); // Enter must not accidentally consent or launch.
        frame.revalidate(); frame.repaint();
        if (terminal && !terminalDelay.isRunning() && !delivered) terminalDelay.start();
    }
    private void finish() {
        if (closed || delivered || current == null) return;
        boolean proceed = current.phase() == CompanionController.Phase.CONTINUE;
        if (!proceed && current.phase() != CompanionController.Phase.CLOSED) return;
        delivered = true; closed = true; bridge.shutdown(); frame.dispose(); completion.accept(proceed);
    }
    public void close() {
        if (closed) return;
        closed = true; terminalDelay.stop(); disableActions(); frame.dispose();
        bridge.execute(controller::close); bridge.shutdown();
        if (!delivered) { delivered = true; completion.accept(false); }
    }
    private void showDetails() {
        JDialog dialog = new JDialog(frame, "Installation details & recovery", false);
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG); panel.setBorder(new EmptyBorder(18, 18, 18, 18));
        panel.add(label("Details & recovery", 22, INK), BorderLayout.NORTH);
        // Separate text widget so closing the dialog cannot detach future diagnostics.
        JTextArea text = textArea(); text.setText(diagnostics.getText()); text.setCaretPosition(0);
        panel.add(scroll(text), BorderLayout.CENTER);
        JButton copy = button("Copy details", false), guide = button("Maintenance guide", false), done = button("Close", true);
        copy.addActionListener(e -> {
            try { Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text.getText()), null); }
            catch (RuntimeException ex) { copy.setText("Clipboard unavailable"); }
        });
        guide.addActionListener(e -> { text.setText(diagnostics.getText() + "\n\n" + maintenanceGuide()); text.setCaretPosition(0); });
        done.addActionListener(e -> dialog.dispose());
        JPanel buttons = row(); buttons.add(copy); buttons.add(guide); buttons.add(done);
        panel.add(buttons, BorderLayout.SOUTH);
        dialog.setContentPane(panel); dialog.setSize(710, 580); dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
    }
    static String maintenanceGuide() {
        try (InputStream in = CompanionWindow.class.getResourceAsStream("/MAINTENANCE.txt")) {
            if (in == null) throw new IOException("Bundled guide missing");
            return new String(in.readNBytes(131072), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "Maintenance guide unavailable. Obtain the reviewed complete same-instance maintenance bundle. "
                    + "Do not delete pending records or replace your instance to bypass this refusal.";
        }
    }
    static String previewText(CompanionController.Preview p) {
        StringBuilder out = new StringBuilder("Target: " + p.version() + "\n" + identity(p.target())
                + "\nMinecraft " + p.minecraft() + " · NeoForge " + p.neoforge() + " · Java " + p.javaMinimum()
                + "+\nPinned updater: " + p.tool() + "\nReviewed plan: " + p.plan()
                + "\n\nRequired setting changes:\n");
        if (p.requiredKeys().isEmpty()) out.append("No required-key changes.\n");
        for (var d : p.requiredKeys())
            out.append(d.file()).append(" · ").append(d.key()).append("\n  ")
                    .append(Objects.toString(d.before(), "(absent)")).append(" → ")
                    .append(Objects.toString(d.after(), "(absent)")).append(" [").append(d.ownership()).append("]\n");
        out.append("\nRequired operations (includes payload/platform changes):\n");
        new TreeSet<>(p.operations()).forEach(s -> out.append("• ").append(s).append('\n'));
        out.append("\nAffected files / recorded preimages:\n");
        new TreeSet<>(p.affectedFiles()).forEach(s -> out.append("• ").append(s).append('\n'));
        out.append("\nOnly these reviewed changes are accepted. Personal extras are not a config reset.\n")
                .append("Affected-file backups are retained; no automatic rollback or world migration is promised.");
        return out.toString();
    }
    static String detailsText(CompanionController.View v) {
        StringBuilder out = new StringBuilder("MonoCreate Aeronautica · Launch companion\n\nPhase: " + v.phase()
                + "\nInstalled: " + (v.installed() == null ? v.installedVersion() : identity(v.installed()))
                + "\nOffered: " + (v.offered() == null ? "None" : identity(v.offered()))
                + "\n\n" + v.message());
        var state = v.observation();
        if (state != null) out.append("\n\nInstallation: ").append(state.status()).append("\n")
                .append(state.reason()).append("\nState-validated retry: ").append(state.safeRetry())
                .append("\nBackup: ").append(Objects.toString(state.backup(), "None recorded"));
        if (v.outcome() != null) {
            var o = v.outcome();
            out.append("\n\nLast operation: ").append(o.stage()).append("\n").append(o.reason())
                    .append("\nLog: ").append(Objects.toString(o.log(), "None recorded"))
                    .append("\nAttempt: ").append(o.attempt()).append("\nTool: ").append(o.tool());
        }
        out.append("\n\nRecovery actions\n")
                .append("• Read the named log and backup RESTORE.txt before changing files.\n")
                .append("• Close Minecraft and other updaters for this instance before maintenance.\n")
                .append("• If a backup is recorded, follow its inventory-driven restoration and verification steps.\n")
                .append("• A pending/mixed/unknown installation cannot be made playable by deleting its marker.\n")
                .append("• Use the reviewed same-instance maintenance bundle/guide if tool versions are incompatible.\n")
                .append("• After correction, Check again and review a new exact-target preview. Checking is not consent.\n")
                .append("Recovery requiring state acknowledgement needs the reviewed maintenance path; this window ")
                .append("does not clear pending state or automatically retry mixed content.\n\n")
                .append("Details may contain local paths. Review before sharing; no diagnostics are uploaded.");
        return out.toString();
    }
    static String identity(ReleaseTarget.Identity id) {
        return id.release() + " / " + id.role() + "\nDescriptor SHA-256: " + id.descriptorHash()
                + "\nEnvelope SHA-256: " + id.envelopeHash();
    }
    static String join(String a, String b) { return a.isBlank() ? b : a + (a.contains(b) ? "" : "\n" + b); }
    static String html(String value) {
        return "<html>" + value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("\n", "<br>") + "</html>";
    }
    static JLabel label(String s, int size, Color color) {
        JLabel l = new JLabel(s); l.setFont(new Font(Font.DIALOG, Font.PLAIN, size)); l.setForeground(color); return l;
    }
    static JTextArea textArea() {
        JTextArea t = new JTextArea(); t.setEditable(false); t.setLineWrap(true); t.setWrapStyleWord(true);
        t.setFont(new Font(Font.DIALOG, Font.PLAIN, 13)); t.setForeground(INK); t.setBackground(CARD);
        t.setCaretColor(ACCENT); t.setMargin(new Insets(8, 8, 8, 8)); return t;
    }
    static JScrollPane scroll(Component content) {
        JScrollPane s = new JScrollPane(content); s.setBorder(null);
        s.getVerticalScrollBar().setUnitIncrement(20); return s;
    }
    static JCheckBox check(String s) {
        JCheckBox c = new JCheckBox(s); c.setFont(new Font(Font.DIALOG, Font.PLAIN, 13));
        c.setForeground(INK); c.setBackground(BG); c.setFocusPainted(true); return c;
    }
    static JPanel row() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0)); p.setOpaque(false); return p;
    }
    static JPanel versionCard(String title, JLabel value) {
        JPanel p = new JPanel(new BorderLayout(0, 7)); p.setBackground(CARD);
        p.setBorder(new EmptyBorder(12, 16, 12, 16));
        p.add(label(title, 11, MUTED), BorderLayout.NORTH); p.add(value, BorderLayout.CENTER); return p;
    }
    static JButton button(String s, boolean primary) {
        JButton b = new JButton(s) {
            protected void paintComponent(Graphics original) {
                Graphics2D g = (Graphics2D) original.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color fill = primary ? ACCENT : CARD;
                if (getModel().isRollover() || getModel().isPressed()) fill = fill.brighter();
                g.setColor(fill); g.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                if (isFocusOwner()) {
                    g.setColor(GOLD); g.setStroke(new BasicStroke(2));
                    g.drawRoundRect(2, 2, getWidth() - 5, getHeight() - 5, 10, 10);
                }
                g.dispose(); super.paintComponent(original);
            }
        };
        b.setFont(new Font(Font.DIALOG, Font.BOLD, 13));
        b.setForeground(primary ? BG : INK); b.setBackground(primary ? ACCENT : CARD);
        b.setContentAreaFilled(false); b.setBorder(new EmptyBorder(11, 14, 11, 14));
        b.setFocusPainted(false); b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.getAccessibleContext().setAccessibleName(s);
        return b;
    }
    /** Track viewport width: long wrapped review text must not widen the whole body. */
    static final class ScrollBody extends JPanel implements Scrollable {
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int orientation, int direction) { return 20; }
        public int getScrollableBlockIncrement(Rectangle r, int orientation, int direction) { return Math.max(20, r.height - 20); }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }
    /** Original geometric flight-path artwork. No imported assets/font outlines. */
    static final class FlightHeader extends JPanel {
        FlightHeader() { setPreferredSize(new Dimension(700, 132)); setOpaque(false); }
        protected void paintComponent(Graphics original) {
            Graphics2D g = (Graphics2D) original.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setPaint(new GradientPaint(0, 0, new Color(27, 66, 78), getWidth(), getHeight(), CARD));
            g.fillRoundRect(0, 0, getWidth(), getHeight(), 24, 24);
            g.setColor(new Color(49, 88, 101)); g.setStroke(new BasicStroke(1));
            for (int x = 15; x < getWidth(); x += 35) g.drawLine(x, 0, x + 110, getHeight());
            g.setColor(INK); g.setFont(new Font(Font.DIALOG, Font.BOLD, 27)); g.drawString("MONOCREATE", 24, 43);
            g.setColor(ACCENT); g.setFont(new Font(Font.DIALOG, Font.PLAIN, 22)); g.drawString("AERONAUTICA", 24, 73);
            g.setColor(MUTED); g.setFont(new Font(Font.DIALOG, Font.PLAIN, 12));
            g.drawString("A little preparation. A world of possibilities.", 25, 105);
            int x = getWidth() - 117, y = 63;
            g.setColor(ACCENT); g.setStroke(new BasicStroke(2));
            g.drawOval(x - 36, y - 36, 72, 72); g.drawOval(x - 46, y - 46, 92, 92);
            g.drawLine(x - 59, y, x + 59, y); g.drawLine(x, y - 57, x, y + 57);
            g.setColor(GOLD);
            g.fillPolygon(new int[]{x - 23, x + 31, x - 9, x - 4},
                    new int[]{y - 18, y, y + 9, y - 2}, 4);
            g.dispose();
        }
    }
}
