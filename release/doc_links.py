"""Offline Markdown link checks for source and assembled player documentation."""
import argparse
from pathlib import Path
import posixpath
import re
from urllib.parse import unquote, urlsplit

ROOT = Path(__file__).resolve().parents[1]
PROJECT = "https://github.com/Materie/monocreate-aeronautica/blob/main/"


def anchors(text):
    result, counts = set(), {}
    for heading in re.findall(r"^#{1,6}\s+(.+?)\s*#*\s*$", text, re.M):
        slug = re.sub(r"[^\w\- ]", "", heading.lower()).replace(" ", "-")
        count = counts.get(slug, 0)
        counts[slug] = count + 1
        result.add(slug + (f"-{count}" if count else ""))
    return result


def check(files, repository=None):
    """Check inline Markdown local links/anchors; never fetch remote URLs.

    Explicit project-main links are checked against repository source when supplied.
    Code fences and inline code are excluded; generated inventory URLs stay links.
    """
    errors = []
    for name, raw in files.items():
        if not name.endswith(".md"):
            continue
        text = raw.decode("utf-8")
        text = re.sub(r"^```[^\n]*\n.*?^```\s*$", "", text, flags=re.M | re.S)
        text = re.sub(r"`[^`\n]+`", "", text)
        for href in re.findall(r"!?\[[^\]\n]*\]\(([^)\s]+)\)", text):
            href = href.strip("<>")
            target_files = files
            if href.startswith(PROJECT) and repository is not None:
                href, target_files = href[len(PROJECT):], repository
                base = ""
            else:
                base = posixpath.dirname(name)
            url = urlsplit(href)
            if url.scheme or url.netloc:
                continue
            target = posixpath.normpath(posixpath.join(base, unquote(url.path))) if url.path else name
            if target not in target_files:
                errors.append(f"{name}: missing target {href}")
            elif url.fragment and target.endswith(".md"):
                if unquote(url.fragment) not in anchors(target_files[target].decode("utf-8")):
                    errors.append(f"{name}: missing anchor {href}")
    if errors:
        raise ValueError("\n".join(errors))


def source_files(root=ROOT):
    # Public Markdown and linked data/source files. Local aids/ignored artifacts
    # are not an alternate source of link targets.
    import subprocess
    names = subprocess.check_output(
        ["git", "ls-files", "--cached", "--others", "--exclude-standard", "-z"],
        cwd=root).decode().split("\0")
    return {n: (root / n).read_bytes() for n in set(names) - {""} if (root / n).is_file()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.parse_args()
    files = source_files()
    check(files, files)
    print("PASS: offline Markdown targets/anchors (remote availability not checked)")


if __name__ == "__main__":
    main()
