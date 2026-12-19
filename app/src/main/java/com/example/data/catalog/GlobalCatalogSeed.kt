package com.example.data.catalog

import com.example.data.model.Artist
import com.example.data.model.LanguageInfo
import com.example.data.model.LyricLine
import com.example.data.model.Song

object GlobalCatalogSeed {

    val supportedLanguages = listOf(
        LanguageInfo("Telugu", "తెలుగు", 0xFF9B5CFF),
        LanguageInfo("Hindi", "हिन्दी", 0xFFE040FB),
        LanguageInfo("English", "English", 0xFF38E8FF),
        LanguageInfo("Tamil", "தமிழ்", 0xFFF5C451),
        LanguageInfo("Kannada", "ಕನ್ನಡ", 0xFF2EE59D),
        LanguageInfo("Malayalam", "മലയാളം", 0xFFFF7A59),
        LanguageInfo("Bengali", "বাংলা", 0xFF60A5FA),
        LanguageInfo("Marathi", "मराठी", 0xFFF472B6),
        LanguageInfo("Punjabi", "ਪੰਜਾਬੀ", 0xFFFBBF24),
        LanguageInfo("Urdu", "اردو", 0xFFA78BFA),
        LanguageInfo("Arabic", "العربية", 0xFF34D399),
        LanguageInfo("Korean", "한국어", 0xFFF87171),
        LanguageInfo("Japanese", "日本語", 0xFFC084FC),
        LanguageInfo("Spanish", "Español", 0xFFFB923C),
        LanguageInfo("French", "Français", 0xFF818CF8)
    )

    val homeCategories = listOf(
        "Romantic", "Devotional", "Melody", "Classic", "Movie", "Independent", "Pop"
    )

