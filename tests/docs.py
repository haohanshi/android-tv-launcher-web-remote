"""Check that both setup guides use identical commands and valid local links."""
import re
from pathlib import Path

root = Path(__file__).resolve().parents[1]
blocks = []
for name in ("README.md", "README.zh-CN.md"):
    text = (root / name).read_text(encoding="utf-8")
    commands = re.findall(r"```bash\n(.*?)```", text, re.S)
    assert len(commands) == 14, name
    blocks.append(commands)
    for link in re.findall(r"\]\(([^)]+)\)", text):
        if link.startswith("#"):
            assert f'id="{link[1:]}"' in text, link
        elif not link.startswith("https://"):
            assert (root / link).exists(), link
assert blocks[0] == blocks[1], "Setup commands differ between translations"
print("PASS  bilingual examples and local links")
