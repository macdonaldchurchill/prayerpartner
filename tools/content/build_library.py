"""Source of the launch content library (decision D9). Writes core/content/src/main/assets/content/library.json.

Every reference is checked by the core:content unit tests against the bundled Bible database.
Usage: python3 -I tools/content/build_library.py core/content/src/main/assets/content/library.json
"""
import json, sys
T = dict(PW="PROVISION_AND_WORK", HH="HEALING_AND_HEALTH", FR="FAMILY_AND_RELATIONSHIPS", GD="GUIDANCE_AND_DECISIONS",
         PA="PEACE_AND_ANXIETY", SL="SALVATION_OF_A_LOVED_ONE", BW="BREAKTHROUGH_AND_WAITING", OT="OTHER")
passages = []
def p(theme, ref, length, intro):
    passages.append(dict(id=f"p{len(passages)+1:03d}", ref=ref, themes=[T[theme]] if theme else [], length=length, intro=intro))
M, S = "MEDIUM", "SHORT"
# Provision and work
p("PW","MAT 6:25-34",M,"Jesus teaches His followers not to be consumed by worry about food and clothing, but to seek God's kingdom first.")
p("PW","PHP 4:10-19",M,"Paul thanks the church in Philippi for their gift and shares the secret of contentment he learned in plenty and in need.")
p("PW","DEU 8:11-18",M,"Before Israel enters the promised land, Moses reminds the people to remember the LORD as the giver of every good thing.")
p("PW","PSA 37:3-6",S,"David encourages God's people to trust, delight in the LORD and commit their way to Him.")
p("PW","PRO 16:3",S,"A proverb about entrusting our plans and work to the LORD.")
p("PW","COL 3:23-24",S,"Paul encourages believers to do their daily work wholeheartedly, as service to the Lord.")
# Healing and health
p("HH","MRK 5:25-34",M,"A woman who had suffered for twelve years reaches out in faith to touch Jesus' clothes.")
p("HH","PSA 103:1-5",M,"David calls his whole being to bless the LORD and remember all His benefits.")
p("HH","LUK 17:11-19",M,"Ten men with leprosy cry out to Jesus for mercy, and one returns to give thanks.")
p("HH","JAS 5:14-16",S,"James encourages the sick to call for the elders of the church to pray over them.")
p("HH","PSA 41:1-3",S,"A psalm of David about the LORD's care for His people in times of weakness and illness.")
p("HH","JER 17:14",S,"The prophet Jeremiah turns to the LORD as the one who heals and saves.")
# Family and relationships
p("FR","1CO 13:4-8",M,"Paul describes the patient, kind and enduring love that God gives His people.")
p("FR","COL 3:12-17",M,"Paul describes how God's chosen people are to clothe themselves with compassion, forgiveness and love.")
p("FR","PSA 127:1-5",M,"A song of ascents reminding us that a household is built and kept by the LORD.")
p("FR","EPH 4:31-32",S,"Paul urges believers to put away bitterness and to be kind and forgiving, as God in Christ forgave them.")
p("FR","JOS 24:15",S,"Near the end of his life, Joshua declares how he and his household will live.")
p("FR","ROM 12:10",S,"Paul encourages believers to love one another deeply and honour one another.")
# Guidance and decisions
p("GD","PRO 3:1-8",M,"A father urges his child to hold on to God's teaching and to trust the LORD with all their heart.")
p("GD","PSA 25:4-10",M,"David asks the LORD to show him His ways and lead him in His truth.")
p("GD","PSA 32:6-11",M,"David encourages the faithful to pray, and records the LORD's promise to instruct and guide.")
p("GD","PRO 3:5-6",S,"A well-loved proverb about trusting the LORD rather than our own understanding.")
p("GD","JAS 1:5",S,"James encourages anyone who lacks wisdom to ask God, who gives generously.")
p("GD","ISA 30:21",S,"Isaiah speaks of God's people hearing His direction as they walk.")
# Peace and anxiety
p("PA","PHP 4:4-9",M,"Paul, writing from imprisonment, invites believers to rejoice, pray about everything and receive God's peace.")
p("PA","PSA 46:1-11",M,"A psalm declaring that God is our refuge and strength, ending with the call to be still.")
p("PA","PSA 23:1-6",M,"David's psalm of the LORD as the shepherd who leads, restores and stays with His sheep.")
p("PA","1PE 5:6-7",S,"Peter invites believers to humble themselves before God and cast all their anxieties on Him.")
p("PA","JHN 14:27",S,"On the night before His death, Jesus gives His disciples His peace.")
p("PA","ISA 26:3-4",S,"Isaiah describes the peace of those whose minds are fixed on the LORD.")
# Salvation of a loved one
p("SL","LUK 15:1-7",M,"Jesus tells the parable of a shepherd who leaves ninety-nine sheep to search for the one that is lost.")
p("SL","LUK 15:17-24",M,"In the parable of the lost son, a father runs to welcome his returning child.")
p("SL","JHN 3:16-21",M,"Jesus explains to Nicodemus that God sent His Son into the world to save it.")
p("SL","2PE 3:9",S,"Peter explains that the Lord is patient, not wanting anyone to perish.")
p("SL","1TI 2:3-4",S,"Paul writes that God desires all people to be saved and to come to the knowledge of the truth.")
p("SL","ACT 16:30-31",S,"A jailer in Philippi asks Paul and Silas what he must do to be saved.")
# Breakthrough and waiting
p("BW","ISA 40:27-31",M,"Isaiah answers the weary who feel unseen: the LORD does not grow tired, and He renews those who wait for Him.")
p("BW","LAM 3:19-26",M,"In a time of deep sorrow, the writer of Lamentations remembers the LORD's faithfulness and mercies.")
p("BW","LUK 18:1-8",M,"Jesus tells a parable about a persistent widow to show that we should always pray and not lose heart.")
p("BW","PSA 27:13-14",S,"David ends his psalm with confidence and a call to wait for the LORD.")
p("BW","HAB 2:3",S,"The LORD answers the prophet Habakkuk about waiting for what He has revealed.")
p("BW","GAL 6:9",S,"Paul encourages believers not to grow weary in doing good.")
# Other
p("OT","EPH 3:14-21",M,"Paul kneels in prayer for the church, asking that they would know the depth of Christ's love.")
p("OT","MAT 7:7-11",M,"Jesus teaches His followers to ask, seek and knock, trusting the goodness of their Father.")
p("OT","PSA 121:1-8",M,"A song of ascents for travellers, looking to the LORD who keeps and watches over His people.")
p("OT","1TH 5:16-18",S,"Paul gives short instructions about joy, prayer and thanksgiving.")
p("OT","ROM 12:12",S,"Paul encourages believers to be joyful in hope, patient in trouble and faithful in prayer.")
p("OT","PSA 55:22",S,"David encourages God's people to cast their burdens on the LORD.")

