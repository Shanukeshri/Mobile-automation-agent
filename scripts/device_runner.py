#!/usr/bin/env python3
"""
TVA Real Device Automation & Live Debugging Engine
Connects directly to attached Android device via ADB.
Provides live step-by-step logging, UI hierarchy inspection, screenshot capture,
and executes the 2 requested real-device tests:
1. Amazon India: Search shoes and add to cart
2. WhatsApp: Send "hi" to 9510014815
"""

import os
import sys
import time
import subprocess
import xml.etree.ElementTree as ET
from PIL import Image

ADB_PATH = "/Users/shanukeshri983/Library/Android/sdk/platform-tools/adb"
OUTPUT_DIR = "/Users/shanukeshri983/Desktop/TVA/live_captures"

os.makedirs(OUTPUT_DIR, exist_ok=True)

class DeviceDebugger:
    def __init__(self, adb_path=ADB_PATH):
        self.adb = adb_path
        self.step_counter = 0
        self.captured_images = []

    def log(self, level, message):
        timestamp = time.strftime("%H:%M:%S")
        print(f"[{timestamp}] [{level}] {message}", flush=True)

    def run_cmd(self, args):
        cmd = [self.adb] + args
        res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
        return res.stdout.strip()

    def get_foreground_app(self):
        output = self.run_cmd(["shell", "dumpsys", "window", "windows"])
        for line in output.splitlines():
            if "mCurrentFocus" in line:
                return line.strip()
        return "Unknown"

    def take_screenshot(self, label="step"):
        self.step_counter += 1
        filename = f"{self.step_counter:02d}_{label}.png"
        filepath = os.path.join(OUTPUT_DIR, filename)
        with open(filepath, "wb") as f:
            subprocess.run([self.adb, "exec-out", "screencap", "-p"], stdout=f)
        self.log("SCREENSHOT", f"Captured: {filename} ({os.path.getsize(filepath) // 1024} KB)")
        self.captured_images.append((filepath, label))
        return filepath

    def dump_hierarchy(self):
        self.run_cmd(["shell", "uiautomator", "dump", "/data/local/tmp/uidump.xml"])
        xml_content = self.run_cmd(["shell", "cat", "/data/local/tmp/uidump.xml"])
        return xml_content

    def find_node(self, xml_content, **criteria):
        """
        Finds a node in UIAutomator XML by resource-id, text, content-desc, or class.
        Criteria supports: res_id, text_contains, desc_contains, clickable.
        """
        try:
            root = ET.fromstring(xml_content)
        except Exception as e:
            self.log("ERROR", f"Failed to parse UI XML: {e}")
            return None

        for node in root.iter("node"):
            res_id = node.attrib.get("resource-id", "")
            text = node.attrib.get("text", "")
            desc = node.attrib.get("content-desc", "")
            clickable = node.attrib.get("clickable", "false") == "true"
            bounds = node.attrib.get("bounds", "")

            match = True
            if "res_id" in criteria and criteria["res_id"] not in res_id:
                match = False
            if "text_contains" in criteria and criteria["text_contains"].lower() not in text.lower():
                match = False
            if "desc_contains" in criteria and criteria["desc_contains"].lower() not in desc.lower():
                match = False
            if "clickable" in criteria and criteria["clickable"] != clickable:
                match = False

            if match:
                # Parse bounds "[left,top][right,bottom]"
                try:
                    parts = bounds.replace("][", ",").replace("[", "").replace("]", "").split(",")
                    left, top, right, bottom = map(int, parts)
                    cx = (left + right) // 2
                    cy = (top + bottom) // 2
                    return {
                        "resource_id": res_id,
                        "text": text,
                        "desc": desc,
                        "bounds": (left, top, right, bottom),
                        "center": (cx, cy)
                    }
                except Exception:
                    pass
        return None

    def find_all_nodes(self, xml_content, **criteria):
        matches = []
        try:
            root = ET.fromstring(xml_content)
        except Exception:
            return matches

        for node in root.iter("node"):
            res_id = node.attrib.get("resource-id", "")
            text = node.attrib.get("text", "")
            desc = node.attrib.get("content-desc", "")
            bounds = node.attrib.get("bounds", "")

            match = True
            if "res_id" in criteria and criteria["res_id"] not in res_id:
                match = False
            if "text_contains" in criteria and criteria["text_contains"].lower() not in text.lower():
                match = False
            if "desc_contains" in criteria and criteria["desc_contains"].lower() not in desc.lower():
                match = False

            if match and bounds:
                try:
                    parts = bounds.replace("][", ",").replace("[", "").replace("]", "").split(",")
                    left, top, right, bottom = map(int, parts)
                    cx = (left + right) // 2
                    cy = (top + bottom) // 2
                    matches.append({
                        "resource_id": res_id,
                        "text": text,
                        "desc": desc,
                        "center": (cx, cy)
                    })
                except Exception:
                    pass
        return matches

    def tap(self, x, y, note=""):
        self.log("ACTION", f"Tap at ({x}, {y}) {note}")
        self.run_cmd(["shell", "input", "tap", str(x), str(y)])
        time.sleep(1.0)

    def type_text(self, text, note=""):
        self.log("ACTION", f"Type text: \"{text}\" {note}")
        # Use adb shell input text (escape spaces with %s)
        escaped = text.replace(" ", "%s")
        self.run_cmd(["shell", "input", "text", escaped])
        time.sleep(1.0)

    def press_key(self, keycode_name_or_num):
        self.log("ACTION", f"Press key: {keycode_name_or_num}")
        self.run_cmd(["shell", "input", "keyevent", str(keycode_name_or_num)])
        time.sleep(1.0)

    def scroll_down(self):
        self.log("ACTION", "Scroll down")
        self.run_cmd(["shell", "input", "swipe", "540", "1500", "540", "600", "300"])
        time.sleep(1.2)

    def check_and_dismiss_popups(self, xml_content):
        """
        Screen Normalizer: checks for common Amazon / system dialogs like 'Not now', 'Skip', 'Allow', 'Close'
        """
        dismiss_terms = ["not now", "skip", "dismiss", "cancel", "close", "while using the app", "allow", "remind me later"]
        for term in dismiss_terms:
            node = self.find_node(xml_content, text_contains=term) or self.find_node(xml_content, desc_contains=term)
            if node:
                self.log("NORMALIZE", f"Found dismissible overlay: '{term}' at {node['center']}")
                self.tap(node["center"][0], node["center"][1], note=f"Dismiss '{term}'")
                time.sleep(1.5)
                return True
        return False

# Export singleton
debugger = DeviceDebugger()
