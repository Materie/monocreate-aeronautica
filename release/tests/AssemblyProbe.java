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
        var qol = Map.of(
            "https://cdn.modrinth.com/data/1bokaNcj/versions/irjR7dHk/xaerominimap-neoforge-1.21.1-26.6.0.jar",
            "d3398221b2262abfe2d394b588122e5b3fd2e4d8c4bf66a5fd357352fcf51b2e|2186351",
            "https://cdn.modrinth.com/data/NcUtCpym/versions/SnQ4SoDe/xaeroworldmap-neoforge-1.21.1-1.47.0.jar",
            "6a42b6f01bd96b496e5fcc07d4541bad1a699d9ec8ad58ad40d5dcfe23a7d4c7|1427078",
            "https://cdn.modrinth.com/data/BOHUKqOz/versions/uhiOElAu/mezz_config_gui-1.21.1-neoforge-mc1.21.1-0.5.5.jar",
            "a8811c08b4283be65b9623d66776a45064ff7b5213295d5e3a31f1f3453b140f|741784");
        Set<String> foundQol = new HashSet<>();
        var bothRolePins = Map.of(
            "https://cdn.modrinth.com/data/ZTwCjE7O/versions/8SJdnoXS/linearbearing-1.3.5.jar",
            "29563cdb52a82ac7d8b3aca823cd47a15c443e06314df06ca1a635ae9e91a253|203626",
            "https://cdn.modrinth.com/data/xLxyRluH/versions/MQ6XuOMQ/linearbearingsfix-1.0.3.jar",
            "04afaaaf62951fc4cccfbb4468572fea2a876a6b5e872a6c60545d171fb21976|28688",
            "https://cdn.modrinth.com/data/uCdwusMi/versions/tEprc6zx/DistantHorizons-3.5.0-1.21.1-fabric-neoforge.jar",
            "527a083f9b5e4a1c80409321ac05274fff4c47a0cd30e33ffb9172d9481e0a81|30336220",
            "https://cdn.modrinth.com/data/kJXRtOkZ/versions/Ck0YB8pj/ae2utility-1.8.1.jar",
            "e54bc2c2093502115d2bc0e72a2100c75a4fa9789e83a97336e643a32a36acca|718720");
        String clientSort = "https://cdn.modrinth.com/data/K0AkAin6/versions/2c4hM8Ut/clientsort-neoforge-3.89.2+1.21.1.jar";
        Set<String> foundBoth = new HashSet<>();
        boolean foundSort = false;
        for (String key : new ArrayList<>(descriptor.keySet())) if (key.startsWith("asset.")) {
            String[] row = descriptor.get(key).split("\\|", -1);
            if (!row[5].equals("release")) {
                if (qol.containsKey(row[5])) {
                    require(row[2].equals("payload") && row[3].equals(ReleaseTarget.CLIENT)
                        && qol.get(row[5]).equals(row[1] + "|" + row[4]) && foundQol.add(row[5]),
                        "Exact client-only QoL payload pin and membership");
                }
                if (bothRolePins.containsKey(row[5])) {
                    require(row[2].equals("payload")
                        && Set.of(ReleaseTarget.CLIENT, ReleaseTarget.SERVER).contains(row[3])
                        && bothRolePins.get(row[5]).equals(row[1] + "|" + row[4])
                        && foundBoth.add(row[3] + "|" + row[5]), "Exact both-role dependency pins");
                }
                if (row[5].equals(clientSort)) {
                    require(!foundSort && row[2].equals("payload") && row[3].equals(ReleaseTarget.CLIENT)
                        && row[1].equals("de14d1671e25b5446b7a9cd17f3693202ddb78351675d166e2723cbeef7c27e7")
                        && row[4].equals("353091"), "Exact client-only ClientSort pin");
                    foundSort = true;
                }
                byte[] fixture = bytes("Original task-08 synthetic payload: " + key + "\n");
                external.put(row[0], fixture);
                row[1] = ReleaseTarget.sha256(fixture);
                row[4] = Integer.toString(fixture.length);
                descriptor.put(key, String.join("|", row));
            }
        }
        require(foundQol.equals(qol.keySet()), "All three reviewed QoL additions present");
        require(foundSort && foundBoth.size() == bothRolePins.size() * 2,
            "All reviewed dependency additions and DH replacement present in exact roles");
        require(external.size() == 462 + 3 + 1 + 4 + 2,
            "Baseline plus maps/GUI, ClientSort, both-role bearings and AE2 Utility; DH replaces two rows");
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
                var expectedPins = new TreeMap<>(BackendProbe.STARTS);
                if (!release.equals("v1.2.7")) expectedPins.put("v1.2.7", BackendProbe.V127);
                if (!Set.of("v1.2.7", "v1.2.8").contains(release))
                    expectedPins.put("v1.2.8", BackendProbe.V128);
                if (!Set.of("v1.2.7", "v1.2.8", "v1.2.9").contains(release))
                    expectedPins.put("v1.2.9", BackendProbe.V129);
                var expected = new TreeSet<>(expectedPins.keySet());
                expected.addAll(Set.of("empty", "same-target"));
                require(starts.equals(expected), "Exact supported-start inventory for generated release");
                target.supportsStart("empty", "-");
                target.supportsStart("same-target", target.identity().descriptorHash());
                for (var start : expectedPins.entrySet()) {
                    require(start.getValue().equals(envelope.get("start." + start.getKey())), "Exact start pin");
                    target.supportsStart(start.getKey(), start.getValue());
                    refuses("starting-state identity mismatch",
                        () -> target.supportsStart(start.getKey(), "0".repeat(64)));
                }
                refuses("unsupported starting state", () -> target.supportsStart("unsupported", "0".repeat(64)));
            }
        }
        System.out.println("PASS generated both-role topology/bundled bytes with 472 explicitly synthetic external payloads, "
            + "all exact predecessor admissions and mismatch refusals; real missing external inputs fail closed. "
            + "NOT full official-payload resolution or installation.");
    }
}
