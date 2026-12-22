package com.noop.mgecg;

// FILE VERSION 0.149.0 (21 Dec 2026): (U) ABOUT THE RING (sleepRing) adds one HOW row: stages without the chest strap from STAGER2, with its dataset credits (BIDSleep, sleep-accel: ODC-By 1.0; AAUWSS: CC BY 4.0); with it from V3.
// FILE VERSION 0.150.0 (22 Dec 2026): (T) wording from two norms audits (agents NORMSECG P1-2, NORMSBODY N1, N2, N4, N7, N8): heart rate 'usual 50 to 100 at rest'; night optical HRV 1.0 to 1.55 times a chest strap (median 1.25, 7 nights); one deep / REM band, the app's own (as on the architecture card); breathing range from 10,000 adults (Natarajan 2021); healthy sleepers' SpO2 (Gries 1996); recovery day-to-day change. Text only.
// FILE VERSION 0.148.0 (21 Dec 2026): (D) the recovery card says how the HRV part's number is made (0.6 last night, 0.4 the 7-night average in smallest-worthwhile-change steps).
// FILE VERSION 0.145.0 (17 Dec 2026): (DAILY) heartNow(): the row PULSE LOCK gives the measured trust of the strap's held number after the lock is lost (HealthModel.LOCK_INFO, agent dailyA).
// FILE VERSION 0.145.0 (17 Dec 2026): (EFFORT) effortScale(): WATCH says that minutes where the pulse lock is lost are counted from movement, not from the held heart rate.
// FILE VERSION 0.145.0 (17 Dec 2026): (STILLDAY) stressV3() gains the row STILL MINUTES: the HRV sign and the breathing shown come from still minutes only (wrist still, awake, pulse locked), with how many today.
// FILE VERSION 0.144.0 (17 Dec 2026): (TEXTS) words only: the blood-oxygen windows come 19.5 min after the strap's sleep state starts, then every 20 min while it stays in sleep, and any change of state restarts the count (was 'about every 20 minutes').
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 REVIEWFIX) review 141 N3: trend("Breathing") and Recovery v2's WATCH read SleepNight.BR_NIGHT_CHECK's new words (the method on public recordings' chest-ECG beats against a breathing sensor 96 %; on his H10 nights it matched the chest strap's beats in 98 %), each sentence reworded around it ('For the value from beats, the method was checked ...'; WATCH: 'For night breathing from beats, ...', 'Night breathing from wrist movement: ...'). Numbers unchanged; text only.
// FILE VERSION 0.141.0 (16 Dec 2026): (0.141.0 BREATHV2) trend("Breathing") and Recovery v2's WATCH give the night breathing checks of night rule 15 (SleepNight.BR_NIGHT_CHECK: public recordings with a real breathing sensor 96 %, his H10 nights 98 %; BR_WRIST_CHECK: wrist movement 77 % where it is used) in place of the 15 Dec 95 % / 83 %; trend("Breathing") says the night's value is the middle of its hourly values. Nothing else changed.
// FILE VERSION 0.141.0 (15 Dec 2026): (0.141.0 SLEEPPOLISH) recoveryV2(): five counted parts with the weights read from RecoveryV2.WEIGHT (HR settling shown, not counted), QUALITY from RecoveryV2.qualityText (breathing's own rule), the 15 Dec night breathing check in WATCH; trend("Breathing") names wrist movement as the second source of the night value.
// FILE VERSION 0.123.0 (RINGBUILD, 7 Dec 2026): recoveryV2(), stressV3(), fatigueV2(): the 'how it is worked out' words of the new rules (Recovery v2, Stress v3, Fatigue v2).
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-N2) spo2() HOW states the 0.122.0 rule (pulse lock + still wrist, no 'signal-to-noise'; asleep seconds) and READ says windows, not time;
//   monitor(): resting rate asleep from clean intervals, breathing decimals, skin after the warm-up.
// FILE VERSION 0.122.0 (7 Dec 2026): (B122-R) fatigue() SLEEP DEBT: the one sleep debt (nights of the last 7 days, partial nights left out; its sum = Rest's week figure).
// FILE VERSION 0.121.0 (7 Dec 2026): (SLP60) sleepShape(true) / sleepNight(true) add one HOW row each: light + deep + REM = asleep, sure wake off asleep, hatched wake drawn as light.
// FILE VERSION 0.120.0 (7 Dec 2026, review): sleepNight(true) says every 30 seconds (V3's steps as drawn), not every five minutes.
// FILE VERSION 0.120.0 (7 Dec 2026): (SL11c) sleepShape(v3) / sleepNight(v3): with sleep stager V3 as the main estimate the hatching is its own confidence (below 60 %), not two estimates.
// FILE VERSION 0.119.0 (6 Dec 2026, review): sleepNight() says hatched blocks (the 0.119.0 hypnogram), not dashed, and 'the two stage estimates'.
// FILE VERSION 0.117.0 (6 Dec 2026): (B1) trend("QTc") ends with the one QTc range text (MetricMeaning.QTC_REF: 390 to 450 ms for men, 390 to 460 for women on a 12-lead; this lead reads
//   tens of ms away; compare mainly with your own usual) instead of "never against a clinical limit"; noiseBands() HOW compares the report's figure with your own usual (Trends > Signal noise),
//   no longer the fixed "usual range (14 to 20 uV)".
// 0.66.0 (16 Nov 2026): the SpO2 'how' text now states the rule of Spo2.java (76-99, SNR 30, first 4 s out, 8 counted seconds, median of window medians).
// FILE VERSION 0.73.0 (21 Nov 2026): the QTc explanation names the QT card figure.
// FILE VERSION 0.54.4 (14 Nov 2026): + fatigue(). 0.21.0 (27 Oct 2026): the plain-language explanations behind every card, ring and graph. Pure Java (no Android), so the wording is reviewable and tested.

import java.util.Locale;
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-9, REVIEW-CODE-2, 20 Dec) heartNow WATCH 'a loose strap' (was 'a loose band': the device is the strap); effortScale WATCH 'moved towards' (British spelling; Build145Test R1 renewed on purpose).
// FILE VERSION 0.147.0 (19 Dec 2026): (FINAL NIT-7, REVIEW-CODE-2, 20 Dec) heartNow PULSE LOCK row ends with HealthModel.LOCK_MEASURED ('These numbers were measured on your own H10 periods (Dec 2026), with this rule and its re-lock guard.').
// FILE VERSION 0.147.0 (19 Dec 2026): (S6) R height: hours awake, contact flat, cause not settled (not 'mostly about contact'). (T7) noise: low SNR gives unreadable (40 of 40 below 12), not inconclusive; mains harmless. (T6) the verdict time in one figure (StrapVerdict.VERDICT_TIME). Line ~41 (FIX-C) untouched.

/**
 * One method per card or graph. Each returns rows of {heading, text}: what it shows, how to read it, how it is worked out, and what to watch for. The screens add the person's own
 * numbers next to these. Everything here is an ESTIMATE from the strap's own records, for research, not a medical measure; the wording says so where it matters.
 */
final class Explain {
    private Explain() {}

    static final String WHAT = "WHAT IT SHOWS", READ = "HOW TO READ IT", HOW = "HOW IT IS WORKED OUT", WATCH = "WORTH KNOWING";

