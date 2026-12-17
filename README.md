# Mahamood--Pasha-I
MahamoodPasha Ai-Tooles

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
