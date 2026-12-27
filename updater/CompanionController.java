/* Original Materie work with AI assistance, 2026-12-05. MIT; see LICENSE.
 * UI-independent client controller. No transport, Prism hook or default platform adapter.
 */
package dev.materie.monocreate.setup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.Executor;

public final class CompanionController {
    public static final String PREFERENCES = ".mca/companion/preferences.mca";
    public enum Phase { READY, CHECKING, VERIFYING, OFFER, PREVIEWING, CONSENT, APPLYING, CONTINUE, CLOSED }
    /** No persistent consent. UI must return this exact preview token to confirm. */
    public record Preview(String token, ReleaseTarget.Identity target, String version, String action,
            String plan, List<ConfigPolicy.Delta> requiredKeys, Set<String> operations,
            Set<String> affectedFiles, String tool, String minecraft, String neoforge, String javaMinimum) {
        public Preview {
            requiredKeys = List.copyOf(requiredKeys); operations = Set.copyOf(operations);
            affectedFiles = Set.copyOf(affectedFiles);
        }
    }
    public record View(Phase phase, boolean checkingEnabled, boolean play, boolean install,
            boolean update, boolean notNow, ReleaseTarget.Identity installed, String installedVersion,
            ReleaseTarget.Identity offered, String offeredVersion, Preview preview, String message,
            ToolMaintenance.Outcome outcome, InstallState.Observation observation,
            InstallState.LocalChanges localChanges) {}
    @FunctionalInterface public interface Discovery {
        /** Trusted channel adapter supplies one digest-anchored offer, or null if no candidate. */
        ReleaseTarget.Offer latest() throws Exception;
    }
    @FunctionalInterface public interface Preparation {
        /** Read-only shared backend preview; infer start/context from observed installation. */
        InstallState.Prepared prepare(Path root, ReleaseTarget.CompleteTarget target) throws Exception;
    }
    /** Trusted integration boundary, not target-selected code. Production uses Backend below. */
    public interface Driver {
        InstallState.Observation observe(Path root);
        default InstallState.LocalChanges localChanges(Path root) { return ToolMaintenance.localChanges(root); }
        ReleaseTarget.CompleteTarget resolve(ReleaseTarget.Offer offer) throws Exception;
        InstallState.Prepared prepare(Path root, ReleaseTarget.CompleteTarget target) throws Exception;
        ToolMaintenance.Outcome apply(Path root, InstallState.Accepted accepted, boolean stopped);
    }
    /** One parent/child integration, using 03/04/06/07 without a second installer. */
    public static final class Backend implements Driver {
        private final ReleaseTarget.Capabilities caps;
        private final ReleaseTarget.Source source;
        private final Preparation preparation;
        private final Path java;
        private final Duration timeout;
        public Backend(ReleaseTarget.Capabilities caps, ReleaseTarget.Source source,
                Preparation preparation, Path java, Duration timeout) {
            this.caps = Objects.requireNonNull(caps); this.source = Objects.requireNonNull(source);
            this.preparation = Objects.requireNonNull(preparation); this.java = Objects.requireNonNull(java);
            this.timeout = Objects.requireNonNull(timeout);
        }
        public InstallState.Observation observe(Path root) { return ToolMaintenance.observe(root); }
        public ReleaseTarget.CompleteTarget resolve(ReleaseTarget.Offer offer) throws Exception {
            return ReleaseTarget.resolve(offer, ReleaseTarget.CLIENT, caps, source);
        }
        public InstallState.Prepared prepare(Path root, ReleaseTarget.CompleteTarget target) throws Exception {
            return preparation.prepare(root, target);
        }
        public ToolMaintenance.Outcome apply(Path root, InstallState.Accepted accepted, boolean stopped) {
            return ToolMaintenance.launch(root, ToolMaintenance.Mode.ACCEPTED_UPDATE,
                    () -> new ToolMaintenance.Approved(accepted, source, caps, java, timeout, stopped));
        }
        /** Trusted versioned entry dispatches maintenance-child here, then exits the JVM.
         * No request-selected source/adapter/Java, and no fabricated platform success. */
        public void child(Path request) throws Exception {
            ToolMaintenance.child(request, caps, source, (root, target, binding) -> prepare(root, target));
        }
    }

    private final Path root;
    private final Discovery discovery;
    private final Driver driver;
    private final Executor worker;
    private InstallState.Observation state;
    private boolean enabled = true, started;
    private long generation;
    private Phase phase = Phase.READY;
    // Discovery is informational only; it is not a verified/installable target.
    private ReleaseTarget.Offer discovered;
    private ReleaseTarget.CompleteTarget offered;
    private InstallState.Prepared prepared;
    private Preview preview;
    private String message = "";
    private ToolMaintenance.Outcome outcome;
    private InstallState.LocalChanges localChanges, launchConsent;
    private void observe() {
        state = driver.observe(root);
        localChanges = state.play() ? null : driver.localChanges(root);
    }