    static String[][] heartNow(int maxHr) {
        return new String[][] {
            {WHAT, "The heart rate the strap's optical sensor reads at your wrist, about once a second. Green light shines into the skin and the light that comes back pulses with every beat."},
            // was: {READ, "At rest 60 to 100 beats a minute is the usual adult range; your own resting rate is often lower. The zone tells you how hard the heart is working against a maximum of " + maxHr + " bpm."},      // 0.150.0 T (was)
            {READ, "At rest 50 to 100 beats a minute is the usual adult range; your own resting rate is often lower. The zone tells you how hard the heart is working against a maximum of " + maxHr + " bpm."},      // 0.150.0 T: P1-2
            {HOW, "Live from the strap's real-time stream while the link is up, otherwise the newest stored second. Against a chest strap at rest the median difference was 0 bpm."},
            // was: {"PULSE LOCK", HealthModel.LOCK_INFO + " The number goes grey, with how long the lock has been lost, after 30 s."},      // 0.145.0 DAILY      // 0.147.0 FIXM2 (was)
            {"PULSE LOCK", HealthModel.LOCK_INFO + " " + HealthModel.TRUST_RULE + " " + HealthModel.LOCK_MEASURED},      // 0.147.0 FIXM2: the settled 60-s rule (HealthModel.trustLevel) and this strap's numbers (FINAL NIT-7: labelled as measured on his own H10 periods, Dec 2026)
            // was: {WATCH, "The optical signal drops out with cold skin, a loose band or hard arm movement. The Strap data row \"Pulse lock lost\" shows how often; when it is high (above 80 % of seconds on a cold working day) the rate is a weaker estimate."}      // 0.147.0 FINALNIT9 (was)
            {WATCH, "The optical signal drops out with cold skin, a loose strap or hard arm movement. The Strap data row \"Pulse lock lost\" shows how often; when it is high (above 80 % of seconds on a cold working day) the rate is a weaker estimate."}      // 0.147.0 FINALNIT9 (REVIEW-CODE-2 NIT-9): the device is the strap
        };
    }

    static String[][] recoveryBands() {
        return new String[][] {
            {READ, "Above about two thirds the night looked better than your usual (resting heart rate lower, HRV higher). Around the middle it looked like a usual night. Below about a third it looked worse than usual. It compares you with yourself only."},
            // was: {WATCH, "Short or broken nights, alcohol, illness, a late meal and a hard day all move it. A day-to-day change of 10 to 15 points is normal noise."}      // 0.150.0 T (was)
            {WATCH, "Short or broken nights, alcohol, illness, a late meal and a hard day all move it. A day-to-day change of 10 to 15 points is typical, and 25 or more is not rare."}      // 0.150.0 T: N8: his 31 nights, median day-to-day change 13.0, p75 26.6
        };
    }

    static String[][] effortScale() {
        return new String[][] {
            {READ, "0 is a day at rest, around 8 to 10 is a moderately busy day, 14 and above is a hard day, 21 is the ceiling. The scale flattens near the top, so doubling the work does not double the number."},
            // was: {WATCH, "Effort counts heart-rate time in zones, so it misses work the heart rate does not show (carrying, gripping) and it loses minutes when the optical heart rate drops out. Steps and the Activity card fill part of that gap."}      // 0.145.0 EFFORT (was)
            // was: {WATCH, "Effort counts heart-rate time in zones, so it misses work the heart rate does not show (carrying, gripping). Where the strap loses its pulse lock it holds its heart-rate number, so those minutes are counted from movement instead (still, light, arm work, walking, running, at what your chest strap measured on a work day, moved toward the average zone of your own heart-rate minutes of that kind today the more of them there are) and the page gives the split. On that day your heart rate at work stayed mostly under half your maximum, so arm work and walking add little. Steps and the Activity card fill part of the rest."}      // 0.145.0 EFFORT      // 0.147.0 FINALNIT9 (was)
            {WATCH, "Effort counts heart-rate time in zones, so it misses work the heart rate does not show (carrying, gripping). Where the strap loses its pulse lock it holds its heart-rate number, so those minutes are counted from movement instead (still, light, arm work, walking, running, at what your chest strap measured on a work day, moved towards the average zone of your own heart-rate minutes of that kind today the more of them there are) and the page gives the split. On that day your heart rate at work stayed mostly under half your maximum, so arm work and walking add little. Steps and the Activity card fill part of the rest."}      // 0.147.0 FINALNIT9 (REVIEW-CODE-2 NIT-9): British spelling (the 0.145.0 EFFORT words otherwise unchanged)
        };
    }

    static String[][] sleepRing(double goalH) {
        return new String[][] {
            {READ, "The ring fills towards your sleep need of " + String.format(Locale.UK, "%.1f", goalH) + " hours. The coloured parts are the strap's estimate of awake, light, deep and REM sleep through the night."},
            {HOW, Stager2Night.RING_ROW},      // 0.149.0 U: where the stages come from (STAGER2 without the chest strap, with its dataset credits; V3 with it)
            {WATCH, "Stages are estimated from heart rate and movement, not from brain waves, so treat the split as a guide. Hours asleep are the more reliable number."}
        };
    }

    static String[][] sync() {
        return new String[][] {
            {WHAT, "How current the phone's copy of the strap's data is. The strap stores everything itself (about three weeks) and the phone collects it in a pull, normally every 30 minutes."},
            {READ, "\"Pages behind\" is how much the strap holds that the phone has not collected yet; a few pages is a minute or two of data. If you were away from the phone the number is larger and shrinks to nothing after the next pull."},
            {WATCH, "Nothing is lost while the phone is out of range. Sync now asks the strap for everything it holds."}
        };
    }

    static String[][] activity() {
        return new String[][] {
            {WHAT, "Stretches of sustained physical activity found in today's records, including manual work, not only exercise."},
            {HOW, "Each minute is classed from the heart rate as a share of your heart-rate reserve (resting rate to maximum) and from how much the wrist moves. A stretch of active minutes, bridging short pauses such as breaks, becomes one bout with its length, average and peak heart rate. Raised heart rate with no movement (stress, caffeine, heat) is kept apart and is never counted as activity."},
            {WATCH, "The thresholds were chosen from one evening run and are still being tuned on real work days. The strap's own walk and run class is not used because it under-reported a jog."}
        };
    }

    static String[][] journal() {
        return new String[][] {
            {WHAT, "Time-stamped notes you add with one tap: caffeine, a meal, alcohol, stress, a workout, a symptom, going to bed."},
            {HOW, "Each tap is written to the day log with the time. Later, heart rate, HRV and sleep can be lined up against the notes to see what changed after them."}
        };
    }

    static String[][] ecgReadings() {
        return new String[][] {
            {WHAT, "A reading is about one to three minutes of the heart's electrical signal measured between the wrist under the band and the fingertips of the other hand on the clasp."},
            {READ, "Grade A (excellent): at least 80 % of the seconds were usable and almost no beats looked distorted. B (good): at least 60 %. C (fair): usable but patchy. D (poor): too little clean signal, or too many distorted beats, to measure. A report shows only what the clean part supports."},
            {HOW, "Sit with the forearm resting on a table, still and relaxed, two fingers on the indents, for at least a minute. The live graph shows a QRS height. On this strap it ran 0.8 to 0.95 mV in seven readings one evening and 0.45 mV in one morning reading that still graded A, so the number differs between readings and a lower one is not by itself a bad reading. What spoiled a reading was noise between the beats, which was highest in the reading with the fingers on the indents only (grade D). Pressing the fingers on the wrist skin as well did not lower the height."},
            {WATCH, "Research only, not a diagnosis. A regular rhythm in a short reading does not rule anything out, and a poor reading says nothing about the heart. If you feel unwell, get medical advice whatever the report says."}
        };
    }

