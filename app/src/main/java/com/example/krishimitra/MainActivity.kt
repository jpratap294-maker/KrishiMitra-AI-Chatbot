package com.example.krishimitra

import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.krishimitra.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var chatAdapter: ChatAdapter
    private val messageHistory = mutableListOf<Message>()

    private val PREFS_NAME      = "krishimitra_prefs"
    private val KEY_API_KEY     = "gemini_api_key"
    private val DEFAULT_API_KEY = "AIzaSyDqEMdrzSA2cGHDdRNvyJN8vVX4ohke2dM"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        if (getSavedApiKey().isEmpty()) saveApiKey(DEFAULT_API_KEY)

        setupRecyclerView()
        showWelcomeMessage()
        setupListeners()
    }

    private fun setupRecyclerView() {
        chatAdapter = ChatAdapter(messageHistory)
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity).also { it.stackFromEnd = true }
            adapter = chatAdapter
        }
    }

    private fun showWelcomeMessage() {
        addBotMessage(
            "Namaskara! 🌱 I am KrishiMitra AI.\n\n" +
            "I'm here to help you learn about Karnataka's organic farming movement.\n\n" +
            "Ask me anything:\n" +
            "🌾 What is organic farming?\n" +
            "📍 Where is it popular in Karnataka?\n" +
            "✅ What are its benefits?\n" +
            "🏛️ What govt schemes support farmers?\n\n" +
            "Let's grow a greener Karnataka together! 🌿"
        )
    }

    private fun setupListeners() {
        binding.btnSend.setOnClickListener { sendMessage() }

        binding.btnClearChat.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Clear Chat")
                .setMessage("Clear the conversation?")
                .setPositiveButton("Clear") { _, _ ->
                    chatAdapter.clearMessages()
                    messageHistory.clear()
                    showWelcomeMessage()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnApiKey.setOnClickListener { showApiKeyDialog() }
    }

    private fun sendMessage() {
        val userText = binding.editMessage.text.toString().trim()
        if (userText.isEmpty()) return

        val apiKey = getSavedApiKey()
        if (apiKey.isEmpty()) { showApiKeyDialog(); return }

        addUserMessage(userText)
        binding.editMessage.text.clear()
        hideKeyboard()
        setTypingVisible(true)
        binding.btnSend.isEnabled = false

        lifecycleScope.launch {
            val reply = GeminiApiClient.sendMessage(apiKey, messageHistory.toList())
            setTypingVisible(false)
            binding.btnSend.isEnabled = true
            addBotMessage(reply)
        }
    }

    private fun addUserMessage(text: String) {
        val msg = Message(text, Message.SENDER_USER)
        messageHistory.add(msg)
        chatAdapter.addMessage(msg)
        scrollToBottom()
    }

    private fun addBotMessage(text: String) {
        val msg = Message(text, Message.SENDER_BOT)
        messageHistory.add(msg)
        chatAdapter.addMessage(msg)
        scrollToBottom()
    }

    private fun scrollToBottom() {
        if (chatAdapter.itemCount > 0)
            binding.recyclerView.smoothScrollToPosition(chatAdapter.itemCount - 1)
    }

    private fun setTypingVisible(visible: Boolean) {
        binding.typingIndicator.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun showApiKeyDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_api_key, null)
        val inputField = dialogView.findViewById<EditText>(R.id.etApiKey)
        inputField.setText(getSavedApiKey())

        AlertDialog.Builder(this)
            .setTitle("🔑 Gemini API Key")
            .setMessage("Get your free key at:\naistudio.google.com/app/apikey")
            .setView(dialogView)
            .setPositiveButton("Save") { _, _ ->
                val key = inputField.text.toString().trim()
                if (key.isNotEmpty()) {
                    saveApiKey(key)
                    Toast.makeText(this, "API Key saved!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun saveApiKey(key: String) =
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_API_KEY, key).apply()

    private fun getSavedApiKey(): String =
        getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_API_KEY, "") ?: ""

    private fun hideKeyboard() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.editMessage.windowToken, 0)
    }
}
