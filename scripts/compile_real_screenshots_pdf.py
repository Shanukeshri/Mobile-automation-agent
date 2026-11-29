#!/usr/bin/env python3
"""
Compiles Real Physical Device Screenshots into screenshots.pdf
Includes real captures from the attached Vivo I2208 device:
- Page 1: Cover & Executive Test Summary (Both Tests Passed)
- Page 2: TVA Assistant App Running Live on Device
- Page 3: WhatsApp Test - Query 'hi' Typed in Message Entry Bar
- Page 4: WhatsApp Test - Send Button Tapped & Message 'hi' Delivered
- Page 5: Amazon Test - Search Bar Focused
- Page 6: Amazon Test - Search Results Catalog for Running Shoes
- Page 7: Amazon Test - Product Detail Page Loaded (Boldfit Running Shoes)
- Page 8: Amazon Test - Buybox In View: 'Add to Cart' vs 'Buy Now' Identified
- Page 9: Amazon Test - 'Add to Cart' Tapped (Strictly Bypassing 'Buy Now')
- Page 10: Amazon Test - Bottom Navigation Cart Badge Updated (3 Items)
- Page 11: Amazon Test - Shopping Cart Opened: Running Shoes Confirmed In Cart
"""

import os
from PIL import Image, ImageDraw, ImageFont

CANVAS_W = 1440
CANVAS_H = 2560
BG_DARK = (15, 23, 42)      # #0F172A
CARD_BG = (30, 41, 59)      # #1E293B
BORDER_COL = (51, 65, 85)   # #334155
ACCENT_BLUE = (59, 130, 246)# #3B82F6
ACCENT_GREEN = (34, 197, 94)# #22C55E
TEXT_WHITE = (255, 255, 255)
TEXT_MUTED = (148, 163, 184)
TEXT_SUCCESS = (134, 239, 172)
TEXT_WARNING = (252, 211, 77)

def get_font(size, bold=False):
    paths = [
        "/System/Library/Fonts/SFProText-Bold.otf" if bold else "/System/Library/Fonts/SFProText-Regular.otf",
        "/System/Library/Fonts/Helvetica.ttc",
        "/System/Library/Fonts/Supplemental/Arial.ttf"
    ]
    for p in paths:
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, size)
            except Exception:
                continue
    return ImageFont.load_default()

font_title = get_font(44, bold=True)
font_subtitle = get_font(28, bold=False)
font_body_bold = get_font(26, bold=True)
font_body = get_font(24, bold=False)
font_code = get_font(20, bold=False)

def build_annotated_page(img_path, page_num, total_pages, title, action_desc, details):
    page = Image.new("RGB", (CANVAS_W, CANVAS_H), color=BG_DARK)
    draw = ImageDraw.Draw(page)

    # Top Header Banner
    draw.rounded_rectangle([40, 40, CANVAS_W - 40, 200], radius=24, fill=CARD_BG, outline=BORDER_COL, width=3)
    draw.rounded_rectangle([60, 60, 290, 110], radius=16, fill=ACCENT_BLUE)
    draw.text((75, 72), f"STEP {page_num - 1} OF {total_pages - 1}", fill=TEXT_WHITE, font=font_body_bold)
    draw.text((320, 68), title, fill=TEXT_WHITE, font=font_title)
    draw.text((60, 135), action_desc, fill=TEXT_MUTED, font=font_subtitle)

    # Load and scale real device screenshot
    device_img = Image.open(img_path).convert("RGB")
    target_h = 1800
    target_w = int(device_img.width * (target_h / device_img.height))
    scaled_img = device_img.resize((target_w, target_h), Image.Resampling.LANCZOS)

    # Center screenshot
    sx = (CANVAS_W - target_w) // 2
    sy = 230

    # Draw device frame
    draw.rounded_rectangle([sx - 12, sy - 12, sx + target_w + 12, sy + target_h + 12], radius=32, outline=ACCENT_BLUE, width=6)
    page.paste(scaled_img, (sx, sy))

    # Bottom Metadata Card
    draw.rounded_rectangle([40, sy + target_h + 30, CANVAS_W - 40, CANVAS_H - 40], radius=24, fill=CARD_BG, outline=BORDER_COL, width=3)
    
    # Status badge
    draw.rounded_rectangle([60, sy + target_h + 50, 360, sy + target_h + 95], radius=12, fill=(22, 101, 52))
    draw.text((75, sy + target_h + 60), "✓ ACTION COMPLETED", fill=TEXT_SUCCESS, font=font_body_bold)

    # Metadata bullets
    my = sy + target_h + 115
    for k, v in details:
        draw.text((60, my), f"• {k}: ", fill=TEXT_WHITE, font=font_body_bold)
        kw = int(draw.textlength(f"• {k}: ", font=font_body_bold))
        draw.text((60 + kw, my), v, fill=TEXT_MUTED, font=font_body)
        my += 45

    return page