    static String[][] hrChart() {
        return new String[][] {
            {WHAT, "Your heart rate over the last 24 hours as the median of each five minutes. The shaded stretch is the night the strap recorded."},
            {READ, "Low flat stretches are rest and sleep. Steps up are walking or work; sharp peaks are effort or stress. The lowest point of the night is your resting heart rate."},
            {WATCH, "Where the optical signal drops out the line is built from fewer good seconds. Tap the chart for the full graph, where you can zoom and move."}
        };
    }

    static String[][] zones() {
        return new String[][] {
            {WHAT, "How the last 24 hours were split across five heart-rate zones, as a share of your maximum heart rate."},
            {READ, "Resting and easy are everyday living; steady is brisk walking or work; hard and all out are real effort. Most of a normal day sits in the first two."},
            {HOW, "Every logged second is put in a zone by its heart rate against your maximum. Change the maximum in Settings if yours differs from the default."}
        };
    }

    static String[][] beatToBeat() {
        return new String[][] {
            {WHAT, "Heart-rate variability: how much the time between heartbeats changes from beat to beat. It is reported as RMSSD in milliseconds."},
            {READ, "A higher number usually goes with rest and good recovery, a lower one with strain, poor sleep or illness. Compare it with your own past values, not with other people's."},
            // was: {HOW, "From the ECG, the beat times are exact. From the wrist the strap measures the pulse by light, which reads about 1.5 to 1.8 times higher than a chest strap, so the two columns are not directly comparable. Your own nights absorb the difference."},      // 0.150.0 T (was)
            {HOW, "From the ECG, the beat times are exact. From the wrist the strap measures the pulse by light: over a whole night it read 1.0 to 1.55 times a chest strap's value (median 1.25, 7 nights), in short daytime windows 1.5 to 2 times, so the two columns are not directly comparable. Your own nights absorb the difference."},      // 0.150.0 T: N1
            {WATCH, "A short ECG reading is a snapshot, and exercise suppresses HRV for hours: a reading soon after a run or a hard work shift reads low."}
        };
    }

    static String[][] heartOverTime() {
        return new String[][] {
            {WHAT, "The lowest five-minute heart rate of each logged night, newest on the right."},
            {READ, "A steady line is a steady baseline. A rise over several nights can go with poor sleep, stress, alcohol, illness or a hard training block; a fall usually goes with better fitness and recovery."},
            {WATCH, "It needs a few nights before the pattern means anything; fourteen give a solid baseline."}
        };
    }

    static String[][] sleepWeek() {
        return new String[][] {
            {WHAT, "Hours asleep on each of your last seven nights against your sleep need."},
            {READ, "Bars that reach the line met your need. A run of short bars builds sleep debt, which one long night does not fully repay."}
        };
    }

    static String[][] sleepShape() { return sleepShape(false); }

    static String[][] sleepShape(boolean v3) {
        if (v3) return new String[][] {
            {WHAT, "The night split into awake, light, deep and REM sleep."},
            // was: {READ, "Typical healthy adults spend very roughly 13 to 23 % of sleep in deep sleep and 20 to 25 % in REM, with light sleep making up the rest. Individual nights vary a lot."},      // 0.150.0 T (was)
            {READ, "Deep sleep falls with age and is lower in men (Sleep Heart Health Study: women had about twice men's deep sleep). For adults in their 40s and 50s the app uses very roughly 3 to 25 % of sleep in deep sleep (typical 13 % for men, 17 % for women) and 12 to 28 % in REM, the same band as the architecture card, which shows the range for your age. Individual nights vary a lot."},      // 0.150.0 T: N2: one deep / REM band (SleepArch.expectedN3 40-59, REM_LO / REM_HI); SHHS, Redline 2004
            {WATCH, "These stages are estimated from heart rate, beat intervals and movement, not brain activity, by a method fitted on 195 lab sleep studies. They can be a stage out in places; the whole-night graph is hatched where the method is less certain (below 60 %)."},
            {HOW, "Light, deep and REM add up to the asleep time. Asleep is the strap's sleep state with quiet still stretches counted, less the waking the method is 60 % or more confident of after you first fell asleep; waking below 60 % counts as light sleep. Awake is the rest of the time in bed."}      // 0.121.0 (SLP60; review: 'confident', not 'sure')
        };
        return new String[][] {
            {WHAT, "The night split into awake, light, deep and REM sleep."},
            // was: {READ, "Typical healthy adults spend very roughly 13 to 23 % of sleep in deep sleep and 20 to 25 % in REM, with light sleep making up the rest. Individual nights vary a lot."},      // 0.150.0 T (was)
            {READ, "Deep sleep falls with age and is lower in men (Sleep Heart Health Study: women had about twice men's deep sleep). For adults in their 40s and 50s the app uses very roughly 3 to 25 % of sleep in deep sleep (typical 13 % for men, 17 % for women) and 12 to 28 % in REM, the same band as the architecture card, which shows the range for your age. Individual nights vary a lot."},      // 0.150.0 T: N2: one deep / REM band (SleepArch.expectedN3 40-59, REM_LO / REM_HI); SHHS, Redline 2004
            {WATCH, "These stages are estimated from heart rate and movement, not brain activity. They can be a stage out in places; the whole-night graph shows where two methods agree."}
        };
    }

    static String[][] sleepNight() { return sleepNight(false); }

    static String[][] sleepNight(boolean v3) {
        if (v3) return new String[][] {
            {WHAT, "Every 30 seconds of the night, placed in awake, REM, light or deep sleep."},      // 0.120.0 review: V3's blocks are drawn at its 30-s steps (was 'five minutes')
            {READ, "Solid blocks are where the method is 60 % confident or more; hatched blocks are below 60 % and the stage is less certain (on lab nights stretches at 60 % or more were right about 7 times in 10, the rest about 5 in 10). The method has no clock: it does not assume deep early or REM late."},
            {HOW, "Awake follows the asleep time. Waking the method is 60 % or more confident of is taken off asleep and drawn solid; waking below 60 % inside the night is drawn as hatched light sleep; time the strap counts as awake, or has no record for, where the method saw sleep is drawn as hatched awake."}      // 0.121.0 (SLP60; review: 'confident', and seconds with no record)
        };
        return new String[][] {
            {WHAT, "Every five minutes of the night, placed in awake, REM, light or deep sleep."},
            {READ, "Solid blocks are where the two stage estimates agree; hatched blocks are where they differ and the stage is less certain. Deep sleep usually clusters in the first half of the night, REM in the second."}      // 0.119.0 review: the hypnogram hatches (was dashed)
        };
    }