    /** Executor must be an asynchronous worker, not the UI event thread.
     * UI polls view() or schedules its own repaint; no callbacks under this monitor. */
    public CompanionController(Path root, Discovery discovery, Driver driver, Executor worker) throws IOException {
        this.root = root.toRealPath(); this.discovery = Objects.requireNonNull(discovery);
        this.driver = Objects.requireNonNull(driver); this.worker = Objects.requireNonNull(worker);
        observe();
        if (state.installed() != null && !state.installed().role().equals(ReleaseTarget.CLIENT))
            throw new IOException("Companion requires the client-integrated role");
        try {
            Path p = PracticalUpdate.path(this.root, PREFERENCES);
            if (Files.exists(p)) {
                if (Files.size(p) > 128) throw new IOException("Preference size limit");
                var values = ReleaseTarget.parse(Files.readAllBytes(p), "MCA-COMPANION-1");
                if (!values.keySet().equals(Set.of("checking"))
                        || !Set.of("true", "false").contains(values.get("checking")))
                    throw new IOException("Invalid checking preference");
                enabled = Boolean.parseBoolean(values.get("checking"));
            }
        } catch (IOException e) {
            enabled = false;
            message = "Checking preference unreadable; checking off for this launch. " + e.getMessage();
        }
    }
    private boolean terminal() { return phase == Phase.CLOSED || phase == Phase.CONTINUE; }
    private boolean busy() { return phase == Phase.APPLYING; }
    private void clear() { discovered = null; offered = null; prepared = null; preview = null; }
    private boolean current(long token) { return generation == token && !terminal(); }
    private boolean playable() { return state.play() && !busy() && !terminal(); }
    private boolean installable() {
        return state.status() == InstallState.Status.EMPTY && !busy() && !terminal();
    }
    public synchronized View view() {
        var identity = state.installed();
        return new View(phase, enabled, playable(), installable(),
                offered != null && playable() && phase == Phase.OFFER,
                offered != null && playable() && phase == Phase.OFFER, identity,
                state.status() == InstallState.Status.EMPTY ? "Not installed"
                        : state.status() == InstallState.Status.UNKNOWN ? "Installation could not be verified"
                        : identity == null ? "Installation incomplete" : identity.release(),
                offered == null ? null : offered.identity(),
                offered == null ? discovered == null ? null : discovered.release()
                        : offered.identity().release(), preview,
                !state.play() && state.status() != InstallState.Status.EMPTY
                        ? state.reason() + (message.isBlank() ? "" : "; " + message) : message,
                outcome, state, !busy() && !terminal() ? localChanges : null);
    }
    public synchronized void start() {
        if (started || terminal()) return;
        started = true;
        if (enabled) check(false);
    }
    /** Disable disregards even an uninterruptible late result. No queued work can mutate. */
    public synchronized void checking(boolean value) {
        if (terminal() || busy()) return;
        enabled = value; generation++; clear(); phase = Phase.READY; message = "";
        try {
            Path p = PracticalUpdate.path(root, PREFERENCES);
            Files.createDirectories(p.getParent());
            Path temp = PracticalUpdate.path(root, ".mca/companion/preference-" + UUID.randomUUID() + ".part");
            Files.writeString(temp, "MCA-COMPANION-1\nchecking=" + value + "\n", StandardCharsets.US_ASCII,
                    StandardOpenOption.CREATE_NEW);
            Files.move(temp, p, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            message = "Checking changed for this launch but could not be saved: " + e.getMessage();
        }
        if (value) check(false);
    }
    /** Explicit retry, not a browser/pinning API. Off means no automatic request. */
    public synchronized void check() {
        if (enabled && !terminal() && !busy()) check(false);
    }
    private void submit(long token, Runnable job) {
        try { worker.execute(job); }
        catch (RuntimeException e) { fail(token, "Worker unavailable: " + e.getMessage()); }
    }
    private synchronized void fail(long token, String why) {
        if (!current(token)) return;
        clear(); observe(); phase = Phase.READY; message = why;
    }
    private void check(boolean installAfter) {
        long token = ++generation;
        clear(); phase = Phase.CHECKING;
        // Keep an unsaved-preference diagnostic; discovery failure is a concise UI status.
        submit(token, () -> {
            try {
                synchronized (this) { if (!current(token)) return; }
                var offer = discovery.latest(); // Resolve moving discovery ONCE.
                synchronized (this) {
                    if (!current(token)) return;
                    if (offer != null) {
                        discovered = offer;
                        phase = Phase.VERIFYING;
                    }
                }
                var target = offer == null ? null : driver.resolve(offer);
                synchronized (this) {
                    if (!current(token)) return;
                    observe();
                    if (target != null && !target.identity().role().equals(ReleaseTarget.CLIENT))
                        throw new IOException("Wrong target role");
                    if (target != null && state.installed() != null)
                        ReleaseTarget.verifyContinuity(state.installed(), offer);
                    if (target == null || target.identity().equals(state.installed())) {
                        discovered = null;
                        phase = Phase.READY;
                        if (installAfter) message = "No install target available; retry checking.";
                        return;
                    }
                    offered = target; phase = Phase.OFFER;
                    if (installAfter) preview();
                }
            } catch (Exception e) {
                fail(token, "Update check unavailable: " + e.getMessage());
            }
        });
    }
    /** Opens a read-only exact-target preview. This is NOT install/update consent.
     * Fresh Install with checks off explicitly requests discovery, without enabling startup checks. */
    public synchronized void preview() {
        if (terminal() || busy() || phase == Phase.PREVIEWING) return;
        observe();
        if (!state.play() && state.status() != InstallState.Status.EMPTY) {
            generation++; clear(); phase = Phase.READY; message = state.reason(); return;
        }
        if (offered == null) {
            if (state.status() == InstallState.Status.EMPTY) check(true);
            return;
        }
        long token = ++generation;
        var target = offered;
        prepared = null; preview = null; phase = Phase.PREVIEWING;
        submit(token, () -> {
            try {
                synchronized (this) { if (!current(token)) return; }
                var plan = driver.prepare(root, target);
                synchronized (this) {
                    if (!current(token)) return;
                    if (!plan.root().equals(root) || !plan.target().identity().equals(target.identity()))
                        throw new IOException("Preview root/target differs from offer");
                    prepared = plan;
                    preview = new Preview(UUID.randomUUID().toString(), target.identity(),
                            target.envelope().value("display"), plan.action(), plan.digest(),
                            plan.policy().deltas(), target.envelope().operations(target.identity().role()),
                            plan.affected(), ToolMaintenance.toolName(target), target.metadata().get("minecraft"),
                            target.metadata().get("neoforge"), target.metadata().get("java-min"));
                    phase = Phase.CONSENT; message = "";
                }
            } catch (Exception e) { fail(token, "Cannot preview target: " + e.getMessage()); }
        });
    }
    /** Cancel the review dialog without accepting, changing checking or rechecking latest. */
    public synchronized void dismissPreview() {
        if (phase != Phase.CONSENT && phase != Phase.PREVIEWING) return;
        generation++; prepared = null; preview = null;
        phase = offered == null ? Phase.READY : Phase.OFFER; message = "";
    }
    /** Exact preview token + explicit confirmation, never checkbox/Play/old acceptance.
     * Backend revalidates baseline and frozen target; failures require a NEW preview/token. */
    public synchronized void consent(String token, boolean stopped) throws IOException {
        if (phase != Phase.CONSENT || preview == null || !preview.token().equals(token) || !stopped)
            throw new IOException("Review the current exact-target preview and confirm stopped processes");
        var accepted = prepared.accept("companion-" + UUID.randomUUID());
        var target = offered.identity();
        long operation = ++generation;
        // Consume consent, but keep the accepted target visible throughout installation.
        discovered = null; prepared = null; preview = null;
        phase = Phase.APPLYING; message = "Installing accepted target"; outcome = null;
        submit(operation, () -> {
            synchronized (this) { if (!current(operation)) return; }
            ToolMaintenance.Outcome result;
            try { result = driver.apply(root, accepted, true); }
            catch (RuntimeException e) { fail(operation, "Installation failed: " + e.getMessage()); return; }
            synchronized (this) {
                if (!current(operation)) return; // Close never continues launch, even after a commit.
                outcome = result; observe();
                if (result.completed() && result.play() && state.play()
                        && state.status() == InstallState.Status.COMPLETE && target.equals(state.installed())) {
                    generation++; phase = Phase.CONTINUE; message = "Accepted installation verified";
                } else {
                    clear(); phase = Phase.READY; message = result.reason();
                }
            }
        });
    }
    /** Play/Not now re-observe the guarded local state and never prepare/apply policy or tools. */
    public synchronized boolean play() { return play(false); }
    public synchronized boolean notNow() {
        if (phase != Phase.OFFER || offered == null) return false;
        return play(true);
    }
    private boolean play(boolean postpone) {
        if (terminal() || busy()) return false;
        observe();
        if (!state.play()) { message = state.reason(); return false; }
        generation++; clear(); phase = Phase.CONTINUE;
        message = postpone ? "Launch unchanged; check again next enabled launch" : "Launch verified installed pack";
        return true;
    }
    /** Explicit warning confirmation only; never normal Play/Not now or saved consent.
     * Bind to the exact files shown by the warning and re-read before continuing. */
    public synchronized boolean launchAnyway(String digest) {
        if (terminal() || busy()) return false;
        observe();
        if (localChanges == null || !localChanges.digest().equals(digest)) {
            message = "Files or recovery state changed; review the current warning again";
            return false;
        }
        launchConsent = localChanges;
        generation++; clear(); phase = Phase.CONTINUE;
        message = "Launching locally modified files without updating or repairing";
        return true;
    }
    public synchronized InstallState.LocalChanges launchConsent() { return launchConsent; }
    /** Cancels launch, invalidates reads/queued work. A running accepted backend may finish;
     * it remains bounded by maintenance timeout and cannot request continuation here. */
    public synchronized void close() {
        generation++; clear(); phase = Phase.CLOSED; message = "Launch cancelled";
    }
}
