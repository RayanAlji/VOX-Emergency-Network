       if (history.length() == 0) {
            historyText.text = "No alerts yet"
            return
        }

        val lines = mutableListOf<String>()

        for (i in 0 until history.length()) {
            lines.add("• ${history.getString(i)}")
        }

        historyText.text = lines.joinToString("\n")
    }

    override fun onDestroy() {
        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }

        cameraExecutor.shutdown()
        super.onDestroy()
    }
}
