"""python tools/test_release.py : offline checks for the uploader."""
import os
from pathlib import Path
import tempfile

import release

with tempfile.TemporaryDirectory() as folder:
    env = Path(folder) / ".env"
    env.write_text("CURSEFORGE_PROJECT_ID=1760928\nCURSEFORGE_TOKEN='abc'\n", encoding="utf-8")
    os.environ.pop("CURSEFORGE_TOKEN", None)
    release.TOKEN_FILE = env
    assert release.secret() == "abc"
    release.TOKEN_FILE = Path(folder) / "none"
    assert release.secret() == ""
assert release.PROJECT == "1901051", "never God Wand's project"
names = [path.name for _, _, path in release.targets("1.2.3")]
assert len(set(names)) == 4 and "tenrings-neoforge-26.3-1.2.3.jar" in names
assert release.changelog_html("- a **b**\n- c") == "<ul><li>a <strong>b</strong></li><li>c</li></ul>"
assert release.changelog(release.version()).startswith("- ")
print("PASS")