    static String[][] spo2() {
        return new String[][] {
            {WHAT, "A blood-oxygen estimate from the strap's own readings during sleep."},
            // was: {HOW, "The strap measures in short windows of 30 seconds about every 20 minutes while you sleep. A second counts when the strap's value is from 76 to 99, the pulse is locked (the strap's pulse strength index is not at its floor), the wrist is still in that second and the seconds either side, and it is not one of the first 4 seconds of the window. A window counts when it holds at least 8 counted seconds, and the night's value is the median of the window medians, over the seconds you were asleep. Other values in the same byte are status codes, not readings, and are ignored. This is the strap's own estimate and has not been checked against a pulse oximeter."},      // 0.144.0 TEXTS (was)
            {HOW, "The strap measures in a 30-second window 19.5 minutes after the strap's sleep state starts, then every 20 minutes while it stays in sleep (any change of sleep state starts the count again, so a sleep spell under 19.5 minutes gets none). A second counts when the strap's value is from 76 to 99, the pulse is locked (the strap's pulse strength index is not at its floor), the wrist is still in that second and the seconds either side, and it is not one of the first 4 seconds of the window. A window counts when it holds at least 8 counted seconds, and the night's value is the median of the window medians, over the seconds you were asleep. Other values in the same byte are status codes, not readings, and are ignored. This is the strap's own estimate and has not been checked against a pulse oximeter."},      // 0.144.0 TEXTS
            // was: {READ, "Typical healthy sleepers sit around 94 to 98 %. A few windows slightly below is common. 'Windows below 94 %' counts the 30-second windows, not time: together the windows cover only a few % of the night."},      // 0.150.0 T (was)
            {READ, "Typical healthy sleepers sit around 94 to 98 %. Healthy sleepers' median is about 96.5 % (about 95 % over 60), and they spend a tenth of the night below about 94.7 % (Gries 1996). A few windows slightly below is common. 'Windows below 94 %' counts the 30-second windows, not time: together the windows cover only a few % of the night."},      // 0.150.0 T: N7: Gries 1996 (Chest 110:1489)
            {WATCH, "This is an estimate that has not been checked against a reference oximeter, so it is not a medical measurement. If you have symptoms or concerns, use a proper oximeter and ask a clinician."}
        };
    }

    static String[][] monitor(String name) {
        if ("Resting heart rate".equals(name)) return new String[][] {
            {WHAT, "The lowest five-minute heart rate of the night while you were asleep, from the strap's clean beat-to-beat intervals: how slowly your heart ticked over when it was most at rest."},
            {READ, "Lower than your usual is good (more recovered); higher than your usual means the night was harder on you. The band shows your usual range; the dot is last night."}};
        if ("Heart rate variability".equals(name)) return new String[][] {
            {WHAT, "Overnight HRV (RMSSD) measured by the wrist's pulse sensor."},
            {READ, "Higher than your usual is good; lower means more strain. The wrist reads higher than a chest strap, so compare only with your own nights."}};
        if ("Breathing".equals(name)) return new String[][] {
            {WHAT, "Breaths a minute while you were asleep, from the rhythm of your clean heartbeat intervals. Shown to one decimal only when the night's windows agree closely enough; otherwise in whole breaths."},
            // was: {READ, "Adults usually breathe about 12 to 16 times a minute asleep. A sudden rise on a night you were unwell or had been drinking is common."}};      // 0.150.0 T (was)
            {READ, "In 10,000 adults measured from wrist beat intervals the same way, 90 % of nights were 11.8 to 19.2 breaths a minute (average 15.4, a little lower with age; Natarajan 2021). Some people sit lower; the app compares only with your own nights and counts only a rise. A sudden rise on a night you were unwell or had been drinking is common."}};      // 0.150.0 T: N4: Natarajan 2021 (npj Digit Med, Fitbit)
        if ("Blood oxygen".equals(name)) return new String[][] {
            {WHAT, "The night's blood-oxygen estimate (see the SpO2 card in Rest)."},
            {READ, "Typical healthy sleepers sit around 94 to 98 %. Treat it as a trend, not a measurement."}};
        if ("Skin temperature".equals(name)) return new String[][] {
            {WHAT, "The median skin temperature at the wrist while you were asleep, after the first warm-up once the strap is on (up to 45 minutes)."},
            {READ, "It follows the room and the bedding as well as you, so look at the change from your own usual rather than the number. A rise of a degree or more across several nights can go with illness."}};
        return new String[][] {{WHAT, name}};
    }

    static String[][] gradeLine(char letter) {
        switch (letter) {
            case 'A': return new String[][] {{READ, "Excellent: at least 80 % of the seconds were usable and almost no beats looked distorted."}};
            case 'B': return new String[][] {{READ, "Good: at least 60 % of the seconds were usable and few beats looked distorted."}};
            case 'C': return new String[][] {{READ, "Fair: usable but patchy; part of the recording was clean enough to measure."}};
            default: return new String[][] {{READ, "Poor: too little clean signal, or too many distorted beats."}};
        }
    }

