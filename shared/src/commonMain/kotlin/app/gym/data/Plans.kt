package app.gym.data

import app.gym.model.Day
import app.gym.model.Goal
import app.gym.model.Goal.MUSCLE
import app.gym.model.Goal.STRENGTH
import app.gym.model.Goal.WEIGHT
import app.gym.model.Item
import app.gym.model.Level
import app.gym.model.Level.BEGINNER
import app.gym.model.Level.INTERMEDIATE
import app.gym.model.Place
import app.gym.model.Place.BODY
import app.gym.model.Place.GYM
import app.gym.model.Place.HOME
import app.gym.model.Plan
import app.gym.model.Week

/*
 * DRAFTS. No qualified trainer has reviewed these plans yet, and that has to happen before the app is published.
 *
 * One line per exercise: its id, sets x reps (or seconds with an s), and the rest in seconds.
 */

private fun day(name: String, lines: String) = Day(name, lines.trimIndent().lines().map(::item))

internal fun item(line: String): Item {
    val (id, amount, rest) = line.trim().split(Regex(" +"))
    val (sets, count) = amount.split('x')
    val timed = count.endsWith('s')
    val number = count.removeSuffix("s").toInt()
    return Item(id, sets.toInt(), if (timed) 0 else number, if (timed) number else 0, rest.toInt())
}

private fun plan(id: String, name: String, goal: Goal, place: Place, level: Level, about: String, vararg days: Day, weeks: List<Week> = emptyList()) =
    Plan(id, name, goal, level, place, about, days.toList(), weeks)

