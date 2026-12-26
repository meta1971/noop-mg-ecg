package com.noop.mgecg;

// FILE VERSION 0.153.0 (24 Dec 2026): (BODYREC) BodyRecRow, 'Record my movements', under the belt row on Today (copy A).
// FILE VERSION 0.153.0 (24 Dec 2026): (BELT) H10Row, 'Chest belt (H10)' with START / STOP, on Today (0.153.1: under the rings, and not while the records are read) and on the ECG tab (above Start ECG reading), copies A and H.
// FILE VERSION 0.153.0 (24 Dec 2026): (BODYVIEW) one row on Today's lower part ('My body, live 3D', copy A only) and one in You > Research and tests (BodyActivity). Nothing else changes.
// FILE VERSION 0.151.1 (23 Dec 2026): (ASK) Today: one quiet line for a run that is missing (RunsAskUi.today, at most once a day); You > Settings > Display: its switch.
// FILE VERSION 0.151.1 (23 Dec 2026): (TRUTH) the Sleep page's skin temperature range counts from 90 min after bed; no range on a night under 2 h asleep.
// FILE VERSION 0.151.0 (23 Dec 2026): (SAFELINE) a rhythm word that gives no answer says 'not an all-clear' in every row that shows it; 'Last ECG' is the newest reading, also when it has no heart rate. (ACTIVE) the activity check is installed here too.
// FILE VERSION 0.151.0 (23 Dec 2026): (CHEST) the Rest page's card 'BREATHING AND POSITION, CHEST BELT' (NightChestCard.add, one line); it needs an hour or more of H10 chest acceleration.
// FILE VERSION 0.151.0 (23 Dec 2026): (TESTLIST, FINDALL) You > Research and tests: the row 'Runs to do' (RunsToDoPage); the FIND box finds every settings row, opens its group, scrolls to the row and frames it for 2 s (FindRows).
// FILE VERSION 0.151.0 (23 Dec 2026): (LIGHT) one line each on Today, Rest, the Recovery page and the ECG page ('See it in light', LightGate) and the 'Light views' switch in Display. Nothing else changes.
// FILE VERSION 0.151.0 (23 Dec 2026): (MGLAB) You > Research and tests: the Self-check rows after the self-test (SelfCheckActivity.addRow).
// FILE VERSION 0.151.0 (23 Dec 2026): (GUESS) Today: the sealed guess card under the morning feel card, 04:00 to noon until opened (GuessPage, GuessStore).
// FILE VERSION 0.150.0 (22 Dec 2026): (U4) REVIEW149 NIT-1: two comments no longer say the opening screen shows once per process (since f2c8345 it shows on every launcher cold start). Comments only.
// FILE VERSION 0.149.0 (21 Dec 2026): (U) on a night without the chest strap (STAGER2) the sleep detail says, under the stages, where the stages and the sleep start come from (Stager2Night.userLine), the stage card's note is STAGER2's (with the dataset credits) instead of V3's, and the Research rows add the minutes the onset frame credited. Display only.
// FILE VERSION 0.148.0 (21 Dec 2026): (K) FIX ROUND ring text (coordinator's decision): under the Today rings, 'Trends ring: two or more at once is the stronger sign.' (TrendChange.RING_TWO); display only, the ring's rule unchanged.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) (N3, agent NORMSBODY) the Rest page's Efficiency row gets SleepNight.EFF_NOTE under it. Text only.
// FILE VERSION 0.148.0 (21 Dec 2026): (E) Today: an optional 'How do you feel? 1-5' card under the Morning brief, once a morning (04:00-12:00), 'Not now' hides it until tomorrow (MorningFeel; one events row per tap).
// FILE VERSION 0.148.0 (21 Dec 2026): (C) the ECG board's 'THE STRAP SAYS' shows the stored key in StrapWords.displayKey words (keys unchanged).
// FILE VERSION 0.149.0 (21 Dec 2026): (W) the opening screen: on every cold start of Today from the launcher icon (MainActivity notes it; coordinator 22 Dec: no once-a-process gate), a full-screen overlay over the loading Today for about 2 s: the ECG ring's own glowing sphere (SphereRing, gold) pulsing once a beat at the latest night resting heart rate, the latest reading's average beat round its rim as EcgRing draws it, the app's label, a greeting by the hour and one line from stored data (last night's recovery words, else the last ECG reading's date); a tap skips it; static 0.8 s when animations are off; switch You > Settings > Display > 'Opening screen' (prefs ux, default on). Reads only (HealthActivity.Opening, OpeningTest).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL N2, REVIEW-FINAL, 20 Dec) the grey band's row reads 'Estimate (lock lost)' (HealthModel.EST_BAND_*).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-8, REVIEW-CODE-2, 20 Dec) when every heart-rate second of the 24 h was left out (no trusted low / average / high), the Heart page 'Last 24 hours' row and Today's 24-h strip show a dash with the left-out note (HealthModel.allLeftOut) instead of vanishing.
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL ZONE, main-session decision, 20 Dec) WHERE THE TIME WAS SPENT: the trusted zone bar is followed by the left-out time as its own grey band, with a row 'Estimate (lock lost)' and a line giving that time by zone at the walking-corrected heart rate (zoneBar147 / estBand147; HealthViews.ZoneBarView unchanged). Display only.
// FILE VERSION 0.147.0 (19 Dec 2026): (FIXM2) MERGE of FIX-C's NEEDS: the HEART RATE NOW label and grey use the settled trust rule with motion (HealthModel.trustTag(d) / liveTrustTag(d, ms) / greyHr(d, live, ms): 'wrist still' and the re-lock guard C1). (FIXS4) the 24-hour low / average / high say how much was left out (HealthModel.leftOutNote(d.hr24LeftOutS)) on the Heart page, the 24-h card and Today. (FIXS3) the effort note no longer says 'as on the Activity screen' (that screen now uses this strap's own walking correction).
// FILE VERSION 0.147.0 (19 Dec 2026): (N6) chipLine: 'It is checked after each pull from the strap, when the strap changes an optical setting.' (was 'after each reading': wrong, AfeWatch runs after every pull). (E1) You > Your data, copy A only: 'Export everything (all straps + H10)' with a period chooser (ExportService, ExportAll), its last result line and 'Send the last export of everything'. (TEXTS) the opcode probe text says opcode 62 is no longer sent (it set off the sensor-chip fault 3 / 3; AUDIT-DECODE S17, AUDIT-TEXT M3), the battery-pack probe file name explained (S18), 'the next pull or reading checks it again' (S15), the irregular-pulse steps ask for a reading of at least a minute (S6). (REVIEW-CODE BUG-1) the Export everything button refuses with a toast while an export runs. (FIX-A SMOKE-1) the export-everything note's three pref reads sit in a try.
// FILE VERSION 0.146.0 (18 Dec 2026): (E1REM, SPO2NIGHT, SPO2CALC, GTEST, CATCH, B5HINT) Rest page: the architecture card through SleepArch's Context form (the night's REM latency kept in the cache, the 14-night median shown, E1); research mode: the SpO2 card adds the night line of the strap's windows (Spo2Night, A8) and, where this night's red / infrared catches exist, the phone's SpO2 beside the strap's byte 82 on the same seconds, labelled 'formula not yet checked' (Spo2Calc rows in spo2_calc*.csv, read on a worker, A7). You > Research and tests > RESEARCH: 'Guided tests' (TestSheet, copies A / B / C, not in copy H), the SpO2 window catch rows, and in copies B / C a one-line hint to run the settings and opcode readers on that strap too (B5). Display only: no strap command, stored value or setting is changed by these lines.
// FILE VERSION 0.145.0 (17 Dec 2026): (DAILY) D1 the strap heart rate on Today's HEART RATE NOW card and the Heart tab says how long the pulse lock has been lost (HealthModel.trustTag: held or lost 10 s or less normal, 10-30 s ' · estimate', over 30 s grey + ' · estimate, pulse lock lost N min'); the heart-now rows give the measured trust (HealthModel.LOCK_INFO). D2 a coverage line under HEART RATE NOW: 'Pulse locked X % of awake time today · N still minutes' (TodayModel.coverLine; still minutes = stress v3's StillGate count). Text / colour only.
// FILE VERSION 0.145.0 (17 Dec 2026): (REM) the Rest page says under the stages which beats staged the night (StageRingLayout.beatSourceLine: H10 chest beats or strap beats), when stager V3 drives the night; and adds NightCpc's 'HEART-BREATHING COUPLING · H10 · RESEARCH' card (nights with 2 h or more of H10 ECG; hidden otherwise).
// FILE VERSION 0.145.0 (17 Dec 2026): (COPYH) copy H (CopyB.H): the Today page with no strap record says 'This copy records the Polar H10 only.' (CopyB.H10_ONLY); copyhaudit fixes: no logger banner ('Turn on the day logger') and turnOnLogger() only says the line.
// FILE VERSION 0.145.0 (17 Dec 2026): (REVIEWFIX) review 145: F3 the effort note's chest-strap loads in full words (still and light 0, arm work 0.01, walking 0.12; running 3 a choice); NIT 7 copy H shows no NO RECORDS YET card; NIT 10 onDestroy calls DayPulse.drop().
// FILE VERSION 0.145.0 (17 Dec 2026): (BURSTS) the Today page shows DAYTIME PULSE SNAPSHOTS under HEART RATE NOW (DayPulse.add: today's R26 bursts from waking or 04:00 to the newest record, each with time, pulse, RMSSD, breathing and quality, a small chart; hidden with no burst).
// FILE VERSION 0.145.0 (17 Dec 2026): (EFFORT) effort with its trust split: the Today EFFORT card adds 'N min from movement (pulse lock lost)' and fillEffort shows the split (TodayModel.splitText: heart-rate minutes and load from seconds with the pulse lock held, motion-only minutes and load where it was lost, by movement band) and the rule; motion-only minutes are grey on the Effort ring (LaneRingLayout.effort).
// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) the Stress page (fillStressV3): the HRV row says how many still minutes today the HRV part is based on ('based on N still minutes today: HRV worked out in M min, points in K min', or 'too few still minutes today (N; needs 10)'), and the breathing row likewise (StressV3.hrvLine / brLine; still = StillGate: wrist still, awake, pulse locked).
// FILE VERSION 0.144.0 (17 Dec 2026): (ECGRING) the ECG card on Today (ecgHeroCard): the picture left of the heart rate is the reading's own ECG round a ring in the other rings' style (EcgRing; his words 17 Dec 18:03 'Use the ECG waveform round the circumference, like the other rings') with its own short caption; the beat disc and its caption stay as the fallback when the reading has no averaged beat. The heart rate, beats, clean and timing lines are unchanged. Display only.
// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) the Sleep page (fillSleep) says night rule 16 in plain words (quiet still or up stretches under 3 h, at most 90 s walking, heart rate within 3 bpm of the sleep heart rate around them; was 30 min / 6 bpm), that the strap's state comes from movement alone, how long the up state lasts once on (nap note), and where the strap sits (one placement note). Text only.
// FILE VERSION 0.142.0 (16 Dec 2026): (GAPLINE) the HEART RATE, LAST 24 HOURS card has one plain line under its legend: the hours with a stored heart rate and, roughly (15-minute bins), each stretch of 30 minutes or more with little or none (GapLine, from the bin counts HeartGraph.load makes; no new query, nothing stored or exported). Three lines tagged '// 0.142.0 GAPLINE' (UpdateCheckTest.un142 strips them: the 0.141.0 file byte for byte).
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141 F2 / N5 / N7: the HEART RATE NOW row's live breathing value reads '13 a minute (estimate; not yet checked on you)' (LiveBreathRolling.kvText; the row's stale 'last 5 min' comment corrected: the label is 'Breathing (live, last minute)'); Today's Breathing row and the Breathing dialog give their clock times in DayBreath.LONDON, the zone of their day boundary (HealthModel.dayBreath), not the phone's zone. Text only; no layout change.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) sleep audit of 15 Dec: (A) 'Time to settle' / 'Settled after' / '(settling N min)' now read SleepNight.SETTLE_LABEL 'Still before sleep was called' with SETTLE_NOTE (the strap waits about 10 minutes of stillness before it calls sleep; not how fast you fell asleep); (C) Recovery v2's page lists HR settling under SHOWN, NOT COUNTED (weight 0) with RecoveryV2.SETTLE_WHY, the other weights / 0.95, and the quality words from RecoveryV2.qualityText (D); (E) the night breathing rows carry their source (SleepNight.brLabel / brSourceTail: 'from beats and wrist movement'), and the Breathing dialog adds it after last night's value; the Today 'Last night' row and the Breathing row are tight one-line rows and stay as they were. Rest's first / last 3 h HRV now come by the night value's rule (SleepNight, B). Research toggle words for v2's parts.
// FILE VERSION 0.141.0 (15 Dec 2026): (DAYLIVE) breathing by day and live. The HEART RATE NOW card's panel (fillHrNow) has the row 'Breathing (live, last 5 min)' (LiveBreathRolling.LABEL:
//   a smoothed value, or a dash with what it needs); Today has a 'Breathing' row card right after the 'Last night' row (breathRow: the live or latest still-stretch value, today's value with
//   how many still stretches it comes from, last night's) and a tap opens a plain dialog (showBreath: today's still stretches with time, value and 'beats, agrees with wrist movement' /
//   'beats' / 'no clear rhythm from your beats' (by day the number comes from the beats only), the coverage, the live value, how it works and what is not yet checked).
//   StressV3 and LiveBreath (ECG graph) unchanged.
// FILE VERSION 0.140.0 (15 Dec 2026): (LIVETRUST) the strap heart rate on Today's 'HEART RATE NOW' card and the Heart tab says 'pulse locked' when the newest per-second record's
//   pulse-SNR byte 108 is not -128 and 'estimate (moving)' when it is -128 (lock lost), after its age (shownLabel; text only, same styles, no layout change); beside a live number only
//   when that record is within 60 s of the live sample (review 140 M5). (RAWCAP) Research and tests:
//   'Raw motion capture (timed)': a length row (30 / 60 / 120 min, default 60) and a START / STOP button with its status line (MainActivity.rawCaptureStart / rawCaptureStop; off until START).
// FILE VERSION 0.130.0 (11 Dec 2026): (v1 Recovery page) 'Missing for this night' lists SpO2 when the night has no valid SpO2 window (validWindows == 0); the old test day.spo2 == null never fired (Spo2.summarize always returns a Summary).
// FILE VERSION 0.129.0 (10 Dec 2026): (SAFEKEEP) three texts only: the Storage button reads 'Storage: space, archive, weekly backup, restore', its Find label and keywords follow.
// FILE VERSION 0.129.0 (10 Dec 2026): (MEANING 0.129.0, builder M) every ring page gets 'WHAT THE NUMBERS MEAN' under its ring and chips (addMeaning: RingMeaning rows, RingMeaningView card), and the Recovery page one hook below it for builder X (XrefCard.addTo: X's 'More from your data' card); the rings, chips, Z and the 'how it is worked out' cards are untouched (RingMeaningTest compares them with 0.128.0).
// FILE VERSION 0.129.0 (10 Dec 2026): (XREF) onDestroy closes a 'More from your data' detail page left open (XrefCard.dismissAll); nothing else in the page's life changes.
// FILE VERSION 0.128.0 (10 Dec 2026): (NavRules) Back on Heart, ECG, Rest and You goes to Today (Back on Today leaves as before); a ring page goes back to the tab it was opened from
//   (Find on You = You; its '<' link and pill name that tab; ringFrom); the extra 'ring' (NavRules.EXTRA_RING) opens a ring page from a notification (onCreate, onNewIntent: openRingFromOutside).
//   Words: Stress's 'usual' is its 7-day average (LaneRingLayout.stressSub / stressVsWeek); Fatigue's 'Added today' points with one decimal like its lanes. No number changes.
//   Review fixes: one name for the stress week number on both stress pages ('7-day average N'); the Effort page's 'Load points' with one decimal as the sphere chip; the Heart Watch page
//   offers 'Start an ECG now' also within 12 h of an irregular pulse pattern (NavRules.ecgPill), so the note's 'Take an ECG' always has a button.
// FILE VERSION 0.126.0 (9 Dec 2026): the Recovery ring page shows a colour key (colourKey) instead of the long legend paragraph; the fatigue colour is judged on the printed number.
// FILE VERSION 0.125.0 (8 Dec 2026): the Recovery ring page shows the DAILY RECOVERY SPHERE (DailySphere / DailyData / DailySphereView: yesterday 04:00 to now in four lanes round a split sphere, Recovery left, Fatigue right; tap a dot for its name, the sphere for the numbers behind it) in place of the 30-night ring, which stays one tap away; loaded off the main thread when the page opens. SELF-TEST card (0.124.0) as before.
// FILE VERSION 0.123.0 (7 Dec 2026, READUX): the ECG tab's readings by day are replaced by one 'All readings' card that opens the Readings page (ReadingsActivity); the SAVED READINGS card gets an 'All readings' link to it. Nothing else changes.
// FILE VERSION 0.123.0 (7 Dec 2026, LEADUX): the Lead runs card (LeadPage.card) under Start ECG reading on the ECG tab. (INT123: line added at the merge; LEADUX changed one line here.)
// FILE VERSION 0.122.0 (7 Dec 2026): (REV122) Heart Watch's night-sign rows and note say band widths of the one usual (UsualRule), not 'spreads' (median absolute deviation);
//   the KEY STATISTICS note gives the three tiers (green within or a little off, amber clearly off), not 'amber two spreads, red further'.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) night vitals words: breathing with 1 decimal only when precise (SleepNight.brText), SpO2 'windows below 94 %' as 'N of M' with the share of the
//   night, one resting heart rate (the night's) on Today / Heart, skin '(min to max, asleep after the warm-up)'; Rest (Research mode): NightPerfusion's pulse-wave snapshot card.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) maximum heart rate = HrProfile.maxHr (a measured peak, else Tanaka from the year of birth; 'Maximum heart rate' in Your numbers now
//   saves a measured peak, blank = the formula) and a 'Heart-rate-lowering medicine' row (labels formula zones); EFFORT card: the zone bar is the effort's own zones and window
//   (TodayModel zoneMin, Edwards 50-90 %, since wake-up or 04:00; it drew the 24-hour 5-zone seconds) and the caption says 'since hh:mm'; steps = the corrected estimate (raw in
//   the details); the effort ring's hours = the effort minutes (RingUnits.effort(day)); 'Lowest five minutes' = the night resting heart rate; the Rest and Heart answers and the
//   Rest card use THE usual (UxLogic.nightRange, UsualRule); ages from HrProfile.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122S) every tab keeps its scroll position when it is drawn again: the load at the 60 s refresh, on return and after Sleep goal (was: Rest and ring pages only; You, Today, Heart and ECG went to the top), the import notes on You, the alarm sheet on Today, an earlier night on Rest (shown as drawn before while it is read again; the night-load end keeps the place). renderKeepScroll restores through ScrollKeep (before the first frame, no frame at the top).
// FILE VERSION 0.121.0 (7 Dec 2026): (SLP60) the p60 rule: Rest shows 'Asleep 7 h 20 · awake 25 min after you first fell asleep · woke twice for 5 minutes or more.' under the
//   ring; the Sleep ring page's 'Awake in bed (not counted as sleep)' becomes 'Awake after you first fell asleep' and 'Woke for 5 minutes or more'; restless spells are
//   Research only (ring page, recovery page); THE SHAPE OF IT says light + deep + REM = asleep. Numbers come from SleepNight / HealthModel (stagerWake, staged).
// FILE VERSION 0.120.0 (7 Dec 2026, review): THE WHOLE NIGHT 'Confidence 60 % or more' = the time share of V3's blocks at 60 % or more (= 100 - the hatched share, the chips' rule).
// FILE VERSION 0.120.0 (7 Dec 2026): (SL11c) sleep stager V3 drives the night (HealthModel.V3_MAIN): nightBlocks draws V3's blocks cut where its confidence crosses 60 %
//   (SleepStagerV3.Result.blocks), hatched under 60 %; chips, THE WHOLE NIGHT, the sleep ring page and the stage confidence card read 'Confidence 60 % or more' (binSure =
//   V3's mean confidence of the bin >= 0.6, so sureBins never compares V3 with itself); the card's note names the method. Stage minutes = V3's.
// FILE VERSION 0.119.0 (6 Dec 2026): the night's stages, display only (SL1). The night ring on Rest, on the Sleep ring page and on Today's LAST NIGHT card is NightRingView (the sleep sphere lit to
//   your need with the night round it as a radial hypnogram: deep, light, REM, awake lanes in a colour-blind-safe palette, striped where the two stage estimates disagree, clock-hour ticks, bedtime
//   right of 12 o'clock) in place of the heart trace coloured by stage; under it a row of four chips (stage, time, % of the night; Research mode adds 'agree N%', the share where the two estimates agree) and one legend
//   line. Rest's THE WHOLE NIGHT card draws the night as a hypnogram (HypnogramView: clock times along the bottom, awake / REM / light / deep rows, hatched where less certain) with the note
//   'Estimated from heart rate and movement; not a sleep-lab measurement.' Both draw from StageRingLayout.Block lists (nightBlocks), not from the stager. The chips are two rows of two; Today's
//   list puts the time and % under each stage name, and THE WHOLE NIGHT's row names are at least 58 dp (wider at a bigger text size), so nothing is squeezed at the 1.3 text step. Stage minutes are unchanged.
// FILE VERSION 0.117.0 (6 Dec 2026): screens only (plan117 F4, F5, F9). UxKit.initMode in onCreate. You > Settings: the 'Research mode' switch after this copy's card; Simple mode hides the research rows of Labels.TABLE (Multi-strap runs, near-live / live raw / auto-restart, pro display / 500 Hz graph / smoothing, scale / chain / strap model / custom corner / roll-off / live low-pass / stabiliser, every Research and tests row but Restart strap, live frames, older screens, analysis code, recover, BP research, 12-lead, 8-settings reader); Research mode shows every 0.116.0 row. Restart strap and a sensor-chip line move to the top of Research and tests (both modes). Today: quick row [Start ECG] + 'Last ECG · 66 bpm · Regular · 2 h ago ›' under the greeting; the hero strip keeps its height while it loads. ECG tab: Start first, latest card [Share PDF] (Send in Research mode), research tools gated; board R WAVE tile and average-beat caption from ScaleSetting.SCALE_TAG and PdfLayout.stripBandText (the trace is EcgR16Analyzer.stripQuiet: strap high-pass undone, then improvedFilter). Nav: long press on ECG starts a reading. pillButton 48 dp + role Button, chipSmall 11 sp; fillEcgPanel shows the report's summary colour (ecg-sum). Plain failure words in Simple mode. No setting key, default, measurement or command changes.
// FILE VERSION 0.116.0 (6 Dec 2026): Health > You > Research and tests > RESEARCH: row "Strap high-pass corner (this copy)" (number field 0.20-0.60 Hz, 3 decimals, stored per copy by EcgScenario.setCopyCorner, which also makes it the headline corner) with a one-line note. Home: a "STRAP SENSOR CHIP" card from AfeHealthPrefs.banner (prefs only, no file read, never blocks) when the last console read showed the AFE not taking its settings; the Restart strap button calls AfeHealthPrefs.restartSent before its "Restart sent." toast so the card hides until a newer console is read (N1).
// FILE VERSION 0.114.0 (5 Dec 2026): text only: the ECG scale dialog (askScale) gives the 5 Dec held-run measurement (0.0636, 95 % 0.059-0.066), the strap's 64/1000 and the Apple Watch comparison; the 0.0763 claim is gone. The value stays 0.06358.
// FILE VERSION 0.112.0 (5 Dec 2026): Health > You > Research and tests > RESEARCH: switch "Read opcodes during the next reading (read-only)" (research_opcode_inreading, default off) under the "Read opcodes (read-only)" button and its note (InReadingProbe).
// FILE VERSION 0.111.0 (4 Dec 2026): Health > You > Research and tests > RESEARCH: button "Read opcodes (read-only)" under the AFE button (OpcodeReadProbe).
// FILE VERSION 0.110.0 (4 Dec 2026): Today's eighth ring, TRENDS (TrendsRing): one dot per measure against your own usual (the Trends cards' own verdicts), the count CLEARLY outside your usual (more than one band width) in the middle; built off the main thread and kept, the ring redrawn in place when it changes; tap it for the Trends screen, which then starts with the big Trends ring. The seven rings, their pages and data are unchanged.
// FILE VERSION 0.108.2 (3 Dec 2026): the night ring on Rest and on Today's LAST NIGHT card and the avatar ring on You are spheres like every other ring (SphereRing / DotRing.UnitRingView): the night as one beat of the heart trace per five minutes of sleep, coloured by stage, lit to your need; the Rest page puts the chip under the sphere and adds the legend line. The old 270-degree dot ring (HealthViews.StageRingView) is no longer used.
// FILE VERSION 0.108.0 (2 Dec 2026): follower mode, stage 1 (FollowerLink, FollowerCard). Copy A's copy card: a line per other installed copy (version, strap link, battery, settings as A, seen N s ago, from a
// ping / pong when the settings screen opens and every 30 s while it shows) and the switch "Keep copies B and C on the same settings as this copy" (follow_sync, default on). Copies B and C: a banner at the top of
// Settings ("Copy C follows copy A: these settings come from A") and the synced rows of Everyday, ECG readings, ECG graph and Research greyed and read-only while A has the switch on; a slim card at the very top
// of Today ("Copy C · follows A · strap ··:32:47 connected · Start runs from copy A", tap = open copy A). No preference key or default changed; Today's other cards untouched.
// FILE VERSION 0.107.0 (2 Dec 2026): You > Settings clean-up. A card at the top says which copy this is (A / B / C in a coloured circle), its version and the strap it is locked to (last two bytes of the address only). Groups now: Everyday (start, cuff, phone-buzz guard, silence the phone, morning summary, battery alert), Multi-strap runs (new, text and one explaining row), ECG readings, ECG graph, Alerts and strap link, Your numbers, Display, Research and tests (packet counters, 12.8 s research, sub-second clock moved here). "During a reading" is merged into Everyday. Every preference key and default is unchanged; rows moved and some labels renamed only. Today tab untouched.
// FILE VERSION 0.105.1 (2 Dec 2026): the nap note says that getting up during the night does not end it (SleepNight.upBridge). Text only.
// FILE VERSION 0.104.0 (1 Dec 2026): Settings > ECG readings: 'Offer a cuff reading before and after an ECG' (cuff_offer, default on).
// FILE VERSION 0.101.0 (29 Nov 2026): the gain row of the graph settings reads 'Graph gain (live and strips)' because the saved strips now follow it. New button Your data > 'Add beat data to earlier readings' (rebuildReadings: ReportRebuild adds the new meta tags to old reports from their raw files, with a Start / Stop dialog). Nothing else changed.
// FILE VERSION 0.100.0 (29 Nov 2026): Health > Data and tools has three rows for the live graph: gain (Auto, 5, 10, 20, 40 mm/mV), low-pass (off, 40, 30, 20 Hz) and baseline stabiliser (off, 0.5 Hz), with a note that they change the picture only.
// FILE VERSION 0.98.0 (28 Nov 2026): a BLOOD PRESSURE card (last cuff reading, median of one sitting, last seven) on Today and the ECG tab with a 'cuff reading for this ECG?' prompt after a saved reading; a 12-lead session link (TwelveLeadActivity). Cuff log only: nothing is estimated from the strap.
// FILE VERSION 0.97.0 (28 Nov 2026): Today opens with the ECG card (beat disc, numbers, a 10 s stretch of the strip) and has a LAST NIGHT card (dot ring by stage); the ECG tab is rebuilt on board 17 (strip with gaps and quality ribbon, six tiles, two opinions, average beat, 24 h heart rate with the readings, saved readings); tapping a strip opens the wide view (StripLandActivity). EcgBoard has the views.
// FILE VERSION 0.99.0 (28 Nov 2026): Today in the order rings, Sync now + Full pull, You slept, then the rest (board 20); every ring page opens with UnitRingView (thin score arc, every dot one real unit, RingUnits); the Active ring page has no second day dial.
// FILE VERSION 0.96.0 (28 Nov 2026): every ring page opens with the ring at full width as a dot field (DotRing.BigRingView), the number and caption inside it; Today's small rings are plain arcs again (DailyViews).
// FILE VERSION 0.95.0 (28 Nov 2026): the avatar ring is a dot field; the Active ring page opens with the day as 1,440 dots (DotRing.DotDayView).
// FILE VERSION 0.94.0 (26 Nov 2026): the latest-ECG card on Today and Heart also shows QT (from the stored ECG history), R wave and noise (from the readings behind the Trends screen, filled in a moment after the card is drawn) against your usual, the unit under each bar says readings, and a Rhythm button opens the Rhythm screen.
// 0.71.0 (18 Nov 2026): Today: a tap on a ring opens that ring's OWN PAGE (back arrow, the ring's number, then how it is worked out) instead of a drop-down card under the rings; the system Back key returns to Today at the same scroll position. Rest: the SLEEP RESEARCH section (regularity, last nights, 24 h heart-rate rhythm, age studies, sources) sits on the page itself; the two cards above it jump to it. The You page entry stays.
// 0.64.0 (16 Nov 2026): You tab: FIND row and WELLBEING AND INSIGHTS shortcuts at the top; Heart Watch panel: IF THE PULSE FLAG SHOWS steps (no alert rule changed); sleep goal printed with one decimal.

// 0.63.0 (16 Nov 2026): Today: the seven equal rings are back as in 0.61.0 (0.62.0's hero row removed); a DAILY OUTLOOK card for the plan sentence; KEY STATISTICS (the night monitor) moved up under it, each line with its distance from your usual. Taps and panels unchanged.
// 0.61.0 (15 Nov 2026): answer line at the top of Heart, Rest, ECG and You (a sentence in words against the person's own earlier nights, UxLogic); one status strip on every tab with a sheet of what needs attention (logger, link, old records, notifications, exact alarms, battery, Do Not Disturb access); Rest card "against your own usual" with range bars; Today opens by the time of day (the wellbeing card is "This evening" from 18:00 and sits under the rings in the daytime); specific empty states; Display settings on You (text size, brighter secondary text, bigger tap targets, UxKit).
// 0.58.0 (15 Nov 2026): the MORNING BRIEF card at the top of Today (WellbeingActivity / WellbeingModel): the main opinion counted from the last 14 days of sleep, tap for the wellbeing page. 0.57.0: Phone-buzz guard and Silence-the-phone rows on You (RingGuard / QuietPhone).
// 0.56.0 (14 Nov 2026): the seventh ring, HEART WATCH (AlertEngine / AlertWatch): usual / WATCH / CHECK from the pulse rhythm at rest, the heart rate at rest and the night signs; detail panel with what to do.
// 0.55.0 (14 Nov 2026): each ring has its own colour (DailyViews.RING_COLORS); a Quick guide link under the rings and a Quick guide row on You; plainer strap line on the sync strip ("pages not copied yet", "Strap link is on/off").
// 0.51.0 (10 Nov 2026): You > Settings > RESEARCH fold: Read strap settings (read-only) and the Lab S switch.

// 0.42.1 (5 Nov 2026): the ECG tab shows this week and the streak, with a Reminders button under it (Sync now on the Today tab is the pull; no second button). 0.39.0 (3 Nov): Settings switches "Research: averaged beat, QT and HRV from 12.8 s" and "Write reconstructed_waveform files". FILE VERSION 0.9.0 (23 Oct): the heart-first personal health app. Research only.

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import static com.noop.mgecg.HealthViews.*;

/**
 * Today, Heart, ECG, Rest and You, laid out like a glass-and-glow fitness app but about the heart: live heart rate, the ECG
 * readings the strap makes, sleep with its stages, SpO2, and how resting pulse moves over the nights. Everything is computed on
 * this phone from the strap's own records. Sleep stages, recovery-style comparisons and zones are estimates and say so.
 * RESEARCH ONLY, not a medical device and not a diagnosis.
 */
// >>> RINGBUILD FILE VERSION 0.123.0 (7 Dec 2026): the ring pages of Recovery, Effort, Active, Stress, Fatigue and Heart Watch draw their ring in the Rest circle's layout (LaneRingView,
//   LaneRingLayout: lanes, chips per lane, the ring's legend); Recovery v2's panel (the parts adding up to the score, SHOWN NOT COUNTED), Stress v3's, Fatigue v2's (four lanes, twelve
//   parts, v1 beside it); Today's grid: lane rings 3 to a row (MOCK_R R3b), Fatigue from v2 (worked out on the load thread, none on the UI thread); Research and tests: 'Recovery: the
//   old rule (version 1, two inputs)'. Every change in this file sits between '>>> RINGBUILD' and '<<< RINGBUILD' or on a line marked RINGBUILD, for the merge with LEADUX / READUX.
// <<< RINGBUILD
public class HealthActivity extends Activity {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private FrameLayout content;
    private NavBar nav;
    private int tab = 0;
    private HealthModel.Data data;
    private volatile boolean loading;
    private volatile long loadStartMs = 0L, loadGen = 0L;      // 0.113.0: when the running load began (uptime ms: deep sleep is not counted) and which load it is
    private long shownGen = 0L;                                 // 0.113.0 review: the newest load whose result was shown (main thread only)
    private boolean loadedOnce = false;                  // 0.13.4: the first load has finished (so "no records" is true, not just "not loaded yet")
    private TextView todayHrNum, todayHrSub; private String todayHrSubTail = "";               // 0.13.4: the Today heart-rate card follows the live frames
    private volatile List<ActivityDetector.Bout> actBouts = new ArrayList<ActivityDetector.Bout>();
    private volatile String actLine = "";          // today's activity in one line, read off the main thread
    private volatile int actMin = -1, actGoal = 240;           // 0.54.0: moving minutes today and the goal, for the ACTIVE ring (-1 = no data)
    private volatile ActivityPlus.DayStats actToday; private volatile long actStatsAt;      // 0.54.0: today's all-day figures (moving, still stretches, by the hour)
    private volatile List<TrustData.Day> trustDays = new ArrayList<TrustData.Day>(); private volatile List<String> trustIngests = new ArrayList<String>(); private volatile long trustAt;      // 0.54.0: what to trust in the last two days
    private volatile String syncRange = "", syncBattery = "";     // 0.21.0: for the sync card's explainer, read off the main thread
    private final java.util.HashSet<String> openCards = new java.util.HashSet<>();     // 0.21.0: which explainers are open (they stay open when the screen refreshes)
    static volatile int pendingTab = -1;               // 0.22.0: set by the old screens when they hand back to a tab (onNewIntent is not always called)
    private volatile String syncSub = "";           // 0.20.0: the strap line of the sync strip (pages behind, battery), read off the main thread
    private TextView syncTitleTv, syncSubTv;
    // >>> DAILYSPHERE 0.125.0
    private DailySphere.In dailyIn; private LaneRingLayout.Model dailyModel; private boolean dailyLoading, dailyShow30; private long dailyAt;
    // <<< DAILYSPHERE
    private int ringPage = -1;                       // 0.71.0: which ring has its own page open on Today (0 recovery, 1 effort, 2 active, 3 sleep, 4 stress, 5 fatigue, 6 heart watch), -1 = the Today page itself
    private DailyViews.RingsView todayRings;          // 0.110.0: Today's rings as drawn now (the Trends ring is updated in place)
    private int ringBackY;                            // 0.71.0: Today's scroll position, put back when the ring page closes
    private int ringFrom = NavRules.TODAY;            // 0.128.0: the tab the open ring page was opened from (Back, its '<' link and its pill return there; ringBackY is that tab's scroll)
    private final String[] ringBig = new String[7], ringLab = new String[7], ringCapT = new String[7]; private final int[] ringCol = new int[7]; private final float[] ringFrac = new float[7];      // 0.71.0: what each ring shows, kept for its page
    private LinearLayout srBox; private long srBoxAt;      // 0.71.0: the SLEEP RESEARCH section of the Rest page, kept between redraws so the scroll position survives
    private TextView liveNum, liveUnit;
    private HealthModel.Data liveData;
    private final Runnable liveTick = new Runnable() {
        @Override public void run() {
            if (tab == 1 && liveNum != null && liveUnit != null) {
                int h = shownHr(liveData);
                liveNum.setText(h > 0 ? String.valueOf(h) : "\u2014");
                liveUnit.setText("  " + shownLabel(liveData));
                liveNum.setTextColor(UxKit.muted(HealthActivity.this, shownGrey(liveData) ? MUT : INK));      // 0.145.0 DAILY: D1: grey after 30 s without the pulse lock
            }
            applyLink();
            if (tab == 0) updateSyncStrip();                      // 0.20.0
            followTick();                                         // 0.108.0: the copies lines (A) and the follower's Today card
            if (tab == 0 && todayHrNum != null && todayHrSub != null) {
                int hh = shownHr(data);
                todayHrNum.setText(hh > 0 ? hh + " bpm" : "\u2014");
                todayHrSub.setText(shownLabel(data).replace("bpm, ", "") + todayHrSubTail);
                todayHrNum.setTextColor(UxKit.muted(HealthActivity.this, shownGrey(data) ? MUT : INK));      // 0.145.0 DAILY
            }
            ui.postDelayed(this, 2000L);
        }
    };
    private final Runnable tick = new Runnable() {
        @Override public void run() { load(); ui.postDelayed(this, 60000L); }
    };

    // ------------------------------------------------------------------ lifecycle
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        UxKit.initMode(this);                    // 0.117.0 (F4): Simple / Research decided once, before anything else writes the ECG settings
        ActivityBefore151.install(this);      // 0.151.0 ACTIVE: this process analyses readings (PDF, light pages) also when no ECG page was opened
        StartupClock.healthStart();              // 0.67.0
        AnrTrace.startWatchdog(this);            // 0.113.0: main-thread stall watchdog (once per process, main process only)
        FrameMonitor.captureTo(getExternalFilesDir(null));          // 0.25.0: raw copies of undecoded frames
        ScaleSetting.load(this);                                    // 0.54.0
        EcgScenario.load(this);                                     // 0.79.0
        try { FollowerLink.start(this); } catch (Throwable ignored) { }      // 0.108.0: A listens for its synced settings; B / C apply a sync that waited
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(BG);
        root.addView(new GlowBg(this), new FrameLayout.LayoutParams(-1, -1));
        content = new FrameLayout(this);
        root.addView(content, new FrameLayout.LayoutParams(-1, -1));
        tab = Math.max(0, Math.min(4, getIntent().getIntExtra("tab", 0)));      // other screens open a given tab
        int askRing = b == null && (getIntent().getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0 ? NavRules.ringFromExtra(getIntent().getIntExtra(NavRules.EXTRA_RING, -1)) : -1;
        if (askRing >= 0) { getIntent().removeExtra(NavRules.EXTRA_RING); pendingTab = -1; tab = NavRules.TODAY; ringFrom = NavRules.TODAY; ringBackY = 0; ringPage = askRing; }      // 0.128.0: a notification asks for a ring page (not again when recreated or opened from Recents)
        nav = new NavBar(this, tab, new NavBar.Listener() {
            @Override public void onTab(int t) { if (t == 0) ringPage = -1; tab = t; render(); }
        });
        nav.setOnLongTab(new NavBar.LongListener() { @Override public void onLongTab(int t) { if (t == NavBar.ECG) startEcg(); } });      // 0.117.0 (F5, F9): long press on ECG = Start ECG reading
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-1, Math.round(dp(this, 68)), Gravity.BOTTOM);
        np.setMargins(Math.round(dp(this, 14)), 0, Math.round(dp(this, 14)), Math.round(dp(this, 18)));
        View scrim = new View(this) {
            @Override protected void onDraw(Canvas cv) {
                Paint p = new Paint();
                p.setShader(new LinearGradient(0, 0, 0, getHeight(), 0x0007090C, 0xFF07090C, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, getWidth(), getHeight(), p);
            }
        };
        root.addView(scrim, new FrameLayout.LayoutParams(-1, Math.round(dp(this, 130)), Gravity.BOTTOM));
        root.addView(nav, np);
        setContentView(root);
        HealthSnap hs = HealthSnap.get(System.currentTimeMillis(), HealthSnap.MAX_AGE_MS);      // 0.67.0: paint from the last load at once, refresh behind it
        if (hs != null) {
            data = hs.data; loadedOnce = true;
            actBouts = hs.actBouts; actLine = hs.actLine; actMin = hs.actMin; actGoal = hs.actGoal; actToday = hs.actToday; actStatsAt = hs.actStatsAt;
            trustDays = hs.trustDays; trustIngests = hs.trustIngests; trustAt = hs.trustAt;
            syncRange = hs.syncRange; syncBattery = hs.syncBattery; syncSub = hs.syncSub;
        }
        render();
        openingMaybe149(root, b == null, askRing < 0 && !getIntent().hasExtra("tab"), hs);      // 0.149.0 W: the opening screen over the Today just drawn (every launcher cold start, switch on); never delays or blocks Today      // 0.150.0 U4 (REVIEW149 NIT-1): 'once per process' dropped (every launcher cold start since f2c8345); the was-line follows so the line after render() stays this call
        // was: openingMaybe149(root, b == null, askRing < 0 && !getIntent().hasExtra("tab"), hs);      // 0.149.0 W: the opening screen over the Today just drawn (launcher cold start only, once per process, switch on); never delays or blocks Today      // 0.150.0 U4 (was)
        ui.post(new Runnable() { @Override public void run() { StartupClock.healthPaint(); } });      // after the first layout pass
    }

    /** Another screen's bottom bar asks for a tab while this screen is already open. */
    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        tab = Math.max(0, Math.min(4, i.getIntExtra("tab", tab)));
        int askRing = NavRules.ringFromExtra(i.getIntExtra(NavRules.EXTRA_RING, -1));      // 0.128.0: a notification asks for a ring page
        if (askRing >= 0) { i.removeExtra(NavRules.EXTRA_RING); openRingFromOutside(askRing); return; }
        if (nav != null) nav.setActive(tab);
        render();
    }

    @Override protected void onResume() { super.onResume(); if (pendingTab >= 0) { int pt = pendingTab; pendingTab = -1; tab = Math.max(0, Math.min(4, pt)); nav.setActive(tab); render(); } ui.removeCallbacks(tick); ui.post(tick); ui.removeCallbacks(liveTick); ui.post(liveTick); if (DayLog.enabled(this)) { DayLogService.ensure(this); MainActivity.startLinkHost(this); } followResume(); }

    @Override protected void onPause() { super.onPause(); ui.removeCallbacks(tick); ui.removeCallbacks(liveTick); ui.removeCallbacks(barTick); followPause(); }

    // ------------------------------------------------------------------ 0.108.0: follower mode (FollowerLink, FollowerCard)
    private boolean followLock;                                   // copy B / C: copy A sets the synced rows (read-only here)
    private int shownTab = -1;                                    // the tab last drawn, to tell "the settings screen opened" from a redraw
    // 0.155.0 FINDKEEP begin
    private android.widget.EditText findBox155;
    /** Words stand in the FIND box: the once-a-minute redraw of You waits (it emptied the box and took the keyboard away); clearing the box or leaving the tab draws it fresh. */
    private boolean findBusy155() { android.widget.EditText q = findBox155; return tab == 4 && q != null && q.getWindowToken() != null && q.getText().length() > 0; }
    // 0.155.0 FINDKEEP end
    private final java.util.LinkedHashMap<String, TextView> copyLineViews = new java.util.LinkedHashMap<>();      // copy A: one line per other installed copy
    private final java.util.HashMap<String, String> copyLineVers = new java.util.HashMap<>();
    private FollowerCard.Today followToday;                       // copy B / C: the slim card at the top of Today
    private final Runnable followChanged = new Runnable() { @Override public void run() {
        try {
            if (isFinishing() || isDestroyed()) return;
            if (!CopyB.B) refreshCopyLines();
            // was: else if (tab == 4) renderKeepScroll();                // settings from A were applied: show them      // 0.155.0 FINDKEEP (was)
            else if (tab == 4) { if (!findBusy155()) renderKeepScroll(); }                // settings from A were applied: show them      // 0.155.0 FINDKEEP
            else if (tab == 0 && followToday != null) FollowerCard.refresh(HealthActivity.this, followToday);
        } catch (Throwable ignored) { }
    } };

    private void followResume() {
        try {
            FollowerLink.start(this);
            FollowerLink.onChange = followChanged;
            if (tab == 4) FollowerLink.settingsOpened(this);
        } catch (Throwable ignored) { }
    }
    private void followPause() { try { if (FollowerLink.onChange == followChanged) FollowerLink.onChange = null; } catch (Throwable ignored) { } }

    /** Every 2 s (liveTick): copy A's copies lines and a ping every 30 s while You shows; the follower's Today card. */
    private void followTick() {
        try {
            if (tab == 4 && !CopyB.B && !copyLineViews.isEmpty()) { FollowerLink.pingIfDue(this); refreshCopyLines(); }
            if (tab == 0 && followToday != null) FollowerCard.refresh(this, followToday);
        } catch (Throwable ignored) { }
    }

    private void refreshCopyLines() {
        try {
            long now = System.currentTimeMillis(), ping = FollowerLink.lastPing();
            boolean on = FollowerLink.followOn(this);
            String aHash = on ? FollowerLink.hash(FollowerLink.current(this)) : "";
            for (java.util.Map.Entry<String, TextView> e : copyLineViews.entrySet()) {
                String l = e.getKey(); FollowerLink.Peer p = FollowerLink.peer(l);
                String s = FollowerCard.copyLine(l, copyLineVers.get(l), p, ping, now, on, aHash);
                TextView t = e.getValue();
                if (!s.contentEquals(t.getText())) t.setText(s);
                t.setTextColor(UxKit.muted(this, FollowerCard.lineState(p, ping, now) == 2 ? GOLD : INK));
            }
        } catch (Throwable ignored) { }
    }

    /** Copy A's copy card: OTHER COPIES (a line per installed copy) and the follow_sync switch. */
    private void copiesBlock(LinearLayout c) {
        copyLineViews.clear(); copyLineVers.clear();
        c.addView(caps("OTHER COPIES"), lp(-2, -2, 16));
        for (String l : new String[] { "B", "C" }) {
            String ver = FollowerLink.installedVersion(this, TriGo.pkgOf(l));
            if (ver == null) continue;
            TextView t = tv("", 12.5f, INK, 400);
            t.setLineSpacing(0, 1.2f);
            c.addView(t, lp(-1, -2, 6));
            copyLineViews.put(l, t); copyLineVers.put(l, ver);
        }
        if (copyLineViews.isEmpty()) { TextView n = tv("No other copy is installed (MG Heart B, MG Heart C).", 12.5f, MUT, 400); c.addView(n, lp(-1, -2, 6)); }
        else refreshCopyLines();
        final SharedPreferences ctl = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
        // was: c.addView(toggleRow("Keep copies B and C on the same settings as this copy", ctl, FollowerLink.K_FOLLOW, true), lp(-1, dpi(52), 10));      // 0.155.0 ROWGROW (was)
        c.addView(toggleRow("Keep copies B and C on the same settings as this copy", ctl, FollowerLink.K_FOLLOW, true), lp(-1, -2, 10));      // 0.155.0 ROWGROW
        TextView fn = tv("On: when you change a setting here, and when this screen opens, copy A sends its Everyday, ECG readings, ECG graph and Research and tests settings to B and C; there they are greyed. "
                + "Each copy keeps its own strap, strap position, notifications and readings. A copy that is recording takes them when its reading ends. Off: every copy has its own settings again (B and C keep the last ones they had).", 11.5f, MUT, 400);
        fn.setLineSpacing(0, 1.2f);
        c.addView(fn, lp(-1, -2, 2));
    }

    /** Copy B / C, while copy A keeps it on A's settings: the banner at the top of Settings. */
    private View followBanner() {
        String letter = copyLetter();
        int colour = CopyB.C ? GOLD : VIOLET;
        LinearLayout c = card(14);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(alpha(colour, 0.10f)); g.setCornerRadius(dp(this, 22)); g.setStroke(dpi(1), alpha(colour, 0.45f));
        c.setBackground(g);
        TextView t = tv("Copy " + letter + " follows copy A: these settings come from A", 14, INK, 600);
        t.setLineSpacing(0, 1.2f);
        c.addView(t);
        TextView s = tv(FollowerCard.bannerSub(letter, FollowerLink.appliedMs(this), FollowerLink.appliedN(this), FollowerLink.pendingMs(this)), 12, MUT, 400);
        s.setLineSpacing(0, 1.2f);
        c.addView(s, lp(-1, -2, 6));
        return c;
    }

    /** Copy B / C: the note at the top of a group whose rows copy A sets. */
    private void followNote(LinearLayout body, String extra) {
        if (!followLock) return;
        TextView n = tv("Greyed rows follow copy A." + (extra == null ? "" : " " + extra), 11.5f, MUT, 400);
        n.setLineSpacing(0, 1.2f);
        n.setPadding(0, dpi(6), 0, dpi(2));
        body.addView(n);
    }

    /** Copy B / C while locked: a synced row is greyed and a tap only says where it is set (Silence the phone: this copy's own Do Not Disturb access can still be given). */
    private void lockRow(View row, View inner, final String key, String label) {
        row.setAlpha(0.45f);
        row.setContentDescription(label + ", set by copy A");
        View.OnClickListener l = new View.OnClickListener() { @Override public void onClick(View v) {
            try {
                if ("quiet_phone".equals(key) && getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getBoolean("quiet_phone", false) && !QuietPhone.granted(HealthActivity.this)) {
                    android.widget.Toast.makeText(HealthActivity.this, "Copy A has Silence the phone on. This copy needs its own Do Not Disturb access: allow it, then come back.", android.widget.Toast.LENGTH_LONG).show();
                    try { startActivity(QuietPhone.grantIntent()); } catch (RuntimeException e) { }
                    return;
                }
                android.widget.Toast.makeText(HealthActivity.this, "Copy A sets this. Change it in MG Heart (copy A); it arrives here by itself.", android.widget.Toast.LENGTH_SHORT).show();
            } catch (Throwable ignored) { }
        } };
        row.setOnClickListener(l);
        if (inner != null) inner.setOnClickListener(l);
    }

    /** The heart rate to show: a live notification from the last 90 seconds, otherwise the newest logged second. */
    private int shownHr(HealthModel.Data d) {
        LiveHr.Sample s = LiveHr.latest();
        if (s != null && System.currentTimeMillis() - s.ms < 90000L) return s.hr;
        return d == null ? 0 : d.nowHr;
    }

    // was: /** D1: the shown heart rate in grey when the pulse lock has been lost for over 30 s (live: only when the newest record is within 60 s of the live sample). */      // 0.145.0 DAILY      // 0.147.0 FIXM2 (was)
    /** M2: the shown heart rate in grey at level 2 of the settled trust rule (live: only when the newest record is within 60 s of the live sample). */      // 0.147.0 FIXM2
    // was: private boolean shownGrey(HealthModel.Data d) { if (d == null || d.nowTs <= 0) return false; LiveHr.Sample s = LiveHr.latest(); boolean live = s != null && System.currentTimeMillis() - s.ms < 90000L; return HealthModel.greyHr(d.nowSinceLock, live, live ? s.ms : 0L, d.nowTs); }      // 0.145.0 DAILY      // 0.147.0 FIXM2 (was)
    private boolean shownGrey(HealthModel.Data d) { if (d == null || d.nowTs <= 0) return false; LiveHr.Sample s = LiveHr.latest(); boolean live = s != null && System.currentTimeMillis() - s.ms < 90000L; return HealthModel.greyHr(d, live, live ? s.ms : 0L); }      // 0.147.0 FIXM2: the settled rule with the wrist motion (dyn60) and the re-lock guard
    private String shownLabel(HealthModel.Data d) {
        // was: String lock = d == null ? "" : HealthModel.lockTag(d.nowB108);      // 0.140.0 (LIVETRUST): the newest per-second record's pulse lock (byte 108)      // 0.145.0 DAILY (was)
        // was: String lock = d == null ? "" : HealthModel.trustTag(d.nowSinceLock);      // 0.145.0 DAILY: D1: by the time since the pulse lock was last held (bytes 108 / 109)      // 0.147.0 FIXM2 (was)
        String lock = d == null ? "" : HealthModel.trustTag(d);      // 0.147.0 FIXM2: the settled rule (lock lost <= 60 s with a still wrist stays normal; C1 'just regained')
        LiveHr.Sample s = LiveHr.latest();
        // was: if (s != null && System.currentTimeMillis() - s.ms < 90000L) return "bpm, " + LiveHr.ageText(s) + (d == null ? "" : HealthModel.liveLockTag(d.nowB108, s.ms, d.nowTs));      // review 140 (M5): only when the record is within 60 s of the live sample      // 0.145.0 DAILY (was)
        // was: if (s != null && System.currentTimeMillis() - s.ms < 90000L) return "bpm, " + LiveHr.ageText(s) + (d == null ? "" : HealthModel.liveTrustTag(d.nowSinceLock, s.ms, d.nowTs));      // 0.145.0 DAILY: D1: review 140 M5's 60-s rule kept      // 0.147.0 FIXM2 (was)
        if (s != null && System.currentTimeMillis() - s.ms < 90000L) return "bpm, " + LiveHr.ageText(s) + (d == null ? "" : HealthModel.liveTrustTag(d, s.ms));      // 0.147.0 FIXM2: the settled rule; review 140 M5's 60-s rule kept
        if (d != null && d.nowHr > 0 && d.nowTs > 0) return "bpm, logged " + ago(d.nowTs) + lock;
        return "bpm";
    }

    private long[] ecgSecs() {
        List<HealthModel.Reading> rs = data == null ? null : data.readings;
        if (rs == null) return new long[0];
        long[] out = new long[rs.size()];
        for (int i = 0; i < out.length; i++) out[i] = rs.get(i).timeMs / 1000L;
        return out;
    }

    private void openGraph(int rangeIdx) { HeartGraph.show(this, rangeIdx, maxHr(), ecgSecs()); }

    private SharedPreferences sp() { return getSharedPreferences("today", MODE_PRIVATE); }
    private int maxHr() { try { return HrProfile.maxHr(this); } catch (Throwable t) { return 171; } }      // 0.122.0 (B122-R): the one maximum (measured peak, else Tanaka)
    private float goal() { return sp().getFloat("goal", 8.0f); }
    private String name() { return sp().getString("name", "Ame"); }

    private void load() {
        if (loading) {                                                // 0.113.0: a load that never ended froze Today for good (5 Dec 16:50: "data to 46 min ago")
            // review: uptime, not elapsedRealtime: a load that the phone's deep sleep paused (screen off mid-load, back on minutes later) is not stuck
            long ranS = (android.os.SystemClock.uptimeMillis() - loadStartMs) / 1000L;
            if (loadStartMs == 0L || ranS <= 90L) return;
            MainActivity.appLog("TODAY_LOAD_STUCK " + ranS + " s: a new load is started");
        }
        loading = true;
        loadStartMs = android.os.SystemClock.uptimeMillis();
        final long gen = ++loadGen;
        final Context app = getApplicationContext();
        final int mh = maxHr();
        final double g = goal();
        new Thread(new Runnable() {
            @Override public void run() { try { runLoad(); } finally { if (gen == loadGen) loading = false; } }      // 0.113.0: cleared on the worker too
            private void runLoad() {
                HealthModel.Data d = null;
                try { d = HealthModel.load(app, mh, g); } catch (Throwable ignored) { }
                try { GuessStore.onLoad(app, d); } catch (Throwable ignored) { }      // 0.151.0 GUESS: on this load thread, with the nights just worked out
                try {
                    ActivityStore.DayData ad = ActivityStore.glanceDay(app);
                    if (ad != null && ad.r != null && ad.r.bouts != null) actBouts = new ArrayList<ActivityDetector.Bout>(ad.r.bouts);
                    actLine = (ad != null && ad.hasData && ad.r != null)
                            ? "Active " + HealthModel.hmShort(ad.r.activeMin * 60L) + (ad.r.longestBoutMin > 0 ? " \u00b7 longest " + HealthModel.hmShort(ad.r.longestBoutMin * 60L) : "") + " \u00b7 load " + Math.round(ad.r.load)
                            : "No logged data yet today";
                } catch (Throwable ignored) { }
                try {                                                    // 0.54.0: all-day figures for the ACTIVE ring and card (at most every 2 minutes)
                    ActivityStore.DayData ad2 = ActivityStore.glanceDay(app);
                    if (ad2 != null && ad2.hasData && ad2.r != null) {
                        actMin = ad2.r.activeMin; actGoal = ActivityStore.settings(app).activeGoalMin;
                        long nowMs2 = System.currentTimeMillis();
                        if (actToday == null || nowMs2 - actStatsAt > 120000L) { actToday = ActivityPlus.stats(ad2.r.epochs, ad2.dayStart, ActivityPlus.asleepMinutes(app, ad2.dayStart, ad2.dayEnd)); actStatsAt = nowMs2; }
                    } else { actMin = -1; actToday = null; }
                } catch (Throwable ignored) { }
                try {                                                    // 0.54.0: what to trust in the last two days (at most every 5 minutes)
                    long nowMs3 = System.currentTimeMillis();
                    if (nowMs3 - trustAt > 300000L) { trustDays = TrustData.days(app, 2); trustIngests = TrustData.ingests(app, 4); trustAt = nowMs3; }
                } catch (Throwable ignored) { }
                try {                                                    // 0.20.0: strap line of the sync strip, from the last condition report (every 10 minutes)
                    String cond = StrapEvents.lastDec(app, 29), pages = "", bat = "";
                    if (cond != null) {
                        java.util.regex.Matcher mp = java.util.regex.Pattern.compile("backlog (\\d+) pages").matcher(cond), mb = java.util.regex.Pattern.compile("battery ([0-9.]+) %").matcher(cond);
                        if (mp.find()) pages = "0".equals(mp.group(1)) ? "all copied" : mp.group(1) + " pages not copied yet";      // 0.55.0: plainer than "pages behind"
                        if (mb.find()) bat = "battery " + Math.round(Double.parseDouble(mb.group(1))) + " %";
                    }
                    syncRange = StrapData.rangeLine(app);
                    String bl = StrapData.batteryLine(app);
                    syncBattery = bl == null ? "" : bl;
                    syncSub = cond == null ? "" : "Strap: " + pages + (pages.isEmpty() || bat.isEmpty() ? "" : "  \u00b7  ") + bat;
                } catch (Throwable ignored) { }
                final HealthModel.Data dd = d;
                if (dd != null) {                                          // 0.67.0: keep it for the next HealthActivity
                    HealthSnap hs = new HealthSnap();
                    hs.data = dd; hs.actBouts = actBouts; hs.actLine = actLine; hs.actMin = actMin; hs.actGoal = actGoal; hs.actToday = actToday; hs.actStatsAt = actStatsAt;
                    hs.trustDays = trustDays; hs.trustIngests = trustIngests; hs.trustAt = trustAt;
                    hs.syncRange = syncRange; hs.syncBattery = syncBattery; hs.syncSub = syncSub;
                    HealthSnap.put(hs);
                }
                ui.post(new Runnable() { @Override public void run() {
                    if (gen == loadGen) loading = false;
                    if (gen < shownGen) return;                           // review: a replaced (stuck) load that ends late must not put older data back on screen
                    shownGen = gen;
                    // was: loadedOnce = true; StartupClock.healthLoaded(); if (!isFinishing()) { data = dd; renderKeepScroll(); } } });      // 0.122.0 (B122S): every tab keeps its place (0.121.0: Rest and ring pages only; You, Today, Heart and ECG went to the top at each 60 s refresh)      // 0.155.0 FINDKEEP (was)
                    loadedOnce = true; StartupClock.healthLoaded(); if (!isFinishing()) { data = dd; if (!findBusy155()) renderKeepScroll(); } } });      // 0.122.0 (B122S): every tab keeps its place (0.121.0: Rest and ring pages only; You, Today, Heart and ECG went to the top at each 60 s refresh)      // 0.155.0 FINDKEEP
            }
        }, "health-load").start();
    }

    // ------------------------------------------------------------------ 0.61.0: answer lines, status strip, own range, display settings
    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(UxKit.scaled(base)); }

    private int tapMin() { return UxKit.bigTaps(this) ? dpi(54) : 0; }

    /** One sentence in words that answers the tab's question; the numbers sit inside the sentence. */
    private View answerLine(String s) {
        TextView t = tv(s, 15, INK, 400);
        t.setLineSpacing(0, 1.22f);
        t.setPadding(dpi(14), dpi(12), dpi(14), dpi(12));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0x14FFFFFF); g.setCornerRadius(dp(this, 14)); g.setStroke(dpi(1), 0x1F2FA8F0);
        t.setBackground(g);
        return t;
    }

    private static int nightIdx(List<TodayModel.NightStat> all, long bedTs) {
        for (int i = all.size() - 1; i >= 0; i--) if (Math.abs(all.get(i).bed - bedTs) < 3600L) return i;
        return -1;
    }

    /** m: 0 sleep hours, 1 lowest five-minute heart rate, 2 RMSSD (same rule as Trends). The first [upto] nights, oldest first. */
    private static double[] nightVals(List<TodayModel.NightStat> all, int upto, int m) {
        double[] o = new double[Math.max(0, upto)];
        for (int i = 0; i < o.length; i++) { TodayModel.NightStat q = all.get(i); o[i] = m == 0 ? q.tstH : m == 1 ? q.hrLow5 : (q.rmssd > 0 ? q.rmssd : Double.NaN); }
        return o;
    }

    // 0.155.0 NIGHTAGE begin
    /** "Last night" while its end is under 36 hours ago, else its date ("Night of Mon 22 Dec"): the newest night can be up to 5 days old. */
    static String nightWord155(long bedTs, long endTs, long nowSec) { return nowSec - endTs < 36L * 3600L ? "Last night" : "Night of " + new java.text.SimpleDateFormat("EEE d MMM", Locale.UK).format(new java.util.Date(bedTs * 1000L)); }
    /** Optical HRV of the newest night, only while that night is still last night. */
    static double opt155(List<TodayModel.NightStat> l) { if (l.isEmpty()) return Double.NaN; TodayModel.NightStat s = l.get(l.size() - 1); long end = s.bed + (long) ((Double.isNaN(s.tstH) ? 8.0 : s.tstH) * 3600.0); return "Last night".equals(nightWord155(s.bed, end, System.currentTimeMillis() / 1000L)) ? s.rmssd : Double.NaN; }
    private static String nightWord155(SleepNight.Night n) { return nightWord155(n.bedTs, n.endTs, System.currentTimeMillis() / 1000L); }
    // 0.155.0 NIGHTAGE end
    private static String nightWhen(TodayModel.NightStat q) {
        long end = q.bed + (long) (q.tstH * 3600.0);
        if (System.currentTimeMillis() / 1000L - end < 36L * 3600L) return "last night";
        return "on the night of " + new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date(q.bed * 1000L));
    }

    /** The neutral range bar: the band is the usual (0.122.0: UsualRule, the middle half of the nights in the 30 days before), the tick is their median, the dot is this night. */
    static final class RangeBarView extends View {
        private final double lo, hi, med, val; private final int col;
        RangeBarView(Context c, UxLogic.Range r, double val, int col) { super(c); this.lo = r.lo; this.hi = r.hi; this.med = r.med; this.val = val; this.col = col; }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            float w = getWidth(), h = getHeight(), pad = dp(c, 8), cy = h / 2f;
            double span = Math.max(hi - lo, Math.max(1e-6, Math.abs(hi) * 0.05));
            double a = Math.min(lo, val) - span * 0.35, b = Math.max(hi, val) + span * 0.35;
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(0x1FFFFFFF); cv.drawRoundRect(new RectF(pad, cy - dp(c, 2), w - pad, cy + dp(c, 2)), dp(c, 2), dp(c, 2), p);
            float xl = (float) (pad + (w - 2 * pad) * (lo - a) / (b - a)), xh = (float) (pad + (w - 2 * pad) * (hi - a) / (b - a)), xm = (float) (pad + (w - 2 * pad) * (med - a) / (b - a)), xv = (float) (pad + (w - 2 * pad) * (val - a) / (b - a));
            p.setColor(0x402FA8F0); cv.drawRoundRect(new RectF(xl, cy - dp(c, 7), xh, cy + dp(c, 7)), dp(c, 7), dp(c, 7), p);
            p.setColor(0x80FFFFFF); cv.drawRect(xm - dp(c, 1), cy - dp(c, 7), xm + dp(c, 1), cy + dp(c, 7), p);
            p.setColor(0x40000000); cv.drawCircle(xv, cy, dp(c, 8), p);
            p.setColor(col); cv.drawCircle(xv, cy, dp(c, 6), p);
        }
    }

    private void rangeRow(LinearLayout c, String label, String valTxt, String rangeTxt, UxLogic.Range r, double val) { rangeRow(c, label, valTxt, rangeTxt, r, val, "nights"); }

    private void rangeRow(LinearLayout c, String label, String valTxt, String rangeTxt, UxLogic.Range r, double val, String what) {
        LinearLayout row = hrow();
        row.addView(tv(label, 13.5f, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(tv(valTxt, 14, INK, 600));
        c.addView(row, lp(-1, -2, 14));
        if (r.tiered) {      // 0.122.0 (B122-R): nights, the three tiers of the one usual: only 'clearly' is coloured
            c.addView(new RangeBarView(this, r, val, r.clear ? GOLD : TEAL), lp(-1, dpi(24), 4));
            c.addView(tv("usual " + rangeTxt + "  ·  " + UsualRule.words(r.level) + "  ·  " + r.n + " " + what + " in 30 days", 11.5f, MUT, 400), lp(-2, -2, 2));
            return;
        }
        c.addView(new RangeBarView(this, r, val, r.pos == UxLogic.INSIDE ? TEAL : GOLD), lp(-1, dpi(24), 4));
        c.addView(tv("usual " + rangeTxt + "  ·  " + (r.pos == UxLogic.INSIDE ? "inside" : r.pos == UxLogic.BELOW ? "below" : "above") + "  ·  last " + r.n + " " + what, 11.5f, MUT, 400), lp(-2, -2, 2));
    }

    /** The Rest card: this night against the same person's earlier nights. Says what is missing when there are fewer than five. */
    private View rangeCard(double tst, UxLogic.Range rT, double hr, UxLogic.Range rH, double hv, UxLogic.Range rV) {
        LinearLayout c = card(16);
        c.addView(caps("AGAINST YOUR OWN USUAL"));
        if (!rT.ok() && !rH.ok() && !rV.ok()) {
            int n = Math.max(rT.n, Math.max(rH.n, rV.n));
            c.addView(tv("Each figure is compared with your own earlier nights once there are " + UxLogic.RANGE_MIN_N + " of them with data. " + (n == 0 ? "None are logged yet." : "There " + (n == 1 ? "is " : "are ") + n + " so far.") + " Until then nothing is compared.", 12.5f, MUT, 400), lp(-2, -2, 6));
            return c;
        }
        if (rT.ok()) rangeRow(c, "Sleep", HealthModel.hm(tst), HealthModel.hm(rT.lo) + " to " + HealthModel.hm(rT.hi), rT, tst);
        if (rH.ok()) rangeRow(c, "Lowest 5-minute heart rate", UxLogic.num(hr) + " bpm", UxLogic.num(rH.lo) + " to " + UxLogic.num(rH.hi), rH, hr);
        if (rV.ok()) rangeRow(c, "HRV (RMSSD, wrist)", UxLogic.num(hv) + " ms", UxLogic.num(rV.lo) + " to " + UxLogic.num(rV.hi), rV, hv);
        TextView cap = tv("The band is your usual: the middle half of your own nights in the 30 days before this one (the 25th to the 75th percentile), the tick is their median. Just outside it is 'a little' off (about a third of ordinary nights); more than one band width out is 'clearly' off, the only tier worth acting on. Off means unusual for you, not good or bad.", 11, MUT, 400);
        cap.setLineSpacing(0, 1.2f);
        c.addView(cap, lp(-2, -2, 12));
        return c;
    }

    // ---- status strip
    private List<UxLogic.Issue> uxIssues(LinkState.Info li, long ageSec) {
        boolean on = DayLog.enabled(this);
        boolean remindersOn = false;
        try { remindersOn = WellbeingReminder.on(this) || EcgReminder.load(this).on; } catch (Throwable ignored) { }
        boolean notifBlocked = false;
        try { android.app.NotificationManager nm = (android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE); notifBlocked = (on || remindersOn) && nm != null && !nm.areNotificationsEnabled(); } catch (Throwable ignored) { }
        boolean exactOff = false;
        try { exactOff = remindersOn && !EcgReminder.exactOk(this); } catch (Throwable ignored) { }
        boolean battery = false;
        try { battery = !KeepAlive.batteryExempt(this); } catch (Throwable ignored) { }
        boolean dnd = false;
        try { SharedPreferences ctl = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE); dnd = QuietPhone.wanted(ctl) && !QuietPhone.granted(this); } catch (Throwable ignored) { }
        boolean stale = ageSec >= 0 && LinkState.staleBanner(li.level, ageSec);
        return UxLogic.issues(on, li.level, li.title, li.detail, stale, notifBlocked, exactOff, battery, dnd);
    }

    private View statusStrip() {
        final boolean on = DayLog.enabled(this);
        final LinkState.Info li = MainActivity.linkState(this);
        long ageSec = data != null && data.day != null && data.day.newestTs > 0 ? Math.max(0L, System.currentTimeMillis() / 1000L - data.day.newestTs) : -1L;
        final List<UxLogic.Issue> is = uxIssues(li, ageSec);
        LinearLayout r = hrow();
        r.setPadding(0, dpi(2), 0, dpi(12));
        TextView t = tv(UxLogic.statusLine(on, li.level, ageSec), 11.5f, MUT, 400);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (!is.isEmpty()) r.addView(tv(is.size() + " to fix ›", 11.5f, GOLD, 600));
        r.setMinimumHeight(Math.max(dpi(30), tapMin()));
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showIssues(is, on); } });
        return r;
    }

    private void showIssues(List<UxLogic.Issue> is, boolean loggerOn) {
        AlertDialog.Builder b = new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        if (is.isEmpty()) {
            b.setTitle("Nothing needs your attention").setMessage("The strap link, the day logger, notifications, alarms and battery settings are all as the app needs them. The strap stores its records and sends them at each history pull, so the last record is normally a few minutes to half an hour old.");
        } else {
            StringBuilder m = new StringBuilder();
            boolean needLogger = false, needNotif = false;
            for (UxLogic.Issue q : is) {
                m.append("• ").append(q.title).append("\n  ").append(q.detail).append("\n\n");
                if ("logger".equals(q.code)) needLogger = true;
                if ("notif".equals(q.code)) needNotif = true;
            }
            b.setTitle(is.size() == 1 ? "One thing to fix" : is.size() + " things to fix").setMessage(m.toString().trim());
            if (needLogger) b.setPositiveButton("Turn on the day logger", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { turnOnLogger(); } });
            else if (needNotif) b.setPositiveButton("Allow notifications", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { askNotify(); } });
            b.setNeutralButton("App settings", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + getPackageName()))); } catch (Throwable ignored) { }
            } });
        }
        b.setNegativeButton("Close", null);
        b.show();
    }

    /** Rebuilds the tab and puts the scroll position back (the You tab is long; a setting must not throw the person to the top). */
    private void renderKeepScroll() {
        int y = 0;
        try { y = ScrollKeep.wanted(content.getChildAt(0)); } catch (Throwable ignored) { }      // 0.122.0 (B122S): or where a restore still running on this page was going
        render();
        ScrollKeep.restore(content.getChildAt(0), y);      // 0.122.0 (B122S): put back before the first frame of the new page (was a post after it: one frame at the top), and again while late cards fill in
    }

    // ---- display settings (You tab)
    private View uxToggle(String label, final String key) {
        LinearLayout r = hrow();
        r.addView(tv(label, 14, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        final SharedPreferences up = UxKit.sp(this);
        final Toggle t = new Toggle(this, up.getBoolean(key, false));
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !up.getBoolean(key, false); up.edit().putBoolean(key, on).apply(); t.set(on); renderKeepScroll(); } });
        r.addView(t, new LinearLayout.LayoutParams(dpi(46), dpi(28)));
        r.setMinimumHeight(dpi(52));
        return r;
    }

    // ------------------------------------------------------------------ 0.67.0: headers and drop-down groups on the You page
    private static final class NavG { String section, key; LinearLayout card, body; TextView mark; boolean open; }
    private final java.util.ArrayList<NavG> navGs = new java.util.ArrayList<>();

    private String navCsv() { return sp().getString("nav_open", ""); }

    private void applyNav(NavG g) {
        g.body.setVisibility(g.open ? View.VISIBLE : View.GONE);
        g.mark.setText(g.open ? "\u25B4" : "\u25BE");
    }

    private void setNav(NavG g, boolean open) {
        g.open = open;
        applyNav(g);
        sp().edit().putString("nav_open", NavGroups.set(navCsv(), g.key, open)).apply();
    }

    private void setAllNav(String section, boolean open) {
        java.util.ArrayList<String> ks = new java.util.ArrayList<>();
        for (NavG g : navGs) if (g.section.equals(section)) { g.open = open; applyNav(g); ks.add(g.key); }
        sp().edit().putString("nav_open", NavGroups.setAll(navCsv(), ks, open)).apply();
    }

    /** A card whose header (title, one-line hint, arrow) opens and closes its body; the state is remembered per key. Add rows to g.body. */
    private NavG navGroup(String section, final String key, String title, String hint) {
        final NavG g = new NavG();
        g.section = section; g.key = key;
        g.card = card(0);
        LinearLayout hd = hrow();
        hd.setPadding(dpi(16), dpi(14), dpi(16), dpi(14));
        hd.setMinimumHeight(Math.max(dpi(56), tapMin()));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(tv(title, 15, INK, 600));
        if (hint != null && !hint.isEmpty()) { TextView h = tv(hint, 11.5f, MUT, 400); h.setPadding(0, dpi(3), 0, 0); tx.addView(h); }
        hd.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        g.mark = tv("\u25BE", 16, BLUE, 600);
        g.mark.setPadding(dpi(10), 0, 0, 0);
        hd.addView(g.mark);
        g.body = new LinearLayout(this);
        g.body.setOrientation(LinearLayout.VERTICAL);
        g.body.setPadding(dpi(16), 0, dpi(16), dpi(14));
        g.card.addView(hd);
        g.card.addView(g.body);
        g.open = NavGroups.isOpen(navCsv(), key);
        applyNav(g);
        hd.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setNav(g, !g.open); } });
        navGs.add(g);
        return g;
    }

    /** Opens a group (if closed) and scrolls the page to it. */
    private void goToNav(final NavG g) {
        if (!g.open) setNav(g, true);
        if (lastScroll != null) lastScroll.post(new Runnable() { @Override public void run() { lastScroll.smoothScrollTo(0, Math.max(0, g.card.getTop() - dpi(8))); } });
    }

    /** A section title; with [section] it also carries "Open all" and "Close all" for that section's groups. */
    private View sectionHead(String title, final String section) {
        LinearLayout r = hrow();
        TextView t = caps(title);
        t.setTextColor(BLUE);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (section != null) {
            TextView o = tv("Open all", 12, BLUE, 600);
            o.setPadding(dpi(10), dpi(8), dpi(10), dpi(8));
            o.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setAllNav(section, true); } });
            TextView c = tv("Close all", 12, BLUE, 600);
            c.setPadding(dpi(10), dpi(8), 0, dpi(8));
            c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { setAllNav(section, false); } });
            r.addView(o);
            r.addView(c);
        }
        return r;
    }

    private View displayCard() {
        // was: NavG dg = navGroup("settings", "display", "Display", "Text size, brighter text, bigger tap targets");      // 0.67.0: a drop-down group like the rest      // 0.149.0 W (was)
        NavG dg = navGroup("settings", "display", "Display", "Text size, brighter text, bigger tap targets, opening screen");      // 0.67.0: a drop-down group like the rest      // 0.149.0 W: the group names the new switch
        LinearLayout c = dg.body;
        final SharedPreferences up = UxKit.sp(this);
        final TextView sv = tv(UxLogic.stepName(UxKit.textStep(this)), 14, BLUE, 600);
        c.addView(valueRow("Text size", sv, new View.OnClickListener() { @Override public void onClick(View v) {
            int st = (UxKit.textStep(HealthActivity.this) + 1) % UxLogic.STEPS;
            up.edit().putInt("text_step", st).commit();
            pendingTab = 4;                                   // come back to this tab after the screen is rebuilt at the new size
            recreate();
        // was: } }), lp(-1, dpi(52), 6));      // 0.155.0 ROWGROW (was)
        } }), lp(-1, -2, 6));      // 0.155.0 ROWGROW
        // was: c.addView(uxToggle("Brighter secondary text", "contrast"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        c.addView(uxToggle("Brighter secondary text", "contrast"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // was: c.addView(uxToggle("Bigger tap targets", "big_taps"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        c.addView(uxToggle("Bigger tap targets", "big_taps"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // was: c.addView(toggleRow("Opening screen", up, Opening.KEY, true), lp(-1, dpi(52), 0));      // 0.149.0 W: on by default (prefs ux, key opening); off = Today opens straight away      // 0.155.0 ROWGROW (was)
        c.addView(toggleRow("Opening screen", up, Opening.KEY, true), lp(-1, -2, 0));      // 0.149.0 W: on by default (prefs ux, key opening); off = Today opens straight away      // 0.155.0 ROWGROW
        // was: c.addView(toggleRow(LightGate.label(this), up, LightGate.KEY, true), lp(-1, dpi(52), 0));      // 0.151.0 LIGHT: on by default; off hides 'See it in light', off and on tries again after a failure      // 0.155.0 ROWGROW (was)
        c.addView(toggleRow(LightGate.label(this), up, LightGate.KEY, true), lp(-1, -2, 0));      // 0.151.0 LIGHT: on by default; off hides 'See it in light', off and on tries again after a failure      // 0.155.0 ROWGROW
        // was: if (RunsAskStore.here()) c.addView(toggleRow(RunsAsk.SWITCH, up, RunsAsk.KEY, true), lp(-1, dpi(52), 0));      // 0.151.1 ASK: copy A only, on by default      // 0.155.0 ROWGROW (was)
        if (RunsAskStore.here()) c.addView(toggleRow(RunsAsk.SWITCH, up, RunsAsk.KEY, true), lp(-1, -2, 0));      // 0.151.1 ASK: copy A only, on by default      // 0.155.0 ROWGROW
        // was: TextView n = tv("Text size applies to Today, Heart, ECG list, Rest, You and the wellbeing page. The live ECG reading screen keeps its own sizes.", 11, MUT, 400);      // 0.149.0 W (was)
        TextView n = tv("Text size applies to Today, Heart, ECG list, Rest, You and the wellbeing page. The live ECG reading screen keeps its own sizes. " + Opening.NOTE, 11, MUT, 400);      // 0.149.0 W: one sentence on the opening screen
        n.setLineSpacing(0, 1.2f);
        c.addView(n, lp(-2, -2, 6));
        return dg.card;
    }

    /** 0.107.0: the letter of this copy of the app (A com.noop.mgecg, B .b, C .c). */
    private static String copyLetter() { return CopyB.C ? "C" : (CopyB.B ? "B" : "A"); }

    /** 0.107.0: only the last two bytes of a Bluetooth address ("F2:CF:4E:DD:32:47" gives "32:47"); "" when it is not an address. Never the whole address. */
    static String strapTail(String addr) {
        if (addr == null) return "";
        String[] p = addr.trim().split(":");
        if (p.length < 3) return "";
        String a = p[p.length - 2], b = p[p.length - 1];
        if (a.length() != 2 || b.length() != 2) return "";
        return (a + ":" + b).toUpperCase(Locale.UK);
    }

    /** 0.107.0 (S1): which copy this is, in big letters, its version and the strap it is locked to (the last two bytes of the address only; no serial). */
    private View copyCard() {
        final String letter = copyLetter();
        final int colour = CopyB.C ? GOLD : (CopyB.B ? VIOLET : BLUE);
        LinearLayout c = card(16);
        LinearLayout row = hrow();
        TextView badge = tv(letter, 28, 0xFF05131E, 600);
        badge.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setShape(android.graphics.drawable.GradientDrawable.OVAL); g.setColor(colour);
        badge.setBackground(g);
        badge.setContentDescription("Copy " + letter);
        row.addView(badge, new LinearLayout.LayoutParams(dpi(56), dpi(56)));
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        tx.addView(tv("This is copy " + letter + " · " + ("A".equals(letter) ? "MG Heart" : "MG Heart " + letter), 16, INK, 600));
        String ver = "";
        try { ver = getPackageManager().getPackageInfo(getPackageName(), 0).versionName; } catch (Throwable ignored) { }
        if (ver != null && !ver.isEmpty()) { TextView vt = tv("Version " + ver, 12.5f, MUT, 400); vt.setPadding(0, dpi(4), 0, 0); tx.addView(vt); }
        String strap;
        try {
            String tail = strapTail(StrapLock.addr(this, MainActivity.KNOWN_STRAP_ADDR));
            strap = !tail.isEmpty() ? "Locked to strap ··:" + tail
                    : StrapLock.has(this) ? "Strap chosen (its address is not known yet)" : "No strap chosen yet: Today > the link chip > Change strap";
        } catch (Throwable e) { strap = ""; }
        if (!strap.isEmpty()) { TextView st = tv(strap, 12.5f, MUT, 400); st.setPadding(0, dpi(3), 0, 0); tx.addView(st); }
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, -2, 1f);
        tl.leftMargin = dpi(14);
        row.addView(tx, tl);
        c.addView(row);
        // 0.108.0: copy A lists the other copies and has the follow switch; a follower that copy A keeps on its settings says so
        if (!CopyB.B) { try { copiesBlock(c); } catch (Throwable ignored) { } }
        String nt = followLock ? "This copy takes copy A's settings (the greyed rows). It keeps its own strap, strap position, notifications and readings. Multi-strap runs set what they need by themselves."
                : !CopyB.B ? "Multi-strap runs set what they need by themselves, in every copy."
                : "Each copy has its own settings. Multi-strap runs set what they need by themselves.";
        TextView note = tv(nt, 12, MUT, 400);
        note.setLineSpacing(0, 1.2f);
        c.addView(note, lp(-1, -2, 12));
        return c;
    }

    /** 0.107.0 (S2): the Multi-strap runs group: where runs start, and one row that explains the steps. Text only; nothing is switched here. */
    private void multiStrapRows(LinearLayout body) {
        if (CopyB.B) {
            TextView yb = tv("You are in copy " + copyLetter() + ": runs are started from copy A.", 14, INK, 600);
            yb.setLineSpacing(0, 1.2f);
            yb.setPadding(0, dpi(4), 0, dpi(4));
            body.addView(yb);
        }
        LinearLayout r = hrow();
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setColor(0x1AFFFFFF); bg.setCornerRadius(dp(this, 14));
        r.setBackground(bg);
        r.setPadding(dpi(14), dpi(12), dpi(12), dpi(12));
        r.setMinimumHeight(tapMin());
        LinearLayout tx = new LinearLayout(this);
        tx.setOrientation(LinearLayout.VERTICAL);
        TextView t1 = tv("Start every run in copy A: ECG > 3-lead and 6-lead run.", 14, INK, 600);
        t1.setLineSpacing(0, 1.2f);
        tx.addView(t1);
        TextView t2 = tv("Copies B and C open, start and stop by themselves and take the run's settings until it ends (2 minutes of contact, 4 at most), then put their own back. Nothing to switch in B or C.", 12, MUT, 400);
        t2.setLineSpacing(0, 1.2f);
        t2.setPadding(0, dpi(4), 0, 0);
        tx.addView(t2);
        r.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView arrow = tv("›", 20, BLUE, 600);
        arrow.setPadding(dpi(10), 0, 0, 0);
        r.addView(arrow);
        r.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            try {
                String m = CopyB.B
                        ? "This is copy " + copyLetter() + ". Runs are started from copy A, not here.\n\nIn copy A: ECG > 3-lead and 6-lead run (the pill above START), pick the run, tap Start.\n\nThis copy opens, starts and stops by itself with the run, uses the run's settings for its 2 minutes and then puts its own settings back. Keep its strap connected."
                        : "1. Keep every strap connected in its own copy (A, B, C).\n2. Here in copy A: ECG > 3-lead and 6-lead run (the pill above START).\n3. Pick the run and tap Start.\n\nCopies B and C open, start and stop by themselves and use the run's settings for its 2 minutes, then put their own back. Nothing to switch in B or C.";
                new AlertDialog.Builder(HealthActivity.this).setTitle("Multi-strap runs").setMessage(m).setPositiveButton("OK", null).show();
            } catch (Throwable ignored) { }
        } });
        body.addView(r, lp(-1, -2, 6));
    }

    // ------------------------------------------------------------------ small builders
    private int dpi(float v) { return Math.round(dp(this, v)); }

    /** 0.129.0 (XREF, optional): a More-from-your-data page left open is closed with this page (no leaked window). */
    // was: @Override protected void onDestroy() { try { XrefCard.dismissAll(this); } catch (Throwable ignored) { } super.onDestroy(); }      // 0.145.0 BURSTS (was)
    @Override protected void onDestroy() { try { XrefCard.dismissAll(this); } catch (Throwable ignored) { } try { DayPulse.drop(); NightCpc.drop(); } catch (Throwable ignored) { } super.onDestroy(); }      // 0.145.0 BURSTS: review 145 NIT 10: a queued pulse-snapshot (and coupling, REM) fill lets go of this page

    private TextView tv(String s, float sp, int color, int weight) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(UxKit.muted(this, color));
        t.setTypeface(font(this, weight));
        t.setIncludeFontPadding(false);
        return t;
    }

    private TextView caps(String s) {
        TextView t = tv(s, 11, MUT, 400);
        t.setLetterSpacing(0.16f);
        return t;
    }

    /** 0.75.1: a caps heading with space above it (caps() alone sits hard against the paragraph before it). */
    private void head(LinearLayout c, String s) { c.addView(caps(s), lp(-2, -2, 16)); }

    private LinearLayout.LayoutParams lp(int w, int h, float topDp) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dpi(topDp);
        return p;
    }

    private LinearLayout card(float padDp) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(glass(this, 22));
        c.setPadding(dpi(padDp), dpi(padDp), dpi(padDp), dpi(padDp));
        return c;
    }

    private LinearLayout hrow() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    private View spacer() { View v = new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f)); return v; }
    private static TextView atEnd(TextView t) { t.setGravity(Gravity.END); return t; }      // 0.155.0 SCREENS: a text after a heading takes the rest of the row and wraps, instead of being pushed off the edge

    private TextView chip(String s, int dot) {
        TextView t = tv(s, 12, INK, 400);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dpi(13), dpi(UxKit.bigTaps(this) ? 14 : 8), dpi(13), dpi(UxKit.bigTaps(this) ? 14 : 8));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0x0DFFFFFF); g.setCornerRadius(dp(this, 17)); g.setStroke(dpi(1), 0x0FFFFFFF);
        t.setBackground(g);
        if (dot != 0) {
            t.setText("\u25CF  " + s);
        }
        return t;
    }

    private LinearLayout screen() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dpi(18), dpi(40), dpi(18), dpi(120));
        return col;
    }

    private ScrollView lastScroll;      // 0.64.0: the You tab's Find row scrolls to a card

    private View wrap(LinearLayout col) {
        ScrollView sv = new ScrollView(this); lastScroll = sv;
        sv.setFillViewport(true);
        sv.setVerticalScrollBarEnabled(false);
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        return sv;
    }

    // >>> ECGBAR 0.131.0: the slim bar after a reading ends (EcgBar: pure rules); one tap = the Readings page at that reading; the cross hides it for this reading
    private static final String HEAD_TAG = "pagehead";
    private static volatile long ecgBarDismissed;
    private final Runnable barTick = new Runnable() { @Override public void run() { if (!isFinishing() && !isDestroyed()) load(); } };
    private View ecgBar() {
        ui.removeCallbacks(barTick);
        final long lastEnd = NewLookActivity.lastReadingEndMs, lastStart = NewLookActivity.lastReadingStartMs; final long now = System.currentTimeMillis();
        HealthModel.Data d = data;
        final HealthModel.Reading r0 = d != null && d.readings != null && !d.readings.isEmpty() ? d.readings.get(0) : null;
        final int st = EcgBar.state(lastEnd, lastStart, ecgBarDismissed, now, r0 == null ? 0L : r0.timeMs);
        if (st == EcgBar.NONE) return null;
        if (st == EcgBar.PENDING) ui.postDelayed(barTick, 15000L);      // the report appears in 1 to 3 minutes: look again every 15 s
        final int col = st == EcgBar.PENDING ? GOLD : GREEN;
        LinearLayout bar = hrow(); bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(dpi(16), 0, 0, 0);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(); bg.setColor(alpha(col, 0.12f)); bg.setCornerRadius(dp(this, 23)); bg.setStroke(Math.max(1, dpi(1)), alpha(col, 0.55f)); bar.setBackground(bg);
        TextView dot = tv("\u25CF", 11, col, 400); bar.addView(dot);
        TextView msg = tv(EcgBar.text(st, st == EcgBar.PENDING ? EcgBar.shownMs(lastEnd, lastStart) : r0.timeMs, st == EcgBar.READY ? r0.hr : null, st == EcgBar.READY ? r0.rhythm : null, java.util.TimeZone.getDefault()), 13.5f, INK, 500);
        msg.setSingleLine(true); msg.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, -2, 1f); mp.leftMargin = dpi(10); bar.addView(msg, mp);
        bar.addView(tv("Open", 13, col, 600));
        TextView x = tv("\u2715", 14, MUT, 400); x.setGravity(Gravity.CENTER); x.setContentDescription("Hide this bar");
        x.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ecgBarDismissed = lastEnd; renderKeepScroll(); } });
        bar.addView(x, new LinearLayout.LayoutParams(dpi(48), dpi(46))); asButton(x); asButton(bar);
        bar.setContentDescription(msg.getText() + ". Opens the Readings page at this reading.");
        bar.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, ReadingsActivity.class).putExtra(EcgBar.EXTRA_LAND_MS, lastEnd).putExtra(EcgBar.EXTRA_LAND_START_MS, lastStart)); } });
        return bar;
    }
    // <<< ECGBAR

    private View head(String greet, String title, View right) {
        LinearLayout r = hrow();
        r.setTag(HEAD_TAG);      // 0.131.0: render() puts the ECG bar directly under it
        r.setGravity(Gravity.TOP);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.addView(tv(greet, 13, MUT, 400));
        TextView t = tv(title, 28, INK, 400);
        t.setPadding(0, dpi(6), 0, 0);
        l.addView(t);
        r.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(right != null ? right : linkChip());   // 0.13.3: the strap link state is on every tab
        return r;
    }

    private View rowCard(String title, String sub, View.OnClickListener click) {
        LinearLayout c = card(15);
        c.addView(tv(title, 13.5f, INK, 400));
        TextView s = tv(sub, 12.5f, MUT, 400);
        s.setPadding(0, dpi(3), 0, 0);
        c.addView(s);
        if (click != null) c.setOnClickListener(click);
        return c;
    }

    // 0.148.0 E begin
    /** 0.148.0 (E): the morning feel card: five buttons 1-5 and 'Not now'. A tap saves one events row (MorningFeel.save) and the card says thanks; 'Not now' hides it until tomorrow. */
    private View feelCard148() {
        final LinearLayout c = card(16);
        c.addView(caps("HOW DO YOU FEEL? \u00b7 OPTIONAL"));
        final TextView q = tv(MorningFeel.QUESTION, 16, INK, 400); q.setPadding(0, dpi(8), 0, 0); c.addView(q);
        final LinearLayout row = hrow(); row.setPadding(0, dpi(10), 0, 0);
        final TextView later = tv("Not now", 12, BLUE, 400); later.setPadding(0, dpi(8), 0, 0);      // FIX ROUND NIT-7 (REVIEW148C): made before the chips, hidden after a rating
        for (int i = MorningFeel.MIN; i <= MorningFeel.MAX; i++) {
            final int v = i; TextView b = chip(String.valueOf(i), 0); b.setGravity(Gravity.CENTER);
            b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { MorningFeel.save(HealthActivity.this, v); row.setVisibility(View.GONE); later.setVisibility(View.GONE); q.setText("Saved: " + v + " of 5 (" + MorningFeel.WORDS[v] + "). Trends shows it beside your recovery."); } });
            row.addView(b, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        c.addView(row);
        final TextView hint = tv(MorningFeel.HINT, 11.5f, MUT, 400); hint.setPadding(0, dpi(8), 0, 0); c.addView(hint);
        later.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View x) { MorningFeel.dismiss(HealthActivity.this); c.setVisibility(View.GONE); } });
        c.addView(later);
        return c;
    }
    // 0.148.0 E end
    /** 0.58.0: the Morning brief card at the top of Today: the page's main opinion (counted from the last 14 days of sleep) and the ring word; a tap opens the wellbeing page. */
    private View wellbeingCard(final int slot) {
        LinearLayout c = card(16);
        LinearLayout row = hrow();
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.addView(caps(slot == 0 ? "MORNING BRIEF" : slot == 1 ? "WELLBEING" : "THIS EVENING"));
        final TextView head = tv("Reading your last nights...", 17, INK, 400);
        head.setPadding(0, dpi(8), 0, 0);
        l.addView(head);
        final String dflt = slot == 2 ? "Tap for your three good things and the wind-down" : "Tap for your morning page";
        final TextView sub = tv(dflt, 12, MUT, 400);
        sub.setPadding(0, dpi(6), 0, 0);
        l.addView(sub);
        row.addView(l, new LinearLayout.LayoutParams(0, -2, 1f));
        final TextView word = tv("", 26, TEAL, 200);
        word.setPadding(dpi(10), 0, 0, 0);
        row.addView(word);
        c.addView(row);
        c.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { try { startActivity(new Intent(HealthActivity.this, WellbeingActivity.class).putExtra("focus_evening", slot == 2)); } catch (Throwable ignored) { } }
        });
        final Context app = getApplicationContext();
        // 0.135.0 (STABILITY): single flight (as LeadPage.gather / HeartGraph doLoad): one wellbeing load at a time. A render while one runs does not start another
        // thread (each waited on the database behind the last); its load waits as wbNext and runs when the running one ends, so the newest card is still filled.
        final Runnable wbLoad = new Runnable() { @Override public void run() {
            wbBusy = true;
            Thread th = new Thread(new Runnable() {
                @Override public void run() {
                    WellbeingModel.Out o0;
                    try { o0 = WellbeingActivity.load(app); } finally { wbBusy = false; }
                    final WellbeingModel.Out o = o0;
                    runOnUiThread(new Runnable() {
                        @Override public void run() {
                            if (isFinishing()) return;
                            if (wbNext != null && !wbBusy) { Runnable nx = wbNext; wbNext = null; nx.run(); }      // 0.135.0 (STABILITY): the newest card's load
                            if (o == null) { head.setText("Your morning page"); sub.setText("Tap to open"); return; }
                            head.setText(o.headline);
                            word.setText(o.enough && !"Gathering".equals(o.word) ? o.word : "");
                            sub.setText(o.enough ? (slot != 2 && o.planOn && o.planChecked ? o.planHead : dflt) : o.body);
                        }
                    });
                }
            });
            th.setDaemon(true);
            th.start();
        } };
        if (wbBusy) wbNext = wbLoad; else wbLoad.run();
        return c;
    }

    /** 0.135.0 (STABILITY): single-flight state of the per-render loader threads (wellbeing card, ECG tab's 24-h heart rate, Rest tab's night-rr and sleep-reg).
     *  busy: set on the main thread before the thread starts, cleared in the thread's finally. next: the newest render's load asked while one ran (main thread only). */
    private volatile boolean wbBusy, hr24Busy, rrBusy, sriBusy;
    private Runnable wbNext, hr24Next, rrNext, sriNext;

    private View pillButton(String text, int color, int fg, View.OnClickListener l) {
        TextView t = tv(text, 14, fg, 600);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dpi(48)); asButton(t);      // 0.117.0 (F9): 48 dp target, spoken as a button
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(this, 21));
        t.setBackground(g);
        t.setOnClickListener(l);
        return t;
    }

    /** 0.117.0 (F9): a TextView used as a button is announced as one. */
    static void asButton(View v) {
        try { v.setAccessibilityDelegate(new View.AccessibilityDelegate() { @Override public void onInitializeAccessibilityNodeInfo(View host, android.view.accessibility.AccessibilityNodeInfo info) { super.onInitializeAccessibilityNodeInfo(host, info); info.setClassName(android.widget.Button.class.getName()); } }); } catch (Throwable ignored) { }
    }

    /** 0.117.0 (F5): the Today quick row: [Start ECG] and "Last ECG · 66 bpm · Regular · 2 h ago ›" (opens that report). One tap each. */
    private View quickRow() {
        LinearLayout q = new LinearLayout(this); q.setOrientation(LinearLayout.VERTICAL);
        View st = pillButton("Start ECG", GOLD, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { startEcg(); } });
        st.setContentDescription("Start ECG reading");
        q.addView(st, lp(-1, dpi(48), 0));
        HealthModel.Data d = data;
        final HealthModel.Reading r0 = d != null && d.readings != null && !d.readings.isEmpty() ? d.readings.get(0) : null;
        if (r0 != null && r0.file != null) {
            String line = lastEcgLine(r0.hr, r0.rhythm, readingUnix(r0), System.currentTimeMillis() / 1000L);
            TextView t = tv(line, 13.5f, INK, 500);
            t.setGravity(Gravity.CENTER_VERTICAL); t.setMinHeight(dpi(48)); asButton(t);
            t.setContentDescription(line.replace(" \u00b7 ", ", ").replace(" \u203a", "") + ". Opens the report.");
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openReport(r0.file); } });
            q.addView(t, lp(-1, -2, 4));
        }
        return q;
    }

    /** "Last ECG · 66 bpm · Regular · 2 h ago ›". Pure; missing parts are left out. */
    static String lastEcgLine(String hr, String rhythm, long unix, long nowUnix) {
        StringBuilder b = new StringBuilder("Last ECG");
        if (hr != null && !"-".equals(hr) && !hr.trim().isEmpty()) b.append(" \u00b7 ").append(hr.trim()).append(" bpm");
        // was: if (rhythm != null && !"-".equals(rhythm) && !rhythm.trim().isEmpty()) b.append(" \u00b7 ").append(rhythm.trim());      // 0.151.0 SAFELINE (was)
        if (rhythm != null && !"-".equals(rhythm) && !rhythm.trim().isEmpty()) b.append(" \u00b7 ").append(SafeWords151.row(rhythm.trim()));      // 0.151.0 SAFELINE
        if (unix > 0) b.append(" \u00b7 ").append(agoWords(nowUnix - unix));
        return b.append(" \u203a").toString();
    }
    /** "just now", "5 min ago", "2 h ago", "3 days ago". Pure. */
    static String agoWords(long s) {
        if (s < 60) return "just now";
        if (s < 3600) return (s / 60) + " min ago";
        if (s < 86400) return (s / 3600) + " h ago";
        long dd = s / 86400; return dd + (dd == 1 ? " day ago" : " days ago");
    }

    static final String CHIP_NOT_YET147 = "Sensor chip: not checked yet. It is checked after each pull from the strap, when the strap changes an optical setting.";      // 0.147.0 N6
    /** 0.117.0 (F4): the sensor-chip line at the top of Research and tests (both modes), from the AfeHealth state kept after each reading; reads prefs only. */
    private String chipLine() {
        try {
            String b = AfeHealthPrefs.banner(this); if (b != null) return b;
            android.content.SharedPreferences p = getSharedPreferences(AfeHealthPrefs.P, MODE_PRIVATE);
            String st = p.getString("state", ""); long at = p.getLong("at_ms", 0L);
            if ("OK".equals(st) && at > 0) return "Sensor chip: taking its settings at the last check (" + agoWords(Math.max(0L, (System.currentTimeMillis() - at) / 1000L)) + ").";
            // was: if ("AFE_NOT_APPLYING".equals(st) && p.getLong("restart_ms", 0L) > at) return "Sensor chip: Restart strap was sent after the last notice; the next reading checks it again.";      // 0.147.0 TEXTS (was)
            if ("AFE_NOT_APPLYING".equals(st) && p.getLong("restart_ms", 0L) > at) return "Sensor chip: Restart strap was sent after the last notice; the next pull or reading checks it again.";      // 0.147.0 TEXTS: TEXTS (AUDIT-TEXT S15): AfeWatch runs after every pull, AfeHealth after a reading
            if ("AFE_NOT_APPLYING".equals(st)) return "Sensor chip: not taking its settings at the last check (" + agoWords(Math.max(0L, (System.currentTimeMillis() - at) / 1000L)) + "). Restart strap is the fix.";
            // was: return "Sensor chip: not checked yet. It is checked after each reading.";      // 0.147.0 N6 (was)
            return CHIP_NOT_YET147;      // 0.147.0 N6: the watch runs after each pull, not after each reading (wrong since the pull-time watch)
        // was: } catch (Throwable t) { return "Sensor chip: not checked yet. It is checked after each reading."; }      // 0.147.0 N6 (was)
        } catch (Throwable t) { return CHIP_NOT_YET147; }      // 0.147.0 N6
    }

    // ------------------------------------------------------------------ import a pull zip
    private String importNote = "A reinstall empties the app. Import the zip you exported (history, ECG reports, strips) to bring those nights back.";
    private static final int REQ_ZIP = 77;

    private void pickZip() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[] {"application/zip", "application/x-zip-compressed", "application/octet-stream"});
        startActivityForResult(i, REQ_ZIP);
    }

    @Override protected void onActivityResult(int req, int res, final Intent data2) {
        super.onActivityResult(req, res, data2);
        if (req == StorageScreen.REQ_RESTORE) { StorageScreen.onPicked(this, res, data2); return; }      // 0.36.0
        if (req != REQ_ZIP || res != RESULT_OK || data2 == null || data2.getData() == null) return;
        final android.net.Uri uri = data2.getData();
        final Context app = getApplicationContext();
        importNote = "Importing\u2026";
        renderKeepScroll();      // 0.122.0 (B122S): the note sits at the bottom of You; drawing it must not throw the page to the top
        new Thread(new Runnable() {
            @Override public void run() {
                final String msg = importZip(app, uri);
                ui.post(new Runnable() { @Override public void run() { importNote = msg; renderKeepScroll(); } });
                long[] waits = {3000L, 7000L, 12000L, 20000L, 30000L};          // the history is read in the background
                for (long w : waits) {
                    try { Thread.sleep(w); } catch (InterruptedException ignored) { }
                    ui.post(new Runnable() { @Override public void run() { load(); } });
                }
            }
        }, "health-import").start();
    }

    // ------------------------------------------------------------------ export summary (small CSV files, the raw files stay on the phone)
    private volatile boolean exporting;

    private void exportSummary(final int days) {
        if (exporting) return;
        exporting = true;
        importNote = "Writing the summary files\u2026 (about a minute)";
        render();
        final Context app = getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                SummaryExport.Result r;
                try {
                    r = SummaryExport.run(app, days);
                } catch (Throwable t) {
                    r = new SummaryExport.Result();
                    r.note = "Export stopped: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
                }
                final SummaryExport.Result res = r;
                ui.post(new Runnable() {
                    @Override public void run() {
                        exporting = false;
                        importNote = res.note;
                        render();
                        if (!res.uris.isEmpty()) {
                            try {
                                Intent i = new Intent(Intent.ACTION_SEND_MULTIPLE);
                                i.setType("text/csv");
                                i.putParcelableArrayListExtra(Intent.EXTRA_STREAM, res.uris);
                                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                startActivity(Intent.createChooser(i, "Send the summary files"));
                            } catch (Throwable ignored) { }
                        }
                    }
                });
            }
        }, "summary-export").start();
    }

    // 0.155.0 OTHERSTRAP begin
    /** The copy letter in a pull zip's manifest.txt or README.txt ("made_by=MG Heart ... copy=B ..."), "" when it names none (older pulls). */
    static String pullCopy155(Context app, android.net.Uri uri) {
        try (java.io.InputStream raw = app.getContentResolver().openInputStream(uri)) { return raw == null ? "" : pullCopy155(raw); } catch (Throwable t) { return ""; }
    }
    static String pullCopy155(java.io.InputStream raw) throws java.io.IOException {
        java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.BufferedInputStream(raw)); java.util.zip.ZipEntry e; byte[] b = new byte[400];
        while ((e = z.getNextEntry()) != null) {
            String n = e.getName(); n = n.substring(n.lastIndexOf('/') + 1); if (!n.equals("manifest.txt") && !n.equals("README.txt")) continue;
            int k = 0, r; while (k < b.length && (r = z.read(b, k, b.length - k)) > 0) k += r;
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("^made_by=MG Heart \\S+ copy=([ABCH])\\b").matcher(new String(b, 0, k, "UTF-8")); if (m.find()) return m.group(1);
        }
        return "";
    }
    // 0.155.0 OTHERSTRAP end
    /** Copy the history files, ECG reports and strips out of a pull zip into the app's folder, then let the day logger read them. */
    private static String importZip(Context app, android.net.Uri uri) {
        java.io.File dir = app.getExternalFilesDir(null);
        if (dir == null) return "No storage folder available.";
        int bins = 0, reports = 0, other = 0, skipped = 0;
        { String of155 = pullCopy155(app, uri), me155 = ExportMark.copyLetter(app); if (!of155.isEmpty() && !of155.equals(me155)) return "This pull was made by copy " + of155 + " and this is copy " + me155 + ". Nothing was changed: import it in copy " + of155 + "."; }      // 0.155.0 OTHERSTRAP
        try {
            java.io.InputStream raw = app.getContentResolver().openInputStream(uri);
            if (raw == null) return "Could not open that file.";
            java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(new java.io.BufferedInputStream(raw));
            try {
                java.util.zip.ZipEntry e;
                byte[] buf = new byte[64 * 1024];
                while ((e = zin.getNextEntry()) != null) {
                    if (e.isDirectory()) continue;
                    String n = e.getName();
                    n = n.substring(n.lastIndexOf('/') + 1);
                    boolean bin = n.startsWith("historical_bin_") && n.endsWith(".bin");
                    boolean rep = n.startsWith("ecg_report_") && n.endsWith(".html");
                    boolean oth = (n.startsWith("ecg_strip_") && n.endsWith(".png")) || (n.startsWith("labrador_analysis_") && n.endsWith(".txt")) || (n.startsWith("realtime_ecg_bin_") && n.endsWith(".bin"))
                            || (n.startsWith("labrador_bin_") && n.endsWith(".bin")) || (n.startsWith("reconstructed_waveform_") && n.endsWith(".csv"));
                    if (!bin && !rep && !oth) continue;
                    java.io.File out = new java.io.File(dir, n);
                    if (out.exists() && out.length() > 0) { skipped++; continue; }
                    // was: java.io.FileOutputStream fo = new java.io.FileOutputStream(out);      // 0.155.0 IMPORTWHOLE (was)
                    // was: try {      // 0.155.0 IMPORTWHOLE (was)
                        // was: int k;      // 0.155.0 IMPORTWHOLE (was)
                        // was: while ((k = zin.read(buf)) > 0) fo.write(buf, 0, k);      // 0.155.0 IMPORTWHOLE (was)
                    // was: } finally {      // 0.155.0 IMPORTWHOLE (was)
                        // was: fo.close();      // 0.155.0 IMPORTWHOLE (was)
                    // was: }      // 0.155.0 IMPORTWHOLE (was)
                    // 0.155.0 IMPORTWHOLE begin
                    java.io.File part = new java.io.File(dir, n + ".part"); boolean whole = false;      // written beside and renamed: a cut file is never taken for a whole one at the next import
                    try (java.io.FileOutputStream fo = new java.io.FileOutputStream(part)) { int k; while ((k = zin.read(buf)) > 0) fo.write(buf, 0, k); whole = true; } finally { if (!whole) SafeKeep.dropTemp(part); }
                    if (out.exists()) SafeKeep.dropTemp(out);      // only an empty file gets here
                    if (!part.renameTo(out)) { SafeKeep.dropTemp(part); throw new java.io.IOException("could not write " + n); }
                    // 0.155.0 IMPORTWHOLE end
                    // the day logger skips files touched in the last 90 s ("still being written"), so date these as old
                    //noinspection ResultOfMethodCallIgnored
                    out.setLastModified(System.currentTimeMillis() - 5L * 60L * 1000L);
                    if (bin) bins++; else if (rep) reports++; else other++;
                }
            } finally {
                zin.close();
            }
        } catch (Throwable t) {
            return "Import stopped: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
        }
        DayLog.scanNewFiles(app);
        return "Imported " + bins + " history files, " + reports + " ECG reports and " + other + " other files" + (skipped > 0 ? " (" + skipped + " were already here)" : "") + ". Reading the history now; the screens fill in over the next minute.";
    }

    /** Bring the already-running main screen forward (never a second copy: it owns the strap link). */
    private Intent oldScreens() { Intent i = new Intent(this, MainActivity.class); i.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT); i.putExtra("stay", true); return i; }

    private void startEcg() { NewLookActivity.pendingEcg = true; Intent i = oldScreens(); i.putExtra("start_ecg", true); startActivity(i); }

    private void openReport(java.io.File f) { startActivity(new Intent(this, ReportActivity.class).putExtra("path", f.getAbsolutePath())); }        // 0.19.2: its own process, so the logger process never loads WebView

    @Override public void onBackPressed() {      // 0.128.0 (NavRules.backAction): a ring page goes back where it came from; Heart / ECG / Rest / You go to Today; Today leaves the app as before
        int act = NavRules.backAction(tab, ringPage);
        if (act == NavRules.BACK_CLOSE_RING) { closeRingPage(); return; }
        if (act == NavRules.BACK_TODAY) { go(NavRules.TODAY); return; }
        moveTaskToBack(true);
    }

    private void go(int t) { tab = t; nav.setActive(t); render(); }

    // ------------------------------------------------------------------ render
    private void render() {
        if (tab != 0) ringPage = -1;
        content.removeAllViews();
        View v;
        try {                                                                  // 0.135.0 (STABILITY): a tab that throws while it is built (it runs from onCreate and the 60-s refresh) no longer ends the app: a fallback card, logged
            switch (tab) {
                case 1: v = heartTab(); break;
                case 2: v = ecgTab(); break;
                case 3: v = restTab(); break;
                case 4: v = youTab(); break;
                default: v = ringPage >= 0 ? ringPageView(ringPage) : todayTab();
            }
        } catch (Throwable t) {
            LinearLayout col = screen();
            LinearLayout fc = card(16);
            fc.addView(tv("This page could not be drawn (" + t.getClass().getSimpleName() + "). Switch tab to retry; it is tried again within a minute.", 14, INK, 400));
            col.addView(fc, lp(-1, -2, 12));
            v = wrap(col);
            try { StackTraceElement[] st = t.getStackTrace(); DayLog.addEventAsync(this, "ui", "tab " + tab + " could not be drawn: " + t + (st.length > 0 ? " at " + st[0] : "")); } catch (Throwable ignored) { }
        }
        try {                                                                  // 0.61.0: one status strip at the top of every tab
            if (v instanceof ScrollView && ((ScrollView) v).getChildCount() > 0 && ((ScrollView) v).getChildAt(0) instanceof LinearLayout)
                ((LinearLayout) ((ScrollView) v).getChildAt(0)).addView(statusStrip(), 0, new LinearLayout.LayoutParams(-1, -2));
        } catch (Throwable ignored) { }
        try {                                                                  // 0.131.0: the ECG bar under the page title, on every screen, after a reading ends
            View eb = ecgBar();
            if (eb != null && v instanceof ScrollView && ((ScrollView) v).getChildCount() > 0 && ((ScrollView) v).getChildAt(0) instanceof LinearLayout) {
                LinearLayout cl = (LinearLayout) ((ScrollView) v).getChildAt(0);
                for (int ci = 0; ci < cl.getChildCount(); ci++) if (HEAD_TAG.equals(cl.getChildAt(ci).getTag())) { cl.addView(eb, ci + 1, lp(-1, dpi(46), 12)); break; }
            }
        } catch (Throwable ignored) { }
        followToday = null;
        try {                                                                  // 0.108.0: copy B / C: its role, at the very top of Today
            if (CopyB.B && tab == 0 && ringPage < 0 && v instanceof ScrollView && ((ScrollView) v).getChildCount() > 0 && ((ScrollView) v).getChildAt(0) instanceof LinearLayout) {
                FollowerCard.Today ft = FollowerCard.todayCard(this);
                if (ft != null) {
                    LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
                    fp.bottomMargin = dpi(10);
                    ((LinearLayout) ((ScrollView) v).getChildAt(0)).addView(ft.view, 0, fp);
                    followToday = ft;
                }
            }
        } catch (Throwable ignored) { }
        content.addView(v, new FrameLayout.LayoutParams(-1, -1));
        boolean youOpened = tab == 4 && shownTab != 4;                         // 0.108.0: copy A's settings screen opened (not a redraw): ping the copies, send the settings
        shownTab = tab;
        if (youOpened && !CopyB.B) { try { FollowerLink.settingsOpened(this); } catch (Throwable ignored) { } }
    }

    private static String ago(long unix) {
        long s = System.currentTimeMillis() / 1000L - unix;
        if (s < 90) return s + " s ago";
        if (s < 5400) return (s / 60) + " min ago";
        if (s < 172800) return String.format(Locale.UK, "%.0f h ago", s / 3600.0);
        return (s / 86400) + " days ago";
    }

    private static String hhmm(long unix) { return new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(unix * 1000L)); }

    private int screenW() { return getResources().getDisplayMetrics().widthPixels - dpi(36); }

    // ------------------------------------------------------------------ TODAY
    // ---- 0.13.3: the strap link, always visible
    private TextView linkChipRef;

    private View linkChip() {
        LinkState.Info li = MainActivity.linkState(this);
        TextView t = chip(li.chip, 1);
        t.setTextColor(li.level == LinkState.GOOD ? GREEN : li.level == LinkState.WARN ? GOLD : ROSE);
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { showLinkDialog(); } });
        linkChipRef = t;
        return t;
    }

    private void applyLink() {
        TextView t = linkChipRef;
        if (t == null) return;
        LinkState.Info li = MainActivity.linkState(this);
        t.setText("\u25CF  " + li.chip);
        t.setTextColor(li.level == LinkState.GOOD ? GREEN : li.level == LinkState.WARN ? GOLD : ROSE);
    }

    // 0.147.0 E1 begin
    /** E1, copy A: the period chooser of the export of everything; the job runs in ExportService (foreground) and ends with a notification with Send. */
    private void exportAll147() {
        if (ExportAll.running() || ExportJob.snapshot().running) { android.widget.Toast.makeText(this, ExportAll.running() ? "An export of everything is already being made: its notification says when it is saved." : "An export is being made: try again when it is saved.", android.widget.Toast.LENGTH_LONG).show(); return; }      // FIX-A (REVIEW-CODE BUG-1)
        new AlertDialog.Builder(this).setTitle("Export everything (all straps + H10)").setItems(ExportAll.CHOICES, new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
            boolean ok = ExportService.startAll147(getApplicationContext(), w);
            android.widget.Toast.makeText(HealthActivity.this, ok ? "Making the export of everything (" + ExportAll.CHOICES[w] + "): copies B and C are asked first. A notification says when it is saved, with Send." : "Android did not let the export start: try again with the app open.", android.widget.Toast.LENGTH_LONG).show();
        } }).setNegativeButton("Cancel", null).show();
    }
    // 0.147.0 E1 end
    /** 0.101.0: adds the beat, QT and gap tags to reports saved by earlier builds, from the raw file beside each one (ReportRebuild). Nothing already in a report changes. */
    private void rebuildReadings() {
        final java.io.File dir = getExternalFilesDir(null);
        final java.util.List<java.io.File> todo = ReportRebuild.pending(dir);
        final android.os.Handler ui = new android.os.Handler(android.os.Looper.getMainLooper());
        final android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        b.setTitle("Add beat data to earlier readings");
        if (todo.isEmpty()) { b.setMessage(ReportRebuild.say(new ReportRebuild.Outcome())).setNegativeButton("Close", null).show(); return; }
        final java.util.concurrent.atomic.AtomicBoolean stop = new java.util.concurrent.atomic.AtomicBoolean(false);
        b.setMessage(todo.size() + " saved readings were made before the usual-beat, QT and gap cards existed. This reads each one's raw file again and adds three small tags to the top of its report. Nothing already in a report is changed, and the raw files are not touched. About a second per reading; the app must stay open.");
        b.setPositiveButton("Start", null).setNegativeButton("Close", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { stop.set(true); } });
        final android.app.AlertDialog dlg = b.create(); dlg.setCancelable(false); dlg.show();
        dlg.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            v.setEnabled(false); dlg.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).setText("Stop");
            new Thread(new Runnable() { @Override public void run() {
                ReportRebuild.Outcome o;
                try {
                    o = ReportRebuild.run(dir, new ReportRebuild.Progress() {
                        @Override public void step(final int done, final int total, String what) { ui.post(new Runnable() { @Override public void run() { dlg.setMessage("Reading " + done + " of " + total + "..."); } }); }
                        @Override public boolean cancelled() { return stop.get(); }
                    });
                } catch (Throwable t) { o = new ReportRebuild.Outcome(); o.failed = 1; o.total = 1; }
                final ReportRebuild.Outcome fo = o;
                ui.post(new Runnable() { @Override public void run() { dlg.setMessage(ReportRebuild.say(fo)); dlg.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).setText("Close"); } });
            } }, "report-rebuild").start();
        } });
    }

    private void showLinkDialog() {
        final LinkState.Info li = MainActivity.linkState(this);
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert);
        b.setTitle(li.title).setMessage(li.detail);
        if (li.action == LinkState.ACT_TURN_ON || li.action == LinkState.ACT_START)
            b.setPositiveButton(li.action == LinkState.ACT_TURN_ON ? "Turn on the day logger" : "Start the link", new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface d, int w) { turnOnLogger(); }
            });
        else if (li.action == LinkState.ACT_RECONNECT)
            b.setPositiveButton("Reconnect now", new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface d, int w) { MainActivity.requestReconnect(HealthActivity.this); }
            });
        if (CopyB.B)
            b.setNeutralButton("Change strap", new android.content.DialogInterface.OnClickListener() {
                @Override public void onClick(android.content.DialogInterface d, int w) { StrapLock.choose(HealthActivity.this, new Runnable() { @Override public void run() { render(); } }); }
            });
        b.setNegativeButton("Close", null);
        b.show();
    }

    /** The two ways the all-day log silently stops: the day logger is switched off, or the strap has gone quiet. Null when all is well. */
    private View loggerBanner(long ageSec) {
        if (BuildConfig.COPY_H) return null;      // 0.145.0 COPYH: copyhaudit fix: no 'Turn on the day logger' card in copy H
        if (CopyB.B && !StrapLock.has(this)) {      // 0.70.0: copy B has no strap until the owner picks one
            LinearLayout c = card(16);
            c.addView(caps("NO STRAP CHOSEN"));
            TextView t = tv("This copy of the app has no strap yet. Put the strap next to the phone and tap Choose strap; pick it from the list (the strongest signal is the nearest).", 13, INK, 400);
            t.setLineSpacing(0, 1.25f);
            t.setPadding(0, dpi(8), 0, dpi(10));
            c.addView(t);
            c.addView(pillButton("Choose strap", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { StrapLock.choose(HealthActivity.this, new Runnable() { @Override public void run() { render(); } }); } }), lp(-1, dpi(42), 0));
            return c;
        }
        if (!DayLog.enabled(this)) {
            LinearLayout c = card(16);
            c.addView(caps("DAY LOGGER IS OFF"));
            TextView t = tv("Nothing is being recorded, so recovery, sleep, trends and the morning summary stop updating. Switch it on and the app connects to the strap in the background.", 13, INK, 400);
            t.setLineSpacing(0, 1.25f);
            t.setPadding(0, dpi(8), 0, dpi(10));
            c.addView(t);
            c.addView(pillButton("Turn on the day logger", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { turnOnLogger(); } }), lp(-1, dpi(42), 0));
            return c;
        }
        LinkState.Info li = MainActivity.linkState(this);
        if (LinkState.staleBanner(li.level, ageSec)) {
            LinearLayout c = card(16);
            c.addView(caps(li.level == LinkState.GOOD ? "NO HISTORY PULLED FOR A WHILE" : "NO NEW DATA FROM THE STRAP"));
            TextView t = tv(li.level == LinkState.GOOD
                    ? "The strap is connected, but the newest stored second is " + StrapData.ageText(ageSec) + " old. Use \"Pull now\" in the day-logger notification."
                    : "The newest second is " + StrapData.ageText(ageSec) + " old and the strap is not connected (" + li.chip.toLowerCase(java.util.Locale.UK) + "). Check that the strap is on your wrist and not on the charger, and that it has battery. The app keeps trying on its own. Tap the chip at the top for details.", 13, INK, 400);
            t.setLineSpacing(0, 1.25f);
            t.setPadding(0, dpi(8), 0, 0);
            c.addView(t);
            return c;
        }
        return null;
    }

    private void turnOnLogger() {
        if (BuildConfig.COPY_H) { android.widget.Toast.makeText(this, CopyB.H10_ONLY, android.widget.Toast.LENGTH_LONG).show(); return; }      // 0.145.0 COPYH: copyhaudit fix: no strap logger in copy H
        DayLog.setEnabled(this, true);
        DayLogService.start(this);
        MainActivity.startLinkHost(this);      // 0.15.0: invisible, no screen change
        android.widget.Toast.makeText(this, "Day logger on. It connects to the strap in the background.", android.widget.Toast.LENGTH_LONG).show();
        render();
    }

    // ------------------------------------------------------------------ 0.20.0: sync strip and the opened rings on Today
    // ------------------------------------------------------------------ 0.21.0: explainers on every card, graph and ring
    interface Filler { void fill(LinearLayout panel); }

    /** Adds a "More about this" strip to a card; tapping opens a panel built on demand. The open state survives a refresh. */
    private void expandable(final String key, final LinearLayout card, final Filler f) { expandable(key, card, f, "More about this"); }

    private void expandable(final String key, final LinearLayout card, final Filler f, final String label) {
        final LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setVisibility(View.GONE);
        final TextView bar = tv("\u25BE  " + label, 12, BLUE, 600);
        bar.setPadding(0, dpi(12), 0, dpi(2));
        card.addView(bar);
        card.addView(panel, lp(-1, -2, 4));
        final Runnable open = new Runnable() { @Override public void run() {
            panel.removeAllViews();
            View sep = new View(HealthActivity.this);
            sep.setBackgroundColor(0x14FFFFFF);
            panel.addView(sep, new LinearLayout.LayoutParams(-1, 1));
            try { f.fill(panel); } catch (Throwable t) { panel.addView(tv("Could not build this panel.", 12, MUT, 400)); }
            panel.setVisibility(View.VISIBLE);
            bar.setText("\u25B4  Hide");
        } };
        bar.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            if (openCards.contains(key)) { openCards.remove(key); panel.removeAllViews(); panel.setVisibility(View.GONE); bar.setText("\u25BE  " + label); }
            else { openCards.add(key); open.run(); }
        } });
        if (openCards.contains(key)) open.run();
    }

    /** Heading and paragraph rows from Explain. */
    private void rows(LinearLayout p, String[][] r) {
        for (String[] x : r) {
            p.addView(caps(x[0]), lp(-2, -2, 12));
            TextView t = tv(x[1], 12.5f, INK, 400);
            t.setLineSpacing(0, 1.25f);
            p.addView(t, lp(-2, -2, 3));
        }
    }

    private void yours(LinearLayout p) { p.addView(caps("YOUR NUMBERS"), lp(-2, -2, 12)); }

    private static final String[] ZONE_NAME = {"Resting", "Easy", "Steady", "Hard", "All out"};

    private void fillHrNow(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null || d.day == null) return;
        TodayModel.Day day = d.day;
        int mh = maxHr(), hr = shownHr(d);
        yours(p);
        kv(p, "Now", hr > 0 ? hr + " bpm  (" + ZONE_NAME[HealthModel.zoneOfHr(hr, mh)] + ")" : "\u2014");
        // was: kv(p, LiveBreathRolling.LABEL, LiveBreathRolling.LIVE.kvText(System.currentTimeMillis()));      // 0.141.0 (DAYLIVE): 'Breathing (live, last 5 min)'      // 0.141.0 REVIEWFIX (was)
        kv(p, LiveBreathRolling.LABEL, LiveBreathRolling.LIVE.kvText(System.currentTimeMillis()));      // 0.141.0 REVIEWFIX (F2, N7): 'Breathing (live, last minute)' = '13 a minute (estimate; not yet checked on you)' (LiveBreathRolling.kvText); the DAYLIVE comment's 'last 5 min' was the old window
        // was: if (d.hr24Max > 0) kv(p, "Last 24 hours", d.hr24Min + " low, " + Math.round(d.hr24Mean) + " average, " + d.hr24Max + " high");      // 0.147.0 FIXS4 (was)
        if (d.hr24Max > 0) kv(p, "Last 24 hours", d.hr24Min + " low, " + Math.round(d.hr24Mean) + " average, " + d.hr24Max + " high" + (d.hr24LeftOutS > 0 ? " (" + HealthModel.leftOutNote(d.hr24LeftOutS) + ")" : "")); else if (d.hr24LeftOutS > 0) kv(p, "Last 24 hours", HealthModel.allLeftOut(d.hr24LeftOutS));      // 0.147.0 FIXS4: trusted seconds only; how much was left out (FINAL NIT-8: every second an estimate -> the dash with the note, not a missing row)
        if (!Double.isNaN(day.restingHr)) kv(p, "Resting (last night's lowest 5 minutes asleep)", Math.round(day.restingHr) + " bpm");      // 0.122.0: one resting rate
        int[] ze = HealthModel.zoneEdges(mh);
        kv(p, "Zone edges (maximum " + mh + ")", ze[0] + " / " + ze[1] + " / " + ze[2] + " / " + ze[3] + " bpm" + (HrProfile.zonesUnreliable(this) ? "  (" + HrProfile.MED_LABEL + ")" : ""));
        rows(p, Explain.heartNow(mh));
    }

    /** 0.141.0 (DAYLIVE): Today's 'Breathing' row: the live value (or the latest still stretch), today's median and last night's; a tap opens showBreath. */
    private View breathRow(HealthModel.Data d) {
        SleepNight.Night n = d == null || d.day == null ? null : d.day.night;
        // was: String sub = DayBreath.subLine(d == null ? null : d.breath, LiveBreathRolling.LIVE.shown(System.currentTimeMillis()), n == null ? "\u2014" : SleepNight.brText(n), java.util.TimeZone.getDefault());      // 0.141.0 REVIEWFIX (was)
        String sub = DayBreath.subLine(d == null ? null : d.breath, LiveBreathRolling.LIVE.shown(System.currentTimeMillis()), n == null ? "\u2014" : SleepNight.brText(n), DayBreath.LONDON);      // 0.141.0 REVIEWFIX (N5): clock times in the zone of the day boundary
        return rowCard("Breathing", sub, new View.OnClickListener() { @Override public void onClick(View v) { showBreath(); } });
    }

    /** 0.141.0 (DAYLIVE): the Breathing detail, a plain dialog (as 'This week and the streak'). */
    private void showBreath() {
        HealthModel.Data d = data;
        long now = System.currentTimeMillis();
        SleepNight.Night n = d == null || d.day == null ? null : d.day.night;
        // was: String msg = DayBreath.detail(d == null ? null : d.breath, LiveBreathRolling.LIVE.shown(now), LiveBreathRolling.DETAIL_LABEL, LiveBreathRolling.LIVE.reason(now), n == null ? "\u2014" : SleepNight.brText(n), java.util.TimeZone.getDefault());      // 0.141.0 SLEEPPOLISH (was)
        // was: String msg = DayBreath.detail(d == null ? null : d.breath, LiveBreathRolling.LIVE.shown(now), LiveBreathRolling.DETAIL_LABEL, LiveBreathRolling.LIVE.reason(now), n == null ? "\u2014" : SleepNight.brText(n), SleepNight.brSource(n), java.util.TimeZone.getDefault());      // 0.141.0 SLEEPPOLISH (E): last night's source      // 0.141.0 REVIEWFIX (was)
        String msg = DayBreath.detail(d == null ? null : d.breath, LiveBreathRolling.LIVE.shown(now), LiveBreathRolling.DETAIL_LABEL, LiveBreathRolling.LIVE.reason(now), n == null ? "\u2014" : SleepNight.brText(n), SleepNight.brSource(n), DayBreath.LONDON);      // 0.141.0 REVIEWFIX (N5): clock times in the zone of the day boundary (last night's source as before)
        new AlertDialog.Builder(HealthActivity.this).setTitle("Breathing").setMessage(msg).setPositiveButton("OK", null).show();
    }

    private void fillSyncPanel(LinearLayout p) {
        yours(p);
        kv(p, "Last pull", syncTitleText(data == null ? null : data.day));
        if (!syncSub.isEmpty()) kv(p, "Strap", syncSub.replace("Strap: ", ""));
        if (!syncBattery.isEmpty()) kv(p, "Battery", syncBattery);
        if (!syncRange.isEmpty()) kv(p, "Out of range (24 h)", syncRange);
        kv(p, "Logger", StrapData.loggerLine(this));
        rows(p, Explain.sync());
    }

    private void fillActivityPanel(LinearLayout p) {
        HealthModel.Data d = data;
        yours(p);
        ActivityPlus.DayStats s = actToday;
        if (s != null && s.awakeMin >= 30) {
            kv(p, "Moving", ActivityPlus.hm(s.movingMin));
            kv(p, "Still while awake", ActivityPlus.hm(s.stillMin));
            kv(p, "Longest still stretch", s.longestStillMin == 0 ? "none" : ActivityPlus.hm(s.longestStillMin));
            kv(p, "Still stretches of an hour or more", String.valueOf(s.stillStretches60));
            kv(p, "Active hours (10 min or more moving)", String.valueOf(s.activeHours));
        }
        if (d != null && d.day != null) {
            kv(p, "Steps today (estimate)", d.day.steps + "  (strap counter " + d.day.stepsRaw + ")");      // 0.122.0: corrected estimate, raw beside it
            kv(p, "Walking / running (strap's class)", d.day.walkMin + " / " + d.day.runMin + " min");
        }
        note(p, "Tap the card for the whole Activity screen: the hour-by-day map, your usual days and the rhythm of your active minutes.");
        rows(p, Explain.activity());
    }

    /** 0.54.0: the ACTIVE ring opened. */
    private void fillActiveRing(LinearLayout c) {
        c.addView(caps("ACTIVE: HOW IT IS WORKED OUT"));
        ActivityPlus.DayStats s = actToday;
        if (actMin < 0 || s == null) { note(c, "Not shown yet. It needs today's per-second records from the day logger."); return; }
        // 0.99.0: the day as 1,440 minute dots is the ring at the top of this page (RingUnits.active), no second copy here
        kv(c, "Moving today", ActivityPlus.hm(actMin));
        kv(c, "Goal (set on the Activity screen)", ActivityPlus.hm(Math.max(30, actGoal)));
        kv(c, "Still while awake", ActivityPlus.hm(s.stillMin) + (Double.isNaN(s.stillShare()) ? "" : String.format(Locale.UK, " (%.0f %%)", 100.0 * s.stillShare())));
        kv(c, "Longest still stretch", s.longestStillMin == 0 ? "none" : ActivityPlus.hm(s.longestStillMin));
        kv(c, "Active hours (10 min or more moving)", String.valueOf(s.activeHours));
        c.addView(new ActivityPlus.HourBars(this, s.movingByHour, 60, TEAL), lp(-1, dpi(90), 10));
        note(c, "Moving minutes by hour, from 04:00.");
        note(c, "A minute counts as moving when your heart rate is above 10 % of the way from resting to maximum and your wrist is moving, or when your wrist is clearly moving. Sleep is left out. The ring fills towards the goal and counts the whole day, not workouts.");
        c.addView(pillButton("Open Activity", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, ActivityActivity.class)); } }), lp(-1, dpi(42), 12));
    }

    /** 0.113.0: the marker rows last read for the JOURNAL panel ({HH:mm, text}), shown at once while the panel's query runs again; null before the first read. */
    private volatile List<String[]> journalRows;

    private void fillJournalPanel(LinearLayout p) {
        yours(p);
        // 0.113.0 (ANR audit item e): the query runs on the daylog-bg thread (after any journal tap queued before it) and its rows are posted into this box
        final LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        p.addView(box, new LinearLayout.LayoutParams(-1, -2));
        showJournalRows(box, journalRows);
        rows(p, Explain.journal());
        final Context app = getApplicationContext();
        DayLog.bg(new Runnable() { @Override public void run() {
            final List<String[]> got = new ArrayList<>();
            try {
                long from = TodayModel.dayStartOf(System.currentTimeMillis() / 1000L) * 1000L;
                android.database.Cursor q = DayLog.db(app).rawQuery("SELECT ms, text FROM events WHERE kind = 'marker' AND ms >= ? ORDER BY ms DESC LIMIT 20", new String[] {String.valueOf(from)});
                while (q.moveToNext()) got.add(new String[] {new SimpleDateFormat("HH:mm", Locale.UK).format(new Date(q.getLong(0))), String.valueOf(q.getString(1))});
                q.close();
            } catch (Throwable ignored) { }
            ui.post(new Runnable() { @Override public void run() { journalRows = got; if (!isFinishing()) showJournalRows(box, got); } });
        } });
    }

    /** 0.113.0: the JOURNAL panel's marker rows (null = not read yet: nothing shown). */
    private void showJournalRows(LinearLayout box, List<String[]> rws) {
        box.removeAllViews();
        if (rws == null) return;
        for (String[] r : rws) kv(box, r[0], r[1]);
        if (rws.isEmpty()) note(box, "No notes logged since 04:00.");
    }

    /** "  ·  summary green" for ecg-sum green | amber | red | grey; "" when the report has none (reports before 0.117.0). */
    static String sumWord(String sum) { return sum == null || !(sum.equals("green") || sum.equals("amber") || sum.equals("red") || sum.equals("grey")) ? "" : "  \u00b7  summary " + sum; }

    private void fillEcgPanel(LinearLayout p) {
        HealthModel.Data d = data;
        yours(p);
        int k = 0;
        if (d != null) for (HealthModel.Reading r : d.readings) {
            String sum = null; try { if (r.file != null) sum = OwnRange.meta(NewLookActivity.readHead(r.file, 12000), "ecg-sum"); } catch (Throwable ignored) { }      // 0.117.0 (F2 / F3): the summary colour of the report, when it has one
            // was: kv(p, r.when, ("-".equals(r.hr) ? "" : r.hr + " bpm") + ("-".equals(r.hrv) ? "" : "  \u00b7  HRV " + r.hrv + " ms") + ("-".equals(r.rhythm) ? "" : "  \u00b7  " + r.rhythm) + ("-".equals(r.grade) ? "" : "  \u00b7  grade " + r.grade) + sumWord(sum));      // 0.151.0 SAFELINE (was)
            kv(p, r.when, ("-".equals(r.hr) ? "" : r.hr + " bpm") + ("-".equals(r.hrv) ? "" : "  \u00b7  HRV " + r.hrv + " ms") + ("-".equals(r.rhythm) ? "" : "  \u00b7  " + SafeWords151.row(r.rhythm)) + ("-".equals(r.grade) ? "" : "  \u00b7  grade " + r.grade) + sumWord(sum));      // 0.151.0 SAFELINE
            if (++k >= 5) break;
        }
        if (k == 0) note(p, "No reading saved yet.");
        rows(p, Explain.ecgReadings());
    }

    private void fillH24Panel(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null || d.day == null) return;
        yours(p);
        if (d.hr24Max > 0) { kv(p, "Lowest", d.hr24Min + " bpm"); kv(p, "Average", Math.round(d.hr24Mean) + " bpm"); kv(p, "Highest", d.hr24Max + " bpm"); }
        if (d.hr24LeftOutS > 0) kv(p, "Left out", HealthModel.leftOutNote(d.hr24LeftOutS));      // 0.147.0 FIXS4: estimates (not trusted by the settled rule) are not in low / average / high or the zones
        if (!Double.isNaN(d.day.restingHr)) kv(p, "Resting (last night's lowest 5 minutes asleep)", Math.round(d.day.restingHr) + " bpm");      // 0.122.0: one resting rate
        for (int i = 0; i < 5; i++) if (d.zoneSec[i] > 0) kv(p, ZONE_NAME[i], HealthModel.hm(d.zoneSec[i] / 3600.0));
        rows(p, Explain.hrChart());
    }

    // 0.147.0 FINALZONE begin
    /** FINAL (main-session ZONE decision, 20 Dec): he works on his feet all day, and on strap A most moving time is left out of the trusted 24-h zones (REVIEW-FREEZE-2: 9.1 h; zone 3+ 0 on
     *  6 of 7 days). The zone card keeps the trusted zones and shows the left-out time beside them as its own grey band 'estimate (lock lost)'. Display only (no stored value);
     *  HealthViews.ZoneBarView is unchanged and still draws the trusted zones. */
    static final int EST_GREY147 = 0xFF8A93A0;
    private View zoneBar147(HealthModel.Data d) {
        long tr = 0; for (long v : d.zoneSec) tr += v; long lo = d.hr24LeftOutS;
        if (lo <= 0L) return new ZoneBarView(this, d.zoneSec);
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL);
        if (tr > 0L) r.addView(new ZoneBarView(this, d.zoneSec), new LinearLayout.LayoutParams(0, -1, (float) tr));
        View g = new View(this); android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(); gd.setColor(EST_GREY147); gd.setCornerRadius(dpi(5)); g.setBackground(gd);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(0, -1, (float) lo); if (tr > 0L) gl.leftMargin = dpi(3); r.addView(g, gl);
        r.setContentDescription("Heart-rate zones, last 24 hours, then " + HealthModel.hm(lo / 3600.0) + " " + HealthModel.EST_BAND + " in grey");
        return r;
    }
    /** FINAL ZONE: the grey band's row (dot, 'Estimate', '(lock lost)', its time) and the line under it (that time by zone at the walking-corrected heart rate). */
    private void estBand147(LinearLayout z, HealthModel.Data d) {
        if (d.hr24LeftOutS <= 0L) return;
        LinearLayout r = hrow();
        View dot = new View(this); android.graphics.drawable.GradientDrawable dg = new android.graphics.drawable.GradientDrawable(); dg.setColor(EST_GREY147); dg.setShape(android.graphics.drawable.GradientDrawable.OVAL); dot.setBackground(dg);
        r.addView(dot, new LinearLayout.LayoutParams(dpi(8), dpi(8)));
        r.addView(tv("  " + HealthModel.EST_BAND_NAME, 13, MUT, 400), new LinearLayout.LayoutParams(dpi(96), -2));
        // was: r.addView(tv(HealthModel.EST_BAND_WHY, 12, MUT, 400));      // 0.155.0 SCREENS (was)
        r.addView(tv(HealthModel.EST_BAND_WHY, 12, MUT, 400), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        // was: r.addView(spacer());      // 0.155.0 SCREENS (was)
        r.addView(tv(HealthModel.hm(d.hr24LeftOutS / 3600.0), 13, MUT, 600));
        z.addView(r, lp(-1, dpi(26), 0));
        String line = HealthModel.estZoneLine(d.zoneEstSec, MgCalibrations.STRAP);
        if (!line.isEmpty()) z.addView(tv(line, 12, MUT, 400), lp(-1, -2, 6));
    }
    // 0.147.0 FINALZONE end
    private void fillZonesPanel(LinearLayout p) {
        int mh = maxHr();
        int[] ze = HealthModel.zoneEdges(mh);
        yours(p);
        kv(p, "Maximum heart rate", mh + " bpm (" + HrProfile.source(this) + ")");
        kv(p, "Resting", "under " + ze[0] + " bpm");
        kv(p, "Easy", ze[0] + " to " + ze[1] + " bpm");
        kv(p, "Steady", ze[1] + " to " + ze[2] + " bpm");
        kv(p, "Hard", ze[2] + " to " + ze[3] + " bpm");
        kv(p, "All out", ze[3] + " bpm and over");
        rows(p, Explain.zones());
    }

    private void fillB2BPanel(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null) return;
        yours(p);
        for (HealthModel.Reading r : d.readings) if (!"-".equals(r.hrv)) { kv(p, "Latest ECG HRV", r.hrv + " ms  (" + r.when + ")"); break; }
        double lastOpt = Double.NaN;
        // was: for (TodayModel.NightStat ns : d.nights) if (!Double.isNaN(ns.rmssd)) lastOpt = ns.rmssd;      // 0.155.0 NIGHTAGE (was)
        lastOpt = opt155(d.nights);      // the newest night itself: an older night's value was shown as last night's      // 0.155.0 NIGHTAGE
        if (!Double.isNaN(lastOpt)) kv(p, "Last night, optical", Math.round(lastOpt) + " ms");
        rows(p, Explain.beatToBeat());
    }

    private void fillOverTimePanel(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null) return;
        yours(p);
        int shown = 0;
        for (int i = d.nights.size() - 1; i >= 0 && shown < 7; i--) {
            TodayModel.NightStat ns = d.nights.get(i);
            if (Double.isNaN(ns.hrLow5)) continue;
            kv(p, new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date(ns.bed * 1000L)), Math.round(ns.hrLow5) + " bpm" + (Double.isNaN(ns.rmssd) ? "" : "  \u00b7  HRV " + Math.round(ns.rmssd) + " ms"));
            shown++;
        }
        if (shown == 0) note(p, "No night with a resting heart rate yet.");
        rows(p, Explain.heartOverTime());
    }

    private void fillSleepWeekPanel(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null) return;
        double goal = goal();
        yours(p);
        for (int i = d.lastSeven.length - 1; i >= 0; i--) {
            if (Double.isNaN(d.lastSeven[i])) continue;
            double diff = d.lastSeven[i] - goal;
            kv(p, new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date(d.lastSevenBed[i] * 1000L)), HealthModel.hm(d.lastSeven[i]) + "  (" + (diff < 0 ? HealthModel.hm(-diff) + " under" : HealthModel.hm(diff) + " over") + ")");
        }
        rows(p, Explain.sleepWeek());
    }

    private void fillShapePanel(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null) return;
        long tot = 0;
        for (long s : d.stageSecs) tot += s;
        yours(p);
        if (tot > 0) {
            String[] nm = {"Awake", "REM", "Light", "Deep"};
            int[] idx = {HealthModel.WAKE, HealthModel.REM, HealthModel.LIGHT, HealthModel.DEEP};
            for (int i = 0; i < 4; i++) kv(p, nm[i], HealthModel.hmShort(d.stageSecs[idx[i]]) + "  (" + Math.round(100.0 * d.stageSecs[idx[i]] / tot) + " %)");
        }
        rows(p, Explain.sleepShape(d.stagesFromV3));
    }

    private void fillWholeNightPanel(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null) return;
        int sure = 0, all = 0; boolean[] ok = sureBins(d);      // 0.119.0: the same rule as the ring / hypnogram hatching
        for (int i = 0; i < d.binStage.length; i++) if (d.binStage[i] >= 0) { all++; if (ok != null && i < ok.length && ok[i]) sure++; }
        yours(p);
        kv(p, "Five-minute blocks", String.valueOf(all));
        String share = all == 0 ? "\u2014" : Math.round(100.0 * sure / all) + " %";
        if (d.stagesFromV3) { List<StageRingLayout.Block> bl = nightBlocks(d); share = bl.isEmpty() ? "\u2014" : (100 - StageRingLayout.unsurePct(bl)) + " %"; }      // 0.120.0 review: the time at 60 % or more = 100 - the legend's hatched share, by the chips' rule (was the 5-min bins: 69 % beside 'Hatched: 34 %' on plain_7)
        kv(p, d.stagesFromV3 ? "Confidence 60 % or more" : d.stagesV3 != null && d.stagesV3.label.length > 0 ? "Where today's method and the second estimate agree" : "Where two methods agree", share);      // 0.120.0: V3's own confidence when it drives the night
        rows(p, Explain.sleepNight(d.stagesFromV3));
    }

    private void fillSpo2Panel(LinearLayout p) {
        HealthModel.Data d = data;
        if (d == null || d.day == null || d.day.spo2 == null) return;
        yours(p);
        kv(p, "Night value", d.day.spo2.median + " %");
        kv(p, "Windows used", String.valueOf(d.day.spo2.validWindows));
        kv(p, "Lowest / highest window", d.day.spo2.min + " / " + d.day.spo2.max + " %");
        kv(p, "Windows below 94 %", Spo2.belowText(d.day.spo2, d.day.spo2.below94));      // 0.122.0: 'N of M', the share of the night the windows cover
        rows(p, Explain.spo2());
    }

    private void fillMonitorPanel(LinearLayout p, DailyViews.Metric mt) {
        int st = mt.status();
        kv(p, "Last night", mt.valueText());
        kv(p, "Your usual", mt.rangeText());
        kv(p, "Against your usual", st < 0 ? "not enough nights yet" : mt.tierText() + (st == 2 ? " (more than one band width out)" : ""));      // 0.122.0: the three tiers (UsualRule)
        rows(p, Explain.monitor(mt.name));
    }

    private LinearLayout explainerCard(String title, String sub) {
        LinearLayout c = card(14);
        c.addView(caps(title));
        c.addView(tv(sub, 11.5f, MUT, 400), lp(-2, -2, 2));
        return c;
    }

    private String syncTitleText(TodayModel.Day day) {
        String ps = MainActivity.pullStatus();
        if (ps != null) return "Syncing\u2026 " + ps;
        long lp = DayLog.lastPullMs(this);
        if (lp > 0) {
            long s = Math.max(0L, (System.currentTimeMillis() - lp) / 1000L);
            return "Synced " + (s < 90 ? s + " s" : s < 5400 ? (s / 60) + " min" : String.format(Locale.UK, "%.1f h", s / 3600.0)) + " ago";
        }
        return day != null && day.newestTs > 0 ? "Latest record " + ago(day.newestTs) : "Not synced yet";
    }

    private View syncStrip(final TodayModel.Day day) {
        LinearLayout c = card(14);
        syncTitleTv = tv(syncTitleText(day), 14, INK, 600);
        syncSubTv = tv(syncSub.isEmpty() ? (MainActivity.linkRunning() ? "Strap link is on" : "Strap link is off: Sync now turns it on") : syncSub, 11, MUT, 400);
        c.addView(syncTitleTv);
        c.addView(syncSubTv, lp(-2, -2, 2));
        LinearLayout btns = hrow();      // 0.99.0: Sync now and Full pull side by side (board 20)
        TextView btn = HeartGraph.pill(this, "Sync now", 0x1A2EE6A8, 0xFF2EE6A8); btn.setMinHeight(dpi(48)); asButton(btn);
        btn.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            PullNow.request(HealthActivity.this);      // 0.42.2: opens the link first if needed and says what happened
            if (syncTitleTv != null) syncTitleTv.setText("Syncing\u2026");
        } });
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1f); p1.rightMargin = dpi(5);
        btns.addView(btn, p1);
        TextView full = HeartGraph.pill(this, "Full pull", 0x14FFFFFF, INK); full.setMinHeight(dpi(48)); asButton(full);
        HealthModel.Reading fr = null;
        try { if (data != null) for (HealthModel.Reading q : data.readings) if (q.file != null) { fr = q; break; } } catch (Throwable ignored) { }
        if (fr != null) SendFlow.attach(this, full, ProReportMaker.unixOf(fr.file), fr.file, "Full pull", "Pull again");      // the newest reading's MG_full_pull zip, the same flow as Send on the ECG page
        else full.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { android.widget.Toast.makeText(HealthActivity.this, "No reading to pull yet: take an ECG first.", android.widget.Toast.LENGTH_SHORT).show(); } });
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, 1f); p2.leftMargin = dpi(5);
        btns.addView(full, p2);
        c.addView(btns, lp(-1, -2, 10));
        expandable("t_sync", c, new Filler() { @Override public void fill(LinearLayout p) { fillSyncPanel(p); } });
        return c;
    }

    /** 0.99.0: how long you slept, in its own card under the sync row: the number, the goal, bed and wake times, the night as one stage line. Tap for the Rest page. */
    private View sleepCard(HealthModel.Data d, SleepNight.Night n, TodayModel.Day day) {
        if (n == null) return null;
        LinearLayout c = card(14);
        // was: c.addView(caps("YOU SLEPT"));      // 0.155.0 NIGHTAGE (was)
        c.addView(caps(nightWord155(n).equals("Last night") ? "YOU SLEPT" : "YOU SLEPT  \u00b7  " + nightWord155(n).toUpperCase(Locale.UK)));      // 0.155.0 NIGHTAGE
        LinearLayout r = hrow();
        r.setGravity(Gravity.BOTTOM);
        TextView big = tv(HealthModel.hmShort((long) ((n.tstH + day.napH) * 3600)), 34, INK, 200);
        r.addView(big);
        TextView sub = tv("of " + String.format(Locale.UK, "%.1f", day.sleepGoalH) + " h goal  \u00b7  " + hhmm(n.bedTs > 0 ? n.bedTs : n.firstSleepTs) + " to " + hhmm(n.endTs), 12, MUT, 400);
        sub.setPadding(dpi(10), 0, 0, dpi(6));
        r.addView(sub);
        c.addView(r, lp(-1, -2, 2));
        if (d != null && d.binStage != null && d.binStage.length > 0) c.addView(new DailyViews.StageStrip(this, d.binStage, sureBins(d)), lp(-1, dpi(24), 8));
        c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { go(3); } });
        return c;
    }

    private void updateSyncStrip() {
        try {
            if (syncTitleTv == null || syncSubTv == null) return;
            syncTitleTv.setText(syncTitleText(data == null ? null : data.day));
            if (!syncSub.isEmpty()) syncSubTv.setText(syncSub);
        } catch (Throwable ignored) { }
    }

    // ------------------------------------------------------------------ 0.71.0: a ring has its own page
    private static final String[] RING_NAMES = {"Recovery", "Effort", "Active", "Sleep", "Stress", "Fatigue", "Heart Watch"};

    private void openRingPage(int i) {
        try { View c0 = content.getChildAt(0); ringBackY = c0 instanceof ScrollView ? c0.getScrollY() : 0; } catch (Throwable e) { ringBackY = 0; }
        ringFrom = NavRules.TODAY;                                                     // 0.128.0: a ring tapped on Today goes back to Today
        ringPage = Math.max(0, Math.min(6, i));
        render();
    }

    /** Opens a ring's own page from anywhere: the Heart Watch row on Today, the Find row on You. 0.128.0: the page goes back to the tab it was opened from, at the same scroll. */
    private void showRing(int i) {
        if (tab != 0) {
            try { View c0 = content.getChildAt(0); ringBackY = c0 instanceof ScrollView ? c0.getScrollY() : 0; } catch (Throwable e) { ringBackY = 0; }
            ringFrom = NavRules.ringSource(tab);
            tab = 0; if (nav != null) nav.setActive(0); ringPage = Math.max(0, Math.min(6, i)); render();
        }
        else openRingPage(i);
    }

    /** 0.128.0: a notification asks for ring page i (NavRules.ringForNotice): drawn on Today, and Back returns to Today (at Today's scroll when Today was showing). */
    private void openRingFromOutside(int i) {
        pendingTab = -1;                                                               // an older hand-back must not move the screen off the page in onResume
        if (tab == 0 && ringPage < 0) { openRingPage(i); return; }
        tab = 0; ringFrom = NavRules.TODAY; ringBackY = 0;
        if (nav != null) nav.setActive(0);
        ringPage = Math.max(0, Math.min(6, i));
        render();
    }

    private void closeRingPage() {
        if (ringPage < 0) return;
        ringPage = -1;
        int back = NavRules.afterRingClose(ringFrom); ringFrom = NavRules.TODAY;      // 0.128.0: back to the tab the page was opened from
        if (back != tab) { tab = back; if (nav != null) nav.setActive(back); }
        render();
        final int y = ringBackY;
        content.post(new Runnable() { @Override public void run() { try { View c0 = content.getChildAt(0); if (c0 instanceof ScrollView) c0.scrollTo(0, y); } catch (Throwable ignored) { } } });
    }

    /** The page of one ring: back arrow, the ring's number and caption as Today showed them, then the same "how it is worked out" content the drop-down used to hold. */
    private View ringPageView(final int i) {
        LinearLayout col = screen();
        TextView back = tv("\u2039  " + NavRules.backWord(ringFrom), 15, BLUE, 400);      // 0.128.0: names the tab it goes back to
        back.setPadding(0, dpi(4), dpi(24), dpi(12));
        back.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { closeRingPage(); } });
        col.addView(back, lp(-2, -2, 0));
        col.addView(head("How it is worked out", RING_NAMES[i], null));
        final HealthModel.Data d = data;
        if (d == null || d.day == null) { col.addView(tv("Reading your records\u2026", 14, MUT, 400), lp(-2, -2, 16)); return wrap(col); }
        try { View lv = i == 0 ? LightGate.button(this, d, "recovery") : null; if (lv != null) col.addView(lv, lp(-1, dpi(48), 4)); } catch (Throwable ignored) { }      // 0.151.0 LIGHT: the Recovery page
        LinearLayout top = card(12);      // 0.131.0: card padding 18 -> 12 dp so the big ring can be 12 dp wider (his 11 Dec 18:25 word: a slightly bigger ring on its page); 0.96.0: the page opens with the ring at full width; 0.99.0: the score is the thin arc, every dot inside is one real unit of your own data (RingUnits)
        int ow = Math.min(getResources().getDisplayMetrics().widthPixels - dpi(60), dpi(352));      // 0.131.0: was - 72 / 340 (321 dp on a 393 dp phone, now 333)
        RingUnits.Units un = null;
        try { un = ringUnits(i, d); } catch (Throwable ignored) { }
        final List<StageRingLayout.Block> nightB = i == 3 ? nightBlocks(d) : null;      // 0.119.0: the Sleep ring page shows the night as on Rest (NightRingView, chips, legend)
        View bigRing = nightB != null && !nightB.isEmpty()      // RINGBUILD: replaced below by the lane ring for rings 0, 1, 2, 4, 5, 6
                ? new NightRingView(this, ringBig[i] == null ? "\u2014" : ringBig[i], ringLab[i] == null ? RING_NAMES[i].toUpperCase(Locale.UK) : ringLab[i], ringCapT[i] == null ? "" : ringCapT[i], ringFrac[i], ringCol[i] == 0 ? 0xFF8A93A0 : ringCol[i], nightB, d.binStart, d.day.night != null && d.day.night.endTs > d.binStart ? d.day.night.endTs : d.binStart + 300L * d.binStage.length, true)
                : new DotRing.UnitRingView(this, ringBig[i] == null ? "\u2014" : ringBig[i], ringLab[i] == null ? RING_NAMES[i].toUpperCase(Locale.UK) : ringLab[i], ringCapT[i] == null ? "" : ringCapT[i], ringFrac[i], ringCol[i] == 0 ? 0xFF8A93A0 : ringCol[i], un);
        // >>> RINGBUILD 0.123.0: rings 0, 1, 2, 4, 5, 6 in the Rest circle's layout (LaneRingView), chips per lane and the ring's legend under it
        LaneRingLayout.Model lm = i == 3 ? null : laneModel(i, d);
        if (lm != null) { lm.page = true; bigRing = new LaneRingView(this, lm, true); }      // 0.131.0: lm.page = thicker bands on the page's big ring (LaneRingLayout.geom)
        // >>> DAILYSPHERE 0.125.0: ring 0 = the daily sphere once it is loaded (the 30-night ring until then, and when the pill below says so)
        final boolean daily = i == 0 && !RingRules.recoveryV1 && !dailyShow30 && dailyModel != null && dailyIn != null;
        final LinearLayout zBox = daily ? new LinearLayout(this) : null;
        final TextView dotTv = daily ? tv("Tap a dot on the rim for its name; tap the sphere for the numbers behind it.", 12, MUT, 400) : null;
        if (daily) {
            lm = dailyModel; lm.page = true;      // 0.131.0: thicker bands, as the other ring pages
            bigRing = new DailySphereView(this, lm, new DailySphereView.Tap() {
                @Override public void onDot(String name) { dotTv.setText(name); }
                @Override public void onSphere() { zBox.setVisibility(zBox.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE); }
            });
        }
        if (i == 0 && !RingRules.recoveryV1) dailyLoadIfStale();
        // <<< DAILYSPHERE
        // <<< RINGBUILD
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(ow, ow); bp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        top.addView(bigRing, bp);
        if (lm != null) {
            top.addView(laneChips(lm), lp(-1, -2, 10));
            if (lm.keyTxt != null && lm.keyCol != null && lm.keyTxt.length == lm.keyCol.length) { try { top.addView(colourKey(lm), lp(-1, -2, 10)); } catch (Throwable ignored) { lm.keyTxt = null; } }      // 0.126.0: the colour key replaces the long paragraph
            TextView lg = tv(lm.keyTxt != null && lm.legendShort.length() > 0 ? lm.legendShort : lm.legend, 11.5f, MUT, 400); lg.setLineSpacing(0, 1.2f); lg.setGravity(Gravity.CENTER_HORIZONTAL); top.addView(lg, lp(-1, -2, 8));
        }      // RINGBUILD
        else if (nightB != null && !nightB.isEmpty()) { top.addView(stageChips(d.stageSecs, nightB, hatchMode(d)), lp(-1, -2, 10)); TextView lg = tv(StageRingLayout.ringLegend(UxKit.research(this), StageRingLayout.unsurePct(nightB), hatchMode(d)), 11.5f, MUT, 400); lg.setLineSpacing(0, 1.2f); lg.setGravity(Gravity.CENTER_HORIZONTAL); top.addView(lg, lp(-1, -2, 8)); }      // RINGBUILD: 'else' added (the lane ring's chips above)
        else if (un != null && un.legend.length() > 0) { TextView lg = tv(un.legend, 11.5f, MUT, 400); lg.setLineSpacing(0, 1.2f); lg.setGravity(Gravity.CENTER_HORIZONTAL); top.addView(lg, lp(-1, -2, 8)); }
        // >>> DAILYSPHERE 0.125.0
        if (i == 0 && !RingRules.recoveryV1) {
            if (daily) top.addView(dotTv, lp(-1, -2, 8));
            else if (!dailyShow30 && dailyModel == null && dailyLoading) top.addView(tv("Working out today's sphere\u2026", 11.5f, MUT, 400), lp(-1, -2, 8));
            if (dailyModel != null && dailyIn != null)
                top.addView(pillButton(dailyShow30 ? "Show today's sphere" : "Show the 30-night ring", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { dailyShow30 = !dailyShow30; render(); } }), lp(-1, dpi(40), 10));
            if (daily) { buildZ(zBox, dailyIn, d); zBox.setVisibility(View.GONE); top.addView(zBox, lp(-1, -2, 10)); }
        }
        // <<< DAILYSPHERE
        col.addView(top, lp(-1, -2, 14));
        addMeaning(col, i, d, lm, daily, nightB);      // MEANING 0.129.0: 'WHAT THE NUMBERS MEAN' under the ring and its chips (RingMeaning / RingMeaningView); nothing above or below it changes
        if (i == 0) { try { XrefCard.addTo(this, col); } catch (Throwable ignored) { } }      // MEANING 0.129.0: HOOK for builder X, directly below the card on the Recovery page (XrefCard: X's 'More from your data' card)
        LinearLayout c = card(16);
        try {
            if (i == 0) fillRecovery(c, d.day); else if (i == 1) fillEffort(c, d.day); else if (i == 2) fillActiveRing(c); else if (i == 4) fillStress(c, d); else if (i == 5) fillFatigue(c, d); else if (i == 6) fillHeartWatch(c, d); else fillSleep(c, d.day);      // 0 recovery, 1 effort, 2 active, 3 sleep, 4 stress, 5 fatigue, 6 heart watch (as in 0.56.0)
        } catch (Throwable e) { note(c, UxKit.research(this) ? "Could not draw this page (" + e.getClass().getSimpleName() + ")." : "Part of this page did not load; the rest works."); }
        col.addView(c, lp(-1, -2, 12));
        if (i == 3) col.addView(pillButton("Open the Rest page", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { go(3); } }), lp(-1, dpi(46), 14));
        if (i == 6) col.addView(pillButton("Open the Heart page", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { go(1); } }), lp(-1, dpi(46), 14));
        col.addView(pillButton("Back to " + NavRules.backWord(ringFrom), 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { closeRingPage(); } }), lp(-1, dpi(46), i == 3 || i == 6 ? 10 : 14));
        return wrap(col);
    }

    // >>> MEANING 0.129.0
    /** The 'WHAT THE NUMBERS MEAN' card of ring page i from the objects the page already holds (no data read): the daily sphere's In, the 30-night ring's nights, the lane models' sources;
     *  a page still on the dot ring (no lane model) gets its number only, from the same strings the ring view was given. Any error: no card, the page as before. */
    private void addMeaning(LinearLayout col, int i, HealthModel.Data d, LaneRingLayout.Model lm, boolean daily, List<StageRingLayout.Block> nightB) {
        List<RingMeaning.Row> rows = null;
        try {
            if (i == 0) rows = daily ? RingMeaning.sphere(dailyIn) : lm != null ? RingMeaning.recovery30(d.recNights, HealthModel.REC_NIGHTS) : RingRules.recoveryV1 ? RingMeaning.recoveryV1(ringBig[0], ringCapT[0]) : RingMeaning.plain(0, ringBig[0], ringCapT[0]);
            else if (i == 3) rows = nightB != null && !nightB.isEmpty() ? RingMeaning.sleep(ringBig[3], ringCapT[3], d.stageSecs, d.day.sleepGoalH) : RingMeaning.plain(3, ringBig[3], ringCapT[3]);
            else if (lm == null) rows = RingMeaning.plain(i, ringBig[i], ringCapT[i]);
            else if (i == 1) rows = RingMeaning.effort(d.day, lm.tz);
            else if (i == 2) rows = RingMeaning.active(lm);
            else if (i == 4) rows = RingMeaning.stress(d.stressSrc);
            else if (i == 5) rows = RingMeaning.fatigue(d.fat);
            else if (i == 6) rows = RingMeaning.heartWatch(d.alert);
        } catch (Throwable e) { rows = null; }
        if (rows == null || rows.isEmpty()) return;
        try { col.addView(RingMeaningView.card(this, rows), lp(-1, -2, 12)); } catch (Throwable ignored) { }
    }
    // <<< MEANING 0.129.0

    /** 0.99.0: the dots of ring i (0 recovery, 1 effort, 2 active, 3 sleep, 4 stress, 5 fatigue, 6 heart watch), each one real unit of the person's own data. Never null for a valid i. */
    private RingUnits.Units ringUnits(int i, HealthModel.Data d) {
        long nowSec = System.currentTimeMillis() / 1000L;
        TodayModel.Day day = d.day;
        switch (i) {
            case 0: return RingUnits.recovery(d.nights, 30);
            case 1: return RingUnits.effort(day);      // 0.122.0: the effort minutes themselves (walking-corrected)
            case 2: {
                ActivityPlus.DayStats s = actToday;
                if (actMin < 0 || s == null) return RingUnits.none("Not shown yet. It needs today's per-second records from the day logger.");
                int nowMin = (int) Math.max(0L, Math.min(1439L, (nowSec - s.dayStart) / 60L));
                java.util.Calendar cal = java.util.Calendar.getInstance(); cal.setTimeInMillis(s.dayStart * 1000L);
                return RingUnits.active(s.minState, nowMin, cal.get(java.util.Calendar.HOUR_OF_DAY));
            }
            case 3: return RingUnits.sleep(d.binStage, sureBins(d), d.stagesFromV3);
            case 4: return RingUnits.stress(d.stress, nowSec);
            case 5: return RingUnits.fatigue(d.nights, day.sleepGoalH, day.newestTs, 14);
            default: return RingUnits.heartWatch(d.alert);
        }
    }

    // >>> RINGBUILD 0.123.0: the lane rings (LaneRingLayout / LaneRingView), their chips, and Today's grid models
    /** 0.126.0: a ring's colour key: heading lines (keyCol 0) and one swatch + words line per colour. */
    private View colourKey(LaneRingLayout.Model lm) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        for (int k = 0; k < lm.keyTxt.length; k++) {
            if (lm.keyCol[k] == 0) { TextView h = tv(lm.keyTxt[k], 11.5f, k == lm.keyTxt.length - 1 ? MUT : INK, k == lm.keyTxt.length - 1 ? 400 : 600); h.setLineSpacing(0, 1.2f); box.addView(h, lp(-1, -2, k == 0 ? 0 : 8)); continue; }
            LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            View sw = new View(this); android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setShape(android.graphics.drawable.GradientDrawable.OVAL); g.setColor(lm.keyCol[k]); sw.setBackground(g);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dpi(11), dpi(11)); sp.rightMargin = dpi(8); row.addView(sw, sp);
            TextView t = tv(lm.keyTxt[k], 11.5f, MUT, 400); row.addView(t, new LinearLayout.LayoutParams(-2, -2));
            box.addView(row, lp(-1, -2, 4));
        }
        return box;
    }

    /** The lane model of ring i (0 recovery, 1 effort, 2 active, 4 stress, 5 fatigue, 6 heart watch) or null (then the dot ring stays). Built off the UI thread except Active
     *  (today's minute states, a 1440-step loop over memory). */
    private LaneRingLayout.Model laneModel(int i, HealthModel.Data d) {
        if (d == null) return null;
        if (i == 2) {
            ActivityPlus.DayStats s = actToday;
            if (actMin < 0 || s == null) return null;
            try { return LaneRingLayout.active(s, System.currentTimeMillis() / 1000L, actMin, Math.max(30, actGoal), java.util.TimeZone.getDefault()); } catch (Throwable e) { return null; }
        }
        if (i == 0 && RingRules.recoveryV1) return null;      // the Research switch: version 1's dot ring
        return i >= 0 && i < d.rings.length ? d.rings[i] : null;
    }

    /** The small rings of Today's grid (score lanes only); index as RING_NAMES plus 7 = Trends (none). Sleep = the small Rest ring. */
    private LaneRingLayout.Model[] gridModels(HealthModel.Data d, String sleepBig) {
        LaneRingLayout.Model[] g = new LaneRingLayout.Model[8];
        for (int i = 0; i < 7; i++) { if (i == 3) continue; try { g[i] = LaneRingLayout.gridOf(laneModel(i, d)); } catch (Throwable ignored) { } }
        try {
            List<StageRingLayout.Block> nb = nightBlocks(d);
            if (nb != null && !nb.isEmpty() && d.day != null) {
                long end = d.day.night != null && d.day.night.endTs > d.binStart ? d.day.night.endTs : d.binStart + 300L * d.binStage.length;
                g[3] = LaneRingLayout.gridOf(LaneRingLayout.rest(sleepBig, "", "", ringFrac[3], ringCol[3] == 0 ? DailyViews.RING_SLEEP : ringCol[3], nb, d.binStart, end, java.util.TimeZone.getDefault()));
            }
        } catch (Throwable ignored) { }
        return g;
    }

    /** One chip per lane (as stageChips): the lane's colour, its name and the model's chip line, two to a row. */
    private View laneChips(LaneRingLayout.Model m) {
        LinearLayout grid = new LinearLayout(this); grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout row = null;
        for (int k = 0; k < m.lanes.length; k++) {
            if (k % 2 == 0) { row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); grid.addView(row, lp(-1, -2, k == 0 ? 0 : 6)); }
            int col = m.lanes[k].col;
            LinearLayout ch = new LinearLayout(this); ch.setOrientation(LinearLayout.VERTICAL);
            ch.setPadding(dpi(10), dpi(7), dpi(10), dpi(7));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(); bg.setColor(0x0DFFFFFF); bg.setCornerRadius(dp(this, 12)); bg.setStroke(dpi(1), alpha(col, 0.45f)); ch.setBackground(bg);
            TextView nm = tv("\u25CF " + m.lanes[k].name, 13, INK, 400);
            android.text.SpannableString ss = new android.text.SpannableString(nm.getText()); ss.setSpan(new android.text.style.ForegroundColorSpan(col), 0, 1, 0); nm.setText(ss);
            ch.addView(nm);
            ch.addView(tv(k < m.chip.length ? m.chip[k] : "", 12.5f, INK, 400), lp(-2, -2, 2));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f); if (k % 2 == 1) p.leftMargin = dpi(6);
            row.addView(ch, p);
        }
        if (row != null && m.lanes.length % 2 == 1) row.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        grid.setContentDescription(m.desc);
        return grid;
    }
    // <<< RINGBUILD

    // >>> DAILYSPHERE 0.125.0
    /** Loads the daily sphere off the main thread when it is missing or older than five minutes (a failed load is not retried for five minutes either), then redraws the ring page if it is still open. */
    private void dailyLoadIfStale() {
        final HealthModel.Data d = data;
        long now = System.currentTimeMillis();
        if (dailyLoading || d == null || d.day == null || (dailyAt != 0L && now - dailyAt < 300000L)) return;
        dailyLoading = true;
        final Context app = getApplicationContext();
        new Thread(new Runnable() { @Override public void run() {                // its own thread: the day-log thread is for short work (status line, marker inserts)
            DailySphere.In in = null; LaneRingLayout.Model m = null;
            try { in = DailyData.load(app, d); m = DailySphere.model(in); } catch (Throwable ignored) { in = null; m = null; }
            final DailySphere.In fi = in; final LaneRingLayout.Model fm = m;
            ui.post(new Runnable() { @Override public void run() {
                dailyLoading = false; dailyAt = System.currentTimeMillis();
                if (fm != null && fi != null) { dailyIn = fi; dailyModel = fm; }
                if (!isFinishing() && !isDestroyed() && tab == 0 && ringPage == 0 && fm != null) render();
            } });
        } }, "dailysphere").start();
    }

    /** Z, behind the sphere: Fatigue by lane, the last seven nights' Recovery, yesterday and today side by side, today's markers and readings. */
    private void buildZ(LinearLayout box, DailySphere.In in, HealthModel.Data d) {
        box.setOrientation(LinearLayout.VERTICAL);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(); bg.setColor(0x0DFFFFFF); bg.setCornerRadius(dp(this, 12)); box.setBackground(bg);
        box.setPadding(dpi(12), dpi(10), dpi(12), dpi(10));
        box.addView(caps("BEHIND THE SPHERE"));
        try {
            FatigueV2.Result fr = d.fat != null && d.fat.length > 0 ? d.fat[d.fat.length - 1] : null;
            if (fr != null) { box.addView(tv("Fatigue, by lane", 12.5f, INK, 600), lp(-2, -2, 8)); for (String[] r : DailySphere.fatLanes(FatigueV2.GROUP_NAME, fr.lane, fr.lanePts)) kv(box, r[0], r[1]); }
        } catch (Throwable ignored) { }
        try {
            List<RecoveryV2.RingNight> rn = d.recNights; int n = Math.min(7, rn.size());
            if (n > 0) {
                double[] sc = new double[n]; String[] lb = new String[n];
                for (int k = 0; k < n; k++) { RecoveryV2.RingNight r = rn.get(rn.size() - n + k); sc[k] = r.res != null && r.res.scored() ? r.res.score : Double.NaN; lb[k] = DailySphere.DOW[DailySphere.dow(r.night.bed + 12 * 3600L, in.tz)]; }
                box.addView(tv("Last " + n + " nights, Recovery (lines at 34 and 67)", 12.5f, INK, 600), lp(-2, -2, 12));
                box.addView(new DailySphereView.RecBars(this, sc, lb), lp(-1, -2, 4));
            }
        } catch (Throwable ignored) { }
        box.addView(tv("Yesterday and today", 12.5f, INK, 600), lp(-2, -2, 12));
        for (String[] r : DailySphere.twoDays(in.dayA, in.dayB)) kv(box, r[0], r[1] + "  \u00b7  " + r[2]);
        box.addView(tv("Since 04:00 today", 12.5f, INK, 600), lp(-2, -2, 12));
        List<String> ms = DailySphere.marksSince(in.marks, DailySphere.nextDay(in.a0, in.tz), in.tz);
        if (ms.isEmpty()) note(box, "No markers or ECG readings since 04:00."); else for (String line : ms) box.addView(tv(line, 12.5f, INK, 400), lp(-2, -2, 3));
        note(box, "An estimate from the strap's own records; there is no ground truth for it on this strap. The brightness scales and the 'still heart rate' rule are first guesses, not yet checked against your days.");
    }
    // <<< DAILYSPHERE

    private void kv(LinearLayout c, String k, String v) {
        if (v.length() > 22) {      // 0.75.1: a long value goes under its label (side by side it squeezed the label to one letter per line, seen on the 0.74.0 recovery page)
            LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
            col.addView(tv(k, 13, INK, 400)); col.addView(tv(v, 13, INK, 600));
            c.addView(col, lp(-1, -2, 8)); return;
        }
        LinearLayout r = hrow();
        r.addView(tv(k, 13, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(tv(v, 13, INK, 600));
        c.addView(r, lp(-1, -2, 8));
    }

    private void note(LinearLayout c, String s) {
        TextView t = tv(s, 11, MUT, 400);
        t.setLineSpacing(0, 1.2f);
        c.addView(t, lp(-2, -2, 8));
    }

    /** "Lower than your usual by 0.8 spreads" for a z-score where positive means better. Pure text. */
    static String zText(String what, double z, String betterWord, String worseWord) {
        if (Double.isNaN(z)) return "";
        if (Math.abs(z) < 0.3) return what + ": right at your usual.";
        return what + ": " + String.format(Locale.UK, "%.1f", Math.abs(z)) + " spreads " + (z > 0 ? betterWord : worseWord) + " (" + (z > 0 ? "good" : "worth watching") + ").";
    }

    private void fillRecovery(LinearLayout c, TodayModel.Day day) {
        if (!RingRules.recoveryV1) { fillRecoveryV2(c, data, day); return; }      // RINGBUILD 0.123.0: Recovery v2 (v1 below under the Research switch)
        SleepNight.Night n = day.night;
        c.addView(caps("RECOVERY: HOW IT IS WORKED OUT"));
        if (Double.isNaN(day.recovery)) {
            note(c, "Not shown yet. It needs " + TodayModel.MIN_BASELINE + " earlier nights that each have a resting heart rate and an HRV; this strap has " + day.baselineNights + ".");
        } else {
            kv(c, "Estimate", Math.round(day.recovery) + " %");
            kv(c, "Compared with", "your last " + day.baselineNights + " nights");
            if (n != null) {
                kv(c, "Resting heart rate (lowest 5 min asleep)", Math.round(n.hrLow5) + " bpm");
                note(c, zText("Against your usual", day.zRhr, "lower", "higher"));
                kv(c, "Overnight HRV (RMSSD, optical)", Math.round(n.rmssd) + " ms");
                note(c, zText("Against your usual", day.zHrv, "higher", "lower"));
            }
            note(c, "Score = 100 x the normal curve of the average of the two z-scores. One spread is your own usual night-to-night change. A lower resting rate and a higher HRV both raise it.");
            rows(c, Explain.recoveryBands());
            try { recoveryDetail(c, day); } catch (Throwable ignored) { }      // 0.74.0
        }
        if (n != null) {
            head(c, "THE NIGHT");      // 0.75.0
            kv(c, "In bed", hhmm(n.bedTs) + " to " + hhmm(n.endTs) + " (" + HealthModel.hm(n.tibH) + ")");      // 0.74.0
            kv(c, "Slept", HealthModel.hm(n.tstH) + (n.effPct > 0 ? ", " + Math.round(n.effPct) + " % of the time in bed" : ""));
            // was: if (n.settleMin > 0) kv(c, "Settled after", Math.round(n.settleMin) + " min");      // 0.141.0 SLEEPPOLISH (was)
            if (n.settleMin > 0) { kv(c, SleepNight.SETTLE_LABEL, SleepNight.settleText(n)); note(c, SleepNight.SETTLE_NOTE); }      // 0.141.0 SLEEPPOLISH (A): the strap's stillness wait, not how fast you fell asleep
            kv(c, "Records present", Math.round(n.coveragePct) + " % of the seconds in bed" + (n.coveragePct < 90 ? " (gaps lower the confidence)" : ""));
            // was: if (!Double.isNaN(n.brMedian)) kv(c, "Breathing", SleepNight.brText(n) + " a minute");      // 0.122.0: 1 decimal only when the median is that precise      // 0.141.0 SLEEPPOLISH (was)
            if (!Double.isNaN(n.brMedian)) kv(c, SleepNight.brLabel(n), SleepNight.brText(n) + " a minute");      // 0.141.0 SLEEPPOLISH (E): 'Breathing (from beats and wrist movement)'
            if (!Double.isNaN(n.skinMedian)) kv(c, "Skin temperature (night median)", String.format(Locale.UK, "%.1f \u00b0C", n.skinMedian));
            kv(c, "Not in the score", "sleep, breathing, skin, SpO2");
            StringBuilder miss = new StringBuilder();      // 0.74.0: inputs this night did not have
            if (Double.isNaN(n.brMedian)) miss.append("breathing; ");
            if (Double.isNaN(n.skinMedian)) miss.append("skin temperature; ");
            if (day.spo2 == null || day.spo2.validWindows == 0) miss.append("SpO2; ");      // 0.130.0: Spo2.summarize never returns null, the old null test never fired
            if (Double.isNaN(n.hrLow5)) miss.append("resting rate; ");
            if (Double.isNaN(n.rmssd)) miss.append("overnight HRV; ");
            if (miss.length() > 0) kv(c, "Missing for this night", miss.substring(0, miss.length() - 2));
            try { recoveryNight(c, day); } catch (Throwable ignored) { }      // 0.75.0
        }
        note(c, "An estimate from this strap's own records. Optical HRV reads higher than an ECG strap's; your own nights absorb that. Not WHOOP's recovery and not a medical measure.");
    }

    /** 0.74.0: what stands behind the recovery number: the baseline (mean and spread of resting rate, geometric mean and spread of HRV), what each part adds, what would move it by 10, the baseline nights and the last 7 scores. All from the nights the app already holds. */
    private void recoveryDetail(LinearLayout c, TodayModel.Day day) {
        if (day.nowStat == null || day.earlierNights == null) return;
        TodayModel.RecDetail r = TodayModel.recoveryDetail(day.nowStat, day.earlierNights);
        if (r == null) return;
        Locale L = Locale.UK;
        head(c, "BEHIND THE NUMBER");
        kv(c, "Your usual resting rate", String.format(L, "%.1f bpm, spread %.1f bpm", r.mr, r.sr) + (r.srFloor ? " (the 2 bpm floor)" : ""));
        kv(c, "Your usual HRV", String.format(L, "%.0f ms, spread %.0f %%", Math.exp(r.ml), 100.0 * (Math.exp(r.sl) - 1.0)) + (r.slFloor ? " (at the floor, about 16 %)" : ""));
        kv(c, "What each part adds", String.format(L, "resting rate %+.2f, HRV %+.2f, together %+.2f", 0.5 * r.zr, 0.5 * r.zh, r.z));
        note(c, String.format(L, "Score = 100 x the normal curve at %+.2f = %.0f %%. Each part is half of its z-score.", r.z, r.score));
        for (int dir = 1; dir >= -1; dir -= 2) {
            double target = r.score + 10.0 * dir;
            if (target < 2.0 || target > 98.0) continue;
            double dz = TodayModel.phiInv(target / 100.0) - r.z;
            double dRhr = -2.0 * dz * r.sr, hrvPct = 100.0 * (Math.exp(2.0 * dz * r.sl) - 1.0);
            note(c, String.format(L, "To reach %.0f %% (%s10): resting rate %.1f bpm %s, or HRV %.0f %% %s, the other part unchanged.", target, dir > 0 ? "+" : "\u2212", Math.abs(dRhr), dRhr < 0 ? "lower" : "higher", Math.abs(hrvPct), hrvPct > 0 ? "higher" : "lower"));
        }
        java.text.SimpleDateFormat df = new java.text.SimpleDateFormat("EEE d MMM", L);
        StringBuilder sb = new StringBuilder();
        for (TodayModel.NightStat s : r.use) {      // newest first
            double[] rc = TodayModel.recovery(s, day.earlierNights);
            sb.append(df.format(new java.util.Date((s.bed + 43200L) * 1000L))).append(": ").append(Math.round(s.hrLow5)).append(" bpm, ").append(Math.round(s.rmssd)).append(" ms").append(rc == null ? "" : ", " + Math.round(rc[0]) + " %" + String.format(L, " (rate %+.1f, HRV %+.1f)", rc[1], rc[2])).append("\n");      // 0.75.0: the two z-scores
        }
        head(c, "THE " + r.use.size() + " NIGHTS COMPARED WITH");
        note(c, sb.toString().trim());
        note(c, "Each line: that night's resting rate, HRV, its own recovery against the nights before it, and its two z-scores (plus means better than its usual).");      // 0.75.0
        java.util.List<TodayModel.NightStat> all = new java.util.ArrayList<TodayModel.NightStat>(day.earlierNights);
        all.add(day.nowStat);
        java.util.Collections.sort(all, new java.util.Comparator<TodayModel.NightStat>() { @Override public int compare(TodayModel.NightStat a, TodayModel.NightStat b) { return Long.compare(a.bed, b.bed); } });
        StringBuilder st = new StringBuilder();
        for (int i = Math.max(0, all.size() - 7); i < all.size(); i++) {
            TodayModel.NightStat s = all.get(i); double[] rc = TodayModel.recovery(s, all);
            if (st.length() > 0) st.append("  \u00b7  ");
            st.append(new java.text.SimpleDateFormat("EEE d", L).format(new java.util.Date((s.bed + 43200L) * 1000L))).append(" ").append(rc == null ? "\u2014" : Math.round(rc[0]) + " %");
        }
        head(c, "LAST 7 NIGHTS");
        note(c, st.toString());
    }

    /** 0.121.0 (SLP60): what asleep is under the p60 rule (Sleep ring page). */
    static final String SLEEP_P60_NOTE = "Asleep is the strap's sleep state, with quiet still stretches counted as sleep, less the waking that the stage estimate is 60 % or more confident of (solid on the ring) after you first fell asleep. Hatched (less certain) waking inside the night counts as light sleep, so light, deep and REM add up to the asleep time. Wrist sensors miss quiet waking: in lab tests the real awake time was usually longer, most of all on broken nights.";

    private static String rcN0(double v) { return Double.isNaN(v) ? "-" : String.valueOf(Math.round(v)); }

    private static String rcByHour(double[] v) {
        int last = v == null ? 0 : v.length;
        while (last > 0 && Double.isNaN(v[last - 1])) last--;
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < last; i++) { if (i > 0) s.append("  "); s.append(Double.isNaN(v[i]) ? "\u2014" : String.valueOf(Math.round(v[i]))); }
        return s.toString();
    }

    /** 0.75.0: the night behind the two numbers: when the lowest 5 minutes were, the first and last 3 hours, hour by hour in bed, how much of the beat-to-beat timing the HRV used, and where this night sits among the nights compared with. All from fields SleepNight and TodayModel already hold; nothing new is measured. */
    private void recoveryNight(LinearLayout c, TodayModel.Day day) {
        SleepNight.Night n = day.night;
        if (n == null) return;
        head(c, "HEART RATE AND HRV THROUGH THE NIGHT");
        if (!Double.isNaN(n.hrLow5)) kv(c, "Lowest 5-minute heart rate", Math.round(n.hrLow5) + " bpm" + (n.hrLow5Ts > 0 ? " at " + hhmm(n.hrLow5Ts) + ", " + HealthModel.hmShort(Math.max(0L, n.hrLow5Ts - n.bedTs)) + " in" : ""));
        if (!Double.isNaN(n.hrMean)) kv(c, "Average heart rate in bed", Math.round(n.hrMean) + " bpm");
        if (!Double.isNaN(n.hrFirst3) || !Double.isNaN(n.hrLast3)) kv(c, "Heart rate, first 3 h / last 3 h", rcN0(n.hrFirst3) + " / " + rcN0(n.hrLast3) + " bpm");
        if (!Double.isNaN(n.rmFirst3) || !Double.isNaN(n.rmLast3)) kv(c, "HRV, first 3 h / last 3 h", rcN0(n.rmFirst3) + " / " + rcN0(n.rmLast3) + " ms");
        String hh = rcByHour(n.hrByHour), hv = rcByHour(n.rmssdByHour);
        if (hh.length() > 0) note(c, "Heart rate by hour in bed, first hour first (bpm): " + hh);
        if (hv.length() > 0) note(c, "HRV by hour in bed, first hour first (ms; a dash means too little clean timing in that hour): " + hv);
        if (!Double.isNaN(n.rrKeptPct)) kv(c, "HRV counted from", Math.round(n.rrKeptPct) + " % of the beat intervals");
        if (!Double.isNaN(n.rmssdAll) && !Double.isNaN(n.rmssd)) kv(c, "HRV with no filter", Math.round(n.rmssdAll) + " ms (the score used " + Math.round(n.rmssd) + " ms)");
        note(c, "The score's HRV uses only the seconds the strap does not mark as degraded or as having lost the pulse lock; the rest are left out.");
        kv(c, "In bed but still / awake / up", Math.round(n.minStill) + " / " + Math.round(n.minWake) + " / " + Math.round(n.minUp) + " min");
        if (UxKit.research(this)) kv(c, "Restless spells", String.valueOf(n.restless.size()));      // 0.121.0: Research only
        if (n.partialStart || n.partialEnd) note(c, "The log starts or ends while the band is in sleep, so these numbers cover only the logged part of the night.");
        if (day.nowStat == null || day.earlierNights == null) return;
        TodayModel.RecDetail r = TodayModel.recoveryDetail(day.nowStat, day.earlierNights);
        if (r == null || r.use.isEmpty()) return;
        double loR = 1e9, hiR = -1e9, loH = 1e9, hiH = -1e9; int rateLower = 0, hrvHigher = 0;
        for (TodayModel.NightStat s : r.use) {
            loR = Math.min(loR, s.hrLow5); hiR = Math.max(hiR, s.hrLow5); loH = Math.min(loH, s.rmssd); hiH = Math.max(hiH, s.rmssd);
            if (s.hrLow5 < day.nowStat.hrLow5) rateLower++;
            if (s.rmssd > day.nowStat.rmssd) hrvHigher++;
        }
        head(c, "WHERE THIS NIGHT SITS");
        kv(c, "Resting rate this night", Math.round(day.nowStat.hrLow5) + " bpm");
        note(c, "The " + r.use.size() + " nights compared with ran " + Math.round(loR) + " to " + Math.round(hiR) + " bpm; " + rateLower + " of them were lower than this night.");
        kv(c, "HRV this night", Math.round(day.nowStat.rmssd) + " ms");
        note(c, "Those nights ran " + Math.round(loH) + " to " + Math.round(hiH) + " ms; " + hrvHigher + " of them were higher than this night.");
    }

    private void fillEffort(LinearLayout c, TodayModel.Day day) {
        c.addView(caps("EFFORT: HOW IT IS WORKED OUT"));
        kv(c, "Effort", String.format(Locale.UK, "%.1f of 21", day.effort));
        kv(c, "Counted from", hhmm(day.dayStart) + " (wake-up or 04:00)");
        int[] lo = {0, 50, 60, 70, 80, 90};
        String[] nm = {"Zone 0", "Zone 1", "Zone 2", "Zone 3", "Zone 4", "Zone 5"};
        for (int z = 0; z < 6; z++) {
            int a = Math.round(lo[z] * day.maxHr / 100f), b = z == 5 ? day.maxHr : Math.round(lo[z + 1] * day.maxHr / 100f) - 1;
            kv(c, nm[z] + "  " + (z == 0 ? "under " + (Math.round(50 * day.maxHr / 100f)) : a + " to " + b) + " bpm  (x" + z + ")", day.zoneMin[z] + " min");
        }
        kv(c, "Load points (minutes x zone weight)", String.format(Locale.UK, "%.1f", day.trimp));      // 0.128.0 review: the sphere chip's name and one decimal
        kv(c, "Where the load comes from", TodayModel.splitText(day.hrMin, day.trimpHr, day.motionMin, day.trimpMotion));      // 0.145.0 EFFORT
        note(c, "Heart-rate minutes use only the seconds where the strap held its pulse lock (it holds and smooths its heart-rate number while the lock is lost, 7 to 9 s late). A minute with fewer than " + TodayModel.HR_LOCK_SEC + " such seconds is counted from movement instead: still, light movement, arm work, walking or running, at what your chest strap measured on a work day (14 Dec: still and light 0, arm work 0.01, walking 0.12 of a zone point a minute; running 3 is a choice, no running minute was measured), moved toward the average zone of your own heart-rate minutes of that kind today the more of them there are (with " + Math.round(TodayModel.CAL_PRIOR_MIN) + " of them it is half way). Those that reach zone 1 or more are grey on the Effort ring.");      // 0.145.0 EFFORT
        // was: note(c, "Effort = 21 x (1 - e^(-load / 150)). A minute counts when the strap logged at least 20 heart-rate seconds in it; its median sets the zone from your maximum heart rate of " + day.maxHr + " bpm (" + HrProfile.source(this) + "). A minute of 100 or more steps is zoned at its heart rate minus 24, as on the Activity screen (the strap read 24 bpm high in sustained walking against a chest strap): " + day.walkCorrectedMin + " minutes today.");      // 0.147.0 FIXS3 (was)
        note(c, "Effort = 21 x (1 - e^(-load / 150)). A minute counts when the strap logged at least 20 heart-rate seconds in it; its median sets the zone from your maximum heart rate of " + day.maxHr + " bpm (" + HrProfile.source(this) + "). A heart-rate minute of 100 or more steps is zoned at its heart rate minus 24 (this effort rule's walking correction; in practice the pulse lock is lost while walking, so walking minutes are counted from movement): " + day.walkCorrectedMin + " minutes today.");      // 0.147.0 FIXS3: not "as on the Activity screen" (that screen uses this strap's own walking correction now)
        kv(c, "Steps (estimate)", String.valueOf(day.steps));
        kv(c, "Strap step counter", day.stepsRaw + "  (the estimate weights each minute by its pace: the wrist over-counts when you are not walking steadily)");
        kv(c, "Walking / running (strap's class)", day.walkMin + " / " + day.runMin + " min");
        rows(c, Explain.effortScale());
    }

    /** 0.53.5: the stress panel (StressModel version 2): headline, the day in bars, heart rate against what movement and the clock explain, time by level, highest stretches, your baselines, the method. */
    private void fillStress(LinearLayout c, HealthModel.Data d) {
        if (d.stress3 != null) { fillStressV3(c, d); return; }      // RINGBUILD 0.123.0: stress v3 (v2 below when v3 could not be worked out)
        StressModel.Result r = d.stress;
        c.addView(caps("STRESS: TODAY"));
        if (r == null || Double.isNaN(r.baseline)) { note(c, "Not enough awake time with the strap on to set your baseline yet. It needs about two days of heart rate with your steps."); return; }
        LinearLayout head = hrow();
        head.addView(tv(r.today >= 0 ? String.valueOf(r.today) : "\u2014", 46, r.today >= 0 ? StressViews.levelColor(r.today) : MUT, 600));
        LinearLayout side = new LinearLayout(this); side.setOrientation(LinearLayout.VERTICAL); side.setPadding(dpi(14), 0, 0, 0);
        side.addView(tv(r.today >= 0 ? r.level() + " so far today" : "not scored yet", 16, INK, 600));
        side.addView(tv(r.today >= 0 ? "out of 100, from " + HealthModel.hmShort((r.lowMin + r.medMin + r.highMin) * 60L) + " of scored time" : "needs about 30 minutes after your first hour awake", 11.5f, MUT, 400));
        head.addView(side);
        c.addView(head, lp(-1, -2, 10));
        StringBuilder cmp = new StringBuilder();
        if (!Double.isNaN(r.yesterday)) cmp.append("yesterday ").append(Math.round(r.yesterday));
        if (!Double.isNaN(r.week)) { if (cmp.length() > 0) cmp.append("  \u00b7  "); cmp.append(LaneRingLayout.STRESS_WEEK).append(' ').append(Math.round(r.week)); }      // 0.128.0 review: one name for it
        if (r.today >= 0 && !Double.isNaN(r.week)) { long df = Math.round(r.today - r.week); cmp.append("  \u00b7  ").append(LaneRingLayout.stressVsWeek(df)); }      // 0.128.0: against the 7-day average, not 'usual'
        if (cmp.length() > 0) c.addView(tv(cmp.toString(), 12, MUT, 400), lp(-2, -2, 6));
        if (r.today >= 0) {
            kv(c, "Last 20 minutes", r.now >= 0 ? String.valueOf(r.now) : "\u2014");
            kv(c, "Highest 5 minutes", r.peak >= 0 ? r.peak + " at " + hhmm(r.peakT) : "\u2014");
        }
        if (!r.bins.isEmpty()) {
            TextView h1 = caps("THE DAY"); c.addView(h1, lp(-2, -2, 18));
            View strip = new StressViews.DayStrip(this, r.bins, r.dayStart, r.nowT); strip.setClickable(true);
            strip.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { StressFullActivity.open(HealthActivity.this, StressFullActivity.MODE_TIME, 24); } });      // 0.53.8: full screen, zoom and scroll
            c.addView(strip, lp(-1, dpi(130), 8));
            note(c, "Each bar is 5 minutes: green under 20, amber 20 to 49, red 50 and over. Bars are dimmer while you were moving. The blue line is now. Tap the graph to open it full screen: pinch to zoom, drag to scroll back through 14 days.");
            TextView h2 = caps("HEART RATE AGAINST WHAT YOU WOULD EXPECT"); c.addView(h2, lp(-2, -2, 14));
            View hrc = new StressViews.HrAgainstExpected(this, r.bins, r.nowT, 12); hrc.setClickable(true);
            hrc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { StressFullActivity.open(HealthActivity.this, StressFullActivity.MODE_TIME, 12); } });
            c.addView(hrc, lp(-1, dpi(150), 8));
            note(c, "Blue: your heart rate. Grey: what your steps and the time of day explain. Amber between them: the part the score counts. Last 12 hours. Tap the graph for the full screen version with zoom and scroll.");
            TextView h3 = caps("TIME BY LEVEL"); c.addView(h3, lp(-2, -2, 14));
            View lvl = new StressViews.LevelBar(this, r.lowMin, r.medMin, r.highMin); lvl.setClickable(true);
            lvl.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { StressFullActivity.open(HealthActivity.this, StressFullActivity.MODE_DAYS, 24); } });      // tap: every day's minutes at each level
            c.addView(lvl, lp(-1, dpi(14), 8));
            kv(c, "Low (under 20)", HealthModel.hmShort(r.lowMin * 60L));
            kv(c, "Medium (20 to 49)", HealthModel.hmShort(r.medMin * 60L));
            kv(c, "High (50 and over)", HealthModel.hmShort(r.highMin * 60L));
            kv(c, "While still", r.stillScore >= 0 ? r.stillScore + "  (" + HealthModel.hmShort(r.stillMin * 60L) + ")" : "\u2014");
            kv(c, "While moving", r.movingScore >= 0 ? r.movingScore + "  (" + HealthModel.hmShort(r.movingMin * 60L) + ")" : "\u2014");
            // the hours of today with the highest mean
            double[] hs = new double[24]; int[] hn = new int[24]; int[] hp = new int[24];
            for (StressModel.Bin b : r.bins) { if (b.score < 0) continue; int hh = Integer.parseInt(new SimpleDateFormat("H", Locale.UK).format(new Date(b.t * 1000L))); hs[hh] += b.score; hn[hh]++; hp[hh] = Math.max(hp[hh], b.score); }
            List<Integer> order = new ArrayList<>(); for (int hh = 0; hh < 24; hh++) if (hn[hh] >= 6 && hs[hh] / hn[hh] >= 30) order.add(hh);
            java.util.Collections.sort(order, new java.util.Comparator<Integer>() { @Override public int compare(Integer a, Integer b) { return Double.compare(hs[b] / hn[b], hs[a] / hn[a]); } });
            if (!order.isEmpty()) { TextView h4 = caps("YOUR HIGHEST HOURS TODAY"); c.addView(h4, lp(-2, -2, 14)); for (int k = 0; k < Math.min(3, order.size()); k++) { int hh = order.get(k); kv(c, String.format(Locale.UK, "%02d:00 to %02d:00", hh, (hh + 1) % 24), "mean " + Math.round(hs[hh] / hn[hh]) + ", peak " + hp[hh]); } }
        }
        TextView h5 = caps("YOUR BASELINE (LAST 14 DAYS)"); c.addView(h5, lp(-2, -2, 16));
        String[] bl = {"Still, under 0.5 steps a minute", "Light, 0.5 to 5", "Steady, 5 to 20", "Brisk, 20 to 40", "Fast, over 40"};
        if (r.fallback) kv(c, "Still", Math.round(r.baseline) + " bpm  (provisional)");
        else for (int j = 0; j < 5; j++) if (!Double.isNaN(r.bandBase[j])) kv(c, bl[j], Math.round(r.bandBase[j]) + " bpm  (" + r.bandN[j] + ")");
        double mx = -99, mn = 99; int hmx = 0, hmn = 0; for (int hh = 0; hh < 24; hh++) { if (r.hourOffset[hh] > mx) { mx = r.hourOffset[hh]; hmx = hh; } if (r.hourOffset[hh] < mn) { mn = r.hourOffset[hh]; hmn = hh; } }
        if (mx - mn >= 1.0) kv(c, "The clock adds", String.format(Locale.UK, "%+.0f bpm at %02d:00, %+.0f at %02d:00", mx, hmx, mn, hmn));
        note(c, "The expected heart rate is your own lowest fifth at that many steps a minute, over the last 14 days, plus what the hour of the day usually adds for you; the heart rate lags movement, so it falls over the 10 minutes after you stop. The score is how far you sit above it: 3 % above reads 0, 25 % above reads 100. The first hour after you wake is not scored (the waking surge). In a public wrist-sensor data set of 20 people this separated mental tasks from relaxing in every person; emotion without a heart-rate rise is not seen, and illness, heat, caffeine, alcohol, a meal or heavy lifting raise it too. An estimate, not a medical measure.");
    }

    /** 0.54.4: the colour of the fatigue ring: under 30 green, 30 to 59 amber, 60 and over red. */
    static int fatigueColor(double s) { s = RingRules.shown(s); return Double.isNaN(s) ? 0xFF8A93A0 : s < FatigueModel.LOW_BELOW ? DailyViews.OK : s < FatigueModel.HIGH_FROM ? DailyViews.AMBER : DailyViews.RED; }

    /** 0.54.4: the fatigue panel (FatigueModel version 1): headline, what built up and what today added, each part with its own number and weight, then the long explanation. */
    private void fillFatigue(LinearLayout c, HealthModel.Data d) {
        if (d.fat != null && d.fat.length > 0) { fillFatigueV2(c, d); return; }      // RINGBUILD 0.123.0: Fatigue v2 replaces v1
        c.addView(caps("FATIGUE: HOW IT IS WORKED OUT"));
        FatigueModel.Result f = null;
        try { f = FatigueModel.compute(d.nights, d.day.sleepGoalH, d.stress, d.day.effort, d.day.night == null ? 0L : d.day.night.endTs, d.day.newestTs); } catch (Throwable ignored) { }
        if (f == null || !f.scored()) {
            note(c, "Not scored yet. " + (f == null ? "" : f.why));
            rows(c, Explain.fatigue());
            return;
        }
        LinearLayout head = hrow();
        head.addView(tv(String.valueOf(f.rounded()), 46, fatigueColor(f.score), 600));
        LinearLayout side = new LinearLayout(this); side.setOrientation(LinearLayout.VERTICAL); side.setPadding(dpi(14), 0, 0, 0);
        side.addView(tv(f.level() + " fatigue", 16, INK, 600));
        side.addView(tv("out of 100: 0 is nothing above your usual", 11.5f, MUT, 400));
        head.addView(side);
        c.addView(head, lp(-1, -2, 10));
        kv(c, "Built up over days (sleep debt, body signs, stress)", Double.isNaN(f.builtUp) ? "\u2014" : String.valueOf(Math.round(f.builtUp)));
        kv(c, "Added today (effort, time awake)", Double.isNaN(f.today) ? "\u2014" : String.valueOf(Math.round(f.today)));
        TextView h = caps("THE FIVE PARTS"); c.addView(h, lp(-2, -2, 16));
        for (int i = 0; i < 5; i++) {
            FatigueModel.Part p = f.parts[i];
            if (p.ok()) {
                kv(c, p.name + "  (" + Math.round(p.weight * 100) + " % of the score)", Math.round(p.score) + " \u2192 " + String.format(Locale.UK, "%.0f", p.contrib) + " points");
                note(c, p.detail + ".");
            } else {
                kv(c, p.name, "left out");
                note(c, p.detail + ".");
            }
        }
        note(c, "Points add up to the score. A part that is left out hands its share to the others.");
        rows(c, Explain.fatigue());
    }

    // >>> RINGBUILD 0.123.0: the Recovery v2, Stress v3 and Fatigue v2 panels
    /** Recovery v2: the score, LAST NIGHT PART BY PART (value, your usual, tier, part x weight = points; the points add up to the score), SHOWN, NOT COUNTED, how it is worked out. */
    private void fillRecoveryV2(LinearLayout c, HealthModel.Data d, TodayModel.Day day) {
        c.addView(caps("RECOVERY: HOW IT IS WORKED OUT"));
        RecoveryV2.Result r = null;
        if (d != null && !d.recNights.isEmpty() && day.nowStat != null) { RecoveryV2.RingNight ln = d.recNights.get(d.recNights.size() - 1); if (ln.night.bed == day.nowStat.bed) r = ln.res; }
        if (r == null) r = day.recV2;
        if (r == null || !r.scored()) {
            note(c, "Not shown yet. " + (r == null ? "It needs last night and " + UsualRule.MIN_N + " earlier nights in the 30 days before it." : r.why) + " Nights in the 30 days before: " + day.baselineNights + ".");
            rows(c, Explain.recoveryV2()); return;
        }
        LinearLayout head = hrow();
        head.addView(tv(Math.round(r.score) + "%", 46, DailyViews.recoveryColor(r.score), 600));
        LinearLayout side = new LinearLayout(this); side.setOrientation(LinearLayout.VERTICAL); side.setPadding(dpi(14), 0, 0, 0);
        side.addView(tv(RecoveryV2.bandName(r.band()), 16, INK, 600));
        side.addView(tv("against your usual of " + r.baseNights + " nights in the 30 days before", 11.5f, MUT, 400));
        head.addView(side);
        c.addView(head, lp(-1, -2, 10));
        try { double[] v1 = TodayModel.recovery(day.nowStat, day.earlierNights); kv(c, "Version 1 (2 inputs) would read", v1 == null ? "\u2014" : Math.round(v1[0]) + " %"); } catch (Throwable ignored) { }
        c.addView(caps("LAST NIGHT, PART BY PART"), lp(-2, -2, 16));
        double sum = 0;
        for (int p = 0; p < RecoveryV2.N_COUNTED; p++) {
            if (!RecoveryV2.counts(p)) continue;      // 0.141.0 SLEEPPOLISH (C): HR settling (weight 0) goes under SHOWN, NOT COUNTED
            RecoveryV2.Part P = r.parts[p];
            String v = P.counted ? String.format(Locale.UK, "%.0f x %.2f = %.1f", P.score, P.weight, P.contrib) : "left out";
            kv(c, RecoveryV2.NAME[p] + "  (" + Math.round(RecoveryV2.WEIGHT[p] * 100) + " %)", v);
            // was: note(c, RecoveryV2.line(P));      // 0.141.0 SLEEPPOLISH (was)
            note(c, RecoveryV2.line(P) + (p == RecoveryV2.BREATH ? SleepNight.brSourceTail(day.night) : ""));      // 0.141.0 SLEEPPOLISH (E): '; from beats and wrist movement'
            if (P.counted) sum += P.contrib;
        }
        kv(c, "Points added up", String.format(Locale.UK, "%.1f \u2192 %d %%", sum, Math.round(r.score)));
        note(c, "Each part is 0 to 100 from where last night sits in your usual (your median reads 50, the edges of your usual about 25 and 75); a part with no value is left out and the others share its weight. Breathing and skin count only when higher than usual: lower gets no credit.");
        c.addView(caps("SHOWN, NOT COUNTED"), lp(-2, -2, 16));
        // was: for (int p = RecoveryV2.N_COUNTED; p < RecoveryV2.N_PARTS; p++) {      // 0.141.0 SLEEPPOLISH (was)
        for (int p = 0; p < RecoveryV2.N_PARTS; p++) {      // 0.141.0 SLEEPPOLISH (C): every part with no weight, HR settling first
            if (RecoveryV2.counts(p)) continue;      // 0.141.0 SLEEPPOLISH (C)
            RecoveryV2.Part P = r.parts[p];
            if (p == RecoveryV2.PERF && Double.isNaN(P.value)) { kv(c, RecoveryV2.NAME[p], "not on this page"); continue; }
            kv(c, RecoveryV2.NAME[p], Double.isNaN(P.value) ? "\u2014" : RecoveryV2.valueText(p, P.value) + (RecoveryV2.UNIT[p].isEmpty() || p == RecoveryV2.RESTORE ? "" : " " + RecoveryV2.UNIT[p]) + (P.hasUsual() ? "  \u00b7  " + UsualRule.words(P.level) : ""));
            if (p == RecoveryV2.SETTLE) note(c, RecoveryV2.SETTLE_WHY);      // 0.141.0 SLEEPPOLISH (C)
        }
        // was: note(c, "Shown for context with no weight: blood oxygen (no oximeter check), deep + REM (the stager is not good enough per night), pulse strength (unvalidated), the 7-night HRV trend, sleep debt and the day before's effort and stress (that is load, which Fatigue counts; counting it here too would count it twice). Beat coverage is the quality rule: under 70 % HRV and breathing count half and the night is striped, under 50 % they are left out.");      // 0.141.0 SLEEPPOLISH (was)
        note(c, RecoveryV2.notCountedText() + " Quality: " + RecoveryV2.qualityText());      // 0.141.0 SLEEPPOLISH (C, D)
        rows(c, Explain.recoveryV2());
    }

    /** Stress v3: today, the day strip, heart rate against expected, time by level, what held it at medium, the signs it counted, how it is worked out. */
    private void fillStressV3(LinearLayout c, HealthModel.Data d) {
        final StressV3.Result v = d.stress3; final StressModel.Result r = d.stress;
        c.addView(caps("STRESS: TODAY"));
        if (v == null || r == null) { note(c, "Not worked out yet."); rows(c, Explain.stressV3()); return; }
        LinearLayout head = hrow();
        head.addView(tv(v.today >= 0 ? String.valueOf(v.today) : "\u2014", 46, v.today >= 0 ? StressViews.levelColor(v.today) : MUT, 600));
        LinearLayout side = new LinearLayout(this); side.setOrientation(LinearLayout.VERTICAL); side.setPadding(dpi(14), 0, 0, 0);
        side.addView(tv(v.today >= 0 ? v.level() + " so far today" : "not scored yet", 16, INK, 600));
        side.addView(tv(v.today >= 0 ? "out of 100, from " + HealthModel.hmShort(v.scoredMin * 60L) + " of scored minutes" : "needs about 30 minutes after your first hour awake", 11.5f, MUT, 400));
        head.addView(side);
        c.addView(head, lp(-1, -2, 10));
        StringBuilder cmp = new StringBuilder();
        if (!Double.isNaN(v.yesterday)) cmp.append("yesterday ").append(Math.round(v.yesterday));
        if (!Double.isNaN(v.week)) { if (cmp.length() > 0) cmp.append("  \u00b7  "); cmp.append(LaneRingLayout.STRESS_WEEK).append(' ').append(Math.round(v.week)); }      // 0.128.0 review: one name for it
        if (cmp.length() > 0) c.addView(tv(cmp.toString(), 12, MUT, 400), lp(-2, -2, 6));
        c.addView(StressWhyRow.build(this, v, false), lp(-1, -2, 12));      // 0.155.0 STRESSWHY
        if (v.today >= 0) { kv(c, "Last minutes", v.now >= 0 ? String.valueOf(v.now) : "\u2014"); kv(c, "Highest minute", v.peak >= 0 ? v.peak + " at " + hhmm(v.peakT) : "\u2014"); }
        if (!r.bins.isEmpty()) {
            c.addView(caps("THE DAY"), lp(-2, -2, 18));
            View strip = new StressViews.DayStrip(this, r.bins, r.dayStart, r.nowT); strip.setClickable(true);
            strip.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View w) { StressFullActivity.open(HealthActivity.this, StressFullActivity.MODE_TIME, 24); } });
            c.addView(strip, lp(-1, dpi(130), 8));
            note(c, "Each bar is 5 minutes (the mean of its scored minutes): green under 20, amber 20 to 49, red 50 and over. The ring above shows the minutes themselves. Tap for the full screen.");
            c.addView(caps("HEART RATE AGAINST WHAT YOU WOULD EXPECT"), lp(-2, -2, 14));
            View hrc = new StressViews.HrAgainstExpected(this, r.bins, r.nowT, 12); hrc.setClickable(true);
            hrc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View w) { StressFullActivity.open(HealthActivity.this, StressFullActivity.MODE_TIME, 12); } });
            c.addView(hrc, lp(-1, dpi(150), 8));
            note(c, "Blue: your heart rate. Grey: what your steps, arm work, posture and the time of day explain. Amber between them: the part the score counts. Last 12 hours.");
        }
        c.addView(caps("TIME BY LEVEL"), lp(-2, -2, 14));
        kv(c, "Low (under 20)", HealthModel.hmShort(v.lowMin * 60L));
        kv(c, "Medium (20 to 49)", HealthModel.hmShort(v.medMin * 60L));
        kv(c, "High (50 and over)", HealthModel.hmShort(v.highMin * 60L));
        kv(c, "Held at medium by hard work", HealthModel.hmShort(v.cappedMin * 60L));
        kv(c, "Less certain (striped)", HealthModel.hmShort(v.unsureMin * 60L));
        c.addView(caps("WHAT IT USED TODAY"), lp(-2, -2, 14));
        kv(c, "Arm work bands (your 60 / 80 / 93 %)", Double.isNaN(v.motEdges[0]) ? "not enough yet" : String.format(Locale.UK, "%.0f / %.0f / %.0f %% of seconds", 100 * v.motEdges[0], 100 * v.motEdges[1], 100 * v.motEdges[2]));
        kv(c, "Posture offset", v.postureOn ? String.format(Locale.UK, "on (%.0f bpm between your two wrist positions)", v.postureSplitBpm) : "off (not enough of a difference)");
        // was: kv(c, "Minutes with HRV points", HealthModel.hmShort(v.hrvMin * 60L));      // 0.145.0 STILLDAY (was)
        kv(c, "HRV part (still minutes only)", StressV3.hrvLine(v));      // 0.145.0 STILLDAY
        kv(c, "Minutes with skin-cooling points", HealthModel.hmShort(v.skinMin * 60L));
        // was: kv(c, "Breathing (shown, not counted)", Double.isNaN(v.brToday) ? "\u2014" : String.format(Locale.UK, "%.1f a minute (usual %s)", v.brToday, Double.isNaN(v.brUsual) ? "not known" : String.format(Locale.UK, "%.1f", v.brUsual)));      // 0.145.0 STILLDAY (was)
        kv(c, "Breathing (shown, not counted; still minutes only)", StressV3.brLine(v));      // 0.145.0 STILLDAY
        if (v.fallback) note(c, "Too few minutes in the movement cells yet: the baseline is the provisional one from your nights' resting heart rate.");
        rows(c, Explain.stressV3());
    }

    /** Fatigue v2: the score and level, the four lanes with their points, the twelve parts (score, points, weight, detail), version 1 beside it, the no-ground-truth box. */
    private void fillFatigueV2(LinearLayout c, HealthModel.Data d) {
        c.addView(caps("FATIGUE: HOW IT IS WORKED OUT"));
        FatigueV2.Result f = d.fat[d.fat.length - 1];
        if (!f.scored()) { note(c, "Not scored yet: " + f.why); rows(c, Explain.fatigueV2()); return; }
        LinearLayout head = hrow();
        head.addView(tv(String.valueOf(f.rounded()), 46, fatigueColor(f.score), 600));
        LinearLayout side = new LinearLayout(this); side.setOrientation(LinearLayout.VERTICAL); side.setPadding(dpi(14), 0, 0, 0);
        side.addView(tv(f.level() + " fatigue", 16, INK, 600));
        side.addView(tv("out of 100: 0 is nothing worse than your usual", 11.5f, MUT, 400));
        head.addView(side);
        c.addView(head, lp(-1, -2, 10));
        try { FatigueModel.Result v1 = FatigueModel.compute(d.nights, d.day.sleepGoalH, d.stressV2, d.day.effort, d.day.night == null ? 0L : d.day.night.endTs, d.day.newestTs); if (v1 != null && v1.scored()) kv(c, "Version 1 would read", String.valueOf(v1.rounded())); } catch (Throwable ignored) { }
        kv(c, "Added today (effort, time awake)", Double.isNaN(f.addedToday) ? "\u2014" : String.format(Locale.UK, "%.1f points", f.addedToday));      // 0.128.0: one decimal, as the lanes and parts below
        kv(c, "Sleep goal used", String.format(Locale.UK, "%.1f h (Sleep goal setting)", d.day.sleepGoalH));
        c.addView(caps("THE FOUR LANES"), lp(-2, -2, 16));
        for (int g = 0; g < FatigueV2.GROUPS; g++) kv(c, FatigueV2.GROUP_NAME[g], Double.isNaN(f.lane[g]) ? "not worked out" : Math.round(f.lane[g]) + "  \u2192  " + String.format(Locale.UK, "%.1f points", f.lanePts[g]) + (f.laneFull[g] ? "" : "  (fewer data)"));
        c.addView(caps("THE TWELVE PARTS"), lp(-2, -2, 16));
        for (String[] ln : FatigueV2.lines(f)) {
            kv(c, ln[0] + "  (" + ln[3] + " %)", "-".equals(ln[1]) ? "left out" : ln[1] + (ln[2].isEmpty() ? "" : "  \u2192  " + ln[2] + " points"));
            note(c, ln[4] + ".");
        }
        note(c, "Points add up to the score. A part that cannot be worked out is left out and the others share its weight. " + FatigueV2.NO_TRUTH);
        rows(c, Explain.fatigueV2());
    }
    // <<< RINGBUILD

    private static String tierWord(int t) { return t == AlertEngine.CHECK ? "CHECK" : t == AlertEngine.WATCH ? "WATCH" : t == AlertEngine.GREEN ? "usual" : "not enough data"; }

    /** 0.56.0: the Heart Watch ring (AlertEngine version 1): what it looked at, what it found, what to do. Research only, not a diagnosis. */
    private void fillHeartWatch(LinearLayout c, HealthModel.Data d) {
        c.addView(caps("HEART WATCH: WHAT IT LOOKS AT"));
        final AlertEngine.Result r = d == null ? null : d.alert;
        if (r == null) { note(c, "Not worked out yet. Press Sync now and open Today again."); return; }
        LinearLayout head = hrow();
        head.addView(tv(r.big(), 30, DailyViews.heartColor(r.tier), 600));
        LinearLayout side = new LinearLayout(this); side.setOrientation(LinearLayout.VERTICAL); side.setPadding(dpi(14), 0, 0, 0);
        side.addView(tv(r.headline, 16, INK, 600));
        side.addView(tv("Three things are checked; the ring shows the highest level", 11.5f, MUT, 400));
        head.addView(side);
        c.addView(head, lp(-1, -2, 10));
        kv(c, "Pulse rhythm at rest, last 48 hours", tierWord(r.rhythm.tier)); note(c, r.rhythm.line);
        kv(c, "Heart rate at rest, now", tierWord(r.rest.tier)); note(c, r.rest.line);
        kv(c, "Night signs against your usual", tierWord(r.drift.tier)); note(c, r.drift.line);
        if (r.nightBed > 0 && r.signals > 0) {
            c.addView(caps("THE NIGHT THAT BEGAN " + hhmm(r.nightBed) + ", AGAINST YOUR LAST NIGHTS"), lp(-2, -2, 16));
            for (int k = 0; k < 5; k++) {
                AlertEngine.Sig g = r.sig[k];
                if (!g.ok()) { kv(c, g.name, "needs " + AlertEngine.MIN_BASE + " earlier nights (has " + g.nBase + ")"); continue; }
                String now = k == 1 || k == 0 || k == 4 ? String.format(Locale.UK, "%.0f", g.now) : String.format(Locale.UK, "%.1f", g.now);
                String usual = k == 1 || k == 0 || k == 4 ? String.format(Locale.UK, "%.0f", g.usual) : String.format(Locale.UK, "%.1f", g.usual);
                double az = Math.abs(g.z); String wSide = g.z > 0 ? "worse" : "better";      // REV122: z = band widths beyond the usual (UsualRule, 0 inside), no longer spreads (robust z)
                String how = !(az > 0) ? "within your usual" : az > AlertEngine.Z_DEV ? String.format(Locale.UK, "clearly off: %.1f band widths outside, the %s side", az, wSide) : "a little off, the " + wSide + " side: not counted";
                kv(c, g.name, now + " " + g.unit + "  (usual middle " + usual + ", " + how + ")");
            }
            note(c, "Your usual for each sign is the middle half (25th to 75th percentile) of your nights of 3 hours or more in the 30 days before, at least " + AlertEngine.MIN_BASE + " of them; 'usual middle' is its median and a band width is the width of that middle half (with a floor). A sign counts only when it is more than one band width outside on the worse side. WATCH needs two such signs, or a sign more than 1.75 band widths out on each of two nights running; CHECK needs three, or two on two nights running.");
        }
        c.addView(caps("WHAT TO DO"), lp(-2, -2, 16));
        note(c, r.advice);
        if (NavRules.ecgPill(r.rhythm.tier >= AlertEngine.WATCH, IrregularWatch.lastAlertEnd(this), System.currentTimeMillis() / 1000L)) c.addView(pillButton("Start an ECG now", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { startEcg(); } }), lp(-1, dpi(46), 12));
        c.addView(caps("IF THE PULSE FLAG SHOWS"), lp(-2, -2, 16));      // 0.64.0: wording per rule 50.1 (h): no disease is named; no alert rule changed
        // was: note(c, "1. Sit down, rest the wrist on a table and keep still for a minute.\n2. Take an ECG reading of at least 30 seconds (ECG tab, START ECG) and stay still the whole time.\n3. Open that reading's report and show it, with this page, to a doctor or nurse. They read the ECG; this app only counts and times beats and cannot say what a rhythm is.\nChest pain, fainting or being unable to get your breath: do not wait for a reading, call 999.");      // 0.147.0 TEXTS (was)
        note(c, "1. Sit down, rest the wrist on a table and keep still for a minute.\n2. Take an ECG reading of at least a minute (ECG tab, START ECG) and stay still the whole time.\n3. Open that reading's report and show it, with this page, to a doctor or nurse. They read the ECG; this app only counts and times beats and cannot say what a rhythm is.\nChest pain, fainting or being unable to get your breath: do not wait for a reading, call 999.");      // 0.147.0 TEXTS: TEXTS (AUDIT-TEXT S6): the strap's own check needs about 40 s
        final boolean on = AlertWatch.on(this);
        c.addView(pillButton("Notify me on a CHECK of the heart rate or night signs: " + (on ? "On" : "Off"), 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { AlertWatch.setOn(HealthActivity.this, !on); renderKeepScroll(); } }), lp(-1, dpi(48), 8));
        note(c, "How it works: each time the strap syncs, this compares you with your own recent record, never with other people. The pulse check uses only still, clean five-minute windows and ignores single early beats. Limits: the levels were chosen on one person's 21 days (no alert in them) and on synthetic rhythms; they are NOT validated against illness or heart events, and no wearable method is proven to predict a heart attack. The strap's ECG, read by a doctor, is what confirms a rhythm. A quiet ring does not rule anything out.");
    }

    private void fillSleep(LinearLayout c, TodayModel.Day day) {
        SleepNight.Night n = day.night;
        c.addView(caps("SLEEP: LAST NIGHT"));
        if (n == null) { note(c, "No complete night found yet."); return; }
        kv(c, "In bed", hhmm(n.bedTs) + " to " + hhmm(n.endTs) + "  (" + HealthModel.hm(n.tibH) + ")");
        kv(c, "Asleep (the night)", HealthModel.hm(n.tstH) + "  (" + Math.round(100.0 * n.tstH / day.sleepGoalH) + " % of your " + String.format(java.util.Locale.UK, "%.1f", day.sleepGoalH) + " h goal)");
        if (day.napH > 0) {                                                                   // 0.44.0: naps since waking; the night's efficiency, HRV and recovery stay night-only
            for (long[] nb : day.naps) kv(c, "Nap " + hhmm(nb[0]) + " to " + hhmm(nb[1]), HealthModel.hmShort(nb[2]));
            kv(c, "Night plus naps (the sleep ring)", HealthModel.hm(n.tstH + day.napH) + (Double.isNaN(day.sleepPct) ? "" : "  (" + Math.round(day.sleepPct) + " %)"));
            // was: note(c, "A nap is a stretch of the band's SLEEP state of at least 20 minutes (gaps up to 10 minutes merged) that starts more than 30 minutes after the night ended. Getting up during the night does not end it: while the strap still shows its sleep session (its 'up' state), a later sleep within 3 hours stays part of the same night. Efficiency, heart rate, HRV and recovery use the night only. The 20 minute limit is a first guess.");      // 0.144.0 TEXTS (was)
            note(c, "A nap is a stretch of the band's SLEEP state of at least 20 minutes (gaps up to 10 minutes merged) that starts more than 30 minutes after the night ended. Getting up during the night does not end it: while the strap still shows its sleep session (its 'up' state), a later sleep within 3 hours stays part of the same night (the up state, once on, lasts at least 10.5 minutes, 13.5 when sleep resumes after it). Efficiency, heart rate, HRV and recovery use the night only. The 20 minute limit is a first guess.");      // 0.144.0 TEXTS
        }
        kv(c, "Efficiency", Math.round(n.effPct) + " %");
        note(c, SleepNight.EFF_NOTE);      // 0.150.0 T: N3
        if (!Double.isNaN(n.wasoMin) && n.woke5 >= 0) {                                       // 0.121.0 (SLP60): replace 'Awake in bed (not counted as sleep)'; restless spells go to Research
            kv(c, "Awake after you first fell asleep", HealthModel.hm(n.wasoMin / 60.0));
            kv(c, "Woke for 5 minutes or more", n.woke5 == 0 ? "no" : n.woke5 == 1 ? "once" : n.woke5 == 2 ? "twice" : n.woke5 + " times");
            note(c, SleepNight.wakeLine(n));
            if (n.partial) note(c, SleepNight.partialNote(n));                                // 0.122.0 (F5)
            if (UxKit.research(this) && n.stagerApplied) kv(c, "Taken off asleep: wake at 60 % confidence or more",Math.round(n.stagerWakeMin) + " min  (the frame alone: " + HealthModel.hm(n.tstFrameH) + ", awake after first sleep " + Math.round(n.wasoFrameMin) + " min, woke " + n.woke5Frame + ")");
            if (UxKit.research(this) && n.onsetCreditS > 0) kv(c, "Added at sleep start: quiet minutes the stager calls asleep", Math.round(n.onsetCreditS / 60.0) + " min  (the strap called sleep at " + hhmm(n.firstSleepFrameTs) + ")");      // 0.149.0 U: night rule 17's onset frame (research only)
        // was: } else kv(c, "Awake in bed (not counted as sleep)", HealthModel.hm(Math.max(0.0, n.tibH - n.tstH)) + "  (settling " + Math.round(n.settleMin) + " min)");      // 0.141.0 SLEEPPOLISH (was)
        } else kv(c, "Awake in bed (not counted as sleep)", HealthModel.hm(Math.max(0.0, n.tibH - n.tstH)) + "  (" + SleepNight.settleText(n) + " of it still before sleep was called)");      // 0.141.0 SLEEPPOLISH (A)
        if (!Double.isNaN(n.hrFirst3) || !Double.isNaN(n.hrLast3)) kv(c, "Heart rate, first 3 h / last 3 h", (Double.isNaN(n.hrFirst3) ? "-" : String.valueOf(Math.round(n.hrFirst3))) + " / " + (Double.isNaN(n.hrLast3) ? "-" : String.valueOf(Math.round(n.hrLast3))) + " bpm");
        if (!Double.isNaN(n.rmFirst3) || !Double.isNaN(n.rmLast3)) kv(c, "HRV (optical RMSSD), first 3 h / last 3 h", (Double.isNaN(n.rmFirst3) ? "-" : String.valueOf(Math.round(n.rmFirst3))) + " / " + (Double.isNaN(n.rmLast3) ? "-" : String.valueOf(Math.round(n.rmLast3))) + " ms");
        note(c, n.stagerApplied ? SLEEP_P60_NOTE
                // was: : "Asleep counts the strap's SLEEP state plus quiet STILL or UP stretches of 30 minutes or less inside the night (wrist still, heart rate within 6 bpm of your sleep rate). The stages below are a separate estimate and can differ by 20 to 30 minutes.");      // 0.144.0 TEXTS (was)
                : "Asleep counts the strap's SLEEP state plus quiet STILL or UP stretches of under 3 hours inside the night (wrist still, walking in at most 5 % of it and never more than 90 s, heart rate within 3 bpm of your sleep heart rate in the 30 minutes either side). The stages below are a separate estimate and can differ by 20 to 30 minutes.");      // 0.144.0 TEXTS: night rule 16; 0.144.0 REVIEWFIX: the walking limit min(5 %, 90 s) in words
        // was: kv(c, "Time to settle", Math.round(n.settleMin) + " min");      // 0.141.0 SLEEPPOLISH (was)
        kv(c, SleepNight.SETTLE_LABEL, SleepNight.settleText(n)); note(c, SleepNight.SETTLE_NOTE);      // 0.141.0 SLEEPPOLISH (A): audit Q1, the strap's own ~10.5-min stillness wait
        kv(c, "In bed but still / awake / up", Math.round(n.minStill) + " / " + Math.round(n.minWake) + " / " + Math.round(n.minUp) + " min");
        if (UxKit.research(this)) kv(c, "Restless spells", String.valueOf(n.restless.size()));      // 0.121.0: Research only
        if (!Double.isNaN(n.hrLow5)) kv(c, "Lowest 5-minute heart rate", Math.round(n.hrLow5) + " bpm" + (n.hrLow5Ts > 0 ? " at " + hhmm(n.hrLow5Ts) : ""));
        if (!Double.isNaN(n.hrMean)) kv(c, "Average heart rate", Math.round(n.hrMean) + " bpm");
        if (!Double.isNaN(n.rmssd)) kv(c, "HRV (RMSSD, optical)", Math.round(n.rmssd) + " ms");
        // was: if (!Double.isNaN(n.brMedian)) kv(c, "Breathing", SleepNight.brText(n) + " a minute");      // 0.122.0      // 0.141.0 SLEEPPOLISH (was)
        if (!Double.isNaN(n.brMedian)) kv(c, SleepNight.brLabel(n), SleepNight.brText(n) + " a minute");      // 0.141.0 SLEEPPOLISH (E)
        // was: if (!Double.isNaN(n.skinMedian)) kv(c, "Skin temperature", String.format(Locale.UK, "%.1f \u00b0C (%.1f to %.1f, asleep after the warm-up)", n.skinMedian, n.skinMin, n.skinMax));      // 0.151.1 TRUTH (was)
        if (!Double.isNaN(n.skinMedian)) kv(c, "Skin temperature", Double.isNaN(n.skinMin) ? String.format(Locale.UK, "%.1f \u00b0C", n.skinMedian) : String.format(Locale.UK, "%.1f \u00b0C (%.1f to %.1f from 90 min after bed)", n.skinMedian, n.skinMin, n.skinMax));      // 0.151.1 TRUTH
        if (day.spo2 != null && day.spo2.validWindows > 0) kv(c, "SpO2 (sleep-only windows)", day.spo2.median + " %  (" + day.spo2.validWindows + " windows)");
        kv(c, "Records present", Math.round(n.coveragePct) + " %" + (n.partialStart || n.partialEnd ? "  (partial night)" : ""));
        // was: note(c, "From the strap's own sleep state (awake, still, sleep, up): an envelope, not a stage split. The Rest tab shows the estimated stages.");      // 0.144.0 TEXTS (was)
        note(c, "From the strap's own sleep state (awake, still, sleep, up), which it works out from movement alone: an envelope, not a stage split. The Rest tab shows the estimated stages.");      // 0.144.0 TEXTS
        note(c, "Where the strap sits changes the night (17 Dec, your straps): on an ankle it calls sleep while you sit still in the evening; on the right wrist getting up can drop it to awake and split the night; the left wrist came nearest the chest-strap night.");      // 0.144.0 TEXTS: placement note (any copy)
        rows(c, Explain.sleepRing(day.sleepGoalH));
    }

    private View todayTab() {
        LinearLayout col = screen();
        col.setClipChildren(false);      // 0.110.0 (review T2 S1): the TRENDS ring's outward dots (up to 1.18 R + glow, < 10 dp) may draw into the column's 18 dp side padding instead of being cut at the right edge
        HealthModel.Data d = data;
        if (!loadedOnce) {
            col.addView(head("Hi, " + name(), "Today", null));
            TextView lt = tv("Reading your records\u2026", 14, MUT, 400);
            lt.setPadding(0, dpi(18), 0, 0);
            col.addView(lt);
            return wrap(col);
        }
        if (d == null || d.day == null || d.day.newestTs == 0) {
            col.addView(head("Hi, " + name(), "Today", null));
            try { col.addView(quickRow(), lp(-1, -2, 12)); } catch (Throwable ignored) { }      // 0.117.0 (F5)
            try { View bl = H10Row.build(this); if (bl != null) col.addView(bl, lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.153.0 BELT
            try { View br = BodyRecRow.build(this); if (br != null) col.addView(br, lp(-1, -2, 8)); } catch (Throwable ignored) { }      // 0.153.0 BODYREC
            try { View dm = KeepDb.card(this, null); if (dm != null) col.addView(dm, lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.155.0 KEEPDB
            View emptyBanner = loggerBanner(0L);      // 0.74.0: copy B with no strap chosen shows its Choose strap card here too (it used to be hidden behind this early return)
            if (emptyBanner != null) col.addView(emptyBanner, lp(-1, -2, 12));
            // was: if (CopyB.H) { TextView ho = tv(CopyB.H10_ONLY + " Open the day logger and use its POLAR H10 section; the export sends the H10 files.", 13, INK, 400); col.addView(ho, lp(-1, -2, 12)); }      // 0.145.0 COPYH      // 0.153.0 BELT (was)
            if (CopyB.H) { TextView ho = tv(CopyB.H10_ONLY + " START and STOP are on this page; its settings are in the day logger, POLAR H10. The export sends the H10 files.", 13, INK, 400); col.addView(ho, lp(-1, -2, 12)); }      // 0.145.0 COPYH      // 0.153.0 BELT
            LinearLayout c = card(18);
            c.addView(caps("NO RECORDS YET"));
            TextView t = tv("Turn on the day logger and pull the strap's history. This screen fills in from the strap's own per-second records.", 14, MUT, 400);
            t.setPadding(0, dpi(8), 0, 0);
            c.addView(t);
            // was: col.addView(c, lp(-1, -2, 18));      // 0.145.0 COPYH (was)
            if (!CopyB.H) col.addView(c, lp(-1, -2, 18));      // 0.145.0 COPYH: review 145 NIT 7: copy H shows no 'NO RECORDS YET: turn on the day logger' card
            col.addView(pillButton("Open the day logger", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, DayLogActivity.class)); } }), lp(-1, dpi(46), 14));
            col.addView(rowCard("Strap data", "Every value the strap sends while worn: link, clock, storage, firmware, events (works before the first record)",
                    new View.OnClickListener() { @Override public void onClick(View v) { StrapData.show(HealthActivity.this); } }), lp(-1, -2, 12));      // 0.74.0
            return wrap(col);
        }
        TodayModel.Day day = d.day;
        SleepNight.Night n = day.night;
        long age = System.currentTimeMillis() / 1000L - day.newestTs;
        final int slot = UxLogic.slot(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY));      // 0.61.0: morning, daytime, evening
        col.addView(head("Hi, " + name(), slot == 0 ? "Good morning" : slot == 2 ? "Good evening" : "Today", null));      // 0.99.0: the rings come first (board 20); how long you slept is its own card below the sync row
        // ---- the three rings and the day's plan (0.12.0)
        double rec = day.recovery;
        float[] rf = {Double.isNaN(rec) ? 0f : (float) (rec / 100.0), (float) (day.effort / 21.0), Double.isNaN(day.sleepPct) ? 0f : (float) Math.min(1.0, day.sleepPct / 100.0)};
        int[] rc = {DailyViews.recoveryColor(rec), BLUE, VIOLET};
        String[] rb = {Double.isNaN(rec) ? "\u2014" : Math.round(rec) + "%", String.format(Locale.UK, "%.1f", day.effort), Double.isNaN(day.sleepPct) ? "\u2014" : Math.round(day.sleepPct) + "%"};
        final StressModel.Result stx = d.stress;                    // 0.53.0: stress ring (heart rate above your own still baseline while not moving)
        final boolean hasStress = stx != null && stx.today >= 0;
        rf = new float[] {rf[0], rf[1], rf[2], hasStress ? Math.max(0.02f, stx.today / 100f) : 0f};
        rc = new int[] {rc[0], rc[1], rc[2], !hasStress ? 0xFF8A93A0 : StressViews.levelColor(stx.today)};
        rb = new String[] {rb[0], rb[1], rb[2], hasStress ? String.valueOf(stx.today) : "\u2014"};
        String[] rl = {"RECOVERY", "EFFORT", "SLEEP", "STRESS"};
        final boolean hasAct = actMin >= 0; final int goalMin = Math.max(30, actGoal);      // 0.54.0: ACTIVE, all-day moving time against the goal set on the Activity screen
        String[] rcap = {Double.isNaN(rec) ? "needs " + TodayModel.recoveryNeeds() + " nights" : "vs your last " + day.baselineNights + " nights", "of 21 today",      // RINGBUILD: recoveryNeeds (v2: 5 nights)
                n == null ? "no night yet" : HealthModel.hmShort((long) ((n.tstH + day.napH) * 3600)) + " of " + String.format(java.util.Locale.UK, "%.1f", day.sleepGoalH) + " h goal",
                hasStress ? LaneRingLayout.stressSub(stx.today, stx.week, stx.level()) : "not scored"};      // 0.53.5: against your own last week; 0.128.0: labelled '7-day average', what it is
        rcap[0] = Double.isNaN(rec) ? "needs nights" : "vs " + day.baselineNights + " nights"; rcap[2] = n == null ? "no night yet" : HealthModel.hmShort((long) ((n.tstH + day.napH) * 3600)) + " of " + String.format(java.util.Locale.UK, "%.1f", day.sleepGoalH) + " h";      // shorter captions: four rings share the row
        rf = new float[] {rf[0], rf[1], hasAct ? Math.max(0.02f, Math.min(1f, actMin / (float) goalMin)) : 0f, rf[2], rf[3]};
        rc = new int[] {rc[0], rc[1], hasAct ? TEAL : 0xFF8A93A0, rc[2], rc[3]};
        rb = new String[] {rb[0], rb[1], hasAct ? ActivityPlus.hmClock(actMin) : "\u2014", rb[2], rb[3]};
        rl = new String[] {"RECOVERY", "EFFORT", "ACTIVE", "SLEEP", "STRESS"};
        rcap = new String[] {rcap[0], rcap[1], hasAct ? "goal " + (goalMin % 60 == 0 ? (goalMin / 60) + " h" : ActivityPlus.hmClock(goalMin)) : "no data", rcap[2], rcap[3]};
        // 0.54.4: the FATIGUE ring (FatigueModel version 1): built up over days plus what today added; six rings go four to a row
        // >>> RINGBUILD 0.123.0: the FATIGUE ring = Fatigue v2 (worked out on the load thread: HealthModel.rings), no compute on the UI thread
        final FatigueV2.Result fat = d.fat != null && d.fat.length > 0 ? d.fat[d.fat.length - 1] : null;
        // <<< RINGBUILD
        final boolean hasFat = fat != null && fat.scored();
        rf = new float[] {rf[0], rf[1], rf[2], rf[3], rf[4], hasFat ? Math.max(0.02f, (float) (fat.score / 100.0)) : 0f};
        rc = new int[] {rc[0], rc[1], rc[2], rc[3], rc[4], hasFat ? fatigueColor(fat.score) : 0xFF8A93A0};
        rb = new String[] {rb[0], rb[1], rb[2], rb[3], rb[4], hasFat ? String.valueOf(fat.rounded()) : "\u2014"};
        rl = new String[] {rl[0], rl[1], rl[2], rl[3], rl[4], "FATIGUE"};
        rcap = new String[] {rcap[0], rcap[1], rcap[2], rcap[3], rcap[4], hasFat ? fat.level() : "not scored"};
        rc = DailyViews.RING_COLORS.clone();      // 0.55.0: each ring keeps its own colour (green, blue, orange, violet, pink, yellow); the level is in the number and the caption
        final AlertEngine.Result hw = d.alert;      // 0.56.0: the seventh ring, HEART WATCH (AlertEngine): usual / WATCH / CHECK, its colour follows the level; seven rings go four, then three
        rf = java.util.Arrays.copyOf(rf, 7); rf[6] = hw == null || hw.tier == AlertEngine.NONE ? 0f : Math.max(0.02f, hw.fill());
        rc[6] = DailyViews.heartColor(hw == null ? AlertEngine.NONE : hw.tier);
        rb = java.util.Arrays.copyOf(rb, 7); rb[6] = hw == null ? "\u2014" : hw.big();
        rl = java.util.Arrays.copyOf(rl, 7); rl[6] = "HEART WATCH";
        rcap = java.util.Arrays.copyOf(rcap, 7); rcap[6] = hw == null ? "not scored" : hw.caption();
        for (int q = 0; q < 7; q++) { ringBig[q] = q < rb.length ? rb[q] : null; ringLab[q] = q < rl.length ? rl[q] : null; ringCapT[q] = q < rcap.length ? rcap[q] : null; ringCol[q] = q < rc.length ? rc[q] : 0; ringFrac[q] = q < rf.length ? rf[q] : 0f; }      // 0.71.0: kept for the ring's own page
        final TrendsRing.Model trm = TrendsRing.peek();      // 0.110.0: the eighth ring, TRENDS: one dot per measure against your own usual; the seven rings above are as before
        rf = java.util.Arrays.copyOf(rf, 8); rf[7] = TrendsRing.frac(trm);
        rc = java.util.Arrays.copyOf(rc, 8); rc[7] = TrendsRing.COLOR;
        rb = java.util.Arrays.copyOf(rb, 8); rb[7] = TrendsRing.big(trm);
        rl = java.util.Arrays.copyOf(rl, 8); rl[7] = "TRENDS";
        rcap = java.util.Arrays.copyOf(rcap, 8); rcap[7] = TrendsRing.cap(trm);
        DailyViews.RingsView rings = new DailyViews.RingsView(this, rf, rc, rb, rl, rcap);
        rings.setTrends(7, trm); todayRings = rings;
        try { rings.setLanes(gridModels(d, rb[3])); } catch (Throwable ignored) { }      // RINGBUILD 0.123.0: Today's lane rings, 3 to a row (MOCK_R R3b)
        try {
            TrendsRing.request(getApplicationContext(), d, trm, new TrendsRing.Done() { @Override public void onModel(final TrendsRing.Model m) {
                ui.post(new Runnable() { @Override public void run() { try { if (todayRings != null) todayRings.setTrends(7, m); } catch (Throwable ignored) { } } });
            } });
        } catch (Throwable ignored) { }
        final android.view.GestureDetector ringTap = new android.view.GestureDetector(this, new android.view.GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onSingleTapUp(android.view.MotionEvent e) { return true; }
        });
        rings.setClickable(true);
        rings.setOnTouchListener(new View.OnTouchListener() {
            @Override public boolean onTouch(View v, android.view.MotionEvent e) {                // 0.20.0: tap a ring to open how it is worked out
                if (ringTap.onTouchEvent(e) && e.getAction() == android.view.MotionEvent.ACTION_UP) { int hit = ((DailyViews.RingsView) v).ringAt(e.getX(), e.getY()); if (hit == 7) { if (data != null) TrendsScreen.show(HealthActivity.this, data, true); } else if (hit >= 0) openRingPage(hit); }      // 0.54.4: six rings, four to a row
                return false;
            }
        });
        col.addView(rings, lp(-1, -2, 6));      // 0.54.4: the height follows the rows
        TextView ringHint = tv("Tap a ring to open its page.", 11, MUT, 400);
        ringHint.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(ringHint, lp(-1, -2, 0));
        TextView ringTwo148 = tv("Trends ring: " + TrendChange.RING_TWO.substring(0, 1).toLowerCase(Locale.UK) + TrendChange.RING_TWO.substring(1), 11, MUT, 400); ringTwo148.setGravity(Gravity.CENTER_HORIZONTAL); col.addView(ringTwo148, lp(-1, -2, 0));      // 0.148.0 K: FIX ROUND ring text (coordinator): display only, the ring's rule unchanged
        try { View dm = KeepDb.card(this, null); if (dm != null) col.addView(dm, lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.155.0 KEEPDB
        try { View bl = H10Row.build(this); if (bl != null) col.addView(bl, lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.153.0 BELT: 0.153.1: under the rings (his 24 Dec 11:04: the rings first, before anything else)
        try { View br = BodyRecRow.build(this); if (br != null) col.addView(br, lp(-1, -2, 8)); } catch (Throwable ignored) { }      // 0.153.0 BODYREC: 0.153.1: under the rings
        try { View lv = LightGate.card(this, d); if (lv != null) col.addView(lv, lp(-1, dpi(48), 8)); } catch (Throwable ignored) { }      // 0.151.0 LIGHT: the slim card 'See it in light' under the rings
        col.addView(syncStrip(day), lp(-1, -2, 10));              // 0.20.0: when it last synced and a Sync now button; 0.99.0: directly under the rings, with Full pull beside it
        try { View sl = sleepCard(d, n, day); if (sl != null) col.addView(sl, lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.99.0: how long you slept, under the sync row
        try { col.addView(quickRow(), lp(-1, -2, 12)); } catch (Throwable ignored) { }      // 0.117.0 (F5): Start ECG and the last reading, one tap each; 0.131.0: moved from under the greeting to directly under the 'You slept' card (his 11 Dec 18:25 word; under the sync row when there is no night yet)
        // ---- everything else, as it was
        View banner = loggerBanner(age);                       // 0.13.2: say so when the all-day log is not running
        if (banner != null) col.addView(banner, lp(-1, -2, 12));
        try { String ab = AfeHealthPrefs.banner(this); if (ab != null) { LinearLayout c = card(16); c.addView(caps("STRAP SENSOR CHIP")); TextView t = tv(ab, 13, INK, 400);      // 0.116.0 (N1): from prefs only (no file read); never blocks
            t.setLineSpacing(0, 1.25f); t.setPadding(0, dpi(8), 0, 0); c.addView(t); col.addView(c, lp(-1, -2, 12)); } } catch (Throwable ignored) { }
        try { col.addView(ecgHeroCard(), lp(-1, -2, 12)); } catch (Throwable ignored) { }      // 0.97.0: the ECG (boards 16 and 19)
        try { col.addView(bpCard(), lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.98.0: blood pressure, a cuff log
        if (slot != 1) col.addView(wellbeingCard(slot), lp(-1, -2, 12));                // 0.58.0: the Morning brief card (0.61.0: "This evening" after 18:00, below the rings in the daytime), opens the wellbeing page
        try { if (MorningFeel.due(System.currentTimeMillis(), MorningFeel.lastNotedMs(this), MorningFeel.dismissedMs(this), java.util.TimeZone.getDefault())) col.addView(feelCard148(), lp(-1, -2, 12)); } catch (Throwable ignored) { }      // 0.148.0 E: 'How do you feel?' 1-5, optional, once a morning (prefs only on this thread)
        try { View gc = GuessPage.card(this); if (gc != null) col.addView(gc, lp(-1, -2, 12)); } catch (Throwable ignored) { }      // 0.151.0 GUESS: the sealed guess, mornings only, until opened
        try { RunsAskUi.today(this, col); } catch (Throwable ignored) { }      // 0.151.1 ASK: the run that is missing, one line, once a day
        TextView ringHint2 = tv("Active is your moving time all day, not workouts. Fatigue is an estimate of what has built up over days. Heart Watch flags anything unusual for you.", 11, MUT, 400);      // 0.99.0: the longer explanation moved down from under the rings
        ringHint2.setGravity(Gravity.CENTER_HORIZONTAL);
        col.addView(ringHint2, lp(-1, -2, 4));
        TextView guideLink = tv("Quick guide: what the colours and tabs mean \u203a", 12, BLUE, 400);      // 0.55.0
        guideLink.setGravity(Gravity.CENTER_HORIZONTAL);
        guideLink.setPadding(0, dpi(8), 0, dpi(8));
        guideLink.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { QuickGuide.show(HealthActivity.this); } });
        col.addView(guideLink, lp(-1, -2, 2));
        try { View nc = nightCard(d, n); if (nc != null) col.addView(nc, lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.97.0: the last night as a dot ring (board 19)
        try { View uc = ecgUsualCard(true); if (uc != null) col.addView(uc, lp(-1, -2, 10)); } catch (Throwable ignored) { }      // 0.92.0: the newest ECG on the main screen
        LinearLayout olc = card(16);      // 0.63.0: the plan sentence in a card with its heading
        olc.addView(caps("DAILY OUTLOOK"));
        TextView plan = tv(DailyViews.plan(rec), 14, INK, 400);
        plan.setLineSpacing(0, 1.25f);
        olc.addView(plan, lp(-1, -2, 8));
        col.addView(olc, lp(-1, -2, 10));
        // ---- key statistics (0.63.0: was HEALTH MONITOR, moved up under the daily outlook): last night against your own usual range
        List<DailyViews.Metric> mon = DailyViews.monitor(d);
        if (!mon.isEmpty()) {
            LinearLayout hmc = card(16);
            LinearLayout hmh = hrow();
            hmh.addView(caps("KEY STATISTICS"));
            // was: hmh.addView(spacer());      // 0.155.0 SCREENS (was)
            // was: hmh.addView(tv("last night against your usual", 12, MUT, 400));      // 0.155.0 SCREENS (was)
            hmh.addView(atEnd(tv("last night against your usual", 12, MUT, 400)), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
            hmc.addView(hmh);
            for (DailyViews.Metric mt : mon) {
                LinearLayout row = hrow();
                row.addView(tv(mt.name, 13, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
                String dtx = mt.deltaText();      // 0.63.0: how far last night sits from your usual
                if (!dtx.isEmpty()) { TextView dv = tv(dtx, 11, mt.color(), 400); dv.setPadding(0, 0, dpi(8), 0); row.addView(dv); }
                row.addView(tv(mt.valueText(), 15, INK, 600));
                hmc.addView(row, lp(-1, -2, 12));
                hmc.addView(new DailyViews.BandView(this, mt), lp(-1, dpi(18), 2));
                hmc.addView(tv(mt.rangeText(), 11, MUT, 400));
                final LinearLayout mp = new LinearLayout(this);
                mp.setOrientation(LinearLayout.VERTICAL);
                mp.setVisibility(View.GONE);
                hmc.addView(mp, lp(-1, -2, 4));
                final String mkey = "mon_" + mt.name;
                final DailyViews.Metric mtf = mt;
                row.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                    if (openCards.contains(mkey)) { openCards.remove(mkey); mp.removeAllViews(); mp.setVisibility(View.GONE); }
                    else { openCards.add(mkey); mp.removeAllViews(); fillMonitorPanel(mp, mtf); mp.setVisibility(View.VISIBLE); }
                } });
                if (openCards.contains(mkey)) { fillMonitorPanel(mp, mtf); mp.setVisibility(View.VISIBLE); }
            }
            TextView hn = tv("Tap a line to see what it means. Green is within your usual (the middle half of your nights in the 30 days before) or a little off it; amber is clearly off, more than one band width outside. HRV here comes from the wrist's optical intervals. A guide, not a diagnosis.", 11, MUT, 400);
            hn.setLineSpacing(0, 1.2f);
            hmc.addView(hn, lp(-2, -2, 10));
            col.addView(hmc, lp(-1, -2, 12));
        }

        col.addView(tv("Estimates from this strap's own records, built on your own recent nights. Not WHOOP's scores and not a medical measure.", 11, MUT, 400), lp(-2, -2, 8));
        if (slot == 1) col.addView(wellbeingCard(slot), lp(-1, -2, 16));
        try { col.addView(alarmCard(), lp(-1, -2, 16)); } catch (Throwable ignored) { }      // 0.43.5: a morning and an evening buzz alarm

        // ---- 0.54.0: all-day activity (not workouts): moving time, still stretches and the hours of the day
        LinearLayout wkc = card(16);
        LinearLayout wkh = hrow();
        wkh.addView(caps("ON YOUR FEET TODAY"));
        // was: wkh.addView(spacer());      // 0.155.0 SCREENS (was)
        // was: if (actMin >= 0) wkh.addView(tv(ActivityPlus.hm(actMin) + " moving", 12, MUT, 400));      // 0.155.0 SCREENS (was)
        if (actMin >= 0) wkh.addView(atEnd(tv(ActivityPlus.hm(actMin) + " moving", 12, MUT, 400)), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        wkc.addView(wkh);
        final ActivityPlus.DayStats ast = actToday;
        if (ast != null && ast.awakeMin >= 30) {
            wkc.addView(tv("Still while awake " + ActivityPlus.hm(ast.stillMin) + "  \u00b7  longest still stretch " + (ast.longestStillMin == 0 ? "none" : ActivityPlus.hm(ast.longestStillMin)) + (day.steps > 0 ? "  \u00b7  about " + day.steps + " steps" : ""), 12, INK, 400), lp(-2, -2, 6));
            wkc.addView(new ActivityPlus.HourBars(this, ast.movingByHour, 60, TEAL), lp(-1, dpi(80), 10));
            wkc.addView(tv("Moving minutes by hour, from 04:00", 11, MUT, 400), lp(-2, -2, 3));
        } else {
            wkc.addView(tv(actLine.isEmpty() ? "Moving time, still stretches and steps through the day" : actLine + (day.steps > 0 ? "  \u00b7  about " + day.steps + " steps" : ""), 12, INK, 400), lp(-2, -2, 6));
        }
        wkc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, ActivityActivity.class)); } });
        expandable("t_act", wkc, new Filler() { @Override public void fill(LinearLayout p) { fillActivityPanel(p); } });
        col.addView(wkc, lp(-1, -2, 12));

        // ---- 0.54.0: what to trust in today's data
        final List<TrustData.Day> tdays = trustDays;
        if (!tdays.isEmpty()) {
            LinearLayout tc = card(16);
            LinearLayout th = hrow();
            th.addView(caps("DATA TRUST"));
            // was: th.addView(spacer());      // 0.155.0 SCREENS (was)
            // was: th.addView(tv(tdays.get(0).liveHours + " h in range today", 12, MUT, 400));      // 0.155.0 SCREENS (was)
            th.addView(atEnd(tv(tdays.get(0).liveHours + " h in range today", 12, MUT, 400)), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
            tc.addView(th);
            tc.addView(new ActivityPlus.TrustStrip(this, tdays.get(0)), lp(-1, dpi(36), 8));
            tc.addView(tv(tdays.get(0).summary(), 11, MUT, 400), lp(-2, -2, 4));
            expandable("t_trust", tc, new Filler() { @Override public void fill(LinearLayout p) { ActivityPlus.trustBody(HealthActivity.this, p, trustDays, trustIngests); } }, "Yesterday, gaps and history pulls");
            col.addView(tc, lp(-1, -2, 12));
        }

        // ---- heart rate now
        LinearLayout nowCard = card(14);
        LinearLayout nowRow = hrow();
        nowRow.addView(caps("HEART RATE NOW"));
        nowRow.addView(spacer());
        todayHrNum = tv(shownHr(d) > 0 ? shownHr(d) + " bpm" : "\u2014", 20, INK, 300);
        nowRow.addView(todayHrNum);
        nowCard.addView(nowRow);
        todayHrSub = tv(shownLabel(d).replace("bpm, ", "") + (n != null && !Double.isNaN(day.restingHr) ? "  \u00b7  resting " + Math.round(day.restingHr) + " last night" : ""), 11, MUT, 400);      // 0.122.0: the night's resting rate
        todayHrSubTail = (n != null && !Double.isNaN(day.restingHr) ? "  \u00b7  resting " + Math.round(day.restingHr) + " last night" : "");
        nowCard.addView(todayHrSub, lp(-2, -2, 4));
        { String cov = TodayModel.coverLine(day.awakeSec, day.lockedSec, d.stress3 != null ? d.stress3.stillMin : -1); if (cov != null) nowCard.addView(tv(cov, 11, MUT, 400), lp(-2, -2, 3)); }      // 0.145.0 DAILY: D2: the coverage line; D1: grey at first draw too
        todayHrNum.setTextColor(UxKit.muted(this, shownGrey(d) ? MUT : INK));      // 0.145.0 DAILY
        nowCard.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { go(1); } });
        expandable("t_hr", nowCard, new Filler() { @Override public void fill(LinearLayout p) { fillHrNow(p); } });
        col.addView(nowCard, lp(-1, -2, 12));
        try { DayPulse.add(this, col, day.dayStart, day.newestTs + 1); } catch (Throwable ignored) { }      // 0.145.0 BURSTS: today's 40-s pulse bursts (R26): pulse, RMSSD, breathing, quality

        col.addView(caps("INSIGHTS"), lp(-2, -2, 18));      // 0.65.0: wellbeing and insights on the home page (they were a card in You in 0.64.0)
        col.addView(rowCard("Wellbeing", "Sleep rhythm, calm minute, good things, if-then plans, your week, work-day load",
                new View.OnClickListener() { @Override public void onClick(View v) { try { startActivity(new Intent(HealthActivity.this, WellbeingActivity.class)); } catch (Throwable ignored) { } } }), lp(-1, -2, 8));
        col.addView(rowCard("Heart Watch", "Night signs against your own usual, and the pulse check",
                new View.OnClickListener() { @Override public void onClick(View v) { showRing(6); } }), lp(-1, -2, 12));
        col.addView(rowCard("Trends", "Recovery, resting heart rate, HRV, sleep, breathing and skin temperature over 7, 30 or 90 nights",
                new View.OnClickListener() { @Override public void onClick(View v) { if (data != null) Trends.show(HealthActivity.this, data); } }), lp(-1, -2, 12));
        col.addView(rowCard("HRV (research)", "Your HRV in context: seated ECG readings, nights, evening and alcohol, age limits, guided breathing tests and the sources. Not a diagnosis",
                new View.OnClickListener() { @Override public void onClick(View v) { if (data != null) HrvScreen.show(HealthActivity.this, data); } }), lp(-1, -2, 12));
        // was: col.addView(rowCard("Healthspan (research)", "Age estimate and pace of aging from your nights: resting heart rate, sleep regularity, fitness. A research estimate, not WHOOP's number",      // 0.155.0 WORDS (was)
        col.addView(rowCard("Healthspan (research)", "Age estimate and pace of ageing from your nights: resting heart rate, sleep regularity, fitness. A research estimate, not WHOOP's number",      // 0.155.0 WORDS
                new View.OnClickListener() { @Override public void onClick(View v) { if (data != null) Healthspan.show(HealthActivity.this, data); } }), lp(-1, -2, 12));
        col.addView(rowCard("Strap data", "Every value the strap sends while worn: heart, motion, temperatures, state, events",
                new View.OnClickListener() { @Override public void onClick(View v) { StrapData.show(HealthActivity.this); } }), lp(-1, -2, 10));
        if (BodyActivity.home()) col.addView(rowCard("My body, live 3D", "One strap is enough: it draws your movement as you move, and names the actions you teach it", new View.OnClickListener() { @Override public void onClick(View v) { BodyActivity.open(HealthActivity.this); } }), lp(-1, -2, 10));      // 0.153.0 BODYVIEW: copy A only

        // ---- effort today
        LinearLayout efc = card(16);
        LinearLayout efh = hrow();
        efh.addView(caps("EFFORT"));
        efh.addView(spacer());
        efh.addView(tv(String.format(Locale.UK, "%.1f of 21", day.effort), 13, INK, 600));
        efc.addView(efh);
        efc.addView(new TodayActivity.ZoneBar(this, day.zoneMin), lp(-1, dpi(10), 10));      // 0.122.0 (B122-R): the effort's own zones and window (it drew the 24-hour seconds)
        // was: efc.addView(tv("Minutes in heart-rate zones since " + hhmm(day.dayStart) + ", weighted into a 0 to 21 effort." + (day.steps > 0 ? " About " + day.steps + " steps (estimate)." : "") + (HrProfile.zonesUnreliable(this) ? " Zones from the age formula: " + HrProfile.MED_LABEL + "." : "") + " This is not WHOOP's strain.", 11, MUT, 400), lp(-2, -2, 8));      // 0.145.0 EFFORT (was)
        efc.addView(tv("Minutes in heart-rate zones since " + hhmm(day.dayStart) + ", weighted into a 0 to 21 effort." + (day.motionMin > 0 ? " " + day.motionMin + " min from movement only (pulse lock lost, heart rate not trusted)." : "") + (day.steps > 0 ? " About " + day.steps + " steps (estimate)." : "") + (HrProfile.zonesUnreliable(this) ? " Zones from the age formula: " + HrProfile.MED_LABEL + "." : "") + " This is not WHOOP's strain.", 11, MUT, 400), lp(-2, -2, 8));      // 0.145.0 EFFORT
        expandable("t_effort", efc, new Filler() { @Override public void fill(LinearLayout p) { TodayModel.Day dd = data == null ? null : data.day; if (dd != null) fillEffort(p, dd); } });
        col.addView(efc, lp(-1, -2, 12));

        // ---- journal: one tap puts a time-stamped marker in the day log
        LinearLayout jc = card(16);
        jc.addView(caps("JOURNAL"));
        jc.addView(tv("Tap to log it now. The log lines it up with the heart and sleep numbers later.", 11, MUT, 400), lp(-2, -2, 4));
        String[][] marks = {{"Caffeine", "caffeine"}, {"Meal", "meal"}, {"Alcohol", "alcohol"}, {"Stress", "stress"}, {"Workout start", "workout_start"}, {"Workout end", "workout_end"}, {"Symptom", "symptom"}, {"Going to bed", "bed"}};
        LinearLayout jr = null;
        for (int mi = 0; mi < marks.length; mi++) {
            if (mi % 2 == 0) { jr = hrow(); jc.addView(jr, lp(-1, -2, 8)); }
            final String mName = marks[mi][0], mKind = marks[mi][1];
            TextView pill = HeartGraph.pill(this, mName, 0x1AFFFFFF, INK); pill.setMinHeight(dpi(48)); asButton(pill);
            pill.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { DayLog.addEventAsync(HealthActivity.this, "marker", mKind); android.widget.Toast.makeText(HealthActivity.this, mName + " logged at " + hhmm(System.currentTimeMillis() / 1000L), android.widget.Toast.LENGTH_SHORT).show(); } });
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(0, -2, 1f);
            pl.rightMargin = dpi(8);
            jr.addView(pill, pl);
        }
        expandable("t_journal", jc, new Filler() { @Override public void fill(LinearLayout p) { fillJournalPanel(p); } });
        col.addView(jc, lp(-1, -2, 12));

        String ecgTitle = "No ECG reading yet", ecgSub = "Start one from the ECG tab";
        if (!d.readings.isEmpty()) {
            HealthModel.Reading r = d.readings.get(0);
            // was: for (HealthModel.Reading q : d.readings) if (!"-".equals(q.hr)) { r = q; break; }      // 0.151.0 SAFELINE (was)
                  // 0.151.0 SAFELINE: the newest reading, not the newest with a heart rate: a reading without one is not passed over
            ecgTitle = "Last ECG \u00b7 " + r.when;
            // was: ecgSub = ("-".equals(r.hr) ? "" : "HR " + r.hr + " bpm") + ("-".equals(r.rhythm) ? "" : (("-".equals(r.hr) ? "" : " \u00b7 ") + r.rhythm));      // 0.151.0 SAFELINE (was)
            ecgSub = ("-".equals(r.hr) ? "" : "HR " + r.hr + " bpm") + ("-".equals(r.rhythm) ? "" : (("-".equals(r.hr) ? "" : " \u00b7 ") + SafeWords151.row(r.rhythm)));      // 0.151.0 SAFELINE
            if (ecgSub.isEmpty()) ecgSub = "Open to see why";
        }
        col.addView(rowCard(ecgTitle, ecgSub, new View.OnClickListener() { @Override public void onClick(View v) { go(2); } }), lp(-1, -2, 16));
        LinearLayout egc = explainerCard("ABOUT YOUR ECG READINGS", "What the grades mean and how to get a strong reading");
        expandable("t_ecg", egc, new Filler() { @Override public void fill(LinearLayout p) { fillEcgPanel(p); } });
        col.addView(egc, lp(-1, -2, 10));
        if (n != null) {
            String sub = (Double.isNaN(n.brMedian) ? "" : "Breathing " + SleepNight.brText(n) + " a minute") + (Double.isNaN(n.skinMedian) ? "" : ", skin " + String.format(Locale.UK, "%.1f", n.skinMedian) + " \u00b0C");
            String napLine = day.napH > 0 ? "Nap " + HealthModel.hmShort((long) (day.napH * 3600)) + "\n" : "";
            // was: col.addView(rowCard("Last night \u00b7 " + HealthModel.hm(n.tstH) + " asleep" + (day.spo2 != null && day.spo2.validWindows > 0 ? " \u00b7 SpO2 " + day.spo2.median + "%" : ""), napLine + (sub.isEmpty() ? "Open Rest for the whole night" : sub),      // 0.155.0 NIGHTAGE (was)
            col.addView(rowCard(nightWord155(n) + " \u00b7 " + HealthModel.hm(n.tstH) + " asleep" + (day.spo2 != null && day.spo2.validWindows > 0 ? " \u00b7 SpO2 " + day.spo2.median + "%" : ""), napLine + (sub.isEmpty() ? "Open Rest for the whole night" : sub),      // 0.155.0 NIGHTAGE
                    new View.OnClickListener() { @Override public void onClick(View v) { go(3); } }), lp(-1, -2, 10));
        }
        col.addView(breathRow(d), lp(-1, -2, 10));      // 0.141.0 (DAYLIVE)
        LinearLayout c = card(16);
        LinearLayout h = hrow();
        h.addView(caps("THE LAST 24 HOURS"));
        // was: h.addView(spacer());      // 0.155.0 SCREENS (was)
        // was: h.addView(tv("data to " + ago(day.newestTs) + "  \u00b7  Full graph \u203a", 12, MUT, 400));      // 0.155.0 SCREENS (was)
        h.addView(atEnd(tv("data to " + ago(day.newestTs) + "  \u00b7  Full graph \u203a", 12, MUT, 400)), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        c.addView(h);
        View last24 = new HrChartView(this, day.hrT, day.hrV, n == null ? 0 : n.bedTs, n == null ? 0 : n.endTs, false);
        last24.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openGraph(2); } });
        c.addView(last24, lp(-1, dpi(110), 8));
        TextView hint24 = tv("Tap to open the full graph: pinch to zoom, drag to move, expand to fill the screen.", 11, MUT, 400);
        hint24.setPadding(0, dpi(6), 0, 0);
        c.addView(hint24);
        c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openGraph(2); } });
        expandable("t_h24", c, new Filler() { @Override public void fill(LinearLayout p) { fillH24Panel(p); } });
        col.addView(c, lp(-1, -2, 10));
        return wrap(col);
    }

    // ------------------------------------------------------------------ HEART
    private View heartTab() {
        LinearLayout col = screen();
        HealthModel.Data d = data;
        if (d == null || d.day == null || d.day.newestTs == 0) {
            col.addView(head("Heart", "Heart", null));
            col.addView(tv("No records yet. The strap stores its heart-rate seconds and the app collects them at each history pull, about every 30 minutes while the day logger is on and the strap is in range. Turn the day logger on (Today tab) and the first records arrive within the hour.", 14, MUT, 400), lp(-2, -2, 16));
            return wrap(col);
        }
        TodayModel.Day day = d.day;
        TextView heartHead = tv("Heart", 13, MUT, 400); heartHead.setTag(HEAD_TAG);      // 0.131.0 (ECGBAR): this tab has no head(); the bar goes under its title
        col.addView(heartHead);
        LinearLayout big = hrow();
        big.setGravity(Gravity.BOTTOM);
        TextView num = tv(shownHr(d) > 0 ? String.valueOf(shownHr(d)) : "\u2014", 64, INK, 200);
        num.setTypeface(font(this, 200));
        big.addView(num);
        TextView unit = tv("  " + shownLabel(d), 14, MUT, 400);
        liveNum = num; liveUnit = unit; liveData = d;
        num.setTextColor(UxKit.muted(this, shownGrey(d) ? MUT : INK));      // 0.145.0 DAILY: D1: the Heart tab's latest value grey after 30 s without the pulse lock
        unit.setPadding(0, 0, 0, dpi(8));
        // was: big.addView(unit);      // 0.155.0 SCREENS (was)
        big.addView(unit, new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        // was: big.addView(spacer());      // 0.155.0 SCREENS (was)
        LinearLayout rt = new LinearLayout(this);
        rt.setOrientation(LinearLayout.VERTICAL);
        rt.setGravity(Gravity.END);
        rt.addView(caps("BEAT TO BEAT"));
        String hrv = "\u2014";
        String hrvSrc = "No ECG reading yet";
        for (HealthModel.Reading r : d.readings) if (!"-".equals(r.hrv)) { hrv = r.hrv + " ms"; hrvSrc = "From the " + r.when + " ECG"; break; }
        rt.addView(tv(hrv, 24, INK, 300));
        big.addView(rt);
        col.addView(big, lp(-1, -2, 8));
        col.addView(tv(shownHr(d) > 0 && !Double.isNaN(day.restingHr) ? (shownHr(d) > day.restingHr + 8 ? "Above your lowest 5-minute rate of " : "Close to your lowest 5-minute rate of ") + Math.round(day.restingHr) + ". " + hrvSrc + "." : hrvSrc + ".", 12, MUT, 400), lp(-2, -2, 6));

        try {                                                                  // 0.61.0: the answer first, against the person's own earlier nights
            List<TodayModel.NightStat> an = restNights();
            if (!an.isEmpty()) {
                TodayModel.NightStat lt = an.get(an.size() - 1);
                UxLogic.Range r5 = UxLogic.nightRange(an, an.size() - 1, 1, lt.hrLow5);      // 0.122.0 (B122-R): THE usual (UsualRule)
                String ans = UxLogic.heartAnswer(nightWhen(lt), lt.hrLow5, r5);
                if (ans != null) col.addView(answerLine(ans), lp(-1, -2, 12));
                else if (!Double.isNaN(lt.hrLow5)) col.addView(tv("No comparison yet: your usual range needs " + UxLogic.RANGE_MIN_N + " earlier nights with a heart-rate low, and there " + (r5.n == 1 ? "is " : "are ") + r5.n + ".", 12, MUT, 400), lp(-2, -2, 10));
            }
        } catch (Throwable ignored) { }
        LinearLayout hrc = explainerCard("ABOUT THE HEART RATE", "How it is measured, what the zones mean and when to trust it");
        expandable("h_hr", hrc, new Filler() { @Override public void fill(LinearLayout p) { fillHrNow(p); } });
        col.addView(hrc, lp(-1, -2, 10));
        LinearLayout c = card(16);
        LinearLayout h = hrow();
        h.addView(caps("TODAY \u00b7 LAST 24 HOURS"));
        // was: h.addView(spacer());      // 0.155.0 SCREENS (was)
        // was: h.addView(tv(d.hr24Max > 0 ? d.hr24Min + " low \u00b7 " + Math.round(d.hr24Mean) + " avg \u00b7 " + d.hr24Max + " high" : "", 12, MUT, 400));      // 0.147.0 FIXS4 (was)
        // was: h.addView(tv(d.hr24Max > 0 ? d.hr24Min + " low \u00b7 " + Math.round(d.hr24Mean) + " avg \u00b7 " + d.hr24Max + " high" + (d.hr24LeftOutS > 0 ? " \u00b7 " + HealthModel.leftOutNote(d.hr24LeftOutS) : "") : d.hr24LeftOutS > 0 ? HealthModel.allLeftOut(d.hr24LeftOutS) : "", 12, MUT, 400));      // 0.147.0 FIXS4 (FINAL NIT-8: the dash with the note when every second is an estimate)      // 0.155.0 SCREENS (was)
        c.addView(h);
        c.addView(tv(d.hr24Max > 0 ? d.hr24Min + " low \u00b7 " + Math.round(d.hr24Mean) + " avg \u00b7 " + d.hr24Max + " high" + (d.hr24LeftOutS > 0 ? " \u00b7 " + HealthModel.leftOutNote(d.hr24LeftOutS) : "") : d.hr24LeftOutS > 0 ? HealthModel.allLeftOut(d.hr24LeftOutS) : "", 12, MUT, 400), lp(-1, -2, 2));      // 0.155.0 SCREENS: its own line
        View chartView = new HrChartView(this, day.hrT, day.hrV, day.night == null ? 0 : day.night.bedTs, day.night == null ? 0 : day.night.endTs, true);
        chartView.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openGraph(2); } });
        c.addView(chartView, lp(-1, dpi(170), 8));
        LinearLayout chipsRow = hrow();
        for (int ri = 0; ri < HeartGraph.RANGE_LABEL.length; ri++) {
            final int rIdx = ri;
            TextView chp = HeartGraph.pill(this, HeartGraph.RANGE_LABEL[ri], 0x1AFFFFFF, INK); chp.setMinHeight(dpi(48)); asButton(chp);
            chp.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openGraph(rIdx); } });
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2);
            cl.rightMargin = dpi(8);
            chipsRow.addView(chp, cl);
        }
        // was: chipsRow.addView(spacer());      // 0.155.0 SCREENS (was)
        // was: chipsRow.addView(tv("Full graph \u203a", 12, BLUE, 400));      // 0.155.0 SCREENS (was)
        c.addView(chipsRow, lp(-1, -2, 10));
        c.addView(atEnd(tv("Full graph \u203a", 12, BLUE, 400)), lp(-1, -2, 6));      // 0.155.0 SCREENS
        expandable("h_chart", c, new Filler() { @Override public void fill(LinearLayout p) { fillH24Panel(p); } });
        col.addView(c, lp(-1, -2, 14));

        LinearLayout z = card(16);
        z.addView(caps("WHERE THE TIME WAS SPENT"));
        // was: z.addView(new ZoneBarView(this, d.zoneSec), lp(-1, dpi(10), 12));      // 0.147.0 FINALZONE (was)
        z.addView(zoneBar147(d), lp(-1, dpi(10), 12));      // 0.147.0 FINALZONE: the trusted zones, then the left-out time as its own grey band
        int mh = maxHr();
        String[] nm = {"Resting", "Easy", "Steady", "Hard", "All out"};
        int[] colz = {0xFF6A73F2, 0xFF4CB4FF, 0xFF2EE0B8, 0xFFF2B35B, 0xFFFF6B6B};
        int[] ze = HealthModel.zoneEdges(mh);
        int[] edge = {0, ze[0], ze[1], ze[2], ze[3]};
        for (int i = 0; i < 5; i++) {
            if (i > 2 && d.zoneSec[i] == 0 && i == 4) continue;
            LinearLayout r = hrow();
            View dot = new View(this);
            android.graphics.drawable.GradientDrawable dg = new android.graphics.drawable.GradientDrawable();
            dg.setColor(colz[i]); dg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            dot.setBackground(dg);
            r.addView(dot, new LinearLayout.LayoutParams(dpi(8), dpi(8)));
            TextView a = tv("  " + nm[i], 13, INK, 400);
            r.addView(a, new LinearLayout.LayoutParams(dpi(96), -2));
            // was: r.addView(tv(i == 0 ? "under " + edge[1] : edge[i] + (i < 4 ? " to " + edge[i + 1] : " and over"), 12, MUT, 400));      // 0.155.0 SCREENS (was)
            r.addView(tv(i == 0 ? "under " + edge[1] : edge[i] + (i < 4 ? " to " + edge[i + 1] : " and over"), 12, MUT, 400), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
            // was: r.addView(spacer());      // 0.155.0 SCREENS (was)
            r.addView(tv(d.zoneSec[i] == 0 ? "\u2014" : HealthModel.hm(d.zoneSec[i] / 3600.0), 13, INK, 600));
            z.addView(r, lp(-1, dpi(26), i == 0 ? 10 : 0));
        }
        // 0.147.0 FINALZONE begin
        estBand147(z, d);
        // 0.147.0 FINALZONE end
        expandable("h_zones", z, new Filler() { @Override public void fill(LinearLayout p) { fillZonesPanel(p); } });
        col.addView(z, lp(-1, -2, 12));

        LinearLayout bb = card(16);
        LinearLayout bh = hrow();
        bh.addView(caps("BEAT TO BEAT"));
        // was: bh.addView(spacer());      // 0.155.0 SCREENS (was)
        double lastOpt = Double.NaN;
        // was: for (TodayModel.NightStat ns : d.nights) if (!Double.isNaN(ns.rmssd)) lastOpt = ns.rmssd;      // 0.155.0 NIGHTAGE (was)
        lastOpt = opt155(d.nights);      // the newest night itself: an older night's value was shown as last night's      // 0.155.0 NIGHTAGE
        // was: bh.addView(tv(Double.isNaN(lastOpt) ? "" : "last night " + Math.round(lastOpt) + " ms, optical", 12, MUT, 400));      // 0.155.0 SCREENS (was)
        bh.addView(atEnd(tv(Double.isNaN(lastOpt) ? "" : "last night " + Math.round(lastOpt) + " ms, optical", 12, MUT, 400)), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        bb.addView(bh);
        LinearLayout two = hrow();
        LinearLayout lcol = new LinearLayout(this);
        lcol.setOrientation(LinearLayout.VERTICAL);
        lcol.addView(caps("FROM THE ECG"));
        lcol.addView(tv(hrv, 26, INK, 300));
        lcol.addView(tv(hrvSrc, 11, MUT, 400));
        two.addView(lcol, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout rcol = new LinearLayout(this);
        rcol.setOrientation(LinearLayout.VERTICAL);
        rcol.addView(caps("FROM THE WRIST (OPTICAL)"));
        rcol.addView(tv(Double.isNaN(lastOpt) ? "\u2014" : Math.round(lastOpt) + " ms", 26, INK, 300));
        rcol.addView(tv("overnight RMSSD; runs about 1.8 times the chest strap's", 11, MUT, 400));
        two.addView(rcol, new LinearLayout.LayoutParams(0, -2, 1f));
        bb.addView(two, lp(-1, -2, 10));
        int withRm = 0;
        for (TodayModel.NightStat ns : d.nights) if (!Double.isNaN(ns.rmssd)) withRm++;
        if (withRm >= 2) bb.addView(new NightsLineView(this, d.nights, true), lp(-1, dpi(90), 10));
        expandable("h_b2b", bb, new Filler() { @Override public void fill(LinearLayout p) { fillB2BPanel(p); } });
        col.addView(bb, lp(-1, -2, 12));

        LinearLayout rd = card(16);
        rd.addView(tv("A reading, now", 16, INK, 600));
        TextView t = tv("About three minutes with two fingers on the clasp. An ECG reading gives beat-to-beat figures you can set beside the overnight ones.", 12.5f, MUT, 400);
        t.setLineSpacing(0, 1.2f);
        t.setPadding(0, dpi(6), 0, 0);
        rd.addView(t);
        rd.addView(pillButton("Start an ECG reading", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { startEcg(); } }), lp(-1, dpi(42), 12));
        expandable("h_read", rd, new Filler() { @Override public void fill(LinearLayout p) { fillEcgPanel(p); } });
        col.addView(rd, lp(-1, -2, 12));

        // heart over time
        LinearLayout ov = card(16);
        LinearLayout oh = hrow();
        oh.addView(caps("HEART OVER TIME"));
        // was: oh.addView(spacer());      // 0.155.0 SCREENS (was)
        int nn = d.nights.size();
        // was: oh.addView(tv(nn + (nn == 1 ? " night" : " nights") + " logged", 12, nn >= 14 ? MUT : GOLD, 400));      // 0.155.0 SCREENS (was)
        oh.addView(atEnd(tv(nn + (nn == 1 ? " night" : " nights") + " logged", 12, nn >= 14 ? MUT : GOLD, 400)), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        ov.addView(oh);
        if (nn >= 2) ov.addView(new NightsLineView(this, d.nights, false), lp(-1, dpi(110), 10));
        TextView note = tv(nn >= 2 ? "Lowest five-minute heart rate each night. Optical HRV is in the Rest tab." : "The line draws itself from the second night on. Last night's lowest five-minute heart rate was " + (Double.isNaN(day.restingHr) ? "\u2014" : String.valueOf(Math.round(day.restingHr))) + ".", 12, MUT, 400);
        note.setPadding(0, dpi(8), 0, 0);
        ov.addView(note);
        expandable("h_over", ov, new Filler() { @Override public void fill(LinearLayout p) { fillOverTimePanel(p); } });
        col.addView(ov, lp(-1, -2, 12));
        return wrap(col);
    }

    /** Lowest five-minute heart rate per logged night, newest on the right. */
    static final class NightsLineView extends View {
        private final List<TodayModel.NightStat> nights;
        private final boolean rm;
        NightsLineView(Context c, List<TodayModel.NightStat> nights, boolean rmssd) { super(c); this.nights = nights; this.rm = rmssd; }
        private double val(TodayModel.NightStat s) { return rm ? s.rmssd : s.hrLow5; }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            List<TodayModel.NightStat> use = new ArrayList<>();
            for (TodayModel.NightStat s : nights) if (!Double.isNaN(val(s))) use.add(s);
            if (use.size() > 14) use = use.subList(use.size() - 14, use.size());
            if (use.size() < 2) return;
            float w = getWidth(), h = getHeight() - dp(c, 14);
            double lo = 1e9, hi = -1e9;
            for (TodayModel.NightStat s : use) { lo = Math.min(lo, val(s)); hi = Math.max(hi, val(s)); }
            lo = Math.floor(lo - 2); hi = Math.ceil(hi + 2);
            if (hi - lo < 8) { hi = lo + 8; }
            List<float[]> pts = new ArrayList<>();
            for (int i = 0; i < use.size(); i++) pts.add(new float[] {dp(c, 8) + (w - dp(c, 16)) * i / (use.size() - 1f), (float) (h * (1 - (val(use.get(i)) - lo) / (hi - lo)))});
            Paint g = new Paint(Paint.ANTI_ALIAS_FLAG);
            g.setColor(0x12FFFFFF); g.setStrokeWidth(dp(c, 1));
            for (int k = 0; k < 4; k++) cv.drawLine(0, h * k / 3f, w, h * k / 3f, g);
            Paint ln = new Paint(Paint.ANTI_ALIAS_FLAG);
            ln.setStyle(Paint.Style.STROKE); ln.setStrokeWidth(dp(c, 2.2f)); ln.setStrokeCap(Paint.Cap.ROUND);
            ln.setShader(new LinearGradient(0, 0, w, 0, 0xFFFF7A93, 0xFFFFC36B, Shader.TileMode.CLAMP));
            cv.drawPath(smooth(pts), ln);
            for (float[] p : pts) { cv.drawCircle(p[0], p[1], dp(c, 5), paint(0x40FF7A93)); cv.drawCircle(p[0], p[1], dp(c, 2.6f), paint(0xFFFFFFFF)); }
            Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
            tx.setColor(MUT); tx.setTextSize(dp(c, 10)); tx.setTypeface(font(c, 400));
            SimpleDateFormat f = new SimpleDateFormat("d MMM", Locale.UK);
            tx.setTextAlign(Paint.Align.LEFT);
            cv.drawText(f.format(new Date(use.get(0).bed * 1000L)), 0, getHeight() - dp(c, 2), tx);
            tx.setTextAlign(Paint.Align.RIGHT);
            cv.drawText(f.format(new Date(use.get(use.size() - 1).bed * 1000L)), w, getHeight() - dp(c, 2), tx);
        }
    }

    // ------------------------------------------------------------------ alarms (0.43.6)
    /** One small row on the Today page; everything is set inside the sheet it opens. The alarm buzzes the MG, not the phone. */
    private View alarmCard() {
        LinearLayout c = card(12);
        LinearLayout r = hrow();
        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
        left.addView(tv("Alarms", 14, INK, 600));
        ReminderTime.Cfg g = EcgReminder.load(this);
        String sub;
        if (!g.on) sub = "Off. Set a morning and an evening buzz for your MG.";
        else {
            long[] nx = ReminderTime.next(System.currentTimeMillis(), java.util.TimeZone.getDefault(), g);
            sub = nx == null ? "On" : "Next: " + new java.text.SimpleDateFormat("EEE HH:mm", Locale.UK).format(new java.util.Date(nx[0])) + "  \u00b7  buzzes your MG";
        }
        left.addView(tv(sub, 11, MUT, 400), lp(-2, -2, 2));
        r.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView btn = HeartGraph.pill(this, "Set", 0x1A2FA8F0, BLUE); btn.setMinHeight(dpi(48)); asButton(btn);
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-2, -2); bp.leftMargin = dpi(10); r.addView(btn, bp);
        c.addView(r);
        View.OnClickListener open = new View.OnClickListener() { @Override public void onClick(View v) { openAlarmSheet(); } };
        c.setOnClickListener(open); btn.setOnClickListener(open);
        return c;
    }

    private android.app.Dialog alarmDlg;

    private void openAlarmSheet() {
        try {
            final LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
            fillAlarmSheet(box);
            final android.app.Dialog d = new android.app.Dialog(this);
            alarmDlg = d;
            d.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
            LinearLayout outer = card(18); outer.setBackground(glass(this, 26));
            LinearLayout hd = hrow();
            hd.addView(tv("Alarms", 22, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView done = tv("Done", 15, BLUE, 600); done.setPadding(dpi(12), dpi(8), dpi(4), dpi(8));
            done.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { d.dismiss(); } });
            hd.addView(done);
            outer.addView(hd);
            ScrollView sv = new ScrollView(this); sv.setVerticalScrollBarEnabled(false); sv.addView(box, new ViewGroup.LayoutParams(-1, -2));
            outer.addView(sv, lp(-1, -2, 8));
            d.setContentView(outer);
            d.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() { @Override public void onDismiss(android.content.DialogInterface x) { alarmDlg = null; try { refreshAlarmCardSoon(); } catch (Throwable ignored) { } } });
            android.view.Window w = d.getWindow();
            if (w != null) { w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0)); w.setLayout(-1, -2); w.setGravity(Gravity.BOTTOM); }
            d.show();
        } catch (Throwable t) { android.widget.Toast.makeText(this, UxKit.research(this) ? "Could not open the alarms: " + t.getMessage() : "The alarms could not open; the rest works.", android.widget.Toast.LENGTH_LONG).show(); }
    }

    /** The Today page is rebuilt so the small row shows the new next alarm. */
    private void refreshAlarmCardSoon() { try { if (tab == 0) renderKeepScroll(); } catch (Throwable ignored) { } }      // 0.122.0 (B122S): Today keeps its place when the alarm dialog closes

    private void fillAlarmSheet(final LinearLayout box) {
        box.removeAllViews();
        final ReminderTime.Cfg g = EcgReminder.load(this);
        box.addView(caps("MONDAY TO FRIDAY"), lp(-2, -2, 14));
        alarmRow(box, g, "Morning", 0); alarmRow(box, g, "Evening", 1);
        box.addView(caps("SATURDAY AND SUNDAY"), lp(-2, -2, 18));
        alarmRow(box, g, "Morning", 2); alarmRow(box, g, "Evening", 3);
        box.addView(caps("THE BUZZ"), lp(-2, -2, 18));
        final android.content.SharedPreferences ep = getSharedPreferences("ecg_reminder", MODE_PRIVATE);
        switchRow(box, "Buzz the MG", ep.getBoolean("buzz_mg", true), "buzz_mg", ep, true);
        LinearLayout lr = hrow(); lr.setPadding(0, dpi(12), 0, dpi(2));
        LinearLayout lleft = new LinearLayout(this); lleft.setOrientation(LinearLayout.VERTICAL);
        lleft.addView(tv("Keep buzzing for up to", 14, INK, 400)); lleft.addView(tv("It stops when you double-tap the MG", 11, MUT, 400), lp(-2, -2, 2));
        lr.addView(lleft, new LinearLayout.LayoutParams(0, -2, 1f));
        int mins = ep.getInt("buzz_max_min", 5);
        TextView lv = HeartGraph.pill(this, mins + " min  \u25be", 0x0DFFFFFF, INK); lv.setMinHeight(dpi(48)); asButton(lv);
        lv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Keep buzzing for up to").setItems(new String[] { "1 min", "3 min", "5 min", "10 min" }, new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface dd, int w) {
                ep.edit().putInt("buzz_max_min", w == 0 ? 1 : w == 1 ? 3 : w == 2 ? 5 : 10).apply(); fillAlarmSheet(box); } }).show(); } });
        lr.addView(lv); box.addView(lr);
        switchRow(box, "Also buzz this phone", ep.getBoolean("buzz_phone", false), "buzz_phone", ep, false);
        {                                                                              // 0.88.0: the strap-held alarm (experimental)
            final boolean son = EcgReminder.strapAlarmOn(this);
            LinearLayout sr = hrow(); sr.setPadding(0, dpi(12), 0, dpi(2));
            LinearLayout sl = new LinearLayout(this); sl.setOrientation(LinearLayout.VERTICAL);
            sl.addView(tv("Strap keeps the alarm itself", 14, INK, 400)); TextView ss = tv("Buzzes with no phone near. " + EcgReminder.strapAlarmStatus(this), 11, MUT, 400); ss.setLineSpacing(0, 1.2f); sl.addView(ss, lp(-2, -2, 2));
            sr.addView(sl, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView sv = HeartGraph.pill(this, son ? "On  \u25be" : "Off  \u25be", 0x0DFFFFFF, INK); sv.setMinHeight(dpi(48)); asButton(sv);
            sv.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                ep.edit().putBoolean("strap_alarm", !son).apply(); EcgReminder.armStrap(getApplicationContext()); fillAlarmSheet(box); } });
            sr.addView(sv); box.addView(sr);
        }
        boolean linked = MainActivity.linkRunning();
        TextView lk = tv("MG link: " + (linked ? "connected" : "not connected now. At alarm time the app reconnects first (up to 30 s)."), 11, linked ? GREEN : MUT, 400);
        lk.setPadding(0, dpi(10), 0, 0); box.addView(lk);
        TextView t1 = tv("\u25b8  Test the MG buzz", 13, BLUE, 600); t1.setPadding(0, dpi(14), 0, dpi(2));
        t1.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { testMgBuzz(); } });
        box.addView(t1);
        TextView t2 = tv("\u25b8  Send a test alarm now", 13, BLUE, 600); t2.setPadding(0, dpi(10), 0, dpi(2));
        t2.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { askNotify(); EcgReminder.post(getApplicationContext(), true); } });
        box.addView(t2);
        long[] nx = ReminderTime.next(System.currentTimeMillis(), java.util.TimeZone.getDefault(), EcgReminder.load(this));
        TextView note = tv((nx == null ? "No alarm is on." : "Next: " + new java.text.SimpleDateFormat("EEE d MMM HH:mm", Locale.UK).format(new java.util.Date(nx[0])) + ".") + " An alarm always goes off at its time. Double-tap the MG to stop the buzz, or use Stop buzz or Snooze 30 min in the note.", 11, MUT, 400);
        note.setLineSpacing(0, 1.2f); note.setPadding(0, dpi(14), 0, 0); box.addView(note);
        if (!EcgReminder.exactOk(this)) {
            TextView ex = tv("Exact times need \"Alarms & reminders\" allowed for this app: tap here.", 11, GOLD, 400); ex.setPadding(0, dpi(8), 0, 0);
            ex.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { try { startActivity(new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:" + getPackageName()))); } catch (Throwable ignored) { } } });
            box.addView(ex);
        }
    }

    private void alarmRow(final LinearLayout box, ReminderTime.Cfg g, String label, final int slot) {
        final int m = g.t[slot]; final boolean on = m >= 0; final int def = new ReminderTime.Cfg().t[slot];
        LinearLayout r = hrow(); r.setPadding(0, dpi(10), 0, dpi(2));
        r.addView(tv(label, 14, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView time = tv(ReminderTime.hhmm(on ? m : def), 26, on ? INK : MUT, 300);
        time.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            int cur = on ? m : def;
            new android.app.TimePickerDialog(HealthActivity.this, new android.app.TimePickerDialog.OnTimeSetListener() { @Override public void onTimeSet(android.widget.TimePicker tp, int hh, int mm) {
                EcgReminder.setSlot(HealthActivity.this, slot, hh * 60 + mm); askNotify(); fillAlarmSheet(box); } }, cur / 60, cur % 60, true).show(); } });
        r.addView(time);
        TextView sw = HeartGraph.pill(this, on ? "On" : "Off", on ? 0x1A2EE6A8 : 0x0DFFFFFF, on ? 0xFF2EE6A8 : MUT); sw.setMinHeight(dpi(48)); asButton(sw);
        sw.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { EcgReminder.setSlot(HealthActivity.this, slot, on ? -1 : def); if (!on) askNotify(); fillAlarmSheet(box); } });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2); sp.leftMargin = dpi(12); r.addView(sw, sp);
        box.addView(r);
    }

    private void switchRow(final LinearLayout box, String label, final boolean on, final String key, final android.content.SharedPreferences ep, final boolean dflt) {
        LinearLayout r = hrow(); r.setPadding(0, dpi(12), 0, dpi(2));
        r.addView(tv(label, 14, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        TextView sw = HeartGraph.pill(this, on ? "On" : "Off", on ? 0x1A2EE6A8 : 0x0DFFFFFF, on ? 0xFF2EE6A8 : MUT); sw.setMinHeight(dpi(48)); asButton(sw);
        sw.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ep.edit().putBoolean(key, !on).apply(); fillAlarmSheet(box); } });
        r.addView(sw); box.addView(r);
    }

    /** Sends one short buzz to the MG (byte-verified command, OpenStrap) and asks whether it buzzed. */
    private void testMgBuzz() {
        if (!MainActivity.buzzStrap(1)) { android.widget.Toast.makeText(this, "The MG is not connected now. Press Sync now on the Today page, wait a few seconds and try again.", android.widget.Toast.LENGTH_LONG).show(); return; }
        android.widget.Toast.makeText(this, "Buzz sent. Watch your MG.", android.widget.Toast.LENGTH_SHORT).show();
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { @Override public void run() {
            // was: if (isFinishing()) return;      // 0.155.0 LATEDIALOG (was)
            if (isFinishing() || isDestroyed()) return;      // 0.155.0 LATEDIALOG
            new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Did your MG buzz?")
                .setPositiveButton("Yes", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { android.widget.Toast.makeText(HealthActivity.this, "Good. The alarms use this buzz.", android.widget.Toast.LENGTH_LONG).show(); } })
                .setNegativeButton("No", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) { android.widget.Toast.makeText(HealthActivity.this, "No buzz. Export the data and send it to me: the strap's reply is in the log.", android.widget.Toast.LENGTH_LONG).show(); } })
                .show();
        } }, 3000L);
    }

    private void askNotify() { if (android.os.Build.VERSION.SDK_INT >= 33) { try { requestPermissions(new String[] { "android.permission.POST_NOTIFICATIONS" }, 4108); } catch (Throwable ignored) { } } }

    // ------------------------------------------------------------------ ECG
    // 0.43.5 (6 Nov 2026): tidied in the style of the Today page. No count of readings any more (it said "90 readings"); one Start button, the latest reading as the status card with Send and the three rings, This week, the readings by day, and every tool under one "More tools" link.
    private View ecgTab() {
        LinearLayout col = screen();
        HealthModel.Data d = data;
        int n = d == null ? 0 : d.readings.size();
        col.addView(head("ECG", n == 0 ? "Take your first reading" : "Your heart, beat by beat", null));      // 0.97.0: board 17
        try { View bl = H10Row.build(this); if (bl != null) col.addView(bl, lp(-1, -2, 14)); } catch (Throwable ignored) { }      // 0.153.0 BELT: the belt first, then the reading
        col.addView(startEcgButton(), lp(-1, Math.max(dpi(54), tapMin()), 16));      // 0.117.0 (F5): Start first, also when there are readings
        try { View lc = LeadPage.card(this, null); if (lc != null) col.addView(lc, lp(-1, -2, 14)); } catch (Throwable ignored) { }      // 0.123.0 (LEADUX): the Lead runs card (hidden in copy A when no other copy is installed)
        final boolean resE = UxKit.research(this);
        try {                                                                  // 0.61.0: the answer first
            long nowMs = System.currentTimeMillis(); int n7 = 0, ab = 0;
            if (d != null) for (HealthModel.Reading rr : d.readings) {
                if (rr.timeMs < nowMs - 7L * 86400000L) continue;
                n7++;
                String gg = rr.grade == null ? "-" : rr.grade.toUpperCase(Locale.UK);
                if (gg.startsWith("A") || gg.startsWith("B")) ab++;
            }
            if (n > 0) {
                HealthModel.Reading l0 = d.readings.get(0);
                int hr0 = 0; try { hr0 = Integer.parseInt(l0.hr.trim()); } catch (Throwable ignored) { }
                String g0 = l0.grade == null ? "-" : l0.grade.toUpperCase(Locale.UK);
                col.addView(answerLine(UxLogic.ecgAnswer(n7, ab, l0.when, hr0, g0.length() > 0 ? g0.charAt(0) : ' ')), lp(-1, -2, 12));
            }
        } catch (Throwable ignored) { }
        if (n == 0) col.addView(tv("Two fingers on the clasp, forearm on a table. A free reading runs about two and a half minutes: enough for a rhythm check.", 14, INK, 400), lp(-2, -2, 14));
        try { View lv = n > 0 && d.readings.get(0).file != null ? LightGate.button(this, d, "ecg") : null; if (lv != null) col.addView(lv, lp(-1, dpi(48), 4)); } catch (Throwable ignored) { }      // 0.151.0 LIGHT: the newest reading
        try { if (n > 0 && d.readings.get(0).file != null) ecgBoardBlock(col, d.readings.get(0)); } catch (Throwable ignored) { }      // 0.97.0: board 17 (the three small rings of heart rate, HRV and grade are the tiles now)
        try {                                                              // the latest reading: the status card with Send, (0.97.0: the three rings are the tiles of the board above it)
            if (n > 0 && d.readings.get(0).file != null) {
                final HealthModel.Reading r0 = d.readings.get(0);
                LinearLayout sc = card(12); LinearLayout row = hrow();
                LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
                left.addView(tv("Latest reading  \u00b7  " + r0.when, 14, INK, 600));
                StringBuilder sub = new StringBuilder();
                if (!"-".equals(r0.hr)) sub.append("HR ").append(r0.hr).append(" bpm");
                if (!"-".equals(r0.hrv)) sub.append(sub.length() > 0 ? " \u00b7 " : "").append("HRV ").append(r0.hrv).append(" ms");
                // was: if (!"-".equals(r0.rhythm)) sub.append(sub.length() > 0 ? " \u00b7 " : "").append(r0.rhythm);      // 0.151.0 SAFELINE (was)
                if (!"-".equals(r0.rhythm)) sub.append(sub.length() > 0 ? " \u00b7 " : "").append(SafeWords151.row(r0.rhythm));      // 0.151.0 SAFELINE
                left.addView(tv(sub.length() == 0 ? "Tap to open the report" : sub.toString(), 11, MUT, 400), lp(-2, -2, 2));
                row.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView share = HeartGraph.pill(this, "Share PDF", 0x1A2FA8F0, BLUE);      // 0.117.0 (F5): the one-page PDF to any app, one tap
                share.setMinHeight(dpi(48)); share.setGravity(Gravity.CENTER); asButton(share);
                share.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ReadingPdf.make(HealthActivity.this, r0.file, true); } });
                LinearLayout.LayoutParams shp = new LinearLayout.LayoutParams(-2, -2); shp.leftMargin = dpi(10); row.addView(share, shp);
                if (resE) {      // Send data (zip): Research mode only
                    TextView send = HeartGraph.pill(this, "Send", 0x1A2EE6A8, 0xFF2EE6A8);
                    send.setMinHeight(dpi(48)); send.setGravity(Gravity.CENTER); asButton(send);
                    SendFlow.attach(this, send, ProReportMaker.unixOf(r0.file), r0.file);
                    LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2); sp.leftMargin = dpi(8); row.addView(send, sp);
                }
                sc.addView(row);
                sc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openReport(r0.file); } });
                col.addView(sc, lp(-1, -2, 14));
            }
        } catch (Throwable ignored) { }
        try { View uc = ecgUsualCard(false); if (uc != null) col.addView(uc, lp(-1, -2, 12)); } catch (Throwable ignored) { }      // 0.92.0
        try {                                                              // this week and the streak
            long[] st = new long[n]; for (int i = 0; i < n; i++) st[i] = d.readings.get(i).timeMs / 1000L;
            EcgStreak.Out so = EcgStreak.compute(st, System.currentTimeMillis(), java.util.TimeZone.getDefault());
            col.addView(rowCard("This week", EcgStreak.strip(so) + "\n" + EcgStreak.summary(so) + "\nTap for how this is worked out.", new View.OnClickListener() { @Override public void onClick(View v) {
                new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("This week and the streak").setMessage(Explain.asText(Explain.streakCard())).setPositiveButton("OK", null).show(); } }), lp(-1, -2, 12));
        } catch (Throwable ignored) { }
        long lastEnd = NewLookActivity.lastReadingEndMs;                   // a reading just ended: the report is being made
        if (lastEnd > 0 && System.currentTimeMillis() - lastEnd < 6 * 60000L && (n == 0 || d.readings.get(0).timeMs < lastEnd - 300000L)) {
            col.addView(rowCard("Preparing your report\u2026", "This list fills in by itself.", null), lp(-1, -2, 12));
        }
        // ---- 0.123.0 (READUX) begin: the readings by day (0.27.0, folded days) are now the Readings page (ReadingsActivity: shelves, time x tag grid, search, chips, every action);
        //      one card here opens it. readingCard, openDays and closedDays stay for now (unused).
        if (n > 0) {
            try {
                col.addView(rowCard("All readings  \u203a", ReadingsActivity.entryLine(d.readings), new View.OnClickListener() { @Override public void onClick(View v) {
                    startActivity(new Intent(HealthActivity.this, ReadingsActivity.class)); } }), lp(-1, -2, 12));
            } catch (Throwable ignored) { }
        }
        // ---- 0.123.0 (READUX) end
        // every tool under one link
        LinearLayout tc = card(16);
        tc.addView(caps("TOOLS"));
        tc.addView(tv("Reminders, the professional PDF, the readings table, export and the strap's stored data", 12, MUT, 400), lp(-2, -2, 6));
        final HealthModel.Data dd = d;
        expandable("e_tools", tc, new Filler() { @Override public void fill(LinearLayout p) {
            p.addView(pillButton("Reminders: set the times for work days and days off", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { EcgReminder.showDialog(HealthActivity.this); } }), lp(-1, dpi(48), 10));
            if (dd != null && !dd.readings.isEmpty() && dd.readings.get(0).file != null) {
                final java.io.File newest = dd.readings.get(0).file;
                p.addView(pillButton("Professional PDF of the newest reading", 0x1A2EE6A8, 0xFF2EE6A8, new View.OnClickListener() { @Override public void onClick(View v) { ProReportMaker.make(HealthActivity.this, newest); } }), lp(-1, dpi(48), 8));
            }
            p.addView(pillButton("Readings table: R, T, QTc and context", 0x1A2FA8F0, BLUE, new View.OnClickListener() { @Override public void onClick(View v) { if (data != null) ReadingsTable.show(HealthActivity.this, data); } }), lp(-1, dpi(48), 8));
            if (resE) p.addView(pillButton("Save the analysis code (Python and Java) to Downloads", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { ProReportMaker.saveCode(HealthActivity.this); } }), lp(-1, dpi(48), 8));
            if (resE) p.addView(pillButton("Recover readings from the strap's stored data", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { StoredReading.show(HealthActivity.this); } }), lp(-1, dpi(48), 8));
            if (resE) p.addView(pillButton("Blood pressure research capture", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { BpCapture.show(HealthActivity.this); } }), lp(-1, dpi(48), 8));
            if (resE) p.addView(pillButton("12-lead session: three straps", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, TwelveLeadActivity.class)); } }), lp(-1, dpi(48), 8));      // 0.98.0
            if (resE) p.addView(pillButton("Read strap settings (read-only)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                if (!MainActivity.requestDeviceSettings()) { android.widget.Toast.makeText(HealthActivity.this, "The strap is not connected.", android.widget.Toast.LENGTH_SHORT).show(); return; }
                android.widget.Toast.makeText(HealthActivity.this, "Reading 8 strap settings (about 6 s)...", android.widget.Toast.LENGTH_SHORT).show();
                new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(new Runnable() { @Override public void run() {
                    // was: if (isFinishing()) return;      // 0.155.0 LATEDIALOG (was)
                    if (isFinishing() || isDestroyed()) return;      // 0.155.0 LATEDIALOG
                    new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Strap settings").setMessage(MainActivity.deviceSettingsText()).setPositiveButton("OK", null).show();
                } }, 6500L);
            } }), lp(-1, dpi(48), 8));
            p.addView(pillButton("Export ECG data for analysis", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { EcgExport.ask(HealthActivity.this); } }), lp(-1, dpi(48), 8));
            LinearLayout mc = explainerCard("HOW THE REPORT IS MADE AND CHECKED", "Method, agreement with the Python reference, and the database tests");
            expandable("e_method", mc, new Filler() { @Override public void fill(LinearLayout q) { rows(q, Explain.reportMethod()); } });
            p.addView(mc, lp(-1, -2, 12));
            LinearLayout egt = explainerCard("HOW TO GET A STRONG READING", "What the grades mean, finger placement, what the QRS height tells you");
            expandable("e_ecg", egt, new Filler() { @Override public void fill(LinearLayout q) { fillEcgPanel(q); } });
            p.addView(egt, lp(-1, -2, 10));
        } }, "More tools");
        col.addView(tc, lp(-1, -2, 16));
        col.addView(tv("Research only: not a diagnosis. Reports show how reliable each measurement was.", 11, MUT, 400), lp(-2, -2, 16));
        return wrap(col);
    }


    // ------------------------------------------------------------------ 0.97.0: the ECG pieces of mockup boards 16 to 19 (EcgBoard has the views and the data)
    /** 0.98.0: the BLOOD PRESSURE card (boards 16 and 19). A cuff LOG: the last reading, the median of one sitting, the last seven as two thin lines; nothing is estimated from the strap and no colour or word judges a value. After a saved ECG with no cuff reading near it, it asks for one. */
    private View bpCard() { LinearLayout c = card(16); fillBp(c); return c; }

    private static long midnightOf(long ms) {
        java.util.Calendar cal = java.util.Calendar.getInstance(); cal.setTimeInMillis(ms);
        cal.set(java.util.Calendar.HOUR_OF_DAY, 0); cal.set(java.util.Calendar.MINUTE, 0); cal.set(java.util.Calendar.SECOND, 0); cal.set(java.util.Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private void fillBp(final LinearLayout c) {
        c.removeAllViews();
        final long now = System.currentTimeMillis();
        final java.util.List<BpCapture.Cap> bp = BpCapture.load(getExternalFilesDir(null));
        final Runnable again = new Runnable() { @Override public void run() { try { fillBp(c); } catch (Throwable ignored) { } } };
        LinearLayout top = hrow(); top.addView(caps("BLOOD PRESSURE")); top.addView(spacer()); c.addView(top);
        if (bp.isEmpty()) {
            c.addView(tv("No cuff reading yet", 20, INK, 300), lp(-2, -2, 10));
            c.addView(tv("Type in what your cuff shows. Seated, after 5 minutes' rest, three readings a minute apart.", 13, MUT, 400), lp(-2, -2, 8));
        } else {
            BpCapture.Cap last = bp.get(bp.size() - 1);
            LinearLayout row = hrow(); row.setGravity(Gravity.BOTTOM);
            row.addView(tv(last.sys + "/" + last.dia, 40, INK, 200));
            TextView u = tv("mmHg", 14, MUT, 400); u.setPadding(dpi(6), 0, 0, dpi(8)); row.addView(u);
            c.addView(row, lp(-2, -2, 8));
            int dayDiff = (int) Math.round((midnightOf(now) - midnightOf(last.ms)) / 86400000.0);
            String hhmm = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.UK).format(new java.util.Date(last.ms));
            String dm = new java.text.SimpleDateFormat("d MMM", java.util.Locale.UK).format(new java.util.Date(last.ms));
            c.addView(tv(BpLog.when(last.ms, now, hhmm, dayDiff, dm) + (last.pulse > 0 ? "  \u00b7  pulse " + last.pulse : ""), 13, MUT, 400), lp(-2, -2, 2));
            BpLog.Sitting st = BpLog.sitting(bp);
            if (st.n >= 2) c.addView(tv("Median of " + st.n + " readings in one sitting: " + BpLog.pair(st.sys, st.dia), 13.5f, INK, 600), lp(-2, -2, 8));
            if (BpLog.noneSince(bp, midnightOf(now))) c.addView(tv("No cuff reading yet today. Seated after 5 minutes\u2019 rest; it takes about a minute.", 12.5f, GOLD, 400), lp(-2, -2, 8));      // 0.99.0
            if (bp.size() >= 2) {
                c.addView(new BpLog.SparkView(this, BpLog.lastSys(bp, 7), BpLog.lastDia(bp, 7)), lp(-1, dpi(72), 10));
                c.addView(tv("Last " + Math.min(7, bp.size()) + " cuff readings, top and bottom number", 11.5f, MUT, 400), lp(-2, -2, 2));
            }
        }
        HealthModel.Data d = data;
        final HealthModel.Reading r0 = d != null && d.readings != null && !d.readings.isEmpty() ? d.readings.get(0) : null;
        if (r0 != null && BpLog.wantsPrompt(r0.timeMs, now, sp().getLong("bp_skip_ms", 0L), bp)) {
            final String at = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.UK).format(new java.util.Date(r0.timeMs));
            c.addView(tv("Cuff reading for the " + at + " ECG?", 14, INK, 600), lp(-2, -2, 12));
            LinearLayout pr = hrow();
            LinearLayout.LayoutParams pa = new LinearLayout.LayoutParams(0, dpi(48), 1f); pa.rightMargin = dpi(10);
            pr.addView(pillButton("Add", GOLD, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { BpCapture.show(HealthActivity.this, again, "with the " + at + " ECG"); } }), pa);
            pr.addView(pillButton("Not now", 0x14FFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { sp().edit().putLong("bp_skip_ms", r0.timeMs).apply(); again.run(); } }), new LinearLayout.LayoutParams(0, dpi(48), 1f));
            c.addView(pr, lp(-1, -2, 8));
        } else {
            c.addView(pillButton("Cuff reading", 0x14FFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { BpCapture.show(HealthActivity.this, again, ""); } }), lp(-1, dpi(48), 12));
        }
        c.addView(tv("Cuff log only. Nothing is estimated from the strap.", 11.5f, MUT, 400), lp(-2, -2, 8));
    }

    private void openWide(java.io.File f) { startActivity(new Intent(this, StripLandActivity.class).putExtra("path", f.getAbsolutePath())); }

    private View startEcgButton() {
        return pillButton("Start ECG reading", GOLD, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { startEcg(); } });
    }

    private static String rhythmLine(String w) {
        if (w == null || "-".equals(w) || w.isEmpty()) return "No rhythm word in this report";
        // was: return "Regular".equals(w) ? "Regular timing" : w;      // 0.151.0 SAFELINE (was)
        return "Regular".equals(w) ? "Regular timing" : SafeWords151.row(w);      // 0.151.0 SAFELINE
    }

    /** The ECG card at the top of Today (boards 16 and 19): the newest reading as a beat disc, its numbers, a 10 s stretch of its strip, and Start / Open. Always there: with no reading it offers the first one. */
    private View ecgHeroCard() {
        HealthModel.Data d = data;
        LinearLayout c = card(16);
        final HealthModel.Reading r0 = d != null && d.readings != null && !d.readings.isEmpty() ? d.readings.get(0) : null;
        LinearLayout top = hrow();
        top.addView(caps("ECG"));
        top.addView(spacer());
        if (r0 == null || r0.file == null) {
            c.addView(top);
            c.addView(tv("No ECG reading yet", 20, INK, 300), lp(-2, -2, 10));
            c.addView(tv("Two fingers on the clasp, forearm on a table. A free reading runs about two and a half minutes: enough for a rhythm check.", 13, MUT, 400), lp(-2, -2, 8));
            c.addView(startEcgButton(), lp(-1, dpi(48), 14));
            return c;
        }
        top.addView(chipSmall(r0.when == null ? "Latest reading" : r0.when, GOLD));
        c.addView(top);
        LinearLayout row = hrow();
        final LinearLayout discBox = new LinearLayout(this);
        row.addView(discBox, new LinearLayout.LayoutParams(dpi(108), dpi(108)));
        LinearLayout rc = new LinearLayout(this); rc.setOrientation(LinearLayout.VERTICAL); rc.setPadding(dpi(18), 0, 0, 0);
        LinearLayout hrr = new LinearLayout(this); hrr.setOrientation(LinearLayout.HORIZONTAL); hrr.setGravity(Gravity.BOTTOM);
        hrr.addView(tv("-".equals(r0.hr) ? "—" : r0.hr, 46, INK, 200));
        TextView bpm = tv("bpm", 14, MUT, 400); bpm.setPadding(dpi(6), 0, 0, dpi(8)); hrr.addView(bpm);
        rc.addView(hrr);
        final TextView beatsTv = tv("", 13.5f, INK, 600), cleanTv = tv("", 12.5f, MUT, 400);
        rc.addView(beatsTv, lp(-2, -2, 4)); rc.addView(cleanTv, lp(-2, -2, 3));
        rc.addView(tv(rhythmLine(r0.rhythm), 13.5f, "-".equals(r0.rhythm) ? MUT : GOLD, 600), lp(-2, -2, 6));
        row.addView(rc, new LinearLayout.LayoutParams(0, -2, 1f));
        c.addView(row, lp(-1, -2, 10));
        final LinearLayout dyn = new LinearLayout(this); dyn.setOrientation(LinearLayout.VERTICAL);
        // 0.117.0 (F5): fixed slots, so Start / Open below do not move when the strip arrives: caption (4 lines), strip (170 dp), legend (2 lines)
        final TextView dynCap = tv("Reading the stored samples…", 11.5f, MUT, 400); dynCap.setLineSpacing(0, 1.15f); dynCap.setMinLines(4);
        final FrameLayout dynStrip = new FrameLayout(this);
        final TextView dynLeg = tv("", 11, MUT, 400); dynLeg.setLineSpacing(0, 1.15f); dynLeg.setMinLines(2);
        dyn.addView(dynCap, lp(-1, -2, 0)); dyn.addView(dynStrip, lp(-1, dpi(170), 8)); dyn.addView(dynLeg, lp(-1, -2, 2));
        c.addView(dyn, lp(-1, -2, 10));
        LinearLayout btns = hrow();
        LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, dpi(48), 1.25f); a.rightMargin = dpi(10);
        btns.addView(startEcgButton(), a);
        btns.addView(pillButton("Open reading", 0x14FFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { openReport(r0.file); } }), new LinearLayout.LayoutParams(0, dpi(48), 1f));
        c.addView(btns, lp(-1, -2, 14));
        EcgBoard.load(this, r0.file, false, new EcgBoard.Done() {
            @Override public void got(EcgBoard.Lite l) {
                if (isFinishing()) return;
                if (!l.ok()) { dynCap.setText(l.err == null ? "Nothing to draw." : (UxKit.research(HealthActivity.this) ? l.err : "The strip could not be drawn; the report itself is safe.")); dynCap.setMinLines(1); dynStrip.setVisibility(View.GONE); dynLeg.setVisibility(View.GONE); return; }
                // was: if (l.g != null) beatsTv.setText(l.g.beats + " beats, " + (l.g.earlyCount == 0 ? "none early" : l.g.earlyCount + " early"));      // 0.151.0 SAFELINE (was)
                if (l.g != null) beatsTv.setText(l.g.beats + " beats, " + (l.g.earlyCount == 0 ? "none marked early" : l.g.earlyCount + " early"));      // 0.151.0 SAFELINE
                cleanTv.setText(EcgBoard.fmtMs(l.cleanS) + " of " + EcgBoard.fmtMs(l.totalS) + " s clean");
                // was: if (l.seqMs.length >= 5) discBox.addView(new EcgBoard.BeatDiscView(HealthActivity.this, l.seqMs, l.seqEarly), new LinearLayout.LayoutParams(-1, -1));      // 0.144.0 ECGRING (was)
                View ecgRing = null; try { ecgRing = EcgRing.view(HealthActivity.this, l.seqMs, l.seqEarly, l.avg); } catch (Throwable ignored) { }      // 0.144.0 ECGRING: this reading's own ECG round the ring (the beat disc when it cannot be drawn)
                if (ecgRing != null) discBox.addView(ecgRing, new LinearLayout.LayoutParams(-1, -1)); else if (l.seqMs.length >= 5) discBox.addView(new EcgBoard.BeatDiscView(HealthActivity.this, l.seqMs, l.seqEarly), new LinearLayout.LayoutParams(-1, -1));      // 0.144.0 ECGRING
                boolean anyEarly = false; for (boolean e : l.seqEarly) if (e) anyEarly = true;
                // was: dynCap.setText("One dot is one beat, the first at the centre. A bigger dot is a longer gap, so breathing shows as rings. Grey outlines were not measured." + (anyEarly ? " A white ring is an early beat." : ""));      // 0.144.0 ECGRING (was)
                // was: dynCap.setText(ecgRing != null ? EcgRing.caption(EcgRing.layout(l.seqMs, l.seqEarly, EcgRing.MAX_PER_TURN), anyEarly) : "One dot is one beat, the first at the centre. A bigger dot is a longer gap, so breathing shows as rings. Grey outlines were not measured." + (anyEarly ? " A white ring is an early beat." : ""));      // 0.144.0 ECGRING: the ring's own short caption      // 0.151.0 HRFIX (was)
                dynCap.setText(l.g == null ? "The beats of this reading could not be counted safely, so none are marked. Open the reading for the reason." : ecgRing != null ? EcgRing.caption(EcgRing.layout(l.seqMs, l.seqEarly, EcgRing.MAX_PER_TURN), anyEarly) : "One dot is one beat, the first at the centre. A bigger dot is a longer gap, so breathing shows as rings. Grey outlines were not measured." + (anyEarly ? " A white ring is an early beat." : ""));      // 0.144.0 ECGRING: the ring's own short caption      // 0.151.0 HRFIX
                EcgBoard.StripView sv = new EcgBoard.StripView(HealthActivity.this, false, 0, 170);
                sv.setData(l.winMv, l.winQ, l.winBeats, l.winStart, 0);
                sv.onTap = new Runnable() { @Override public void run() { openWide(r0.file); } };
                dynStrip.addView(sv, new FrameLayout.LayoutParams(-1, -1));
                dynLeg.setText("Gold: clean, measured. Grey: not measured. Ribbon: the strap's quality, teal good, pink poor. Tap the strip for the wide view.");
            }
        });
        return c;
    }

    /** 0.119.0: the night's stages as blocks for NightRingView and HypnogramView. Never null.
     *  SL11: when sleep stager V3 drives the night (HealthModel.V3_MAIN), its own blocks (0.120.0: cut where its confidence, the trees' 5-epoch mean, crosses 60 %; hatched under);
     *  otherwise today's five-minute bins, hatched where V3 (a second, independent estimate) gives another stage for most of the bin
     *  (it replaces today's two-run agreement, which shares its prior, heart rate and movement and so is not independent; SL2 review). */
    private List<StageRingLayout.Block> nightBlocks(HealthModel.Data d) {
        try {
            if (d == null) return new ArrayList<StageRingLayout.Block>();
            SleepStagerV3.Result v = d.stagesV3;
            if (d.stagesFromV3 && v != null && !v.segs.isEmpty()) return StageRingLayout.fromV3(v);      // 0.120.0: cut at 60 % confidence (review: one helper, also used by SleepArch's card)
            if (d.binStage == null || d.binStage.length == 0) return new ArrayList<StageRingLayout.Block>();
            long end = d.day != null && d.day.night != null && d.day.night.endTs > d.binStart ? d.day.night.endTs : 0L;
            return StageRingLayout.fromBins(d.binStage, sureBins(d), d.binStart, end);
        } catch (Throwable t) { return new ArrayList<StageRingLayout.Block>(); }
    }

    /** 0.119.0: per five-minute bin, whether the shown stage is backed: V3 (the second, independent estimate) gives the same stage for at least half the bin;
     *  without V3, today's two-run agreement (binSure). One rule for the ring / hypnogram hatching and the 'agree' row, so the two never differ. */
    private static boolean[] sureBins(HealthModel.Data d) {
        SleepStagerV3.Result v = d.stagesV3;
        if (d.stagesFromV3) return d.binSure;      // V3 is the main estimate: binSure already holds its own confidence (comparing V3 with itself would always read 100 %)
        if (v == null || v.label.length == 0 || d.binStage == null) return d.binSure;
        boolean[] sure = new boolean[d.binStage.length];
        for (int i = 0; i < sure.length; i++) {
            int agree = 0, tot = 0;
            for (long t = d.binStart + 300L * i + 15; t < d.binStart + 300L * (i + 1); t += 30) {
                int k = (int) ((t - v.firstEpoch) / 30); if (t < v.firstEpoch || k >= v.label.length) continue;
                tot++; if (v.label[k] == d.binStage[i]) agree++;
            }
            sure[i] = tot == 0 ? d.binSure[i] : agree >= 0.5 * tot;
        }
        return sure;
    }

    /** SL11: which hatching rule nightBlocks used (StageRingLayout.HATCH_*), for the legend wording. */
    private static int hatchMode(HealthModel.Data d) {
        if (d == null || d.stagesV3 == null || d.stagesV3.label.length == 0) return StageRingLayout.HATCH_AGREE;
        return d.stagesFromV3 ? StageRingLayout.HATCH_V3 : StageRingLayout.HATCH_SECOND;
    }

    /** 0.119.0: the night ring (NightRingView) of d: the sleep sphere lit to frac with the blocks round it; labels: numbered clock hours (off on Today's small card). */
    private View nightRing(HealthModel.Data d, String big, float frac, List<StageRingLayout.Block> bl, boolean labels) {
        SleepNight.Night nn = d.day != null ? d.day.night : null;
        long bed = d.binStart > 0 ? d.binStart : nn != null ? nn.bedTs : 0L, end = nn != null && nn.endTs > bed ? nn.endTs : bed + 300L * (d.binStage == null ? 0 : d.binStage.length);
        return new NightRingView(this, big, "ASLEEP", "", frac, DailyViews.RING_SLEEP, bl, bed, end, labels);
    }

    /** 0.119.0: the legend chips under the night ring, in its lane order (deep, light, REM, awake): a dot and the name, the time and % of the night; Research mode adds where the two estimates agree ('agree 74%'). */
    private View stageChips(long[] secs, List<StageRingLayout.Block> bl, int mode) {
        LinearLayout grid = new LinearLayout(this); grid.setOrientation(LinearLayout.VERTICAL);      // two rows of two, so the text-size setting never squeezes a chip
        boolean res = UxKit.research(this);
        int[] pct = StageRingLayout.percents(secs);
        LinearLayout row = null;
        for (int k = 0; k < 4; k++) {
            int st = StageRingLayout.LANE_STAGE[k];
            if (k % 2 == 0) { row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); grid.addView(row, lp(-1, -2, k == 0 ? 0 : 6)); }
            LinearLayout ch = new LinearLayout(this); ch.setOrientation(LinearLayout.VERTICAL);
            ch.setPadding(dpi(10), dpi(7), dpi(10), dpi(7));
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(); bg.setColor(0x0DFFFFFF); bg.setCornerRadius(dp(this, 12)); bg.setStroke(dpi(1), alpha(STAGE[st], 0.45f)); ch.setBackground(bg);
            LinearLayout top = hrow();
            TextView nm = tv("\u25CF " + StageRingLayout.NAME[st], 13, INK, 400);
            android.text.SpannableString ss = new android.text.SpannableString(nm.getText()); ss.setSpan(new android.text.style.ForegroundColorSpan(STAGE[st]), 0, 1, 0); nm.setText(ss);
            top.addView(nm, new LinearLayout.LayoutParams(0, -2, 1f));
            top.addView(tv(StageRingLayout.chipLine(secs[st], pct[st]), 12.5f, INK, 400));
            ch.addView(top);
            if (res) ch.addView(tv(StageRingLayout.agreeLine(StageRingLayout.agreePct(bl, st), mode), 11, MUT, 400), lp(-2, -2, 3));      // 0.120.0: 'Confidence 60 % or more: N %' with V3
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1f); if (k % 2 == 1) p.leftMargin = dpi(6);
            row.addView(ch, p);
        }
        grid.setContentDescription(StageRingLayout.split(secs));
        return grid;
    }

    /** The last night as a card on Today (board 19): the night's stages as a dot ring, and the time in each stage. Opens Rest. Null when there is no staged night. */
    private View nightCard(HealthModel.Data d, SleepNight.Night n) {
        if (d == null || n == null || d.binStage == null || d.binStage.length == 0) return null;
        long tot = 0; for (long s : d.stageSecs) tot += s;
        if (tot <= 0) return null;
        LinearLayout c = card(16);
        // was: c.addView(caps("LAST NIGHT"));      // 0.155.0 NIGHTAGE (was)
        c.addView(caps(nightWord155(n).toUpperCase(Locale.UK)));      // 0.155.0 NIGHTAGE
        c.addView(tv("The night from bedtime round to waking: deep nearest the sphere, then light, REM and awake outermost.", 13, INK, 400), lp(-2, -2, 6));      // 0.119.0
        LinearLayout row = hrow();
        int rs = Math.min(dpi(190), screenW() / 2);
        View ring = nightRing(d, HealthModel.hm(n.tstH).replace(" ", ""), (float) Math.min(1.0, n.tstH / goal()), nightBlocks(d), false);      // 0.119.0: NightRingView, no hour numbers at this size
        row.addView(ring, new LinearLayout.LayoutParams(rs, rs));
        LinearLayout lg = new LinearLayout(this); lg.setOrientation(LinearLayout.VERTICAL); lg.setPadding(dpi(14), 0, 0, 0);
        int[] pct = StageRingLayout.percents(d.stageSecs);
        for (int k = 0; k < 4; k++) {
            int st = StageRingLayout.LANE_STAGE[k];      // the ring's lanes, inside out: deep, light, REM, awake
            LinearLayout r = hrow();
            View dot = new View(this); android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable(); g.setShape(android.graphics.drawable.GradientDrawable.OVAL); g.setColor(STAGE[st]); dot.setBackground(g);
            LinearLayout.LayoutParams dp0 = new LinearLayout.LayoutParams(dpi(9), dpi(9)); dp0.rightMargin = dpi(8); r.addView(dot, dp0);
            r.addView(tv(StageRingLayout.NAME[st], 13, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
            lg.addView(r, lp(-1, -2, k == 0 ? 0 : 10));
            TextView val = tv(StageRingLayout.chipLine(d.stageSecs[st], pct[st]), 13.5f, INK, 600); val.setPadding(dpi(17), 0, 0, 0);      // its own line: fits beside the ring at every text size
            lg.addView(val, lp(-1, -2, 3));
        }
        row.addView(lg, new LinearLayout.LayoutParams(0, -2, 1f));
        c.addView(row, lp(-1, -2, 8));
        c.addView(tv(StageRingLayout.NOTE + " Tap for the night.", 11.5f, MUT, 400), lp(-2, -2, 6));
        c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { go(3); } });
        return c;
    }

    private LinearLayout tileBox(String caps, String big, String unit, String sub, int subColor) {
        LinearLayout t = card(14);
        t.addView(caps(caps));
        LinearLayout r = new LinearLayout(this); r.setOrientation(LinearLayout.HORIZONTAL); r.setGravity(Gravity.BOTTOM);
        r.addView(tv(big, 28, INK, 300));
        if (unit != null && !unit.isEmpty()) { TextView u = tv(unit, 12.5f, MUT, 400); u.setPadding(dpi(5), 0, 0, dpi(4)); r.addView(u); }
        t.addView(r, lp(-1, -2, 8));
        t.addView(tv(sub, 12, subColor, 400), lp(-2, -2, 2));
        return t;
    }

    private LinearLayout tilePair(LinearLayout a, LinearLayout b) {
        LinearLayout row = new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(0, -2, 1f); p1.rightMargin = dpi(5);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(0, -2, 1f); p2.leftMargin = dpi(5);
        row.addView(a, p1); row.addView(b, p2);
        return row;
    }

    /** The ECG screen of board 17, for the newest reading: chips, the strip, Start, six tiles, the two opinions, the average beat, the heart rate of the last 24 hours with the ECG readings on it, the latest saved readings. */
    private void ecgBoardBlock(LinearLayout col, final HealthModel.Reading r0) {
        String g = r0.grade == null ? "-" : r0.grade.toUpperCase(Locale.UK);
        LinearLayout chips = hrow();
        if (!"-".equals(g)) { chips.addView(chipSmall("GRADE " + g, g.startsWith("A") || g.startsWith("B") ? GREEN : (g.startsWith("C") ? GOLD : MUT))); }
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-2, -2); cl.leftMargin = dpi(8);
        chips.addView(chipSmall("500 HZ RAW", TEAL), cl);
        chips.addView(chipSmall("SCALE PROVISIONAL", GOLD), cl);
        col.addView(chips, lp(-1, -2, 12));
        // the strip
        LinearLayout sc = card(14);
        // was: LinearLayout sh = hrow(); sh.addView(caps("THE STRIP")); sh.addView(spacer()); sh.addView(tv(r0.when == null ? "" : r0.when, 12, GOLD, 400)); sc.addView(sh);      // 0.155.0 SCREENS (was)
        LinearLayout sh = hrow(); sh.addView(caps("THE STRIP")); sh.addView(atEnd(tv(r0.when == null ? "" : r0.when, 12, GOLD, 400)), new LinearLayout.LayoutParams(0, -2, 1f)); sc.addView(sh);      // 0.155.0 SCREENS
        final LinearLayout stripBox = new LinearLayout(this); stripBox.setOrientation(LinearLayout.VERTICAL);
        stripBox.addView(tv("Reading the stored samples…", 12.5f, MUT, 400));
        sc.addView(stripBox, lp(-1, -2, 10));
        col.addView(sc, lp(-1, -2, 12));
        col.addView(startEcgButton(), lp(-1, Math.max(dpi(52), tapMin()), 12));
        col.addView(pillButton("12-lead session: three straps", 0x14FFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, TwelveLeadActivity.class)); } }), lp(-1, dpi(46), 8));      // 0.98.0
        final LinearLayout tilesBox = new LinearLayout(this); tilesBox.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout opBox = new LinearLayout(this); opBox.setOrientation(LinearLayout.VERTICAL);
        final LinearLayout avBox = new LinearLayout(this); avBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(tilesBox, lp(-1, -2, 0)); col.addView(opBox, lp(-1, -2, 0)); col.addView(avBox, lp(-1, -2, 0));
        EcgBoard.load(this, r0.file, false, new EcgBoard.Done() {
            @Override public void got(final EcgBoard.Lite l) {
                if (isFinishing()) return;
                stripBox.removeAllViews();
                if (!l.ok()) { stripBox.addView(tv(l.err == null ? "Nothing to draw." : l.err, 12.5f, MUT, 400)); return; }
                EcgBoard.StripView sv = new EcgBoard.StripView(HealthActivity.this, true, 1, 232);
                sv.setData(l.winMv, l.winQ, l.winBeats, l.winStart, 0);
                stripBox.addView(sv, new LinearLayout.LayoutParams(-1, dpi(232)));
                TextView lg = tv("Gold: clean, measured. Grey: not measured. Ribbon: the strap's quality, teal good, pink poor. Touch the strip for the gap under your finger.", 11, MUT, 400);
                lg.setLineSpacing(0, 1.15f); stripBox.addView(lg, lp(-2, -2, 6));
                LinearLayout links = hrow();
                TextView why = tv("Why is part greyed? ›", 12.5f, BLUE, 400);
                why.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, StripActivity.class).putExtra("path", r0.file.getAbsolutePath())); } });
                links.addView(why); links.addView(spacer());
                TextView wide = tv("Wide view ›", 12.5f, BLUE, 400);
                wide.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openWide(r0.file); } });
                links.addView(wide);
                stripBox.addView(links, lp(-1, -2, 10));
                // six tiles
                tilesBox.removeAllViews();
                // was: String early = l.g == null ? "" : (l.g.earlyCount == 0 ? "none early" : l.g.earlyCount + " early");      // 0.151.0 SAFELINE (was)
                String early = l.g == null ? "" : (l.g.earlyCount == 0 ? "none marked early" : l.g.earlyCount + " early");      // 0.151.0 SAFELINE
                int pct = l.totalS > 0 ? (int) Math.round(100.0 * l.cleanS / l.totalS) : 0;
                String rv = "-".equals(l.rUv) ? null : String.format(Locale.US, "%.2f", Double.parseDouble(l.rUv) / 1000.0);
                tilesBox.addView(tilePair(tileBox("HEART RATE", "-".equals(l.hr) ? "—" : l.hr, "bpm", "the report's figure", MUT), tileBox("BEATS", l.g == null ? "—" : String.valueOf(l.g.beats), "", early, MUT)), lp(-1, -2, 12));
                tilesBox.addView(tilePair(tileBox("CLEAN TIME", EcgBoard.fmtMs(l.cleanS), "of " + EcgBoard.fmtMs(l.totalS) + " s", pct + " % of the reading", MUT), tileBox("HRV (RMSSD)", "-".equals(l.hrv) ? "—" : l.hrv, "ms", "from the report", MUT)), lp(-1, -2, 10));
                tilesBox.addView(tilePair(tileBox("QT", Double.isNaN(l.qtMs) ? "—" : EcgBoard.fmtMs(l.qtMs), "ms", "experimental", GOLD), tileBox("R WAVE", rv == null ? "—" : rv, "mV", ScaleSetting.SCALE_TAG, GOLD)), lp(-1, -2, 10));
                // two opinions
                opBox.removeAllViews();
                LinearLayout oc = card(16);
                oc.addView(caps("TWO OPINIONS"));
                oc.addView(tv("The strap marks every reading itself. We show it beside ours.", 14, INK, 400), lp(-2, -2, 6));
                LinearLayout pr = new LinearLayout(HealthActivity.this); pr.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout s1 = new LinearLayout(HealthActivity.this); s1.setOrientation(LinearLayout.VERTICAL);
                s1.addView(tv("THE STRAP SAYS", 10.5f, MUT, 600));
                // was: s1.addView(tv(l.strapCode < 0 ? "No verdict stored" : (l.strapCat == null ? "No verdict" : l.strapCat), 16, INK, 600), lp(-2, -2, 6));      // 0.148.0 C (was)
                s1.addView(tv(l.strapCode < 0 ? "No verdict stored" : (l.strapCat == null ? "No verdict" : StrapWords.displayKey(l.strapCat)), 16, INK, 600), lp(-2, -2, 6));      // 0.148.0 C: the stored key in the IFU-aligned words
                LinearLayout s2 = new LinearLayout(HealthActivity.this); s2.setOrientation(LinearLayout.VERTICAL);
                s2.addView(tv("THIS APP SAYS", 10.5f, MUT, 600));
                s2.addView(tv(rhythmLine(l.rhythm), 16, INK, 600), lp(-2, -2, 6));
                pr.addView(s1, new LinearLayout.LayoutParams(0, -2, 1f)); pr.addView(s2, new LinearLayout.LayoutParams(0, -2, 1f));
                oc.addView(pr, lp(-1, -2, 12));
                // was: if (l.strapCode >= 0) oc.addView(tv(EcgBoard.agree(EcgBoard.strapClass(l.strapCode, l.strapCat), EcgBoard.appClass(l.rhythm)), 13, GREEN, 600), lp(-2, -2, 12));      // 0.151.0 SAFELINE (was)
                if (l.strapCode >= 0) oc.addView(tv(EcgBoard.agree(EcgBoard.strapClass(l.strapCode, l.strapCat), EcgBoard.appClass(l.rhythm)), 13, EcgBoard.appClass(l.rhythm) == 0 || EcgBoard.strapClass(l.strapCode, l.strapCat) != EcgBoard.appClass(l.rhythm) ? MUT : GREEN, 600), lp(-2, -2, 12));      // 0.151.0 SAFELINE: green only when the two checks agree
                oc.addView(tv("Both read beat timing only. Neither is a diagnosis.", 11.5f, MUT, 400), lp(-2, -2, 8));
                opBox.addView(oc, lp(-1, -2, 12));
                // the average beat
                avBox.removeAllViews();
                if (l.avg.length > 10) {
                    LinearLayout ac = card(16);
                    ac.addView(caps("YOUR AVERAGE BEAT"));
                    ac.addView(tv("One clean beat made from all the good ones (" + l.avgN + " beats).", 14, INK, 400), lp(-2, -2, 6));
                    ac.addView(new EcgBoard.AvgBeatView(HealthActivity.this, l.avg), lp(-1, dpi(190), 8));
                    ac.addView(tv(boardCaption(), 11.5f, MUT, 400), lp(-2, -2, 4));      // 0.117.0: the strip chain as it is (EcgBoard reads EcgR16Analyzer.stripQuiet: StrapPole.shift, then improvedFilter)
                    avBox.addView(ac, lp(-1, -2, 12));
                }
            }
        });
        try { col.addView(bpCard(), lp(-1, -2, 12)); } catch (Throwable ignored) { }      // 0.98.0
        // the heart rate of the last 24 hours, the ECG readings on it
        LinearLayout hc = card(16);
        hc.addView(caps("HEART RATE, LAST 24 HOURS"));
        hc.addView(tv("Your ECG readings sit on the line where you took them.", 14, INK, 400), lp(-2, -2, 6));
        final EcgBoard.HrDayView hv = new EcgBoard.HrDayView(this);
        hc.addView(hv, lp(-1, dpi(170), 8));
        LinearLayout lgd = hrow();
        lgd.addView(tv("●", 12, ROSE, 400)); lgd.addView(tv("  Heart rate     ", 12, MUT, 400));
        lgd.addView(tv("●", 12, GOLD, 400)); lgd.addView(tv("  ECG reading", 12, MUT, 400));
        hc.addView(lgd, lp(-1, -2, 4));
        final TextView gapTv = tv("", 12, MUT, 400); gapTv.setLineSpacing(0, 1.2f); gapTv.setVisibility(View.GONE);      // 0.142.0 GAPLINE: hours with a heart rate and each stretch of 30 min or more with little or none
        hc.addView(gapTv, lp(-1, -2, 6));      // 0.142.0 GAPLINE
        col.addView(hc, lp(-1, -2, 12));
        final long[] ecgS = ecgSecs();
        // 0.135.0 (STABILITY): single flight (24 h of r18 per load): a render while one runs leaves its load as hr24Next, run when the running one ends
        final Runnable hr24Load = new Runnable() { @Override public void run() {
            hr24Busy = true;
            new Thread(new Runnable() {
                @Override public void run() {
                    HeartGraph.Data hd0 = null; boolean ok = false;
                    try {
                        long now = System.currentTimeMillis() / 1000L;
                        hd0 = HeartGraph.load(HealthActivity.this, now - 86400L, now, 96); ok = true;
                    } catch (Throwable ignored) { } finally { hr24Busy = false; }
                    final HeartGraph.Data hd = hd0; final boolean okF = ok;
                    try {
                        runOnUiThread(new Runnable() { @Override public void run() {
                            if (isFinishing()) return;
                            if (hr24Next != null && !hr24Busy) { Runnable nx = hr24Next; hr24Next = null; nx.run(); }      // 0.135.0 (STABILITY): the newest graph's load
                            if (okF) hv.setData(hd, ecgS);
                            if (okF && hd != null) { try { String gt = GapLine.text(hd.t0, hd.t1, hd.nb, hd.cnt, java.util.TimeZone.getDefault()); gapTv.setText(gt); gapTv.setVisibility(gt.isEmpty() ? View.GONE : View.VISIBLE); } catch (Throwable ignored) { } }      // 0.142.0 GAPLINE
                        } });
                    } catch (Throwable ignored) { }
                }
            }, "ecg-hr24").start();
        } };
        if (hr24Busy) hr24Next = hr24Load; else hr24Load.run();
        // the latest saved readings
        HealthModel.Data d = data;
        if (d != null && d.readings != null && d.readings.size() > 1) {
            LinearLayout rc = card(16);
            rc.addView(caps("SAVED READINGS"));
            rc.addView(tv("Tap one to open its report. All of them are on the Readings page.", 13, INK, 400), lp(-2, -2, 6));      // 0.123.0 (READUX): was 'listed by day below'
            LinearLayout rr = new LinearLayout(this); rr.setOrientation(LinearLayout.HORIZONTAL);
            int shown = 0;
            for (final HealthModel.Reading q : d.readings) {
                if (q.file == null) continue;
                LinearLayout m = new LinearLayout(this); m.setOrientation(LinearLayout.VERTICAL); m.setPadding(dpi(10), dpi(10), dpi(10), dpi(10));
                android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable(); gd.setColor(0x0DFFFFFF); gd.setCornerRadius(dp(this, 14)); gd.setStroke(dpi(1), 0x14FFFFFF); m.setBackground(gd);
                m.addView(tv(q.when == null ? "" : q.when, 12, INK, 600));
                m.addView(tv(("-".equals(q.hr) ? "" : q.hr + " bpm") + ("-".equals(q.grade) ? "" : "  ·  " + q.grade.toUpperCase(Locale.UK)), 11.5f, MUT, 400), lp(-2, -2, 4));
                m.addView(tv(rhythmLine(q.rhythm), 12, "-".equals(q.rhythm) ? MUT : GOLD, 600), lp(-2, -2, 6));
                m.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openReport(q.file); } });
                LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, -2, 1f); if (shown > 0) mp.leftMargin = dpi(8);
                rr.addView(m, mp);
                if (++shown >= 3) break;
            }
            rc.addView(rr, lp(-1, -2, 10));
            TextView all = tv("All readings  \u203a", 13.5f, BLUE, 600); all.setPadding(0, dpi(8), dpi(12), dpi(4)); all.setMinHeight(tapMin());      // 0.123.0 (READUX): opens the Readings page
            all.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, ReadingsActivity.class)); } });
            rc.addView(all, lp(-2, -2, 6));
            col.addView(rc, lp(-1, -2, 12));
        }
    }

    // 0.27.0: which days the reader opened or closed in this session
    private static final java.util.Set<String> openDays = new java.util.HashSet<>(), closedDays = new java.util.HashSet<>();
    /** 0.117.0: "Strap high-pass undone, then 0.84 to 35.9 Hz at -3 dB (zero-phase; design corners 0.67 and 40 Hz), 50 Hz mains notch. Scale measured ±5 %." */
    static String boardCaption() {
        String tag = ScaleSetting.SCALE_TAG;
        return "Strap high-pass undone, then " + PdfLayout.stripBandText() + ". " + Character.toUpperCase(tag.charAt(0)) + tag.substring(1) + ".";
    }
    private static long readingUnix(HealthModel.Reading r) { try { String n = r.file.getName(); java.util.regex.Matcher m = java.util.regex.Pattern.compile("(1[6-9][0-9]{8})").matcher(n); if (m.find()) return Long.parseLong(m.group(1)); return r.file.lastModified() / 1000L; } catch (Throwable t) { return 0; } }
    private static boolean isAB(String g) { if (g == null) return false; String u = g.toUpperCase(Locale.UK); return u.startsWith("A") || u.startsWith("B"); }

    private static double numOf(String s) { try { return Double.parseDouble(s.trim()); } catch (Throwable t) { return Double.NaN; } }

    private static double[] toArr(java.util.List<Double> l) { double[] a = new double[l.size()]; for (int i = 0; i < a.length; i++) a[i] = l.get(i); return a; }

    /**
     * 0.92.0: the newest ECG reading of grade A or B against the same person's earlier A and B readings (heart rate and HRV, the same neutral range bar and the same 10th to 90th percentile rule as the Rest page),
     * with the report and the interactive strip one tap away. On Today it shows only while the newest reading is under three days old. Null when there is nothing honest to show.
     */
    private View ecgUsualCard(boolean onToday) {
        HealthModel.Data d = data;
        if (d == null || d.readings == null || d.readings.isEmpty()) return null;
        final HealthModel.Reading r0 = d.readings.get(0);
        if (r0.file == null || !isAB(r0.grade)) return null;
        if (onToday && System.currentTimeMillis() - r0.timeMs > 3L * 86400000L) return null;
        double hr = numOf(r0.hr), hv = numOf(r0.hrv);
        java.util.List<Double> eh = new java.util.ArrayList<Double>(), ev = new java.util.ArrayList<Double>();
        for (int i = Math.min(d.readings.size() - 1, 80); i >= 1; i--) {
            HealthModel.Reading q = d.readings.get(i);
            if (!isAB(q.grade)) continue;
            eh.add(numOf(q.hr)); ev.add(numOf(q.hrv));
        }
        UxLogic.Range rH = UxLogic.range(toArr(eh), hr), rV = UxLogic.range(toArr(ev), hv);
        // 0.94.0: QT from the stored ECG history (the list the report uses): this reading and every earlier stored one
        double qtNow = Double.NaN; UxLogic.Range rQ = UxLogic.range(null, Double.NaN);
        try {
            org.json.JSONArray arr = new org.json.JSONArray(getSharedPreferences("labrador_ecg_control", MODE_PRIVATE).getString("ecg_history_json", "[]"));
            long[] st = new long[arr.length()]; double[] qs = new double[arr.length()];
            for (int i = 0; i < st.length; i++) {
                org.json.JSONObject o = arr.optJSONObject(i), sd = o == null ? null : o.optJSONObject("stored");
                st[i] = o == null ? 0L : o.optLong("start");
                qs[i] = sd == null ? Double.NaN : sd.optDouble("qtMs", Double.NaN);
            }
            OwnRange.QtSplit qq = OwnRange.qtSplit(readingUnix(r0), st, qs);
            qtNow = qq.now; rQ = UxLogic.range(toArr(qq.before), qtNow);
        } catch (Throwable ignored) { }
        LinearLayout c = card(16);
        c.addView(caps("LATEST ECG AGAINST YOUR USUAL"));
        // was: c.addView(tv(r0.when + ("-".equals(r0.rhythm) || r0.rhythm == null ? "" : "  \u00b7  " + r0.rhythm), 14, INK, 600), lp(-2, -2, 6));      // 0.151.0 SAFELINE (was)
        c.addView(tv(r0.when + ("-".equals(r0.rhythm) || r0.rhythm == null ? "" : "  \u00b7  " + SafeWords151.row(r0.rhythm)), 14, INK, 600), lp(-2, -2, 6));      // 0.151.0 SAFELINE
        if (rH.ok()) rangeRow(c, "Heart rate", UxLogic.num(hr) + " bpm", UxLogic.num(rH.lo) + " to " + UxLogic.num(rH.hi), rH, hr, "readings");
        if (rV.ok()) rangeRow(c, "HRV (RMSSD)", UxLogic.num(hv) + " ms", UxLogic.num(rV.lo) + " to " + UxLogic.num(rV.hi), rV, hv, "readings");
        if (rQ.ok()) rangeRow(c, "QT", UxLogic.num(qtNow) + " ms", UxLogic.num(rQ.lo) + " to " + UxLogic.num(rQ.hi), rQ, qtNow, "readings");
        final LinearLayout extra = new LinearLayout(this);       // 0.94.0: R wave and noise, filled in by ecgExtra() when the readings are loaded
        extra.setOrientation(LinearLayout.VERTICAL);
        c.addView(extra, new LinearLayout.LayoutParams(-1, -2));
        ecgExtra(extra, r0);
        if (!rH.ok() && !rV.ok() && !rQ.ok()) {
            c.addView(tv("Your usual range appears after " + UxLogic.RANGE_MIN_N + " earlier readings of grade A or B. So far: " + Math.max(rH.n, rV.n) + ". No average of other people is used in its place.", 12.5f, MUT, 400), lp(-2, -2, 10));
        } else {
            TextView cap = tv("The band is the middle 80 % of your own earlier grade A and B readings (up to " + UxLogic.RANGE_MAX_N + "), the tick is their median. Outside the band means different from your usual, not good or bad.", 11.5f, MUT, 400);
            cap.setLineSpacing(0, 1.2f);
            c.addView(cap, lp(-2, -2, 12));
        }
        LinearLayout row = hrow();
        LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, dpi(48), 1f); a.rightMargin = dpi(8);
        row.addView(pillButton("Open report", 0x1A2EE6A8, 0xFF2EE6A8, new View.OnClickListener() { @Override public void onClick(View v) { openReport(r0.file); } }), a);
        row.addView(pillButton("Strip", 0x1A2FA8F0, BLUE, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, StripActivity.class).putExtra("path", r0.file.getAbsolutePath())); } }), stripLp());
        row.addView(pillButton("Rhythm", 0x1A8E93E8, 0xFF8E93E8, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, RhythmActivity.class).putExtra("path", r0.file.getAbsolutePath())); } }), new LinearLayout.LayoutParams(0, dpi(48), 1f));      // 0.94.0
        c.addView(row, lp(-1, -2, 12));
        return c;
    }

    private LinearLayout.LayoutParams stripLp() { LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(0, dpi(48), 1f); l.rightMargin = dpi(8); return l; }

    // 0.94.0: R wave (mV) and noise (uV, 8 to 25 Hz) of the newest reading against the same person's earlier grade A and B readings. They come from TrendSeries.loadEcg, the readings behind the Trends screen
    // (the R wave re-based for a change of scale there), which reads every report file, so it runs off the main thread and the rows appear when it is done. The result is kept for the next time the card is built.
    private static String exKey; private static double exRn = Double.NaN, exNn = Double.NaN; private static double[] exR, exN;

    private void ecgExtra(final LinearLayout box, final HealthModel.Reading r0) {
        final HealthModel.Data d = data;
        final String key = r0.file.getAbsolutePath() + "|" + r0.file.length() + "|" + (d == null || d.readings == null ? 0 : d.readings.size());
        if (key.equals(exKey) && exR != null) { fillExtra(box); return; }
        if (d == null) return;
        final long u = readingUnix(r0);
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    java.util.List<TrendSeries.EcgPoint> pts = TrendSeries.loadEcg(HealthActivity.this, d, 80);
                    java.util.List<Double> er = new java.util.ArrayList<Double>(), en = new java.util.ArrayList<Double>();
                    double rn = Double.NaN, nn = Double.NaN;
                    for (TrendSeries.EcgPoint p : pts) {                      // oldest first
                        if (p.ts == u) { rn = p.R / 1000.0; nn = p.noise; continue; }
                        if (p.ts > u || !p.good()) continue;
                        er.add(p.R / 1000.0); en.add(p.noise);
                    }
                    exR = toArr(er); exN = toArr(en); exRn = rn; exNn = nn; exKey = key;
                    runOnUiThread(new Runnable() { @Override public void run() { if (!isFinishing()) fillExtra(box); } });
                } catch (Throwable ignored) { }
            }
        }, "ecg-extra").start();
    }

    private void fillExtra(LinearLayout box) {
        try {
            box.removeAllViews();
            UxLogic.Range rR = UxLogic.range(exR, exRn), rN = UxLogic.range(exN, exNn);
            if (rR.ok()) rangeRow(box, "R wave", String.format(Locale.US, "%.2f mV", exRn), String.format(Locale.US, "%.2f to %.2f mV", rR.lo, rR.hi), rR, exRn, "readings");
            if (rN.ok()) rangeRow(box, "Noise, 8 to 25 Hz", UxLogic.num(exNn) + " \u00b5V", UxLogic.num(rN.lo) + " to " + UxLogic.num(rN.hi) + " \u00b5V", rN, exNn, "readings");
        } catch (Throwable ignored) { }
    }

    private View readingCard(final HealthModel.Reading r) {
                LinearLayout c = card(16);
                LinearLayout h = hrow();
                h.addView(tv(r.when, 15, INK, 600));
                h.addView(spacer());
                if (!"-".equals(r.grade)) {
                    String gr = r.grade.toUpperCase(Locale.UK);
                    h.addView(chipSmall("GRADE " + gr, gr.startsWith("A") || gr.startsWith("B") ? GREEN : (gr.startsWith("C") ? GOLD : MUT)));
                }
                c.addView(h);
                StringBuilder sub = new StringBuilder();
                if (!"-".equals(r.hr)) sub.append("HR ").append(r.hr).append(" bpm");
                if (!"-".equals(r.hrv)) sub.append(sub.length() > 0 ? " \u00b7 " : "").append("HRV ").append(r.hrv).append(" ms");
                // was: if (!"-".equals(r.rhythm)) sub.append(sub.length() > 0 ? " \u00b7 " : "").append(r.rhythm);      // 0.151.0 SAFELINE (was)
                if (!"-".equals(r.rhythm)) sub.append(sub.length() > 0 ? " \u00b7 " : "").append(SafeWords151.row(r.rhythm));      // 0.151.0 SAFELINE
                TextView s = tv(sub.length() == 0 ? "Open to see why" : sub.toString(), 12.5f, MUT, 400);
                s.setPadding(0, dpi(4), 0, 0);
                c.addView(s);
                c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { openReport(r.file); } });
                return c;
    }

    private View chipSmall(String s, int color) {
        TextView t = tv(s, 11, color, 600);      // 0.117.0 (F9): 11 sp (was 9.5)
        t.setLetterSpacing(0.12f);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dpi(11), dpi(5), dpi(11), dpi(5));
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(0x0DFFFFFF); g.setCornerRadius(dp(this, 13)); g.setStroke(dpi(1), 0x0FFFFFFF);
        t.setBackground(g);
        return t;
    }

    // ------------------------------------------------------------------ REST
    // 0.53.1: the Rest page shows ONE night at a time: the latest (restSel 0) or an earlier one; swipe left for the previous night, right for the next; the ‹ › buttons and the date do the same
    private int restSel = 0; private HealthModel.Data nightOwner; private final java.util.HashMap<Long, HealthModel.Data> nightCache = new java.util.HashMap<>(); private final java.util.HashSet<Long> nightMiss = new java.util.HashSet<>(); private long nightLoading = 0;
    private java.util.HashMap<Long, HealthModel.Data> nightStale = new java.util.HashMap<>();      // 0.122.0 (B122S): the earlier nights as drawn before the last refresh, shown while they are read again

    private List<TodayModel.NightStat> restNights() {
        List<TodayModel.NightStat> out = new ArrayList<>();
        if (data == null) return out;
        for (TodayModel.NightStat s : Trends.allNights(data)) if (!Double.isNaN(s.tstH)) out.add(s);
        return out;                                                   // oldest first; the latest night is last
    }

    private View restTab() {
        HealthModel.Data base = data;
        if (base == null || base.day == null || base.day.night == null) {
            LinearLayout col = screen();
            col.addView(head("Last night", "Rest", null));
            col.addView(tv("No complete night in the records yet. A night needs the strap worn through sleep with the day logger on; it shows here after the morning history pull.", 14, MUT, 400), lp(-2, -2, 16));
            addRestResearch(col, new View[1]);      // 0.71.0: the sleep research does not need a complete night
            return wrap(col);
        }
        if (nightOwner != base) { if (!nightCache.isEmpty()) nightStale = new java.util.HashMap<>(nightCache); nightCache.clear(); nightMiss.clear(); nightOwner = base; nightLoading = 0; }      // 0.122.0 (B122S): nightStale
        List<TodayModel.NightStat> all = restNights();
        if (restSel >= all.size()) restSel = Math.max(0, all.size() - 1);
        if (restSel > 0) {
            final TodayModel.NightStat tgt = all.get(all.size() - 1 - restSel);
            HealthModel.Data nd = nightCache.get(tgt.bed);
            if (nd != null) return restPage(nd, false, all);
            if (!nightMiss.contains(tgt.bed)) loadNight(tgt.bed);
            HealthModel.Data old = nightStale.get(tgt.bed);
            if (old != null) return restPage(old, false, all);      // 0.122.0 (B122S): after a refresh the night stays drawn (and the page keeps its place) until it is read again; was 'Reading that night...' (the page went to the top)
            LinearLayout col = screen();
            col.addView(head(dayName(tgt.bed), "Rest", null));
            col.addView(restNav(all, tgt.bed), lp(-1, -2, 14));
            col.addView(tv(nightMiss.contains(tgt.bed) ? "That night could not be read from the day log." : "Reading that night\u2026", 14, MUT, 400), lp(-2, -2, 16));
            return swipeWrap(col);
        }
        return restPage(base, true, all);
    }

    /** 0.71.0: the SLEEP RESEARCH section at the bottom of the Rest page: regularity, your last nights, the 24 h heart-rate rhythm, the age studies, why no sleep-age number, the twelve sources (SleepResearch.fill, the same content as the You page screen). srHead[0] gets the heading, for the cards that jump to it. */
    private void addRestResearch(LinearLayout col, View[] srHead) {
        LinearLayout srHd = new LinearLayout(this); srHd.setOrientation(LinearLayout.VERTICAL);
        srHd.addView(caps("SLEEP RESEARCH"));
        srHd.addView(tv("Regularity, body clock and the studies behind them", 12.5f, MUT, 400), lp(-2, -2, 4));
        col.addView(srHd, lp(-1, -2, 28));
        srHead[0] = srHd;
        final long nowSr = System.currentTimeMillis();
        final LinearLayout box;
        if (srBox != null && nowSr - srBoxAt < 600000L) {
            box = srBox;
            if (box.getParent() instanceof ViewGroup) ((ViewGroup) box.getParent()).removeView(box);
        } else {
            box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
            final TextView srStat = tv("Reading the last 14 days from the day log\u2026", 13, MUT, 400);
            box.addView(srStat, lp(-2, -2, 12));
            srBox = box; srBoxAt = nowSr;
            final Context appSr = getApplicationContext();
            new Thread(new Runnable() { @Override public void run() {
                RhythmData.Bundle bs = null;
                try { bs = RhythmData.bundleCached(appSr); } catch (Throwable ignored) { }
                final RhythmData.Bundle bb = bs;
                runOnUiThread(new Runnable() { @Override public void run() {
                    try { box.removeView(srStat); SleepResearch.fill(HealthActivity.this, box, bb); }
                    catch (Throwable t) { srStat.setText(UxKit.research(HealthActivity.this) ? "Could not draw the sleep research (" + t.getClass().getSimpleName() + ")." : "Part of this page did not load; the rest works."); if (srBox == box) srBox = null; }
                } });
            } }, "rest-sleep-research").start();
        }
        col.addView(box, lp(-1, -2, 0));
    }

    /** 0.71.0: scrolls the Rest page so the given heading is near the top. */
    private void scrollRestTo(View target) {
        try {
            View c0 = content.getChildAt(0);
            if (target != null && c0 instanceof ScrollView) ((ScrollView) c0).smoothScrollTo(0, Math.max(0, target.getTop() - dpi(12)));
        } catch (Throwable ignored) { }
    }

    private static String dayName(long bed) { return new SimpleDateFormat("EEEE d MMMM", Locale.UK).format(new Date(bed * 1000L)); }

    private void loadNight(final long bed) {
        if (nightLoading == bed) return;
        nightLoading = bed; final HealthModel.Data base = data; final double g = goal();
        new Thread(new Runnable() { @Override public void run() {
            final HealthModel.Data nd = HealthModel.forNight(getApplicationContext(), base, bed, g);
            runOnUiThread(new Runnable() { @Override public void run() {
                if (nightOwner != base) return;
                if (nd != null) nightCache.put(bed, nd); else nightMiss.add(bed);
                if (nightLoading == bed) nightLoading = 0;
                if (!isFinishing() && tab == 3) renderKeepScroll();      // 0.122.0 (B122S): an earlier night drawn after a refresh keeps the place (was: the top every 60 s)
            } });
        } }, "night-load").start();
    }

    private void restShift(int olderBy) {
        List<TodayModel.NightStat> all = restNights(); int ns = Math.max(0, Math.min(all.size() - 1, restSel + olderBy));
        if (ns == restSel) return;
        restSel = ns; if (tab == 3) render();
    }

    /** The date strip of the Rest page: previous night, the date (tap = latest night), next night. */
    private View restNav(final List<TodayModel.NightStat> all, long bed) {
        LinearLayout nav = hrow(); nav.setGravity(Gravity.CENTER_VERTICAL); nav.setPadding(dpi(6), dpi(4), dpi(6), dpi(4)); nav.setBackground(glass(this, 22));
        TextView prev = tv("\u2039", 26, restSel < all.size() - 1 ? INK : 0xFF4A5362, 400); prev.setGravity(Gravity.CENTER);
        prev.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { restShift(1); } });
        nav.addView(prev, new LinearLayout.LayoutParams(dpi(52), dpi(48)));
        LinearLayout mid = new LinearLayout(this); mid.setOrientation(LinearLayout.VERTICAL); mid.setGravity(Gravity.CENTER);
        TextView lab = tv(new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date(bed * 1000L)), 16, INK, 600); lab.setGravity(Gravity.CENTER); mid.addView(lab);
        TextView sub = tv(restSel == 0 ? "latest night" : "night " + (all.size() - restSel) + " of " + all.size() + "  \u00b7  tap for the latest", 11, MUT, 400); sub.setGravity(Gravity.CENTER); mid.addView(sub);
        mid.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { restShift(-restSel); } });
        nav.addView(mid, new LinearLayout.LayoutParams(0, dpi(48), 1f));
        TextView next = tv("\u203a", 26, restSel > 0 ? INK : 0xFF4A5362, 400); next.setGravity(Gravity.CENTER);
        next.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { restShift(-1); } });
        nav.addView(next, new LinearLayout.LayoutParams(dpi(52), dpi(48)));
        return nav;
    }

    /** A scroll view that turns a quick horizontal swipe into night navigation: left = the previous (older) night, right = the next (newer) one. */
    private View swipeWrap(LinearLayout col) {
        ScrollView sv = new ScrollView(this) {
            private float x0, y0; private long t0;
            @Override public boolean dispatchTouchEvent(MotionEvent ev) {
                int a = ev.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) { x0 = ev.getX(); y0 = ev.getY(); t0 = ev.getEventTime(); }
                else if (a == MotionEvent.ACTION_UP && ev.getEventTime() - t0 < 800) {
                    float dx = ev.getX() - x0, dy = ev.getY() - y0;
                    if (Math.abs(dx) > dpi(90) && Math.abs(dx) > 1.7f * Math.abs(dy)) { if (dx < 0) restShift(1); else restShift(-1); return true; }
                }
                return super.dispatchTouchEvent(ev);
            }
        };
        sv.setFillViewport(true); sv.setVerticalScrollBarEnabled(false); sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        return sv;
    }

    private View restPage(final HealthModel.Data d, boolean latest, List<TodayModel.NightStat> all) {
        LinearLayout col = screen();
        final View[] srHead = new View[1];      // 0.71.0: the SLEEP RESEARCH heading, for the two cards that jump to it
        SleepNight.Night n = d.day.night;
        double goal = goal();
        // was: col.addView(head(latest ? "Last night" : dayName(n.bedTs), "Rest", chip(hhmm(n.bedTs) + " to " + hhmm(n.endTs), 0)));      // 0.155.0 NIGHTAGE (was)
        col.addView(head(latest ? nightWord155(n) : dayName(n.bedTs), "Rest", chip(hhmm(n.bedTs) + " to " + hhmm(n.endTs), 0)));      // 0.155.0 NIGHTAGE
        col.addView(restNav(all, n.bedTs), lp(-1, -2, 14));
        try { View lv = latest ? LightGate.button(this, d, "night") : null; if (lv != null) col.addView(lv, lp(-1, dpi(48), 4)); } catch (Throwable ignored) { }      // 0.151.0 LIGHT: the latest night only
        View rangeC = null;
        try {                                                                  // 0.61.0: this night against the earlier ones (up to 30 before it)
            int k = nightIdx(all, n.bedTs);
            if (k >= 0) {
                TodayModel.NightStat q = all.get(k);
                double rm = q.rmssd > 0 ? q.rmssd : Double.NaN;
                UxLogic.Range rT = UxLogic.nightRange(all, k, 0, n.tstH), rH = UxLogic.nightRange(all, k, 1, q.hrLow5), rV = UxLogic.nightRange(all, k, 2, rm);      // 0.122.0 (B122-R): THE usual (UsualRule)
                String ans = UxLogic.restAnswer(n.tstH, rT, q.hrLow5, rH, rm, rV);
                if (ans != null) col.addView(answerLine(ans), lp(-1, -2, 12));
                rangeC = rangeCard(n.tstH, rT, q.hrLow5, rH, rm, rV);
            }
        } catch (Throwable ignored) { }
        int rs = Math.min(screenW(), dpi(340));
        double need = Math.min(1.0, n.tstH / goal);
        final List<StageRingLayout.Block> nightB = nightBlocks(d);      // 0.119.0: the night round the sphere as a radial hypnogram (NightRingView), the same blocks as THE WHOLE NIGHT below
        View ring = nightRing(d, HealthModel.hm(n.tstH).replace(" ", ""), (float) need, nightB, true);
        LinearLayout.LayoutParams rp = lp(rs, rs, 0);
        rp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(ring, rp);
        double diff = n.tstH - goal;
        TextView chipT = chip((diff < 0 ? HealthModel.hm(-diff) + " under" : HealthModel.hm(diff) + " over"), 0);
        chipT.setTextColor(0xFFBFE6FF);
        LinearLayout.LayoutParams cp = lp(-2, -2, -8);
        cp.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(chipT, cp);
        TextView capt = tv("the sphere lights up to your need \u00b7 " + HealthModel.hm(goal), 12, MUT, 400);
        capt.setGravity(Gravity.CENTER);
        col.addView(capt, lp(-1, -2, 8));
        if (!Double.isNaN(n.wasoMin) && n.woke5 >= 0) { TextView wl = tv(SleepNight.wakeLine(n), 13.5f, INK, 400); wl.setGravity(Gravity.CENTER); wl.setLineSpacing(0, 1.2f); col.addView(wl, lp(-1, -2, 10)); }      // 0.121.0 (SLP60)
        if (n.partial) { TextView pt = tv(SleepNight.partialNote(n), 12.5f, GOLD, 400); pt.setGravity(Gravity.CENTER); col.addView(pt, lp(-1, -2, 6)); }      // 0.122.0 (F5): the strap did not log part of the night
        if (!nightB.isEmpty()) { col.addView(stageChips(d.stageSecs, nightB, hatchMode(d)), lp(-1, -2, 12)); TextView slg = tv(StageRingLayout.ringLegend(UxKit.research(this), StageRingLayout.unsurePct(nightB), hatchMode(d)), 11.5f, MUT, 400); slg.setLineSpacing(0, 1.2f); slg.setGravity(Gravity.CENTER_HORIZONTAL); col.addView(slg, lp(-1, -2, 8)); }
        if (!nightB.isEmpty() && d.stagesFromV3 && d.stagesV3 != null) { String bsl = StageRingLayout.beatSourceLine(d.stagesV3.sources); if (bsl != null) { TextView bst = tv(bsl, 11.5f, MUT, 400); bst.setLineSpacing(0, 1.2f); bst.setGravity(Gravity.CENTER_HORIZONTAL); col.addView(bst, lp(-1, -2, 6)); } }      // 0.145.0 REM: which beats staged the night (agent remhrv: the beat source moves REM by up to 10 points)
        if (!nightB.isEmpty() && d.stagesFromV3 && Stager2Night.isStager2(d.stagesV3)) { TextView s2t = tv(Stager2Night.userLine(), 11.5f, MUT, 400); s2t.setLineSpacing(0, 1.2f); s2t.setGravity(Gravity.CENTER_HORIZONTAL); col.addView(s2t, lp(-1, -2, 6)); }      // 0.149.0 U: a night without the chest strap: where its stages and sleep start come from (plain words, no accuracy claim beyond them)
        if (d.day.napH > 0) { TextView napT = tv("Nap " + HealthModel.hmShort((long) (d.day.napH * 3600)), 13, BLUE, 600); napT.setGravity(Gravity.CENTER); col.addView(napT, lp(-1, -2, 12)); }
        if (rangeC != null) col.addView(rangeC, lp(-1, -2, 12));
        long tot = 0;
        for (long s : d.stageSecs) tot += s;
        LinearLayout sh = card(16);
        LinearLayout hh = hrow();
        hh.addView(caps("THE SHAPE OF IT"));
        // was: hh.addView(spacer());      // 0.155.0 SCREENS (was)
        // was: hh.addView(tv(hhmm(n.bedTs) + " to " + hhmm(n.endTs), 12, MUT, 400));      // 0.155.0 SCREENS (was)
        hh.addView(atEnd(tv(hhmm(n.bedTs) + " to " + hhmm(n.endTs), 12, MUT, 400)), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
        sh.addView(hh);
        if (tot > 0) {
            sh.addView(stageBar(d.stageSecs), lp(-1, dpi(10), 12));
            TextView lg = tv("Deep " + HealthModel.hmShort(d.stageSecs[HealthModel.DEEP]) + " \u00b7 REM " + HealthModel.hmShort(d.stageSecs[HealthModel.REM]) + " \u00b7 Light " + HealthModel.hmShort(d.stageSecs[HealthModel.LIGHT]) + " \u00b7 estimate", 12, MUT, 400);
            lg.setPadding(0, dpi(8), 0, 0);
            sh.addView(lg);
            TextView sn = tv(n.stagerApplied && d.stagesFromV3 ? "Light, deep and REM add up to the asleep time. Awake is the rest of the time in bed: settling in, and awake after you first fell asleep. Stages are an estimate from heart rate, movement and beat intervals."
                    : "Stages are an estimate from heart rate, movement and beat intervals. The asleep time above uses the strap's sleep state with quiet stretches credited, so the two can differ by 20 to 30 minutes.", 11.5f, MUT, 400);      // 0.121.0
            sh.addView(sn, lp(-1, -2, 8));
        } else {
            sh.addView(tv("The night was too short to stage.", 13, MUT, 400), lp(-2, -2, 10));
        }
        expandable("r_shape", sh, new Filler() { @Override public void fill(LinearLayout p) { fillShapePanel(p); } });
        col.addView(sh, lp(-1, -2, 12));

        if (tot > 0) {
            LinearLayout wn = card(16);
            LinearLayout wh = hrow();
            wh.addView(caps("THE WHOLE NIGHT"));
            wh.addView(spacer());
            wh.addView(chipSmall("ESTIMATE", GOLD));
            wn.addView(wh);
            wn.addView(new HypnogramView(this, nightB, d.binStart, n.endTs > d.binStart ? n.endTs : d.binStart + 300L * d.binStage.length), lp(-1, dpi(156), 10));      // 0.119.0: was StageFlowView
            long[] s = d.stageSecs;
            String[] nm = {"AWAKE", "REM", "LIGHT", "DEEP"};
            int[] idx = {HealthModel.WAKE, HealthModel.REM, HealthModel.LIGHT, HealthModel.DEEP};
            for (int i = 0; i < 4; i++) {
                LinearLayout r = hrow();
                TextView a = tv(nm[i], 11, MUT, 600);
                a.setLetterSpacing(0.14f);
                a.setMinWidth(dpi(58)); a.setPadding(0, 0, dpi(6), 0); a.setMaxLines(1);      // 0.119.0: at least 58 dp, wider at a bigger text size (was fixed: AWAKE ran into the pips at 1.3)
                r.addView(a, new LinearLayout.LayoutParams(-2, -2));
                r.addView(pips((float) s[idx[i]] / tot, STAGE[idx[i]]), new LinearLayout.LayoutParams(0, dpi(6), 1f));
                TextView pc = tv(Math.round(100.0 * s[idx[i]] / tot) + "%", 12, STAGE[idx[i]], 400);
                pc.setGravity(Gravity.END);
                r.addView(pc, new LinearLayout.LayoutParams(dpi(44), -2));
                TextView tm = tv(HealthModel.hmShort(s[idx[i]]), 15, INK, 300);
                tm.setGravity(Gravity.END);
                r.addView(tm, new LinearLayout.LayoutParams(dpi(48), -2));
                wn.addView(r, lp(-1, dpi(30), i == 0 ? 8 : 0));
            }
            TextView note = tv(StageRingLayout.hypnoLegend(UxKit.research(this), StageRingLayout.unsurePct(nightB), hatchMode(d)), 11, MUT, 400);      // 0.119.0: hatched where less certain, and the plain note
            note.setLineSpacing(0, 1.2f);
            note.setPadding(0, dpi(10), 0, 0);
            wn.addView(note);
            expandable("r_night", wn, new Filler() { @Override public void fill(LinearLayout p) { fillWholeNightPanel(p); } });
            col.addView(wn, lp(-1, -2, 12));
        }
        // ---- 0.54.0: the strap's beat intervals for this night (500 ms filler, repeated beats, coverage) and the sleep-regularity card
        {
            final LinearLayout rrc = card(16);
            LinearLayout rrh = hrow();
            // was: rrh.addView(caps("OVERNIGHT BEAT INTERVALS"));      // 0.155.0 SCREENS (was)
            rrh.addView(caps("OVERNIGHT BEAT INTERVALS"), new LinearLayout.LayoutParams(0, -2, 1f));      // 0.155.0 SCREENS
            // was: rrh.addView(spacer());      // 0.155.0 SCREENS (was)
            final TextView rrBadge = tv("checking\u2026", 12, MUT, 600);
            rrh.addView(rrBadge);
            rrc.addView(rrh);
            final TextView rrBody = tv("Checking the strap's beat intervals for this night.", 12.5f, MUT, 400);
            rrBody.setLineSpacing(0, 1.25f);
            rrc.addView(rrBody, lp(-2, -2, 8));
            col.addView(rrc, lp(-1, -2, 12));
            final long bedF = n.bedTs, endF = n.endTs; final double storedRm = n.rmssd, allRm = n.rmssdAll, keptPct = n.rrKeptPct; final Context appc = getApplicationContext();
            // 0.135.0 (STABILITY): single flight (a whole night of r18 per load): a render while one runs leaves its load as rrNext, run when the running one ends
            final Runnable rrLoad = new Runnable() { @Override public void run() {
                rrBusy = true;
                new Thread(new Runnable() { @Override public void run() {
                    RrHygiene.Result rr0;
                    try { rr0 = TrustData.nightRr(appc, bedF, endF); } finally { rrBusy = false; }
                    final RrHygiene.Result rr = rr0;
                    runOnUiThread(new Runnable() { @Override public void run() {
                        if (isFinishing()) return;
                        if (rrNext != null && !rrBusy) { Runnable nx = rrNext; rrNext = null; nx.run(); }      // 0.135.0 (STABILITY): the newest card's load
                        rrBadge.setText(rr.badge()); rrBadge.setTextColor(rr.grade == 1 ? GREEN : rr.grade == 2 ? BLUE : rr.grade == 3 ? GOLD : MUT);
                        rrBody.setText(rr.line() + "\nOvernight RMSSD (optical): stored figure " + (Double.isNaN(storedRm) ? "-" : Math.round(storedRm) + " ms")
                                + ", from seconds the strap does not mark as degraded or pulse-lock-lost" + (Double.isNaN(keptPct) ? "" : " (" + Math.round(keptPct) + " % of the intervals)")
                                + (Double.isNaN(allRm) ? "" : "; with every second " + Math.round(allRm) + " ms")
                                + ". The 500 ms filler does not change the stored figure (checked on 23 sleeps of this strap). Recovery uses the stored figure.");
                    } });
                } }, "night-rr").start();
            } };
            if (rrBusy) rrNext = rrLoad; else rrLoad.run();
            rrc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { scrollRestTo(srHead[0]); } });      // 0.71.0: the research is on this page

            final LinearLayout src = card(16);
            LinearLayout srh = hrow();
            srh.addView(caps("SLEEP REGULARITY"));
            srh.addView(spacer());
            final TextView srVal = tv("\u2026", 20, INK, 300);
            srh.addView(srVal);
            src.addView(srh);
            final TextView srBody = tv("Reading the last 14 days.", 12.5f, MUT, 400);
            srBody.setLineSpacing(0, 1.25f);
            src.addView(srBody, lp(-2, -2, 6));
            src.addView(tv("Tap to jump to the sleep research at the bottom of this page", 12, BLUE, 400), lp(-2, -2, 8));
            col.addView(src, lp(-1, -2, 12));
            src.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { scrollRestTo(srHead[0]); } });
            // 0.135.0 (STABILITY): single flight (RhythmData.bundleCached is synchronized: each extra thread only queued behind it): a render while one runs leaves its load as sriNext
            final Runnable sriLoad = new Runnable() { @Override public void run() {
                sriBusy = true;
                new Thread(new Runnable() { @Override public void run() {
                    RhythmData.Bundle bb0;
                    try { bb0 = RhythmData.bundleCached(appc); } finally { sriBusy = false; }
                    final RhythmData.Bundle bb = bb0;
                    runOnUiThread(new Runnable() { @Override public void run() {
                        if (isFinishing()) return;
                        if (sriNext != null && !sriBusy) { Runnable nx = sriNext; sriNext = null; nx.run(); }      // 0.135.0 (STABILITY): the newest card's load
                        if (bb == null || bb.sri == null || Double.isNaN(bb.sri.sri)) { srVal.setText("\u2014"); srBody.setText("Needs two days with minutes logged a day apart. " + (bb == null || bb.sri == null ? 0 : bb.sri.validMinutes) + " minutes logged in the last 14 days."); return; }
                        srVal.setText(String.format(Locale.UK, "%.0f", bb.sri.sri));
                        // was: srBody.setText(SleepRegularity.describe(bb.sri.sri) + (Double.isNaN(bb.sri.midSd) ? "" : ". Mid-sleep moves by " + Math.round(bb.sri.midSd) + " min (SD) over " + bb.sri.nights.size() + " nights") + ". UK Biobank: 5th percentile 41, median 60, 95th percentile 75.");      // 0.155.0 RESTSAME (was)
                        srBody.setText(SleepRegularity.describe(bb.sri.sri) + (Double.isNaN(SleepRegularity.withNights(bb.sri, bb.nights).midSd) ? "" : ". Mid-sleep moves by " + Math.round(SleepRegularity.withNights(bb.sri, bb.nights).midSd) + " min (SD) over " + bb.sri.nights.size() + " nights") + ". UK Biobank: 5th percentile 41, median 60, 95th percentile 75.");      // 0.155.0 RESTSAME
                    } });
                } }, "sleep-reg").start();
            } };
            if (sriBusy) sriNext = sriLoad; else sriLoad.run();
        }
        col.addView(rowCard("The ring is " + Math.round(100 * need) + "% closed. See what the night was made of", "Stages are estimates from heart rate and movement", null), lp(-1, -2, 14));
        LinearLayout ringc = explainerCard("ABOUT THE RING", "What it fills towards and how the stages are estimated");
        final double goalF = goal;
        expandable("r_ring", ringc, new Filler() { @Override public void fill(LinearLayout p) { rows(p, Explain.sleepRing(goalF)); } });
        col.addView(ringc, lp(-1, -2, 10));

        LinearLayout w = card(16);
        w.addView(caps("YOUR LAST SEVEN"));
        w.addView(new WeekBarsView(this, d.lastSeven, d.lastSevenBed, goal), lp(-1, dpi(140), 12));
        expandable("r_week", w, new Filler() { @Override public void fill(LinearLayout p) { fillSleepWeekPanel(p); } });
        col.addView(w, lp(-1, -2, 12));

        if (tot > 0) {
            // 0.34.0: stage confidence and age check, architecture, and the by-night screen
            final double ageF = HrProfile.age(this);      // 0.122.0: the profile's age (year of birth)
            LinearLayout cf = card(16); cf.addView(caps("STAGE CONFIDENCE AND AGE CHECK"));
            final Boolean maleB = Boolean.valueOf(getSharedPreferences("healthspan", MODE_PRIVATE).getBoolean("male", true));      // 0.120.0: SL8's deep band by sex (Healthspan's setting and default)
            for (String[] row : SleepArch.confidenceRows(d, ageF, sureBins(d), maleB)) { if (row[0].equals("Reading")) note(cf, row[1]); else kv(cf, row[0], row[1]); }      // 0.119.0 review: the same agreement rule as the ring and the agree rows
            // was: if (d.stagesFromV3) note(cf, "Totals are the app's estimate (sleep stager V3: heart rate, the strap's beat intervals and movement, fitted on 195 lab sleep studies, no clock). Minutes at 60 % confidence or more are where the method rates its stage at 60 % or more; on lab nights such epochs were right 72 % of the time, the others 50 %. Usual ranges: lab sleep studies scored to today's rules - deep at 40-59 men 3 to 25 % of sleep (typical 13), women 5 to 28 % (typical 17); 10-30 % younger, 1-22 % from 60; REM 12 to 28 %; 146 lab nights at a mean age of 54 had deep at a median of 24 % and REM 19 %. Read changes between nights rather than totals.");      // 0.149.0 U (was)
            if (d.stagesFromV3) note(cf, Stager2Night.isStager2(d.stagesV3) ? Stager2Night.STAGES_NOTE : "Totals are the app's estimate (sleep stager V3: heart rate, the strap's beat intervals and movement, fitted on 195 lab sleep studies, no clock). Minutes at 60 % confidence or more are where the method rates its stage at 60 % or more; on lab nights such epochs were right 72 % of the time, the others 50 %. Usual ranges: lab sleep studies scored to today's rules - deep at 40-59 men 3 to 25 % of sleep (typical 13), women 5 to 28 % (typical 17); 10-30 % younger, 1-22 % from 60; REM 12 to 28 %; 146 lab nights at a mean age of 54 had deep at a median of 24 % and REM 19 %. Read changes between nights rather than totals.");      // 0.149.0 U: a STAGER2 night gets its own note (with the dataset credits), not V3's
            else note(cf, "Totals are the app's estimate from heart rate and movement. Agreed minutes are where a second estimate gives the same stage (the all-sensor estimate when it ran, otherwise a second pass with the strap's beat intervals). Usual ranges (0.119.0): lab sleep studies scored to today's rules, men and women together - deep 3 to 28 % of sleep at 40-59 (10-30 % younger, 1-22 % from 60), REM 12 to 28 %; 146 lab nights at a mean age of 54 had deep at a median of 24 % and REM 19 %. On this strap the staging tends to over-call deep and REM, so read changes between nights rather than totals.");
            col.addView(cf, lp(-1, -2, 12));
            LinearLayout ar = card(16); ar.addView(caps(latest ? "ARCHITECTURE: LAST NIGHT" : "ARCHITECTURE: " + new SimpleDateFormat("EEE d MMM", Locale.UK).format(new Date(n.bedTs * 1000L)).toUpperCase(Locale.UK)));
            // was: for (String[] row : SleepArch.architectureRows(d, n.bedTs, n.endTs)) { if (row[0].equals("Read with care")) note(ar, row[1]); else kv(ar, row[0], row[1]); }      // 0.146.0 E1REM (was)
            for (String[] row : SleepArch.architectureRows(this, d, n.bedTs, n.endTs)) { if (row[0].equals("Read with care")) note(ar, row[1]); else kv(ar, row[0], row[1]); }      // 0.146.0 E1REM: the Context form keeps this night's REM latency in the cache and shows the 14-night median
            col.addView(ar, lp(-1, -2, 12));
            col.addView(pillButton("Sleep architecture by night and alcohol check", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { if (data != null) SleepArch.show(HealthActivity.this, data); } }), lp(-1, dpi(48), 8));
        }
        if (d.day.spo2 != null && d.day.spo2.validWindows > 0) {
            LinearLayout so = card(16);
            LinearLayout sh2 = hrow();
            sh2.addView(caps("SPO2 \u00b7 STRAP ESTIMATE"));
            sh2.addView(spacer());
            sh2.addView(tv(d.day.spo2.median + "%", 20, 0xFF46E0C8, 300));
            so.addView(sh2);
            so.addView(new SpoView(this, d.spo2Windows), lp(-1, dpi(96), 10));
            TextView t = tv(d.day.spo2.validWindows + " windows, " + d.day.spo2.min + " to " + d.day.spo2.max + "%. Windows below 94 %: " + Spo2.belowText(d.day.spo2, d.day.spo2.below94) + ". A count of 30-s windows, not time below 94 %. Not calibrated against an oximeter.", 12, MUT, 400);      // 0.122.0
            t.setPadding(0, dpi(8), 0, 0);
            so.addView(t);
            // 0.146.0 SPO2NIGHT begin
            if (UxKit.research(this) && n != null && n.spo2Night != null && !n.spo2Night.windows.isEmpty()) { TextView s8 = tv(n.spo2Night.text, 12, MUT, 400); s8.setLineSpacing(0, 1.2f); s8.setPadding(0, dpi(8), 0, 0); so.addView(s8); }      // A8: the night line of the strap's windows (Spo2Night), research mode
            if (UxKit.research(this) && !BuildConfig.COPY_H && n != null) addPhoneSpo2(so, n.bedTs, n.endTs);      // A7: the phone's SpO2 beside the strap's, only where this night's catches left red / infrared rows
            // 0.146.0 SPO2NIGHT end
            expandable("r_spo2", so, new Filler() { @Override public void fill(LinearLayout p) { fillSpo2Panel(p); } });
            col.addView(so, lp(-1, -2, 12));
        }
        try { NightChestCard.add(this, col, n); } catch (Throwable ignored) { }      // 0.151.0 CHEST: 'BREATHING AND POSITION, CHEST BELT', only on nights with an hour or more of H10 chest acceleration
        if (UxKit.research(this)) NightPerfusion.add(this, col, n.bedTs, n.endTs);      // 0.122.0 (B122-N2): 'Pulse-wave snapshots: N · perfusion vs usual' + chart, only with 3 runs or more
        try { NightCpc.add(this, col, n.bedTs, n.endTs); } catch (Throwable ignored) { }      // 0.145.0 REM: 'HEART-BREATHING COUPLING · H10 · RESEARCH' (SleepCpc), only on nights with 2 h or more of H10 ECG
        // ---- this week: average sleep, sleep debt and bedtime spread
        List<TodayModel.NightStat> wk = Trends.allNights(d);
        if (wk.size() >= 2) {
            LinearLayout wc = card(16);
            wc.addView(caps("THIS WEEK"));
            TextView wt = tv(Trends.weekSummary(wk, goal()), 13, INK, 400);
            wt.setLineSpacing(0, 1.25f);
            wt.setPadding(0, dpi(8), 0, 0);
            wc.addView(wt);
            wc.addView(tv("Tap for the trends", 12, BLUE, 400), lp(-2, -2, 8));
            wc.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { if (data != null) Trends.show(HealthActivity.this, data); } });
            col.addView(wc, lp(-1, -2, 12));
        }
        addRestResearch(col, srHead);      // 0.71.0
        View pv = swipeWrap(col);
        if (restSel + 1 < all.size()) { TodayModel.NightStat nx = all.get(all.size() - 2 - restSel); if (!nightCache.containsKey(nx.bed) && !nightMiss.contains(nx.bed) && nightLoading == 0) prefetchNight(nx.bed); }
        return pv;
    }

    // 0.146.0 SPO2CALC begin
    /** 0.146.0 (A7): the phone's SpO2 from the strap's red / infrared light of this night's catches, beside the strap's byte 82 on the same seconds, always 'formula not yet checked'
     *  (Spo2Calc: no better than a constant 100 on the one held window). Read only, on a low-priority worker; the line stays hidden when the night has no such seconds. */
    private void addPhoneSpo2(LinearLayout card, final long bed, final long end) {
        final TextView t = tv("", 12, MUT, 400); t.setLineSpacing(0, 1.2f); t.setPadding(0, dpi(8), 0, 0); t.setVisibility(View.GONE); card.addView(t);
        final Context app = getApplicationContext();
        Thread th = new Thread(new Runnable() { @Override public void run() {
            String s = null;
            try { s = phoneSpo2Line(app.getExternalFilesDir(null), DayLog.db(app), bed, end); } catch (Throwable ignored) { }
            final String line = s;
            if (line == null) return;
            runOnUiThread(new Runnable() { @Override public void run() { if (isFinishing() || isDestroyed()) return; t.setText(line); t.setVisibility(View.VISIBLE); } });
        } }, "spo2-calc");
        th.setDaemon(true); th.setPriority(Thread.MIN_PRIORITY); th.start();
    }
    /** The A7 line of a night, null without phone values: Spo2Calc rows (ts, rec_idx, r, r_4s, est_4s, pct_4s, note) of spo2_calc*.csv and test_*_spo2_calc.csv in dir with ts in [bed, end]
     *  and a value (one per second), their median as Spo2Calc.text gives it, then the strap's byte 82 (70-100) of r18 on the same seconds: its median and the share within 1 point. */
    static String phoneSpo2Line(java.io.File dir, android.database.sqlite.SQLiteDatabase db, long bed, long end) throws Exception {
        java.io.File[] fs = dir == null ? null : dir.listFiles(); if (fs == null) return null;
        java.util.TreeMap<Long, Integer> sec = new java.util.TreeMap<>();
        for (java.io.File f : fs) {
            String nm = f.getName();
            if (!nm.endsWith(".csv") || !(nm.startsWith(SPO2CALC_FILE) || (nm.startsWith("test_") && nm.endsWith("_" + SPO2CALC_FILE + ".csv"))) || f.lastModified() < bed * 1000L || f.length() > 20_000_000L) continue;
            java.io.BufferedReader r = new java.io.BufferedReader(new java.io.FileReader(f));
            try {
                for (String ln = r.readLine(); ln != null; ln = r.readLine()) {
                    String[] p = ln.split(",", -1); if (p.length < 6) continue;
                    long ts; int pct;
                    try { ts = Long.parseLong(p[0].trim()); pct = Integer.parseInt(p[5].trim()); } catch (NumberFormatException e) { continue; }
                    if (ts >= bed && ts <= end && pct >= 0 && !sec.containsKey(ts)) sec.put(ts, pct);
                }
            } finally { r.close(); }
        }
        if (sec.isEmpty()) return null;
        java.util.Map<Long, Integer> strap = new java.util.HashMap<>();
        if (db != null) {
            android.database.Cursor q = db.rawQuery("SELECT ts, b82 FROM r18 WHERE ts BETWEEN ? AND ?", new String[] { String.valueOf(sec.firstKey()), String.valueOf(sec.lastKey()) });
            try { while (q.moveToNext()) strap.put(q.getLong(0), q.getInt(1)); } finally { q.close(); }
        }
        return phoneSpo2Text(sec, strap);
    }

    /** FIX146 (review NIT 1): the A7 line from the phone's seconds and the strap's byte 82 by second: the phone's value only beside the strap's on the SAME seconds (70-100); with no
     *  such second the line says so and shows no phone value. Pure. */
    static String phoneSpo2Text(java.util.SortedMap<Long, Integer> phone, java.util.Map<Long, Integer> strapB82) {
        if (phone == null || phone.isEmpty()) return null;
        Spo2Calc.Result res = new Spo2Calc.Result(); List<Integer> strap = new ArrayList<>(); int within = 0;
        for (java.util.Map.Entry<Long, Integer> e : phone.entrySet()) {
            Integer b = strapB82 == null ? null : strapB82.get(e.getKey());
            if (b == null || b < Spo2Calc.PCT_LO || b > Spo2Calc.PCT_HI) continue;
            Spo2Calc.Sec x = new Spo2Calc.Sec(); x.ts = e.getKey(); x.pct = e.getValue(); res.secs.add(x); strap.add(b); if (Math.abs(e.getValue() - b) <= 1) within++;
        }
        if (strap.isEmpty()) return "Red / infrared catches this night: " + phone.size() + " seconds; the strap gave no 70-100 value on those seconds, so the phone's estimate (" + Spo2Calc.LABEL + ") is not shown. Research only.";
        List<Integer> ph = new ArrayList<>(); for (Spo2Calc.Sec x : res.secs) ph.add(x.pct);
        res.median = Spo2Calc.medianInt(ph);
        String st = String.format(Locale.UK, " beside the strap's own value on the same %d seconds: %d %% (phone within 1 point in %.0f %%)", strap.size(), Spo2Calc.medianInt(strap), 100.0 * within / strap.size());
        return "Red / infrared catches this night: " + Spo2Calc.text(res) + st + ". Research only: the phone's formula is not checked against the strap or an oximeter.";
    }
    static final String SPO2CALC_FILE = "spo2_calc";
    // 0.146.0 SPO2CALC end
    /** Reads the next older night in the background so the next swipe is instant (no redraw when it arrives). */
    private void prefetchNight(final long bed) {
        nightLoading = bed; final HealthModel.Data base = data; final double g = goal();
        new Thread(new Runnable() { @Override public void run() {
            final HealthModel.Data nd = HealthModel.forNight(getApplicationContext(), base, bed, g);
            runOnUiThread(new Runnable() { @Override public void run() { if (nightOwner != base) return; if (nd != null) nightCache.put(bed, nd); else nightMiss.add(bed); if (nightLoading == bed) nightLoading = 0; } });
        } }, "night-prefetch").start();
    }

    /** Segments for the ring: {stage, from, to, sure}. Fractions of the closed part of the ring, merged and de-confettied. */
    private List<float[]> ringSegments(HealthModel.Data d, double need) {
        List<float[]> out = new ArrayList<>();
        int n = d.binStage.length;
        if (n == 0) return out;
        int[] sm = new int[n];
        for (int i = 0; i < n; i++) {
            int[] c = new int[4];
            for (int k = Math.max(0, i - 1); k <= Math.min(n - 1, i + 1); k++) if (d.binStage[k] >= 0) c[d.binStage[k]]++;
            int best = d.binStage[i] >= 0 ? d.binStage[i] : HealthModel.LIGHT, bc = c[best];
            for (int k = 0; k < 4; k++) if (c[k] > bc) { bc = c[k]; best = k; }
            sm[i] = best;
        }
        int i = 0;
        while (i < n) {
            int j = i;
            double sure = 0;
            while (j + 1 < n && sm[j + 1] == sm[i]) j++;
            boolean[] okb = sureBins(d); for (int k = i; k <= j; k++) sure += okb != null && k < okb.length && okb[k] ? 1 : 0;      // 0.119.0: same rule as the ring hatching
            out.add(new float[] {sm[i], (float) (need * i / n), (float) (need * (j + 1) / n), sure / (j - i + 1) >= 0.5 ? 1f : 0f});
            i = j + 1;
        }
        return out;
    }

    private View stageBar(final long[] s) {
        return new View(this) {
            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight(), gap = dp(getContext(), 3), x = 0;
                long tot = s[HealthModel.DEEP] + s[HealthModel.REM] + s[HealthModel.LIGHT];
                if (tot == 0) return;
                int[] order = {HealthModel.DEEP, HealthModel.REM, HealthModel.LIGHT};
                float usable = w - 2 * gap;
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (int k : order) {
                    float wi = usable * s[k] / tot;
                    p.setColor(STAGE[k]);
                    cv.drawRoundRect(new RectF(x, 0, x + wi, h), dp(getContext(), 3), dp(getContext(), 3), p);
                    x += wi + gap;
                }
            }
        };
    }

    private View pips(final float frac, final int color) {
        return new View(this) {
            @Override protected void onDraw(Canvas cv) {
                float w = getWidth(), h = getHeight(), gap = dp(getContext(), 3);
                int n = 14, on = Math.round(frac * n);
                float pw = (w - gap * (n - 1)) / n;
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                for (int i = 0; i < n; i++) {
                    p.setColor(alpha(color, i < on ? 1f : 0.14f));
                    cv.drawRoundRect(new RectF(i * (pw + gap), 0, i * (pw + gap) + pw, h), h / 2f, h / 2f, p);
                }
            }
        };
    }

    // ------------------------------------------------------------------ YOU
    private View youTab() {
        LinearLayout col = screen();
        HealthModel.Data d = data;
        col.addView(head("Strap, logger and settings", "You", null));
        try {                                                                  // 0.61.0
            LinkState.Info yli = MainActivity.linkState(this);
            long yAge = d != null && d.day != null && d.day.newestTs > 0 ? Math.max(0L, System.currentTimeMillis() / 1000L - d.day.newestTs) : -1L;
            col.addView(answerLine(UxLogic.youAnswer(DayLog.enabled(this), yli.level, d == null || d.day == null ? Double.NaN : d.day.loggedH, uxIssues(yli, yAge).size())), lp(-1, -2, 12));
        } catch (Throwable ignored) { }
        float logged = d == null || d.day == null ? 0f : (float) d.day.loggedH;
        View av = avatar(Math.min(1f, logged / 24f));
        LinearLayout.LayoutParams ap = lp(dpi(120), dpi(120), 6);      // 0.67.0: smaller, so the menus start higher up
        ap.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(av, ap);
        TextView nm = tv(name(), 22, INK, 400);
        nm.setGravity(Gravity.CENTER);
        col.addView(nm, lp(-1, -2, 4));
        TextView cap = tv(String.format(Locale.UK, "%.1f h logged in the last 24", logged), 12.5f, MUT, 400);
        cap.setGravity(Gravity.CENTER);
        col.addView(cap, lp(-1, -2, 6));
        navGs.clear();                                                        // 0.67.0: this page's drop-down groups are rebuilt with it
        col.addView(sectionHead("HELP AND SEARCH", null), lp(-1, -2, 14));
        col.addView(rowCard("Quick guide", "What the tabs and the ring colours mean, in plain words", new View.OnClickListener() { @Override public void onClick(View v) { QuickGuide.show(HealthActivity.this); } }), lp(-1, -2, 8));      // 0.55.0

        final LinearLayout findHolder = new LinearLayout(this); findHolder.setOrientation(LinearLayout.VERTICAL); col.addView(findHolder, lp(-1, -2, 12));      // 0.64.0: Find and the wellbeing / insight shortcuts, filled at the end
        col.addView(sectionHead("SETTINGS", "settings"), lp(-1, -2, 22));      // 0.67.0: headers and drop-down groups
        // 0.107.0 (settings clean-up): this copy's card first, then the groups in the order Everyday, Multi-strap runs, ECG readings, ECG graph,
        // Alerts and strap link, Your numbers, Display, Research and tests. Every preference key and default is as in 0.106.0; only rows and labels moved.
        followLock = false;
        try { followLock = CopyB.B && FollowerLink.locked(this); } catch (Throwable ignored) { }      // 0.108.0: copy A keeps this copy on its settings
        if (followLock) { try { col.addView(followBanner(), lp(-1, -2, 4)); } catch (Throwable ignored) { } }
        try { col.addView(copyCard(), lp(-1, -2, followLock ? 8 : 4)); } catch (Throwable ignored) { }
        final boolean res = UxKit.research(this);      // 0.117.0 (F4): Simple mode hides the research rows (Labels.TABLE flag R); Research shows every 0.116.0 row
        try { col.addView(researchModeRow(res), lp(-1, -2, 8)); } catch (Throwable ignored) { }
        final NavG gV = navGroup("settings", "everyday", "Everyday", "Start, cuff, phone, alerts");
        final NavG gM = navGroup("settings", "multistrap", "Multi-strap runs", "Runs with 2 or 3 straps");
        final NavG gE = navGroup("settings", "ecg", "ECG readings", res ? "Near-live 500 Hz, live raw, auto-restart, H10" : "Polar H10 chest strap with each reading");
        final NavG gG = navGroup("settings", "graph", "ECG graph", "Window, style, theme, smoothing, quality colours");
        final NavG gA = navGroup("settings", "alerts", "Alerts and strap link", "Restart the strap link by itself (the alerts are in Everyday)");
        final NavG gN = navGroup("settings", "numbers", "Your numbers", res ? "Sleep goal, maximum heart rate, ECG scale, ECG strap model" : "Sleep goal, maximum heart rate, graph gain");
        View dispCard = null;
        try { dispCard = displayCard(); } catch (Throwable ignored) { }
        final NavG gR = navGroup("settings", "research", "Research and tests", res ? "Restart strap, packet counters, 12.8 s research, strap clock, scale lab, strap settings reader, test switches" : "Restart strap and the strap's sensor chip");
        NavG[] sg = { gV, gM, gE, gG, gA, gN };
        for (NavG g : sg) { if (g == gM && !res) continue; col.addView(g.card, lp(-1, -2, 8)); }      // 0.117.0: Multi-strap runs is a research group
        if (dispCard != null) col.addView(dispCard, lp(-1, -2, 8));
        col.addView(gR.card, lp(-1, -2, 8));
        final SharedPreferences ctl = getSharedPreferences("labrador_ecg_control", MODE_PRIVATE);
        // ---- Everyday
        followNote(gV.body, "The two notification rows are this copy's own.");      // 0.108.0
        // was: gV.body.addView(toggleRow("Start a reading by itself after a 5 s countdown (from Today, widget, reminder)", ctl, "ecg_autostart"), lp(-1, dpi(52), 6));      // 0.155.0 ROWGROW (was)
        gV.body.addView(toggleRow("Start a reading by itself after a 5 s countdown (when opened from Today or a reminder)", ctl, "ecg_autostart"), lp(-1, -2, 6));      // 0.155.0 ROWGROW      // 0.155.0 NOWIDGET
        // was: gV.body.addView(toggleRow("Offer a cuff reading before and after a reading", ctl, "cuff_offer"), lp(-1, dpi(52), 0));      // 0.104.0      // 0.155.0 ROWGROW (was)
        gV.body.addView(toggleRow("Offer a cuff reading before and after a reading", ctl, "cuff_offer"), lp(-1, -2, 0));      // 0.104.0      // 0.155.0 ROWGROW
        // was: gV.body.addView(toggleRow("Phone-buzz guard", ctl, "ring_guard", true), lp(-1, dpi(52), 0));      // 0.57.0      // 0.155.0 ROWGROW (was)
        gV.body.addView(toggleRow("Phone-buzz guard", ctl, "ring_guard", true), lp(-1, -2, 0));      // 0.57.0      // 0.155.0 ROWGROW
        TextView rgNote = tv("On by default. During an ECG reading the strap's motion stream is watched for a ringing or buzzing phone (a narrow line between 5 and 49 Hz, not a hand movement). While it happens a banner shows, and the seconds are written to the reading notes (ring_flag_times_s). It asks the strap for the same motion stream as \"Live motion capture (test)\" under Research and tests. Detection only: the recording is not changed.", 11.5f, MUT, 400);
        rgNote.setPadding(0, 0, 0, dpi(6));
        gV.body.addView(rgNote);
        final TextView qpv = tv(quietText(ctl), 14, BLUE, 600);
        gV.body.addView(valueRow("Silence the phone during readings", qpv, new View.OnClickListener() { @Override public void onClick(View v) {
            boolean on = !ctl.getBoolean("quiet_phone", false);
            if (on && !QuietPhone.granted(HealthActivity.this)) { android.widget.Toast.makeText(HealthActivity.this, "Allow Do Not Disturb access for this app, then come back and tap this row again.", android.widget.Toast.LENGTH_LONG).show(); try { startActivity(QuietPhone.grantIntent()); } catch (RuntimeException e) { } return; }
            ctl.edit().putBoolean("quiet_phone", on).apply(); qpv.setText(quietText(ctl));
        } }, "quiet_phone"));
        TextView qpNote = tv("Off by default. On: when a reading starts the phone goes to Do Not Disturb, Alarms only, so a call or message cannot ring or buzz it; when the reading ends the earlier setting is put back (and at the next start of the app if the app was killed in between). Calls from everyone are silenced, including favourites. Needs the one-time Do Not Disturb access in Android settings.", 11.5f, MUT, 400);
        qpNote.setPadding(0, 0, 0, dpi(6));
        gV.body.addView(qpNote);
        // was: gV.body.addView(toggleRow("Morning summary notification", sp(), "n_morning"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gV.body.addView(toggleRow("Morning summary notification", sp(), "n_morning"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // was: gV.body.addView(toggleRow("Strap battery alert (15% or less)", sp(), "n_battery"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gV.body.addView(toggleRow("Strap battery alert (15% or less)", sp(), "n_battery"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // ---- Multi-strap runs (text and one row; the runs set their own settings in every copy)
        try { multiStrapRows(gM.body); } catch (Throwable ignored) { }
        // ---- ECG readings
        followNote(gE.body, null);      // 0.108.0
        if (res) {      // 0.117.0: set.near_live, set.liveraw, set.autorestart are research rows
        // was: gE.body.addView(toggleRow("Near-live 500 Hz during readings", ctl, "ecg_tail"), lp(-1, dpi(52), 6));      // 0.155.0 ROWGROW (was)
        gE.body.addView(toggleRow("Near-live 500 Hz during readings", ctl, "ecg_tail"), lp(-1, -2, 6));      // 0.155.0 ROWGROW
        final TextView lrv = tv(liveRawModeText(ctl), 14, BLUE, 600);
        gE.body.addView(valueRow("Live raw 500 Hz during readings (command 126)", lrv, new View.OnClickListener() {
            @Override public void onClick(View v) { int md = (ctl.getInt("ecg_liveraw_mode", 1) + 1) % 3; ctl.edit().putInt("ecg_liveraw_mode", md).apply(); lrv.setText(liveRawModeText(ctl)); }
        // was: }, "ecg_liveraw_mode"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        }, "ecg_liveraw_mode"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        TextView lrNote = tv("Tap to change: Off, On at start (the default: the live 500 Hz stream from the first second, about 0.1 s behind), Staged (126 on at about 16 s and off at about 41 s of one reading, a test).", 11.5f, MUT, 400);
        lrNote.setPadding(0, 0, 0, dpi(6));
        gE.body.addView(lrNote);
        // was: gE.body.addView(toggleRow("Auto-restart at the 10-minute cap", ctl, "ecg_autorestart"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gE.body.addView(toggleRow("Auto-restart at the 10-minute cap", ctl, "ecg_autorestart"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        }
        // was: gE.body.addView(toggleRow("Record the H10 with each ECG reading (adds a PDF page)", ctl, "h10_with_reading", false), lp(-1, dpi(52), res ? 0 : 6));      // 0.155.0 ROWGROW (was)
        gE.body.addView(toggleRow("Record the H10 with each ECG reading (adds a PDF page)", ctl, "h10_with_reading", false), lp(-1, -2, res ? 0 : 6));      // 0.155.0 ROWGROW
        // ---- ECG graph
        // 0.43.0: the four graph options moved here from the ECG screen; they apply from the next reading
        followNote(gG.body, null);      // 0.108.0
        final TextView gwv = tv(ctl.getInt("graph_window", 6000) == 3500 ? "3.5 s (zoom)" : "6 s", 14, BLUE, 600);
        // was: gG.body.addView(valueRow("ECG graph window", gwv, new View.OnClickListener() { @Override public void onClick(View v) { int w = ctl.getInt("graph_window", 6000) == 3500 ? 6000 : 3500; ctl.edit().putInt("graph_window", w).apply(); Live500View.windowMs = w; gwv.setText(w == 3500 ? "3.5 s (zoom)" : "6 s"); } }, "graph_window"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gG.body.addView(valueRow("ECG graph window", gwv, new View.OnClickListener() { @Override public void onClick(View v) { int w = ctl.getInt("graph_window", 6000) == 3500 ? 6000 : 3500; ctl.edit().putInt("graph_window", w).apply(); Live500View.windowMs = w; gwv.setText(w == 3500 ? "3.5 s (zoom)" : "6 s"); } }, "graph_window"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        final TextView gsv = tv(ctl.getBoolean("graph_sweep", false) ? "Sweep with erase bar" : "Scroll", 14, BLUE, 600);
        // was: gG.body.addView(valueRow("ECG graph style", gsv, new View.OnClickListener() { @Override public void onClick(View v) { boolean w = !ctl.getBoolean("graph_sweep", false); ctl.edit().putBoolean("graph_sweep", w).apply(); Live500View.sweep = w; gsv.setText(w ? "Sweep with erase bar" : "Scroll"); } }, "graph_sweep"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gG.body.addView(valueRow("ECG graph style", gsv, new View.OnClickListener() { @Override public void onClick(View v) { boolean w = !ctl.getBoolean("graph_sweep", false); ctl.edit().putBoolean("graph_sweep", w).apply(); Live500View.sweep = w; gsv.setText(w ? "Sweep with erase bar" : "Scroll"); } }, "graph_sweep"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        final TextView gtv = tv(ctl.getBoolean("graph_paper", false) ? "Paper (light)" : "Dark", 14, BLUE, 600);
        // was: gG.body.addView(valueRow("ECG graph theme", gtv, new View.OnClickListener() { @Override public void onClick(View v) { boolean w = !ctl.getBoolean("graph_paper", false); ctl.edit().putBoolean("graph_paper", w).apply(); Live500View.paper = w; gtv.setText(w ? "Paper (light)" : "Dark"); } }, "graph_paper"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gG.body.addView(valueRow("ECG graph theme", gtv, new View.OnClickListener() { @Override public void onClick(View v) { boolean w = !ctl.getBoolean("graph_paper", false); ctl.edit().putBoolean("graph_paper", w).apply(); Live500View.paper = w; gtv.setText(w ? "Paper (light)" : "Dark"); } }, "graph_paper"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        final TextView gpv = tv(ctl.getString("pro_display", "1").equals("1") ? "On (spline baseline, markers)" : "Off (0.05 Hz filter only)", 14, BLUE, 600);
        // was: if (res) gG.body.addView(valueRow("ECG pro display", gpv, new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !ctl.getString("pro_display", "1").equals("1"); ctl.edit().putString("pro_display", on ? "1" : "0").apply(); Live500.pro = on; gpv.setText(on ? "On (spline baseline, markers)" : "Off (0.05 Hz filter only)"); } }, "pro_display"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        if (res) gG.body.addView(valueRow("ECG pro display", gpv, new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !ctl.getString("pro_display", "1").equals("1"); ctl.edit().putString("pro_display", on ? "1" : "0").apply(); Live500.pro = on; gpv.setText(on ? "On (spline baseline, markers)" : "Off (0.05 Hz filter only)"); } }, "pro_display"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // 0.44.0: quality colours of the live trace and the clean view
        final TextView gqv = tv(ctl.getBoolean("ecg_quality_colours", true) ? "On" : "Off", 14, BLUE, 600);
        // was: gG.body.addView(valueRow("ECG quality colours", gqv, new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !ctl.getBoolean("ecg_quality_colours", true); ctl.edit().putBoolean("ecg_quality_colours", on).apply(); Live500View.qualityColours = on; gqv.setText(on ? "On" : "Off"); } }, "ecg_quality_colours"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gG.body.addView(valueRow("ECG quality colours", gqv, new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !ctl.getBoolean("ecg_quality_colours", true); ctl.edit().putBoolean("ecg_quality_colours", on).apply(); Live500View.qualityColours = on; gqv.setText(on ? "On" : "Off"); } }, "ecg_quality_colours"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        TextView gqNote = tv("The live trace is coloured by the strap's own quality for each second: normal colour for quality 3, amber for 2, grey for 0 or 1, a gap when the fingers are off.", 11.5f, MUT, 400);
        gqNote.setPadding(0, 0, 0, dpi(6));
        gG.body.addView(gqNote);
        final TextView gcv = tv(ctl.getBoolean("ecg_clean_view", false) ? "On (clean view)" : "Off", 14, BLUE, 600);
        // was: gG.body.addView(valueRow("ECG display smoothing", gcv, new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !ctl.getBoolean("ecg_clean_view", false); ctl.edit().putBoolean("ecg_clean_view", on).apply(); Live500.setClean(on); gcv.setText(on ? "On (clean view)" : "Off"); } }, "ecg_clean_view"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gG.body.addView(valueRow("ECG display smoothing", gcv, new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !ctl.getBoolean("ecg_clean_view", false); ctl.edit().putBoolean("ecg_clean_view", on).apply(); Live500.setClean(on); gcv.setText(on ? "On (clean view)" : "Off"); } }, "ecg_clean_view"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        TextView gcNote = tv("On: heavier smoothing between the beats (about 20 ms) for a calmer picture; the QRS keeps its shape and the graph says smoothed. Display only: reports and stored data are not changed.", 11.5f, MUT, 400);
        gcNote.setPadding(0, 0, 0, dpi(6));
        gG.body.addView(gcNote);
        if (res) {      // 0.117.0: set.view500, set.smooth500 are research rows
        // was: gG.body.addView(toggleRow("Show the 500 Hz graph when live raw frames arrive", ctl, "ecg_view500"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gG.body.addView(toggleRow("Show the 500 Hz graph when live raw frames arrive", ctl, "ecg_view500"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        final TextView smv = tv(smoothText(ctl), 14, BLUE, 600);
        gG.body.addView(valueRow("500 Hz graph smoothing (display only)", smv, new View.OnClickListener() {
            @Override public void onClick(View v) { int md = ctl.getInt("ecg_smooth500", 2); md = md == 2 ? 1 : md == 1 ? 0 : 2; ctl.edit().putInt("ecg_smooth500", md).apply(); smv.setText(smoothText(ctl)); }
        // was: }, "ecg_smooth500"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        }, "ecg_smooth500"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        TextView smNote = tv("Tap to change: Smooth (default), Light, Off. Smooths the noise between the beats and keeps the QRS sharp; the R wave, the P and T waves are kept (T and P about 90 %). Display only: the reports and the stored data are not changed. Takes effect at the next reading.", 11.5f, MUT, 400);
        smNote.setPadding(0, 0, 0, dpi(6));
        gG.body.addView(smNote);
        }
        // ---- Alerts and strap link
        final boolean ovl = android.os.Build.VERSION.SDK_INT < 23 || android.provider.Settings.canDrawOverlays(this);
        gA.body.addView(pillButton(ovl ? "Restart the strap link by itself: allowed" : "Allow the app to restart the strap link by itself", ovl ? 0x1AFFFFFF : BLUE, ovl ? INK : 0xFF05131E, new View.OnClickListener() {
            @Override public void onClick(View v) {
                try { startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()))); } catch (Throwable ignored) { }
            }
        }), lp(-1, dpi(48), 10));
        TextView ovNote = tv("If Android ends the app, only a screen start can bring the strap link back, and Android allows that from the background only with \"Display over other apps\". Allow it and the logger restores the link by itself, invisibly. Nothing is drawn over other apps.", 11.5f, MUT, 400);
        ovNote.setLineSpacing(0, 1.2f);
        ovNote.setPadding(0, dpi(6), 0, 0);
        gA.body.addView(ovNote);
        // ---- Research and tests
        // 0.117.0 (F4): the sensor-chip line and Restart strap first, in both modes (the fix for the sensor-chip notice: You > Research and tests > Restart strap)
        final TextView chipTv = tv(chipLine(), 12.5f, AfeHealthPrefs.banner(this) != null ? ROSE : MUT, 400); chipTv.setLineSpacing(0, 1.2f); chipTv.setPadding(0, dpi(6), 0, 0);
        gR.body.addView(chipTv, lp(-1, -2, 0));
        gR.body.addView(pillButton("Restart strap", 0x1AFFB020, 0xFFFFB020, new View.OnClickListener() { @Override public void onClick(View v) {      // 0.115.0: one user-confirmed REBOOT_STRAP (29)
            new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Restart this strap?")
                    .setMessage("Sends the strap's own restart command (29, no body), the same frame as the NOOP app's Restart strap. The strap drops the link for about 30 s and comes back by itself; its stored data stays on it. NOOP has seen it work on a WHOOP 5.0 with the same firmware; it has not been seen on an MG yet.\n\nTap Sync now first so nothing is waiting to be pulled. Not during a reading.")
                    .setPositiveButton("Restart", new android.content.DialogInterface.OnClickListener() { @Override public void onClick(android.content.DialogInterface d, int w) {
                        int r = MainActivity.requestStrapRestart();
                        if (r != 0) { android.widget.Toast.makeText(HealthActivity.this, r == 1 ? "The strap is not connected." : r == 2 ? "A reading or a lead run is running or armed: try after it." : r == 3 ? "A probe or settings scan is running: try after it." : r == 4 ? "A history pull is running: try in a minute." : "A restart is already under way.", android.widget.Toast.LENGTH_LONG).show(); return; }
                        try { AfeHealthPrefs.restartSent(HealthActivity.this); } catch (Throwable ignored) { }      // 0.116.0 (N1): hide the sensor-chip banner until a newer console is read
                        android.widget.Toast.makeText(HealthActivity.this, "Restart sent. The strap should drop the link and come back in about 30 s.", android.widget.Toast.LENGTH_LONG).show();
                        final android.os.Handler hh = new android.os.Handler(android.os.Looper.getMainLooper()); final long t0 = System.currentTimeMillis();
                        hh.postDelayed(new Runnable() { @Override public void run() {
                            if (isFinishing() || isDestroyed()) return;
                            if (!StrapRestart.lastDone && System.currentTimeMillis() - t0 < 75000L) { hh.postDelayed(this, 1000L); return; }
                            new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Strap restart").setMessage(StrapRestart.lastDone ? StrapRestart.lastSummary : "No result within 75 s.").setPositiveButton("OK", null).show();
                        } }, 2000L);
                    } })
                    .setNegativeButton("Cancel", null).show();
        } }), lp(-1, dpi(48), 10));
        TextView rn = tv("Sends one command, REBOOT_STRAP (29), only after you confirm. Refused while a reading or lead run, a pull, a probe or a settings scan runs. The app log keeps STRAP_RESTART lines: the strap's answer, when the link dropped and when it came back.", 11.5f, MUT, 400); rn.setLineSpacing(0, 1.2f); gR.body.addView(rn, lp(-1, -2, 6));
        gR.body.addView(RunsToDoPage.row(this, null), lp(-1, -2, 14));      // 0.151.0 TESTLIST
        // >>> 0.124.0 (stability item 3): the one-tap self-test, in both modes. Read-only; SelfTest.runAndRecord writes one SELFTEST line to the app log. The You tab is rebuilt at every load,
        //   so the card shows the saved text of the last run when it is built and takes its button state from SelfTest.running (review F1).
        {
            final LinearLayout stBox = new LinearLayout(this); stBox.setOrientation(LinearLayout.VERTICAL);
            final TextView stSum = tv(SelfTest.running ? "Running\u2026" : SelfTest.lastSummary(this), 12.5f, MUT, 400); stSum.setPadding(0, dpi(6), 0, 0);
            gR.body.addView(tv("SELF-TEST", 11f, MUT, 700), lp(-2, -2, 14));
            gR.body.addView(stSum, lp(-1, -2, 0));
            gR.body.addView(stBox, lp(-1, -2, 0));
            { String lt = SelfTest.running ? "" : SelfTest.lastText(this); if (!lt.isEmpty()) { TextView t0 = tv(lt, 12f, MUT, 400); t0.setLineSpacing(0, 1.2f); stBox.addView(t0, lp(-1, -2, 6)); } }
            View stBtn = pillButton("Run self-test", 0x1A5BD68A, GREEN, new View.OnClickListener() { @Override public void onClick(final View v) {
                if (SelfTest.running) return;
                v.setEnabled(false); stSum.setText("Running\u2026"); stSum.setTextColor(MUT); stBox.removeAllViews();
                new Thread(new Runnable() { @Override public void run() {
                    java.util.List<SelfTestLogic.Row> got = null;
                    try { got = SelfTest.runAndRecord(HealthActivity.this); } catch (Throwable ignored) { }
                    final java.util.List<SelfTestLogic.Row> rows = got;
                    runOnUiThread(new Runnable() { @Override public void run() {
                        v.setEnabled(true);
                        if (isFinishing() || isDestroyed()) return;
                        stBox.removeAllViews();
                        if (rows == null) { stSum.setText("The self-test itself failed to run."); stSum.setTextColor(ROSE); return; }
                        int all = SelfTestLogic.overall(rows);
                        stSum.setText(rows.size() + " checks, " + SelfTest.lastSummary(HealthActivity.this));
                        stSum.setTextColor(all == SelfTestLogic.OK ? GREEN : all == SelfTestLogic.WARN ? GOLD : ROSE);
                        for (SelfTestLogic.Row r : rows) {
                            TextView t = tv(SelfTestLogic.statusWord(r.status) + "  " + r.label + ": " + r.detail, 12f, r.status == SelfTestLogic.OK ? GREEN : r.status == SelfTestLogic.WARN ? GOLD : r.status == SelfTestLogic.FAIL ? ROSE : MUT, 400);
                            t.setLineSpacing(0, 1.2f); stBox.addView(t, lp(-1, -2, 6));
                        }
                    } });
                } }, "selftest").start();
            } });
            stBtn.setEnabled(!SelfTest.running);
            gR.body.addView(stBtn, lp(-1, dpi(48), 6));
            TextView stNote = tv("Reads this phone only: the database, free space, the strap link, the stored seconds of the last 24 h, Android's exit history, the last crash, the migrations and the data the rings draw from. It sends no strap command, changes no setting and makes no export. One line, SELFTEST PASS / WARN / FAIL, goes to the app log (the log file exists while the strap-link screen runs; otherwise only Android's own log holds it). A PASS says these checks found nothing wrong at this moment; it does not test the strap, the ECG analysis or any score.", 11.5f, MUT, 400);
            stNote.setLineSpacing(0, 1.2f); gR.body.addView(stNote, lp(-1, -2, 6));
        }
        // <<< 0.124.0
        SelfCheckActivity.addRow(this, gR.body);      // 0.151.0 MGLAB: 'Self-check', in both modes
        BodyActivity.addRow(this, gR.body);      // 0.153.0 BODYVIEW: 'Open my body, live', copy A, in both modes
        if (res) {      // 0.117.0: every other row of Research and tests is a research row
        followNote(gR.body, "The strap settings and AFE readers below are buttons, not settings: they work in every copy.");      // 0.108.0
        // was: gR.body.addView(toggleRow("Show the packet counters on the screen", ctl, "ecg_packets_open"), lp(-1, dpi(52), 6));      // 0.155.0 ROWGROW (was)
        gR.body.addView(toggleRow("Show the packet counters on the screen", ctl, "ecg_packets_open"), lp(-1, -2, 6));      // 0.155.0 ROWGROW
        gR.body.addView(toggleRow("Research: averaged beat, QT and HRV from 12.8 s", ctl, "ecg_settle128", false), lp(-1, -2, 0));      // 0.39.0
        // >>> RINGBUILD 0.123.0: Recovery v1 for a while (RingRules.recoveryV1, read at each load)
        gR.body.addView(toggleRow("Recovery: the old rule (version 1, two inputs)", getSharedPreferences(RingRules.PREFS, MODE_PRIVATE), RingRules.K_REC_V1, false), lp(-1, -2, 0));
        // was: { TextView rv = tv("Off by default: Recovery uses version 2 (HRV, sleeping heart rate, time asleep, breathing, skin temperature and how early the heart rate settles, each against your usual of the 30 days before). On: the 0.122 rule (resting heart rate and HRV against 4 to 14 earlier nights) on Today, the ring page, Trends and the export, from the next refresh.", 11.5f, MUT, 400); rv.setLineSpacing(0, 1.2f); gR.body.addView(rv, lp(-1, -2, 4)); }      // 0.141.0 SLEEPPOLISH (was)
        { TextView rv = tv("Off by default: Recovery uses version 2 (HRV, sleeping heart rate, time asleep, breathing and skin temperature, each against your usual of the 30 days before; how early the heart rate settles is shown, not counted). On: the 0.122 rule (resting heart rate and HRV against 4 to 14 earlier nights) on Today, the ring page, Trends and the export, from the next refresh.", 11.5f, MUT, 400); rv.setLineSpacing(0, 1.2f); gR.body.addView(rv, lp(-1, -2, 4)); }      // 0.141.0 SLEEPPOLISH (C)
        // <<< RINGBUILD
        // was: gR.body.addView(toggleRow("Set the strap clock to the sub-second", ctl, "clock_subsec"), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gR.body.addView(toggleRow("Set the strap clock to the sub-second", ctl, "clock_subsec"), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // was: gR.body.addView(toggleRow("Write reconstructed_waveform files (old pulse-packet rebuild, unused)", ctl, "write_reconstructed", false), lp(-1, dpi(52), 0));      // 0.39.0      // 0.155.0 ROWGROW (was)
        gR.body.addView(toggleRow("Write reconstructed_waveform files (old pulse-packet rebuild, unused)", ctl, "write_reconstructed", false), lp(-1, -2, 0));      // 0.39.0      // 0.155.0 ROWGROW
        // was: gR.body.addView(toggleRow("Live motion capture (test)", ctl, "imu_live_test", false), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gR.body.addView(toggleRow("Live motion capture (test)", ctl, "imu_live_test", false), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        TextView imuNote = tv("Test, off by default. During an ECG reading it asks the strap for its live accelerometer and gyro stream (START_RAW_DATA, then TOGGLE_IMU_MODE, as the NOOP app does) and shows a motion warning on the reading page when your arm moves (0.46.1; the sensor cannot see finger tremor). The frames are kept in the live-frame file. It could disturb the ECG: turn it off if a reading ever looks different, and tell me.", 11.5f, MUT, 400);
        imuNote.setPadding(0, 0, 0, dpi(6));
        gR.body.addView(imuNote);
        {      // 0.140.0 (RAWCAP): timed raw motion capture: a length and a button (nothing is sent until START; the app stops it at the end of the length)
            final TextView rcv = tv(RawCapture.choice(this) + " min", 14, BLUE, 600);
            gR.body.addView(valueRow("Raw motion capture (timed): length", rcv, new View.OnClickListener() { @Override public void onClick(View v) {
                // was: RawCapture.setChoice(HealthActivity.this, RawCapture.nextDuration(RawCapture.choice(HealthActivity.this))); rcv.setText(RawCapture.choice(HealthActivity.this) + " min"); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
                RawCapture.setChoice(HealthActivity.this, RawCapture.nextDuration(RawCapture.choice(HealthActivity.this))); rcv.setText(RawCapture.choice(HealthActivity.this) + " min"); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
            final TextView rcs = tv(RawCapture.statusText(this, System.currentTimeMillis()), 11.5f, MUT, 400);
            final boolean idle0 = RawCapture.startable(RawCapture.state(this, System.currentTimeMillis()));
            final TextView rcb = (TextView) pillButton(idle0 ? "Start raw motion capture (timed)" : "Stop raw motion capture", 0x1AFFFFFF, INK, null);
            rcb.setTag(idle0);      // review 140 (M3): a tap acts on the label he saw
            rcb.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                int act = RawCapture.buttonAction(Boolean.TRUE.equals(rcb.getTag()), RawCapture.state(HealthActivity.this, System.currentTimeMillis()));
                int r = act == RawCapture.BTN_START ? MainActivity.rawCaptureStart(HealthActivity.this, RawCapture.choice(HealthActivity.this)) : act == RawCapture.BTN_STOP ? MainActivity.rawCaptureStop(HealthActivity.this) : RawCapture.OK;
                if (act == RawCapture.BTN_ENDED) android.widget.Toast.makeText(HealthActivity.this, "The capture has already ended.", android.widget.Toast.LENGTH_SHORT).show();
                else if (act == RawCapture.BTN_RUNNING) android.widget.Toast.makeText(HealthActivity.this, RawCapture.refusalText(RawCapture.ALREADY), android.widget.Toast.LENGTH_SHORT).show();
                else if (r != RawCapture.OK) android.widget.Toast.makeText(HealthActivity.this, RawCapture.refusalText(r), android.widget.Toast.LENGTH_SHORT).show();
                boolean idleNow = RawCapture.startable(RawCapture.state(HealthActivity.this, System.currentTimeMillis()));
                rcs.setText(RawCapture.statusText(HealthActivity.this, System.currentTimeMillis()));
                rcb.setText(idleNow ? "Start raw motion capture (timed)" : "Stop raw motion capture");
                rcb.setTag(idleNow);
            } });
            gR.body.addView(rcb, lp(-1, dpi(48), 4));
            rcs.setLineSpacing(0, 1.2f); gR.body.addView(rcs, lp(-1, -2, 4));
            TextView rcn = tv("Off until you tap START (needs the day logger on). Asks the strap for its raw motion data (START_RAW_DATA, then TOGGLE_IMU_MODE, the bodies of Live motion capture) for the length chosen, then stops it "
                    + "(TOGGLE_IMU_MODE off, STOP_RAW_DATA); a capture left on by a closed app or a lost link is stopped at the next connection once its time is over, never started again. "
                    + "The motion records come in with the normal pulls (raw history export). Not started or stopped during an ECG reading (a stop due then waits for the reading's end); while it runs, a reading does not ask for the motion stream again.", 11.5f, MUT, 400);
            rcn.setPadding(0, 0, 0, dpi(6)); rcn.setLineSpacing(0, 1.2f);
            gR.body.addView(rcn);
        }
        // was: gR.body.addView(toggleRow("TEST: save filtered ECG (command 127)", ctl, "ecg_savefiltered", false), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gR.body.addView(toggleRow("TEST: save filtered ECG (command 127)", ctl, "ecg_savefiltered", false), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        LinearLayout rf = explainerCard("RESEARCH", "Strap settings reader and the scale lab");      // 0.51.0: build brief items 1 and 4
        expandable("e_research", rf, new Filler() { @Override public void fill(LinearLayout q) {
            q.addView(pillButton("Read strap settings (read-only)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                int r = MainActivity.requestStrapConfigScan();
                if (r != 0) { android.widget.Toast.makeText(HealthActivity.this, r == 1 ? "The strap is not connected." : r == 2 ? "A reading is running: try after it." : "A scan is already running.", android.widget.Toast.LENGTH_SHORT).show(); return; }
                android.widget.Toast.makeText(HealthActivity.this, "Asking the strap for its setting names and values (read-only, about 10-30 s)...", android.widget.Toast.LENGTH_LONG).show();
                final android.os.Handler hh = new android.os.Handler(android.os.Looper.getMainLooper()); final long t0 = System.currentTimeMillis();
                hh.postDelayed(new Runnable() { @Override public void run() {
                    // was: if (isFinishing()) return;      // 0.155.0 LATEDIALOG (was)
                    if (isFinishing() || isDestroyed()) return;      // 0.155.0 LATEDIALOG
                    if (!StrapConfigScan.lastDone && System.currentTimeMillis() - t0 < 180000L) { hh.postDelayed(this, 1000L); return; }
                    new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Strap settings").setMessage(StrapConfigScan.lastDone ? StrapConfigScan.lastSummary : "No answer within 3 minutes.").setPositiveButton("OK", null).show();
                } }, 1500L);
            } }), lp(-1, dpi(48), 10));
            TextView sn = tv("Sends only the strap's own name lists and value reads (115 / 116 / 121 and 117 / 118 / 128). Nothing is written. The newest scan goes into the Full pull as strap_config.csv.", 11.5f, MUT, 400); sn.setLineSpacing(0, 1.2f); q.addView(sn, lp(-1, -2, 6));
            q.addView(pillButton("Read AFE registers (read-only)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                int r = MainActivity.requestAfeRead();
                if (r != 0) { android.widget.Toast.makeText(HealthActivity.this, r == 1 ? "The strap is not connected." : r == 2 ? "A reading is running: try after it." : "A probe is already running.", android.widget.Toast.LENGTH_SHORT).show(); return; }
                android.widget.Toast.makeText(HealthActivity.this, "Reading the strap's front-end GET opcodes (read-only, a few seconds)...", android.widget.Toast.LENGTH_LONG).show();
                final android.os.Handler hh = new android.os.Handler(android.os.Looper.getMainLooper()); final long t0 = System.currentTimeMillis();
                hh.postDelayed(new Runnable() { @Override public void run() {
                    // was: if (isFinishing()) return;      // 0.155.0 LATEDIALOG (was)
                    if (isFinishing() || isDestroyed()) return;      // 0.155.0 LATEDIALOG
                    if (!AfeReadProbe.lastDone && System.currentTimeMillis() - t0 < 30000L) { hh.postDelayed(this, 1000L); return; }
                    new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("AFE registers").setMessage(AfeReadProbe.lastDone ? AfeReadProbe.lastSummary : "No answer within 30 seconds.").setPositiveButton("OK", null).show();
                } }, 1500L);
            } }), lp(-1, dpi(48), 10));
            TextView an = tv("Sends seven read-only GET opcodes (26 battery, 34 data range, 40 LED drive, 42 TIA gain, 44 bias offset, 84 body location, 98 extended battery) and shows what the strap answers. Nothing is written. 26 is a control; the ECG INA/PGA gain (chip 0x91/0x92) may not appear.", 11.5f, MUT, 400); an.setLineSpacing(0, 1.2f); q.addView(an, lp(-1, -2, 6));
            q.addView(pillButton("Read opcodes (read-only)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                int r = MainActivity.requestOpcodeProbe();
                if (r != 0) { android.widget.Toast.makeText(HealthActivity.this, r == 1 ? "The strap is not connected." : r == 2 ? "A reading is running: try after it." : "A probe is already running.", android.widget.Toast.LENGTH_SHORT).show(); return; }
                android.widget.Toast.makeText(HealthActivity.this, "Reading opcodes (read-only, about 1-3 minutes; keep the screen on)...", android.widget.Toast.LENGTH_LONG).show();
                final android.os.Handler hh = new android.os.Handler(android.os.Looper.getMainLooper()); final long t0 = System.currentTimeMillis();
                hh.postDelayed(new Runnable() { @Override public void run() {
                    if (isFinishing() || isDestroyed()) return;
                    if (!OpcodeReadProbe.lastDone && System.currentTimeMillis() - t0 < 300000L) { hh.postDelayed(this, 1000L); return; }
                    new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Opcode probe").setMessage(OpcodeReadProbe.lastDone ? OpcodeReadProbe.lastSummary : "No result within 5 minutes.").setPositiveButton("OK", null).show();
                } }, 1500L);
            } }), lp(-1, dpi(48), 10));
            // was: TextView on = tv("Sends only read (GET) opcodes with the documented bodies: 26 battery (control), 11 and 147 clock, 1, 152 gyro status, 84, 141, 67, 2 / 76 / 80 and 40 / 42 / 44 / 98 with a revision body (expected unsupported) and 132 reads of 62 (AFE parameters: 6 channels x 22 settings). Nothing is written. Needs the strap connected and no reading running; the table goes into the Full pull as opcode_probe.txt.", 11.5f, MUT, 400); on.setLineSpacing(0, 1.2f); q.addView(on, lp(-1, -2, 6));      // 0.147.0 TEXTS (was)
            TextView on = tv("Sends only read (GET) opcodes with the documented bodies: 26 battery (control), 11 and 147 clock, 1, 152 gyro status, 84, 141, 67, 2 / 76 / 80 and 40 / 42 / 44 / 98 with a revision body (expected unsupported). Opcode 62 (AFE parameters) is no longer sent: it set off the sensor-chip fault 3 times out of 3, so its 132 reads are skipped. Nothing is written. Needs the strap connected and no reading running; the table goes into the Full pull as opcode_probe.txt.", 11.5f, MUT, 400); on.setLineSpacing(0, 1.2f); q.addView(on, lp(-1, -2, 6));      // 0.147.0 TEXTS: TEXTS (AUDIT-DECODE S17, AUDIT-TEXT M3): GET 62 is refused by the send gate since the 19 Dec build (KNOWLEDGE 5)
            // 0.146.0 B6PACK begin
            if (!BuildConfig.COPY_H) {      // B6: the battery pack read (151, read-only; copies A / B / C)
                q.addView(pillButton("Read battery pack (read-only)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                    String r = MainActivity.requestWindowProbe("PACK");
                    if (!r.isEmpty()) { android.widget.Toast.makeText(HealthActivity.this, "Not sent: " + r + ".", android.widget.Toast.LENGTH_SHORT).show(); return; }
                    final android.os.Handler hh = new android.os.Handler(android.os.Looper.getMainLooper()); final long t0 = System.currentTimeMillis();
                    hh.postDelayed(new Runnable() { @Override public void run() {
                        if (isFinishing() || isDestroyed()) return;
                        if (WindowProbe.active() && System.currentTimeMillis() - t0 < 30000L) { hh.postDelayed(this, 1000L); return; }
                        // was: new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Battery pack").setMessage(WindowProbe.lastSummary + "\n\nThe reply (printable text masked) is in probe62_<date>.csv; the export carries it as mg_probe62.csv.").setPositiveButton("OK", null).show();      // 0.147.0 TEXTS (was)
                        new android.app.AlertDialog.Builder(HealthActivity.this).setTitle("Battery pack").setMessage(WindowProbe.lastSummary + "\n\nThe reply (printable text masked) is in the window-probe file probe62_<date>.csv (named after the old probe: no opcode 62 is sent; this read is GET 151); the export carries it as mg_probe62.csv.").setPositiveButton("OK", null).show();      // 0.147.0 TEXTS: TEXTS (AUDIT-TEXT S18)
                    } }, 1500L);
                } }), lp(-1, dpi(48), 10));
                TextView b6 = tv("Sends one read-only GET, 151 [01] (battery pack information), and keeps the strap's answer with its printable text masked. Nothing is written to the strap.", 11.5f, MUT, 400); b6.setLineSpacing(0, 1.2f); q.addView(b6, lp(-1, -2, 6));
            }
            // 0.146.0 B6PACK end
            if (CopyB.B) { TextView b5 = tv("This copy's strap: run Read strap settings and Read opcodes once here too. Each goes into this copy's Full pull (strap_config.csv, opcode_probe.txt), so the settings of straps A, B and C can be laid side by side.", 11.5f, MUT, 400); b5.setLineSpacing(0, 1.2f); q.addView(b5, lp(-1, -2, 6)); }      // 0.146.0 B5HINT: copies B / C only
            // was: q.addView(toggleRow("Read opcodes during the next reading (read-only)", ctl, MainActivity.IN_READING_KEY, false), lp(-1, dpi(52), 6));      // 0.112.0: one reading, then it switches itself off      // 0.155.0 ROWGROW (was)
            q.addView(toggleRow("Read opcodes during the next reading (read-only)", ctl, MainActivity.IN_READING_KEY, false), lp(-1, -2, 6));      // 0.112.0: one reading, then it switches itself off      // 0.155.0 ROWGROW
            // was: q.addView(toggleRow("Scale lab (S) in the ECG Lab", ctl, "research_lab_s", false), lp(-1, dpi(52), 6));      // 0.155.0 ROWGROW (was)
            q.addView(toggleRow("Scale lab (S) in the ECG Lab", ctl, "research_lab_s", false), lp(-1, -2, 6));      // 0.155.0 ROWGROW
            TextView ln = tv("Adds \"S: Scale and corner (needs the divider)\" to ECG > Lab. Wiring: MG_simulator_test_v3.pdf (Part 2A, 2B, 3).", 11.5f, MUT, 400); ln.setLineSpacing(0, 1.2f); q.addView(ln, lp(-1, -2, 2));
            final TextView cpV = tv(EcgScenario.copyShort(), 14, BLUE, 600);      // 0.116.0 (N3): this copy's strap corner, stored per copy
            // was: q.addView(valueRow("Strap high-pass corner (this copy)", cpV, new View.OnClickListener() { @Override public void onClick(View v) { askCopyCorner(cpV); } }), lp(-1, dpi(52), 6));      // 0.155.0 ROWGROW (was)
            q.addView(valueRow("Strap high-pass corner (this copy)", cpV, new View.OnClickListener() { @Override public void onClick(View v) { askCopyCorner(cpV); } }), lp(-1, -2, 6));      // 0.155.0 ROWGROW
            TextView cpn = tv(EcgScenario.copyNote(), 11.5f, MUT, 400); cpn.setLineSpacing(0, 1.2f); q.addView(cpn, lp(-1, -2, 2));
            // 0.146.0 GTEST begin
            if (!BuildConfig.COPY_H) {      // B9: the guided strap tests (copies A / B / C; copy H runs no strap test)
                GuidedTest.Hooks g0 = null; try { g0 = MainActivity.guidedHooks(HealthActivity.this); } catch (Throwable ignored) { }
                final GuidedTest.Hooks gh = g0;
                q.addView(tv("GUIDED TESTS", 11f, MUT, 700), lp(-2, -2, 16));
                q.addView(pillButton("Guided tests", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                    if (gh == null) { android.widget.Toast.makeText(HealthActivity.this, "Guided tests need the strap link of this build.", android.widget.Toast.LENGTH_SHORT).show(); return; }
                    TestSheet.open(HealthActivity.this, gh);
                } }), lp(-1, dpi(48), 6));
                String gs = ""; try { gs = gh == null ? "" : TestSheet.summary(gh); } catch (Throwable ignored) { }
                TextView gtn = tv((gs.isEmpty() ? "" : gs + ". ") + GTEST_NOTE, 11.5f, MUT, 400); gtn.setLineSpacing(0, 1.2f); q.addView(gtn, lp(-1, -2, 6));
            }
            // 0.146.0 GTEST end
            // 0.146.0 CATCH begin
            if (!BuildConfig.COPY_H) {      // A1 / A4 / A5: the SpO2 window catch (copies A / B / C)
                q.addView(tv("SPO2 WINDOW CATCH", 11f, MUT, 700), lp(-2, -2, 16));
                final SharedPreferences cps = getSharedPreferences(MainActivity.CATCH_PREFS, MODE_PRIVATE);
                final TextView cst = tv(catchStatus(), 11.5f, MUT, 400); cst.setLineSpacing(0, 1.2f);
                final TextView conV = tv(cps.getBoolean("enabled", true) ? "On" : "Off", 14, BLUE, 600), cmV = tv(catchModeText(cps.getInt("mode", 0)), 14, BLUE, 600), c120V = tv((cps.getInt("mode", 0) & 4) == 0 ? "On" : "Off", 14, BLUE, 600);
                final Runnable crefresh = new Runnable() { @Override public void run() { if (isFinishing() || isDestroyed()) return; int md = cps.getInt("mode", 0); conV.setText(cps.getBoolean("enabled", true) ? "On" : "Off"); cmV.setText(catchModeText(md)); c120V.setText((md & 4) == 0 ? "On" : "Off"); cst.setText(catchStatus()); } };
                final android.os.Handler ch = new android.os.Handler(android.os.Looper.getMainLooper());
                q.addView(valueRow("SpO2 window catch", conV, new View.OnClickListener() { @Override public void onClick(View v) {
                    // was: MainActivity.spo2CatchSetEnabled(HealthActivity.this, !cps.getBoolean("enabled", true), cps.getInt("mode", 0)); crefresh.run(); ch.postDelayed(crefresh, 2000L); } }), lp(-1, dpi(52), 6));      // 0.155.0 ROWGROW (was)
                    MainActivity.spo2CatchSetEnabled(HealthActivity.this, !cps.getBoolean("enabled", true), cps.getInt("mode", 0)); crefresh.run(); ch.postDelayed(crefresh, 2000L); } }), lp(-1, -2, 6));      // 0.155.0 ROWGROW
                q.addView(valueRow("Catch start", cmV, new View.OnClickListener() { @Override public void onClick(View v) {
                    // was: MainActivity.spo2CatchSetEnabled(HealthActivity.this, cps.getBoolean("enabled", true), cps.getInt("mode", 0) ^ 1); crefresh.run(); ch.postDelayed(crefresh, 2000L); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
                    MainActivity.spo2CatchSetEnabled(HealthActivity.this, cps.getBoolean("enabled", true), cps.getInt("mode", 0) ^ 1); crefresh.run(); ch.postDelayed(crefresh, 2000L); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
                q.addView(valueRow("Capture around each 2-hour report (event 120)", c120V, new View.OnClickListener() { @Override public void onClick(View v) {
                    // was: MainActivity.spo2CatchSetEnabled(HealthActivity.this, cps.getBoolean("enabled", true), cps.getInt("mode", 0) ^ 4); crefresh.run(); ch.postDelayed(crefresh, 2000L); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
                    MainActivity.spo2CatchSetEnabled(HealthActivity.this, cps.getBoolean("enabled", true), cps.getInt("mode", 0) ^ 4); crefresh.run(); ch.postDelayed(crefresh, 2000L); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
                final boolean a4 = MainActivity.spo2CatchA4Passed(HealthActivity.this);
                q.addView(pillButton(a4 ? "Raw optical test again (1 min, awake)" : "Raw optical test (1 min, awake): needed before any catch", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                    MainActivity.spo2CatchAwakeTest(HealthActivity.this, 60000);
                    android.widget.Toast.makeText(HealthActivity.this, "Asking the strap for 1 minute of raw optical data (no reading). Keep the strap on; the pull about 80 s later scores it.", android.widget.Toast.LENGTH_LONG).show();
                    ch.postDelayed(crefresh, 2000L); ch.postDelayed(crefresh, 90000L); } }), lp(-1, dpi(48), 8));
                if (a4) q.addView(pillButton("Raw optical test, 30 min (does the strap cap a timer at 10 min?)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                    MainActivity.spo2CatchAwakeTest(HealthActivity.this, 1800000);
                    android.widget.Toast.makeText(HealthActivity.this, "Asking the strap for 30 minutes of raw optical data. The pulls after it show how long the frames lasted.", android.widget.Toast.LENGTH_LONG).show();
                    ch.postDelayed(crefresh, 2000L); } }), lp(-1, dpi(48), 8));
                if (a4) q.addView(pillButton("Slot-rule test at the next night's window (once)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) {
                    MainActivity.slotTestArm(HealthActivity.this);
                    android.widget.Toast.makeText(HealthActivity.this, "Armed: the next window after the first of a night gets one 30-minute capture from 5 minutes before it, instead of its catch.", android.widget.Toast.LENGTH_LONG).show();
                    ch.postDelayed(crefresh, 2000L); } }), lp(-1, dpi(48), 8));
                q.addView(cst, lp(-1, -2, 8));
                TextView ctn = tv(CATCH_NOTE, 11.5f, MUT, 400); ctn.setLineSpacing(0, 1.2f); q.addView(ctn, lp(-1, -2, 6));
            }
            // 0.146.0 CATCH end
        } }, "Open");
        gR.body.addView(rf, lp(-1, -2, 10));
        NightHrvCard.add(this, gR.body);      // 0.121.0 (HRV2): Research card 'Night HRV check' (app vs HRV1 rule vs Polar H10, last 14 nights; measurement only, no HRV number or recovery changes)
        }
        // ---- Your numbers
        final TextView goalV = tv(String.format(Locale.UK, "%.1f h", goal()), 14, INK, 600);
        gN.body.addView(valueRow("Sleep goal", goalV, new View.OnClickListener() {
            @Override public void onClick(View v) { float g = goal() + 0.5f; if (g > 9.5f) g = 6.5f; sp().edit().putFloat("goal", g).apply(); goalV.setText(String.format(Locale.UK, "%.1f h", g)); load(); }
        // was: }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        final TextView mxV = tv(maxHr() + " bpm" + (HrProfile.peak(this) > 0 ? " (measured)" : ""), 14, INK, 600);
        // was: gN.body.addView(valueRow("Maximum heart rate", mxV, new View.OnClickListener() { @Override public void onClick(View v) { askMaxHr(mxV); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gN.body.addView(valueRow("Maximum heart rate", mxV, new View.OnClickListener() { @Override public void onClick(View v) { askMaxHr(mxV); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        final TextView medV = tv(HrProfile.onMedicine(this) ? "Yes" : "No", 14, INK, 600);      // 0.122.0 (B122-R): the profile switch (also in Healthspan's details)
        // was: gN.body.addView(valueRow("I take a medicine that lowers heart rate", medV, new View.OnClickListener() { @Override public void onClick(View v) { HrProfile.setMedicine(HealthActivity.this, !HrProfile.onMedicine(HealthActivity.this)); medV.setText(HrProfile.onMedicine(HealthActivity.this) ? "Yes" : "No"); load(); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gN.body.addView(valueRow("I take a medicine that lowers heart rate", medV, new View.OnClickListener() { @Override public void onClick(View v) { HrProfile.setMedicine(HealthActivity.this, !HrProfile.onMedicine(HealthActivity.this)); medV.setText(HrProfile.onMedicine(HealthActivity.this) ? "Yes" : "No"); load(); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // 0.54.0: the ECG scale as one versioned setting, shown on every microvolt figure until a known voltage has decided it
        if (res) {      // 0.117.0: set.scale, set.chain, set.strap_model, set.custom_corner, set.hf are research rows
        final TextView scV = tv(String.format(Locale.UK, "%.5f", ScaleSetting.uv()), 14, BLUE, 600);
        final TextView scNote = tv(ScaleSetting.status(), 11.5f, MUT, 400);
        // was: gN.body.addView(valueRow("ECG scale, microvolts per count", scV, new View.OnClickListener() { @Override public void onClick(View v) { askScale(scV, scNote); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gN.body.addView(valueRow("ECG scale, microvolts per count", scV, new View.OnClickListener() { @Override public void onClick(View v) { askScale(scV, scNote); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        scNote.setLineSpacing(0, 1.2f); scNote.setPadding(0, 0, 0, dpi(6));
        gN.body.addView(scNote);
        TextView chainLink = tv("What is known about the ECG chain  \u203a", 12, BLUE, 600);      // 0.54.4: gain table, output limit, high-pass, range, noise (decode log 189-191)
        chainLink.setPadding(0, dpi(2), 0, dpi(10));
        chainLink.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
            new AlertDialog.Builder(HealthActivity.this).setTitle("ECG chain").setMessage(AfeDecode.chainSummary()).setPositiveButton("OK", null).show(); } });
        gN.body.addView(chainLink);
        // 0.79.0: the strap high-pass model behind the headline QT / T / ST (every report lists all models), a custom corner for that list, and the roll-off correction of the detail beat
        final TextView strapModelV = tv(EcgScenario.headlineShort(), 14, BLUE, 600);
        final TextView strapModelNote = tv(EcgScenario.status(), 11.5f, MUT, 400);
        gN.body.addView(valueRow("ECG strap model (headline)", strapModelV, new View.OnClickListener() {
            @Override public void onClick(View v) { EcgScenario.next(HealthActivity.this); strapModelV.setText(EcgScenario.headlineShort()); strapModelNote.setText(EcgScenario.status()); }
        // was: }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        strapModelNote.setLineSpacing(0, 1.2f); strapModelNote.setPadding(0, 0, 0, dpi(6));
        gN.body.addView(strapModelNote);
        final TextView strapCustomV = tv(EcgScenario.customShort(), 14, BLUE, 600);
        // was: gN.body.addView(valueRow("Custom corner in the scenario list", strapCustomV, new View.OnClickListener() { @Override public void onClick(View v) { askCustomCorner(strapCustomV, strapModelV, strapModelNote); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gN.body.addView(valueRow("Custom corner in the scenario list", strapCustomV, new View.OnClickListener() { @Override public void onClick(View v) { askCustomCorner(strapCustomV, strapModelV, strapModelNote); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        final TextView strapHfV = tv(EcgScenario.hf() ? "On" : "Off", 14, BLUE, 600);
        gN.body.addView(valueRow("Detail beat: undo roll-off above 40 Hz", strapHfV, new View.OnClickListener() {
            @Override public void onClick(View v) { EcgScenario.toggleHf(HealthActivity.this); strapHfV.setText(EcgScenario.hf() ? "On" : "Off"); }
        // was: }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        }
        // 0.100.0: live graph display settings (gain, low-pass, baseline stabiliser); display only
        final TextView gGainV = tv(GraphSettings.gainLabel(), 14, BLUE, 600), gLpV = tv(GraphSettings.lpLabel(), 14, BLUE, 600), gStabV = tv(GraphSettings.stabLabel(), 14, BLUE, 600);
        final TextView gNote = tv(GraphSettings.note(), 11.5f, MUT, 400);
        gNote.setLineSpacing(0, 1.2f); gNote.setPadding(0, 0, 0, dpi(6));
        // was: gN.body.addView(valueRow("Graph gain (live and strips)", gGainV, new View.OnClickListener() { @Override public void onClick(View v) { GraphSettings.nextGain(HealthActivity.this); gGainV.setText(GraphSettings.gainLabel()); gNote.setText(GraphSettings.note()); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        gN.body.addView(valueRow("Graph gain (live and strips)", gGainV, new View.OnClickListener() { @Override public void onClick(View v) { GraphSettings.nextGain(HealthActivity.this); gGainV.setText(GraphSettings.gainLabel()); gNote.setText(GraphSettings.note()); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // was: if (res) gN.body.addView(valueRow("Live graph: low-pass filter", gLpV, new View.OnClickListener() { @Override public void onClick(View v) { GraphSettings.nextLp(HealthActivity.this); gLpV.setText(GraphSettings.lpLabel()); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        if (res) gN.body.addView(valueRow("Live graph: low-pass filter", gLpV, new View.OnClickListener() { @Override public void onClick(View v) { GraphSettings.nextLp(HealthActivity.this); gLpV.setText(GraphSettings.lpLabel()); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        // was: if (res) gN.body.addView(valueRow("Live graph: baseline stabiliser", gStabV, new View.OnClickListener() { @Override public void onClick(View v) { GraphSettings.toggleStab(HealthActivity.this); gStabV.setText(GraphSettings.stabLabel()); } }), lp(-1, dpi(52), 0));      // 0.155.0 ROWGROW (was)
        if (res) gN.body.addView(valueRow("Live graph: baseline stabiliser", gStabV, new View.OnClickListener() { @Override public void onClick(View v) { GraphSettings.toggleStab(HealthActivity.this); gStabV.setText(GraphSettings.stabLabel()); } }), lp(-1, -2, 0));      // 0.155.0 ROWGROW
        gN.body.addView(gNote);
        col.addView(sectionHead("DATA AND TOOLS", "data"), lp(-1, -2, 22));
        final NavG gD = navGroup("data", "data", "Your data", "Import, export and send, daily backup, storage");
        final NavG gT = navGroup("data", "tools", "Tools and research screens", res ? "Sleep research, day logger, ECG export, live frames, older screens" : "Sleep research, day logger, ECG export");
        col.addView(gD.card, lp(-1, -2, 8));
        col.addView(gT.card, lp(-1, -2, 8));
        LinearLayout dt = gD.body;
        LinearLayout dt2 = gT.body;
        TextView t = tv("Everything stays on this phone. The day logger holds the raw history and exports it as one zip.", 12.5f, MUT, 400);
        t.setLineSpacing(0, 1.2f);
        t.setPadding(0, 0, 0, 0);
        dt.addView(t);
        dt.addView(pillButton("Import a pull (zip)", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { pickZip(); } }), lp(-1, dpi(48), 12));
        dt.addView(pillButton("Export and send data", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { ExportScreen.show(HealthActivity.this); } }), lp(-1, dpi(48), 12));
        TextView exNote = tv("Pick a period, make one dated zip, send it. Earlier exports are listed with their date and time.", 11.5f, MUT, 400);
        exNote.setPadding(0, dpi(6), 0, 0);
        dt.addView(exNote);
        // 0.147.0 E1 begin
        if (!CopyB.B && !CopyB.H) {
            dt.addView(pillButton("Export everything (all straps + H10)", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { exportAll147(); } }), lp(-1, dpi(48), 12));
            String eaLine = "", eaU = "", eaN = "";      // FIX-A (SMOKE-1): the three pref reads in a try, as the rest of the screen
            try { eaLine = ExportAll.uiLine(this); eaU = ExportAll.lastUri(this); eaN = ExportAll.lastName(this); } catch (RuntimeException e) { }
            TextView eaNote = tv(eaLine, 11.5f, MUT, 400);
            eaNote.setPadding(0, dpi(6), 0, 0);
            dt.addView(eaNote);
            final String eaUri = eaU, eaName = eaN;
            if (!eaUri.isEmpty()) dt.addView(pillButton("Send the last export of everything", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { ExportCatalog.send(HealthActivity.this, eaUri, "application/zip", eaName); } }), lp(-1, dpi(48), 8));
        }
        // 0.147.0 E1 end
        dt.addView(pillButton("Daily backup", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { BackupScreen.show(HealthActivity.this); } }), lp(-1, dpi(48), 12));
        dt.addView(pillButton("Storage: space, archive, weekly backup, restore", BLUE, 0xFF05131E, new View.OnClickListener() { @Override public void onClick(View v) { StorageScreen.show(HealthActivity.this); } }), lp(-1, dpi(48), 12));      // 0.36.0
        TextView bkNote = tv("Copies all the app's data every day at a time you choose into Download/" + Backup.ROOT + ".  Backup: " + Backup.shortStatus(this), 11.5f, MUT, 400);
        bkNote.setPadding(0, dpi(6), 0, 0);
        dt.addView(bkNote);
        dt.addView(pillButton("Add beat data to earlier readings", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { rebuildReadings(); } }), lp(-1, dpi(48), 12));      // 0.101.0
        dt2.addView(pillButton("Sleep research: regularity, body clock, sources", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { SleepResearch.show(HealthActivity.this); } }), lp(-1, dpi(48), 12));      // 0.54.0
        dt2.addView(pillButton("Day logger and export", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, DayLogActivity.class)); } }), lp(-1, dpi(48), 12));
        dt2.addView(pillButton("Export ECG data for analysis", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { EcgExport.ask(HealthActivity.this); } }), lp(-1, dpi(48), 8));
        if (res) dt2.addView(pillButton("Live frames (watch the strap's packets arrive)", 0x1A2EE6A8, 0xFF2EE6A8, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(new Intent(HealthActivity.this, LiveFramesActivity.class)); } }), lp(-1, dpi(48), 8));
        if (res) dt2.addView(pillButton("Older screens (ECG tools)", 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { startActivity(oldScreens()); } }), lp(-1, dpi(48), 8));
        TextView imp = tv(importNote, 11.5f, MUT, 400);
        imp.setPadding(0, dpi(10), 0, 0);
        dt.addView(imp);
        try { findHolder.addView(findCard(gV, gD, gR), lp(-1, -2, 0)); } catch (Throwable ignored) { }      // 0.107.0: "Settings" opens Everyday, the first group. 0.64.0 (0.65.0: the wellbeing and insight shortcuts moved to Today; You is settings and data)
        try {
            String sc = StartupClock.line();
            if (!sc.isEmpty()) { TextView sct = tv(sc, 10.5f, MUT, 400); sct.setPadding(dpi(4), dpi(14), dpi(4), 0); col.addView(sct); }      // 0.67.0: where the start-up time goes (this run of the app)
        } catch (Throwable ignored) { }
        return wrap(col);
    }

    // 0.146.0 GTEST begin
    static final String GTEST_NOTE = "Step-by-step strap tests with cues: charge, wear bench, fit with walking, metronome walk, forearm rolls vs taps, wrist on / off cycles, nap SpO2 and the slot rule. "
            + "Each sends only reads and timed raw-data captures (the strap's own timer ends them), writes test_<test>_<time>.csv and a score file that the export carries, and ends with a result card "
            + "(OBSERVED, or not enough data). Open the sheet to see what each needs and how long it takes.";
    // 0.146.0 GTEST end
    // 0.146.0 CATCH begin
    private String catchStatus() { try { return MainActivity.spo2CatchStatus(this); } catch (Throwable t) { return ""; } }
    static String catchModeText(int mode) { return (mode & 1) == 0 ? "window + 4 s" : "alternate + 4 s / - 20 s"; }
    static final String CATCH_NOTE = "On by default, idle until the 1-minute raw optical test has passed. At each SpO2 window the strap's own sleep state predicts (19.5 minutes after it calls sleep, then every 20 minutes while it stays in sleep) the app asks the strap for 90 s "
            + "of its raw red / infrared light (START_RAW_DATA with a 90-s timer; the strap's timer ends it, the app stops it if it did not), so the phone can work out its own SpO2 beside the strap's "
            + "(formula not yet checked). At most 18 a night, about 0.3 MB each; needs the day logger on; never during a reading, a pull or another capture (a reading started during a catch waits for its end). "
            + "Catch start 'alternate' (off by default: the slot rule is already confirmed 8 / 8) starts every second catch 20 s before its window, to see the window under a capture. The 2-hour report capture records 110 s around each event 120. "
            + "The slot-rule test spans one window with a 30-minute capture, once. The plan and every catch go to the app log (CATCH_ lines) and to spo2_catch.csv, which the export carries.";
    // 0.146.0 CATCH end
    static final String RESEARCH_ROW = "Research mode";
    static final String RESEARCH_NOTE = "On: research rows, strap tools and raw names. Off: everyday screens only. Restart strap stays either way.";
    /** 0.117.0 (F4): the Research mode switch, at the top of You > Settings (after this copy's card). Copies B and C are always in Research mode. */
    private View researchModeRow(boolean res) {
        LinearLayout box = new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        final boolean forced = UxKit.copyBC();
        final TextView v = tv(forced ? "On (copies B and C)" : res ? "On" : "Off", 14, BLUE, 600);
        View row = valueRow(RESEARCH_ROW, v, new View.OnClickListener() { @Override public void onClick(View x) {
            if (forced) { android.widget.Toast.makeText(HealthActivity.this, "Copies B and C always show the research rows.", android.widget.Toast.LENGTH_LONG).show(); return; }
            boolean on = !UxKit.research(HealthActivity.this); UxKit.setResearch(HealthActivity.this, on); v.setText(on ? "On" : "Off");
            renderKeepScroll();
        } });
        row.setContentDescription(RESEARCH_ROW + ", " + (forced || res ? "on" : "off") + ". " + RESEARCH_NOTE);
        box.addView(row, lp(-1, dpi(52), 0));
        TextView n = tv(RESEARCH_NOTE, 11.5f, MUT, 400); n.setLineSpacing(0, 1.2f); n.setPadding(0, 0, 0, dpi(6));
        box.addView(n);
        return box;
    }

    /** 0.64.0: a search row. Type a word (backup, scale, wellbeing, trends...) and tap the result. */
    private LinearLayout findCard(final NavG stG, final NavG dtG, final NavG resG) {
        final LinearLayout c = card(16);
        c.addView(caps("FIND"));
        final android.widget.EditText q = new android.widget.EditText(this); q.setHint("Type: backup, scale, wellbeing, trends, export..."); q.setTextColor(INK); q.setHintTextColor(MUT); q.setSingleLine(true); q.setTextSize(15);
        c.addView(q, lp(-1, -2, 6));
        findBox155 = q;      // 0.155.0 FINDKEEP
        final LinearLayout res = new LinearLayout(this); res.setOrientation(LinearLayout.VERTICAL); c.addView(res, lp(-1, -2, 4));
        final String[] lab = { "Wellbeing page", "Heart Watch", "Trends", "Quick guide", "Export and send data", "Daily backup", "Storage: space, archive, weekly backup", "Import a pull (zip)", "Sleep research", "Day logger and export", "Export ECG data for analysis", "Live frames", "Older screens (ECG tools)", "Settings, ECG and lab options", "Your data", "Scale lab (Lab S) steps" };
        final String[] kw = { "mood energy calm minute breathing if then week good things who-5 sleep plan", "rhythm pulse night signs alert notify", "graphs 7 30 90 nights recovery", "help rings colours tabs", "share zip pull send", "copy restore", "space free archive backup share copy", "pull zip load", "regularity body clock", "logger csv", "ecg csv analysis", "packets stream", "ecg tools lab report start reading", "toggles switches notifications strap link battery text size everyday copy multi runs", "export backup import storage", "calibration simulator high-pass corner ladder scale tones old phone" };
        final Runnable[] go = new Runnable[lab.length];
        go[0] = new Runnable() { @Override public void run() { try { startActivity(new Intent(HealthActivity.this, WellbeingActivity.class)); } catch (Throwable ignored) { } } };
        go[1] = new Runnable() { @Override public void run() { showRing(6); } };
        go[2] = new Runnable() { @Override public void run() { if (data != null) Trends.show(HealthActivity.this, data); } };
        go[3] = new Runnable() { @Override public void run() { QuickGuide.show(HealthActivity.this); } };
        go[4] = new Runnable() { @Override public void run() { ExportScreen.show(HealthActivity.this); } };
        go[5] = new Runnable() { @Override public void run() { BackupScreen.show(HealthActivity.this); } };
        go[6] = new Runnable() { @Override public void run() { StorageScreen.show(HealthActivity.this); } };
        go[7] = new Runnable() { @Override public void run() { pickZip(); } };
        go[8] = new Runnable() { @Override public void run() { SleepResearch.show(HealthActivity.this); } };
        go[9] = new Runnable() { @Override public void run() { startActivity(new Intent(HealthActivity.this, DayLogActivity.class)); } };
        go[10] = new Runnable() { @Override public void run() { EcgExport.ask(HealthActivity.this); } };
        go[11] = new Runnable() { @Override public void run() { startActivity(new Intent(HealthActivity.this, LiveFramesActivity.class)); } };
        go[12] = new Runnable() { @Override public void run() { startActivity(oldScreens()); } };
        go[13] = new Runnable() { @Override public void run() { goToNav(stG); } };
        go[14] = new Runnable() { @Override public void run() { goToNav(dtG); } };
        go[15] = new Runnable() { @Override public void run() { android.widget.Toast.makeText(HealthActivity.this, "Switch on 'Scale lab (S) in the ECG Lab' under Research and tests > Research, then ECG tab > Lab > S > Open: the seven steps are at the top.", android.widget.Toast.LENGTH_LONG).show(); goToNav(resG); } };
        final Runnable refresh = new Runnable() { @Override public void run() {
            res.removeAllViews(); String[] tok = q.getText().toString().toLowerCase(Locale.UK).trim().split("\\s+"); int shown = 0; boolean any = !q.getText().toString().trim().isEmpty();
            final int[] dflt = { 13, 14, 4, 5, 15 };      // 0.65.0: with nothing typed the row lists settings and data, not wellbeing
            for (int ii = 0; ii < lab.length && shown < 6; ii++) {
                if (!any && ii >= dflt.length) break; final int i = any ? ii : dflt[ii];
                String hay = (lab[i] + " " + kw[i]).toLowerCase(Locale.UK); boolean ok = true; if (any) for (String t : tok) if (!t.isEmpty() && !hay.contains(t)) { ok = false; break; }
                if (!ok) continue; final int k = i;
                res.addView(pillButton(lab[i], 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { try { go[k].run(); } catch (Throwable ignored) { } } }), lp(-1, dpi(48), 6)); shown++;
            }
            if (any) shown += findRows151(q.getText().toString(), lab, res);      // 0.151.0 FINDALL
            if (any && shown == 0) res.addView(tv("Nothing matches. Try one word.", 12, MUT, 400));
        } };
        q.addTextChangedListener(new android.text.TextWatcher() { @Override public void beforeTextChanged(CharSequence s, int a, int b, int d) { } @Override public void onTextChanged(CharSequence s, int a, int b, int d) { refresh.run(); } @Override public void afterTextChanged(android.text.Editable e) { } });
        refresh.run();
        return c;
    }

    // 0.151.0 FINDALL begin
    /** The settings rows that match, as buttons under the page results (8 at most, names before notes). Returns how many were added. */
    private int findRows151(final String query, String[] pages, LinearLayout res) {
        int n = 0;
        try {
            final ArrayList<FindRows.Hit> all = new ArrayList<>();
            for (int i = 0; i < navGs.size(); i++) if (navGs.get(i).card.getParent() != null) FindRows.collect(navGs.get(i).body, i, all);
            View page = lastScroll == null || lastScroll.getChildCount() == 0 ? null : lastScroll.getChildAt(0);
            if (page instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) page).getChildCount(); i++) {
                View c = ((ViewGroup) page).getChildAt(i); boolean skip = c == res.getParent() || c == ((View) res.getParent()).getParent();
                for (NavG g : navGs) if (g.card == c) skip = true;
                if (!skip) FindRows.collect(c, -1, all);
            }
            if (UxKit.research(this)) for (String m : FindRows.MORE) { FindRows.Hit h = new FindRows.Hit(); h.label = m; h.group = -2; all.add(h); }
            for (String m : FindRows.ON_ECG) { FindRows.Hit h = new FindRows.Hit(); h.label = m; h.group = -3; all.add(h); }
            java.util.HashSet<String> seen = new java.util.HashSet<>(java.util.Arrays.asList(pages)); seen.add("Open all"); seen.add("Close all");
            for (int rank = 0; rank < 2; rank++) for (final FindRows.Hit h : all) {
                if (n >= 8 || !FindRows.hit(query, h.label, h.words) || FindRows.rank(query, h.label) != rank || !seen.add(h.label)) continue;
                res.addView(pillButton(h.label, 0x1AFFFFFF, INK, new View.OnClickListener() { @Override public void onClick(View v) { try { goRow151(h); } catch (Throwable ignored) { } } }), lp(-1, dpi(48), 6)); n++;
            }
        } catch (Throwable ignored) { }
        return n;
    }
    private void goRow151(FindRows.Hit h) {
        if (h.group == -3) { new AlertDialog.Builder(this).setTitle(h.label).setMessage(FindRows.ON_ECG_HOW).setPositiveButton("OK", null).show(); return; }
        try { android.view.inputmethod.InputMethodManager im = (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE); if (im != null && getCurrentFocus() != null) im.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0); } catch (Throwable ignored) { }
        View row = h.row; NavG g = h.group >= 0 && h.group < navGs.size() ? navGs.get(h.group) : null;
        if (h.group == -2) {
            for (NavG x : navGs) if ("research".equals(x.key)) g = x;
            if (g == null) return;
            View bar = FindRows.bar(g.body, "RESEARCH"); if (bar != null) bar.performClick();
            row = FindRows.byLabel(g.body, h.label);
        }
        if (g != null && !g.open) setNav(g, true);
        if (row == null) { android.widget.Toast.makeText(this, "That row is not in this copy.", android.widget.Toast.LENGTH_SHORT).show(); return; }
        FindRows.show(lastScroll, row);
    }
    // 0.151.0 FINDALL end
    private View avatar(final float frac) {
        final String letter = name().isEmpty() ? "A" : name().substring(0, 1).toUpperCase(Locale.UK);
        return new View(this) {
            private Bitmap bm; private int bmPx;                    // 0.95.0: the avatar ring was a dot field (DotRing), gold to rose; 0.108.2: a sphere, the dot field stays as the fallback
            private final SphereRing.Trace sphereTrace = new SphereRing.Trace(); private boolean sphereFailed;
            @Override protected void onDetachedFromWindow() { super.onDetachedFromWindow(); bm = null; bmPx = 0; }
            @Override protected void onDraw(Canvas cv) {
                Context c = getContext();
                float size = getWidth(), cx = size / 2f, cy = size / 2f, k = size / 170f;      // 0.67.0: scales with its size
                int px = Math.round(size);
                boolean sphere = false;
                if (px >= 8 && !sphereFailed) {
                    try { sphere = SphereRing.draw(cv, getResources().getDisplayMetrics().density, cx, cy, size * 0.9f, frac, 0xFFF2B35B, 0xA7A700L, sphereTrace); }
                    catch (Throwable e) { sphereFailed = true; sphere = false; }
                }
                if (!sphere && px >= 8 && (bm == null || bmPx != px)) { bm = DotRing.gradientBitmap(px, frac, 0xFFF2B35B, 0xFFFF8CA2, 0xA7A700L, -90f, 360f); bmPx = px; }
                if (!sphere && bm != null) cv.drawBitmap(bm, 0, 0, null);
                Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
                t.setColor(INK); t.setTextAlign(Paint.Align.CENTER); t.setTypeface(font(c, 200)); t.setTextSize(dp(c, 62) * k);
                cv.drawText(letter, cx, cy + dp(c, 22) * k, t);
            }
        };
    }

    private View toggleRow(String label, final SharedPreferences prefs, final String key) { return toggleRow(label, prefs, key, true); }

    private String quietText(SharedPreferences p) {      // 0.57.0
        if (!p.getBoolean("quiet_phone", false)) return "Off";
        return QuietPhone.granted(this) ? "On (Alarms only during a reading)" : "On, needs access";
    }

    private static String smoothText(SharedPreferences p) {
        int md = p.getInt("ecg_smooth500", 2);
        return md == 1 ? "Light" : md == 0 ? "Off" : "Smooth";
    }

    private static String liveRawModeText(SharedPreferences p) {
        int md = p.getInt("ecg_liveraw_mode", 1);
        return md == 1 ? "On at start" : md == 2 ? "Staged" : "Off";
    }

    private View toggleRow(String label, final SharedPreferences prefs, final String key, final boolean def) {
        LinearLayout r = hrow();
        r.addView(tv(label, 14, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        final Toggle t = new Toggle(this, prefs.getBoolean(key, def));
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { boolean on = !prefs.getBoolean(key, def); prefs.edit().putBoolean(key, on).apply(); t.set(on); } });
        r.addView(t, new LinearLayout.LayoutParams(dpi(46), dpi(28)));
        r.setBackground(null);
        // was: r.setMinimumHeight(tapMin());      // 0.155.0 ROWGROW (was)
        r.setMinimumHeight(Math.max(dpi(52), tapMin()));      // 0.155.0 ROWGROW
        if (followLock && FollowerLink.synced(key)) lockRow(r, t, key, label);      // 0.108.0: copy A sets it
        return r;
    }

    private View valueRow(String label, TextView value, View.OnClickListener l) {
        LinearLayout r = hrow();
        r.addView(tv(label, 14, INK, 400), new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(value);
        r.setOnClickListener(l);
        // was: r.setMinimumHeight(tapMin());      // 0.155.0 ROWGROW (was)
        r.setMinimumHeight(Math.max(dpi(52), tapMin()));      // 0.155.0 ROWGROW
        return r;
    }

    /** 0.108.0: a value row of a synced setting (key): greyed and read-only in a follower while copy A sets it. */
    private View valueRow(String label, TextView value, View.OnClickListener l, String key) {
        View r = valueRow(label, value, l);
        if (followLock && FollowerLink.synced(key)) lockRow(r, null, key, label);
        return r;
    }

    /** The small pill switch. */
    static final class Toggle extends View {
        private boolean on;
        Toggle(Context c, boolean on) { super(c); this.on = on; }
        void set(boolean v) { on = v; invalidate(); }
        @Override protected void onDraw(Canvas cv) {
            Context c = getContext();
            float w = getWidth(), h = getHeight();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (on) p.setShader(new LinearGradient(0, 0, w, h, 0xFF37B6F6, 0xFF1788E8, Shader.TileMode.CLAMP)); else p.setColor(0x1FFFFFFF);
            cv.drawRoundRect(new RectF(0, 0, w, h), h / 2f, h / 2f, p);
            p.setShader(null);
            p.setColor(0xFFFFFFFF);
            float r = h / 2f - dp(c, 3);
            cv.drawCircle(on ? w - h / 2f : h / 2f, h / 2f, r, p);
        }
    }

    /** 0.54.0: change the ECG scale. Each reading keeps the scale it was made with (note uv_per_count); the readings table shows older ones at the scale in use now. */
    private void askScale(final TextView target, final TextView note) {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(String.format(Locale.US, "%.5f", ScaleSetting.uv()));
        new AlertDialog.Builder(this).setTitle("ECG scale, microvolts per count")
                .setMessage("0.06358 = 1 V / (2^17 \u00d7 gain 120). Held runs measured 0.0636 \u00b5V per count (95 % 0.059-0.066): the TRI meter run with the strap's own high-pass pole (0.405 s, from events with no phone in the path). The strap's own microvolt stream uses 64/1000, the gain-120 value, and an Apple Watch comparison gives 0.061-0.066. Gain 160 (0.0477) is strongly disfavoured. Until the known-voltage cell step, every microvolt figure carries \"" + ScaleSetting.SCALE_TAG + "\". "
                        + "Only mark it verified after that run. Heart rate, HRV and timing do not depend on it.")
                .setView(e)
                .setPositiveButton("Set (provisional)", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface di, int w) { applyScale(e, false, target, note); }
                })
                .setNeutralButton("Set and mark verified", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface di, int w) { applyScale(e, true, target, note); }
                })
                .setNegativeButton("Reset", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface di, int w) { ScaleSetting.reset(HealthActivity.this); target.setText(String.format(Locale.UK, "%.5f", ScaleSetting.uv())); note.setText(ScaleSetting.status()); }
                }).show();
    }

    /** 0.79.0: one extra high-pass corner for the scenario list of every report (0 removes it). */
    /** 0.116.0 (N3): this copy's strap high-pass corner, 0.20 to 0.60 Hz with 3 decimals; setting it also makes it the headline corner (EcgScenario.setCopyCorner). */
    private void askCopyCorner(final TextView target) {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(String.format(Locale.US, "%.3f", EcgIntervals.COPY_FC_HZ > 0 ? EcgIntervals.COPY_FC_HZ : EcgScenario.copyDefault()));
        new AlertDialog.Builder(this).setTitle("Strap corner, copy " + EcgScenario.letter() + ", Hz")
                .setMessage("The strap's own high-pass corner, 0.20 to 0.60 Hz, 3 decimals. Stored for this copy only. New readings, the report strip and the replay undo it (it becomes the headline corner).")
                .setView(e)
                .setPositiveButton("Set", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface di, int w) {
                        try {
                            double v = Double.parseDouble(e.getText().toString().trim().replace(',', '.'));
                            if (EcgScenario.setCopyCorner(HealthActivity.this, v)) target.setText(EcgScenario.copyShort());
                            else android.widget.Toast.makeText(HealthActivity.this, "A corner between 0.20 and 0.60 Hz only.", android.widget.Toast.LENGTH_SHORT).show();
                        } catch (NumberFormatException ex) { android.widget.Toast.makeText(HealthActivity.this, "A number such as 0.393.", android.widget.Toast.LENGTH_SHORT).show(); }
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void askCustomCorner(final TextView target, final TextView head, final TextView note) {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setText(String.format(Locale.US, "%.2f", EcgIntervals.SCEN_CUSTOM_HZ));
        new AlertDialog.Builder(this).setTitle("Custom corner, Hz")
                .setMessage("Adds one more strap high-pass corner (0.01 to 3 Hz) to the scenario list of every new report. 0 removes it. To make it the headline, tap \"ECG strap model\" until it shows.")
                .setView(e)
                .setPositiveButton("Set", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface di, int w) {
                        try {
                            double v = Double.parseDouble(e.getText().toString().trim().replace(',', '.'));
                            if (EcgScenario.setCustom(HealthActivity.this, v)) { target.setText(EcgScenario.customShort()); head.setText(EcgScenario.headlineShort()); note.setText(EcgScenario.status()); }
                            else android.widget.Toast.makeText(HealthActivity.this, "0, or a corner between 0.01 and 3 Hz.", android.widget.Toast.LENGTH_SHORT).show();
                        } catch (NumberFormatException ignored) { }
                    }
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void applyScale(EditText e, boolean verified, TextView target, TextView note) {
        try {
            double v = Double.parseDouble(e.getText().toString().trim().replace(',', '.'));
            if (v > 0.02 && v < 0.2) { ScaleSetting.set(this, v, verified); target.setText(String.format(Locale.UK, "%.5f", ScaleSetting.uv())); note.setText(ScaleSetting.status()); }
            else android.widget.Toast.makeText(this, "A scale between 0.02 and 0.2 only.", android.widget.Toast.LENGTH_SHORT).show();
        } catch (NumberFormatException ignored) { }
    }

    private void askMaxHr(final TextView target) {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setText(HrProfile.peak(this) > 0 ? String.valueOf(HrProfile.peak(this)) : "");
        e.setHint(String.valueOf(maxHr()));
        new AlertDialog.Builder(this).setTitle("Measured peak heart rate (bpm)")
                .setMessage("The highest heart rate you have reached in a hard, all-out effort (a chest strap reads it best). Leave blank to use 208 - 0.7 x age (Tanaka), worked out from your year of birth (Healthspan details). Used by the zones, effort, Activity and Healthspan.")
                .setView(e)
                .setPositiveButton("Save", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface di, int w) {
                        String t = e.getText().toString().trim();
                        try {
                            if (t.isEmpty()) { HrProfile.setPeak(HealthActivity.this, 0); target.setText(maxHr() + " bpm"); load(); return; }
                            int v = Integer.parseInt(t);
                            if (v >= 120 && v <= 230) { HrProfile.setPeak(HealthActivity.this, v); target.setText(v + " bpm (measured)"); load(); }
                        } catch (NumberFormatException ignored) { }
                    }
                }).setNegativeButton("Cancel", null).show();
    }

    // 0.149.0 W begin
    /** 0.149.0 W: the opening screen, decided on Today's own onCreate. Shown only on a cold start from the launcher icon (MainActivity noted it, no saved state, a plain hand-off: no tab or ring
     *  extra), on every such start (not once a process), with the switch on. Any error before it is attached: no overlay; after: each step removes it. */      // 0.150.0 U4 (REVIEW149 NIT-1): 'once in this process' dropped (f2c8345)
     // was: *  extra), once in this process, with the switch on. Any error before it is attached: no overlay; after: each step removes it. */      // 0.150.0 U4 (was)
    private void openingMaybe149(FrameLayout root, boolean fresh, boolean plain, HealthSnap hs) {
        try {
            boolean marked = Opening.takeLaunch(android.os.SystemClock.uptimeMillis());      // always taken, so a later screen never inherits this launch's note
            // was: if (!Opening.shouldShow(fresh, marked, plain, Opening.ran, Opening.on(this))) return;      // 0.149.0 W (was)
            // was: Opening.ran = true;      // 0.149.0 W (was)
            if (!Opening.shouldShow(fresh, marked, plain, Opening.on(this))) return;      // 0.149.0 W: every launcher cold start of Today (coordinator: the logger keeps the process alive, so 'once a process' would almost never show it)
            openingShow149(root, hs);
        // was: } catch (Throwable t) { Opening.ran = true; }      // 0.149.0 W (was)
        } catch (Throwable ignored) { }      // 0.149.0 W: an error = no overlay
    }

    /** Builds the overlay over the Today just drawn and runs its timing (Opening.plan). The data are read on a worker; whatever is not in after Opening.DATA_MS is left out. */
    private void openingShow149(final FrameLayout root, HealthSnap hs) {
        final long t0 = android.os.SystemClock.uptimeMillis();
        final boolean reduced = !android.animation.ValueAnimator.areAnimatorsEnabled();      // the system's 'remove animations' (animator scale 0)
        final long[] plan = Opening.plan(reduced);
        final Opening.Overlay ov = new Opening.Overlay(this, root);
        ov.setBackgroundColor(BG);
        ov.addView(new GlowBg(this), new FrameLayout.LayoutParams(-1, -1));
        final int side = Opening.sphereSide(getResources().getDisplayMetrics().widthPixels, getResources().getDisplayMetrics().heightPixels);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dpi(28), 0, dpi(28), dpi(48));
        final Opening.Sphere sph = new Opening.Sphere(this);
        sph.setAlpha(0f);
        col.addView(sph, new LinearLayout.LayoutParams(side, side));
        final String label = Opening.appLabel(this), greet = Opening.greetingLine(java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY), name());
        final TextView lab = caps(label.toUpperCase(Locale.UK));
        lab.setGravity(Gravity.CENTER);
        col.addView(lab, lp(-1, -2, 18));
        final TextView gt = tv(greet, 28, INK, 400);
        gt.setGravity(Gravity.CENTER);
        col.addView(gt, lp(-1, -2, 10));
        final TextView line = tv("", 14, MUT, 400);
        line.setGravity(Gravity.CENTER);
        line.setLineSpacing(0, 1.2f);
        line.setAlpha(0f);
        col.addView(line, lp(-1, -2, 12));
        ov.addView(col, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        ov.setContentDescription(label + ". " + greet + ".");
        ov.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { ov.end(true); } });      // a tap anywhere skips it at once
        lab.setAlpha(reduced ? 1f : 0f); gt.setAlpha(reduced ? 1f : 0f);
        root.addView(ov, new FrameLayout.LayoutParams(-1, -1));
        try { openingRun149(ov, sph, lab, gt, line, side, reduced, plan, t0, hs); } catch (Throwable t) { ov.end(true); }      // attached: any error takes it off
    }

    /** The attached overlay's timing: texts in, the worker (data, then the sphere bake), the data line, the end and the cap. */
    private void openingRun149(final Opening.Overlay ov, final Opening.Sphere sph, TextView lab, TextView gt, final TextView line, int side, final boolean reduced, final long[] plan, final long t0, HealthSnap hs) {
        final int ri = EcgRing.ringRadius(side / 2f * 0.82f);      // EcgRing.RingView's radius rule for a view of this side
        if (!reduced) { lab.animate().alpha(1f).setDuration(plan[0]); gt.animate().alpha(1f).setDuration(plan[0]); }
        final Opening.Snap sn = Opening.snap(hs);
        final Context app = getApplicationContext();
        Thread w = new Thread(new Runnable() { @Override public void run() {
            Opening.Data d = null;
            try { d = Opening.read(app, sn, System.currentTimeMillis()); } catch (Throwable ignored) { }
            final Opening.Data dd = d; final long took = android.os.SystemClock.uptimeMillis() - t0;
            ov.h.post(new Runnable() { @Override public void run() { openingData149(ov, sph, line, dd, took, reduced, t0, plan); } });
            if (ov.ending) return;      // skipped or ended already: no bake
            Bitmap[] l = null;
            try { l = SphereRing.layers(ri, GOLD, Opening.SEED, false); } catch (Throwable ignored) { }      // baked here, never on the UI thread; not kept in the shared cache (shown once)
            final Bitmap[] ll = l;
            ov.h.post(new Runnable() { @Override public void run() { openingSphere149(ov, sph, ll, ri, reduced, t0, plan); } });
        } }, "opening");
        w.start();
        ov.h.postDelayed(new Runnable() { @Override public void run() {
            try { if (!ov.ending && line.getText().length() > 0) { if (reduced) line.setAlpha(1f); else line.animate().alpha(1f).setDuration(plan[2]); } } catch (Throwable t) { ov.end(true); }
        } }, plan[1]);
        ov.h.postDelayed(new Runnable() { @Override public void run() { ov.end(reduced); } }, plan[3]);      // normal: fade out over plan[4]; no animations: at once
        ov.h.postDelayed(new Runnable() { @Override public void run() { ov.end(true); } }, Opening.CAP_MS);      // whatever happened, gone by then
    }

    /** The worker's data on the UI thread: used only when it came within Opening.DATA_MS (else the sphere stays without the data lines and pulses at 60 bpm, gently). */
    private void openingData149(Opening.Overlay ov, Opening.Sphere sph, TextView line, Opening.Data d, long took, boolean reduced, long t0, long[] plan) {
        try {
            if (ov.ending || d == null || !Opening.useData(took)) return;
            ov.hr = d.hr;
            if (d.L != null) sph.beat(d.L, d.v, d.pre);
            if (d.line != null && !d.line.isEmpty()) {
                line.setText(d.line);
                ov.setContentDescription(ov.getContentDescription() + " " + d.line);
                if (reduced) line.setAlpha(1f);
                else if (android.os.SystemClock.uptimeMillis() - t0 >= plan[1]) line.animate().alpha(1f).setDuration(plan[2]);
            }
        } catch (Throwable t) { ov.end(true); }
    }

    /** The baked sphere on the UI thread: fades in (static when animations are off), then pulses once a beat. Too late to be seen properly (after plan[3] - plan[0]): left out. */
    private void openingSphere149(final Opening.Overlay ov, final Opening.Sphere sph, Bitmap[] l, int ri, boolean reduced, long t0, long[] plan) {
        try {
            if (ov.ending || l == null) return;
            if (!reduced && android.os.SystemClock.uptimeMillis() - t0 > plan[3] - plan[0]) return;
            sph.layers(l, ri);
            if (reduced) { sph.setAlpha(1f); return; }      // no pulse without animations
            sph.animate().alpha(1f).setDuration(plan[0]).withEndAction(new Runnable() { @Override public void run() { ov.pulse(sph); } });
        } catch (Throwable t) { ov.end(true); }
    }

    /** 0.149.0 W: the opening screen's rules (pure: OpeningTest), its reads (memory, two preference files, the files folder; never the database; nothing written), its sphere view and its overlay. */
    static final class Opening {
        private Opening() {}

        static final String KEY = "opening";                       // prefs "ux" (UxKit.sp): You > Settings > Display > Opening screen, default on
        static final String NOTE = "The opening screen shows for about two seconds when the app starts fresh from its icon; a tap skips it.";
        static final long MARK_MS = 15000L;                        // a launcher note older than this does not belong to this Today
        static final long SPHERE_IN_MS = 400L, LINE_AT_MS = 800L, LINE_FADE_MS = 300L, OUT_AT_MS = 1650L, OUT_MS = 350L;      // about 2.0 s in all
        static final long STATIC_MS = 800L, DATA_MS = 300L, CAP_MS = 4000L;      // no animations: shown still for 0.8 s; data later than 0.3 s left out; never longer than 4 s
        static final int HR_MIN = 40, HR_MAX = 120, HR_NONE = 60;  // the pulse's heart rate is clamped to 40-120; none stored = 60, gently
        static final float AMP = 0.035f, AMP_GENTLE = 0.015f;      // the sphere grows by this share at each beat
        static final long SEED = 0x45C6L;                          // EcgRing.RingView's sphere seed: the same sphere as the ECG card's ring
        static final int MAX_HEADS = 6;                            // report heads read at most to find the newest whole reading (fragments skipped)
        // was: static volatile boolean ran;                               // shown (or tried) once in this process      // 0.149.0 W (was)
        private static volatile long markedAt = -1L;               // uptime ms of the launcher launch MainActivity noted, -1 = none

        // ---- the rules (pure)
        /** A launcher cold start of MainActivity: no saved state, ACTION_MAIN with CATEGORY_LAUNCHER, not reopened from Recents, not the invisible link host, not a call for the old screens. */
        static boolean launcher(String action, boolean launcherCategory, int flags, boolean fresh, boolean hostOnly, boolean wantsOld) {
            return fresh && android.content.Intent.ACTION_MAIN.equals(action) && launcherCategory && (flags & android.content.Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0 && !hostOnly && !wantsOld;
        }
        /** The note belongs to this Today when it is 0 to MARK_MS old. */
        static boolean fresh(long markedAtMs, long nowMs) { return markedAtMs >= 0 && nowMs - markedAtMs >= 0 && nowMs - markedAtMs <= MARK_MS; }
        // was: /** Show it: no saved state (not a rotation or a rebuild), this launch came from the launcher, a plain hand-off (no tab or ring extra: not a notification or another screen), not yet in this process, switch on. */      // 0.149.0 W (was)
        // was: static boolean shouldShow(boolean noSavedState, boolean fromLauncher, boolean plainIntent, boolean ranAlready, boolean switchOn) {      // 0.149.0 W (was)
            // was: return noSavedState && fromLauncher && plainIntent && !ranAlready && switchOn;      // 0.149.0 W (was)
        /** Show it: no saved state (not a rotation or a rebuild), this launch came from the launcher, a plain hand-off (no tab or ring extra: not a notification or another screen), switch on; on every such cold start of Today (coordinator, 22 Dec: no once-a-process gate). */      // 0.149.0 W
        static boolean shouldShow(boolean noSavedState, boolean fromLauncher, boolean plainIntent, boolean switchOn) {      // 0.149.0 W
            return noSavedState && fromLauncher && plainIntent && switchOn;      // 0.149.0 W
        }
        // was: /** 'Good morning' 05:00-11:59, 'Good afternoon' 12:00-17:59, 'Good evening' otherwise. */      // 0.149.0 W (was)
        // was: static String greeting(int hour) { int h = ((hour % 24) + 24) % 24; return h >= 5 && h < 12 ? "Good morning" : h >= 12 && h < 18 ? "Good afternoon" : "Good evening"; }      // 0.149.0 W (was)
        /** Today's own hour bands (UxLogic.slot, the heading 'Good morning' / 'Today' / 'Good evening'), so the two never disagree: 'Good morning' 04:00-10:59, 'Hello' 11:00-17:59 (Today's heading says 'Today' then), 'Good evening' 18:00-03:59. */      // 0.149.0 W
        static String greeting(int hour) { int slot = UxLogic.slot(hour); return slot == 0 ? "Good morning" : slot == 2 ? "Good evening" : "Hello"; }      // 0.149.0 W: coordinator, 22 Dec
        /** The greeting with the name Today already uses ('Hi, <name>'), when there is one. */
        static String greetingLine(int hour, String name) { String n = name == null ? "" : name.trim(); return greeting(hour) + (n.isEmpty() ? "" : ", " + n); }
        /** The heart rate the sphere pulses at: clamped to HR_MIN..HR_MAX; HR_NONE when none (NaN or not above 0). */
        static int pulseHr(double hr) { return !(hr > 0) || Double.isInfinite(hr) ? HR_NONE : (int) Math.round(Math.max(HR_MIN, Math.min(HR_MAX, hr))); }
        /** One beat in ms at that heart rate. */
        static long periodMs(double hr) { return Math.round(60000.0 / pulseHr(hr)); }
        /** A gentle pulse when no heart rate is stored. */
        static float amp(double hr) { return !(hr > 0) || Double.isInfinite(hr) ? AMP_GENTLE : AMP; }
        /** The sphere's scale at phase 0..1 of a beat: up to 1 + amp over the first tenth, then easing back (the beat starts at phase 0). */
        static float pulseScale(float phase, float amp) {
            float p = phase - (float) Math.floor(phase), k = p < 0.10f ? (float) Math.sin(p / 0.10f * Math.PI / 2.0) : (float) Math.exp(-(p - 0.10f) / 0.18f);
            return 1f + amp * k;
        }
        /** The timing: {sphere / text fade-in, data line at, its fade-in, end at, fade-out}; no animations = shown still for STATIC_MS and gone at once. */
        static long[] plan(boolean reduced) { return reduced ? new long[] { 0L, 0L, 0L, STATIC_MS, 0L } : new long[] { SPHERE_IN_MS, LINE_AT_MS, LINE_FADE_MS, OUT_AT_MS, OUT_MS }; }
        /** Data are shown only when they came within DATA_MS (a failed read gives none). */
        static boolean useData(long tookMs) { return tookMs >= 0 && tookMs <= DATA_MS; }
        /** The sphere view's side in px: 62 % of the width, at most 36 % of the height, at least 120 px. */
        static int sphereSide(int widthPx, int heightPx) { return Math.max(120, Math.round(Math.min(0.62f * widthPx, 0.36f * heightPx))); }
        /** The one line in words: last night's recovery in the Today ring's words (RecoveryV2's bands, as DailyViews.plan) when it is scored and the night ended within 24 h; else the last ECG
         *  reading's day; else null (no line). No number, no colour. */
        static String dataLine(double recovery, long nightEndSec, long nowSec, long lastEcgMs, long nowMs, java.util.TimeZone tz) {
            if (!Double.isNaN(recovery) && nightEndSec > 0 && nowSec - nightEndSec >= 0 && nowSec - nightEndSec <= 86400L) return "Last night: " + RecoveryV2.bandName(RecoveryV2.bandOf(recovery));
            if (lastEcgMs > 0) return "Last ECG reading: " + ecgWhen(lastEcgMs, nowMs, tz);
            return null;
        }
        /** 'today, 08:28', 'yesterday, 21:15', else 'Sat 19 Dec' (UK words, the phone's zone). */
        static String ecgWhen(long ms, long nowMs, java.util.TimeZone tz) {
            java.util.Calendar c = java.util.Calendar.getInstance(tz, Locale.UK); c.setTimeInMillis(nowMs);
            int y = c.get(java.util.Calendar.YEAR), d = c.get(java.util.Calendar.DAY_OF_YEAR);
            c.add(java.util.Calendar.DAY_OF_YEAR, -1); int y1 = c.get(java.util.Calendar.YEAR), d1 = c.get(java.util.Calendar.DAY_OF_YEAR);
            c.setTimeInMillis(ms); int ry = c.get(java.util.Calendar.YEAR), rd = c.get(java.util.Calendar.DAY_OF_YEAR);
            SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.UK); hm.setTimeZone(tz);
            if (ry == y && rd == d) return "today, " + hm.format(new Date(ms));
            if (ry == y1 && rd == d1) return "yesterday, " + hm.format(new Date(ms));
            SimpleDateFormat day = new SimpleDateFormat("EEE d MMM", Locale.UK); day.setTimeZone(tz);
            return day.format(new Date(ms));
        }
        /** The newest night's resting heart rate (lowest five minutes) in Heart Watch's kept nights (prefs 'heartwatch' key 'nights': 'bed,tst,hrLow5,rmssd,skin,br,spo2' a line), NaN when none. */
        static double nightsHr(String nights) {
            double hr = Double.NaN; long best = Long.MIN_VALUE;
            if (nights == null) return hr;
            for (String ln : nights.split("\n")) {
                String[] q = ln.split(",", -1); if (q.length != 7) continue;
                try { long bed = Long.parseLong(q[0].trim()); double h = q[2].trim().isEmpty() ? Double.NaN : Double.parseDouble(q[2].trim()); if (h > 0 && bed > best) { best = bed; hr = h; } } catch (NumberFormatException ignored) { }
            }
            return hr;
        }
        /** The report's own average beat (meta 'ecg-beat', OwnBeat.tag: step and start in ms, microvolts) on EcgBoard's 500 Hz window: AVG_PRE samples before R (250 ms) to AVG_POST after,
         *  linear between the stored points, 0 (its PR level) outside them. null when there is no beat or R is not inside it. */
        static float[] beatFromTag(OwnBeat.Beat b) {
            if (b == null || b.v == null || b.v.length < 2 || !(b.step > 0)) return null;
            double end = b.start + (b.v.length - 1) * b.step; if (b.start > 0 || end < 0) return null;
            int n = EcgBoard.AVG_PRE + EcgBoard.AVG_POST + 1; float[] out = new float[n];
            for (int i = 0; i < n; i++) {
                double t = (i - EcgBoard.AVG_PRE) * 1000.0 / EcgBoard.FS, x = (t - b.start) / b.step; int j = (int) Math.floor(x);
                if (j < 0 || j >= b.v.length - 1) { out[i] = j == b.v.length - 1 && x == j ? (float) b.v[j] : 0f; continue; }
                double f = x - j; out[i] = (float) (b.v[j] * (1 - f) + b.v[j + 1] * f);
            }
            return out;
        }
        /** EcgRing.MAX_PER_TURN equal gaps at the heart rate (30 to 200 bpm, else HR_NONE): every gap counts as measured, so the ring has no grey stretch. */
        static double[] regularGaps(double hr) {
            double h = hr >= 30 && hr <= 200 ? hr : HR_NONE; double[] g = new double[EcgRing.MAX_PER_TURN];
            java.util.Arrays.fill(g, 60000.0 / h); return g;
        }

        // ---- launch note (MainActivity -> Today)
        /** MainActivity.onCreate: notes a launcher cold start (read-only, nothing stored). */
        static void noteLaunch(android.content.Intent i, boolean fresh, boolean hostOnly) {
            try {
                boolean old = i != null && (i.getBooleanExtra("stay", false) || i.getBooleanExtra("start_ecg", false) || i.getStringExtra("open_report") != null);      // MainActivity's own 'wants the old screens' test
                if (i != null && launcher(i.getAction(), i.hasCategory(android.content.Intent.CATEGORY_LAUNCHER), i.getFlags(), fresh, hostOnly, old)) markedAt = android.os.SystemClock.uptimeMillis();
            } catch (Throwable ignored) { }
        }
        /** Today.onCreate: whether this Today follows a noted launcher launch; the note is cleared either way. */
        static boolean takeLaunch(long nowMs) { long m = markedAt; markedAt = -1L; return fresh(m, nowMs); }
        static boolean on(Context c) { try { return UxKit.sp(c).getBoolean(KEY, true); } catch (Throwable t) { return false; } }
        /** The app's own label (the manifest's ${appLabel}: MG Heart, MG Heart B, C or H10). */
        static String appLabel(Context c) {
            try { CharSequence s = c.getApplicationInfo().loadLabel(c.getPackageManager()); if (s != null && s.length() > 0) return s.toString(); } catch (Throwable ignored) { }
            return "MG Heart";
        }

        // ---- reads
        /** What Today already holds in memory (HealthSnap, the last load of this process, if fresh): taken on the UI thread, no disk. */
        static final class Snap { double rec = Double.NaN, hr = Double.NaN; long nightEnd; java.io.File file; long fileMs; }
        static Snap snap(HealthSnap hs) {
            Snap s = new Snap();
            try {
                HealthModel.Data d = hs == null ? null : hs.data;
                if (d != null && d.day != null) { s.rec = d.day.recovery; if (d.day.night != null) { s.nightEnd = d.day.night.endTs; s.hr = d.day.night.hrLow5; } }
                if (d != null && d.readings != null && !d.readings.isEmpty() && d.readings.get(0).file != null) { s.file = d.readings.get(0).file; s.fileMs = d.readings.get(0).timeMs; }
            } catch (Throwable ignored) { }
            return s;
        }
        /** What the screen shows from stored data; each part may be missing. */
        static final class Data { double hr = Double.NaN; String line; EcgRing.Layout L; float[] v; int pre; }
        /** Worker thread only. Each part in its own try: a failed part is left out, the others stay. */
        static Data read(Context c, Snap s, long nowMs) {
            Data d = new Data();
            try { d.hr = !Double.isNaN(s.hr) && s.hr > 0 ? s.hr : nightsHr(c.getSharedPreferences(AlertWatch.PREFS, Context.MODE_PRIVATE).getString("nights", "")); } catch (Throwable ignored) { }
            java.io.File f = s.file; long fMs = s.fileMs; String head = null;
            try { if (f == null) { Object[] nr = newestReading(c.getExternalFilesDir(null)); if (nr != null) { f = (java.io.File) nr[0]; fMs = (Long) nr[1]; head = (String) nr[2]; } } } catch (Throwable ignored) { }
            try { d.line = dataLine(s.rec, s.nightEnd, nowMs / 1000L, f != null ? fMs : 0L, nowMs, java.util.TimeZone.getDefault()); } catch (Throwable ignored) { }
            try { if (f != null) beatOf(d, f, head, d.hr); } catch (Throwable ignored) { d.L = null; d.v = null; }
            return d;
        }
        /** The newest whole ECG reading in the files folder as HealthModel.readings would list it first: {file, time ms, head}; fragments (under 20 s) skipped; at most MAX_HEADS heads read. */
        static Object[] newestReading(java.io.File dir) {
            java.io.File[] all = dir == null ? null : dir.listFiles();
            if (all == null) return null;
            List<java.io.File> rs = new ArrayList<>(); final java.util.HashMap<java.io.File, Long> at = new java.util.HashMap<>();
            for (java.io.File f : all) {
                String n = f.getName(); if (!(n.startsWith("ecg_report_") && n.endsWith(".html"))) continue;
                long t = f.lastModified();
                try { long unix = Long.parseLong(n.substring("ecg_report_".length(), n.length() - ".html".length())); if (unix >= 1672531200L && unix <= 1924992000L) t = unix * 1000L; } catch (Exception ignored) { }      // HealthModel.parseReading's rule
                rs.add(f); at.put(f, t);
            }
            java.util.Collections.sort(rs, new java.util.Comparator<java.io.File>() { @Override public int compare(java.io.File a, java.io.File b) { return Long.compare(at.get(b), at.get(a)); } });
            for (int k = 0; k < Math.min(MAX_HEADS, rs.size()); k++) {
                String head = OwnBeat.readHead(rs.get(k), 16000); int tot = HealthModel.fragmentSeconds(head);
                if (tot >= 0 && tot < 20) continue;
                return new Object[] { rs.get(k), at.get(rs.get(k)), head };
            }
            return null;
        }
        /** The beat round the rim: Today's own ring when Today already read this reading (EcgBoard's cache: the reading's beats at their own gaps), else the report's average beat at equal gaps
         *  at the reading's heart rate (meta 'ecg-hr'; else the pulse's). No usable beat: no trace. */
        static void beatOf(Data d, java.io.File f, String head, double hrFallback) {
            EcgBoard.Lite l = EcgBoard.cached(f);
            if (l != null && l.ok() && l.avg != null && l.avg.length > 0) {
                EcgRing.Layout L = EcgRing.layout(l.seqMs, l.seqEarly, EcgRing.MAX_PER_TURN); float[] v = EcgRing.shape(l.avg, EcgBoard.AVG_PRE);
                if (L != null && v != null) { d.L = L; d.v = v; d.pre = EcgBoard.AVG_PRE; return; }
            }
            if (head == null) head = OwnBeat.readHead(f, 16000);
            float[] v = EcgRing.shape(beatFromTag(OwnBeat.parse(OwnRange.meta(head, "ecg-beat"))), EcgBoard.AVG_PRE);
            if (v == null) return;
            double hr = OwnBeat.num(OwnRange.meta(head, "ecg-hr"));
            EcgRing.Layout L = EcgRing.layout(regularGaps(hr >= 30 && hr <= 200 ? hr : pulseHr(hrFallback)), null, EcgRing.MAX_PER_TURN);
            if (L != null) { d.L = L; d.v = v; d.pre = EcgBoard.AVG_PRE; }
        }

        // ---- the sphere view
        /** EcgRing.RingView's sphere and trace, drawn from layers baked off the UI thread: the base and lit layers (fully lit, as the ECG card's ring), then the trace with RingView's paints
         *  (gold core and glow, grey faint, white early). Paths are built when the size, the layers and the beat are all known; onDraw only draws. */
        static final class Sphere extends View {
            private Bitmap base, lit; private int ri; private EcgRing.Layout L; private float[] v; private int pre;
            private final ArrayList<android.graphics.Path> paths = new ArrayList<>(); private final ArrayList<Paint> glows = new ArrayList<>(), cores = new ArrayList<>();
            Sphere(Context c) { super(c); setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO); }
            void layers(Bitmap[] l, int ri) { base = l[0]; lit = l[1]; this.ri = ri; build(); invalidate(); }
            void beat(EcgRing.Layout L, float[] v, int pre) { this.L = L; this.v = v; this.pre = pre; build(); invalidate(); }
            @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); build(); }
            private float left() { return base == null ? 0f : Math.round(getWidth() / 2f - base.getWidth() / 2f); }
            private float top() { return base == null ? 0f : Math.round(getHeight() / 2f - base.getHeight() / 2f); }
            private static Paint stroke() { Paint p = new Paint(Paint.ANTI_ALIAS_FLAG); p.setStyle(Paint.Style.STROKE); p.setStrokeJoin(Paint.Join.ROUND); p.setStrokeCap(Paint.Cap.BUTT); return p; }
            private void build() {
                try { buildPaths(); } catch (Throwable t) { paths.clear(); glows.clear(); cores.clear(); }      // called from layout too: a bad trace means no trace, never a crash
            }
            private void buildPaths() {
                paths.clear(); glows.clear(); cores.clear();
                if (base == null || L == null || v == null || ri <= 0 || getWidth() <= 0) return;
                float density = getResources().getDisplayMetrics().density, cx = left() + base.getWidth() / 2f, cy = top() + base.getHeight() / 2f; int color = GOLD;
                Object[] tr = EcgRing.traceXY(L, v, pre, cx, cy, ri, EcgRing.AMP_OUT); float[] xy = (float[]) tr[0]; int[] cc = (int[]) tr[1];
                int i = 0, n = cc.length;
                while (i < n - 1) {      // EcgRing.RingView.onSizeChanged's segments and paints
                    int j = i + 1; while (j < n - 1 && cc[j] == cc[i]) j++;
                    android.graphics.Path p = new android.graphics.Path(); p.moveTo(xy[2 * i], xy[2 * i + 1]); for (int q = i + 1; q <= j; q++) p.lineTo(xy[2 * q], xy[2 * q + 1]);
                    Paint core = stroke(), glow = null; int k = cc[i];
                    if (k == EcgRing.GREY) { core.setStrokeWidth(Math.max(1f, SphereRing.LINE_FAINT_DP * density)); core.setColor(SphereRing.withA(0xFFFFFFFF, 0.30f)); }
                    else {
                        int cl = k == EcgRing.WHITE ? 0xFFFFFFFF : color;
                        core.setStrokeWidth(Math.max(1f, SphereRing.LINE_CORE_DP * density)); core.setColor(SphereRing.mix(cl, 0xFFFFFFFF, 0.35f));
                        glow = stroke(); glow.setStrokeWidth(SphereRing.LINE_GLOW_DP * density); glow.setColor(SphereRing.withA(cl, 0.25f));
                    }
                    paths.add(p); glows.add(glow); cores.add(core);
                    i = j;
                }
            }
            @Override protected void onDraw(Canvas cv) {
                try {
                    if (base != null) cv.drawBitmap(base, left(), top(), null);
                    if (lit != null) cv.drawBitmap(lit, left(), top(), null);
                    for (int i = 0; i < paths.size(); i++) { Paint g = glows.get(i); if (g != null) cv.drawPath(paths.get(i), g); cv.drawPath(paths.get(i), cores.get(i)); }
                } catch (Throwable ignored) { }
            }
        }

        // ---- the overlay
        /** The full-screen layer over Today: eats touches (a tap ends it), owns its timers and the pulse, takes itself off on any end; its timers stop when it leaves the window. */
        static final class Overlay extends FrameLayout {
            final Handler h = new Handler(Looper.getMainLooper());
            private final FrameLayout root; private android.animation.ValueAnimator pulse;
            volatile boolean ending, gone; double hr = Double.NaN;      // ending / gone are read by the worker too
            Overlay(Context c, FrameLayout root) { super(c); this.root = root; setClickable(true); }
            /** Once a beat at the heart rate the data gave (60 bpm, gently, without one); nothing when it is ending. */
            void pulse(final View sph) {
                try {
                    if (ending || gone) return;
                    final float a = amp(hr);
                    android.animation.ValueAnimator p = android.animation.ValueAnimator.ofFloat(0f, 1f);
                    p.setDuration(periodMs(hr)); p.setRepeatCount(android.animation.ValueAnimator.INFINITE); p.setInterpolator(new android.view.animation.LinearInterpolator());
                    p.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() { @Override public void onAnimationUpdate(android.animation.ValueAnimator x) { try { float s = pulseScale(x.getAnimatedFraction(), a); sph.setScaleX(s); sph.setScaleY(s); } catch (Throwable t) { x.cancel(); } } });
                    pulse = p; p.start();
                } catch (Throwable t) { end(true); }
            }
            /** Ends it: at once, or with the fade-out; a second call while it fades takes it off at once. */
            void end(boolean now) {
                try {
                    if (gone) return;
                    if (pulse != null) { pulse.cancel(); pulse = null; }
                    if (now || ending) { remove(); return; }
                    ending = true;
                    animate().alpha(0f).setDuration(OUT_MS).withEndAction(new Runnable() { @Override public void run() { remove(); } });
                } catch (Throwable t) { remove(); }
            }
            private void remove() {
                gone = true; ending = true;
                try { h.removeCallbacksAndMessages(null); } catch (Throwable ignored) { }
                try { if (pulse != null) pulse.cancel(); } catch (Throwable ignored) { }
                try { animate().cancel(); } catch (Throwable ignored) { }
                try { root.removeView(this); } catch (Throwable ignored) { }
            }
            @Override protected void onDetachedFromWindow() {
                try { h.removeCallbacksAndMessages(null); if (pulse != null) pulse.cancel(); } catch (Throwable ignored) { }
                gone = true; ending = true;
                super.onDetachedFromWindow();
            }
        }
    }

    // 0.149.0 W end
    /** Soft colour behind everything: a faint teal wash at the top and a blue glow low down, as in the mock-ups. */
    static final class GlowBg extends View {
        GlowBg(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight();
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setShader(new android.graphics.RadialGradient(w / 2f, 0f, w * 0.9f, new int[] {0x3328788F, 0x00000000}, null, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, p);
            p.setShader(new android.graphics.RadialGradient(w / 2f, h * 0.78f, w * 0.7f, new int[] {0x2A2FA8F0, 0x00000000}, null, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, p);
        }
    }
}
