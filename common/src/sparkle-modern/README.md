# Optional NPC model providers

The main source set targets the classic GeckoLib ABI used by Fox Model Loader and older Sparkle releases.
Sparkle 2.5.0-b1 uses a different HostAnimatable ABI. Its backend lives in this source tree and is compiled
separately for Fabric and NeoForge by pak/core/gradle/npc-model-providers.gradle.

ReverieDreamsCompats detects HostAnimatable only on the client and loads the matching picker/backend.
The main client mixins call NPCModelRendering, which references no provider classes. A failed or absent
provider leaves the vanilla NPC renderer available. Install one model provider at a time: Fox and Sparkle
share Java package names.

Both backends use the existing NPCModelSelection and NPCAnimationActions packets, ownership/range checks,
entity UUID checks, and persistent NPC model/action state. Modern model selection currently accepts local
YSM/Blockbench models with an animation bundle; cloud/peer models and glTF are not NPC transport features.

Compile checks:
    gradlew :fabric:compileSparkleModernJava :neoforge:compileSparkleModernJava

These tasks also compile the classic backend and Common sources. The modern provider and its nested
libraries are compile-only inputs; they are not bundled into ReverieDreams. Jar tasks include the modern
backend classes, and the development configurations register both source sets.

HostControllerSlot tick override is a playback speed, not a seek. NPCActionClock now supplies the
server-authoritative elapsed seconds at the core sample expression, after clip selection/reset.
Its animation-evaluation scope and player.cap check isolate it from players, movement, Fox and other NPCs.
New observers, model reloads and fractional ticks sample the current pose immediately; past timeline
events are skipped while future events continue normally. Constant-delay loops seek arithmetically
rather than replaying elapsed cycles, including literal delays stored as Molang strings. Clock scopes,
submit context and matrix pushes are restored.

Regression command (run from the repository root after compiling/extracting the providers):
    .\common\src\sparkle-modern-test\test.ps1
It runs the production callback against both published spm-core binaries through an isolated test agent
at the same Math.max expression targeted by the production mixin. Tests cover actual poses, timeline
variables, loop/hold/once/delay behaviour, reloads, fractional time and isolation. This is a core-level
integration regression; it does not claim a Minecraft client or Mixin bootstrap runtime test.
Temporary agent/classes are removed in finally; logs remain only in the ignored task workspace.

Published targets for this update: Minecraft 26.1.2, Fox Revival 2.2.0 and Sparkle Morpher 2.5.0-b1.
Compile/ABI checks do not substitute for a native client or multiplayer runtime test.
