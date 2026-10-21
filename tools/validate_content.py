"""Validate bundled cards, locale completeness, rights metadata, and asset checksums."""

from hashlib import sha256
from datetime import date
import json
from pathlib import Path
import sys


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "adapters" / "src" / "main" / "assets"


def fail(message: str) -> None:
    print(message, file=sys.stderr)
    raise SystemExit(1)


def main() -> None:
    content = json.loads((ASSETS / "content.json").read_text(encoding="utf-8"))
    cards = content["cards"]
    if len(cards) != 24 or len({card["id"] for card in cards}) != 24:
        fail("Content must contain exactly 24 unique cards")
    expected_deck_sizes = {"food": 8, "daily": 7, "transit": 7, "safety": 7}
    actual_decks = {deck["id"]: deck["cards"] for deck in content["decks"]}
    if {key: len(value) for key, value in actual_decks.items()} != expected_deck_sizes:
        fail("Starter deck sizes do not match the approved 8/7/7/7 contract")
    ids = {card["id"] for card in cards}
    if any(card_id not in ids for values in actual_decks.values() for card_id in values):
        fail("A deck references an unknown card")
    required = {"meaning", "breakdown", "tip", "example"}
    for card in cards:
        for locale in ("en", "ja"):
            if required - set(card.get(locale, {})):
                fail(f"{card['id']} has incomplete {locale} content")
        for asset in (card["image"], card["audio"]):
            if not (ASSETS / asset).is_file():
                fail(f"Missing asset: {asset}")
    if not content.get("rightsVersion"):
        fail("Rights metadata is required")
    try:
        expiry = date.fromisoformat(content["rightsExpiresAt"])
    except (KeyError, ValueError):
        fail("A valid rights expiry date is required")
    if expiry <= date.today():
        fail("Bundled content rights have expired")
    approval = content.get("approval", {})
    if approval.get("status") != "approved" or set(approval.get("locales", [])) != {"en", "ja"}:
        fail("English and Japanese content must be approved before publishing")
    if not approval.get("approvedBy") or not approval.get("approvedAt"):
        fail("Approval audit metadata is incomplete")
    if not {"national", "seoul", "busan", "jeju"}.issubset(content.get("supportedRegions", [])):
        fail("Required regional content metadata is missing")

    expected = {}
    for line in (ASSETS / "content-assets.sha256").read_text(encoding="ascii").splitlines():
        digest, path = line.split(maxsplit=1)
        expected[path] = digest
    referenced = {card["image"] for card in cards} | {card["audio"] for card in cards}
    if set(expected) != referenced:
        fail("Checksum manifest and referenced assets differ")
    for path, digest in expected.items():
        if sha256((ASSETS / path).read_bytes()).hexdigest() != digest:
            fail(f"Checksum mismatch: {path}")
    print("Validated 24 cards, 4 decks, en/ja approval, regional and rights metadata, and 48 assets.")


if __name__ == "__main__":
    main()
