# MoodTunes

MoodTunes is a local, offline emotion-based Android audio player that detects a user's facial expressions to play songs.

## Features
- Uses the device's front camera for capturing live frames.
- Allows users to import their own audio files and play it generally.
- Detect the user's facial expression and map songs based on the results.
- Allow the user to create their own playlists and local profile.
- Show emotion records about songs and emotions which were highly active for 7 days, 4 weeks and 6 months.

## Tech Stack
- Langauegs : Java and Kotlin (App logic and dependencies), XML (UI and manifests).
- Camera : CameraX.
- Face detection : Google ML Kit face detection modules.
- Emotion detection : TensorFlow Lite model powered with FER+ dataset.
- Audio feedback : ExoPlayer.
- Data storage : Room DB, SQLite database.

## How to run
- Locate to "app/release".
- Search for "app-release.apk".
- Download the APK file in your Android device.
- Run the installation process, scan for security if asked, and run the application.

## Author
Tanmay Dhulekar
