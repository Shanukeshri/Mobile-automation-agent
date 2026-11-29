#!/usr/bin/env python3
"""
Generates the 200+ sentence semantic benchmark dataset for TVA Assistant.
- 100 WhatsApp messaging sentences (whatsapp.send_message)
- 100 Amazon shopping sentences (amazon.add_product_to_cart)
- 30 Distractor/Negative sentences (YouTube, Settings, General queries)
"""

import json

whatsapp_sentences = [
    # Standard imperative
    "send hello bro to 9510014815 on whatsapp",
    "message 9510014815 hi on whatsapp",
    "send a message to mom saying dinner is ready on whatsapp",
    "tell Alex on whatsapp that I will be late by 15 mins",
    "on whatsapp send how are you doing to +919510014815",
    "text 9876543210 please call me urgently on whatsapp",
    "whatsapp 9510014815 hello bro",
    "send whatsapp message to John: where are the project keys?",
    "send msg to 9510014815 with text see you tomorrow on whatsapp",
    "send 9510014815 good morning on whatsapp",
    "can you please message 9510014815 saying let us catch up on whatsapp",
    "on wa text dad I am on my way home",
    "send hello bro on whatsapp to 9510014815",
    "send a whatsapp to 9510014815 saying hello bro",
    "open whatsapp and send I reached office safely to Sarah",
    "shoot a message on whatsapp to 9510014815 saying happy birthday",
    "ping David on whatsapp asking where is the report",
    "drop a text to mom on whatsapp that I got the grocery",
    "hit up 9510014815 on wa with message are you coming today",
    "dispatch whatsapp text to +919876543210: meeting starts in 10 minutes",
    # Casual & slang
    "ping bro on wa saying yo what is up",
    "drop a message to sister on whatsapp saying happy anniversary",
    "shoot a text to 9510014815 on whatsapp i am outside",
    "text my friend rahul on whatsapp can you lend me your notes",
    "send a wa text to uncle congrats on the promotion",
    "give a quick shout to 9510014815 on whatsapp check your email",
    "let mom know on whatsapp that i am leaving now",
    "notify boss on whatsapp i have completed the presentation",
    "tell kevin on whatsapp the tickets are booked",
    "inform 9510014815 on whatsapp flight got delayed by two hours",
    # Questions & polite phrasing
    "could you please send a whatsapp message to grandma saying we love you",
    "would you message 9510014815 on whatsapp that package arrived",
    "can you text dad on whatsapp pick up some milk on your way",
    "i want to send a whatsapp text to my manager saying i am taking sick leave",
    "please forward message to 9510014815 on whatsapp the code is 4492",
    "kindly ping priya on whatsapp that the zoom link is ready",
    "assist me to text 9510014815 on whatsapp have a great weekend",
    "i need to whatsapp doctor saying can we reschedule appointment",
    "help me send a whatsapp note to landlord rent has been transferred",
    "would you mind texting 9510014815 on whatsapp are you free tonight",
    # Contact names without numbers
    "send message to Emily on whatsapp see you at 7 pm",
    "message michael on whatsapp did you get the invoice",
    "text sophia on whatsapp call me when you are free",
    "whatsapp daniel hey man long time no see",
    "tell james on whatsapp dinner is at the Italian restaurant",
    "send whatsapp to olivia did you review the pull request",
    "text lucas on whatsapp don't forget your umbrella today",
    "message chloe on whatsapp happy new year to you and family",
    "whatsapp benjamin the parcel was delivered to reception",
    "send text to mia on whatsapp running 5 minutes late",
    # Different phone number formats
    "send hello on whatsapp to +14155552671",
    "message 09510014815 on whatsapp please approve request",
    "text +447911123456 on whatsapp safe travels",
    "whatsapp +91-9510014815 we are at the lobby",
    "send text message on whatsapp to 919510014815 are you awake",
    "message 9822012345 on whatsapp check whatsapp group",
    "send wa message to 9890012345 the meeting is postponed",
    "text 9123456789 on whatsapp thank you for your help",
    "whatsapp 9765432100 please share the location",
    "send hi to 9011223344 on whatsapp",
    # Urgent / short
    "whatsapp mom urgent call me",
    "text 9510014815 on wa sos pick up the phone",
    "send message on whatsapp to dad emergency please call back",
    "quick text to alex on whatsapp where are you",
    "whatsapp message to 9510014815 hurry up we are leaving",
    "tell priya on whatsapp call police immediately",
    "message brother on wa reach home fast",
    "send urgent whatsapp to team client has joined the call",
    "text 9510014815 on whatsapp cancel the order now",
    "whatsapp roommate open the main gate",
    # Preposition fronting / colloquial word order
    "on whatsapp message rohit the party is at 8",
    "via whatsapp send to 9510014815 here is the address",
    "through whatsapp text anita have a safe flight",
    "using whatsapp tell rahul we won the match",
    "on wa message team great work on the launch today",
    "on whatsapp write to 9510014815 see you on monday",
    "in whatsapp text ryan send me the document please",
    "on wa send a note to sunny check your inbox",
    "over whatsapp tell sam the game was cancelled",
    "on whatsapp ping tanvi let me know once you reach",
    # Typos and phonetic variations
    "whatapp 9510014815 hello bro",
    "whatsap message to mom i am coming home",
    "watsapp text to 9510014815 how are you",
    "watsap dad on my way",
    "send msg on whastapp to david dinner ready",
    "msg 9876543210 on whatspp call me",
    "text on whatapp to sister congratulations",
    "send whatsap to boss report sent",
    "whatsappp 9510014815 good night",
    "send mesage on whatsapp to john see you soon",
    # Complex sentence structures & indirect formulations
    "can you open my whatsapp and type a message to 9510014815 saying good luck for exams",
    "i would like you to notify my mom on whatsapp that i am staying over at friend's place",
    "please make sure you send a whatsapp greeting to aunt for her birthday",
    "could you shoot over a quick message on whatsapp to 9510014815 saying thanks a lot",
    "i want whatsapp to open and send a text to rohit saying we need to talk tomorrow",
    "do me a favor and text 9510014815 on whatsapp confirming our reservation",
    "kindly send a reminder on whatsapp to dentist confirming my 3pm slot",
    "be so kind as to message 9510014815 on whatsapp i am waiting at the cafe",
    "send a quick whatsapp update to my colleague that the server is back online",
    "let 9510014815 know via whatsapp that i have received the payment successfully"
]

