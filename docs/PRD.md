**PRODUCT REQUIREMENTS DOCUMENT**

PRAYER HELPER

*A Christian Prayer Companion Inspired by Ecclesiastes 11:3*

Product name: Prayer Helper

Platform: Android

Product category: Christian Lifestyle / Prayer & Spiritual Discipline

Document version: 1.0

Product status: Concept and initial product specification

# 1. PRODUCT OVERVIEW

## 1.1 Product Vision

Prayer Helper is a Christian prayer companion application designed to
help believers remain focused, consistent and persistent in prayer
concerning one specific prayer request.

The application is built around the biblical principle expressed in
Ecclesiastes 11:3:

***"If the clouds be full of rain, they empty themselves upon the
earth."***

The cloud becomes the central visual representation of the user\'s
prayer journey. Just as a cloud fills with rain before releasing it upon
the earth, the user gradually fills their prayer cloud through dedicated
periods of prayer, meditation, worship and thanksgiving.

The application encourages users to establish a consistent
three-times-daily prayer routine while remaining focused on one prayer
request until they personally record an answer to that prayer.

It is not intended to measure the user\'s faith, determine whether God
has heard a prayer, or promise that a particular outcome will happen
after a specific number of prayers. Its purpose is to encourage
spiritual discipline, consistency, reflection and persistence.

## 1.2 The Core Concept

The application revolves around three interconnected elements:

1.  One active prayer point.

2.  A visual cloud that fills with rain as the user completes prayer
    activities.

3.  Three daily prayer sessions: morning, afternoon and evening.

The cloud is the user\'s visual prayer companion. As the user completes
the prescribed activities, the cloud gradually fills. When the cloud
reaches 100%, it represents the completion of the day\'s prayer routine.
The journey continues the following day. The active prayer point remains
the same until the user decides that their prayer has been answered and
closes that prayer journey.

## 1.3 Product Philosophy

**Keep bringing it before God. Keep believing. Keep praying.**

The application should encourage the user to:

-   Remain focused on one prayer request.

-   Spend meaningful time in God\'s presence.

-   Meditate on Scripture.

-   Praise and worship God.

-   Be still and reflect on His Word.

-   Speak honestly to God about their concerns.

-   Express gratitude.

-   Maintain a consistent prayer routine.

# 2. TARGET USERS

## 2.1 Primary Audience

Christians who want to develop a consistent prayer life and remain
focused on particular prayer requests.

## 2.2 User Problems

-   People start praying about something but gradually lose consistency.

-   People have too many prayer requests and struggle to concentrate on
    one.

-   People forget to pray at different times of the day.

-   People struggle to maintain meaningful prayer routines.

-   People sometimes rush through prayer without spending time
    meditating on Scripture.

-   People need encouragement to remain persistent in prayer.

## 2.3 User Goals

-   Establish one primary prayer request.

-   Receive guided daily prayer sessions.

-   Read one relevant biblical passage every day.

-   Participate in guided praise and thanksgiving.

-   Spend dedicated time in silence and meditation.

-   Speak to God freely about their prayer request.

-   Track daily prayer consistency.

-   Receive reminders when it is time to pray.

-   Continue their prayer journey until they record an answer.

# 3. CORE PRODUCT RULES

These rules should guide the entire application.

### Rule 1: One Active Prayer Point

A user can have only ONE active prayer point at a time. The user must
formulate a specific prayer request when beginning a prayer journey.
Examples include praying for a particular job opportunity, healing,
financial provision, a family member, or direction concerning an
important decision. The application should encourage users to write a
clear, meaningful prayer request. The active prayer request should
remain visible throughout the application.

### Rule 2: The Prayer Point Does Not Automatically Expire

The prayer point remains active until the user explicitly records that
their prayer has been answered or chooses to close the prayer journey.
The application must never automatically mark a prayer as answered.

### Rule 3: Three Daily Prayer Sessions

The application encourages morning, afternoon and evening sessions. Each
session contributes a different percentage to the cloud\'s daily
fullness.

### Rule 4: Every Session Has a Structure

Prayer sessions should follow a predefined spiritual sequence. The
application guides the user through each activity rather than simply
displaying a timer.

### Rule 5: The Cloud Reflects Daily Engagement

The cloud\'s fullness represents completion of the user\'s daily prayer
routine. It must never be presented as a measurement of God\'s
attention, the strength of someone\'s faith or the likelihood of
receiving an answer.

