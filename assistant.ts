import { createInterface } from "node:readline/promises";
import { stdin, stdout } from "node:process";

type Role = "system" | "user" | "assistant";

interface Message {
  role: Role;
  content: string;
}

interface ChatCompletionResponse {
  choices?: Array<{
    message?: {
      content?: unknown;
    };
  }>;
  error?: {
    message?: unknown;
  };
}

const MODEL = process.env.OPENAI_MODEL ?? "gpt-4o-mini";
const MAX_HISTORY = 20;
const SYSTEM_PROMPT =
  "You are a helpful personal assistant. Be clear, friendly, and concise.";

async function askOpenAI(messages: Message[]): Promise<string> {
  const apiKey = process.env.OPENAI_API_KEY;
  if (!apiKey) {
    throw new Error("OPENAI_API_KEY is not set.");
  }

  const response = await fetch("https://api.openai.com/v1/chat/completions", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${apiKey}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ model: MODEL, messages }),
    signal: AbortSignal.timeout(30_000),
  });

  const body: unknown = await response.json();
  if (!response.ok) {
    const errorMessage =
      isChatCompletionResponse(body) && typeof body.error?.message === "string"
        ? body.error.message
        : `OpenAI request failed with HTTP ${response.status}.`;
    throw new Error(errorMessage);
  }

  if (
    !isChatCompletionResponse(body) ||
    typeof body.choices?.[0]?.message?.content !== "string"
  ) {
    throw new Error("OpenAI returned an unexpected response.");
  }

  return body.choices[0].message.content;
}

function isChatCompletionResponse(
  value: unknown,
): value is ChatCompletionResponse {
  return typeof value === "object" && value !== null;
}

function answerLocally(input: string): string {
  const message = input.toLowerCase();
  if (/\b(hello|hi|hey)\b/.test(message)) {
    return "Hello! How can I help?";
  }
  if (message.includes("what is ai")) {
    return "AI (Artificial Intelligence) is the ability of machines to perform tasks that typically require human intelligence.";
  }
  if (message.includes("pomodoro")) {
    return "The Pomodoro Technique uses focused 25-minute work sessions followed by 5-minute breaks.";
  }
  return "I’m running in local mode. Set OPENAI_API_KEY to enable OpenAI-powered responses.";
}

async function main(): Promise<void> {
  const readline = createInterface({ input: stdin, output: stdout });
  const history: Message[] = [];
  const useOpenAI = Boolean(process.env.OPENAI_API_KEY);

  console.log(
    `Personal AI Assistant (${useOpenAI ? `OpenAI: ${MODEL}` : "local mode"})`,
  );
  console.log("Type /clear to reset conversation or /exit to quit.\n");

  try {
    while (true) {
      const input = (await readline.question("You: ")).trim();
      if (!input) continue;
      if (input === "/exit") break;
      if (input === "/clear") {
        history.length = 0;
        console.log("Conversation cleared.\n");
        continue;
      }

      try {
        const messages: Message[] = [
          { role: "system", content: SYSTEM_PROMPT },
          ...history,
          { role: "user", content: input },
        ];
        const answer = useOpenAI
          ? await askOpenAI(messages)
          : answerLocally(input);

        history.push(
          { role: "user", content: input },
          { role: "assistant", content: answer },
        );
        if (history.length > MAX_HISTORY) {
          history.splice(0, history.length - MAX_HISTORY);
        }
        console.log(`Assistant: ${answer}\n`);
      } catch (error) {
        const message =
          error instanceof Error ? error.message : "An unexpected error occurred.";
        console.error(`Assistant error: ${message}\n`);
      }
    }
  } finally {
    readline.close();
  }
}

main().catch((error: unknown) => {
  const message =
    error instanceof Error ? error.message : "An unexpected error occurred.";
  console.error(`Unable to start assistant: ${message}`);
  process.exitCode = 1;
});
