package com.example.ui.components

import com.example.data.model.AnimalHotspot
import com.example.data.model.LocomotionGait
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Exact frame-by-frame actor placement & expression computed for every animal sprite on screen.
 * Shared identically by the sprite renderer and LivingAnimalEffects (shadows, dust, splashes,
 * speed lines, sound waves, notes) so every visual effect stays pixel-locked to the moving actor.
 */
data class ActorPose(
    val centerX: Float,           // Normalized spread X (0f..1f)
    val bottomY: Float,           // Normalized spread Y of feet baseline (0f..1f)
    val liftAmount: Float,        // 0f on ground .. 1f high airborne (scales/fades shadow)
    val scaleX: Float,            // -1f..1f (smoothly flips through 0f when turning around!)
    val scaleMag: Float = 1f,     // Gentle pop/squash-stretch magnification
    val squashX: Float = 1f,
    val squashY: Float = 1f,
    val rotationDeg: Float = 0f,  // Playful body pitch/bank/waddle angle
    val frameIndex: Int = 0,      // 0..3 index into AnimalSpriteCycle.frames
    val movingDir: Float = 1f,    // +1f moving right, -1f moving left (for dust/speed trails)
    val stepBeat: Float = 0f,     // 0f..1f pulse at footfalls/landings
    val speedIntensity: Float = 0f,
    val isCallingMouth: Boolean = false
)

fun computeRestPose(hs: AnimalHotspot): ActorPose = ActorPose(
    centerX = hs.anchorCenterX,
    bottomY = hs.anchorBottomY,
    liftAmount = 0f,
    scaleX = hs.facingDir,
    frameIndex = 0,
    movingDir = hs.facingDir
)