# Second set per theme (plan target: about 12 per theme)
p("PW","1KI 17:8-16",M,"During a famine, the LORD sends Elijah to a widow whose small supply of flour and oil does not run out.")
p("PW","2CO 9:6-11",M,"Paul writes that God is able to make all grace abound, so His people have what they need for every good work.")
p("PW","PSA 104:10-15",M,"A psalm describing how God waters the earth and gives food to every living thing.")
p("PW","GEN 22:13-14",S,"Abraham names the place where God provided: 'The LORD will provide.'")
p("PW","PSA 145:15-16",S,"David writes that the eyes of all look to the LORD, who opens His hand and satisfies them.")
p("PW","PSA 90:17",S,"Moses prays that the favour of the Lord would rest on God's people and establish the work of their hands.")
p("HH","MRK 10:46-52",M,"Blind Bartimaeus calls out to Jesus by the roadside and will not be silenced.")
p("HH","JHN 5:5-9",M,"By the pool of Bethesda, Jesus meets a man who had been ill for thirty-eight years.")
p("HH","LUK 5:12-16",M,"A man covered with leprosy asks Jesus to make him clean, and Jesus reaches out and touches him.")
p("HH","ISA 53:4-5",S,"Isaiah describes the suffering servant who bore our griefs and by whose wounds we are healed.")
p("HH","EXO 15:26",S,"After the people are given sweet water in the wilderness, the LORD reveals Himself as the LORD who heals.")
p("HH","MAT 8:16-17",S,"Matthew records Jesus healing all who were sick, fulfilling Isaiah's words.")
p("FR","GEN 50:15-21",M,"After their father's death, Joseph reassures the brothers who had wronged him and promises to care for them.")
p("FR","RUT 1:14-18",M,"Ruth chooses to stay with her mother-in-law Naomi and to make Naomi's people and God her own.")
p("FR","1PE 3:8-12",M,"Peter urges believers to be like-minded, compassionate and humble, and to bless rather than repay evil.")
p("FR","PSA 133:1-3",S,"A song of ascents about how good it is when God's people live together in unity.")
p("FR","PRO 15:1",S,"A proverb about the power of a gentle answer.")
p("FR","EPH 6:1-4",S,"Paul gives instructions to children and to fathers about honour and gentle teaching.")
p("GD","1KI 3:5-12",M,"When the LORD invites young King Solomon to ask for anything, Solomon asks for a discerning heart.")
p("GD","PSA 119:105-111",M,"The psalmist calls God's word a lamp to his feet and a light to his path.")
p("GD","ACT 16:6-10",M,"Paul and his companions are redirected by the Spirit and called to Macedonia in a vision.")
p("GD","PSA 32:8",S,"The LORD's promise to instruct and teach in the way we should go.")
p("GD","PRO 16:9",S,"A proverb about our plans and the LORD who directs our steps.")
p("GD","PSA 37:23-24",S,"David writes that the LORD establishes the steps of those who delight in Him.")
p("PA","MRK 4:35-41",M,"Jesus calms a furious storm on the lake and asks His frightened disciples about their faith.")
p("PA","PSA 4:1-8",M,"David's evening psalm, ending with lying down in peace because the LORD keeps him safe.")
p("PA","PSA 56:3-11",M,"David writes about trusting God when he is afraid.")
p("PA","PSA 131:1-3",S,"A short song of ascents about a calmed and quieted soul.")
p("PA","2TH 3:16",S,"Paul's blessing that the Lord of peace would give peace at all times and in every way.")
p("PA","PSA 4:8",S,"David's words about lying down and sleeping in peace.")
p("SL","LUK 19:1-10",M,"Jesus calls Zacchaeus down from a tree and goes to his house, saying He came to seek and save the lost.")
p("SL","ROM 10:9-15",M,"Paul explains that everyone who calls on the name of the Lord will be saved.")
p("SL","EZK 34:11-16",M,"Through Ezekiel, the LORD promises to search for His scattered sheep and bring them home.")
p("SL","LUK 15:8-10",S,"Jesus tells of a woman who searches carefully for a lost coin, and the joy in heaven over one who repents.")
p("SL","ROM 10:1",S,"Paul shares his heart's desire and prayer for his people to be saved.")
p("SL","1TI 1:15",S,"Paul writes that Christ Jesus came into the world to save sinners.")
p("BW","GEN 21:1-7",M,"After many years of waiting, the LORD keeps His promise to Sarah and Abraham.")
p("BW","1SA 1:9-18",M,"Hannah pours out her heart to the LORD in the temple while she waits for a child.")
p("BW","ROM 5:1-5",M,"Paul writes that suffering produces perseverance, character and a hope that does not disappoint.")
p("BW","MIC 7:7",S,"The prophet Micah declares that he will watch and wait for the God of his salvation.")
p("BW","PSA 37:7",S,"David encourages God's people to rest in the LORD and wait patiently for Him.")
p("BW","HEB 10:35-36",S,"The letter to the Hebrews encourages believers not to throw away their confidence, but to endure.")
p("OT","JHN 17:20-26",M,"On the night before His death, Jesus prays for all who will believe in Him.")
p("OT","2TH 3:1-5",M,"Paul asks for prayer and expresses confidence that the Lord is faithful.")
p("OT","PSA 145:14-21",M,"David praises the LORD who upholds those who fall and is near to all who call on Him.")
p("OT","COL 4:2",S,"Paul encourages believers to devote themselves to prayer with thankfulness.")
p("OT","JER 32:17",S,"Jeremiah prays to the Lord GOD, for whom nothing is too hard.")
p("OT","PSA 3:3",S,"David calls the LORD his shield, his glory and the one who lifts up his head.")
# General (all themes) - medium
for ref, intro in [
 ("PSA 91:1-8","A psalm about the security of those who dwell in the shelter of the Most High."),
 ("PSA 139:1-10","David marvels that the LORD knows him completely and is present wherever he goes."),
 ("PSA 34:1-8","David praises the LORD who answered him and invites others to taste and see His goodness."),
 ("PSA 62:1-8","David waits quietly for God alone and encourages the people to pour out their hearts to Him."),
 ("PSA 63:1-8","Written in the wilderness of Judah, David's psalm of longing for God."),
 ("PSA 16:5-11","David rejoices in the LORD as his portion and the one who shows him the path of life."),
 ("PSA 86:1-7","David asks the LORD to hear his prayer in a day of trouble."),
 ("ISA 41:8-13","Through Isaiah, the LORD reassures His servant Israel that He is with them and will help them."),
 ("ISA 43:1-5","The LORD speaks to His people, whom He created and redeemed, through waters and fire."),
 ("ISA 55:6-11","Isaiah invites people to seek the LORD and describes how His word, like rain, accomplishes His purpose."),
 ("JER 29:10-14","Jeremiah writes to the exiles in Babylon about the LORD's plans and His invitation to seek Him."),
 ("ROM 8:31-39","Paul declares that nothing in all creation can separate believers from the love of God in Christ."),
 ("ROM 8:24-28","Paul writes about hope, and the Spirit who helps us in our weakness when we pray."),
 ("HEB 11:1-6","The letter to the Hebrews describes faith and those who drew near to God by it."),
 ("HEB 10:19-25","Believers are invited to draw near to God with confidence and to hold fast to their hope."),
 ("JHN 15:1-8","Jesus describes Himself as the vine and His disciples as branches who remain in Him."),
 ("JHN 10:11-16","Jesus calls Himself the good shepherd who knows His sheep and lays down His life for them."),
 ("MAT 6:5-13","In the Sermon on the Mount, Jesus teaches His disciples how to pray."),
 ("LUK 11:5-13","Jesus teaches about bold, persistent prayer and the Father's good gifts."),
 ("1JN 4:7-12","John writes that love comes from God, and that God's love is made complete in us."),
 ("EPH 6:10-18","Paul describes the armour of God and urges believers to pray at all times in the Spirit."),
 ("2CO 4:7-18","Paul describes treasure in jars of clay and fixing our eyes on what is unseen and eternal."),
 ("PSA 40:1-5","David remembers waiting patiently for the LORD, who heard his cry."),
 ("PSA 42:1-5","The psalmist longs for God like a deer for streams of water and speaks hope to his own soul."),
 ("PSA 73:23-28","Asaph finds that nearness to God is his good, even when his strength fails."),
 ("PSA 130:1-8","A song of ascents crying out from the depths and waiting for the LORD more than watchmen wait for the morning."),
 ("NUM 6:22-27","The LORD gives Aaron and his sons the words with which to bless the people."),
 ("JOS 1:5-9","The LORD encourages Joshua to be strong and courageous as he leads the people."),
 ("1KI 18:41-45","After a long drought, Elijah prays persistently until a small cloud rises from the sea and rain comes."),
 ("JAS 5:13-18","James encourages prayer in every situation and points to Elijah, who prayed for rain."),
]: p(None, ref, M, intro)
for ref, intro in [
 ("PSA 46:10","God's call to His people to be still and know that He is God."),
 ("ECC 11:3","The Teacher observes that when clouds are full of rain, they empty themselves on the earth."),
 ("PHP 4:6-7","Paul invites believers to bring every concern to God in prayer with thanksgiving."),
 ("ROM 15:13","Paul prays that the God of hope will fill believers with joy and peace."),
 ("ZEP 3:17","The prophet Zephaniah describes the LORD rejoicing over His people."),
 ("PSA 118:24","A line from a psalm of thanksgiving celebrating the day the LORD has made."),
 ("MAT 11:28-30","Jesus invites the weary and burdened to come to Him for rest."),
 ("DEU 31:8","Moses encourages Joshua that the LORD goes before him and will not leave him."),
 ("JER 33:3","The LORD invites Jeremiah, while he is confined, to call to Him."),
 ("HEB 4:16","Believers are invited to approach God's throne of grace with confidence."),
 ("1JN 5:14-15","John writes about the confidence we have when we pray according to God's will."),
 ("PSA 5:3","David describes bringing his requests to the LORD in the morning and waiting expectantly."),
 ("MRK 11:24","Jesus teaches His disciples about believing prayer."),
 ("LAM 3:22-23","The writer of Lamentations remembers that the LORD's mercies are new every morning."),
 ("2CO 12:9","The Lord answers Paul that His grace is sufficient and His power is made perfect in weakness."),
]: p(None, ref, S, intro)