amazon_sentences = [
    # Standard imperative
    "add black running shoes to my amazon cart",
    "add trousers to cart on amazon",
    "add a phone charger to cart",
    "put organic green tea into my amazon cart",
    "open amazon and add wireless noise cancelling headphones to cart",
    "buy running shoes on amazon",
    "search for water bottle on amazon and put it in cart",
    "amazon add sony wh-1000xm5 to cart",
    "on amazon find mechanical keyboard and add to cart",
    "i want protein powder added to my amazon cart",
    "order phone case from amazon",
    "please put a pair of cotton socks in my amazon cart",
    "open amazon find shoes and add to cart it",
    "add usb c charging cable to amazon cart",
    "put yoga mat in cart on amazon",
    "add stainless steel water bottle to my cart",
    "buy dental floss on amazon",
    "order whey protein isolate from amazon",
    "add coffee beans 1kg to amazon cart",
    "add wireless gaming mouse to my amazon cart",
    # Basket / bag synonyms
    "toss black running shoes into my amazon basket",
    "put wireless earbuds into my amazon shopping bag",
    "drop a phone case in amazon basket",
    "stick organic almonds into amazon cart",
    "place garlic powder in my amazon cart",
    "chuck some AA batteries into my amazon cart",
    "throw olive oil 1 liter in amazon basket",
    "push laundry detergent to amazon cart",
    "slide paper towels into amazon shopping cart",
    "tuck electric toothbrush in amazon basket",
    # Buy / purchase imperatives
    "purchase air fryer on amazon",
    "buy macbook air m3 sleeve on amazon",
    "order hdmi cable 2 meter from amazon",
    "purchase gaming keyboard on amazon",
    "buy kitchen knife set via amazon",
    "order resistance bands from amazon",
    "purchase instant pot pressure cooker on amazon",
    "buy sunscreen spf 50 on amazon",
    "order cat food pack of 12 from amazon",
    "buy led desk lamp on amazon",
    # Search and add compound phrases
    "search for running shoes on amazon and add to cart",
    "find wireless mouse on amazon and put in cart",
    "look up bluetooth speaker on amazon and add to cart",
    "search for winter jacket on amazon and put it in cart",
    "find ergonomic office chair on amazon and add to cart",
    "look for dark roast coffee on amazon and add to cart",
    "search for gym duffle bag on amazon and put in cart",
    "find hiking boots on amazon and add to cart",
    "look up power bank 20000mah on amazon and add to cart",
    "search for screen protector on amazon and add to cart",
    # Direct "Amazon add ..." prefix
    "amazon add airpods pro case to cart",
    "amazon put almond milk in cart",
    "amazon buy cast iron skillet",
    "amazon order ceramic coffee mug",
    "amazon add multivitamin tablets to cart",
    "amazon put microfiber cleaning cloths in cart",
    "amazon add thermal water flask to cart",
    "amazon order smart light bulb",
    "amazon buy badminton racket set",
    "amazon add foam roller to cart",
    # Polite & indirect requests
    "can you please add whey protein to my amazon cart",
    "could you put dark chocolate in my amazon cart",
    "i would like to buy running shoes on amazon",
    "please help me order a laptop stand from amazon",
    "would you mind adding green tea bags to amazon cart",
    "kindly put a pack of ballpoint pens into my amazon cart",
    "i want to purchase a wireless charger on amazon",
    "could you find and add olive oil to my amazon cart",
    "can you order some dog treats from amazon",
    "i need to add a car phone mount to amazon cart",
    # Varied product categories
    "add harry potter box set to amazon cart",
    "put atomic habits book into my amazon cart",
    "order vitamin d3 capsules from amazon",
    "add whey isolate chocolate flavor to amazon cart",
    "buy camping tent 4 person on amazon",
    "put bicycle helmet in my amazon cart",
    "order acoustic guitar strings from amazon",
    "add scented candles pack of 4 to amazon cart",
    "buy beard grooming kit on amazon",
    "add non-stick frying pan to my amazon cart",
    # Typos and abbreviations
    "amazn add shoes to cart",
    "add t-shirt to amzon basket",
    "put shooes in amzn cart",
    "order phne charger from amazon",
    "add runing shoes to amazon cart",
    "buy water botle on amazon",
    "put wireless ear buds in amazone cart",
    "amazone order cotton bedsheet",
    "add protien powder to amzn cart",
    "add keybord to amazon cart",
    # Preposition fronting & natural variations
    "on amazon add black sunglasses to cart",
    "in amazon put protein shaker bottle in cart",
    "from amazon order dry cat food",
    "on amazon buy wireless mechanical keyboard",
    "to my amazon cart add a pack of sticky notes",
    "into amazon cart put organic honey",
    "on amazon shopping app add running shoes to cart",
    "in my amazon basket add electric kettle",
    "on amazon please put kitchen paper rolls in cart",
    "from amazon get me a pair of noise cancelling headphones",
    # Multi-item / descriptive queries
    "add oversized hoodie black color to amazon cart",
    "put men formal leather belt in amazon cart",
    "order silicone spatula set of 3 from amazon",
    "add magnetic car phone holder to amazon cart",
    "buy deep conditioning hair mask on amazon",
    "put 65w gan fast charger in amazon cart",
    "order 1tb portable ssd from amazon",
    "add stainless steel kitchen scissors to amazon cart",
    "buy ergonomic wrist rest for keyboard on amazon",
    "put waterproof mattress protector in amazon cart"
]