# 4. MAIN APPLICATION EXPERIENCE

## 4.1 Home Screen

The home screen is the application\'s most important interface. It
should be visually peaceful, beautiful and spiritually engaging. The
first thing users should see when opening the application is an animated
sky containing clouds. The primary visual element is a special cloud
carrying Jesus and a sheep.

### Main Visual Concept

Jesus is depicted gently carrying a sheep on a cloud. The imagery
represents the biblical relationship between the Good Shepherd and His
sheep. The visual should communicate peace, protection, guidance and
trust in God.

### Visual Requirements

-   A beautiful sky environment.

-   Soft, animated clouds.

-   Jesus carrying a sheep on the main cloud.

-   The main cloud should be visually prominent.

-   The cloud should contain a visible rain or water-filling effect.

-   The background should feel peaceful and calming.

-   Animations should be smooth and subtle.

### Gyroscope Interaction

The home screen should support device orientation interaction. When the
user tilts their Android device:

-   Tilting right makes the main cloud drift gently right.

-   Tilting left makes it drift gently left.

-   Tilting forward or backward produces subtle corresponding movement.

-   The sheep and Jesus should move naturally with the cloud.

-   Background clouds may move at different speeds to create a parallax
    effect.

This should use the Android device\'s available motion sensors,
particularly its gyroscope or rotation-vector sensor. The effect should
feel natural, not like the image is sliding uncontrollably around the
screen. If motion sensors are unavailable or disabled, the application
should fall back to a normal animated home screen.

### Home Screen Information

4.  The animated cloud.

5.  Current cloud fullness percentage.

6.  The active prayer point.

7.  The next scheduled prayer session.

8.  A prominent button to begin prayer.

9.  A visual indication of completed and remaining sessions.

10. A subtle daily encouragement or Scripture message.

**Example home screen content**

Your Prayer Journey\
"Lord, I am trusting You for a new employment opportunity."\
Cloud fullness: 60%\
Morning prayer: Completed \| Afternoon prayer: Upcoming \| Evening
prayer: Upcoming

# 5. THE CLOUD FILLING SYSTEM

This is the application\'s central engagement mechanic. The cloud
functions as a visual progress indicator. It should not look like an
ordinary circular progress bar. The user should actually see the cloud
filling with rain.

## 5.1 Cloud Animation

### State 1: Empty Cloud

The cloud appears relatively light and empty. There is little or no
visible water inside it.

### State 2: Partially Filled Cloud

As the user completes prayer activities, water gradually accumulates
inside the cloud. The water level rises visibly.

### State 3: Almost Full Cloud

The cloud becomes visibly heavier and fuller. There should be a subtle
visual indication that it is nearly full.

### State 4: Full Cloud

The cloud is completely filled. The water reaches the designated maximum
level. The application can display a subtle rainfall animation or other
celebratory visual. The experience should be peaceful rather than
resembling a game victory screen.

## 5.2 Daily Cloud Contribution

The three prayer sessions contribute to the cloud as follows:

  -----------------------------------------------------------------------
  **Prayer session**                  **Contribution**
  ----------------------------------- -----------------------------------
  Morning                             60%

  Afternoon                           25%

  Evening                             15%

  Total                               100%
  -----------------------------------------------------------------------

The morning prayer is the most important session in the daily routine.
Completing the morning session fills the cloud to 60%. Completing the
afternoon session increases it to 85%. Completing the evening session
brings it to 100%. The percentage is awarded only after the required
activities in each session have been completed.

## 5.3 Cloud Depletion

The cloud should gradually release its rain throughout the day. The
purpose is to encourage the user to return to prayer at the appropriate
times. The depletion system should be based on elapsed time, not
arbitrary punishment. The cloud should gradually reduce its fullness as
the day progresses.

The depletion must be coordinated with the three prayer sessions:

-   Morning prayer fills the cloud to 60%.

-   During the morning, the cloud gradually releases rain.

-   The afternoon session adds its 25% contribution.

-   During the afternoon, the cloud continues releasing rain.

-   The evening session adds its 15% contribution.

-   The cloud gradually releases its remaining water overnight.

The application should use a predictable depletion schedule so that
users understand why the water level changes. A user should not lose
progress simply because the application was closed. Cloud calculations
must be based on actual timestamps and saved progress.

