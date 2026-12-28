package app.gym.data

import app.gym.model.Exercise

/*
 * DRAFTS, like the plans. No qualified trainer has reviewed these words yet.
 *
 * The library names the common mistakes of all 680 exercises. FIXES says what to do instead, so every exercise has cues.
 * SETUP adds how to start, for the exercises of the plans.
 */

class Cue(val text: String, val mistake: Exercise.Mistake? = null)

fun cues(exercise: Exercise): List<Cue> =
    listOfNotNull(SETUP[exercise.id]?.let(::Cue)) + exercise.mistakes.mapNotNull { m -> fix(m)?.let { Cue(it, m) } }

fun fix(mistake: Exercise.Mistake): String? = FIXES[mistake.label]

private val SETUP: Map<String, String> = buildMap {
    fun all(text: String, vararg ids: String) = ids.forEach { put(it, text) }
    all("Hold one dumbbell upright against your chest. Stand with your feet a little wider than your hips.", "dumbbell-goblet-squat")
    all("Hold the dumbbells at your shoulders, elbows pointing forward, feet shoulder-width apart.", "dumbbell-front-squat")
    all("Rest the bar on your upper back, not your neck. Take a breath and brace your stomach before each rep.", "barbell-squat")
    all("Squat as usual, then stay still at the bottom for two seconds before you stand up.", "pause-squat")
    all("Rest the bar on the front of your shoulders and keep your elbows high.", "front-squat")
    all("Stand with your feet shoulder-width apart and your arms out in front for balance.", "bodyweight-squat")
    all("Squat, stand up and rise onto your toes in one smooth movement.", "squat-to-calf-raise")
    all("Take a very wide stance. Sit over one leg and keep the other one straight.", "cossack-squat")
    all("Stand on one leg with your arms out in front. Sit down slowly on that leg. Hold on to a door frame to make it easier.", "pistol-squat")
    all("Stand on one leg on a step that doesn't wobble. Lower the other heel slowly until it touches the floor.", "single-leg-step-down")
    all("Stand on a low step and take a long step back with one leg, then return.", "bodyweight-deficit-reverse-lunge")
    all("Take a long step forward, lower your back knee and stay still just above the floor. Do both sides.", "split-squat-isometric-hold")
    all("Step out wide to one side and sit back over that leg, then push back to the middle.", "bodyweight-alternating-lateral-lunge")
    all("Lean your whole back against a wall and slide down until your knees make a right angle.", "wall-sit")
    all("Stand just in front of a box or chair. Sit back until you touch it lightly, then stand up.", "bodyweight-box-squat")
    all("Start with your feet shoulder-width apart and leave enough room above your head.", "jump-squats")
    all("Hold the dumbbells at your shoulders. Squat, then use the drive from your legs to press them overhead.", "dumbbell-thruster")
    all("Put your back flat on the pad and your feet shoulder-width apart on the plate.", "machine-leg-press")
    all("Press your whole back into the pad and place your feet a little in front of your hips.", "machine-hack-squat")
    all("Stand tall, then take a long step back and lower your back knee towards the floor.", "bodyweight-reverse-lunge", "dumbbell-reverse-lunge", "dumbbell-goblet-reverse-lunge")
    all("Stand tall with a dumbbell in each hand and take long, steady steps in a straight line.", "dumbbell-walking-lunges")
    all("Stand tall and take long, steady steps in a straight line.", "walking-lunge")
    all("Rest your back foot on a sturdy chair and step far enough forward that your front heel stays down.", "bulgarian-split-squat")
    all("Rest your back foot on a bench and step far enough forward that your front heel stays down.", "dumbbell-bulgarian-split-squat", "barbell-bulgarian-split-squat")
    all("Use a step that doesn't wobble and place your whole foot on it.", "bodyweight-step-up", "step-up-with-knee-drive", "dumbbell-step-up-high")
    all("Stand with the bar over the middle of your feet and grip it just outside your legs.", "barbell-deadlift")
    all("Stand in the middle of the bar, grip the handles and push the floor away with your legs.", "trap-bar-deadlift")
    all("Hold the dumbbells beside your legs, feet hip-width apart, and brace your stomach.", "dumbbell-deadlift")
    all("Stand hip-width apart. Push your hips back and reach your hands towards the floor.", "bodyweight-deadlift")
    all("Start standing. Push your hips back with soft knees and keep the weight close to your legs.", "barbell-romanian-deadlift", "dumbbell-stiff-leg-deadlift")
    all("Stand on one leg with a soft knee. Let the other leg reach back as you lean forward.", "single-legged-romanian-deadlifts", "single-leg-dumbbell-romanian-deadlift")
    all("Rest a light bar on your upper back. Push your hips back and keep your knees soft.", "good-mornings")
    all("Start with the kettlebell a little in front of you. Snap your hips forward and let it float to chest height.", "kettlebell-swing")
    all("Lie on your back with your knees bent and your feet flat, close to your hips.", "glute-bridge", "single-leg-glute-bridge")
    all("Lie face down with your arms stretched out in front. Lift your chest and legs a little and hold for a moment.", "supermans")
    all("Rest your shoulder blades on the edge of a bench, with your feet flat on the floor.", "barbell-hip-thrust", "single-leg-hip-thrust")
    all("Set the pad so that the edge is just below your hips and you can bend freely.", "back-extension")
    all("Line up your knees with the turning point of the machine and set the pad just above your heels.", "seated-leg-curl", "lying-leg-curl")
    all("Line up your knees with the turning point of the machine and set the pad just above your feet.", "machine-leg-extension")
    all("Put the balls of your feet on the edge and let your heels hang.", "machine-seated-calf-raise", "standing-calf-raise-machine", "single-leg-standing-calf-raise", "dumbbell-single-leg-calf-raise")
    all("Lie with your eyes under the bar, squeeze your shoulder blades together and keep your feet on the floor.", "barbell-bench-press", "barbell-incline-bench-press")
    all("Lie under the bar and grip it about shoulder-width apart, no closer.", "barbell-close-grip-bench-press")
    all("Squeeze your shoulder blades together and start with the dumbbells above your chest.", "dumbbell-bench-press", "dumbbell-incline-bench-press")
    all("Lie on the floor with your knees bent. Lower until your upper arms touch the floor lightly.", "floor-press")
    all("Set the seat so that the handles are level with the middle of your chest.", "machine-chest-press")
    all("Put your hands a little wider than your shoulders and make a straight line from head to heels.", "push-up", "decline-push-up")
    all("Put your hands on a sturdy bench or table. The higher it is, the easier it gets.", "incline-push-up")
    all("Put your hands well outside your shoulders and make a straight line from head to heels.", "wide-push-up")
    all("Put your hands close together on a sturdy chair or table. The higher it is, the easier it gets.", "close-grip-incline-push-up")
    all("Do a push-up, then push the floor away at the top until your shoulder blades spread apart.", "push-up-plus")
    all("Start on your hands and knees, lift your knees just off the floor and take small steps.", "bear-crawl")
    all("Put your hands close together under your chest and keep your elbows near your body.", "diamond-push-ups")
    all("Put your hands very wide. Lower towards one hand while the other arm stays straight.", "archer-push-up")
    all("Kneel on something soft and make a straight line from your head to your knees.", "bodyweight-knee-push-ups")
    all("Lift your hips high so your body makes an upside-down V, then lower your head between your hands.", "pike-push-up")
    all("Stand between the cables with a small step forward and a slight bend in your elbows.", "cable-pec-fly")
    all("Hold the bar just outside your shoulders. Squeeze your glutes and brace your stomach.", "barbell-overhead-press")
    all("Start with the dumbbells at shoulder height. Brace your stomach before you press.", "dumbbell-seated-overhead-press", "standing-dumbbell-overhead-press", "single-arm-dumbbell-overhead-press")
    all("Start with your palms facing you and turn them forward as you press.", "arnold-press")
    all("Dip your knees a little, then use the push from your legs to drive the dumbbells up.", "dumbbell-push-press")
    all("Set the seat so that the handles start at shoulder height.", "selectorized-overhead-press-machine")
    all("Stand tall with the weight at your side and a slight bend in your elbow. Stop at shoulder height.", "dumbbell-lateral-raise", "cable-low-single-arm-lateral-raise")
    all("Set the seat so that your arms are level with your shoulders.", "reverse-pec-deck")
    all("Lean forward from your hips with a flat back and let the dumbbells hang.", "dumbbell-rear-delt-fly")
    all("Stand tall, let your arms hang and lift your shoulders straight up.", "barbell-shrug", "dumbbell-shrug")
    all("Set the rope at face height and pull it towards your forehead with your elbows high.", "cable-rope-face-pulls")
    all("Lean forward from your hips with a flat back, soft knees and a braced stomach.", "barbell-bent-over-row", "dumbbell-row-bilateral", "dumbbell-row-unilateral")
    all("Lean forward until your back is almost level with the floor. Every rep starts from the floor.", "pendlay-row")
    all("Rest one hand and one knee on a bench, and keep your back flat.", "dumbbell-single-arm-row")
    all("Lie with your chest on a sloped bench and let your arms hang straight down.", "chest-supported-dumbbell-row")
    all("Sit tall with soft knees and pull the handle towards your belly button.", "machine-seated-cable-row")
    all("Stand tall with soft knees and pull the bar towards your belly button.", "cable-row-bar-standing-row")
    all("Fix your thighs under the pad and pull towards your upper chest.", "lat-pulldown", "wide-grip-lat-pulldown", "neutral-grip-lat-pulldown")
    all("Stand a step back from the cable with nearly straight arms and pull the bar down to your thighs.", "straight-arm-lat-pulldown")
    all("Hang with straight arms and pull your shoulder blades down before you bend your elbows.", "pull-ups", "weighted-pull-ups")
    all("Lie on a bench with one dumbbell above your chest and a slight bend in your elbows.", "dumbbell-pullover")
    all("Stand tall with your elbows close to your ribs.", "barbell-curl", "dumbbell-curl", "dumbbell-hammer-curl")
    all("Sit back on a sloped bench and let your arms hang straight down.", "dumbbell-incline-curl")
    all("Sit down and rest the back of your upper arm against the inside of your thigh.", "dumbbell-concentration-curl")
    all("Stand close to the cable with your elbows fixed at your sides.", "cable-rope-pushdown")
    all("Lean forward, lift your upper arm level with your back and keep it there.", "dumbbell-tricep-kickback")
    all("Lie down with the dumbbells above your chest. Only your forearms move.", "dumbbell-skullcrusher")
    all("Keep your elbows pointing forward beside your head and brace your stomach.", "cable-rope-overhead-tricep-extension", "dumbbell-seated-overhead-tricep-extension")
    all("Put your elbows under your shoulders and make a straight line from head to heels. Keep breathing.", "front-plank-on-elbows")
    all("Set up like a plank, then squeeze your glutes and stomach as hard as you can. Keep breathing.", "rkc-plank")
    all("Put your elbow under your shoulder and stack your feet, or bend your knees to make it easier.", "elbow-side-plank")
    all("Lie on your back with your arms up and your knees above your hips. Lower the opposite arm and leg slowly.", "dead-bug")
    all("Start on your hands and knees. Reach out with the opposite arm and leg.", "bird-dog")
    all("Lie on your back, lift your shoulders and legs, and press your lower back into the floor.", "hollow-body-hold")
    all("Lie on your back with your hands beside your head. Turn your chest towards the opposite knee.", "bicycle-crunches")
    all("Sit with your chest up, lean back a little and turn your whole upper body.", "dumbbell-russian-twist")
    all("Lie on your back with your arms overhead. Lift your chest and legs together and reach for your feet.", "v-up")
    all("Lie on your back with your knees bent. Curl your hips off the floor towards your chest.", "reverse-crunch")
    all("Lie on your back with straight legs. Lift them until they point up, then lower them slowly.", "lying-straight-leg-raise")
    all("Sit with your chest up, lean back a little and turn your hands and chest from side to side.", "bodyweight-russian-twist")
    all("Start on your hands and knees. Keep one knee bent and push that foot up towards the ceiling.", "quadruped-bent-knee-hip-extension")
    all("Hang still with straight arms before you lift your legs.", "hanging-knee-raises", "hanging-leg-raise")
    all("Stand side-on to the cable, hold the handle at your chest and press it straight out.", "pallof-press")
    all("Stand side-on to the cable and turn your hips and chest together.", "cable-wood-chopper")
    all("Stand tall and walk with short, even steps.", "dumbbell-farmer-carry", "dumbbell-suitcase-carry")
    all("Start in a push-up position with your hands under your shoulders. Bring one knee forward at a time.", "mountain-climber")
    all("Go down to a push-up position, come back up and finish with a small jump. Step instead of jumping to make it easier.", "burpee")
    all("Put your hands on the floor, jump or step your feet back, then bring them in again.", "squat-thrusts")
    all("Land softly on the balls of your feet with your knees a little bent.", "jumping-jack")
    all("Run on the spot and bring your knees up to hip height.", "high-knees-running")
    all("Push off sideways from one leg and land softly on the other.", "skater-bound")
    all("Choose a gentle slope and a pace at which you can still talk.", "incline-treadmill-walk")
    all("Stand tall and keep a pace at which you can still talk.", "elliptical")
    all("Push with your legs first, then lean back a little, then pull with your arms.", "rowing-intervals")
    all("Push and pull with your arms and legs together, hard but in control.", "assault-bike")
    all("Stand with your knees bent and make quick, even waves.", "battle-ropes")
}