    /** 0.21.0: one short paragraph for each Trends graph (the chips are Recovery, Resting HR, HRV, Sleep, Breathing, Skin temp, Blood oxygen). */
    static String trend(String name) {
        // was: if ("Recovery".equals(name)) return "Each night's recovery estimate against the nights before it. Higher is a better night than usual for you (lower resting heart rate, higher HRV). A day-to-day change of 10 to 15 points is normal; look for a run of low nights.";      // 0.150.0 T (was)
        if ("Recovery".equals(name)) return "Each night's recovery estimate against the nights before it. Higher is a better night than usual for you (lower resting heart rate, higher HRV). A day-to-day change of 10 to 15 points is typical, and 25 or more is not rare; look for a run of low nights.";      // 0.150.0 T: N8
        if ("Resting HR".equals(name)) return "The lowest five-minute heart rate of each night. A steady line is a steady baseline; several nights rising can go with poor sleep, stress, alcohol, illness or a hard training block, and a slow fall usually goes with better fitness.";
        if ("HRV".equals(name)) return "Overnight heart-rate variability (RMSSD) from the wrist. It moves a lot from night to night, so judge the direction over a week, not one point. The wrist reads higher than a chest strap; compare only with your own nights.";
        if ("Sleep".equals(name)) return "Hours asleep each night. The shaded band is your usual range; compare the line with your sleep need, and watch for a run of short nights, which builds sleep debt.";
        // was: if ("Breathing".equals(name)) return "Breaths a minute through the night, taken from the rhythm of the heartbeat intervals. Adults usually breathe about 12 to 16 times a minute asleep; a jump on a night you were unwell or had been drinking is common.";      // 0.141.0 SLEEPPOLISH (was)
        // was: if ("Breathing".equals(name)) return "Breaths a minute through the night, taken from the rhythm of the heartbeat intervals and, in 5-minute stretches where those are unclear, from the small wrist movements of breathing. Adults usually breathe about 12 to 16 times a minute asleep; a jump on a night you were unwell or had been drinking is common.";      // 0.141.0 SLEEPPOLISH (E): the source of the night value      // 0.141.0 BREATHV2 (was)
        // was: if ("Breathing".equals(name)) return "Breaths a minute through the night, taken from the rhythm of the heartbeat intervals and, in 5-minute stretches where those are unclear, from the small wrist movements of breathing; the night's value is the middle of its hourly values. From beats it was " + SleepNight.BR_NIGHT_CHECK + ". Adults usually breathe about 12 to 16 times a minute asleep; a jump on a night you were unwell or had been drinking is common.";      // 0.141.0 BREATHV2: night rule 15 (median of hourly medians) and its check      // 0.141.0 REVIEWFIX (was)
        // was: if ("Breathing".equals(name)) return "Breaths a minute through the night, taken from the rhythm of the heartbeat intervals and, in 5-minute stretches where those are unclear, from the small wrist movements of breathing; the night's value is the middle of its hourly values. For the value from beats, " + SleepNight.BR_NIGHT_CHECK + ". Adults usually breathe about 12 to 16 times a minute asleep; a jump on a night you were unwell or had been drinking is common.";      // 0.141.0 REVIEWFIX (N3): around BR_NIGHT_CHECK's new words      // 0.150.0 T (was)
        if ("Breathing".equals(name)) return "Breaths a minute through the night, taken from the rhythm of the heartbeat intervals and, in 5-minute stretches where those are unclear, from the small wrist movements of breathing; the night's value is the middle of its hourly values. For the value from beats, " + SleepNight.BR_NIGHT_CHECK + ". In 10,000 adults measured from wrist beat intervals the same way, 90 % of nights were 11.8 to 19.2 breaths a minute (average 15.4, a little lower with age; Natarajan 2021). Some people sit lower; the app compares only with your own nights and counts only a rise; a jump on a night you were unwell or had been drinking is common.";      // 0.141.0 REVIEWFIX (N3): around BR_NIGHT_CHECK's new words      // 0.150.0 T: N4
        if ("Skin temp".equals(name)) return "The night's median skin temperature at the wrist. It follows the room and the bedding as well as you, so read the change from your own usual: a rise of a degree or more across several nights can go with illness.";
        if ("Blood oxygen".equals(name)) return "The night's blood-oxygen estimate from the strap's sleep-only windows. Typical healthy sleepers sit around 94 to 98 %. It is an estimate that has not been checked against a reference oximeter, so use it as a trend only.";
        if ("ECG HRV".equals(name)) return "HRV (RMSSD) from your seated ECG readings (grade A or B). It changes with the time of day, posture and how long you have been awake, so each card compares a reading with your usual for the same time of day. The H10, the strap's pulse intervals and other devices read this number higher or lower than the ECG: judge the direction of your own line over weeks, not one reading.";
        if ("ECG heart rate".equals(name)) return "The heart rate of each seated reading. It is a resting snapshot, so it moves with caffeine, a meal, a hot day and how rested you are. A line drifting down over weeks usually goes with better fitness or recovery; a run of higher readings can go with poor sleep, stress, illness or alcohol.";
        if ("QRS".equals(name)) return "The width of the QRS complex on your average beat. The slope rule used here reads about the same as cardiologists' marks on public databases (about 1 ms apart on average), but it depends on the method, so only your own change means anything. A steady line is normal; a sudden shift is more likely finger placement or noise than the heart.";
        if ("QTc".equals(name)) return "The QT interval corrected for heart rate (Fridericia) from your average beat, the figure on the QT card of each report. It moves with heart rate, time of day, meals and some medicines. " + MetricMeaning.QTC_REF;
        // was: if ("R height".equals(name)) return "The height of your R wave in microvolts. It depends on where the fingers sit, skin and contact, and the time of day (your readings run about twice as tall in the evening as in the morning), so the card compares you with your usual for the same time of day. A change here is mostly about contact, not the heart.";      // 0.147.0 S6 (was)
        if ("R height".equals(name)) return "The height of your R wave in microvolts. It depends on where the fingers sit, skin, posture and hours awake (your readings run about twice as tall in the evening as in the morning while the contact reading stays the same; the cause is not settled), so the card compares you with your usual for the same time of day. On its own a change is not a sign about the heart.";      // 0.147.0 S6: not 'mostly about contact'
        if ("P wave".equals(name)) return "The height of the P wave (the atrial beat) on your average beat, in microvolts. It is small (about 50 to 70 on your recordings), so one value moves by several microvolts from noise alone; look for a steady rise or fall over weeks, or a P wave that stops being found. It depends on contact and posture like every amplitude, so only your own line matters.";
        if ("PR interval".equals(name)) return "The time from the start of the P wave to the start of the QRS. The report withholds it when the P wave is too small to place, so this card has fewer points than the others. Typical error against annotated ECGs is about 10 ms and about one value in four is off by more than 20 ms: read a run of days, not one point.";
        if ("T wave".equals(name)) return "The height of the T wave (the recovery after each beat) on your average beat, in microvolts, with its sign. It follows posture, breathing, food and the time of day, and it is much smaller than R, so judge your own line over days. A T wave that turns upside down and stays so over several days is worth a repeat reading at the same time of day.";
        if ("ST level".equals(name)) return "The level of the segment 60 ms after the J point, against the PR baseline, in microvolts. This lead is not a standard clinical lead and the strap's own input filter bends the ST segment, so the number is not comparable with a textbook value. Between readings on the same person the figure varied with an SD of about 16 microvolts: only a large and lasting shift is worth a look.";
        if ("Tp-Te".equals(name)) return "T peak to T end: how long the T wave takes to finish after its top. Typical error against annotated ECGs is about 11 ms. It needs a clean T wave, so it is missing in noisy readings. Only your own line matters.";
        if ("Signal noise".equals(name)) return "The noise in the 8 to 25 Hz band between beats (microvolts) from the live notes of each reading. Lower is cleaner. About 15 to 27 is usual for you; a reading far above that is usually a tense hand or forearm, not the heart. Use it to see which conditions give you your best readings.";
        return "";
    }

    /** 0.72.0: the legend under the ECG day grid. */
    static String dayGrid() {
        return "Each square is that day's distance from YOUR usual for the same time of day: the middle and spread of your own readings taken at least 3 days earlier. Teal = within one spread, amber = above, blue = below, stronger = further (two spreads is the edge of your usual). "
             + "Heart rate, HRV and R height are shown but do not raise the line above. The T wave row is compared at the same heart rate as the reading (T rides on heart rate), once 8 earlier readings with a spread of at least 6 bpm allow it. A fixed offset (strap, wrist, electrode place, scale) cancels; a change from your usual shows. Single lead, informal, not a diagnosis. Chest pain, fainting or a racing or very irregular heartbeat needs medical help, not this page.";
    }

    static String[][] reportMethod() {
        return new String[][] {
            {WHAT, "The professional PDF is made on the phone from the reading's own live raw ECG frames (500 samples a second). It averages the clean beats, measures the P, QRS and T boundaries on the average, and adds heart-rate variability, a study of the part of the signal above 40 Hz, and a chest-strap check when an H10 was recorded."},
            {HOW, "The Java code in the app is a port of a Python analysis. On nine readings the two agree on heart rate within 0.01 bpm, RMSSD within 0.13 ms, QT within 0.3 ms, and QRS and PR within one sample. With an H10 worn, beats are paired and compared: the R-R difference was 0.7 ms on two simultaneous readings."},
            {WATCH, "The method was tested once, on 28 Oct 2026, against public PhysioNet databases: QRS onset and end within about 10 to 14 ms of cardiologists' marks, the T end (QT) within about 40 ms, AF detection from beat times unchanged down to about 50 Hz timing, and a healthy-rhythm reference for variability. Those results are fixed in the report; the app does not download or re-run them. The code (Python and Java) can be saved to Downloads with the button above."}
        };
    }