private val STANDARD = listOf(
    plan(
        "muscle-home-1", "Home basics", MUSCLE, HOME, BEGINNER,
        "Two full-body workouts to alternate, three times a week. You learn the main movements with light dumbbells.",
        day("Workout A", """
            dumbbell-goblet-squat 3x10 90
            incline-push-up 3x8 90
            dumbbell-single-arm-row 3x10 75
            glute-bridge 3x12 60
            front-plank-on-elbows 3x20s 45
        """),
        day("Workout B", """
            bodyweight-reverse-lunge 3x8 90
            floor-press 3x10 90
            dumbbell-stiff-leg-deadlift 3x10 90
            dumbbell-seated-overhead-press 3x10 75
            dead-bug 3x8 45
        """),
    ),
    plan(
        "muscle-home-2", "Dumbbell builder", MUSCLE, HOME, INTERMEDIATE,
        "Upper and lower body on separate days, four times a week, with one pair of dumbbells.",
        day("Upper body", """
            dumbbell-bench-press 4x10 90
            dumbbell-row-bilateral 4x10 90
            standing-dumbbell-overhead-press 3x10 90
            dumbbell-lateral-raise 3x15 60
            dumbbell-curl 3x12 60
            dumbbell-tricep-kickback 3x12 60
        """),
        day("Lower body", """
            dumbbell-bulgarian-split-squat 4x10 90
            dumbbell-stiff-leg-deadlift 4x10 90
            dumbbell-goblet-squat 3x12 90
            single-leg-glute-bridge 3x12 60
            dumbbell-single-leg-calf-raise 3x15 45
            bicycle-crunches 3x16 45
        """),
    ),
    plan(
        "muscle-gym-1", "Gym basics", MUSCLE, GYM, BEGINNER,
        "Two full-body workouts to alternate, three times a week. Machines keep the movements simple while you learn.",
        day("Workout A", """
            machine-leg-press 3x10 90
            machine-chest-press 3x10 90
            lat-pulldown 3x10 90
            seated-leg-curl 3x12 60
            dumbbell-lateral-raise 2x12 60
            front-plank-on-elbows 3x20s 45
        """),
        day("Workout B", """
            dumbbell-goblet-squat 3x10 90
            dumbbell-bench-press 3x10 90
            machine-seated-cable-row 3x10 90
            selectorized-overhead-press-machine 3x10 75
            cable-rope-pushdown 2x12 60
            dumbbell-curl 2x12 60
        """),
    ),
    plan(
        "muscle-gym-2", "Push, pull, legs", MUSCLE, GYM, INTERMEDIATE,
        "Three workouts that each train one group of muscles hard. Do them in order, three to six times a week.",
        day("Push", """
            barbell-bench-press 4x8 120
            dumbbell-incline-bench-press 3x10 90
            dumbbell-seated-overhead-press 3x10 90
            dumbbell-lateral-raise 3x15 60
            cable-rope-pushdown 3x12 60
        """),
        day("Pull", """
            pull-ups 4x6 120
            barbell-bent-over-row 4x8 120
            machine-seated-cable-row 3x12 90
            cable-rope-face-pulls 3x15 60
            barbell-curl 3x10 60
        """),
        day("Legs", """
            barbell-squat 4x8 150
            barbell-romanian-deadlift 3x10 120
            machine-leg-press 3x12 90
            lying-leg-curl 3x12 60
            machine-seated-calf-raise 4x15 45
        """),
    ),
    plan(
        "weight-home-1", "Easy start", WEIGHT, HOME, BEGINNER,
        "Gentle full-body workouts with short rests, three times a week. Nothing jumps, so it is kind to your joints.",
        day("Workout A", """
            bodyweight-box-squat 3x12 45
            incline-push-up 3x8 45
            glute-bridge 3x15 45
            dumbbell-row-bilateral 3x12 45
            bird-dog 3x10 30
        """),
        day("Workout B", """
            bodyweight-step-up 3x10 45
            standing-dumbbell-overhead-press 3x10 45
            bodyweight-deadlift 3x12 45
            bodyweight-knee-push-ups 3x8 45
            front-plank-on-elbows 3x20s 30
        """),
    ),
    plan(
        "weight-home-2", "Home conditioning", WEIGHT, HOME, INTERMEDIATE,
        "Fast full-body circuits that keep your heart rate up, three or four times a week.",
        day("Circuit A", """
            dumbbell-thruster 4x12 45
            mountain-climber 4x30s 30
            dumbbell-row-bilateral 4x12 45
            jump-squats 3x12 45
            bicycle-crunches 3x20 30
        """),
        day("Circuit B", """
            burpee 4x8 60
            dumbbell-reverse-lunge 4x12 45
            push-up 4x12 45
            dumbbell-stiff-leg-deadlift 3x15 45
            jumping-jack 3x45s 30
        """),
    ),
    plan(
        "weight-gym-1", "Gym warm-in", WEIGHT, GYM, BEGINNER,
        "Simple machines first, then an easy walk on the treadmill. Three times a week.",
        day("Workout A", """
            machine-leg-press 3x12 60
            machine-chest-press 3x12 60
            lat-pulldown 3x12 60
            front-plank-on-elbows 3x20s 30
            incline-treadmill-walk 1x900s 60
        """),
        day("Workout B", """
            dumbbell-goblet-squat 3x12 60
            machine-seated-cable-row 3x12 60
            selectorized-overhead-press-machine 3x12 60
            glute-bridge 3x15 45
            elliptical 1x900s 60
        """),
    ),
    plan(
        "weight-gym-2", "Lift and row", WEIGHT, GYM, INTERMEDIATE,
        "Big lifts with short rests, finished on the rower or the bike. Three or four times a week.",
        day("Workout A", """
            barbell-squat 4x10 90
            dumbbell-bench-press 4x10 60
            machine-seated-cable-row 4x12 60
            kettlebell-swing 4x15 60
            rowing-intervals 4x60s 60
        """),
        day("Workout B", """
            barbell-romanian-deadlift 4x10 90
            lat-pulldown 4x10 60
            dumbbell-walking-lunges 3x16 60
            standing-dumbbell-overhead-press 3x12 60
            assault-bike 5x30s 60
        """),
    ),
    plan(
        "strength-home-1", "Strong foundations", STRENGTH, HOME, BEGINNER,
        "Two full-body workouts to alternate, three times a week. Slow, controlled sets with proper rest.",
        day("Workout A", """
            dumbbell-goblet-squat 4x8 120
            floor-press 4x8 120
            dumbbell-single-arm-row 4x8 90
            front-plank-on-elbows 3x30s 60
        """),
        day("Workout B", """
            dumbbell-deadlift 4x8 120
            standing-dumbbell-overhead-press 4x8 120
            dumbbell-reverse-lunge 3x8 90
            elbow-side-plank 3x20s 60
        """),
    ),
    plan(
        "strength-home-2", "Heavy dumbbells", STRENGTH, HOME, INTERMEDIATE,
        "One-sided exercises make a pair of dumbbells feel much heavier. Three or four times a week.",
        day("Workout A", """
            dumbbell-bulgarian-split-squat 4x6 120
            dumbbell-bench-press 5x6 120
            dumbbell-single-arm-row 5x6 90
            hollow-body-hold 3x25s 60
        """),
        day("Workout B", """
            single-leg-dumbbell-romanian-deadlift 4x6 120
            single-arm-dumbbell-overhead-press 5x6 90
            dumbbell-front-squat 4x8 120
            dumbbell-farmer-carry 4x40s 60
        """),
    ),
    plan(
        "strength-gym-1", "First barbell", STRENGTH, GYM, BEGINNER,
        "The main barbell lifts for sets of five, three times a week. Start light and add a little when every set feels steady.",
        day("Workout A", """
            barbell-squat 3x5 180
            barbell-bench-press 3x5 180
            barbell-bent-over-row 3x5 120
            front-plank-on-elbows 3x30s 60
        """),
        day("Workout B", """
            barbell-squat 3x5 180
            barbell-overhead-press 3x5 180
            barbell-deadlift 1x5 180
            lat-pulldown 3x8 90
        """),
    ),
    plan(
        "strength-gym-2", "Four big lifts", STRENGTH, GYM, INTERMEDIATE,
        "Each day is built around one heavy lift, with lighter work to support it. Four times a week.",
        day("Squat", """
            barbell-squat 5x5 180
            barbell-romanian-deadlift 3x8 120
            machine-leg-press 3x10 90
            hanging-knee-raises 3x10 60
        """),
        day("Bench press", """
            barbell-bench-press 5x5 180
            barbell-bent-over-row 4x8 120
            dumbbell-incline-bench-press 3x8 90
            cable-rope-pushdown 3x12 60
        """),
        day("Deadlift", """
            barbell-deadlift 4x4 210
            front-squat 3x6 150
            back-extension 3x10 90
            front-plank-on-elbows 3x45s 60
        """),
        day("Overhead press", """
            barbell-overhead-press 5x5 180
            pull-ups 4x6 120
            dumbbell-bench-press 3x8 90
            cable-rope-face-pulls 3x15 60
        """),
    ),
    plan(
        "muscle-body-1", "Body weight basics", MUSCLE, BODY, BEGINNER,
        "Two full-body workouts to alternate, three times a week. You need no weights, only the floor, a chair and a step.",
        day("Workout A", """
            bodyweight-squat 3x12 75
            incline-push-up 3x8 90
            supermans 3x10 60
            glute-bridge 3x12 60
            dead-bug 3x8 45
        """),
        day("Workout B", """
            bodyweight-reverse-lunge 3x8 90
            bodyweight-knee-push-ups 3x8 90
            single-leg-glute-bridge 3x8 60
            single-leg-standing-calf-raise 3x12 45
            front-plank-on-elbows 3x20s 45
        """),
    ),
    plan(
        "muscle-body-2", "Body weight builder", MUSCLE, BODY, INTERMEDIATE,
        "Upper and lower body on separate days, four times a week. Many reps and slow movements replace the weights.",
        day("Upper body", """
            push-up 4x12 90
            pike-push-up 4x8 90
            supermans 4x12 60
            diamond-push-ups 3x8 75
            hollow-body-hold 3x25s 45
        """),
        day("Lower body", """
            bulgarian-split-squat 4x10 90
            single-leg-glute-bridge 4x12 60
            cossack-squat 3x8 75
            walking-lunge 3x16 75
            single-leg-standing-calf-raise 4x15 45
        """),
    ),
    plan(
        "weight-body-1", "Gentle start", WEIGHT, BODY, BEGINNER,
        "Full-body workouts with short rests, three times a week. Nothing jumps, so it is quiet and kind to your joints.",
        day("Workout A", """
            bodyweight-box-squat 3x12 45
            incline-push-up 3x8 45
            glute-bridge 3x15 45
            bird-dog 3x10 30
            bodyweight-deadlift 3x12 45
        """),
        day("Workout B", """
            bodyweight-step-up 3x10 45
            bodyweight-knee-push-ups 3x8 45
            supermans 3x10 30
            squat-to-calf-raise 3x12 45
            front-plank-on-elbows 3x20s 30
        """),
    ),
    plan(
        "weight-body-2", "No-weight circuits", WEIGHT, BODY, INTERMEDIATE,
        "Fast full-body circuits that keep your heart rate up, three or four times a week. They include jumps.",
        day("Circuit A", """
            burpee 4x8 60
            walking-lunge 4x16 45
            mountain-climber 4x30s 30
            push-up 4x10 45
            bicycle-crunches 3x20 30
        """),
        day("Circuit B", """
            jump-squats 4x12 45
            squat-thrusts 4x10 45
            high-knees-running 4x30s 30
            skater-bound 4x16 45
            jumping-jack 3x45s 30
        """),
    ),
    plan(
        "strength-body-1", "Strong without weights", STRENGTH, BODY, BEGINNER,
        "Two full-body workouts to alternate, three times a week. Slow, controlled sets with proper rest.",
        day("Workout A", """
            bodyweight-reverse-lunge 4x8 90
            incline-push-up 4x8 120
            supermans 4x10 60
            front-plank-on-elbows 3x30s 60
        """),
        day("Workout B", """
            bodyweight-step-up 4x8 90
            bodyweight-knee-push-ups 4x8 120
            single-leg-glute-bridge 4x8 90
            elbow-side-plank 3x20s 60
        """),
    ),
    plan(
        "strength-body-2", "Hard body weight", STRENGTH, BODY, INTERMEDIATE,
        "Working one side at a time makes your own weight feel much heavier. Three or four times a week.",
        day("Workout A", """
            bulgarian-split-squat 5x8 120
            decline-push-up 5x8 120
            single-legged-romanian-deadlifts 4x8 90
            hollow-body-hold 3x30s 60
        """),
        day("Workout B", """
            cossack-squat 4x8 90
            archer-push-up 4x5 120
            single-leg-hip-thrust 4x10 90
            rkc-plank 3x20s 60
        """),
    ),
)

