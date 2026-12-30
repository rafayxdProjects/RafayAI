# RafayAI

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0-blue.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material3-purple.svg)](https://developer.android.com/jetpack/compose)
[![License](https://img.shields.io/badge/License-Apache%202.0-orange.svg)](https://www.apache.org/licenses/LICENSE-2.0)

Android chat app where you bring your own API key. Works with any OpenAI-compatible endpoint (for example freeLLMAPI).

## Features

- Chat with any OpenAI-compatible AI endpoint.
- Bring your own API key, base URL and model.
- Streaming responses.
- Settings for system prompt, base URL, API key and model.
- Built with Kotlin and Jetpack Compose (min SDK 26).

## Download

Grab the latest build from the [Releases page](https://github.com/rafayxdProjects/RafayAI/releases).

## Build

1. Open this folder in Android Studio.
2. Run on a device or emulator (min SDK 26).

## Use

1. Open Settings (gear icon).
2. Enter Base URL, API Key and Model.
3. Chat.

## Notes

- The Gradle wrapper jar is not committed; Android Studio regenerates it, or run `gradle wrapper`.