    // ---- 0.42.0: the reading page, the readings table and the reminders ----
    static String[][] avgBeatLive() {
        return new String[][] {
            {WHAT, "The average of your recent heartbeats, lined up on the R peak. Each beat's own baseline is its PR segment (100 to 70 ms before R). Beats whose shape does not match the typical beat (correlation under 0.6) are left out."},
            {READ, "QRS is the width of the main spike, about 75 to 100 ms on this strap. The S/ST dip is the lowest point 20 to 120 ms after R. The line under the graph also gives the dip at 14 to 28 ms that your R height predicts (0.176 x R - 194 uV, from 44 earlier readings); on this wrist the dip is deep with a small R wave and almost gone with a large one."},
            {HOW, "The same measuring code as the report (slope thresholds on the averaged beat). The plus-or-minus is the 95 % range from 200 resamples of the beats. Live, fewer beats are averaged, and QRS reads about 2 to 8 ms shorter than the report: the report is the reference."},
            {WATCH, "A single wrist-to-finger lead has no sharp S wave. Research only, not a diagnosis."}
        };
    }

    static String[][] noiseBands() {
        return new String[][] {
            {WHAT, "How much signal is left between the beats (each beat masked from 100 ms before to 400 ms after), in the strap's QRS band (8 to 25 Hz) and in neighbouring bands. It is noise, not heartbeat."},
            {READ, "In 41 earlier readings the QRS-band noise had a median of 18 uV and a middle half of 15 to 27 uV; only 2 of 41 were above 40. 50 Hz above about 10 uV is mains hum. Drift above about 70 uV is slow movement."},
            {HOW, "Causal band-pass filters on the live samples, the median over the last 24 gaps between beats. The report uses a zero-phase version of the same idea, so its number is a little different, and it is compared with your own usual (Trends > Signal noise)."},
            // was: {WATCH, "Muscle tension in the hand or forearm, vibration and a charger close by all raise it. The noisiest readings so far were graded inconclusive by the strap (decode log 115)."}      // 0.147.0 T7 (was)
            {WATCH, "Muscle tension in the hand or forearm and movement raise it. When the beats are small against this noise the strap says unreadable: every reading below a signal-to-noise of 12 did (40 of 40). Mains hum at everyday levels does not change the result."},      // 0.147.0 T7: unreadable (result 2), not inconclusive
        };
    }

    static String[][] resultCard() {
        return new String[][] {
            {WHAT, "What the strap decided at the end of its own 30 s analysis, beside what the app measured while you were on the clasp."},
            // was: {READ, "Sinus rhythm, inconclusive and unreadable are the strap's classes. \"No verdict\" means the reading stopped before about 37 s of unbroken contact (a lift of 0.3 s or more starts its count again)."},      // 0.147.0 T6 (was)
            {READ, "Sinus rhythm, low heart rate, possible AF, high heart rate, inconclusive and unreadable are the strap's classes. \"No verdict\" means its check did not finish: it needs " + StrapVerdict.VERDICT_TIME + "."},      // 0.147.0 T6: one verdict-time figure
            {HOW, "The heart rate here comes from the beats the app found. The strap's own average counts every detection it made, so it reads a few beats a minute high when it saw extra ones."},
            {WATCH, "Research only, not a diagnosis. Inconclusive is not the same as abnormal: noise and extra detections can cause it."}
        };
    }

    static String[][] streakCard() {
        return new String[][] {
            {WHAT, "The days this week (Monday to Sunday) with at least one saved reading, and your streak."},
            {HOW, "A day counts when a report was saved for it. The streak is the run of days ending today, or ending yesterday if you have not read yet today. Morning is 04:00 to 12:00, evening 17:00 to 24:00."}
        };
    }

    static String[][] typicalRange() {
        return new String[][] {
            {WHAT, "Your own typical range for each measure over your last 28 readings, and where the latest one sits."},
            {HOW, "The range is the middle half of those readings (25th to 75th percentile) around the median. It is not a normal range for other people; time of day, posture and noise move these numbers."}
        };
    }

    /** 0.54.4: the in-depth wording behind the Fatigue ring (FatigueModel version 1). The numbers (weights, full-scale points) are the constants of FatigueModel. */
    static String[][] fatigue() {
        return new String[][] {
            {WHAT, "One 0 to 100 estimate of how worn down you are: what has built up over the last few days (short sleep, a body running worse than your own usual, a run of stressful days) plus what today has added (effort and hours awake). 0 means nothing above your usual. 100 means a lot."},
            {READ, "Under 30 is low, 30 to 59 moderate, 60 and over high. Read it against yesterday and against how you feel, not against other people. It climbs through an ordinary day because effort and hours awake count, and it drops after a night near your goal. The pattern worth noticing is a slow climb over several mornings. 60 at 22:00 after a hard day is not the same signal as 60 at 08:00; the screen splits the score into what built up and what today added so you can tell them apart."},
            {"SLEEP DEBT, 30 %", "The shortfall of each night of the last 7 days against your sleep goal (a night that starts after midnight belongs to the evening before), with recent nights counting more (a night fades by 15 % a day). A longer night does not cancel a short one, so the part only ever adds. It reaches 100 at an average shortfall of 2 hours a night. It needs 3 nights in the 7 days; a night with no data counts as no information, not as zero sleep, and a night the log covers only in part is left out. Naps are not credited. The plain sum of the shortfalls is the sleep debt Rest shows for the week: one definition."},
            {"BODY SIGNS OVERNIGHT, 25 %", "The last 3 nights' resting heart rate and overnight HRV against your own usual, the same comparison the Recovery ring makes, but over three nights with the newest counted most (3, 2, 1). Only the part worse than your usual counts: a lower resting rate or a higher HRV does not subtract. It reaches 100 at 2.5 spreads worse. A spread is your own night-to-night change, so it adapts to you. It needs 2 of the 3 nights and 4 earlier nights as a baseline."},
            {"DAYTIME STRESS, 15 %", "The Stress ring's daily average over the last 3 finished days against the average of the days before them (up to 11). Only the part above your usual counts; it reaches 100 at 60 % above. It needs 2 of the 3 days with at least 2 hours scored and 3 earlier days. Stress here is heart rate above what your movement and the time of day explain, so it sees mental load, illness, heat, caffeine and alcohol, and it does not see emotion without a heart-rate rise."},
            {"EFFORT TODAY, 10 %", "Today's effort on its own 0 to 21 scale, counted from waking. 21 is 100. A hard morning therefore shows at once, and a rest day adds nothing."},
            {"TIME AWAKE, 20 %", "Hours since the night ended, a stand-in for the pressure to sleep that builds while you are awake. It is 0 up to 6 hours awake and 100 at 18 hours. If the last night ended more than a day ago, or none is known, this part is left out."},
            {HOW, "Each part is turned into 0 to 100, then the five are added with the weights above. A part that cannot be worked out is left out and the others are scaled up to fill its share; the screen lists what is missing and why. The score needs sleep debt or body signs and at least two parts in all, otherwise the ring stays empty. The full-scale points (2 hours, 2.5 spreads, 60 %, 6 to 18 hours) and the weights are choices made by hand, not fitted to anyone's answers."},
            // was: {WATCH, "This has not been checked against how people feel. There is no measurement of fatigue on this strap: it is a transparent sum of five things the strap can see. It does not see mood, pain, illness before it shows in the heart, noise, light, caffeine taken today, or a bad night in a hotel bed. Its optical HRV reads about 1.5 times a chest strap's and is noisier, which your own baseline absorbs but a single odd night can still move. It is an estimate for research, not WHOOP's measure and not a medical one. If you feel unwell, trust that over the number."},      // 0.150.0 T (was)
            {WATCH, "This has not been checked against how people feel. There is no measurement of fatigue on this strap: it is a transparent sum of five things the strap can see. It does not see mood, pain, illness before it shows in the heart, noise, light, caffeine taken today, or a bad night in a hotel bed. Its optical HRV reads about 1.25 times a chest strap's over a night (1.0 to 1.55 on 7 nights) and is noisier, which your own baseline absorbs but a single odd night can still move. It is an estimate for research, not WHOOP's measure and not a medical one. If you feel unwell, trust that over the number."},      // 0.150.0 T: N1
            {"WHAT MOVES IT", "Sleep near your goal for a few nights lowers the sleep-debt part, because older shortfalls fade. Body signs follow resting heart rate and HRV, which alcohol, a late meal, illness, heat and a hard day all move. Stress moves only over days. Effort and hours awake reset each morning."}
        };
    }

