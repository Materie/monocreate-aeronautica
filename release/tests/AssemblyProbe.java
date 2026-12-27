/* Original MIT qualification fixture. Real generated topology and bundled bytes;
 * external payloads explicitly replaced by original tiny non-executable fixtures.
 * No downloads, installer/game execution or live installation.
 */
package dev.materie.monocreate.setup;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static dev.materie.monocreate.setup.SafetyProbe.*;

public final class AssemblyProbe {
    public static void main(String[] args) throws Exception {
        Path candidate = Path.of(args[0]).toRealPath();
        byte[] originalEnvelope = Files.readAllBytes(candidate.resolve("envelope.mca"));
        byte[] originalDescriptor = Files.readAllBytes(candidate.resolve("target.mca"));
        var envelope = new TreeMap<>(ReleaseTarget.parse(originalEnvelope, "MCA-ENVELOPE-1"));
        var descriptor = new TreeMap<>(ReleaseTarget.parse(originalDescriptor, "MCA-TARGET-1"));
        String release = envelope.get("release");
        Map<String, byte[]> external = new TreeMap<>();
        for (String key : new ArrayList<>(descriptor.keySet())) if (key.startsWith("asset.")) {
            String[] row = descriptor.get(key).split("\\|", -1);
            if (!row[5].equals("release")) {
                byte[] fixture = bytes("Original task-08 synthetic payload: " + key + "\n");
                external.put(row[0], fixture);
                row[1] = ReleaseTarget.sha256(fixture);
                row[4] = Integer.toString(fixture.length);
                descriptor.put(key, String.join("|", row));
            }
        }
        require(external.size() == 462, "Reviewed new external-row inventory");
        byte[] syntheticDescriptor = BackendProbe.wire("MCA-TARGET-1", descriptor);
        envelope.put("descriptor-sha256", ReleaseTarget.sha256(syntheticDescriptor));
        byte[] syntheticEnvelope = BackendProbe.wire("MCA-ENVELOPE-1", envelope);
        for (boolean synthetic : List.of(false, true)) {
            byte[] selectedEnvelope = synthetic ? syntheticEnvelope : originalEnvelope;
            ReleaseTarget.Source source = new ReleaseTarget.Source() {
                public byte[] read(String fixed, String name) throws IOException {
                    require(fixed.equals(release), "No moving-channel reads");
                    if (name.equals("envelope.mca")) return selectedEnvelope.clone();
                    if (name.equals("target.mca"))
                        return (synthetic ? syntheticDescriptor : originalDescriptor).clone();
                    return Files.readAllBytes(candidate.resolve(name));
                }
                public InputStream openAsset(String fixed, ReleaseTarget.Asset asset) throws IOException {
                    if (asset.locator().equals("release"))
                        return new ByteArrayInputStream(read(fixed, asset.path()));
                    if (!synthetic) throw new IOException("Unavailable official payload (deliberate fixture)");
                    return new ByteArrayInputStream(external.get(asset.path()));
                }
            };
            var offer = new ReleaseTarget.Offer("stable", release, ReleaseTarget.sha256(selectedEnvelope));
            for (String role : List.of(ReleaseTarget.CLIENT, ReleaseTarget.SERVER)) {
                var caps = role.equals(ReleaseTarget.CLIENT)
                    ? PrismOnboarding.capabilities() : ServerEntry.capabilities();
                if (!synthetic) {
                    refuses("Unavailable official payload", () -> ReleaseTarget.resolve(offer, role, caps, source));
                    continue;
                }
                var target = ReleaseTarget.resolve(offer, role, caps, source);
                var starts = new TreeSet<>(List.of(envelope.get("starts").split(",")));
                var expected = new TreeSet<>(BackendProbe.STARTS.keySet());
                expected.addAll(Set.of("empty", "same-target"));
                require(starts.equals(expected), "Exact supported-start inventory for generated release");
                target.supportsStart("empty", "-");
                target.supportsStart("same-target", target.identity().descriptorHash());
                for (var start : BackendProbe.STARTS.entrySet()) {
                    require(start.getValue().equals(envelope.get("start." + start.getKey())), "Exact start pin");
                    target.supportsStart(start.getKey(), start.getValue());
                    refuses("starting-state identity mismatch",
                        () -> target.supportsStart(start.getKey(), "0".repeat(64)));
                }
                refuses("unsupported starting state", () -> target.supportsStart("unsupported", "0".repeat(64)));
            }
        }
        System.out.println("PASS generated both-role topology/bundled bytes with 462 explicitly synthetic external payloads, "
            + "all exact predecessor admissions and mismatch refusals; real missing external inputs fail closed. "
            + "NOT full official-payload resolution or installation.");
    }
}