## 5.4 Cloud Persistence

The cloud should maintain its current state when the user closes the
application. When the application is reopened, the cloud should reflect
its correct fullness based on the elapsed time.

The application should distinguish between prayer activities completed,
current cloud fullness, prayer sessions missed and prayer journey
duration. These are different things and should not be confused.

# 6. DAILY PRAYER SESSION SYSTEM

The application must have three daily prayer sessions. Each session
follows a structured sequence. The user should be guided through the
entire process. The application should not feel like a collection of
disconnected screens. Each activity should flow naturally into the next.

## 6.1 Morning Prayer Session

**Cloud contribution: 60%**

### Stage 1: Opening Prayer

The application generates a thoughtful opening prayer for the day. The
prayer should help the user enter God\'s presence with reverence and
prepare their heart for the session. It should be relevant to the
user\'s active prayer point, the day\'s Scripture, the user\'s spiritual
reflection and the general theme of the prayer session. The generated
prayer should be deep, thoughtful and natural, not generic AI-generated
religious text. The user should be able to read the prayer slowly. A
text-to-speech option can also be provided.

### Stage 2: Scripture of the Day

The application presents ONE biblical passage or carefully selected
Scripture portion. This Scripture must relate meaningfully to the
user\'s active prayer point. For example, employment-related prayer may
draw on God\'s provision, guidance, patience or trust; healing-related
prayer may draw on God\'s compassion, comfort and strength.

Requirements:

-   One Scripture selection per session.

-   A short contextual introduction.

-   The actual Bible passage.

-   The Bible reference.

-   A meditation prompt.

The application should encourage the user to read and understand the
passage rather than rush through it.

### Stage 3: Praise and Worship

The application presents one thoughtful hymn or Psalm of praise. The
preferred source is the Book of Psalms. The content should focus on
praising God\'s character, goodness, faithfulness, greatness and mercy.
The application should select one appropriate Psalm or hymn for the
session, not overwhelm the user with multiple options. The user should
be encouraged to read, sing or reflect on the selected praise. Where
appropriate, a licensed audio recording or public-domain hymn recording
may be provided.

### Stage 4: Stillness and Meditation

**Theme: "Be still, and know that I am God."**

Biblical foundation: Psalm 46:10. This stage is dedicated to silence,
reflection and meditation. The application should encourage the user to
sit quietly, reflect on the Scripture already presented, think about
God\'s Word, avoid distractions and become still before God.

A dedicated meditation timer should be provided. Suggested default
duration: 5 minutes. The duration should be adjustable. The interface
should become visually minimal during this stage. A peaceful background,
subtle animation and optional ambient sounds can be used. There should
be no unnecessary notifications during meditation.

### Stage 5: Personal Prayer

**Theme: Prayer is the raising up of the mind and heart to God.**

This is the central personal prayer portion of the session. The
application should encourage the user to speak to God sincerely and
openly. The user should be reminded that prayer does not have to follow
a rigid script.

They can speak about what is in their heart, worries and concerns, hopes
and expectations, fears, gratitude, their specific prayer request and
what they are trusting God to do.

> *"Now speak to your Father. Tell Him what is in your heart. You do not
> need perfect words or a carefully structured speech. Be honest. Bring
> your concerns before Him. Tell Him what you are trusting Him for."*

This stage should be personal and uninterrupted. The application should
provide an optional prayer timer. Suggested default duration: 10
minutes. The user should also be able to record a private written
reflection or prayer journal entry.

### Stage 6: Thanksgiving and Closing

The final stage focuses on gratitude and thanksgiving. The application
presents one appropriate Psalm of thanksgiving or a suitable
public-domain hymn. The content should help the user conclude the
session by expressing gratitude for God\'s presence and faithfulness.
The closing should remind the user to continue trusting God throughout
the day. A short closing prayer may also be generated.

Upon completing the session, the cloud receives the morning contribution
of 60%. The application should display a gentle completion animation.

## 6.2 Afternoon Prayer Session

**Cloud contribution: 25%**

The afternoon session should be shorter than the morning session. Its
purpose is to help the user return to their prayer point during the day.

The session should include:

11. A short opening prayer.

12. One relevant Scripture passage.

13. A brief moment of praise.

14. A short meditation period.

15. Personal prayer concerning the active prayer point.

16. A short thanksgiving.

