package com.mahmoodpasha.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Build;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String MODEL = "gpt-4o-mini";
    private static final int MAX_HISTORY = 20;
    private static final String SYSTEM_PROMPT =
            "You are a helpful personal assistant. Be clear, friendly, and concise.";
    private static final int PURPLE = Color.rgb(81, 69, 184);
    private static final int INK = Color.rgb(36, 36, 90);

    private final ArrayList<Message> history = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LinearLayout messages;
    private ScrollView scrollView;
    private EditText composer;
    private Button sendButton;
    private Button settingsButton;
    private Button clearButton;
    private TextView modeLabel;
    private String apiKey = "";
    private boolean isSending;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(INK);
        getWindow().setNavigationBarColor(INK);
        setContentView(createLayout());
        addMessage("Assistant", "Hello! I’m your personal AI assistant. Ask me anything.");
    }

    private LinearLayout createLayout() {
        final LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(241, 243, 250));

        final LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(20), dp(16), dp(12), dp(16));
        header.setBackgroundColor(INK);

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView title = new TextView(this);
        title.setText("Mahmood Pasha AI");
        title.setTextColor(Color.WHITE);
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        titles.addView(title);
        modeLabel = new TextView(this);
        modeLabel.setTextColor(Color.rgb(218, 216, 255));
        modeLabel.setTextSize(12);
        updateModeLabel();
        titles.addView(modeLabel);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));

        clearButton = new Button(this);
        clearButton.setText("Clear");
        clearButton.setTextColor(Color.WHITE);
        clearButton.setAllCaps(false);
        clearButton.setBackground(tintedBackground(Color.rgb(70, 66, 133), 10));
        clearButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                clearConversation();
            }
        });
        header.addView(clearButton);

        settingsButton = new Button(this);
        settingsButton.setText("API key");
        settingsButton.setTextColor(Color.WHITE);
        settingsButton.setAllCaps(false);
        settingsButton.setBackground(tintedBackground(Color.rgb(70, 66, 133), 10));
        settingsButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                showApiKeyDialog();
            }
        });
        header.addView(settingsButton);
        root.addView(header);

        scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        messages = new LinearLayout(this);
        messages.setOrientation(LinearLayout.VERTICAL);
        messages.setPadding(dp(16), dp(18), dp(16), dp(18));
        scrollView.addView(messages);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));

        final LinearLayout inputArea = new LinearLayout(this);
        inputArea.setGravity(Gravity.CENTER_VERTICAL);
        inputArea.setPadding(dp(12), dp(10), dp(12), dp(10));
        inputArea.setBackgroundColor(INK);

        composer = new EditText(this);
        composer.setHint("Message your assistant");
        composer.setTextColor(INK);
        composer.setHintTextColor(Color.GRAY);
        composer.setTextSize(16);
        composer.setSingleLine(false);
        composer.setMaxLines(4);
        composer.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        composer.setImeOptions(EditorInfo.IME_ACTION_SEND);
        composer.setPadding(dp(12), dp(8), dp(12), dp(8));
        composer.setBackground(tintedBackground(Color.WHITE, 10));
        inputArea.addView(composer, new LinearLayout.LayoutParams(0, -2, 1));

        sendButton = new Button(this);
        sendButton.setText("Send");
        sendButton.setTextColor(Color.WHITE);
        sendButton.setAllCaps(false);
        sendButton.setBackground(tintedBackground(PURPLE, 10));
        sendButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                sendMessage();
            }
        });
        inputArea.addView(sendButton);
        composer.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView view, int actionId,
                    android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendMessage();
                    return true;
                }
                return false;
            }
        });
        root.addView(inputArea);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                int topInset = Build.VERSION.SDK_INT >= 35
                        ? insets.getSystemWindowInsetTop()
                        : 0;
                int bottomInset = Build.VERSION.SDK_INT >= 35
                        ? insets.getSystemWindowInsetBottom()
                        : 0;
                header.setPadding(dp(20), dp(16) + topInset, dp(12), dp(16));
                inputArea.setPadding(dp(12), dp(10), dp(12), dp(10) + bottomInset);
                return insets;
            }
        });
        return root;
    }

    private void showApiKeyDialog() {
        final EditText input = new EditText(this);
        input.setHint("OpenAI API key");
        input.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setSingleLine(true);
        input.setText(apiKey);
        input.setPadding(dp(20), dp(12), dp(20), dp(12));

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("OpenAI connection")
                .setMessage("Your key is used only in memory for this app session.")
                .setView(input)
                .setPositiveButton("Save key", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        apiKey = input.getText().toString().trim();
                        updateModeLabel();
                    }
                })
                .setNeutralButton("Use local mode", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        apiKey = "";
                        updateModeLabel();
                    }
                })
                .setNegativeButton("Cancel", null)
                .create();
        dialog.show();
    }

    private void clearConversation() {
        if (isSending) return;
        history.clear();
        messages.removeAllViews();
        addMessage("Assistant", "Hello! I’m your personal AI assistant. Ask me anything.");
    }

    private void updateModeLabel() {
        if (modeLabel != null) {
            modeLabel.setText(apiKey.isEmpty()
                    ? "Local mode · add an API key for AI responses"
                    : "OpenAI · " + MODEL);
        }
    }

    private void sendMessage() {
        final String text = composer.getText().toString().trim();
        if (text.isEmpty()) return;

        composer.setText("");
        ((InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(composer.getWindowToken(), 0);
        addMessage("You", text);
        isSending = true;
        composer.setEnabled(false);
        sendButton.setEnabled(false);
        clearButton.setEnabled(false);
        settingsButton.setEnabled(false);
        final String requestApiKey = apiKey;

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    final String answer = requestApiKey.isEmpty()
                            ? answerLocally(text)
                            : askOpenAI(text, requestApiKey);
                    history.add(new Message("user", text));
                    history.add(new Message("assistant", answer));
                    if (history.size() > MAX_HISTORY) {
                        history.subList(0, history.size() - MAX_HISTORY).clear();
                    }
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            addMessage("Assistant", answer);
                        }
                    });
                } catch (Exception exception) {
                    final String error = exception.getMessage() == null
                            ? "An unexpected error occurred."
                            : exception.getMessage();
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            addMessage("Error", error);
                        }
                    });
                } finally {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            isSending = false;
                            composer.setEnabled(true);
                            sendButton.setEnabled(true);
                            clearButton.setEnabled(true);
                            settingsButton.setEnabled(true);
                            composer.requestFocus();
                        }
                    });
                }
            }
        });
    }

    private String answerLocally(String input) {
        String message = input.toLowerCase(Locale.ROOT);
        if (message.matches(".*\\b(hello|hi|hey)\\b.*")) {
            return "Hello! How can I help?";
        }
        if (message.contains("what is ai")) {
            return "AI (Artificial Intelligence) is the ability of machines to perform tasks that typically require human intelligence.";
        }
        if (message.contains("pomodoro")) {
            return "The Pomodoro Technique uses focused 25-minute work sessions followed by 5-minute breaks.";
        }
        return "I’m running in local mode. Add your OpenAI API key to enable AI-powered responses.";
    }

    private String askOpenAI(String input, String requestApiKey) throws Exception {
        HttpURLConnection connection = (HttpURLConnection)
                new URL("https://api.openai.com/v1/chat/completions").openConnection();
        try {
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(15_000);
            connection.setReadTimeout(30_000);
            connection.setDoOutput(true);
            connection.setRequestProperty("Authorization", "Bearer " + requestApiKey);
            connection.setRequestProperty("Content-Type", "application/json");

            JSONArray apiMessages = new JSONArray();
            apiMessages.put(new JSONObject().put("role", "system").put("content", SYSTEM_PROMPT));
            for (Message message : history) {
                apiMessages.put(new JSONObject()
                        .put("role", message.role)
                        .put("content", message.content));
            }
            apiMessages.put(new JSONObject().put("role", "user").put("content", input));
            byte[] request = new JSONObject()
                    .put("model", MODEL)
                    .put("messages", apiMessages)
                    .toString()
                    .getBytes(StandardCharsets.UTF_8);
            try (OutputStream output = connection.getOutputStream()) {
                output.write(request);
            }

            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300
                    ? connection.getInputStream()
                    : connection.getErrorStream();
            String response = readResponse(stream);
            JSONObject body = new JSONObject(response);
            if (status < 200 || status >= 300) {
                JSONObject error = body.optJSONObject("error");
                String message = error == null ? null : error.optString("message", null);
                throw new IllegalStateException(message == null || message.isEmpty()
                        ? "OpenAI request failed with HTTP " + status + "."
                        : message);
            }
            JSONArray choices = body.optJSONArray("choices");
            JSONObject choice = choices == null ? null : choices.optJSONObject(0);
            JSONObject reply = choice == null ? null : choice.optJSONObject("message");
            String content = reply == null ? null : reply.optString("content", null);
            if (content == null || content.isEmpty()) {
                throw new IllegalStateException("OpenAI returned an unexpected response.");
            }
            return content;
        } finally {
            connection.disconnect();
        }
    }

    private String readResponse(InputStream stream) throws Exception {
        if (stream == null) return "";
        StringBuilder response = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) response.append(line);
        }
        return response.toString();
    }

    private void addMessage(String speaker, String text) {
        TextView bubble = new TextView(this);
        bubble.setText(speaker + "\n" + text);
        bubble.setTextSize(15);
        bubble.setTextColor(speaker.equals("You") ? Color.WHITE : INK);
        bubble.setPadding(dp(14), dp(10), dp(14), dp(10));
        bubble.setBackground(tintedBackground(
                speaker.equals("You") ? PURPLE : Color.WHITE, 14));
        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-2, -2);
        params.gravity = speaker.equals("You") ? Gravity.END : Gravity.START;
        params.setMargins(0, 0, 0, dp(12));
        bubble.setMaxWidth(getResources().getDisplayMetrics().widthPixels * 4 / 5);
        messages.addView(bubble, params);
        scrollView.post(new Runnable() {
            @Override
            public void run() {
                scrollView.fullScroll(ScrollView.FOCUS_DOWN);
            }
        });
    }

    private GradientDrawable tintedBackground(int color, int radiusDp) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radiusDp));
        return background;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }

    private static final class Message {
        final String role;
        final String content;

        Message(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
