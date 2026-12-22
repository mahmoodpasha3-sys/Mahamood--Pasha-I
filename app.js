const dialog = document.querySelector("#tool-dialog");
const dialogTitle = document.querySelector("#dialog-title");
const dialogKicker = document.querySelector("#dialog-kicker");
const dialogContent = document.querySelector("#dialog-content");
const messages = document.querySelector("#messages");
const chatInput = document.querySelector("#chat-input");
const chatCount = document.querySelector("#chat-count");

const moduleCopy = {
  command: ["SYSTEM OVERVIEW", "Command Center", "<p>The command center is active. System status is ready and your chat workspace is available locally.</p>"],
  developer: ["DEVELOPER MODULE", "Developer Tools", "<p>Paste JSON into the code lab or use the AI chat to format, explain, and debug it.</p>"],
  code: ["CODE WORKSPACE", "Code Lab", "<p>This space is ready for code prompts. Ask the assistant to write, review, or explain code.</p>"],
  security: ["PRIVACY MODULE", "Security Center", "<p>API keys are stored only in this browser. No key is included in the app source.</p>"],
  about: ["APP INFORMATION", "About", "<p><strong>Mahmood Pasha AI Command Center</strong><br>Personal AI workspace for commands, chat, code, and tools.</p>"],
  assistant: ["QUICK ASSISTANCE", "AI Assistant", "<p>Open the AI chat and describe a task. You can ask for code, summaries, explanations, or system guidance.</p>"]
};

function openModule(view) {
  if (view === "chat") {
    document.querySelector("#chat-panel").scrollIntoView({ behavior: "smooth" });
    chatInput.focus();
    return;
  }
  if (view === "settings") {
    showSettings();
    return;
  }
  const [kicker, title, content] = moduleCopy[view] || ["SYSTEM MODULE", "Module", "<p>Module ready.</p>"];
  dialogKicker.textContent = kicker;
  dialogTitle.textContent = title;
  dialogContent.innerHTML = content;
  dialog.showModal();
}

function showSettings() {
  const savedKey = localStorage.getItem("gemini-api-key") || "";
  dialogKicker.textContent = "CONFIGURATION";
  dialogTitle.textContent = "Settings";
  dialogContent.innerHTML = `
    <label class="settings-field">
      Gemini API Key
      <input id="api-key" type="password" value="${savedKey.replaceAll('"', "&quot;")}" placeholder="Enter API key">
    </label>
    <button class="settings-save" id="settings-save">SAVE CONFIGURATION</button>
  `;
  dialog.showModal();
  document.querySelector("#settings-save").addEventListener("click", () => {
    const key = document.querySelector("#api-key").value.trim();
    if (key) localStorage.setItem("gemini-api-key", key);
    else localStorage.removeItem("gemini-api-key");
    document.querySelector("#engine-status").innerHTML = key ? "GEMINI<br>READY" : "GEMINI<br>API";
    dialog.close();
  });
}

document.querySelectorAll(".menu-card").forEach(card => {
  card.addEventListener("click", () => {
    document.querySelectorAll(".menu-card").forEach(item => item.classList.remove("active"));
    card.classList.add("active");
    openModule(card.dataset.view);
  });
});

document.querySelector("#dialog-close").addEventListener("click", () => dialog.close());

document.querySelector("#chat-form").addEventListener("submit", async event => {
  event.preventDefault();
  const text = chatInput.value.trim();
  if (!text) return;
  chatInput.value = "";
  appendMessage(text, "user");
  const key = localStorage.getItem("gemini-api-key");
  if (!key) {
    appendMessage("Add a Gemini API key in Settings to enable live AI replies.", "bot");
    return;
  }
  appendMessage("Thinking…", "bot");
  try {
    const response = await fetch(`https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=${encodeURIComponent(key)}`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ contents: [{ parts: [{ text }] }] })
    });
    const data = await response.json();
    const reply = data?.candidates?.[0]?.content?.parts?.[0]?.text;
    const thinking = messages.querySelector(".message.bot:last-child");
    if (thinking?.textContent === "Thinking…") thinking.remove();
    appendMessage(reply || "The AI service returned no response. Check the API key and try again.", "bot");
  } catch (error) {
    const thinking = messages.querySelector(".message.bot:last-child");
    if (thinking?.textContent === "Thinking…") thinking.remove();
    appendMessage("Unable to reach Gemini. Check your connection and API key.", "bot");
  }
});

function appendMessage(text, role) {
  const element = document.createElement("div");
  element.className = `message ${role}`;
  element.textContent = text;
  messages.appendChild(element);
  if (role === "user") chatCount.textContent = String(Number(chatCount.textContent) + 1);
  element.scrollIntoView({ behavior: "smooth", block: "nearest" });
}

document.querySelector("#mic-button").addEventListener("click", () => {
  const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
  if (!SpeechRecognition) {
    appendMessage("Voice input is not supported by this browser.", "bot");
    return;
  }
  const recognition = new SpeechRecognition();
  recognition.lang = "en-US";
  recognition.onresult = event => {
    chatInput.value = event.results[0][0].transcript;
  };
  recognition.start();
});

let deferredPrompt;
window.addEventListener("beforeinstallprompt", event => {
  event.preventDefault();
  deferredPrompt = event;
  document.querySelector("#install-button").hidden = false;
});

document.querySelector("#install-button").addEventListener("click", async () => {
  if (!deferredPrompt) return;
  deferredPrompt.prompt();
  await deferredPrompt.userChoice;
  deferredPrompt = null;
  document.querySelector("#install-button").hidden = true;
});

window.addEventListener("appinstalled", () => {
  document.querySelector("#install-button").hidden = true;
});

if (localStorage.getItem("gemini-api-key")) {
  document.querySelector("#engine-status").innerHTML = "GEMINI<br>READY";
}

if ("serviceWorker" in navigator) {
  window.addEventListener("load", () => navigator.serviceWorker.register("./sw.js"));
}