The afternoon session should retain the same spiritual principles as the
morning session, with content adapted to a shorter session. Suggested
duration: 5--10 minutes. Upon successful completion, the cloud receives
its 25% contribution.

## 6.3 Evening Prayer Session

**Cloud contribution: 15%**

The evening session should provide an opportunity for the user to
reflect on the day and bring their concerns before God before resting.

It should include:

17. Opening prayer.

18. One relevant Scripture.

19. A Psalm of praise.

20. A short period of stillness.

21. Personal prayer.

22. Thanksgiving and closing prayer.

The evening session should encourage the user to reflect on the day\'s
experiences, express gratitude and continue trusting God. Suggested
duration: 5--10 minutes. Upon completion, the cloud receives its final
15% contribution.

# 7. INTELLIGENT DAILY CONTENT GENERATION

The application should have an AI-assisted content generation system.
Its purpose is to ensure that the user does not encounter the same
generic prayers and Scriptures every day.

## 7.1 Content Personalisation

The system should use the active prayer point, current date, previous
Scripture selections, previous prayer themes, prayer session type and
the user\'s preferred Bible translation. Based on these inputs, the
system generates relevant daily content.

## 7.2 Daily Content Requirements

Every day, the application should generate or select:

-   One opening prayer.

-   One relevant Scripture.

-   One praise selection from Psalms or an appropriate hymn.

-   One meditation introduction.

-   One personal prayer prompt.

-   One thanksgiving selection.

-   One closing prayer.

The content should be spiritually thoughtful and biblically grounded.

## 7.3 Content Quality Rules

-   Remain consistent with Christian biblical principles.

-   Avoid inventing Bible verses or references.

-   Never attribute fabricated quotations to Scripture.

-   Distinguish generated prayers from actual Bible passages.

-   Avoid guaranteeing that God will fulfil a specific request.

-   Avoid presenting AI-generated interpretations as unquestionable
    biblical authority.

Where possible, Scripture references and quotations should come from a
verified Bible database. Bible translation licensing must be addressed
before commercial distribution.

# 8. PRAYER POINT MANAGEMENT

## 8.1 Creating a Prayer Point

On the first launch, the user should be guided to create their first
prayer point. The application should explain the one-prayer-point
philosophy.

> *"Sometimes, we have so many things on our minds that we struggle to
> focus. This is your opportunity to bring one matter before God and
> remain consistent in prayer."*

The user enters their prayer request. Example: "I am praying for a new
employment opportunity and God\'s direction concerning my career." The
application should allow a reasonable amount of text. The prayer request
becomes the central focus of the application.

## 8.2 Prayer Point Display

The active prayer point should always be accessible from the home
screen. It should also appear during the personal prayer stage.

## 8.3 Prayer Journey Duration

The application should record how long the user has been praying about
the matter.

**Your prayer journey**

Day 1 \| Day 7 \| Day 30 \| Day 60 \| Day 100

The application should display the number of days since the prayer
journey started.

## 8.4 Answered Prayer

When the user believes their prayer has been answered, they can select:
"My prayer has been answered." The application should then ask the user
to record their testimony.

The testimony may include what they prayed for, what happened, when they
received the answer and how they would like to remember the experience.
The application should offer an option to save the testimony privately.
The prayer journey is then marked as completed. A new prayer journey can
begin.

## 8.5 Prayer Journey History

Completed prayer journeys should be preserved in a private history
section. Users should be able to revisit previous prayer requests and
testimonies. The application should maintain the one-active-prayer-point
rule. Only one prayer journey can be active at any time.

# 9. PRAYER REMINDER AND ALARM SYSTEM

The application must include a reminder system that encourages users to
complete their three daily prayer sessions.

## 9.1 Scheduled Reminders

Users should be able to configure their preferred prayer times. Default
schedule:

-   Morning: 6:00 AM.

-   Afternoon: 1:00 PM.

-   Evening: 9:00 PM.

These times should be adjustable. The application should support Android
notifications even when the app is not open.

## 9.2 Notification Messages

Notifications should be encouraging rather than threatening. Examples:

-   "Your morning prayer awaits. Come and spend some time with God."

-   "Your cloud is releasing its rain. It\'s time to return to prayer."

-   "Take a moment to be still and remember His promises."

-   "Your afternoon prayer session is waiting."

-   "Before the day ends, spend some time in God\'s presence."