    /** Plain text for a list of rows: heading, text, blank line. */
    static String asText(String[][] rows) {
        StringBuilder sb = new StringBuilder();
        for (String[] r : rows) { if (sb.length() > 0) sb.append("\n\n"); sb.append(r[0]).append("\n").append(r[1]); }
        return sb.toString();
    }

    // ------------------------------------------------------------------ 0.123.0 (RINGBUILD): the new rules, in plain words
    /** Recovery v2 (RecoveryV2): the in-depth wording behind the ring page. Weights, limits and floors are RecoveryV2's constants. */
    static String[][] recoveryV2() {
        return new String[][] {
            // was: {WHAT, "How well last night's body signs look against YOUR usual: six things the strap measures, each against your own nights of the 30 days before. 1 to 99; 67 and over recovered, 34 to 66 partly, under 34 not recovered (the cut-offs will be set again on your own data)."},      // 0.141.0 SLEEPPOLISH (was)
            {WHAT, "How well last night's body signs look against YOUR usual: five things the strap measures, each against your own nights of the 30 days before. 1 to 99; 67 and over recovered, 34 to 66 partly, under 34 not recovered (the cut-offs will be set again on your own data)."},      // 0.141.0 SLEEPPOLISH (C): five counted parts
            // was: {"THE SIX PARTS", "Heart rate variability 35 %, sleeping heart rate (the lowest 5 minutes asleep) 25 %, time asleep 15 %, breathing 10 %, skin temperature 10 %, how early in the night the heart rate settled 5 %. Higher HRV, a lower sleeping heart rate, more sleep and an earlier low are better; breathing and skin count only when higher than usual (a cool room or slow breathing is not better recovery)."},      // 0.141.0 SLEEPPOLISH (was)
            {"THE PARTS", "Heart rate variability " + RingMeaning.pct(RecoveryV2.WEIGHT[RecoveryV2.HRV]) + ", sleeping heart rate (the lowest 5 minutes asleep) " + RingMeaning.pct(RecoveryV2.WEIGHT[RecoveryV2.RHR]) + ", time asleep " + RingMeaning.pct(RecoveryV2.WEIGHT[RecoveryV2.SLEEP]) + ", breathing " + RingMeaning.pct(RecoveryV2.WEIGHT[RecoveryV2.BREATH]) + ", skin temperature " + RingMeaning.pct(RecoveryV2.WEIGHT[RecoveryV2.SKIN]) + " (rounded; the earlier 35 / 25 / 15 / 10 / 10 scaled up to fill the 5 % that heart-rate settling had). Higher HRV, a lower sleeping heart rate and more sleep are better; breathing and skin count only when higher than usual (a cool room or slow breathing is not better recovery). How early in the night the heart rate settled is shown with no weight since 0.141.0."},      // 0.141.0 SLEEPPOLISH (C): weights from RecoveryV2.WEIGHT; HR settling shown, not counted
            // was: {HOW, "Your usual for each part is the middle half (25th to 75th percentile) of your nights in the 30 days before, with at least 5 nights. Last night's value becomes 0 to 100: your median reads 50, the edges of your usual about 25 and 75, clearly outside about 2 or 98. The parts are added with the weights above; a part with no value is left out and the others share its weight. It needs HRV and sleeping heart rate. The same three words as everywhere else in the app (within your usual, a little, clearly) colour the lanes round the ring."},      // 0.148.0 D (was)
            {HOW, "Your usual for each part is the middle half (25th to 75th percentile) of your nights in the 30 days before, with at least 5 nights. Last night's value becomes 0 to 100: your median reads 50, the edges of your usual about 25 and 75, clearly outside about 2 or 98. HRV is worked out in log units: 0.6 of its number is last night against the average and spread of your nights in the 30 days before, 0.4 is your 7-night average against the same average, where half the spread counts as one step (the smallest worthwhile change of HRV training studies), so one noisy night moves it less. The parts are added with the weights above; a part with no value is left out and the others share its weight. It needs HRV and sleeping heart rate. The same three words as everywhere else in the app (within your usual, a little, clearly) colour the lanes round the ring."},      // 0.148.0 D: the HRV part's number (RECOV)
            // was: {"QUALITY", "Beat coverage is the share of asleep seconds with a clean beat interval (your nights 82 to 88 %). Under 70 % HRV and breathing count half and the night is striped; under 50 % they are left out (no score). A night the strap logged only in part is striped and its time asleep is left out."},      // 0.141.0 SLEEPPOLISH (was)
            {"QUALITY", "Beat coverage is the share of asleep seconds with a clean beat interval (your nights 82 to 88 %). " + RecoveryV2.qualityText() + " A night the strap logged only in part is striped and its time asleep is left out."},      // 0.141.0 SLEEPPOLISH (D): breathing's own quality rule
            // was: {"SHOWN, NOT COUNTED", "Blood oxygen, deep + REM, pulse strength, the 7-night HRV trend, sleep debt and the day before's effort and stress have their own lines but no weight: some are not measured well enough on this strap, and load belongs to Fatigue (counting it here too would count it twice and make every workday night read worse)."},      // 0.141.0 SLEEPPOLISH (was)
            // was: {"SHOWN, NOT COUNTED", "How early in the night the heart rate settled, blood oxygen, deep + REM, pulse strength, the 7-night HRV trend, sleep debt and the day before's effort and stress have their own lines but no weight: some are not measured well enough on this strap (heart-rate settling flipped between very early and very late on a 1 to 2 bpm difference on 74 nights), and load belongs to Fatigue (counting it here too would count it twice and make every workday night read worse)."},      // 0.141.0 SLEEPPOLISH (C)      // 0.148.0 D (was)
            {"SHOWN, NOT COUNTED", "How early in the night the heart rate settled, blood oxygen, deep + REM, pulse strength, the 7-night HRV figure on its own (0.4 of the HRV number since 0.148.0), sleep debt and the day before's effort and stress have their own lines but no weight: some are not measured well enough on this strap (heart-rate settling flipped between very early and very late on a 1 to 2 bpm difference on 74 nights), and load belongs to Fatigue (counting it here too would count it twice and make every workday night read worse)."},      // 0.141.0 SLEEPPOLISH (C)      // 0.148.0 D
            // was: {WATCH, "No ground truth: the weights and limits are choices, nothing was fitted to how anyone felt. Version 2 is narrower than version 1 (fewer 'recovered' nights on simulated data). Breathing and skin have not been checked on a real night; HRV from this strap moves about half as much as a chest strap's. Alcohol, a late meal, heat and illness move these signs too. Research only, not a medical measure. Research and tests has a switch for the old rule."}      // 0.141.0 SLEEPPOLISH (was)
            // was: {WATCH, "No ground truth: the weights and limits are choices, nothing was fitted to how anyone felt. Version 2 is narrower than version 1 (fewer 'recovered' nights on simulated data). Skin has not been checked against a thermometer; night breathing matched a chest strap within 1 a minute in 95 % of 5-minute stretches from beats and 83 % from wrist movement (8 nights, one person); HRV from this strap moves about half as much as a chest strap's. Alcohol, a late meal, heat and illness move these signs too. Research only, not a medical measure. Research and tests has a switch for the old rule."}      // 0.141.0 SLEEPPOLISH (E): the night breathing check of 15 Dec      // 0.141.0 BREATHV2 (was)
            // was: {WATCH, "No ground truth: the weights and limits are choices, nothing was fitted to how anyone felt. Version 2 is narrower than version 1 (fewer 'recovered' nights on simulated data). Skin has not been checked against a thermometer; night breathing from beats was " + SleepNight.BR_NIGHT_CHECK + "; from wrist movement " + SleepNight.BR_WRIST_CHECK + " (one person); HRV from this strap moves about half as much as a chest strap's. Alcohol, a late meal, heat and illness move these signs too. Research only, not a medical measure. Research and tests has a switch for the old rule."}      // 0.141.0 BREATHV2: the night breathing checks of rule 15 (SleepNight.BR_NIGHT_CHECK / BR_WRIST_CHECK)      // 0.141.0 REVIEWFIX (was)
            {WATCH, "No ground truth: the weights and limits are choices, nothing was fitted to how anyone felt. Version 2 is narrower than version 1 (fewer 'recovered' nights on simulated data). Skin has not been checked against a thermometer. For night breathing from beats, " + SleepNight.BR_NIGHT_CHECK + ". Night breathing from wrist movement: " + SleepNight.BR_WRIST_CHECK + " (one person). HRV from this strap moves about half as much as a chest strap's. Alcohol, a late meal, heat and illness move these signs too. Research only, not a medical measure. Research and tests has a switch for the old rule."}      // 0.141.0 REVIEWFIX (N3): around BR_NIGHT_CHECK's new words (sentences, not one list: the check has a semicolon of its own)
        };
    }