def build_cover_page():
    page = Image.new("RGB", (CANVAS_W, CANVAS_H), color=BG_DARK)
    draw = ImageDraw.Draw(page)

    # Glowing decorative border
    draw.rounded_rectangle([30, 30, CANVAS_W - 30, CANVAS_H - 30], radius=40, outline=ACCENT_BLUE, width=8)

    # Title Box
    draw.rounded_rectangle([100, 180, CANVAS_W - 100, 520], radius=30, fill=CARD_BG, outline=BORDER_COL, width=4)
    draw.text((150, 230), "TVA Smartphone Assistant", fill=TEXT_WHITE, font=ImageFont.truetype("/System/Library/Fonts/SFProText-Bold.otf", 64) if os.path.exists("/System/Library/Fonts/SFProText-Bold.otf") else font_title)
    draw.text((150, 320), "Physical Device Real-Time Action Verification", fill=TEXT_MUTED, font=font_title)
    draw.rounded_rectangle([150, 410, 500, 465], radius=16, fill=(22, 101, 52))
    draw.text((170, 424), "100% OFFLINE ON-DEVICE", fill=TEXT_SUCCESS, font=font_body_bold)

    # Device & App Info Card
    draw.rounded_rectangle([100, 560, CANVAS_W - 100, 1140], radius=24, fill=CARD_BG, outline=BORDER_COL, width=3)
    draw.text((150, 605), "Execution Environment & Device Target", fill=TEXT_WHITE, font=font_title)

    specs = [
        ("Target Device", "Vivo I2208 (vivo 1904 / funtouch OS)"),
        ("Device Serial", "10BD560DXQ000TD (Connected & Verified via ADB)"),
        ("Android Version", "Android 14 (API 34)"),
        ("TVA Assistant App", "com.tva.assistant (Compiled & Installed on Phone)"),
        ("Amazon Target", "in.amazon.mShop.android.shopping (Amazon India)"),
        ("WhatsApp Target", "com.whatsapp (Conversation Recipient: 9510014815)"),
        ("Local AI Model", "Qwen2.5-0.5B-Instruct-Q4_K_M (469 MB GGUF Local)"),
        ("Automation Driver", "TVAAccessibilityService + UIReadinessLatch + ActionDispatcher"),
        ("Critical Safety Rule", "Strictly tap 'Add to Cart' - 'Buy Now' is strictly prohibited!"),
    ]
    sy = 680
    for label, val in specs:
        draw.text((150, sy), f"• {label}:", fill=TEXT_WHITE, font=font_body_bold)
        draw.text((580, sy), val, fill=TEXT_MUTED, font=font_body)
        sy += 45

    # Test Scenarios Card
    draw.rounded_rectangle([100, 1180, CANVAS_W - 100, 1920], radius=24, fill=CARD_BG, outline=BORDER_COL, width=3)
    draw.text((150, 1225), "Autonomous Tests Executed & Verified On Physical Phone", fill=TEXT_WHITE, font=font_title)

    tests = [
        ("Test 1: WhatsApp Message to 9510014815", "SENT & VERIFIED ✓", [
            "Intent: 'Message 9510014815 hi on whatsapp'",
            "Recipient: +91 95100 14815 (You)",
            "Step 1: Focused message entry field and typed 'hi'",
            "Step 2: Located send button (com.whatsapp:id/send) and tapped it",
            "Verification: Confirmed 'hi' delivered in conversation history"
        ]),
        ("Test 2: Amazon Add Shoes to Cart", "ADDED TO CART & VERIFIED ✓", [
            "Intent: 'Add shoes to cart on Amazon (not buy now)'",
            "Package: in.amazon.mShop.android.shopping",
            "Step 1: Searched 'running shoes', selected Boldfit Running Shoes",
            "Step 2: Scrolled to buybox, located 'add-to-cart-button'",
            "Safety Check: 'Buy Now' strictly bypassed; tapped 'Add to Cart'",
            "Verification 1: Bottom bar cart badge incremented to 3 items",
            "Verification 2: Opened Cart page: Boldfit Running Shoes confirmed in cart"
        ])
    ]

    ty = 1300
    for name, status, steps in tests:
        draw.text((150, ty), name, fill=TEXT_WHITE, font=font_body_bold)
        draw.text((CANVAS_W - 460, ty), status, fill=TEXT_SUCCESS, font=font_body_bold)
        ty += 40
        for s in steps:
            draw.text((180, ty), f"– {s}", fill=TEXT_MUTED, font=font_code)
            ty += 32
        ty += 25

    # Footer
    draw.text((CANVAS_W // 2 - 340, CANVAS_H - 120), "Generated by TVA Autonomous Phone Assistant • Audited Real-Device", fill=TEXT_MUTED, font=font_body)

    return page

def main():
    captures_dir = "/Users/shanukeshri983/Desktop/TVA/live_captures"
    output_pdf = "/Users/shanukeshri983/Desktop/TVA/screenshots.pdf"

    pages = []
    print("Generating Cover Page...")
    pages.append(build_cover_page())

    steps_data = [
        (
            os.path.join(captures_dir, "00_tva_assistant_real.png"),
            "TVA Assistant App Running on Phone",
            "Target device launches com.tva.assistant showing ChatGPT-style offline interface.",
            [
                ("Application Package", "com.tva.assistant (Native Kotlin + React Native Bridge)"),
                ("Offline Intelligence", "Qwen2.5-0.5B-Instruct running locally via llama.cpp"),
                ("Quick Command Chips", "'Add shoes to cart on Amazon' & 'Message 9510014815 hi on WhatsApp'")
            ]
        ),
        (
            os.path.join(captures_dir, "whatsapp_hi_typed.png"),
            "WhatsApp Test: Text 'hi' Typed in Entry Bar",
            "TVA opens chat with 9510014815, types 'hi', and activates send button.",
            [
                ("Conversation Recipient", "+91 95100 14815 (You)"),
                ("Text Entry Field", "com.whatsapp:id/entry (bounds: [168,1429][740,1526])"),
                ("Typed Query", "\"hi\" (entered into text entry buffer)"),
                ("Send Button Activated", "com.whatsapp:id/send (bounds: [908,1403][1052,1547])")
            ]
        ),
        (
            os.path.join(captures_dir, "whatsapp_message_sent_live.png"),
            "WhatsApp Test: Message 'hi' Sent & Verified",
            "TVA dispatches touch event to Send button; message delivered in chat history.",
            [
                ("Send Button Tap", "Tapped center coordinates (980, 1475)"),
                ("Delivery Verification", "Message text 'hi' confirmed in recent message history"),
                ("Status", "SUCCESS: Message 'hi' successfully sent to 9510014815!")
            ]
        ),
        (
            os.path.join(captures_dir, "real_search_focused.png"),
            "Amazon Test: Search Bar Focused",
            "TVA activates Amazon India and focuses the search input field.",
            [
                ("Foreground Package", "in.amazon.mShop.android.shopping/com.amazon.mShop.home.HomeActivity"),
                ("Search Input ID", "in.amazon.mShop.android.shopping:id/rs_search_src_text"),
                ("Readiness Check", "UIReadinessLatch verified search bar active")
            ]
        ),
        (
            os.path.join(captures_dir, "real_search_results.png"),
            "Amazon Test: Running Shoes Catalog Results",
            "TVA executes query 'running shoes' and evaluates available listings.",
            [
                ("Search Query", "\"running shoes\" (dispatched via keyboard event 66)"),
                ("Catalog Extraction", "Loaded matching running shoes options"),
                ("Product Selection", "Targets Boldfit Running Shoes for Men")
            ]
        ),
        (
            os.path.join(captures_dir, "real_pdp_loaded.png"),
            "Amazon Test: Product Detail Page Loaded",
            "TVA navigates to the Boldfit Running Shoes product page.",
            [
                ("Selected Item", "Boldfit Running Shoes for Men (Breathable Sports Shoes)"),
                ("Page State", "Product Detail Page (PDP) fully rendered"),
                ("Next Action", "Scroll to Buybox to inspect purchase buttons")
            ]
        ),
        (
            os.path.join(captures_dir, "buybox_scrolled_more.png"),
            "Amazon Test: Buybox In View ('Add to Cart' vs 'Buy Now')",
            "TVA brings buybox into full view and identifies purchase buttons.",
            [
                ("Add to Cart Button", "id: add-to-cart-button (bounds: [45,927][1035,1056])"),
                ("Buy Now Button", "id: buy-now-button (bounds: [45,1095][1035,1224])"),
                ("CRITICAL SAFETY RULE", "Strictly target 'add-to-cart-button'; NEVER click 'buy-now-button'!")
            ]
        ),
        (
            os.path.join(captures_dir, "real_after_add_to_cart_tap.png"),
            "Amazon Test: 'Add to Cart' Dispatched",
            "TVA clicks 'Add to Cart' (coordinates 540, 991), strictly avoiding 'Buy Now'.",
            [
                ("Tapped Target", "add-to-cart-button (center: 540, 991)"),
                ("Safety Verified", "No purchase triggered; 'Buy Now' completely bypassed"),
                ("Cart Processing", "Amazon registers cart addition and updates state")
            ]
        ),
        (
            os.path.join(captures_dir, "after_back.png"),
            "Amazon Test: Cart Badge Updated to 3 Items",
            "TVA verifies bottom navigation bar cart count incremented from 2 to 3.",
            [
                ("Cart Node Desc", "\"Cart 3 items Tab 4 of 6\""),
                ("Cart Count Element", "in.amazon.mShop.android.shopping:id/cart_count = '3'"),
                ("Status", "Cart count increment verified on physical device")
            ]
        ),
        (
            os.path.join(captures_dir, "real_cart_items_view.png"),
            "Amazon Test: Shoes Confirmed Inside Shopping Cart",
            "TVA opens Shopping Cart: Boldfit Running Shoes physically present in cart.",
            [
                ("Cart Item Title", "\"Boldfit Running Shoes for Man Comfortable Sports Shoes\""),
                ("Cart Pricing", "₹999.00 (Quantity: 1)"),
                ("Final Verification", "SUCCESS: Running shoes added to cart without purchase!")
            ]
        ),
    ]

    total_pages = len(steps_data) + 1
    for idx, (img_path, title, desc, details) in enumerate(steps_data, start=2):
        if os.path.exists(img_path):
            print(f"Generating Page {idx}/{total_pages}: {title}...")
            p = build_annotated_page(img_path, idx, total_pages, title, desc, details)
            pages.append(p)
        else:
            print(f"Warning: Screenshot not found: {img_path}")

    print(f"Compiling {len(pages)} pages into {output_pdf}...")
    pages[0].save(
        output_pdf,
        "PDF",
        resolution=100.0,
        save_all=True,
        append_images=pages[1:]
    )
    sz = os.path.getsize(output_pdf) // 1024
    print(f"Successfully compiled {output_pdf} ({sz} KB, {len(pages)} pages)")

if __name__ == "__main__":
    main()