praise = [dict(id=f"pr{i+1:02d}", ref=r, shortRef=s) for i, (r, s) in enumerate([
 ("PSA 8","PSA 8:1-4"),("PSA 19:1-6","PSA 19:1-2"),("PSA 135:1-7","PSA 135:1-3"),("PSA 29","PSA 29:1-2"),
 ("PSA 33:1-9","PSA 33:1-4"),("PSA 36:5-10","PSA 36:5-7"),("PSA 47","PSA 47:1-2"),("PSA 66:1-9","PSA 66:1-4"),
 ("PSA 84","PSA 84:1-2"),("PSA 92:1-8","PSA 92:1-4"),("PSA 93","PSA 93:1-2"),("PSA 95:1-6","PSA 95:1-3"),
 ("PSA 96","PSA 96:1-3"),("PSA 98","PSA 98:1-3"),("PSA 99","PSA 99:1-3"),("PSA 100","PSA 100:1-3"),
 ("PSA 134","PSA 134:1-2"),("PSA 104:24-35","PSA 104:33-34"),("PSA 113","PSA 113:1-3"),("PSA 117","PSA 117"),
 ("PSA 145:1-13","PSA 145:1-3"),("PSA 146","PSA 146:1-2"),("PSA 147:1-11","PSA 147:1-3"),("PSA 148","PSA 148:1-4"),
 ("PSA 150","PSA 150:1-2"),
])]
thanks = [dict(id=f"th{i+1:02d}", ref=r, shortRef=s) for i, (r, s) in enumerate([
 ("PSA 9:1-10","PSA 9:1-2"),("PSA 30","PSA 30:11-12"),("PSA 65:9-13","PSA 65:9-10"),("PSA 107:1-9","PSA 107:1-3"),
 ("PSA 116:1-9","PSA 116:1-2"),("PSA 118:21-29","PSA 118:28-29"),("PSA 136:1-9","PSA 136:1-3"),("PSA 138","PSA 138:1-3"),
 ("PSA 111","PSA 111:1-4"),("PSA 105:1-4","PSA 105:1-3"),("PSA 126","PSA 126:1-3"),("1CH 16:8-14","1CH 16:8-9"),
])]

