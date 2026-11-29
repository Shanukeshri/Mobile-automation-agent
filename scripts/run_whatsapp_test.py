#!/usr/bin/env python3
"""
TVA Real Device Automation:
1. Waits for keyguard unlock if needed
2. Automates WhatsApp message 'hi' to 9510014815
3. Captures real device screenshots
4. Launches TVA Assistant and captures UI
"""

import os
import sys
import time
import subprocess
import xml.etree.ElementTree as ET

ADB = "/Users/shanukeshri983/Library/Android/sdk/platform-tools/adb"
CAPTURES_DIR = "/Users/shanukeshri983/Desktop/TVA/live_captures"
os.makedirs(CAPTURES_DIR, exist_ok=True)

def run_adb(args):
    cmd = [ADB] + args
    res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    return res.stdout.strip()

def is_keyguard_showing():
    out = run_adb(["shell", "dumpsys", "window"])
    return "isKeyguardShowing=true" in out

def capture_screen(filename):
    filepath = os.path.join(CAPTURES_DIR, filename)
    with open(filepath, "wb") as f:
        subprocess.run([ADB, "exec-out", "screencap", "-p"], stdout=f)
    print(f"Captured {filename}: {os.path.getsize(filepath)} bytes", flush=True)
    return filepath

def dump_ui():
    run_adb(["shell", "uiautomator", "dump", "/sdcard/dump.xml"])
    return run_adb(["shell", "cat", "/sdcard/dump.xml"])

def find_node(xml_str, **kwargs):
    try:
        root = ET.fromstring(xml_str)
        for node in root.iter("node"):
            matched = True
            for k, v in kwargs.items():
                attr = node.attrib.get(k, "")
                if v.lower() not in attr.lower():
                    matched = False
                    break
            if matched:
                b = node.attrib.get("bounds", "")
                parts = b.replace("][", ",").replace("[", "").replace("]", "").split(",")
                l, t, r, bot = map(int, parts)
                return ((l + r) // 2, (t + bot) // 2), node.attrib
    except Exception as e:
        print("XML Parse error:", e)
    return None, None

def run():
    print("--- Checking Device State ---", flush=True)
    if is_keyguard_showing():
        print("DEVICE_LOCKED: Phone is currently locked with pattern.", flush=True)
        return False

    print("--- Executing WhatsApp Test ---", flush=True)
    # Open WhatsApp chat with 9510014815 and prefill 'hi'
    intent_url = "https://api.whatsapp.com/send?phone=919510014815&text=hi"
    run_adb(["shell", "am", "start", "-a", "android.intent.action.VIEW", "-d", intent_url, "-p", "com.whatsapp"])
    time.sleep(3.0)

    # Capture compose state
    capture_screen("03_whatsapp_chat_opened.png")

    # Find and tap send button
    ui = dump_ui()
    coords, attrs = find_node(ui, **{"content-desc": "Send"})
    if not coords:
        coords, attrs = find_node(ui, **{"resource-id": "send"})

    if coords:
        print(f"Found send button at {coords}: {attrs}", flush=True)
        run_adb(["shell", "input", "tap", str(coords[0]), str(coords[1])])
    else:
        print("Using fallback tap for send button at [1000, 2270] / ENTER keyevent 66", flush=True)
        run_adb(["shell", "input", "tap", "990", "2280"])
        time.sleep(0.5)
        run_adb(["shell", "input", "keyevent", "66"])

    time.sleep(2.0)
    capture_screen("04_whatsapp_message_sent.png")

    print("--- Executing TVA Assistant App Interface Check ---", flush=True)
    run_adb(["shell", "am", "start", "-n", "com.tva.assistant/.MainActivity"])
    time.sleep(2.0)
    capture_screen("00_tva_assistant_home.png")

    print("--- All Actions Executed Successfully ---", flush=True)
    return True

if __name__ == "__main__":
    success = run()
    sys.exit(0 if success else 1)
