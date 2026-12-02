from pathlib import Path
import xml.etree.ElementTree as ET

manifest = Path("android/app/src/main/AndroidManifest.xml")
if not manifest.is_file():
    raise SystemExit(f"Android manifest not found: {manifest}")

ANDROID_NS = "http://schemas.android.com/apk/res/android"
TOOLS_NS = "http://schemas.android.com/tools"

# Preserve Android's declared XML namespace prefix when serializing.
ET.register_namespace("android", ANDROID_NS)
ET.register_namespace("tools", TOOLS_NS)

tree = ET.parse(manifest)
root = tree.getroot()
android = f"{{{ANDROID_NS}}}"

# Remove all top-level permission and feature declarations from the app manifest.
blocked_tags = {
    "uses-permission",
    "uses-permission-sdk-23",
    "uses-permission-sdk-m",
    "permission",
    "permission-group",
    "permission-tree",
    "uses-feature",
}
for node in list(root):
    if node.tag in blocked_tags:
        root.remove(node)

# Keep the Capacitor activity in the package, but remove every launcher entry
# so Android does not display an app-drawer/home-screen icon for 8PT8.
application = root.find("application")
if application is not None:
    for component in list(application):
        if component.tag not in {"activity", "activity-alias"}:
            continue
        for intent_filter in list(component.findall("intent-filter")):
            actions = {
                item.get(android + "name")
                for item in intent_filter.findall("action")
            }
            categories = {
                item.get(android + "name")
                for item in intent_filter.findall("category")
            }
            if (
                "android.intent.action.MAIN" in actions
                or "android.intent.category.LAUNCHER" in categories
            ):
                component.remove(intent_filter)

# Write atomically, then parse the result again to guarantee valid XML.
temporary = manifest.with_suffix(".xml.tmp")
tree.write(temporary, encoding="utf-8", xml_declaration=True)
ET.parse(temporary)
temporary.replace(manifest)

print("Manifest XML validated.")
print("Declared app permissions removed.")
print("Launcher intent filters removed.")