private val BUILD_UP = listOf(
    Week("Settle in"), Week("Settle in"), Week("One more set", sets = 1), Week("One more set", sets = 1),
    Week("Hardest week", sets = 1, reps = 2), Week("Lighter week", sets = -1),
)
private val HEAVIER = listOf(
    Week("Higher reps", reps = 3), Week("Higher reps", reps = 3), Week("Medium reps", reps = 1), Week("Medium reps", reps = 1),
    Week("Heavy week"), Week("Lighter week", sets = -2),
)
private val DENSER = listOf(
    Week("Find your pace"), Week("Two more reps", reps = 2), Week("One more set", sets = 1), Week("Longest week", sets = 1, reps = 2),
)

/** For body weight, where fewer reps can't be traded for more weight. */
private val STRONGER = listOf(
    Week("Settle in"), Week("Settle in"), Week("Two more reps", reps = 2), Week("Two more reps", reps = 2),
    Week("Hardest week", sets = 1, reps = 2), Week("Lighter week", sets = -1),
)

/** Programmes that change from week to week, for subscribers. */
private val PREMIUM = listOf(
    plan(
        "muscle-gym-pro", "Six-week size", MUSCLE, GYM, INTERMEDIATE,
        "Four days a week. The number of sets climbs for five weeks, then a lighter week lets you recover.",
        day("Chest and triceps", """
            barbell-incline-bench-press 3x8 120
            machine-chest-press 3x10 90
            cable-pec-fly 3x12 60
            dumbbell-skullcrusher 3x10 60
            cable-rope-overhead-tricep-extension 2x12 60
        """),
        day("Back and biceps", """
            wide-grip-lat-pulldown 3x10 90
            chest-supported-dumbbell-row 3x10 90
            straight-arm-lat-pulldown 3x12 60
            dumbbell-incline-curl 3x10 60
            dumbbell-hammer-curl 2x12 60
        """),
        day("Legs", """
            machine-hack-squat 3x10 120
            barbell-hip-thrust 3x10 90
            machine-leg-extension 3x12 60
            seated-leg-curl 3x12 60
            standing-calf-raise-machine 3x12 45
        """),
        day("Shoulders", """
            dumbbell-seated-overhead-press 3x8 90
            cable-low-single-arm-lateral-raise 3x12 45
            reverse-pec-deck 3x12 60
            dumbbell-shrug 3x12 60
            hanging-knee-raises 3x10 60
        """),
        weeks = BUILD_UP,
    ),
    plan(
        "muscle-home-pro", "Six-week home size", MUSCLE, HOME, INTERMEDIATE,
        "Three days a week with dumbbells. Sets climb for five weeks, then a lighter week lets you recover.",
        day("Push", """
            dumbbell-bench-press 3x10 90
            arnold-press 3x10 90
            decline-push-up 3x10 60
            dumbbell-lateral-raise 3x12 45
            dumbbell-seated-overhead-tricep-extension 3x12 60
        """),
        day("Pull", """
            dumbbell-single-arm-row 3x10 75
            dumbbell-pullover 3x10 75
            dumbbell-rear-delt-fly 3x12 45
            dumbbell-hammer-curl 3x10 60
            dumbbell-concentration-curl 2x12 45
        """),
        day("Legs", """
            dumbbell-bulgarian-split-squat 3x10 90
            dumbbell-stiff-leg-deadlift 3x10 90
            dumbbell-step-up-high 3x10 75
            single-leg-hip-thrust 3x10 60
            dumbbell-single-leg-calf-raise 3x12 45
        """),
        weeks = BUILD_UP,
    ),
    plan(
        "weight-home-pro", "Four-week burner", WEIGHT, HOME, INTERMEDIATE,
        "Three circuits a week. The work grows every week while the rests stay short.",
        day("Legs and lungs", """
            dumbbell-thruster 3x10 40
            skater-bound 3x16 40
            dumbbell-goblet-reverse-lunge 3x12 40
            high-knees-running 3x30s 30
        """),
        day("Upper body and core", """
            push-up 3x10 40
            dumbbell-row-bilateral 3x12 40
            squat-thrusts 3x10 40
            dumbbell-russian-twist 3x16 30
        """),
        day("Everything", """
            burpee 3x8 45
            dumbbell-deadlift 3x12 40
            dumbbell-push-press 3x10 40
            mountain-climber 3x30s 30
        """),
        weeks = DENSER,
    ),
    plan(
        "weight-gym-pro", "Four-week engine", WEIGHT, GYM, INTERMEDIATE,
        "Three days a week that pair heavy lifts with hard, short cardio.",
        day("Row", """
            trap-bar-deadlift 3x8 90
            dumbbell-incline-bench-press 3x10 60
            rowing-intervals 4x60s 60
            pallof-press 3x10 45
        """),
        day("Ride", """
            front-squat 3x8 90
            neutral-grip-lat-pulldown 3x10 60
            assault-bike 5x30s 60
            cable-wood-chopper 3x12 45
        """),
        day("Swing", """
            kettlebell-swing 4x15 60
            dumbbell-walking-lunges 3x14 60
            cable-row-bar-standing-row 3x12 60
            battle-ropes 5x20s 40
        """),
        weeks = DENSER,
    ),
    plan(
        "strength-gym-pro", "Six-week strength", STRENGTH, GYM, INTERMEDIATE,
        "Three heavy days a week. The reps fall as the weeks pass, so you can lift more each time.",
        day("Squat and press", """
            barbell-squat 5x5 180
            barbell-overhead-press 4x5 150
            barbell-bulgarian-split-squat 3x6 120
            weighted-pull-ups 3x5 150
        """),
        day("Bench and row", """
            barbell-bench-press 5x5 180
            pendlay-row 5x5 150
            barbell-close-grip-bench-press 3x6 120
            barbell-shrug 3x8 90
        """),
        day("Deadlift", """
            barbell-deadlift 4x5 210
            pause-squat 3x5 180
            good-mornings 3x6 120
            hanging-leg-raise 3x8 60
        """),
        weeks = HEAVIER,
    ),
    plan(
        "strength-home-pro", "Six-week home strength", STRENGTH, HOME, INTERMEDIATE,
        "Three days a week. One-sided dumbbell lifts with fewer reps as the weeks pass.",
        day("Workout A", """
            dumbbell-front-squat 5x5 120
            dumbbell-bench-press 5x5 120
            dumbbell-row-unilateral 4x6 90
        """),
        day("Workout B", """
            single-leg-dumbbell-romanian-deadlift 4x5 120
            dumbbell-push-press 5x5 120
            dumbbell-suitcase-carry 4x40s 60
        """),
        day("Workout C", """
            dumbbell-step-up-high 4x6 90
            pike-push-up 4x5 90
            dumbbell-deadlift 5x5 120
        """),
        weeks = HEAVIER,
    ),
    plan(
        "muscle-body-pro", "Six-week body weight size", MUSCLE, BODY, INTERMEDIATE,
        "Three days a week without weights. Sets climb for five weeks, then a lighter week lets you recover.",
        day("Push", """
            wide-push-up 3x10 75
            pike-push-up 3x8 90
            close-grip-incline-push-up 3x12 60
            push-up-plus 3x12 45
            v-up 3x10 45
        """),
        day("Legs", """
            bodyweight-deficit-reverse-lunge 3x10 75
            single-leg-step-down 3x10 60
            single-leg-hip-thrust 3x12 60
            bodyweight-alternating-lateral-lunge 3x12 60
            single-leg-standing-calf-raise 3x15 45
        """),
        day("Back and core", """
            supermans 3x12 60
            quadruped-bent-knee-hip-extension 3x12 45
            lying-straight-leg-raise 3x10 60
            bodyweight-russian-twist 3x16 45
            rkc-plank 3x20s 45
        """),
        weeks = BUILD_UP,
    ),
    plan(
        "weight-body-pro", "Four-week body weight burner", WEIGHT, BODY, INTERMEDIATE,
        "Three circuits a week without weights. The work grows every week while the rests stay short.",
        day("Legs and lungs", """
            step-up-with-knee-drive 3x12 40
            skater-bound 3x16 40
            bodyweight-alternating-lateral-lunge 3x12 40
            high-knees-running 3x30s 30
        """),
        day("Upper body and core", """
            push-up 3x10 40
            bear-crawl 3x30s 30
            squat-thrusts 3x10 40
            reverse-crunch 3x15 30
        """),
        day("Everything", """
            burpee 3x8 45
            walking-lunge 3x16 40
            wall-sit 3x30s 30
            mountain-climber 3x30s 30
        """),
        weeks = DENSER,
    ),
    plan(
        "strength-body-pro", "Six-week body weight strength", STRENGTH, BODY, INTERMEDIATE,
        "Three days a week of hard one-sided exercises without weights. Reps climb first, then sets.",
        day("Workout A", """
            pistol-squat 4x4 120
            archer-push-up 4x5 120
            single-leg-hip-thrust 4x8 90
            hollow-body-hold 3x30s 60
        """),
        day("Workout B", """
            split-squat-isometric-hold 4x20s 90
            pike-push-up 5x6 120
            single-legged-romanian-deadlifts 4x8 90
            elbow-side-plank 3x30s 60
        """),
        day("Workout C", """
            bulgarian-split-squat 5x6 120
            decline-push-up 5x8 120
            supermans 4x10 60
            rkc-plank 3x20s 60
        """),
        weeks = STRONGER,
    ),
)

val PLANS: List<Plan> = STANDARD + PREMIUM
