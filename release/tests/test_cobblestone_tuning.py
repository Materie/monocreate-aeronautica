"""Bind the actual policy to the reviewed rate, role and single-key scope."""
import base64
from pathlib import Path
import sys
import tomllib
import unittest

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "release"))
import cobblestone_tuning


class CobblestoneTuningTest(unittest.TestCase):
    def test_shared_single_key_policy(self):
        policy = (ROOT / "pack/selected-policy.mca").read_bytes()
        self.assertEqual(policy.count(cobblestone_tuning.POLICY_ADDITION), 1)
        rules = [
            line.split("=", 1)[1].split("|")
            for line in policy.decode().splitlines()
            if line.startswith("file.")
            and line.split("=", 1)[1].split("|")[2] == cobblestone_tuning.PATH
        ]
        self.assertEqual(len(rules), 1)
        role, mode, path, fmt, desired, retired, known = rules[0]
        self.assertEqual((role, mode, path, fmt, retired, known),
                         ("shared", "mixed", "config/createcobblestone-common.toml",
                          "toml", "-", "-"))
        settings = base64.urlsafe_b64decode(desired + "=" * (-len(desired) % 4))
        self.assertEqual(tomllib.loads(settings.decode()),
                         {"common": {"outputPerSecondPerRpm": 0.03}})


if __name__ == "__main__":
    unittest.main()
