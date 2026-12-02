package com.abdo.livetv;

import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

/* Fallback schedule: ESPN public soccer scoreboard (English data, arabized for major teams/leagues). */
public class Espn implements Matches.Src {
    static final Map<String, String> TEAMS = new HashMap<>();
    static String nk(String s) { return java.text.Normalizer.normalize(s == null ? "" : s, java.text.Normalizer.Form.NFD).replaceAll("[^A-Za-z0-9]", "").toLowerCase(Locale.ROOT); }
    static void t(String en, String ar) { TEAMS.put(nk(en), ar); }
    static {
        t("arsenal","أرسنال"); t("chelsea","تشيلسي"); t("liverpool","ليفربول"); t("manchester city","مانشستر سيتي");
        t("manchester united","مانشستر يونايتد"); t("tottenham hotspur","توتنهام"); t("tottenham","توتنهام");
        t("newcastle united","نيوكاسل"); t("aston villa","أستون فيلا"); t("brighton & hove albion","برايتون"); t("brighton","برايتون");
        t("west ham united","وست هام"); t("everton","إيفرتون"); t("brentford","برينتفورد"); t("fulham","فولهام");
        t("crystal palace","كريستال بالاس"); t("wolverhampton wanderers","ولفرهامبتون"); t("wolves","ولفرهامبتون");
        t("nottingham forest","نوتنغهام فورست"); t("bournemouth","بورنموث"); t("afc bournemouth","بورنموث");
        t("leicester city","ليستر سيتي"); t("ipswich town","إيبسويتش"); t("southampton","ساوثهامبتون");
        t("leeds united","ليدز يونايتد"); t("sunderland","سندرلاند"); t("burnley","بيرنلي");
        t("real madrid","ريال مدريد"); t("barcelona","برشلونة"); t("atletico madrid","أتلتيكو مدريد"); t("atlético madrid","أتلتيكو مدريد");
        t("sevilla","إشبيلية"); t("valencia","فالنسيا"); t("villarreal","فياريال"); t("real sociedad","ريال سوسيداد");
        t("real betis","ريال بيتيس"); t("athletic club","أتلتيك بلباو"); t("athletic bilbao","أتلتيك بلباو"); t("girona","جيرونا");
        t("inter milan","إنتر ميلان"); t("inter","إنتر ميلان"); t("ac milan","ميلان"); t("milan","ميلان"); t("juventus","يوفنتوس");
        t("napoli","نابولي"); t("as roma","روما"); t("roma","روما"); t("lazio","لاتسيو"); t("atalanta","أتالانتا");
        t("fiorentina","فيورنتينا"); t("torino","تورينو"); t("bologna","بولونيا");
        t("bayern munich","بايرن ميونخ"); t("borussia dortmund","بوروسيا دورتموند"); t("dortmund","بوروسيا دورتموند");
        t("bayer leverkusen","باير ليفركوزن"); t("rb leipzig","لايبزيغ"); t("eintracht frankfurt","آينتراخت فرانكفورت");
        t("paris saint-germain","باريس سان جيرمان"); t("psg","باريس سان جيرمان"); t("marseille","مارسيليا"); t("olympique marseille","مارسيليا");
        t("lyon","ليون"); t("olympique lyon","ليون"); t("monaco","موناكو"); t("as monaco","موناكو"); t("lille","ليل");
        t("al ahly","الأهلي"); t("zamalek","الزمالك"); t("pyramids","بيراميدز"); t("pyramids fc","بيراميدز");
        t("ismaily","الإسماعيلي"); t("al masry","المصري"); t("al ittihad alexandria","الاتحاد السكندري"); t("smouha","سموحة");
        t("enppi","إنبي"); t("ceramica cleopatra","سيراميكا كليوباترا"); t("zed fc","زد"); t("zed","زد"); t("pharco","فاركو");
        t("national bank of egypt","البنك الأهلي"); t("talaea el gaish","طلائع الجيش"); t("modern sport","مودرن سبورت");
        t("petrojet","بتروجيت"); t("ghazl el mahalla","غزل المحلة"); t("wadi degla","وادي دجلة"); t("el gouna","الجونة");
        t("al mokawloon","المقاولون العرب"); t("arab contractors","المقاولون العرب"); t("haras el hodoud","حرس الحدود");
        t("al-hilal","الهلال"); t("al hilal","الهلال"); t("al-nassr","النصر"); t("al nassr","النصر"); t("al-ahli","الأهلي السعودي");
        t("al-ittihad","الاتحاد"); t("al shabab","الشباب"); t("al taawoun","التعاون"); t("al ettifaq","الاتفاق"); t("al fayha","الفيحاء");
        t("egypt","مصر"); t("saudi arabia","السعودية"); t("morocco","المغرب"); t("algeria","الجزائر"); t("tunisia","تونس");
        t("qatar","قطر"); t("united arab emirates","الإمارات"); t("iraq","العراق"); t("jordan","الأردن"); t("kuwait","الكويت");
        t("argentina","الأرجنتين"); t("brazil","البرازيل"); t("france","فرنسا"); t("germany","ألمانيا"); t("spain","إسبانيا");
        t("england","إنجلترا"); t("italy","إيطاليا"); t("portugal","البرتغال"); t("netherlands","هولندا"); t("belgium","بلجيكا");
        t("croatia","كرواتيا"); t("uruguay","أوروغواي"); t("senegal","السنغال"); t("nigeria","نيجيريا"); t("cameroon","الكاميرون");
        t("ghana","غانا"); t("ivory coast","ساحل العاج"); t("mali","مالي"); t("burkina faso","بوركينا فاسو"); t("south africa","جنوب أفريقيا");
        t("columbus crew","كولومبوس كرو"); t("inter miami","إنتر ميامي"); t("inter miami cf","إنتر ميامي");
    }
    static {
        t("Birmingham City","برمنغهام سيتي"); t("Blackburn Rovers","بلاكبيرن روفرز"); t("Bolton Wanderers","بولتون"); t("Bristol City","بريستول سيتي");
        t("Cardiff City","كارديف سيتي"); t("Charlton Athletic","تشارلتون"); t("Derby County","ديربي كاونتي"); t("Lincoln City","لينكولن سيتي");
        t("Middlesbrough","ميدلزبره"); t("Millwall","ميلوول"); t("Norwich City","نورويتش سيتي"); t("Portsmouth","بورتسموث");
        t("Preston North End","بريستون"); t("Queens Park Rangers","كوينز بارك رينجرز"); t("Sheffield United","شيفيلد يونايتد"); t("Sheffield Wednesday","شيفيلد وينزداي");
        t("Stoke City","ستوك سيتي"); t("Swansea City","سوانزي سيتي"); t("Watford","واتفورد"); t("West Bromwich Albion","وست بروميتش");
        t("West Brom","وست بروميتش"); t("Wrexham","ريكسهام"); t("Hull City","هال سيتي"); t("Coventry City","كوفنتري سيتي");
        t("Oxford United","أكسفورد يونايتد"); t("Leicester City","ليستر سيتي"); t("Luton Town","لوتون تاون"); t("Blackpool","بلاكبول");
        t("Huddersfield Town","هادرسفيلد"); t("Reading","ريدينغ"); t("Plymouth Argyle","بليموث"); t("Rotherham United","روثرهام");
        t("Barnsley","بارنسلي"); t("Bradford City","برادفورد"); t("Wigan Athletic","ويغان"); t("Stockport County","ستوكبورت");
        t("Peterborough United","بيتربره"); t("Leyton Orient","ليتون أورينت"); t("Mansfield Town","مانسفيلد"); t("Burton Albion","بيرتون");
        t("Bolton","بولتون"); t("Newcastle","نيوكاسل"); t("Manchester Utd","مانشستر يونايتد"); t("Man City","مانشستر سيتي");
        t("Man United","مانشستر يونايتد"); t("Spurs","توتنهام"); t("Alavés","ألافيس"); t("Celta Vigo","سيلتا فيغو");
        t("Deportivo","ديبورتيفو لا كورونا"); t("Elche","إلتشي"); t("Espanyol","إسبانيول"); t("Getafe","خيتافي");
        t("Levante","ليفانتي"); t("Málaga","ملقا"); t("Osasuna","أوساسونا"); t("Racing Santander","راسينغ سانتاندير");
        t("Rayo Vallecano","رايو فاليكانو"); t("Mallorca","ريال مايوركا"); t("Real Mallorca","ريال مايوركا"); t("Las Palmas","لاس بالماس");
        t("Leganes","ليغانيس"); t("Leganés","ليغانيس"); t("Real Valladolid","بلد الوليد"); t("Valladolid","بلد الوليد");
        t("Almeria","ألميريا"); t("Cadiz","قادس"); t("Granada","غرناطة"); t("Real Oviedo","ريال أوفييدو");
        t("Oviedo","ريال أوفييدو"); t("Sporting Gijon","سبورتينغ خيخون"); t("Real Zaragoza","سرقسطة"); t("Zaragoza","سرقسطة");
        t("Real Sociedad B","ريال سوسيداد ب"); t("Castellon","كاستيون"); t("Burgos","بورغوس"); t("Mirandes","ميراندس");
        t("Eibar","إيبار"); t("Huesca","هويسكا"); t("Albacete","ألباسيتي"); t("Cordoba","قرطبة");
        t("Tenerife","تينيريفي"); t("Santander","راسينغ سانتاندير"); t("AC Milan","ميلان"); t("Cagliari","كالياري");
        t("Como","كومو"); t("Frosinone","فروزينوني"); t("Genoa","جنوى"); t("Internazionale","إنتر ميلان");
        t("Lecce","ليتشي"); t("Monza","مونزا"); t("Parma","بارما"); t("Sassuolo","ساسولو");
        t("Udinese","أودينيزي"); t("Venezia","فينيزيا"); t("Verona","هيلاس فيرونا"); t("Hellas Verona","هيلاس فيرونا");
        t("Empoli","إمبولي"); t("Cremonese","كريمونيزي"); t("Pisa","بيزا"); t("Palermo","باليرمو");
        t("Sampdoria","سامبدوريا"); t("Spezia","سبيزيا"); t("Salernitana","ساليرنيتانا"); t("Bari","باري");
        t("Brescia","بريشيا"); t("Cesena","تشيزينا"); t("Catanzaro","كاتانزارو"); t("Modena","مودينا");
        t("Juve Stabia","يوفي ستابيا"); t("1. FC Union Berlin","يونيون برلين"); t("Union Berlin","يونيون برلين"); t("Borussia Mönchengladbach","بوروسيا مونشنغلادباخ");
        t("Borussia Monchengladbach","بوروسيا مونشنغلادباخ"); t("FC Augsburg","أوغسبورغ"); t("FC Cologne","كولن"); t("Koln","كولن");
        t("1. FC Köln","كولن"); t("Hamburg SV","هامبورغ"); t("Hamburger SV","هامبورغ"); t("Mainz","ماينتس");
        t("Mainz 05","ماينتس"); t("SC Freiburg","فرايبورغ"); t("SC Paderborn 07","بادربورن"); t("SV Elversberg","إلفرسبرغ");
        t("Schalke 04","شالكه"); t("TSG Hoffenheim","هوفنهايم"); t("Hoffenheim","هوفنهايم"); t("VfB Stuttgart","شتوتغارت");
        t("Werder Bremen","فيردر بريمن"); t("VfL Wolfsburg","فولفسبورغ"); t("Wolfsburg","فولفسبورغ"); t("VfL Bochum","بوخوم");
        t("Bochum","بوخوم"); t("FC St. Pauli","سانت باولي"); t("St. Pauli","سانت باولي"); t("Holstein Kiel","هولشتاين كيل");
        t("1. FC Heidenheim 1846","هايدنهايم"); t("Heidenheim","هايدنهايم"); t("Hertha BSC","هيرتا برلين"); t("Hannover 96","هانوفر");
        t("Fortuna Düsseldorf","فورتونا دوسلدورف"); t("Darmstadt 98","دارمشتات"); t("Karlsruher SC","كارلسروه"); t("Hansa Rostock","هانزا روستوك");
        t("AJ Auxerre","أوكسير"); t("Auxerre","أوكسير"); t("Angers","أنجيه"); t("Brest","بريست");
        t("Le Havre AC","لو هافر"); t("Le Havre","لو هافر"); t("Le Mans","لومان"); t("Lens","لانس");
        t("Lorient","لوريان"); t("Nice","نيس"); t("OGC Nice","نيس"); t("Paris FC","باريس إف سي");
        t("Stade Rennais","رين"); t("Rennes","رين"); t("Strasbourg","ستراسبورغ"); t("Toulouse","تولوز");
        t("Troyes","تروا"); t("Nantes","نانت"); t("Reims","ريمس"); t("Stade de Reims","ريمس");
        t("Montpellier","مونبلييه"); t("Saint-Etienne","سانت إتيان"); t("Metz","ميتز"); t("Clermont Foot","كليرمون");
        t("ADO Den Haag","دين هاخ"); t("AZ Alkmaar","ألكمار"); t("AZ","ألكمار"); t("Ajax Amsterdam","أياكس");
        t("Ajax","أياكس"); t("Excelsior","إكسلسيور"); t("FC Groningen","خرونينغن"); t("FC Twente","تفينتي");
        t("FC Utrecht","أوتريخت"); t("Feyenoord Rotterdam","فينورد"); t("Feyenoord","فينورد"); t("Fortuna Sittard","فورتونا سيتارد");
        t("Go Ahead Eagles","غو أهيد إيغلز"); t("Heerenveen","هيرينفين"); t("NEC Nijmegen","نيميخن"); t("PEC Zwolle","زفولا");
        t("PSV Eindhoven","آيندهوفن"); t("PSV","آيندهوفن"); t("SC Cambuur","كامبوير"); t("Sparta Rotterdam","سبارتا روتردام");
        t("Telstar","تيلستار"); t("Willem II","فيليم الثاني"); t("Académico de Viseu","أكاديميكو فيزيو"); t("Alverca","ألفيركا");
        t("Arouca","أروكا"); t("Benfica","بنفيكا"); t("Braga","براغا"); t("C.D. Nacional","ناسيونال");
        t("Casa Pia","كازا بيا"); t("Estoril","إستوريل"); t("Estrela","إستريلا"); t("FC Famalicao","فاميليكاو");
        t("FC Porto","بورتو"); t("Porto","بورتو"); t("Gil Vicente","جيل فيسنتي"); t("Maritimo","ماريتيمو");
        t("Moreirense","موريرينسي"); t("Rio Ave","ريو آفي"); t("Santa Clara","سانتا كلارا"); t("Sporting CP","سبورتينغ لشبونة");
        t("Sporting Lisbon","سبورتينغ لشبونة"); t("Vitória de Guimaraes","غيماريش"); t("Vitoria Guimaraes","غيماريش"); t("Alanyaspor","ألانيا سبور");
        t("Amed SFK","آمد"); t("Besiktas","بشكتاش"); t("Caykur Rizespor","ريزه سبور"); t("Erzurum BB","أرضروم");
        t("Eyupspor","أيوب سبور"); t("Fenerbahce","فنربخشة"); t("Galatasaray","غلطة سراي"); t("Gaziantep FK","غازي عنتاب");
        t("Genclerbirligi","غنشلربيرليغي"); t("Goztepe","غوزتيبه"); t("Istanbul Basaksehir","باشاك شهير"); t("Basaksehir","باشاك شهير");
        t("Kasimpasa","قاسم باشا"); t("Kocaelispor","كوجالي سبور"); t("Konyaspor","قونية سبور"); t("Samsunspor","سامسون سبور");
        t("Trabzonspor","طرابزون سبور"); t("Çorum FK","تشوروم"); t("Antalyaspor","أنطاليا سبور"); t("Sivasspor","سيواس سبور");
        t("Kayserispor","قيصري سبور"); t("Hatayspor","هاتاي سبور"); t("Adana Demirspor","أضنة دميرسبور"); t("Bodrum FK","بودروم");
        t("Abha","أبها"); t("Al Ahli","الأهلي السعودي"); t("Al Ahli Saudi","الأهلي السعودي"); t("Al Diriyah","الدرعية");
        t("Al Ettifaq","الاتفاق"); t("Al Faisaly","الفيصلي"); t("Al Fateh","الفتح"); t("Al Fayha","الفيحاء");
        t("Al Hazem","الحزم"); t("Al Hilal","الهلال"); t("Al Ittihad","الاتحاد"); t("Al Khaleej","الخليج");
        t("Al Kholood","الخلود"); t("Al Nassr","النصر"); t("Al Qadsiah","القادسية"); t("Al Riyadh","الرياض");
        t("Al Shabab","الشباب"); t("Al Taawoun","التعاون"); t("Neom SC","نيوم"); t("Damac","ضمك");
        t("Al Wehda","الوحدة"); t("Al Raed","الرائد"); t("Al Okhdood","الأخدود"); t("Al Orobah","العروبة");
        t("Al Tai","الطائي"); t("Aberdeen","أبردين"); t("Celtic","سلتيك"); t("Dundee","دندي");
        t("Dundee United","دندي يونايتد"); t("Falkirk","فالكيرك"); t("Heart of Midlothian","هارتس"); t("Hibernian","هيبرنيان");
        t("Kilmarnock","كيلمارنوك"); t("Motherwell","موثرويل"); t("Rangers","رينجرز"); t("St Johnstone","سانت جونستون");
        t("St Mirren","سانت ميرين"); t("Anderlecht","أندرلخت"); t("Antwerp","أنتويرب"); t("Cercle Brugge KSV","سيركل بروج");
        t("Club Brugge","كلوب بروج"); t("KAA Gent","خنت"); t("KV Kortrijk","كورتريك"); t("KV Mechelen","ميخيلن");
        t("KVC Westerlo","فيستيرلو"); t("Lommel SK","لوميل"); t("OH Leuven","لوفين"); t("Racing Genk","جنك");
        t("Royal Charleroi SC","شارلوروا"); t("Sint-Truidense","سانت تروند"); t("Standard Liege","ستاندار لييج"); t("Union St.-Gilloise","يونيون سان جيلواز");
        t("Zulte-Waregem","زولته فاريغم"); t("AEK Athens","إيه إي كيه أثينا"); t("Bodo/Glimt","بودو غليمت"); t("LASK Linz","لاسك لينز");
        t("Sabah FK","صباح"); t("Shakhtar Donetsk","شاختار دونيتسك"); t("Slavia Prague","سلافيا براغ"); t("Slovan Bratislava","سلوفان براتيسلافا");
        t("Viking FK","فايكينغ"); t("Olympiacos","أولمبياكوس"); t("Panathinaikos","باناثينايكوس"); t("PAOK","باوك");
        t("Red Star Belgrade","النجم الأحمر"); t("Dinamo Zagreb","دينامو زغرب"); t("Young Boys","يونغ بويز"); t("Salzburg","سالزبورغ");
        t("Red Bull Salzburg","ريد بول سالزبورغ"); t("Copenhagen","كوبنهاغن"); t("FC Copenhagen","كوبنهاغن"); t("Ferencvaros","فيرنتسفاروش");
        t("Maccabi Tel Aviv","مكابي تل أبيب"); t("Sparta Prague","سبارتا براغ"); t("Rapid Vienna","رابيد فيينا"); t("Lyon","ليون");
        t("Columbus Crew","كولومبوس كرو"); t("LA Galaxy","لوس أنجلوس غالاكسي"); t("Los Angeles FC","لوس أنجلوس إف سي"); t("LAFC","لوس أنجلوس إف سي");
        t("New York City FC","نيويورك سيتي"); t("New York Red Bulls","نيويورك ريد بولز"); t("Seattle Sounders FC","سياتل ساوندرز"); t("Atlanta United FC","أتلانتا يونايتد");
        t("Toronto FC","تورونتو"); t("Inter Miami CF","إنتر ميامي"); t("Flamengo","فلامنغو"); t("Palmeiras","بالميراس");
        t("Santos","سانتوس"); t("Corinthians","كورينثيانز"); t("Sao Paulo","ساو باولو"); t("Fluminense","فلومينينسي");
        t("Botafogo","بوتافوغو"); t("Gremio","غريميو"); t("Internacional","إنترناسيونال"); t("Atletico Mineiro","أتلتيكو مينيرو");
        t("Cruzeiro","كروزيرو"); t("Vasco da Gama","فاسكو دا غاما"); t("Boca Juniors","بوكا جونيورز"); t("River Plate","ريفر بليت");
        t("Racing Club","راسينغ كلوب"); t("Independiente","إندبندينتي"); t("San Lorenzo","سان لورينزو"); t("Estudiantes","إستوديانتس");
        t("Penarol","بينارول"); t("Nacional","ناسيونال"); t("Colombia","كولومبيا"); t("Mexico","المكسيك");
        t("United States","الولايات المتحدة"); t("USA","الولايات المتحدة"); t("Canada","كندا"); t("Japan","اليابان");
        t("South Korea","كوريا الجنوبية"); t("Korea Republic","كوريا الجنوبية"); t("Australia","أستراليا"); t("Iran","إيران");
        t("Chile","تشيلي"); t("Peru","بيرو"); t("Ecuador","الإكوادور"); t("Paraguay","باراغواي");
        t("Venezuela","فنزويلا"); t("Bolivia","بوليفيا"); t("Poland","بولندا"); t("Switzerland","سويسرا");
        t("Denmark","الدنمارك"); t("Sweden","السويد"); t("Norway","النرويج"); t("Austria","النمسا");
        t("Turkey","تركيا"); t("Türkiye","تركيا"); t("Ukraine","أوكرانيا"); t("Serbia","صربيا");
        t("Scotland","اسكتلندا"); t("Wales","ويلز"); t("Ireland","أيرلندا"); t("Greece","اليونان");
        t("Czechia","التشيك"); t("Czech Republic","التشيك"); t("Hungary","المجر"); t("Romania","رومانيا");
        t("Slovakia","سلوفاكيا"); t("Slovenia","سلوفينيا"); t("Albania","ألبانيا"); t("Israel","إسرائيل");
        t("Libya","ليبيا"); t("Sudan","السودان"); t("Syria","سوريا"); t("Lebanon","لبنان");
        t("Palestine","فلسطين"); t("Oman","عُمان"); t("Bahrain","البحرين"); t("Yemen","اليمن");
        t("Uzbekistan","أوزبكستان"); t("DR Congo","الكونغو الديمقراطية"); t("Congo DR","الكونغو الديمقراطية"); t("Guinea","غينيا");
        t("Gabon","الغابون"); t("Zambia","زامبيا"); t("Angola","أنغولا"); t("Kenya","كينيا");
        t("Uganda","أوغندا"); t("Tanzania","تنزانيا"); t("Zimbabwe","زيمبابوي"); t("Cape Verde","الرأس الأخضر");
        t("Benin","بنين"); t("Togo","توغو"); t("Mozambique","موزمبيق"); t("New Zealand","نيوزيلندا");
        t("Costa Rica","كوستاريكا"); t("Panama","بنما"); t("Jamaica","جامايكا"); t("Honduras","هندوراس");
        t("China","الصين"); t("India","الهند"); t("Thailand","تايلاند"); t("Indonesia","إندونيسيا");
        t("Vietnam","فيتنام");
    }
    static final String[][] LEAGUES = {
        {"premier league","الدوري الإنجليزي"},{"fa cup","كأس الاتحاد الإنجليزي"},{"league cup","كأس الرابطة الإنجليزية"},
        {"laliga","الدوري الإسباني"},{"la liga","الدوري الإسباني"},{"copa del rey","كأس ملك إسبانيا"},
        {"serie a","الدوري الإيطالي"},{"coppa italia","كأس إيطاليا"},{"bundesliga","الدوري الألماني"},{"dfb-pokal","كأس ألمانيا"},{"german cup","كأس ألمانيا"},
        {"ligue 1","الدوري الفرنسي"},{"coupe de france","كأس فرنسا"},
        {"champions league","دوري الأبطال"},{"europa league","الدوري الأوروبي"},{"conference league","دوري المؤتمر"},
        {"egyptian","الدوري المصري"},{"saudi","الدوري السعودي"},{"world cup","كأس العالم"},{"friendly","مباريات ودية"},
        {"eredivisie","الدوري الهولندي"},{"knvb","كأس هولندا"},{"liga portugal","الدوري البرتغالي"},{"primeira","الدوري البرتغالي"},
        {"mls","الدوري الأمريكي"},{"afc champions","دوري أبطال آسيا"},{"caf champions","دوري أبطال أفريقيا"},
        {"brasileiro","الدوري البرازيلي"},{"brazil","الدوري البرازيلي"},{"argentin","الدوري الأرجنتيني"},
        {"libertadores","كوبا ليبرتادوريس"},{"super cup","السوبر"},{"copa america","كوبا أمريكا"},{"liga mx","الدوري المكسيكي"},
    };