    // 100% original royalty-free catalog entries with synchronized original lyrics,
    // authentic Telugu translations, and accurate Telugu script transliterations.
    val starterSongs: List<Song> = listOf(
        Song(
            id = "te_vennela_raagam",
            title = "Vennela Raagam",
            artist = "Kavyasri Rao",
            album = "Godavari Nights",
            movie = "Godavari Nights",
            musicDirector = "Raghavendra M",
            language = "Telugu",
            category = "Melody",
            durationMs = 52_000L,
            coverKey = "telugu_lamps",
            audioPreset = "telugu_raga",
            playCount = 1_480_000L,
            releaseYear = 2026L,
            atmosAvailable = false,
            sourceFormat = "Lossless Stereo · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "వెన్నెల రాగం వినిపించేవేళ", "వెన్నెల రాగం వినిపించే ఈ క్షణంలో", "వెన్నెల రాగం వినిపించేవేళ"),
                LyricLine(7000L, "గోదావరి అలలలో నీ పేరే మెదిలే", "నది అలలలో నీ పేరే గుర్తొస్తుంది", "గోదావరి అలలలో నీ పేరే మెదిలే"),
                LyricLine(14000L, "దీపాల వెలుగులో మది పాడే పాట", "దీపాల కాంతిలో నా హృదయం పాడే గీతం", "దీపాల వెలుగులో మది పాడే పాట"),
                LyricLine(21000L, "నీ చిరునవ్వే నాకు వసంతంలా తోచే", "నీ నవ్వే నా జీవితంలో వసంతం", "నీ చిరునవ్వే నాకు వసంతంలా తోచే"),
                LyricLine(28000L, "గాలిలో కలిసిన రాగాల జల్లు", "గాలిలో తేలుతున్న సంగీతపు జల్లు", "గాలిలో కలిసిన రాగాల జల్లు"),
                LyricLine(35000L, "కాలం ఆగిపోని ఈ మధురమైన రేయి", "ఈ తీయని రాత్రిలో సమయం ఆగిపోవాలి", "కాలం ఆగిపోని ఈ మధురమైన రేయి"),
                LyricLine(43000L, "మనసుల సంగమం ఇదే కదా ప్రేమ", "మనసుల కలయికే నిజమైన ప్రేమ", "మనసుల సంగమం ఇదే కదా ప్రేమ")
            )
        ),
        Song(
            id = "te_tirumala_prabhatam",
            title = "Prabhatam Suprabhatam",
            artist = "Harishankar V",
            album = "Sacred Echoes",
            movie = "Devotional Classics",
            musicDirector = "Srinivasulu K",
            language = "Telugu",
            category = "Devotional",
            durationMs = 52_000L,
            coverKey = "telugu_lamps",
            audioPreset = "telugu_devotional",
            playCount = 2_120_000L,
            releaseYear = 2025L,
            sourceFormat = "Hi-Res Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "మేలుకో స్వామి ఉదయపు వెలుగులో", "ప్రభాతపు కాంతిలో మేలుకో స్వామి", "మేలుకో స్వామి ఉదయపు వెలుగులో"),
                LyricLine(8000L, "గంటల నాదం గుండెలో మోగెనే", "గుడి గంటల శబ్దం మనసులో వినిపిస్తోంది", "గంటల నాదం గుండెలో మోగెనే"),
                LyricLine(16000L, "పద్మాల సౌరభం పవనంలా వీచెనే", "తామర పూల సువాసన గాలిలా వ్యాపిస్తోంది", "పద్మాల సౌరభం పవనంలా వీచెనే"),
                LyricLine(24000L, "శాంతిని ప్రసాదించు ఈ లోకమంతటికీ", "ఈ ప్రపంచమంతా శాంతిని ప్రసాదించు", "శాంతిని ప్రసాదించు ఈ లోకమంతటికీ"),
                LyricLine(33000L, "నీ నామ స్మరణే అమృతపు ధార", "నీ పేరును స్మరించడమే అమృతం", "నీ నామ స్మరణే అమృతపు ధార"),
                LyricLine(42000L, "శరణు శరణు అంటూ పాడెదము నిత్యం", "ఎల్లప్పుడూ నిన్నే శరణు వేడుకుంటాము", "శరణు శరణు అంటూ పాడెదము నిత్యం")
            )
        ),
        Song(
            id = "hi_chaandni_dil",
            title = "Chaandni Dil Ki",
            artist = "Aarav Mehta & Nisha",
            album = "Shaam E Mohabbat",
            movie = "Safar",
            musicDirector = "Devika Sharma",
            language = "Hindi",
            category = "Romantic",
            durationMs = 52_000L,
            coverKey = "acoustic_rain",
            audioPreset = "hindi_sunset",
            playCount = 3_420_000L,
            releaseYear = 2026L,
            sourceFormat = "Stereo PCM · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "चाँदनी रात में तेरा नाम पुकारा", "వెన్నెల రాత్రిలో నీ పేరును పిలిచాను", "చాంద్‌నీ రాత్ మే తేరా నామ్ పుకారా"),
                LyricLine(7000L, "दिल की हर धड़कन ने तुझे ही संवारा", "నా గుండెలోని ప్రతి స్పందన నిన్నే తలచుకుంది", "దిల్ కీ హర్ ధడ్కన్ నే తుఝే హీ సంవారా"),
                LyricLine(14000L, "बारिश की बूँदों में ख्वाब हमारे", "వాన చినుకులలో మన కలలు మెరుస్తున్నాయి", "బారిష్ కీ బూందోం మే ఖ్వాబ్ హమారే"),
                LyricLine(21000L, "मिलकर गाते हैं आज ये तारे", "ఈరోజు ఈ నక్షత్రాలు కూడా కలిసి పాడుతున్నాయి", "మిల్కర్ గాతే హై ఆజ్ యే తారే"),
                LyricLine(29000L, "साँसों की सरगम में बस तेरा ही रंग है", "నా శ్వాసల సంగీతంలో నీ రంగే నిండి ఉంది", "సాంసోం కీ సర్గమ్ మే బస్ తేరా హీ రంగ్ హై"),
                LyricLine(37000L, "हर पल सुहाना जब तू मेरे संग है", "నువ్వు నాతో ఉన్న ప్రతి క్షణం ఎంతో అందంగా ఉంది", "హర్ పల్ సుహానా జబ్ తూ మేరే సంగ్ హై"),
                LyricLine(44000L, "छोड़ ना जाना ये प्यार का सहारा", "ఈ ప్రేమ ఆసరాను ఎప్పటికీ విడిచి వెళ్ళకు", "ఛోడ్ నా జానా యే ప్యార్ కా సహారా")
            )
        ),
        Song(
            id = "en_midnight_horizon",
            title = "Midnight Horizon",
            artist = "Nova Ellis",
            album = "Neon Echoes",
            movie = "Independent Single",
            musicDirector = "Nova Ellis",
            language = "English",
            category = "Independent",
            durationMs = 52_000L,
            coverKey = "global_orb",
            audioPreset = "global_synth",
            playCount = 4_890_000L,
            releaseYear = 2026L,
            sourceFormat = "Hi-Res Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "We chase the violet sky tonight", "ఈ రాత్రి మనం ఊదారంగు ఆకాశాన్ని వెంబడిస్తున్నాం", "వీ చేజ్ ది వయొలెట్ స్కై టునైట్"),
                LyricLine(7000L, "Leaving all the echoes far behind", "పాత ప్రతిధ్వనులన్నింటినీ వెనక్కి వదిలేస్తూ", "లీవింగ్ ఆల్ ది ఎకోస్ ఫార్ బిహైండ్"),
                LyricLine(14000L, "Every heartbeat pulls me closer now", "ప్రతి గుండె చప్పుడు నన్ను మరింత దగ్గరకు లాగుతోంది", "ఎవ్రీ హార్ట్‌బీట్ పుల్స్ మీ క్లోజర్ నౌ"),
                LyricLine(22000L, "Stars are singing loud across the town", "నగరమంతా నక్షత్రాలు గట్టిగా పాడుతున్నాయి", "స్టార్స్ ఆర్ సింగింగ్ లౌడ్ అక్రాస్ ది టౌన్"),
                LyricLine(30000L, "Hold this melody until the dawn", "తెల్లవారే వరకు ఈ మధుర స్వరాన్ని పట్టుకుని ఉండు", "హోల్డ్ దిస్ మెలొడీ అంటిల్ ది డాన్"),
                LyricLine(38000L, "In the rhythm where our hearts belong", "మన హృదయాలు కలిసే ఆ లయలోనే మన స్థానం", "ఇన్ ది రిథమ్ వేర్ అవర్ హార్ట్స్ బిలాంగ్"),
                LyricLine(45000L, "Global music carries us away", "ప్రపంచ సంగీతం మనల్ని దూరంగా తీసుకెళుతుంది", "గ్లోబల్ మ్యూజిక్ క్యారీస్ అస్ అవే")
            )
        ),
        Song(
            id = "ta_kadhal_mazhai",
            title = "Kadhal Mazhai",
            artist = "Karthik N & Meera",
            album = "Marina Breeze",
            movie = "Alai Payum",
            musicDirector = "Ilavenil R",
            language = "Tamil",
            category = "Romantic",
            durationMs = 52_000L,
            coverKey = "acoustic_rain",
            audioPreset = "telugu_raga",
            playCount = 1_960_000L,
            releaseYear = 2025L,
            sourceFormat = "Stereo PCM · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "காதல் மழை பொழியும் நேரம்", "ప్రేమ వర్షం కురిసే సమయం ఇది", "కాదల్ మళై పొళియుమ్ నేరమ్"),
                LyricLine(8000L, "என் மனது உன்னை தேடும்", "నా మనసు నిన్నే వెతుకుతోంది", "ఎన్ మనదు ఉన్నై తేడుమ్"),
                LyricLine(16000L, "நிலவொளி வீசும் கடற்கரை ஓரம்", "వెన్నెల కురిసే సముద్ర తీరాన", "నిలవొళి వీసుమ్ కడల్కరై ఓరమ్"),
                LyricLine(24000L, "உன் குரலே இசையாய் மாறும்", "నీ స్వరమే సంగీతంగా మారిపోతుంది", "ఉన్ కురలే ఇసైయాయ్ మారుమ్"),
                LyricLine(33000L, "நாம் நடக்கும் பாதை எல்லாம் பூக்கள்", "మనం నడిచే దారంతా పూల బాటే", "నామ్ నడక్కుమ్ పాదై ఎల్లామ్ పూక్కళ్"),
                LyricLine(42000L, "என்றென்றும் இந்த அன்பே போதும்", "ఎప్పటికీ ఈ ప్రేమే చాలు", "ఎన్డ్రెండ్రుమ్ ఇంద అన్బే పోదుమ్")
            )
        ),
        Song(
            id = "kn_beladingalu",
            title = "Beladingala Haadu",
            artist = "Prashanth Rao",
            album = "Malnad Dreams",
            movie = "Chandra Vana",
            musicDirector = "Manohar B",
            language = "Kannada",
            category = "Melody",
            durationMs = 52_000L,
            coverKey = "telugu_lamps",
            audioPreset = "ballad_warm",
            playCount = 920_000L,
            releaseYear = 2025L,
            sourceFormat = "Stereo PCM · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "ಬೆಳದಿಂಗಳ ಹಾಡು ಕೇಳಿದೆ ಮನಸು", "వెన్నెల పాటను నా మనసు వింది", "బెలదింగళ హాదు కేళిదే మనసు"),
                LyricLine(9000L, "ನಿನ್ನ ನೆನಪೇ ಇಂದು ಸಿಹಿ ಕನಸು", "నీ జ్ఞాపకమే ఈరోజు ఒక తీయని కల", "నిన్న నెనపే ఇందు సిహి కనసు"),
                LyricLine(18000L, "ತಂಪಾದ ಗಾಳಿ ತಂದಿದೆ ಸಂತಸ", "చల్లని గాలి సంతోషాన్ని మోసుకొచ్చింది", "తంపాద గాళి తందిదే సంతస"),
                LyricLine(27000L, "ನಿನ್ನ ನಗುವೇ ನನ್ನ ಬದುಕಿನ ಬೆಳಕು", "నీ చిరునవ్వే నా జీవితపు వెలుగు", "నిన్న నగువే నన్న బదుకిన బెళకు"),
                LyricLine(37000L, "ಸಂಗೀತದ ಲೋಕದಲ್ಲಿ ನಾವಿಬ್ಬರೂ", "ఈ సంగీత ప్రపంచంలో మనమిద్దరం", "సంగీతద లోకదల్లి నావిబ్బరూ")
            )
        ),
        Song(
            id = "ml_puzha_theeram",
            title = "Puzha Theeram",
            artist = "Ananya Nair",
            album = "Monsoon Backwaters",
            movie = "Neela Akasham",
            musicDirector = "Gokul Menon",
            language = "Malayalam",
            category = "Melody",
            durationMs = 52_000L,
            coverKey = "acoustic_rain",
            audioPreset = "telugu_devotional",
            playCount = 1_140_000L,
            releaseYear = 2026L,
            sourceFormat = "Hi-Res Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "പുഴയോരത്ത് കാറ്റ് പാടുമ്പോൾ", "నది ఒడ్డున గాలి పాడుతున్నప్పుడు", "పుళయోరత్తు కాట్టు పాడుంబోళ్"),
                LyricLine(9000L, "നിൻ ഓർമ്മകൾ മനസ്സിൽ വിരിയുന്നു", "నీ జ్ఞాపకాలు మనసులో విచ్చుకుంటున్నాయి", "నిన్ ఓర్మ్మగళ్ మనస్సిల్ విరియున్ను"),
                LyricLine(18000L, "മഴത്തുള്ളികൾ താളം തട്ടുമ്പോൾ", "వాన చినుకులు తాళం వేస్తున్నప్పుడు", "మళత్తుళ్ళిగళ్ తాళం తట్టుంబోళ్"),
                LyricLine(28000L, "സ്നേഹത്തിൻ രാഗം ഉണരുന്നു", "ప్రేమ రాగం మేల్కొంటోంది", "స్నేహత్తిన్ రాగం ఉణరున్ను"),
                LyricLine(39000L, "എന്നെന്നും കൂടെയുണ്ടാകാം", "ఎప్పటికీ తోడుగా ఉందాము", "ఎన్నెన్నుమ్ కూడెయుండాకామ్")
            )
        ),
        Song(
            id = "bn_akash_sur",
            title = "Akasher Sur",
            artist = "Rituparna Sen",
            album = "Hooghly Evening",
            movie = "Shoroter Gaan",
            musicDirector = "Arindam Roy",
            language = "Bengali",
            category = "Classic",
            durationMs = 52_000L,
            coverKey = "telugu_lamps",
            audioPreset = "hindi_sunset",
            playCount = 870_000L,
            releaseYear = 2024L,
            sourceFormat = "Stereo PCM · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "আকাশের সুরে বাজে আজ বাঁশি", "ఆకాశపు స్వరంలో ఈరోజు వేణువు మోగుతోంది", "ఆకాశేర్ సురే బాజే ఆజ్ బాంశి"),
                LyricLine(10000L, "তোমার হাসিতে ভরে যায় মন", "నీ నవ్వుతో నా మనసు నిండిపోతోంది", "తోమార్ హాశితే భోరే జాయ్ మోన్"),
                LyricLine(20000L, "নদীর ঢেউয়ে ভাসে স্মৃতির আলো", "నది అలలలో జ్ఞాపకాల వెలుగు తేలుతోంది", "నోదీర్ ఢేవుయే భాసే స్మృతిర్ ఆలో"),
                LyricLine(32000L, "ভালোবাসা রবে চিরন্তন", "మన ప్రేమ శాశ్వతంగా నిలిచి ఉంటుంది", "భాలోబాసా రోబే చిరొంతన్")
            )
        ),
        Song(
            id = "mr_sajani_swapna",
            title = "Sajani Swapna",
            artist = "Siddharth Joshi",
            album = "Sahyadri Tunes",
            movie = "Rang Manache",
            musicDirector = "Advait Kulkarni",
            language = "Marathi",
            category = "Movie",
            durationMs = 52_000L,
            coverKey = "acoustic_rain",
            audioPreset = "ballad_warm",
            playCount = 740_000L,
            releaseYear = 2025L,
            sourceFormat = "Stereo PCM · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "स्वप्नांच्या या गावात तू भेटली", "కలల ఈ ఊరిలో నువ్వు నాకు కలిసావు", "స్వప్నాంచ్యా యా గావాత్ తూ భేట్లీ"),
                LyricLine(11000L, "मनाला गोड गाण्याची ओढ लागली", "మనసుకు తీయని పాట మీద ఆశ కలిగింది", "మనాలా గోడ్ గాణ్యాచీ ఓఢ్ లాగ్లీ"),
                LyricLine(23000L, "सूर हे तुझेच गुंजती सभोवती", "నీ స్వరాలే నా చుట్టూ ప్రతిధ్వనిస్తున్నాయి", "సూర్ హే తుఝేచ్ గుంజతీ సభోవతీ"),
                LyricLine(35000L, "साथ देईन तुला आयुष्यभरासाठी", "జీవితాంతం నీకు తోడుగా ఉంటాను", "సాథ్ దేయీన్ తులా ఆయుష్యభరాసాఠీ")
            )
        ),
        Song(
            id = "pa_raat_bhangra",
            title = "Dil Da Rang",
            artist = "Kabir Gill",
            album = "Punjab Electric",
            movie = "Chandigarh Vibes",
            musicDirector = "Harman Sandhu",
            language = "Punjabi",
            category = "Pop",
            durationMs = 52_000L,
            coverKey = "global_orb",
            audioPreset = "global_synth",
            playCount = 2_650_000L,
            releaseYear = 2026L,
            sourceFormat = "Hi-Res Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "ਤਾਰਿਆਂ ਦੀ ਛਾਂ ਹੇਠ ਨੱਚਦਾ ਏ ਦਿਲ", "నక్షత్రాల నీడలో నా గుండె నాట్యం చేస్తోంది", "తారియాం దీ ఛాం హేఠ్ నచ్దా ఏ దిల్"),
                LyricLine(10000L, "ਤੇਰੀ ਮੇਰੀ ਜੋੜੀ ਜਿਵੇਂ ਚੰਨ ਤੇ ਸਿਤਾਰਾ", "నీ నా జంట చంద్రుడు, నక్షత్రంలా ఉంది", "తేరీ మేరీ జోడీ జివేం చన్న్ తే సితారా"),
                LyricLine(21000L, "ਖੁਸ਼ੀਆਂ ਦਾ ਰੰਗ ਅੱਜ ਚੜ੍ਹਿਆ ਏ ਯਾਰਾ", "ఈరోజు సంతోషం రంగు అంతటా వ్యాపించింది మిత్రమా", "ఖుషియాం దా రంగ్ అజ్జ చఢియా ఏ యారా"),
                LyricLine(33000L, "ਢੋਲ ਦੀ ਆਵਾਜ਼ ਉੱਤੇ ਗੂੰਜੇ ਆਸਮਾਨ", "డోల్ శబ్దంతో ఆకాశం ప్రతిధ్వనిస్తోంది", "ఢోల్ దీ ఆవాజ్ ఉత్తే గూంజే ఆస్మాన్")
            )
        ),
        Song(
            id = "ur_shama_ghazal",
            title = "Shama-e-Mehfil",
            artist = "Zoya Qureshi",
            album = "Deccan Ghazals",
            movie = "Classic Archive",
            musicDirector = "Farhan Ali",
            language = "Urdu",
            category = "Classic",
            durationMs = 52_000L,
            coverKey = "telugu_lamps",
            audioPreset = "hindi_sunset",
            playCount = 1_230_000L,
            releaseYear = 2023L,
            sourceFormat = "Lossless Stereo · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "شمعِ محفل جل اٹھی تیرے خیال سے", "నీ తలపుతో ఈ సభలో దీపం వెలిగింది", "షమా-ఎ-మెహఫిల్ జల్ ఉఠీ తేరే ఖయాల్ సే"),
                LyricLine(11000L, "دل کو سکون ملا تیری آواز سے", "నీ స్వరంతో నా మనసుకు శాంతి లభించింది", "దిల్ కో సుకూన్ మిలా తేరీ ఆవాజ్ సే"),
                LyricLine(23000L, "ہر لفظ میں محبت کی خوشبو ہے", "ప్రతి మాటలో ప్రేమ సువాసన ఉంది", "హర్ లఫ్జ్ మే మొహబ్బత్ కీ ఖుష్బూ హై"),
                LyricLine(35000L, "یہ رات بس تمہارے نام کی ہے", "ఈ రాత్రి కేవలం నీ పేరునే అంకితం", "యే రాత్ బస్ తుమ్హారే నామ్ కీ హై")
            )
        ),
        Song(
            id = "ar_layl_desert",
            title = "Layl Al-Nujoom",
            artist = "Tariq Mansour",
            album = "Arabian Velvet",
            movie = "Global Fusion",
            musicDirector = "Tariq Mansour",
            language = "Arabic",
            category = "Independent",
            durationMs = 52_000L,
            coverKey = "global_orb",
            audioPreset = "arabic_spanish_phrygian",
            playCount = 1_780_000L,
            releaseYear = 2026L,
            sourceFormat = "Hi-Res Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "في ليل النجوم نسمع الألحان", "నక్షత్రాల రాత్రిలో మనం మధుర స్వరాలను వింటాం", "ఫీ లైల్ అన్-నుజూమ్ నస్మా అల్-అల్హాన్"),
                LyricLine(11000L, "قلبي يغني مع رياح الصحراء", "నా హృదయం ఎడారి గాలులతో కలిసి పాడుతోంది", "ఖల్బీ యుఘన్నీ మఆ రియాహ్ అస్-సహ్రా"),
                LyricLine(23000L, "نور القمر يجمع القلوب", "చంద్రుని వెలుగు హృదయాలను కలుపుతోంది", "నూర్ అల్-ఖమర్ యజ్మా అల్-ఖులూబ్"),
                LyricLine(35000L, "الموسيقى لغة السلام", "సంగీతమే శాంతి భాష", "అల్-మూసీఖా లుఘత్ అస్-సలామ్")
            )
        ),
        Song(
            id = "ko_seoul_starlight",
            title = "Starlight In Seoul",
            artist = "Hana & Minjun",
            album = "Violet Seoul",
            movie = "K-Wave Live",
            musicDirector = "Park Ji-hoon",
            language = "Korean",
            category = "Pop",
            durationMs = 52_000L,
            coverKey = "global_orb",
            audioPreset = "east_asia_pentatonic",
            playCount = 5_120_000L,
            releaseYear = 2026L,
            sourceFormat = "Hi-Res Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "밤하늘 별빛이 우리를 비춰", "రాత్రి ఆకాశంలోని నక్షత్ర కాంతి మనపై పడుతోంది", "బామ్-హానుల్ బ్యోల్-బిచి ఉరీరుల్ బిచ్వో"),
                LyricLine(10000L, "너의 목소리가 노래가 되어", "నీ స్వరం ఒక అందమైన పాటలా మారింది", "నౌఎ మోక్సోరీగా నోరేగా ద్వెయో"),
                LyricLine(20000L, "이 순간을 영원히 기억해", "ఈ క్షణాన్ని ఎప్పటికీ గుర్తుంచుకో", "ఈ సుంగానుల్ యోంగ్-వోనీ గియోఖే"),
                LyricLine(30000L, "함께라면 어디든 빛나는 밤", "మనం కలిసి ఉంటే ఎక్కడైనా వెలిగే రాత్రి", "హామ్-క్కెరామ్యోన్ ఓదీదున్ బిత్నానున్ బామ్"),
                LyricLine(41000L, "음악 속에서 다시 만나", "సంగీతం మధ్య మనం మళ్ళీ కలుద్దాం", "ఉమాక్ సోగెసో దాసీ మన్నా")
            )
        ),
        Song(
            id = "ja_tokyo_sakura",
            title = "Sakura Ame",
            artist = "Ren Takahashi",
            album = "Kyoto Dawn",
            movie = "Midnight Train",
            musicDirector = "Yuki Sato",
            language = "Japanese",
            category = "Melody",
            durationMs = 52_000L,
            coverKey = "acoustic_rain",
            audioPreset = "east_asia_pentatonic",
            playCount = 2_840_000L,
            releaseYear = 2025L,
            sourceFormat = "Lossless Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "桜の雨が静かに降る夜", "సకురా పూల వాన నిశ్శబ్దంగా కురిసే రాత్రి", "సకురా నో అమే గా షిజుకా ని ఫురు యోరు"),
                LyricLine(11000L, "君の笑顔をそっと思い出す", "నీ చిరునవ్వును మెల్లగా గుర్తుచేసుకుంటున్నాను", "కిమి నో ఎగావో వో సొత్తో ఒమోయిదాసు"),
                LyricLine(22000L, "遠い空でも音は繋がる", "దూరపు ఆకాశంలో కూడా స్వరాలు కలుస్తాయి", "తోయీ సోరా డెమో ఒటో వా త్సునాగారు"),
                LyricLine(34000L, "心の中でずっと響いてる", "నా హృదయంలో అది ఎప్పటికీ మారుమోగుతోంది", "కొకోరో నో నాకా డె జుత్తో హిబీతేరు")
            )
        ),
        Song(
            id = "es_luna_violeta",
            title = "Luna Violeta",
            artist = "Mateo & Sofia",
            album = "Noches De Oro",
            movie = "Bailando",
            musicDirector = "Carlos Vega",
            language = "Spanish",
            category = "Romantic",
            durationMs = 52_000L,
            coverKey = "global_orb",
            audioPreset = "arabic_spanish_phrygian",
            playCount = 3_950_000L,
            releaseYear = 2026L,
            sourceFormat = "Hi-Res Stereo · 48 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "Bajo la luna violeta cantamos", "ఊదారంగు చంద్రుని క్రింద మనం పాడుతున్నాము", "బాహో లా లూనా వియోలెటా కాంతామోస్"),
                LyricLine(11000L, "Tu sonrisa ilumina mi corazón", "నీ చిరునవ్వు నా హృదయాన్ని వెలిగిస్తోంది", "తూ సోన్రీసా ఇలుమినా మి కొరాజోన్"),
                LyricLine(22000L, "La música nos une sin fronteras", "సంగీతం సరిహద్దులు లేకుండా మనల్ని కలుపుతుంది", "లా మూసికా నోస్ యూనే సిన్ ఫ్రొంటెరాస్"),
                LyricLine(34000L, "Baila conmigo hasta el amanecer", "తెల్లవారే వరకు నాతో కలిసి నాట్యం చేయి", "బైలా కొన్మిగో అస్తా ఎల్ అమనెసేర్")
            )
        ),
        Song(
            id = "fr_etoile_paris",
            title = "Étoile de Minuit",
            artist = "Claire Laurent",
            album = "Seine Nocturne",
            movie = "Chanson Moderne",
            musicDirector = "Lucas Moreau",
            language = "French",
            category = "Independent",
            durationMs = 52_000L,
            coverKey = "acoustic_rain",
            audioPreset = "ballad_warm",
            playCount = 1_510_000L,
            releaseYear = 2025L,
            sourceFormat = "Stereo PCM · 44.1 kHz",
            lyricsLines = listOf(
                LyricLine(0L, "Sous les lumières douces de Paris", "పారిస్ యొక్క మృదువైన వెలుగుల క్రింద", "సూ లే లుమియేర్ డూస్ డ పారీ"),
                LyricLine(11000L, "Une mélodie traverse la nuit", "ఒక మధుర స్వరం రాత్రంతా వ్యాపిస్తోంది", "యున్ మెలొడీ ట్రావెర్స్ లా నుయి"),
                LyricLine(22000L, "Nos cœurs battent sur le même refrain", "మన హృదయాలు ఒకే రాగానికి కొట్టుకుంటున్నాయి", "నో కేర్ బాట్ సూర్ ల మేమ్ రెఫ్రెయిన్"),
                LyricLine(34000L, "La musique reste jusqu'au matin", "ఈ సంగీతం ఉదయం వరకు మనతోనే ఉంటుంది", "లా మ్యూజిక్ రెస్ట్ జుస్కో మాటైన్")
            )
        )
    )

    val starterArtists: List<Artist> = listOf(
        Artist("art_kavyasri", name = "Kavyasri Rao", primaryLanguage = "Telugu", bio = "Modern Telugu playback vocalist blending classical ragas with ambient cinema soundscapes.", coverKey = "telugu_lamps", monthlyListeners = 2_400_000L),
        Artist("art_aarav", name = "Aarav Mehta", primaryLanguage = "Hindi", bio = "Romantic Hindi composer and singer crafting velvet late-night ballads.", coverKey = "acoustic_rain", monthlyListeners = 4_100_000L),
        Artist("art_nova", name = "Nova Ellis", primaryLanguage = "English", bio = "Independent synth-pop producer known for atmospheric global anthems.", coverKey = "global_orb", monthlyListeners = 6_300_000L),
        Artist("art_karthik", name = "Karthik N", primaryLanguage = "Tamil", bio = "Soulful South Indian vocalist specializing in monsoon melodies.", coverKey = "acoustic_rain", monthlyListeners = 2_900_000L),
        Artist("art_hana", name = "Hana & Minjun", primaryLanguage = "Korean", bio = "Chart-topping Seoul duo blending pentatonic hooks with crisp electronic drums.", coverKey = "global_orb", monthlyListeners = 7_200_000L),
        Artist("art_ren", name = "Ren Takahashi", primaryLanguage = "Japanese", bio = "Minimalist Kyoto pianist and singer capturing urban twilight nostalgia.", coverKey = "acoustic_rain", monthlyListeners = 3_150_000L),
        Artist("art_tariq", name = "Tariq Mansour", primaryLanguage = "Arabic", bio = "Global fusion artist merging acoustic oud melodies with contemporary beats.", coverKey = "global_orb", monthlyListeners = 1_850_000L),
        Artist("art_mateo", name = "Mateo & Sofia", primaryLanguage = "Spanish", bio = "Latin acoustic duo bringing warm nocturnal rhythms worldwide.", coverKey = "telugu_lamps", monthlyListeners = 4_650_000L)
    )
}