negative_sentences = [
    # YouTube video search
    "search lofi hip hop on youtube",
    "open youtube and play coldplay yellow",
    "find python programming tutorials on yt",
    "on youtube search interstellar soundtrack",
    "play hans zimmer live on youtube",
    "watch funny cat videos on youtube",
    "open youtube and search tech reviews",
    "stream lo-fi chill beats on yt",
    "search how to bake sourdough bread on youtube",
    "play latest news highlights on youtube",
    # Settings & system controls
    "turn on wifi in settings",
    "disable bluetooth on my phone",
    "increase screen brightness to maximum",
    "open display settings",
    "turn off mobile data",
    "mute all media volume",
    "toggle airplane mode on",
    "open battery settings and check battery health",
    "turn on dark mode in system settings",
    "set an alarm for 7 am tomorrow morning",
    # General queries & chat
    "what is the capital of Australia",
    "how far is the moon from the earth",
    "calculate 25 percent of 480",
    "what is the weather like in New York today",
    "tell me an interesting scientific fact",
    "translate good morning to French",
    "who won the world cup in 2022",
    "convert 100 US dollars to Euros",
    "how many calories in an avocado",
    "what time is sunset today"
]

amazon_sentences = amazon_sentences[:100]

print(f"Total WhatsApp sentences: {len(whatsapp_sentences)}")
print(f"Total Amazon sentences:   {len(amazon_sentences)}")
print(f"Total Negative sentences: {len(negative_sentences)}")

assert len(whatsapp_sentences) == 100, f"Expected 100 WhatsApp sentences, got {len(whatsapp_sentences)}"
assert len(amazon_sentences) == 100, f"Expected 100 Amazon sentences, got {len(amazon_sentences)}"
assert len(negative_sentences) >= 30, f"Expected >=30 Negative sentences, got {len(negative_sentences)}"

dataset = {
    "metadata": {
        "version": "1.0.0",
        "name": "TVA Assistant Semantic Intent Generalization Dataset",
        "description": "230 labeled benchmark sentences for calibrating and optimizing semantic similarity thresholds.",
        "counts": {
            "whatsapp": len(whatsapp_sentences),
            "amazon": len(amazon_sentences),
            "negative": len(negative_sentences),
            "total": len(whatsapp_sentences) + len(amazon_sentences) + len(negative_sentences)
        }
    },
    "whatsapp_samples": [
        {"input": s, "expectedIntent": "whatsapp.send_message", "packageName": "com.whatsapp"}
        for s in whatsapp_sentences
    ],
    "amazon_samples": [
        {"input": s, "expectedIntent": "amazon.add_product_to_cart", "packageName": "com.amazon.mShop.android.shopping"}
        for s in amazon_sentences
    ],
    "negative_samples": [
        {"input": s, "expectedIntent": "other", "packageName": "other"}
        for s in negative_sentences
    ]
}

with open("data/semantic_benchmark_dataset.json", "w", encoding="utf-8") as f:
    json.dump(dataset, f, indent=2)

print("Successfully written data/semantic_benchmark_dataset.json!")
