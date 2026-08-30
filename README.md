# Auren
Auren (Jetpack Compose) that brings your local music and video discovery together, with per-app control over where audio plays speaker, Bluetooth, or headphones.

It's an Android app built with Jetpack Compose that brings together your local music player and content discovery (YouTube-style) in one place — with the option to choose, per app/session, where the sound is sent. This repository currently contains the app's interface (UI); the audio layer and integration with external sources are planned for the next phases.

#Project configuration
Post the .ttf files for the Inter font here, downloaded from:
https://fonts.google.com/specimen/Inter

You need at least these 3 weights (lowercase filenames,
no spaces — Android rule for res/font):

inter_regular.ttf (weight 400)
inter_medium.ttf (weight 500)
inter_semibold.ttf (weight 600)

After copying them to this folder (res/font/), Type.kt is already
ready to reference them via the local FontFamily — you don't need any further configuration, nor internet at runtime.