    static String team(String en) {
        if (en == null) return "";
        String v = TEAMS.get(nk(en));
        return v != null ? v : en;
    }

    static String league(String name, String slug) {
        String hay = ((name == null ? "" : name) + " " + (slug == null ? "" : slug)).toLowerCase(Locale.ROOT);
        for (String[] p : LEAGUES) if (hay.contains(p[0])) return p[1];
        return name != null && !name.isEmpty() ? name : "بطولات أخرى";
    }

    public List<Matches.M> load(int y, int m, int d) throws Exception {
        String ymd = String.format(Locale.US, "%04d%02d%02d", y, m, d);
        String js = Net.get("https://site.api.espn.com/apis/site/v2/sports/soccer/all/scoreboard?dates=" + ymd + "&limit=500");
        JSONObject root = new JSONObject(js);
        JSONArray events = root.optJSONArray("events");
        List<Matches.M> out = new ArrayList<>();
        if (events == null) return out;
        SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US);
        in.setTimeZone(TimeZone.getTimeZone("UTC"));
        SimpleDateFormat tf = new SimpleDateFormat("HH:mm", Locale.US);
        tf.setTimeZone(TimeZone.getDefault());
        for (int i = 0; i < events.length(); i++) {
            JSONObject e = events.getJSONObject(i);
            JSONArray comps = e.optJSONArray("competitions");
            if (comps == null || comps.length() == 0) continue;
            JSONObject c = comps.getJSONObject(0);
            Matches.M mm = new Matches.M();
            mm.league = league(c.optString("altGameNote", null), e.optJSONObject("season") != null ? e.optJSONObject("season").optString("slug") : "");
            JSONArray teams = c.optJSONArray("competitors");
            if (teams == null) continue;
            for (int k = 0; k < teams.length(); k++) {
                JSONObject cp = teams.getJSONObject(k);
                JSONObject team = cp.optJSONObject("team");
                String nm = team != null ? team.optString("displayName") : "";
                String logo = team != null ? team.optString("logo") : "";
                if ("home".equals(cp.optString("homeAway"))) {
                    mm.home = team(nm); mm.homeLogo = logo; mm.scoreH = cp.optString("score", "");
                } else {
                    mm.away = team(nm); mm.awayLogo = logo; mm.scoreA = cp.optString("score", "");
                }
            }
            JSONObject st = c.optJSONObject("status");
            if (st != null) {
                JSONObject ty = st.optJSONObject("type");
                if (ty != null) {
                    String state = ty.optString("state");
                    mm.status = "pre".equals(state) ? "لم تبدأ" : "in".equals(state) ? "مباشر" : "انتهت";
                    if ("pre".equals(state)) { mm.scoreH = "-"; mm.scoreA = "-"; }
                }
            }
            try { mm.time = tf.format(in.parse(c.optString("date"))); } catch (Exception ignored) {}
            JSONObject venue = c.optJSONObject("venue");
            if (venue != null) mm.venue = venue.optString("fullName", "");
            JSONArray br = c.optJSONArray("broadcasts");
            if (br != null && br.length() > 0) {
                JSONArray names = br.getJSONObject(0).optJSONArray("names");
                if (names != null && names.length() > 0) mm.channel = names.join("، ").replace("\"", "");
            }
            mm.source = "espn"; mm.id = e.optString("id");
            out.add(mm);
        }
        return out;
    }
}
