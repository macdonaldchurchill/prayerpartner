import type { CategoryId, SessionSlot } from "./types.ts";

/**
 * The prayers people hear and read. The owner's rules for every one of them:
 * a person alone, talking to their Father. Simple words, deep feelings, honest about life.
 * Every prayer has a short title and one Bible verse (World English Bible), quoted exactly inside “ ”.
 * Nothing is assumed about the person that they did not say, and nothing is promised on God's behalf.
 * Every line is recorded: after any change here, run `python3 scripts/voice.py`.
 */
export type Prayer = { title: string; ref: string; lines: [heart: string, word: string, ask: string] };

/** The voice reads this, then leaves room for the person to say their request in their own words. */
export const CARRYING = "This is what I am carrying.";

export const openers: Record<SessionSlot, string[]> = {
  morning: [
    "Father, good morning. You woke me up again today, and I do not want to rush past that. Thank You for one more day.",
    "Lord, before I pick up anything else today, I want to talk to You first.",
    "Father God, I am here. I do not have big words this morning. I only have my heart, and I am bringing it to You.",
    "Lord Jesus, it is a new day. I do not know what is inside it, but You do. So let me begin it with You.",
  ],
  afternoon: [
    "Father, the day is moving fast, and I nearly forgot to stop. Let me sit with You for a little while.",
    "Lord, I am in the middle of my day, and I need You here as much as I did this morning.",
    "Father God, so much is asking for me today. But right now, I am coming to You.",
    "Lord, some things went well today and some things did not. I am bringing all of it to You.",
  ],
  night: [
    "Father, the day is over, and it is quiet now. Thank You for bringing me to the end of it.",
    "Lord, I am tired, but I do not want to sleep without talking to You.",
    "Father God, I did not get everything right today. But I am here, and I am glad I can still come to You.",
    "Lord Jesus, thank You for today. For what I saw You do, and for what You did that I never noticed.",
  ],
};

export const closes: Record<SessionSlot, string[]> = {
  morning: [
    "Walk with me today, Lord. When I forget You in the rush, please do not let go of my hand. In Jesus’ name, Amen.",
    "I do not know how today will go. But I know who I am going with. Thank You, Father. In Jesus’ name, Amen.",
    "Let someone feel Your love through me today. I give You this day, and I give You me. In Jesus’ name, Amen.",
    "I am getting up now, Lord. I am still a little unsure, but I am not alone. In Jesus’ name, Amen.",
  ],
  afternoon: [
    "Help me finish this day well, Lord. Stay close to me in every hour that is left. In Jesus’ name, Amen.",
    "I am going back to my day now, Father. Please come with me. In Jesus’ name, Amen.",
    "Thank You for listening to me in the middle of everything. I feel less alone now. In Jesus’ name, Amen.",
    "I leave this with You, Lord. And if I pick it up again, please remind me that You have it. In Jesus’ name, Amen.",
  ],
  night: [
    "I am putting it down now, Father. You will be awake, so I can sleep. In Jesus’ name, Amen.",
    "Watch over me tonight, Lord, and over everyone I love. I leave tomorrow with You. In Jesus’ name, Amen.",
    "Thank You for loving me today, even on the parts I am not proud of. Let me rest in You. In Jesus’ name, Amen.",
    "If You wake me tomorrow, Lord, I will thank You again. For now, I rest in Your hands. In Jesus’ name, Amen.",
  ],
};

