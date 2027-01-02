# Asanagi test-only source clips

These eight 7x8x7 NBT clips copy block states directly from the existing player-authored sacred_asanagi_mountain.nbt. They belong only to the GameTest classpath, outside assets/ and data/, and are not game structure outputs. Center in every clip: (3,3,3). Source SHA-256: edbc7142bbadfa1069adf25943ef9843fc50ea0e5076d7e4f91a1e710a05d422.

Source centers: nareko (113,14,96), yuiman (103,14,103), ariya (128,14,107), nina (81,17,110), surface (10,122,104), cavern (112,14,100), surface-chest (12,122,104), cavern-chest (115,15,100). Omitted exterior cells stay omitted; a test clears its own empty fixture before copying. Collision and passage tests do not claim natural-map arrival or whole-building reachability. Tests verify the full production source hash before using these samples.

Regenerate from the original source after an intentional template change, retaining palette properties and explicit air. Never alter a clip to make a test pass. No block entities/loot/entity behavior is copied; the passage only uses the original chest block states, without rewards.