## 9.3 Persistent Prayer Alarm

The application should borrow the interaction concept of task-completion
alarm applications. When a prayer reminder activates, it should offer:

-   Begin prayer.

-   Snooze.

-   Reschedule.

When the user starts the session, the application should guide them
through the required activities. The alarm should remain active until
the session is completed, subject to Android operating-system
restrictions and the user\'s device permissions.

The user should not be able to accidentally dismiss the reminder without
acknowledging it. However, the application must not trap users in an
unending alarm or prevent them from controlling their devices. There
should always be an accessible emergency dismissal or disable option.
The goal is accountability and consistency, not coercion.

## 9.4 Missed Prayer Sessions

If the user misses a scheduled session:

-   The application records the missed session.

-   The cloud continues its normal depletion.

-   A reminder can be issued.

-   The user can still complete the session later.

-   The application should not falsely award completion percentages.

Missed sessions should not automatically erase the user\'s historical
progress.

## 9.5 Android Technical Considerations

The reminder system must account for:

-   Android notification permissions.

-   Exact alarm permissions where required.

-   Battery optimisation.

-   Background execution restrictions.

-   Device restart and rescheduling.

-   Time-zone changes.

-   Notification channels.

The application should explain why notification and alarm permissions
are required.

# 10. APPLICATION NAVIGATION

The application should have a simple navigation structure. Suggested
bottom navigation:

23. Home

24. Prayer

25. Journey

26. History

27. Settings

## 10.1 Home

Displays the animated cloud, active prayer point, cloud fullness and
upcoming prayer session.

## 10.2 Prayer

Provides access to the current prayer session and its guided activities.

## 10.3 Journey

Displays the active prayer request, journey duration, daily completion
and prayer consistency.

## 10.4 History

Displays completed prayer journeys and saved testimonies.

## 10.5 Settings

Contains prayer reminder schedules, notification preferences, alarm
preferences, meditation timer settings, Bible translation selection,
audio preferences, motion sensor settings, privacy settings and account
settings, if accounts are implemented.

# 11. USER EXPERIENCE AND VISUAL DESIGN

## 11.1 Overall Design Direction

The application should feel peaceful, spiritual, beautiful, minimal,
warm, encouraging and premium. Avoid making it look like a conventional
productivity application. The cloud animation should be the defining
visual identity.

## 11.2 Visual Language

Use soft sky blues, white clouds, gentle sunlight, subtle gradients,
natural lighting, soft shadows and smooth transitions.

The Jesus-and-sheep illustration should be handled with reverence and
visual consistency. It should not look cartoonishly exaggerated or
childish. The application should appeal to adult Christians as well as
younger users.

## 11.3 Animation Requirements

-   Moving background clouds.

-   Gyroscope-responsive cloud movement.

-   Gradual water filling.

-   Gradual water depletion.

-   Gentle rainfall when the cloud is full.

-   Subtle transitions between prayer stages.

-   Completion animations.

Animations should be optimised for Android performance and battery life.
Users should be able to reduce motion or disable sensor-based effects.

# 12. DATA STRUCTURE AND STORAGE REQUIREMENTS

The application should maintain the following core data.

## User Profile

-   User ID.

-   Preferred name.

-   Time zone.

-   Preferred prayer schedule.

-   Bible translation.

-   Notification preferences.

-   Accessibility preferences.

## Active Prayer Point

-   Prayer point ID.

-   Prayer request.

-   Creation date.

-   Status.

-   Date answered.

-   Prayer journey duration.

## Daily Prayer Record

-   Date.

-   Morning session status.

-   Afternoon session status.

-   Evening session status.

-   Cloud contribution.

-   Current cloud fullness.

-   Session completion timestamps.

## Prayer Session

-   Session ID.

-   Session type.

-   Opening prayer.

-   Scripture reference.

-   Scripture text.

-   Praise selection.

-   Meditation duration.

-   Personal prayer completion.

-   Thanksgiving selection.

-   Closing prayer.

-   Completion status.

## Prayer History

-   Previous prayer requests.

-   Journey start dates.

-   Journey completion dates.

-   Recorded testimonies.

## Privacy

Prayer requests and personal reflections should be treated as private
information. The application should not publish prayer requests or
testimonies without the user\'s explicit permission. Personal prayer
content should not be sent to third-party AI services without
appropriate disclosure and consent.