fun computeActorPose(
    hs: AnimalHotspot,
    progress: Float,          // 0f..1f across the ~3.8s performance
    isPlayingAudio: Boolean,
    mouthAmplitude: Float
): ActorPose {
    val t = progress.coerceIn(0f, 1f)
    if (t <= 0f || t >= 1f) return computeRestPose(hs)

    val dir = hs.facingDir
    val safeTargetX = (hs.anchorCenterX + dir * hs.travelRangeX).coerceIn(0.09f, 0.91f)
    val travelDist = safeTargetX - hs.anchorCenterX

    // 5-phase performance:
    //  0.00..0.40 -> Outbound locomotion (walk/run/hop/fly/slither)
    //  0.40..0.58 -> Expressive stop & call (Frame 3: squinting happy eyes + wide open mouth!)
    //  0.58..0.64 -> Smooth turn-around flip (scaleX passes through 0f!)
    //  0.64..0.93 -> Return locomotion facing FORWARD back home!
    //  0.93..1.00 -> Turn back to resting facing & settle on Frame 0!
    val outboundEnd = 0.40f
    val callEnd = 0.58f
    val turn1End = 0.64f
    val returnEnd = 0.93f

    val isOutbound = t < outboundEnd
    val isCalling = t in outboundEnd..callEnd
    val isTurningOut = t in callEnd..turn1End
    val isReturning = t in turn1End..returnEnd
    val isTurningBack = t > returnEnd

    val phaseT = when {
        isOutbound -> t / outboundEnd
        isCalling -> (t - outboundEnd) / (callEnd - outboundEnd)
        isTurningOut -> (t - callEnd) / (turn1End - callEnd)
        isReturning -> (t - turn1End) / (returnEnd - turn1End)
        else -> (t - returnEnd) / (1f - returnEnd)
    }.coerceIn(0f, 1f)

    // Ease-in-out horizontal path
    val pathFrac = when {
        isOutbound -> smoothEase(phaseT)
        isCalling || isTurningOut -> 1f
        isReturning -> 1f - smoothEase(phaseT)
        else -> 0f
    }
    val curX = hs.anchorCenterX + travelDist * pathFrac

    // Smooth turn-around horizontal scaleX flip
    val curScaleX = when {
        isOutbound || isCalling -> dir
        isTurningOut -> dir * cos(phaseT * PI.toFloat())
        isReturning -> -dir
        else -> -dir * cos(phaseT * PI.toFloat())
    }
    val movingDir = if (isReturning) -dir else dir
    val isMoving = isOutbound || isReturning

    // Cycle rate tailored to real animal gait speed
    val gaitSpeed = when (hs.gait) {
        LocomotionGait.FLY_ARC -> 7.5f
        LocomotionGait.GALLOP -> 6.2f
        LocomotionGait.BOUNDING_RUN -> 5.8f
        LocomotionGait.SCUTTLE_FLUTTER -> 6.0f
        LocomotionGait.PRANCE_RUN -> 5.0f
        LocomotionGait.PROWL_RUN -> 4.6f
        LocomotionGait.TROTTING_SKIP -> 5.0f
        LocomotionGait.WADDLE_WALK -> 4.6f
        LocomotionGait.BIG_HOP -> 2.0f
        LocomotionGait.SLITHER_GLIDE -> 4.2f
        LocomotionGait.BRANCH_SWING -> 4.4f
        LocomotionGait.STOMP_MARCH -> 3.4f
        LocomotionGait.WALL_SCURRY -> 5.6f
        LocomotionGait.HEAVY_WALK, LocomotionGait.LUMBER_WALK, LocomotionGait.LONG_STRIDE_WALK -> 3.4f
    }

    val cycleT = (phaseT * gaitSpeed)
    val cycleFrac = cycleT % 1f

    var curY = hs.anchorBottomY
    var lift = 0f
    var rot = 0f
    var sx = 1f
    var sy = 1f
    var scaleMag = 1f
    var stepBeat = 0f
    var speed = 0f
    var frame = 0

    when {
        isCalling -> {
            // Frame 3: happy squinting blinking eyes & wide-open painted mouth!
            frame = 3
            val talkPulse = (mouthAmplitude * 0.65f + abs(sin(phaseT * 2f * PI.toFloat())) * 0.35f)
            scaleMag = 1.05f + talkPulse * 0.045f
            curY = hs.anchorBottomY - talkPulse * 0.020f
            lift = (talkPulse * 0.22f).coerceIn(0f, 1f)
            if (hs.gait == LocomotionGait.FLY_ARC) {
                curY = hs.anchorBottomY + hs.travelArcY * 0.85f - sin(phaseT * 4f * PI.toFloat()) * 0.015f
                lift = 0.88f
            } else if (hs.gait == LocomotionGait.BRANCH_SWING) {
                curY = hs.anchorBottomY + hs.travelArcY * 0.45f
                lift = 0.45f
            }
        }

        isTurningOut || isTurningBack -> {
            frame = 0
            // Cute tiny hop as the animal turns around!
            val turnHop = sin(phaseT * PI.toFloat())
            curY = hs.anchorBottomY - turnHop * (if (hs.gait == LocomotionGait.FLY_ARC) 0.02f else 0.028f)
            if (hs.gait == LocomotionGait.FLY_ARC && isTurningOut) {
                curY = hs.anchorBottomY + hs.travelArcY * 0.85f
                frame = 1
                lift = 0.85f
            } else {
                lift = turnHop * 0.28f
            }
        }

        isMoving -> {
            when (hs.gait) {
                LocomotionGait.BIG_HOP -> {
                    // Authentic 2-stage crouch -> leap -> descend -> land cycle per journey!
                    val arc = sin(phaseT * PI.toFloat())
                    val hopY = hs.travelArcY * arc
                    curY = hs.anchorBottomY + hopY
                    lift = arc.coerceIn(0f, 1f)
                    speed = arc * 0.85f
                    when {
                        phaseT < 0.14f -> {
                            frame = 0 // Crouch ready
                            sx = 1.09f; sy = 0.90f
                        }
                        phaseT < 0.56f -> {
                            frame = 1 // Full stretched mid-air leap!
                            sx = 1.06f; sy = 0.98f
                            rot = movingDir * -10f * cos((phaseT - 0.14f) / 0.42f * (PI / 2f)).toFloat()
                        }
                        phaseT < 0.88f -> {
                            frame = 2 // Front paws reaching to land!
                            rot = movingDir * 9f
                        }
                        else -> {
                            frame = 0 // Land & squash!
                            sx = 1.09f; sy = 0.91f
                            stepBeat = 1f
                        }
                    }
                }

                LocomotionGait.FLY_ARC -> {
                    // Soars high across the sky flapping wings up/down (Frames 1 & 2)!
                    val arc = sin(phaseT * PI.toFloat())
                    val flapLift = sin(cycleT * 2f * PI.toFloat()) * 0.018f
                    curY = hs.anchorBottomY + hs.travelArcY * (0.28f + 0.72f * arc) + flapLift
                    lift = (0.35f + 0.65f * arc).coerceIn(0f, 1f)
                    frame = if (cycleFrac < 0.5f) 1 else 2
                    rot = movingDir * cos(phaseT * PI.toFloat()) * -10f
                    speed = 0.95f
                }

                LocomotionGait.SLITHER_GLIDE -> {
                    // Smoothly uncoils from Frame 0 into gliding undulating S-waves (1 <-> 2)!
                    frame = when {
                        phaseT < 0.12f || phaseT > 0.92f -> 0
                        cycleFrac < 0.5f -> 1
                        else -> 2
                    }
                    curY = hs.anchorBottomY - abs(sin(cycleT * PI.toFloat())) * 0.008f
                    lift = 0.05f
                    speed = 0.35f
                }

                LocomotionGait.WALL_SCURRY -> {
                    // Quick scurrying wall/beam walk alternating sticky-toe stride frames (0 -> 1 -> 2)!
                    frame = when {
                        cycleFrac < 0.30f -> 0
                        cycleFrac < 0.65f -> 1
                        else -> 2
                    }
                    val wiggle = sin(cycleT * 2f * PI.toFloat())
                    curY = hs.anchorBottomY - abs(sin(cycleT * PI.toFloat())) * 0.012f
                    lift = 0.08f
                    rot = wiggle * 4.5f
                    speed = 0.42f
                }

                LocomotionGait.BRANCH_SWING -> {
                    // Playful swinging jump arcs across the jungle branch!
                    val arc = abs(sin(phaseT * 2f * PI.toFloat()))
                    curY = hs.anchorBottomY + hs.travelArcY * arc
                    lift = arc * 0.85f
                    frame = when {
                        cycleFrac < 0.30f -> 0
                        cycleFrac < 0.66f -> 1
                        else -> 2
                    }
                    rot = movingDir * sin(phaseT * 2f * PI.toFloat()) * 14f
                    speed = 0.65f
                }

                LocomotionGait.GALLOP, LocomotionGait.BOUNDING_RUN, LocomotionGait.PRANCE_RUN, LocomotionGait.PROWL_RUN -> {
                    // Fast authentic 3-frame stride cycle with airborne suspension + rocking pitch!
                    frame = when {
                        cycleFrac < 0.30f -> 0
                        cycleFrac < 0.66f -> 1 // Extended leap!
                        else -> 2 // Gathering legs!
                    }
                    val bounce = abs(sin(cycleT * PI.toFloat()))
                    val isAir = frame == 1
                    curY = hs.anchorBottomY + (hs.travelArcY * bounce)
                    lift = (if (isAir) 0.55f else 0.18f) * bounce.coerceAtLeast(0.3f)
                    rot = movingDir * (if (isAir) -6f else 4f)
                    sx = if (isAir) 1.04f else 0.98f
                    sy = if (isAir) 0.97f else 1.02f
                    stepBeat = if (frame == 2) 0.9f else 0.15f
                    speed = 0.92f
                }

                LocomotionGait.WADDLE_WALK -> {
                    // Cute duck side-to-side rolling waddle alternating webbed feet!
                    frame = when {
                        cycleFrac < 0.36f -> 0
                        cycleFrac < 0.56f -> 1
                        cycleFrac < 0.86f -> 2
                        else -> 1
                    }
                    val sway = sin(cycleT * PI.toFloat())
                    curY = hs.anchorBottomY - abs(sway) * 0.016f
                    lift = abs(sway) * 0.25f
                    rot = sway * 9f
                    stepBeat = abs(cos(cycleT * PI.toFloat()))
                    speed = 0.25f
                }

                LocomotionGait.SCUTTLE_FLUTTER -> {
                    // Brisk chicken run + fluttering wing-jump!
                    val arc = sin(phaseT * PI.toFloat())
                    frame = when {
                        cycleFrac < 0.30f -> 0
                        cycleFrac < 0.64f -> 1 // Wings spread hopping!
                        else -> 2
                    }
                    curY = hs.anchorBottomY + hs.travelArcY * abs(sin(cycleT * PI.toFloat())) * (0.4f + 0.6f * arc)
                    lift = (if (frame == 1) 0.65f else 0.18f)
                    rot = movingDir * (if (frame == 1) -5f else 3f)
                    stepBeat = if (frame != 1) 0.8f else 0.1f
                    speed = 0.6f
                }

                else -> {
                    // HEAVY_WALK, TROTTING_SKIP, LONG_STRIDE_WALK, LUMBER_WALK, STOMP_MARCH
                    frame = when {
                        cycleFrac < 0.34f -> 0
                        cycleFrac < 0.66f -> 1
                        else -> 2
                    }
                    val stepArc = abs(sin(cycleT * PI.toFloat()))
                    val isHeavy = hs.gait == LocomotionGait.HEAVY_WALK || hs.gait == LocomotionGait.STOMP_MARCH
                    val hopH = if (hs.travelArcY < 0f) abs(hs.travelArcY) else if (isHeavy) 0.016f else 0.025f
                    curY = hs.anchorBottomY - stepArc * hopH
                    lift = stepArc * (if (isHeavy) 0.22f else 0.38f)
                    rot = movingDir * sin(cycleT * PI.toFloat()) * (if (isHeavy) 2.5f else 5.5f)
                    stepBeat = (1f - stepArc).coerceAtLeast(0f)
                    speed = if (hs.gait == LocomotionGait.TROTTING_SKIP) 0.45f else 0.20f
                }
            }
        }
    }

    // Live speech/sound override: pop to Frame 3 whenever speaking loudly at end or during call
    val useCallingFrame = isCalling || (isPlayingAudio && mouthAmplitude > 0.32f && !isTurningOut && !isTurningBack && isTurningBack.not() && t > 0.36f && t < 0.66f)
    if (useCallingFrame) {
        frame = 3
    }

    return ActorPose(
        centerX = curX.coerceIn(0.06f, 0.94f),
        bottomY = curY.coerceIn(0.12f, 0.98f),
        liftAmount = lift.coerceIn(0f, 1f),
        scaleX = curScaleX,
        scaleMag = scaleMag,
        squashX = sx,
        squashY = sy,
        rotationDeg = rot,
        frameIndex = frame.coerceIn(0, 3),
        movingDir = movingDir,
        stepBeat = stepBeat,
        speedIntensity = speed,
        isCallingMouth = frame == 3
    )
}

private fun smoothEase(u: Float): Float {
    val c = u.coerceIn(0f, 1f)
    return (0.5f - 0.5f * cos(c * PI.toFloat()))
}
