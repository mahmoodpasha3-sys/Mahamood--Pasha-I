# Mahmood Pasha AI

## Android app

The Android app is a personal chat assistant with a small local response mode
and optional OpenAI-powered chat. Build a debug APK with Java 17+, Android SDK
platform 35, and Gradle 8.9:

```sh
gradle assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Tap **API
key** in the app to enable OpenAI responses. The key is kept in memory only for
the current app session; it is not saved to disk. Without a key, local mode
continues to work.

## Personal AI Assistant (TypeScript)

`assistant.ts` is a standalone command-line assistant. It uses a small local
rule-based responder by default. To enable OpenAI responses, set
`OPENAI_API_KEY` in your environment; optionally set `OPENAI_MODEL` to choose
another chat-completions model. The API key is read from the environment and is
not stored in the source.

Run it with Node.js 22.6 or newer:

```sh
node --experimental-strip-types assistant.ts
```

Use `/clear` to reset the in-memory conversation or `/exit` to quit. The
assistant keeps only the most recent 20 messages in memory.

The repository also contains `MahamoodPasha Ai tooles`, a standalone HTML
directory of external AI tools.