# 13. FUNCTIONAL REQUIREMENTS

  -----------------------------------------------------------------------
  **ID**                  **Requirement**         **Priority**
  ----------------------- ----------------------- -----------------------
  FR-01                   User can create one     Critical
                          active prayer point     

  FR-02                   Application displays    Critical
                          animated cloud          

  FR-03                   Cloud fills based on    Critical
                          completed sessions      

  FR-04                   Three daily prayer      Critical
                          sessions                

  FR-05                   Morning session         Critical
                          contributes 60%         

  FR-06                   Afternoon session       Critical
                          contributes 25%         

  FR-07                   Evening session         Critical
                          contributes 15%         

  FR-08                   Cloud gradually         Critical
                          depletes over time      

  FR-09                   Guided prayer session   Critical
                          workflow                

  FR-10                   Daily Scripture         Critical
                          selection               

  FR-11                   Praise and thanksgiving High
                          selections              

  FR-12                   Meditation timer        High

  FR-13                   Personal prayer section Critical

  FR-14                   Scheduled reminders     Critical

  FR-15                   Persistent alarm        High
                          functionality           

  FR-16                   Prayer journey tracking High

  FR-17                   Answered prayer         High
                          recording               

  FR-18                   Prayer testimony        High
                          history                 

  FR-19                   AI-assisted daily       High
                          content                 

  FR-20                   Gyroscope-responsive    High
                          home screen             

  FR-21                   Text-to-speech support  Medium

  FR-22                   Prayer journal          Medium

  FR-23                   Offline access to       Medium
                          downloaded content      

  FR-24                   Cloud animation         Medium
                          accessibility controls  
  -----------------------------------------------------------------------

# 14. NON-FUNCTIONAL REQUIREMENTS

## Performance

-   The application should launch quickly.

-   Animations should remain smooth on supported Android devices.

-   Cloud calculations should not require constant internet
    connectivity.

-   Background processes should minimise battery consumption.

## Reliability

-   Prayer session progress should be saved automatically.

-   Closing the app should not erase session progress.

-   Device restarts should not permanently disable scheduled reminders.

-   Cloud fullness should remain accurate after reopening the app.

## Security

-   Personal prayer requests must remain private.

-   Local data should be securely stored.

-   Any cloud synchronisation must use appropriate encryption.

-   User data must not be exposed through public interfaces.

## Compatibility

-   Android-first development.

-   Responsive support for different Android screen sizes.

-   Support for different device densities.

-   Graceful handling of devices without supported motion sensors.

## Accessibility

-   Readable typography.

-   Adequate colour contrast.

-   Screen-reader support.

-   Adjustable text sizes.

-   Reduced-motion options.

-   Accessible alarm controls.

# 15. TECHNICAL ARCHITECTURE

The initial product should be developed as a native Android application
or using a suitable cross-platform framework with reliable Android
sensor and notification support.

Suggested technologies:

  -----------------------------------------------------------------------
  **Component**                       **Suggested technology**
  ----------------------------------- -----------------------------------
  Mobile application                  Kotlin / Jetpack Compose

  UI animation                        Compose Animation

  Advanced cloud animation            Custom Canvas or Lottie

  Motion interaction                  Android Sensor APIs

  Local database                      Room

  Background scheduling               WorkManager

  Exact reminders                     Android AlarmManager, where
                                      permitted

  Backend                             Firebase or Supabase

  Authentication                      Firebase Auth or Supabase Auth

  AI content generation               Secure backend AI integration

  Push notifications                  Firebase Cloud Messaging

  Analytics                           Firebase Analytics
  -----------------------------------------------------------------------

These are suggested technologies, not mandatory requirements. The
developer may propose alternatives provided they meet the functional
requirements.

## 15.1 Offline Functionality

The core prayer experience should work without an internet connection.
Users should be able to:

-   View their active prayer point.

-   Complete downloaded prayer sessions.

-   Read cached Scripture.

-   Use meditation timers.

-   Update cloud progress.

-   View prayer history.

Internet connectivity may be required for generating new AI content,
synchronisation and downloading additional resources. The application
should provide cached content as a fallback.

# 16. IMPORTANT PRODUCT LOGIC

## 16.1 Cloud Calculation

The cloud must have two separate concepts:

**Daily completion:**

How much of the daily prayer routine the user has completed.