    /** Stress v3 (StressV3): the in-depth wording behind the ring page. */
    static String[][] stressV3() {
        return new String[][] {
            {WHAT, "How far your heart rate sits above what YOUR OWN heart rate is for the same steps, arm work, wrist position and time of day, scored every minute you are awake, 0 to 100: under 20 low, 20 to 49 medium, 50 and over high."},
            {HOW, "Expected heart rate: your own heart rate over 14 days in cells of steps and arm work (the share of each minute's seconds the accelerometer moved), taken from steady minutes; under load the expectation is a higher percentile, because then the spread is mostly how hard you work. After hard work the expectation falls back over about 5 minutes, so the recovery is not stress. The clock hour adds its own offset; when your two usual wrist positions differ by 3 bpm or more each gets its own. Score: 3 % above the expected reads 0, 25 % above reads 100. A short-term HRV lower than yours at that heart rate adds up to 15 points in quiet minutes; a cooling wrist in a still, indoor stretch adds 5, only when the heart rate already counts."},
            {"HARD WORK", "A minute of hard physical work, walking, or one still raised by work before it is never scored above 49 (medium) and is striped: a wrist cannot tell stress from effort then. The page shows how long that held it."},
            {"STILL MINUTES", "The HRV sign and the breathing shown use only still minutes: the wrist still (median movement 0.015 g or less, no walking, its angle steady), awake, and the pulse lock held in 80 % of the seconds. By day the strap times beats in only a few % of awake seconds while you work, and its heart-rate byte is held while the lock is lost, so moving minutes cannot carry HRV. The page says how many still minutes today each is based on, and says too few instead of a number below 10 (HRV) or 5 (breathing)."},      // 0.145.0 STILLDAY
            {"THE RING", "Each minute is scored; the ring draws a 3-minute middle value and joins runs shorter than 3 minutes to their neighbours, so it does not speckle. Asleep and the first hour after waking are not scored."},
            {WATCH, "No ground truth: nothing was fitted to how anyone felt. Caffeine, alcohol, a meal, heat, illness and lifting the accelerometer misses all raise the heart rate like stress does: the score says 'above your usual for this load', not why. Still open: no run on your own export yet, no daytime chest-strap check of the HRV and breathing signs, the 15 \u00b0C 'indoors' line for skin is a guess, and the phone's time to work it out has not been measured. Breathing is shown, not counted. Research only."}
        };
    }

    /** Fatigue v2 (FatigueV2): the in-depth wording behind the ring page. */
    static String[][] fatigueV2() {
        return new String[][] {
            {WHAT, "One 0 to 100 estimate of how worn down you are, from twelve things the strap and the app can see in four groups: sleep 35 %, work load 25 %, body signs 25 %, day stress 15 %. 0 means nothing worse than your usual. Under 30 low, 30 to 59 moderate, 60 and over high (to be set again on your own data)."},
            {"SLEEP", "Sleep debt against your Sleep goal setting (the last 7 nights, recent ones count more; 100 = 2 hours short a night), time awake since the night ended (0 up to 6 hours, 100 at 18), how regular your bed and wake times were over 7 days, a later bedtime than usual for that kind of night, and the deep + REM share (small weight: the stager misses by 7 to 10 points a night)."},
            {"WORK LOAD", "Effort so far today (100 = 21) and this week against the month: the ratio of your 7-day and 28-day weighted daily load from the day-load history (0 at 1.0, 100 at 1.5). That ratio comes from sport injury research and is disputed there; here it only says 'this week has been heavier than your month', not a risk."},
            {"BODY SIGNS", "Resting heart rate and HRV of the last 3 nights against your usual, the 7-day HRV and resting heart rate against your earlier weeks, and illness signs together (resting heart rate up, HRV down, breathing up, skin warmer on the same night)."},
            {"DAY STRESS", "The last 3 finished days' stress against your usual for that kind of day (workday or day off), from the stress ring (version 3) and the day-load history behind it."},
            {"THE RING", "Each of the last 14 days is worked out at the same clock time as now, from what was known then, so the days compare like for like. Brighter = more; a thin line = worked out and 0; striped = fewer data than the part's window."},
            {WATCH, "No ground truth: nothing here was checked against how tired you felt; the weights and full-scale points are choices. Alcohol raises resting heart rate and lowers HRV, so a drinking night reads as strain. Research only, not a medical measure."}
        };
    }
}