private val FIXES = mapOf(
    "Rushing the reps" to "Move slowly and in control, both ways.",
    "Knees cave in" to "Keep your knees in line with your toes.",
    "Knee caves in" to "Keep your knee in line with your toes.",
    "Upper back slouches" to "Lift your chest and pull your shoulders back.",
    "Back rounds" to "Keep your back flat and your stomach braced.",
    "Back rounds in the pull" to "Keep your back flat from the floor to your hips.",
    "Shoulders creep up to the ears" to "Keep your shoulders down, away from your ears.",
    "Only half of the way" to "Use the full range you can control.",
    "Only half of the way down" to "Go all the way down, as far as you can control.",
    "Lower back arches" to "Brace your stomach and keep your ribs down.",
    "Lower back arches too much" to "Lift only as high as your lower back feels comfortable.",
    "Hips sag" to "Squeeze your glutes and keep a straight line from head to heels.",
    "Hips drop" to "Push your hips up until your body is in a straight line.",
    "Hip drops to the side" to "Keep both hips level.",
    "Head drops forward" to "Keep your neck in line with your back.",
    "Head is thrown back" to "Keep your neck in line with your back.",
    "Head hangs back" to "Support your head with your hands.",
    "Head pushes forward" to "Keep your head above your shoulders.",
    "Head pokes forward" to "Keep your neck long and look straight ahead.",
    "Head lifts off the mat" to "Rest your head on the mat.",
    "Head moves only a little" to "Move slowly through the full range that feels comfortable.",
    "Head lifts out of the water" to "Look down and turn your head only to breathe.",
    "Body swings to help" to "Keep your body still. Use less weight if you have to swing.",
    "Body swings" to "Stop the swing before the next rep.",
    "Body jerks up" to "Keep your back at the same angle for the whole set.",
    "Body rocks forward" to "Move straight up and down.",
    "Body tips to one side" to "Stay upright, as if the weight wasn't there.",
    "Body leans away" to "Stay tall and move only your leg.",
    "Body leans forward to help" to "Keep your back against the pad.",
    "Body tips forward to help" to "Keep your chest and hips still.",
    "Elbows flare out" to "Keep your elbows at an angle to your body, not straight out.",
    "Elbows stop too early" to "Pull until your elbows pass your body.",
    "Elbows drift forward" to "Keep your elbows at your sides.",
    "Elbows bend too much" to "Keep the same slight bend in your elbows.",
    "Elbows bend into a press" to "Keep the same slight bend in your elbows and move in a wide arc.",
    "Elbows bend into a row" to "Keep your arms long and lead with your hands.",
    "Elbows bend, it becomes a pushdown" to "Keep your arms nearly straight and move from the shoulders.",
    "Elbows drop" to "Keep your elbows level with your hands.",
    "Elbow drops" to "Keep your upper arm level with your back.",
    "Elbow leaves the side" to "Keep your elbow close to your ribs.",
    "Elbows go too high" to "Stop when your elbows reach shoulder height.",
    "Elbows spread apart" to "Keep your elbows shoulder-width apart.",
    "Torso tips over the front leg" to "Keep your chest up over your hips.",
    "Leaning back at the top" to "Finish standing tall, without leaning back.",
    "Leaning far back" to "Lean back only a little and keep that angle.",
    "Leaning too far back" to "Finish just past upright.",
    "Leaning back to pull" to "Stand tall and let your arms do the work.",
    "Leaning back to help" to "Stand tall and let your arms do the work.",
    "Leaning over to push off" to "Push through the foot on the step, not the one on the floor.",
    "Leaning on the weight" to "Stand tall and move only your forearms.",
    "Wrists bend back" to "Keep your wrists straight.",
    "Hips are too high" to "Lower your hips into line with your shoulders and heels.",
    "Chest falls forward" to "Keep your chest up.",
    "Chest swings up" to "Keep your chest still and lift only your arms.",
    "Chest rolls forward" to "Stack your top shoulder over the bottom one.",
    "Chest caves in" to "Lift your chest towards your hands.",
    "Chest stays far from the bar" to "Pull until your chest almost touches the bar.",
    "Chest stays far from the door" to "Pull until your chest is close to the door.",
    "Squatting instead of hinging" to "Push your hips back and bend your knees only a little.",
    "Back knee stays too high" to "Lower your back knee until it is just above the floor.",
    "Arms stop short" to "Finish with your arms straight.",
    "Arm stops short" to "Finish with your arm straight.",
    "Arms do not straighten" to "Finish each rep with straight arms.",
    "Arm does not straighten" to "Finish each rep with a straight arm.",
    "Arms do not lock out" to "Catch the bar with your arms already straight.",
    "Arms go too high" to "Stop at shoulder height.",
    "Arms go too low" to "Stop when your hands are level with your chest.",
    "Arms go too far back" to "Stop when your arms are in line with your shoulders.",
    "Arms stop too early" to "Bring your arms all the way overhead.",
    "Hips come off the bench" to "Keep your hips on the bench and your feet on the floor.",
    "Hips stop too low" to "Lift until your body is straight from shoulders to knees.",
    "Hips start too low" to "Start with your hips higher than your knees.",
    "Hips roll open" to "Keep both hips facing the same way.",
    "Hips lift to help" to "Press your hips into the bench.",
    "Hips roll back" to "Keep one hip stacked above the other.",
    "Hips roll back with the chest" to "Keep your knees together and turn only your chest.",
    "Hips bend" to "Keep a straight line from knees to shoulders.",
    "Hips turn with the row" to "Keep your hips level with the floor.",
    "Hips sit back to pull" to "Keep your hips still and curl your ribs down.",
    "Weight drifts forward" to "Press straight up, in line with the middle of your feet.",
    "Squat is too shallow" to "Go down until your thighs are level with the floor, if you can.",
    "Not deep enough" to "Go lower, as far as you can control.",
    "Not far enough" to "Go a little further, as long as it feels comfortable.",
    "Heels come off the floor" to "Keep your whole foot on the floor.",
    "Heel comes off the floor" to "Keep your heel on the floor.",
    "Landing on stiff legs" to "Land softly with bent knees.",
    "Catching with stiff legs" to "Bend your knees as you catch the weight.",
    "Shoulders roll forward" to "Lift straight up without rolling your shoulders.",
    "Shoulders rise only a little" to "Lift your shoulders as high as you can.",
    "Shoulders sink to the ears" to "Push the floor away and make your neck long.",
    "Shoulders lift" to "Keep your shoulders relaxed and down.",
    "Shoulders lift to help" to "Keep your shoulders still and move only your head.",
    "Chin reaches for the bar" to "Bring your chest up, not only your chin.",
    "Chin stays below the bar" to "Pull until your chin is above the bar.",
    "Chin is pulled to the chest" to "Leave space for a fist under your chin.",
    "Heels rise only half of the way" to "Rise as high as you can onto your toes.",
    "Heels sink only half of the way" to "Lower your heels until you feel a stretch.",
    "Foot lands too far in front" to "Take shorter steps so your foot lands under you.",
    "Going up too far" to "Stop when your body is in a straight line.",
    "Pulling on the neck" to "Rest your fingertips beside your head and lift with your stomach.",
    "Forearms lift off the legs" to "Keep your forearms on your legs.",
    "Only the arms move" to "Turn your chest along with your arms.",
    "Too much up and down" to "Move forward with light, quick steps.",
    "Knees point outwards" to "Keep your knees above your feet.",
    "Knees pull up" to "Let your legs hang long.",
    "Knees bend" to "Keep your legs straight but not locked.",
    "Knees bend too much" to "Keep your legs nearly straight.",
    "Knees stay too low" to "Lift your knees to hip height.",
    "Knees do not straighten" to "Straighten your legs at the top without snapping your knees.",
    "Knee bends only a little" to "Bend your knee as far as feels comfortable.",
    "Legs sink" to "Keep your hips and legs near the surface.",
    "Legs lift only a little" to "Lift until your thighs are level with the floor or higher.",
    "Legs kick to help" to "Keep your legs still.",
    "Legs open only halfway" to "Open your legs as far as you can control.",
    "Legs close only halfway" to "Bring your legs all the way together.",
    "Legs stay too straight" to "Bend your knees and sit back a little.",
    "Legs drop" to "Keep your legs level with the floor.",
    "Leg stops halfway" to "Take your leg as far back as you can without arching your back.",
    "Leg slides only halfway" to "Slide out as far as you can control.",
    "Leg does not reach down" to "Relax and let your leg sink down.",
    "Lower back lifts off the floor" to "Press your lower back into the floor.",
    "Back leaves the pad" to "Keep your back against the pad.",
    "Back leaves the wall" to "Keep your whole back against the wall.",
    "Back stays straight" to "Roll down slowly, one part of your back at a time.",
    "Back stays flat" to "Curl your ribs towards your hips.",
    "Back moves only a little" to "Round and arch your back as far as feels comfortable.",
    "Ribs lift and the back arches" to "Keep your ribs down and your stomach braced.",
    "Hands stop too high" to "Pull your hands down to your upper chest.",
    "Handles stop too high" to "Pull the handles down to your upper chest.",
    "Bar stops too high" to "Pull the bar down to your upper chest.",
    "Hands drop from the face" to "Bring your hands back to your chin after each punch.",
    "Hanging on the straps" to "Use the straps for balance and push with your legs.",
    "Hanging on the handles" to "Hold the handles lightly and stand tall.",
    "Movement is too small" to "Make the movement bigger, as far as feels comfortable.",
    "Trunk twists" to "Keep your chest facing forward.",
    "Trunk gives way to the pull" to "Brace your stomach and don't let the cable turn you.",
    "Stopping too early" to "Lower as far as you can before you catch yourself.",
    "Toes lift only half of the way" to "Pull your toes up as high as you can.",
    "Feet move only half of the way" to "Move your feet through the full range.",
    "Feet stay too far out" to "Pull your heels all the way in.",
    "Bending forward as well" to "Bend only to the side.",
    "Eyes leave the weight" to "Keep looking at the weight.",
    "Sitting too high" to "Slide down until your thighs are level with the floor.",
)