**Current fullness:**

How much rain remains in the cloud after gradual depletion.

These should be stored and calculated separately. A possible
implementation is:

-   Daily contribution = 60% + 25% + 15%.

-   Each contribution is awarded once after its corresponding session is
    completed.

-   Current fullness = accumulated contributions minus time-based
    depletion.

-   The result is clamped between 0% and 100%.

The application must use timestamps to calculate depletion rather than
continuously running a background animation.

## 16.2 Missed Sessions

The application must not award session contributions when activities
have not been completed. If the user completes a missed session later,
the application can award its contribution according to the defined
session rules. The daily schedule should remain understandable and
predictable.

## 16.3 Answered Prayer

The cloud reaching 100% must never automatically mean that a prayer has
been answered. Cloud fullness represents daily prayer engagement. The
answer to prayer is a separate personal milestone recorded by the user.
This distinction is fundamental to the product.

# 17. MVP DEVELOPMENT SCOPE

The first release should concentrate on the essential experience.

## Phase 1: Core Application

-   Android application.

-   Onboarding.

-   One active prayer point.

-   Home screen.

-   Animated cloud.

-   Cloud filling and depletion.

-   Three daily prayer sessions.

-   Guided prayer workflow.

-   Scripture selection.

-   Praise and thanksgiving.

-   Meditation timer.

-   Personal prayer stage.

-   Prayer completion tracking.

## Phase 2: Engagement Features

-   Scheduled prayer notifications.

-   Persistent reminder experience.

-   Prayer journey duration.

-   Answered prayer recording.

-   Testimony history.

-   Gyroscope interaction.

-   Prayer journal.

## Phase 3: Intelligent Features

-   AI-generated daily opening prayers.

-   AI-assisted Scripture selection.

-   Personalised meditation prompts.

-   Dynamic praise and thanksgiving recommendations.

-   Adaptive prayer content based on the active prayer point.

## Phase 4: Future Enhancements

-   Optional user accounts.

-   Cloud backup.

-   Prayer journey export.

-   Additional Bible translations.

-   Audio prayer guidance.

-   Licensed hymn and worship audio.

-   Additional languages.

# 18. SUCCESS METRICS

The application should measure whether it is helping users develop a
consistent prayer routine. Suggested metrics:

-   Percentage of users completing their morning sessions.

-   Percentage completing all three daily sessions.

-   Average number of prayer sessions per week.

-   Seven-day user retention.

-   Thirty-day user retention.

-   Average active prayer journey duration.

-   Percentage of users recording completed prayer journeys.

-   Reminder engagement rate.

These metrics should measure product engagement, not spiritual worth or
the effectiveness of prayer.

# 19. PRODUCT RISKS AND CONSIDERATIONS

## Risk 1: Turning Prayer into a Game

The cloud-filling mechanic must encourage consistency without making
prayer feel like a competition. Avoid points, leaderboards, streak
punishments and excessive rewards.

## Risk 2: Excessive Alarm Behaviour

Android does not permit every application to guarantee an
uninterruptible alarm. The reminder system must work within Android
permissions and system restrictions while preserving user control.

## Risk 3: AI-Generated Religious Content

Generated prayers and Scripture recommendations must be reviewed against
reliable biblical sources. The AI must never fabricate Bible quotations.

## Risk 4: Copyright

Bible translations, hymns, recordings and other religious materials may
have copyright restrictions. Use licensed, authorised or public-domain
material.

## Risk 5: Privacy

Prayer requests can contain deeply personal information. The application
must protect that information and provide clear privacy controls.

# 20. FINAL PRODUCT DEFINITION

Prayer Helper is a Christian prayer companion that helps believers
remain focused on one prayer request through a structured daily routine
of Scripture, praise, meditation, personal prayer and thanksgiving.

Its defining feature is an animated cloud that gradually fills with rain
as users complete their prayer sessions. Inspired by Ecclesiastes 11:3,
the cloud serves as a visual reminder of consistency and persistence.

Through three daily prayer sessions, thoughtful reminders, personalised
biblical content and prayer journey tracking, the application encourages
users to continue bringing their concerns before God. The prayer journey
continues until the user personally records an answer.

**The central product message:**

***"Keep filling your cloud. Keep bringing your heart before God. Remain
steadfast in prayer."***

**END OF PRODUCT REQUIREMENTS DOCUMENT**
