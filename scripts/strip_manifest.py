from pathlib import Path
import xml.etree.ElementTree as ET

manifest = Path("android/app/src/main/AndroidManifest.xml")
tree = ET.parse(manifest)
root = tree.getroot()
android = "{http://schemas.android.com/apk/res/android}"

# Remove every permission declaration from the app manifest.
for node in list(root):
    if node.tag in ("uses-permission", "uses-permission-sdk-23", "uses-feature"):
        root.remove(node)

# Remove launcher entry points. Keep the activity declaration so the
# Capacitor project remains structurally valid, but no launcher can start it.
for activity in root.findall("application/activity"):
    for intent_filter in list(activity.findall("intent-filter")):
        actions = [n.get(android + "name") for n in intent_filter.findall("action")]
        categories = [n.get(android + "name") for n in intent_filter.findall("category")]
        if "android.intent.action.MAIN" in actions or "android.intent.category.LAUNCHER" in categories:
            activity.remove(intent_filter)

tree.write(manifest, encoding="utf-8", xml_declaration=True)
print("Manifest stripped: no declared permissions and no launcher intent-filter.")
