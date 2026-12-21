package com.dontsaybojio.reisje.testing

/** Seventeen stations copied from the live NS `/v2/stations` response (2026-12-20), fields trimmed. */
const val STATIONS_FIXTURE = """
{"payload":[{"code":"ZD","namen":{"lang":"Zaandam","middel":"Zaandam","kort":"Zaandam"},"land":"NL","lat":52.4388885498047,"lng":4.81361103057861,"synoniemen":[],"stationType":"KNOOPPUNT_INTERCITY_STATION"},
{"code":"ZDK","namen":{"lang":"Zaandam Kogerveld","middel":"Kogerveld","kort":"Kogerveld"},"land":"NL","lat":52.4566650390625,"lng":4.82027769088745,"synoniemen":[],"stationType":"STOPTREIN_STATION"},
{"code":"KZ","namen":{"lang":"Koog aan de Zaan","middel":"Koog a.d. Zaan","kort":"Koog Zaan"},"land":"NL","lat":52.458610534668,"lng":4.80555534362793,"synoniemen":[],"stationType":"STOPTREIN_STATION"},
{"code":"ASD","namen":{"lang":"Amsterdam Centraal","middel":"Amsterdam C.","kort":"Amsterdm C"},"land":"NL","lat":52.3788871765137,"lng":4.90027761459351,"synoniemen":["Amsterdam CS","Amsterdam"],"stationType":"MEGA_STATION"},
{"code":"ASDZ","namen":{"lang":"Amsterdam Zuid","middel":"Amsterdam Zuid","kort":"Amsterdm Z"},"land":"NL","lat":52.338889,"lng":4.872356,"synoniemen":[],"stationType":"INTERCITY_STATION"},
{"code":"ASS","namen":{"lang":"Amsterdam Sloterdijk","middel":"Sloterdijk","kort":"Sloterdijk"},"land":"NL","lat":52.3888893127441,"lng":4.83777761459351,"synoniemen":[],"stationType":"KNOOPPUNT_INTERCITY_STATION"},
{"code":"ASA","namen":{"lang":"Amsterdam Amstel","middel":"Amstel","kort":"Amstel"},"land":"NL","lat":52.3466682434082,"lng":4.91777801513672,"synoniemen":[],"stationType":"INTERCITY_STATION"},
{"code":"SHL","namen":{"lang":"Schiphol Airport","middel":"Schiphol Airport","kort":"Schiphol","festive":"Schiphol Airport ✈"},"land":"NL","lat":52.3094444274902,"lng":4.76194429397583,"synoniemen":["Amsterdam Airport"],"stationType":"MEGA_STATION"},
{"code":"HT","namen":{"lang":"'s-Hertogenbosch","middel":"'s-Hertogenbosch","kort":"Den Bosch"},"land":"NL","lat":51.69048,"lng":5.29362,"synoniemen":["Den Bosch","Hertogenbosch ('s)"],"stationType":"KNOOPPUNT_INTERCITY_STATION"},
{"code":"GVC","namen":{"lang":"Den Haag Centraal","middel":"Den Haag C.","kort":"Den Haag C"},"land":"NL","lat":52.0802764892578,"lng":4.32499980926514,"synoniemen":["Den Haag CS","Den Haag","'s-Gravenhage"],"stationType":"MEGA_STATION"},
{"code":"UT","namen":{"lang":"Utrecht Centraal","middel":"Utrecht C.","kort":"Utrecht C"},"land":"NL","lat":52.0888900756836,"lng":5.11027765274048,"synoniemen":["Utrecht CS","Utrecht"],"stationType":"MEGA_STATION"},
{"code":"HLM","namen":{"lang":"Haarlem","middel":"Haarlem","kort":"Haarlem"},"land":"NL","lat":52.3877792358398,"lng":4.63833332061768,"synoniemen":[],"stationType":"KNOOPPUNT_INTERCITY_STATION"},
{"code":"BHV","namen":{"lang":"Bilthoven","middel":"Bilthoven","kort":"Bilthoven"},"land":"NL","lat":52.1300010681152,"lng":5.20388889312744,"synoniemen":[],"stationType":"STOPTREIN_STATION"},
{"code":"BRUSN","namen":{"lang":"Brussel-Noord","middel":"Brussel-Noord","kort":"Brussel-N"},"land":"B","lat":50.859658,"lng":4.360854,"synoniemen":[],"stationType":"KNOOPPUNT_INTERCITY_STATION"},
{"code":"KOLN","namen":{"lang":"Köln Hbf","middel":"Köln Hbf","kort":"Köln Hbf"},"land":"D","lat":50.9432158,"lng":6.9589214,"synoniemen":["Koln","Koln Hbf","Keulen"],"stationType":"MEGA_STATION"},
{"code":"LUIK","namen":{"lang":"Liège-Guillemins","middel":"Liège-Guillemins","kort":"Liège-G."},"land":"B","lat":50.62436,"lng":5.56648,"synoniemen":["Luik","Liege-Guilemins"],"stationType":"KNOOPPUNT_INTERCITY_STATION"},
{"code":"AMF","namen":{"lang":"Amersfoort Centraal","middel":"Amersfoort C.","kort":"Amersfrt C"},"land":"NL","lat":52.1538887023926,"lng":5.37055540084839,"synoniemen":["Amersfoort CS","Amersfoort"],"stationType":"KNOOPPUNT_INTERCITY_STATION"}]}
"""