def items(prefix, rows):
    return [dict(id=f"{prefix}{i+1:02d}", themes=[T[t]] if t else [], sessions=list(s), text=x) for i, (t, s, x) in enumerate(rows)]
ALL = ()
MO, AF, EV = ("MORNING",), ("AFTERNOON",), ("EVENING",)
opening = items("o", [
 ("PW", ALL, "Faithful Father, You know every need before I speak it. As I come to You about my work and provision, quiet my worry and teach me to trust Your care. Lead me through this time of prayer."),
 ("PW", ALL, "Lord, You are the giver of every good thing. I bring my livelihood and my labour before You again today. Help me to seek You first, and to rest in Your provision as I pray."),
 ("HH", ALL, "Compassionate Lord, You see every weakness and every pain. I come to You with this need for healing. Draw near to me now, and fill this time of prayer with Your comfort and strength."),
 ("HH", ALL, "Gracious God, my body and my life are in Your hands. As I bring this request for healing before You, steady my heart and help me to rest in Your care."),
 ("FR", ALL, "Loving Father, You set us in families and friendships. I bring the people I love before You today. Soften every heart, beginning with my own, and guide me as I pray."),
 ("FR", ALL, "Lord of peace, You know the joys and the hurts in my relationships. I come to You for love, patience and wisdom. Meet me in this time of prayer."),
 ("GD", ALL, "Wise and faithful God, I come to You with a decision I cannot see clearly. Quiet the many voices around me so that I may listen for You as I pray."),
 ("GD", ALL, "Lord, You know the way ahead of me. I lay my plans before You today. Give me a teachable heart and the patience to follow where You lead."),
 ("PA", ALL, "Prince of Peace, my mind has been restless and my heart heavy. I come to You now. Slow my breathing, settle my thoughts and let me rest in Your presence."),
 ("PA", ALL, "Lord, You hold all things together. I bring my fears and worries to You and set them down before You. Fill this moment with Your peace as I pray."),
 ("SL", ALL, "Merciful Father, You love the one I am praying for more than I ever could. I bring them before You again today. Hear my prayer and draw them near to You."),
 ("SL", ALL, "Good Shepherd, You seek those who are far away. I lift up my loved one to You. Give me patience, love and faith as I keep praying for them."),
 ("BW", ALL, "Faithful God, I have been waiting and praying for a long time. Renew my strength today. Help me to keep bringing this request to You with hope."),
 ("BW", ALL, "Lord, You are never late and never weary. As I wait for You, steady my heart and keep me faithful in prayer."),
 ("OT", ALL, "Heavenly Father, I come to You with the request You have placed on my heart. Thank You that I can speak with You. Lead me in this time of prayer."),
 ("OT", ALL, "Lord, here I am again, bringing this matter before You. Teach me to pray, and help me to listen as well as to speak."),
 (None, MO, "Father, thank You for the gift of this new morning. Before the day begins, I come to be with You. Prepare my heart to read Your word, to praise You and to pray."),
 (None, MO, "Lord, at the start of this day I turn my thoughts to You. Let this first hour belong to You, and let Your presence go with me into everything that follows."),
 (None, MO, "Good morning, Lord. I come with a quiet heart and an open hand. Speak to me through Your word and keep me close to You today."),
 (None, AF, "Lord, in the middle of this busy day I pause to be with You again. Gather my scattered thoughts and bring me back to the request I am trusting You with."),
 (None, AF, "Father, thank You for carrying me through the morning. As I stop for these few minutes, renew my focus and my faith."),
 (None, AF, "Lord, I step aside from my work to come before You. Quiet my mind for these moments and let me rest in You."),
 (None, EV, "Father, as this day draws to a close, I come to rest in Your presence. Thank You for being with me today. Hear my prayer tonight."),
 (None, EV, "Lord, I bring the whole of this day to You: what went well, what was hard and what is still unfinished. Settle my heart as I pray."),
 (None, EV, "Faithful God, before I sleep I come to You again. Let me end this day trusting You with everything I cannot carry."),
])
closing = items("c", [
 (None, MO, "Thank You, Lord, for meeting me this morning. Go before me today. Help me to trust You in every task and every conversation, and to remember that this request is in Your hands. Amen."),
 (None, MO, "Father, I carry Your word with me into this day. Keep my heart thankful and my mind at peace. Your will be done. Amen."),
 (None, MO, "Lord, thank You for Your faithfulness. As I go into the day, let my trust in You be steady, whatever I face. Amen."),
 (None, AF, "Thank You, Lord, for this pause with You. Strengthen me for the rest of the day, and keep my heart turned towards You. Amen."),
 (None, AF, "Father, I leave this request with You again. Give me patience and peace for the hours ahead. Amen."),
 (None, AF, "Lord, thank You that You are with me in the ordinary moments of this day. Keep me close to You. Amen."),
 (None, EV, "Thank You, Father, for Your care today. I rest in You tonight and leave my request in Your hands. Grant me peaceful sleep. Amen."),
 (None, EV, "Lord, forgive what I got wrong today and thank You for every good gift. I lie down trusting You. Amen."),
 (None, EV, "Faithful God, as the day ends, I give You thanks. Keep watch over me and those I love tonight. Amen."),
])
stillness = items("s", [
 (None, MO, "Be still, and know that I am God. Sit comfortably and let your breathing slow. Think about the passage you have just read. When your mind wanders, gently bring it back to God's presence."),
 (None, MO, "These minutes are for listening rather than speaking. Rest before God. Let one word or phrase from today's Scripture stay with you."),
 (None, MO, "Set aside the plans for the day. You do not need to do anything now except be still before God."),
 (None, AF, "Take a short pause from everything around you. Breathe slowly and remember that God is with you here."),
 (None, AF, "For these few minutes, let the busyness of the day wait. Be still and rest in God's presence."),
 (None, AF, "Close your eyes if you wish. Let the words you have read settle in your heart."),
 (None, EV, "The day is nearly over. Sit quietly before God and let the noise of the day fade."),
 (None, EV, "Be still and remember that God has been with you all day. Rest in His presence."),
 (None, EV, "Let go of what you cannot finish tonight. Be still and know that He is God."),
])
personal = items("q", [
 (None, MO, "Now speak to your Father. Tell Him what is in your heart. You do not need perfect words. Bring your request before Him and tell Him what you are trusting Him for today."),
 (None, MO, "Talk to God about your request as you would to a loving father. Share your hopes, your fears and what you need from Him today."),
 (None, MO, "Bring your request to God once more. Tell Him honestly how you feel about it this morning, and ask Him for what you need to keep trusting."),
 (None, AF, "Take a few minutes to speak to God about your request. Tell Him how the day is going and what is on your mind."),
 (None, AF, "Bring your request before God again. Short, honest words are enough."),
 (None, AF, "Speak to your Father about what you are trusting Him for. Tell Him where you need His help this afternoon."),
 (None, EV, "Tell God about your day, the good and the difficult. Then bring your request to Him again before you rest."),
 (None, EV, "Speak to your Father freely. Share your gratitude, your concerns and your hope for the request you carry."),
 (None, EV, "Before you sleep, place your request in God's hands once more. Tell Him what is in your heart tonight."),
])
meditation = items("m", [
 ("PW", ALL, "What does this passage show you about how God cares for your daily needs?"),
 ("PW", ALL, "Where is God inviting you to trust Him instead of worrying about provision?"),
 ("HH", ALL, "What does this passage reveal about God's compassion towards those who suffer?"),
 ("HH", ALL, "How can you bring your weakness to God today, as the people in this passage did?"),
 ("FR", ALL, "Which words in this passage could shape how you speak to the people you love today?"),
 ("FR", ALL, "Where might God be inviting you to forgive, to be patient or to show kindness?"),
 ("GD", ALL, "What does this passage teach about listening to God before you decide?"),
 ("GD", ALL, "Which part of your decision do you most need to entrust to God?"),
 ("PA", ALL, "Which phrase from this passage can you hold on to when worry returns?"),
 ("PA", ALL, "What would it look like to hand your anxieties to God today?"),
 ("SL", ALL, "What does this passage show you about God's heart for those who are far from Him?"),
 ("SL", ALL, "How does God's patience in this passage encourage you to keep praying?"),
 ("BW", ALL, "What does this passage say to you about waiting and not giving up?"),
 ("BW", ALL, "How might God be strengthening you while you wait?"),
 ("OT", ALL, "What is God saying to you through this passage today?"),
 ("OT", ALL, "Which word or phrase stands out to you, and why?"),
 (None, ALL, "Read the passage again slowly. Which word or phrase stays with you?"),
 (None, ALL, "What does this passage teach you about who God is?"),
 (None, ALL, "How does this passage speak to the request you are bringing to God?"),
 (None, ALL, "Is there a promise, a warning or an invitation here for you today?"),
 (None, ALL, "How might this passage change the way you pray today?"),
 (None, ALL, "What would it look like to live out this passage today?"),
])