export const book: Record<CategoryId, Prayer[]> = {
  provision: [
    {
      title: "Father, I Am Worried About Tomorrow",
      ref: "Matthew 6:34",
      lines: [
        "Father, sometimes I count what I have, and I count what I need, and the two do not meet. I try to look strong. But inside, I am worried, and You know it.",
        "Your word says in Matthew 6:34, “Therefore don’t be anxious for tomorrow, for tomorrow will be anxious for itself.” Lord, that is hard for me. My mind keeps running ahead of You.",
        "So please give me what I need for today. Open a door for me, and give me the wisdom to use well what You put in my hands. And while I wait, keep me honest and keep me close to You.",
      ],
    },
    {
      title: "My God Will Supply Every Need",
      ref: "Philippians 4:19",
      lines: [
        "Lord, it is not easy to ask for help. I feel ashamed sometimes, even with You. But You have fed me on days when I did not know where the food would come from.",
        "Your word says in Philippians 4:19, “My God will supply every need of yours according to his riches in glory in Christ Jesus.” It says every need. Help me to believe it on the hard days too.",
        "Please provide, Father, in the way You know is best. And when You bless me, do not let me forget the person beside me who is still waiting.",
      ],
    },
    {
      title: "Lord, Bless the Work of My Hands",
      ref: "Colossians 3:23",
      lines: [
        "Father, I want to work, and I want my work to mean something. Some days I give my best and nobody sees it. Some days I wonder if my trying is enough.",
        "Your word says in Colossians 3:23, “And whatever you do, work heartily, as for the Lord, and not for men.” So if nobody else sees me, let it be enough that You do.",
        "Bless what my hands can do, Lord. Bring the right work and the right people my way. Give me strength when I am tired, and keep my heart clean when I am in a hurry.",
      ],
    },
    {
      title: "Thank You for What I Already Have",
      ref: "Hebrews 13:5",
      lines: [
        "Lord, I am always asking You for the next thing. Today I want to stop and look around. I am breathing. I have come this far. You did that, and I did not always say thank You.",
        "Your word says in Hebrews 13:5, “Be free from the love of money, content with such things as you have.” Father, I need money, but I do not want money to own me.",
        "Meet my needs, Lord. But give me a thankful heart first, so that if You bless me with more, it will not take me away from You.",
      ],
    },
  ],
  health: [
    {
      title: "Lord, Give Strength to the Weak",
      ref: "Isaiah 40:29",
      lines: [
        "Father, being unwell is heavy. It takes the body, and then it starts to take the hope too. Even small things can become big things.",
        "Your word says in Isaiah 40:29, “He gives power to the weak. He increases the strength of him who has no might.” Lord, that is what we need. We have reached the end of our own strength.",
        "Please bring healing, Father. Guide the doctors and the nurses, and let the medicine do its work. And on the days when healing feels slow, give us enough strength for that one day.",
      ],
    },
    {
      title: "Heal Me, O Lord",
      ref: "Jeremiah 17:14",
      lines: [
        "Lord, You made this body. You know every part of it, even the parts the doctors are still trying to understand. So I am bringing it back to the One who made it.",
        "Your word says in Jeremiah 17:14, “Heal me, O Yahweh, and I will be healed.” I am praying those same words now. I pray them for myself, and for anyone I love who is sick.",
        "Please heal, Father. Take away the pain. Give us good care, and help us to follow it. And whatever happens, do not let us feel that You have left us.",
      ],
    },
    {
      title: "His Grace Is Enough",
      ref: "2 Corinthians 12:9",
      lines: [
        "Father, I do not like being weak. I do not like needing help. I want to be the strong one. But today I cannot pretend, and I think You are not asking me to.",
        "Your word says in 2 Corinthians 12:9, “My grace is sufficient for you, for my power is made perfect in weakness.” So maybe this weak place is where I will know You best.",
        "Stay near, Lord. Heal what is hurting in the body, and in the mind too. Teach me to rest without feeling guilty, and to take help when You send it.",
      ],
    },
    {
      title: "God, I Am Scared",
      ref: "Isaiah 41:10",
      lines: [
        "God, can I be honest? I am scared. I think about what might happen, and my heart starts to beat fast. It is hard to say that to people, so I am saying it to You.",
        "Your word says in Isaiah 41:10, “Don’t you be afraid, for I am with you.” You did not say there would be nothing to fear. You said You would be with me.",
        "So be with me, Father. In the waiting, in the tests, and in the long nights. Please bring healing. And let Your peace reach me, even before the answer does.",
      ],
    },
  ],
  family: [
    {
      title: "Lord, Bring Peace to My Home",
      ref: "Romans 12:18",
      lines: [
        "Father, nobody can hurt me like the people I love. And if I am honest, nobody gets hurt by me like they do. Sometimes we are in the same house and still far apart.",
        "Your word says in Romans 12:18, “If it is possible, as much as it is up to you, be at peace with all men.” Lord, I cannot change everyone. But help me with my own part.",
        "Take the anger out of my voice. Help me to listen before I answer. Keep each of us safe, and let Your peace come and live with us.",
      ],
    },
    {
      title: "Teach Me to Love When It Is Hard",
      ref: "1 Corinthians 13:4",
      lines: [
        "Lord, loving people is easy when they are kind to me. It is much harder when they are not. I have kept score. I have stayed quiet just to make someone feel it.",
        "Your word says in 1 Corinthians 13:4, “Love is patient and is kind.” Father, I am not always patient, and I am not always kind. Yet You are both of these with me, every day.",
        "Teach me to love the way You love me. Show me when to speak and when to be quiet. And help me to say sorry first, even when my pride says no.",
      ],
    },
    {
      title: "Father, Help Me to Forgive",
      ref: "Ephesians 4:32",
      lines: [
        "Father, I am still hurt. I say that I am fine, but when I remember it, it feels new again. I am tired of carrying this, but I do not know how to put it down.",
        "Your word says in Ephesians 4:32, “And be kind to one another, tender hearted, forgiving each other, just as God also in Christ forgave you.” You have forgiven me for so much.",
        "Help me to forgive, Lord, even if I must do it a little at a time. Heal what was broken. Where trust is gone, give us wisdom. And do not let my heart grow hard.",
      ],
    },
    {
      title: "Watch Over the People I Love",
      ref: "Psalm 121:7",
      lines: [
        "Lord, I love these people so much that it scares me. I cannot be everywhere. I cannot protect them from everything. Some nights I lie awake and think about them.",
        "Your word says in Psalm 121:7, “Yahweh will keep you from all evil. He will keep your soul.” Father, please keep them. You see them when I cannot.",
        "Be with them where they are right now. Give them good friends and a safe road home. And let them know they are loved, by me, and even more by You.",
      ],
    },
  ],
  guidance: [
    {
      title: "God, I Do Not Know What to Do",
      ref: "James 1:5",
      lines: [
        "God, I have thought about this from every side, and I am still confused. One minute I am sure. The next minute I am not. I am tired of going round in my own head.",
        "Your word says in James 1:5, “But if any of you lacks wisdom, let him ask of God, who gives to all liberally and without reproach.” So I am asking. Thank You that You will not laugh at me.",
        "Give me wisdom, Father. Send me people who will tell me the truth. Help me to hear You, even if Your answer is not the one I was hoping for.",
      ],
    },
    {
      title: "Lord, Show Me the Next Step",
      ref: "Psalm 119:105",
      lines: [
        "Lord, I want to see the whole road. I want to know how it ends before I start. Not knowing makes me afraid, and I am sorry for the times I ran ahead without You.",
        "Your word says in Psalm 119:105, “Your word is a lamp to my feet, and a light for my path.” A lamp does not show me everything. It shows me where to put my foot next.",
        "So show me the next step, Father. Just the next one. Close the doors that will hurt me, and give me the courage to walk through the one You open.",
      ],
    },
    {
      title: "Father, I Am Afraid of Choosing Wrong",
      ref: "Isaiah 30:21",
      lines: [
        "Father, I have made wrong choices before, and I remember how they felt. Now I am standing here again, and I am afraid to move. I do not want to waste my life.",
        "Your word says in Isaiah 30:21, “This is the way. Walk in it.” Lord, I want to hear You like that. Please make me quiet enough to listen.",
        "Lead me, Father. And if I take a wrong turn, do not leave me there. Teach me from it, and bring me back. I would rather go slowly with You than quickly on my own.",
      ],
    },
    {
      title: "Not My Will, but Yours",
      ref: "Luke 22:42",
      lines: [
        "Lord, I already know what I want. I would be lying if I said I did not. And part of me is afraid to ask You, in case You want something different.",
        "But even Jesus prayed this. In Luke 22:42 He said, “Nevertheless, not my will, but yours, be done.” If He could say it on His hardest night, please help me to say it now.",
        "Take what I want, Father, and look at it with me. If it is good, lead me to it. If it is not, change my heart. You have never wanted to harm me. Help me to trust You.",
      ],
    },
  ],
  peace: [
    {
      title: "God, My Mind Will Not Rest",
      ref: "1 Peter 5:7",
      lines: [
        "God, my mind will not keep quiet. I think about one thing, and then it becomes ten things. My body sits down, but inside I am still running.",
        "Your word says in 1 Peter 5:7, “Casting all your worries on him, because he cares for you.” All my worries, Lord. Even the small ones I am too shy to tell anyone.",
        "So here they are, Father. Please take them from me, one by one. Slow my breathing. Quiet my thoughts. And if I need help from someone, give me the courage to ask.",
      ],
    },
    {
      title: "Lord, I Smile, but I Am Not Fine",
      ref: "Psalm 34:18",
      lines: [
        "Lord, people ask me how I am, and I say that I am fine. I have said it so many times. But You were there when the smile went away. You know the truth.",
        "Your word says in Psalm 34:18, “Yahweh is near to those who have a broken heart.” Near, Lord. Not far away, waiting for me to get better first.",
        "Come near to me now. Hold the parts of me that I hide. Send me someone I can be honest with. And help me to believe that this heavy feeling is not the end of my story.",
      ],
    },
    {
      title: "I Just Want to Feel Your Peace Again",
      ref: "John 14:27",
      lines: [
        "Father, I miss peace. I remember when things felt lighter. I have looked for it in many places, and it never stays with me for long.",
        "Jesus said in John 14:27, “Peace I leave with you. My peace I give to you.” Lord, You left it for me. It is a gift. Help me to stop trying to earn it, and just receive it.",
        "Put Your peace where the worry has been sitting. Even if nothing around me changes tonight or tomorrow, let something change in me. I need You, Father.",
      ],
    },
    {
      title: "When I Am Afraid, I Will Trust in You",
      ref: "Psalm 56:3",
      lines: [
        "Lord, I thought that having faith meant I would never be afraid. But I am afraid sometimes, and I still believe in You. Both of them live in me.",
        "Your word says in Psalm 56:3, “When I am afraid, I will put my trust in you.” So the one who wrote this was afraid too. He just knew where to take it.",
        "I am bringing my fear to You, Father. Please hold it, and hold me. Give me courage for the next hour, and then for the one after that.",
      ],
    },
  ],
  salvation: [
    {
      title: "Father, Please Bring Them Home",
      ref: "Luke 15:20",
      lines: [
        "Father, there is someone I love who is far from You. I think about them more than they know. Sometimes I smile with them, and later I cry to You about them.",
        "In Luke 15:20, Jesus told us about a son coming home. “But while he was still far off, his father saw him and was moved with compassion.” That is who You are, Lord. You watch the road.",
        "Please watch it for the one I love. Go after them with Your kindness. And when they turn around, even a little, let them find You already running to meet them.",
      ],
    },
    {
      title: "Lord, I Cannot Change Their Heart",
      ref: "Ezekiel 36:26",
      lines: [
        "Lord, I have talked. I have begged. I may have pushed too hard, and I am sorry if my words made You look unkind. I wanted so much for them to know You.",
        "Your word says in Ezekiel 36:26, “I will also give you a new heart, and I will put a new spirit within you.” You give it, Lord. I cannot. That is hard for me, but it is also a relief.",
        "So I put this person in Your hands. Soften what life has made hard. Teach me to love them without pressing them, and to keep praying when I see nothing change.",
      ],
    },
    {
      title: "God, Please Do Not Give Up on Them",
      ref: "2 Peter 3:9",
      lines: [
        "God, it has been a long time. There are days when I almost stop praying about this, because hoping hurts. Then I remember how long You waited for me.",
        "Your word says in 2 Peter 3:9 that You are patient with us, “not wishing that anyone should perish, but that all should come to repentance.” So You want this even more than I do.",
        "Please be patient with them, Father, as You were with me. Keep them safe until they see You. Send someone they will listen to. And help me not to lose heart.",
      ],
    },
    {
      title: "Let Them See You in Me",
      ref: "Matthew 5:16",
      lines: [
        "Father, the one I am praying for watches how I live. They have seen me pray, and they have also seen me lose my temper. I have not always made You easy to believe in.",
        "Jesus said in Matthew 5:16, “Even so, let your light shine before men.” Lord, I do not want to just talk about You. I want them to feel something of You when I am near.",
        "So start with me. Make me gentle. Make me truthful. Help me to say sorry when I am wrong. And let Your light reach the one I love, even through someone like me.",
      ],
    },
  ],
  breakthrough: [
    {
      title: "Lord, I Am Tired of Waiting",
      ref: "Isaiah 40:31",
      lines: [
        "Lord, I am tired of waiting. I have prayed about this so many times that I am running out of ways to say it. Sometimes I wonder if You heard me. I am sorry, but it is true.",
        "Your word says in Isaiah 40:31, “But those who wait for Yahweh will renew their strength.” Father, my strength needs to be made new. I have used up what I had.",
        "Please move in this, in Your way and in Your time. And until I see it, keep me from growing bitter. Sit with me here, Lord. Waiting is easier when You are beside me.",
      ],
    },
    {
      title: "God, It Feels Like I Am Left Behind",
      ref: "Galatians 6:9",
      lines: [
        "God, I see other people moving forward, and I am happy for them. I really am. But then I go home and ask You, what about me? Did You forget me?",
        "Your word says in Galatians 6:9, “Let’s not be weary in doing good, for we will reap in due season if we don’t give up.” Due season, Lord. Help me to trust that You know when that is.",
        "Take the jealousy out of my heart. Help me to keep doing what is right, even when it looks like it is not working. Hold me up, Father, because I do not want to give up.",
      ],
    },
    {
      title: "If God Is for Us, Who Can Be Against Us?",
      ref: "Romans 8:31",
      lines: [
        "Father, there is so much standing in front of me. Some of it is people. Some of it is things I cannot control. And some of it is me, and the things I say to myself.",
        "But Your word asks me a question in Romans 8:31. “If God is for us, who can be against us?” I read it, and something in me stands up again.",
        "Be for me in this, Lord. Fight what I cannot fight. Help me to stop working against myself. And when the way opens, let me remember who opened it.",
      ],
    },
    {
      title: "Lord, Please Make a Way",
      ref: "Isaiah 43:19",
      lines: [
        "Lord, I have looked, and I cannot see a way out. I have tried the doors I know. But I remember other times when I could not see a way, and somehow I am still here.",
        "Your word says in Isaiah 43:19, “I will even make a way in the wilderness, and rivers in the desert.” So a dry place does not stop You. Help me to remember that here.",
        "Please make a way, Father. If it is not the way I pictured, help me to see it when it comes. And if I must stay here a little longer, stay here with me.",
      ],
    },
  ],
  other: [
    {
      title: "Father, I Do Not Have the Words",
      ref: "Romans 8:26",
      lines: [
        "Father, I do not know how to say this properly. The words come out wrong, or they do not come at all. But I did not want to stay away from You just because of that.",
        "Your word says in Romans 8:26 that “the Spirit also helps our weaknesses, for we don’t know how to pray as we ought.” So You already knew I would feel like this.",
        "Then please hear what I cannot say, Lord. Read my heart. Give me what I need, even if I have asked for the wrong thing. And teach me, slowly, how to talk with You.",
      ],
    },
    {
      title: "Lord, You Know Me, and You Stay",
      ref: "Psalm 139:1",
      lines: [
        "Lord, there are things about me that nobody knows. Some of them I am not proud of. I sometimes think that if people really knew me, they would leave.",
        "Your word says in Psalm 139:1, “Yahweh, you have searched me, and you know me.” You know all of it, and You are still here. I am still getting used to a love like that.",
        "So I will not hide this from You. Take it, Father, the good part and the bad part. Do with it what is best, and help me to live like someone who is loved.",
      ],
    },
    {
      title: "God, Forgive Me and Help Me Grow",
      ref: "1 John 1:9",
      lines: [
        "God, I have not always done what is right. I knew better, and I did it anyway. Then I stayed away from You, because I was ashamed. I am tired of staying away.",
        "Your word says in 1 John 1:9, “If we confess our sins, he is faithful and righteous to forgive us the sins.” So I am not going to make excuses. I am just going to tell You I am sorry.",
        "Forgive me, Father. Help me to put right what I can. I do mean well in my heart, but I need You to help me live it. Do not give up on me. I am still learning.",
      ],
    },
    {
      title: "Thank You, Lord, for Everything",
      ref: "1 Thessalonians 5:18",
      lines: [
        "Lord, I have not always understood my life. Some of it was sweet, and some of it I would never want to live again. But when I look back, I can see You in it.",
        "Your word says in 1 Thessalonians 5:18, “In everything give thanks.” Not because everything is good, but because You are here in everything. Help me to see You in this too.",
        "So thank You, Father. Thank You for my life. Please take care of what I have brought You today. And whatever You do with it, keep my heart close to Yours.",
      ],
    },
  ],
};