# Traditional hymns for the praise stage, alongside the Psalms. Opening stanzas (and refrain).
def h(title, author, year, sessions, *stanzas):
    return dict(title=title, author=author, year=year, sessions=list(sessions), stanzas=list(stanzas))
hymn_rows = [
 h("Holy, Holy, Holy", "Reginald Heber", 1826, MO,
   "Holy, holy, holy! Lord God Almighty!\nEarly in the morning our song shall rise to Thee;\nHoly, holy, holy! merciful and mighty!\nGod in three Persons, blessed Trinity!"),
 h("Amazing Grace", "John Newton", 1779, ALL,
   "Amazing grace! how sweet the sound\nThat saved a wretch like me!\nI once was lost, but now am found,\nWas blind, but now I see.",
   "'Twas grace that taught my heart to fear,\nAnd grace my fears relieved;\nHow precious did that grace appear\nThe hour I first believed!"),
 h("All Hail the Power of Jesus' Name", "Edward Perronet", 1779, ALL,
   "All hail the power of Jesus' name!\nLet angels prostrate fall;\nBring forth the royal diadem,\nAnd crown Him Lord of all."),
 h("Praise to the Lord, the Almighty", "Joachim Neander, translated by Catherine Winkworth", 1863, ALL,
   "Praise to the Lord, the Almighty, the King of creation!\nO my soul, praise Him, for He is thy health and salvation!\nAll ye who hear, now to His temple draw near;\nPraise Him in glad adoration."),
 h("To God Be the Glory", "Fanny Crosby", 1875, ALL,
   "To God be the glory, great things He hath done;\nSo loved He the world that He gave us His Son,\nWho yielded His life an atonement for sin,\nAnd opened the life-gate that all may go in.",
   "Praise the Lord, praise the Lord, let the earth hear His voice!\nPraise the Lord, praise the Lord, let the people rejoice!\nO come to the Father, through Jesus the Son,\nAnd give Him the glory, great things He hath done."),
 h("Blessed Assurance", "Fanny Crosby", 1873, ALL,
   "Blessed assurance, Jesus is mine!\nO what a foretaste of glory divine!\nHeir of salvation, purchase of God,\nBorn of His Spirit, washed in His blood.",
   "This is my story, this is my song,\nPraising my Saviour all the day long;\nThis is my story, this is my song,\nPraising my Saviour all the day long."),
 h("Crown Him with Many Crowns", "Matthew Bridges", 1851, ALL,
   "Crown Him with many crowns,\nThe Lamb upon His throne;\nHark! how the heavenly anthem drowns\nAll music but its own!\nAwake, my soul, and sing\nOf Him who died for thee,\nAnd hail Him as thy matchless King\nThrough all eternity."),
 h("O for a Thousand Tongues to Sing", "Charles Wesley", 1739, ALL,
   "O for a thousand tongues to sing\nMy great Redeemer's praise,\nThe glories of my God and King,\nThe triumphs of His grace!"),
 h("Come, Thou Fount of Every Blessing", "Robert Robinson", 1758, ALL,
   "Come, Thou Fount of every blessing,\nTune my heart to sing Thy grace;\nStreams of mercy, never ceasing,\nCall for songs of loudest praise.\nTeach me some melodious sonnet,\nSung by flaming tongues above;\nPraise the mount! I'm fixed upon it,\nMount of Thy redeeming love."),
 h("It Is Well with My Soul", "Horatio Spafford", 1873, ALL,
   "When peace, like a river, attendeth my way,\nWhen sorrows like sea billows roll;\nWhatever my lot, Thou hast taught me to say,\nIt is well, it is well with my soul.",
   "It is well with my soul,\nIt is well, it is well with my soul."),
 h("What a Friend We Have in Jesus", "Joseph Scriven", 1855, ALL,
   "What a friend we have in Jesus,\nAll our sins and griefs to bear!\nWhat a privilege to carry\nEverything to God in prayer!\nO what peace we often forfeit,\nO what needless pain we bear,\nAll because we do not carry\nEverything to God in prayer!"),
 h("Now Thank We All Our God", "Martin Rinkart, translated by Catherine Winkworth", 1858, ALL,
   "Now thank we all our God,\nWith heart and hands and voices,\nWho wondrous things hath done,\nIn whom His world rejoices;\nWho from our mothers' arms\nHath blessed us on our way\nWith countless gifts of love,\nAnd still is ours today."),
 h("Praise God, from Whom All Blessings Flow", "Thomas Ken", 1674, ALL,
   "Praise God, from whom all blessings flow;\nPraise Him, all creatures here below;\nPraise Him above, ye heavenly host;\nPraise Father, Son, and Holy Ghost."),
 h("All People That on Earth Do Dwell", "William Kethe", 1561, ALL,
   "All people that on earth do dwell,\nSing to the Lord with cheerful voice;\nHim serve with mirth, His praise forth tell;\nCome ye before Him and rejoice."),
 h("Rock of Ages", "Augustus Toplady", 1776, ALL,
   "Rock of Ages, cleft for me,\nLet me hide myself in Thee;\nLet the water and the blood,\nFrom Thy wounded side which flowed,\nBe of sin the double cure,\nSave from wrath and make me pure."),
 h("Guide Me, O Thou Great Jehovah", "William Williams, translated by Peter Williams", 1771, ALL,
   "Guide me, O Thou great Jehovah,\nPilgrim through this barren land;\nI am weak, but Thou art mighty;\nHold me with Thy powerful hand.\nBread of heaven, bread of heaven,\nFeed me till I want no more;\nFeed me till I want no more."),
 h("Abide with Me", "Henry Francis Lyte", 1847, EV,
   "Abide with me; fast falls the eventide;\nThe darkness deepens; Lord, with me abide;\nWhen other helpers fail and comforts flee,\nHelp of the helpless, O abide with me."),
 h("Jesus, Lover of My Soul", "Charles Wesley", 1740, ALL,
   "Jesus, lover of my soul,\nLet me to Thy bosom fly,\nWhile the nearer waters roll,\nWhile the tempest still is high;\nHide me, O my Saviour, hide,\nTill the storm of life is past;\nSafe into the haven guide;\nO receive my soul at last!"),
 h("Count Your Blessings", "Johnson Oatman Jr.", 1897, ALL,
   "When upon life's billows you are tempest tossed,\nWhen you are discouraged, thinking all is lost,\nCount your many blessings, name them one by one,\nAnd it will surprise you what the Lord hath done.",
   "Count your blessings, name them one by one;\nCount your blessings, see what God hath done!\nCount your blessings, name them one by one,\nAnd it will surprise you what the Lord hath done."),
 h("Sweet Hour of Prayer", "William Walford", 1845, ALL,
   "Sweet hour of prayer! sweet hour of prayer!\nThat calls me from a world of care,\nAnd bids me at my Father's throne\nMake all my wants and wishes known.\nIn seasons of distress and grief,\nMy soul has often found relief,\nAnd oft escaped the tempter's snare\nBy thy return, sweet hour of prayer!"),
 h("Standing on the Promises", "R. Kelso Carter", 1886, ALL,
   "Standing on the promises of Christ my King,\nThrough eternal ages let His praises ring;\nGlory in the highest, I will shout and sing,\nStanding on the promises of God."),
 h("I Need Thee Every Hour", "Annie S. Hawks", 1872, ALL,
   "I need Thee every hour, most gracious Lord;\nNo tender voice like Thine can peace afford.",
   "I need Thee, O I need Thee;\nEvery hour I need Thee!\nO bless me now, my Saviour,\nI come to Thee."),
 h("'Tis So Sweet to Trust in Jesus", "Louisa M. R. Stead", 1882, ALL,
   "'Tis so sweet to trust in Jesus,\nJust to take Him at His word;\nJust to rest upon His promise;\nJust to know, Thus saith the Lord.",
   "Jesus, Jesus, how I trust Him!\nHow I've proved Him o'er and o'er!\nJesus, Jesus, precious Jesus!\nO for grace to trust Him more!"),
]
hymns = [dict(id=f"hy{i+1:02d}", **x) for i, x in enumerate(hymn_rows)]
library = dict(version=1, passages=passages, praise=praise, hymns=hymns, thanksgiving=thanks, openingPrayers=opening,
               closingPrayers=closing, stillnessIntros=stillness, personalPrompts=personal, meditationPrompts=meditation)
json.dump(library, open(sys.argv[1], "w"), indent=1, ensure_ascii=False)
print(len(passages), len(praise), len(hymns), len(thanks), len(opening), len(closing), len(stillness), len(personal), len(meditation))
