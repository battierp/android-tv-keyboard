package com.example.keyboard

/**
 * Lightweight zero-latency offline frequency dictionary tailored for TV search, streaming,
 * login, and everyday English typing.
 */
class OfflineTrieDictionary {

  private class TrieNode {
    val children = HashMap<Char, TrieNode>()
    var frequencyRank: Int? = null
    var word: String? = null
  }

  private val root = TrieNode()

  init {
    COMMON_TV_AND_ENGLISH_WORDS.forEachIndexed { index, word ->
      insert(word, rank = index)
    }
  }

  private fun insert(word: String, rank: Int) {
    var node = root
    for (ch in word) {
      node = node.children.getOrPut(ch) { TrieNode() }
    }
    if (node.frequencyRank == null || rank < node.frequencyRank!!) {
      node.frequencyRank = rank
      node.word = word
    }
  }

  fun suggest(prefix: String, maxResults: Int = 5): List<String> {
    val clean = prefix.trim().lowercase()
    if (clean.isEmpty()) return DEFAULT_STARTER_SUGGESTIONS.take(maxResults)

    var node = root
    for (ch in clean) {
      node = node.children[ch] ?: return emptyList()
    }

    val matches = ArrayList<Pair<Int, String>>(24)
    collectWords(node, matches, limit = 60)

    val sorted = matches
      .sortedWith(compareBy<Pair<Int, String>> { it.first }.thenBy { it.second.length })
      .map { it.second }
      .distinct()
      .toMutableList()

    // Match capitalization of the prefix if user started with uppercase
    val isAllUpper = prefix.length > 1 && prefix.all { it.isUpperCase() }
    val isCapitalized = prefix.firstOrNull()?.isUpperCase() == true
    return sorted.take(maxResults).map { suggestion ->
      when {
        isAllUpper -> suggestion.uppercase()
        isCapitalized -> suggestion.replaceFirstChar { it.uppercase() }
        else -> suggestion
      }
    }
  }

  private fun collectWords(
    node: TrieNode,
    out: MutableList<Pair<Int, String>>,
    limit: Int,
  ) {
    if (out.size >= limit) return
    val w = node.word
    val rank = node.frequencyRank
    if (w != null && rank != null) {
      out.add(rank to w)
    }
    for (child in node.children.values) {
      collectWords(child, out, limit)
      if (out.size >= limit) return
    }
  }

  companion object {
    private val DEFAULT_STARTER_SUGGESTIONS = listOf(
      "the", "movie", "show", "youtube", "netflix",
    )

    // Ordered roughly by living-room / TV search & everyday English frequency
    private val COMMON_TV_AND_ENGLISH_WORDS = listOf(
      "the", "and", "for", "you", "that", "with", "this", "have", "from", "they",
      "movie", "movies", "show", "shows", "series", "season", "episode", "watch",
      "live", "news", "sports", "music", "video", "videos", "youtube", "netflix",
      "prime", "disney", "hulu", "google", "android", "stream", "streaming", "trailer",
      "search", "channel", "channels", "comedy", "action", "drama", "thriller",
      "horror", "anime", "documentary", "family", "kids", "cartoon", "gaming",
      "game", "games", "highlights", "football", "basketball", "soccer", "baseball",
      "tennis", "racing", "weather", "forecast", "today", "tonight", "weekend",
      "best", "top", "new", "latest", "popular", "trending", "free", "full",
      "what", "when", "where", "which", "who", "why", "how", "can", "will", "would",
      "about", "after", "again", "all", "also", "always", "another", "any", "are",
      "around", "back", "because", "been", "before", "being", "between", "both",
      "but", "came", "come", "could", "day", "days", "did", "different", "does",
      "doing", "done", "down", "during", "each", "even", "every", "find", "first",
      "found", "get", "getting", "give", "good", "great", "had", "has", "help",
      "her", "here", "him", "his", "home", "house", "into", "just", "keep", "know",
      "last", "life", "like", "little", "long", "look", "looking", "made", "make",
      "many", "may", "more", "most", "much", "must", "name", "need", "never", "next",
      "night", "not", "now", "number", "off", "often", "old", "one", "only", "open",
      "other", "our", "out", "over", "own", "part", "people", "place", "play",
      "player", "playlist", "please", "point", "podcast", "program", "put", "quick",
      "really", "review", "right", "room", "run", "said", "same", "saw", "say",
      "screen", "second", "see", "seem", "set", "settings", "several", "she",
      "should", "side", "since", "small", "some", "something", "song", "songs",
      "sound", "start", "state", "still", "story", "study", "such", "system",
      "take", "tell", "than", "thank", "thanks", "their", "them", "then", "there",
      "these", "thing", "things", "think", "those", "though", "three", "through",
      "time", "times", "together", "too", "turn", "two", "under", "until", "update",
      "use", "used", "using", "very", "want", "was", "water", "way", "ways", "week",
      "well", "were", "what", "while", "white", "will", "window", "without", "work",
      "world", "year", "years", "your", "account", "address", "album", "app", "apps",
      "audio", "auto", "away", "baby", "band", "battle", "beautiful", "begin",
      "behind", "believe", "better", "big", "black", "blue", "book", "books",
      "break", "bright", "bring", "brother", "build", "business", "call", "camera",
      "cancel", "card", "care", "car", "cars", "case", "cat", "catch", "center",
      "change", "check", "child", "children", "choice", "city", "class", "clean",
      "clear", "click", "close", "club", "code", "coffee", "cold", "collect",
      "color", "colors", "computer", "concert", "connect", "continue", "control",
      "cook", "cooking", "cool", "copy", "country", "course", "cover", "create",
      "dark", "data", "date", "deal", "deep", "delete", "design", "detail",
      "device", "dinner", "direct", "discover", "display", "doctor", "dog", "door",
      "download", "dream", "drive", "driver", "early", "earth", "easy", "eat",
      "edit", "email", "end", "energy", "enjoy", "enough", "enter", "equal",
      "error", "evening", "event", "ever", "everyone", "everything", "example",
      "extra", "eye", "face", "fact", "fall", "fast", "father", "favorite",
      "feature", "feel", "feeling", "few", "field", "fight", "file", "film",
      "films", "final", "finally", "fine", "finish", "fire", "fish", "five",
      "floor", "follow", "food", "force", "forget", "form", "forward", "four",
      "friend", "friends", "front", "fun", "funny", "future", "galaxy", "garden",
      "general", "girl", "glass", "gold", "golden", "gone", "green", "ground",
      "group", "grow", "guess", "guide", "guitar", "half", "hand", "happen",
      "happy", "hard", "head", "health", "hear", "heart", "heat", "heavy",
      "hello", "high", "history", "hit", "hold", "holiday", "hope", "hot", "hotel",
      "hour", "hours", "human", "hundred", "idea", "image", "important", "include",
      "info", "inside", "install", "instead", "interest", "internet", "island",
      "issue", "item", "jacket", "job", "join", "journey", "jump", "keyboard",
      "key", "keys", "kind", "king", "kitchen", "land", "language", "large", "late",
      "laugh", "launch", "learn", "least", "leave", "left", "less", "letter",
      "level", "light", "line", "list", "listen", "local", "lock", "login",
      "longer", "lose", "lost", "love", "low", "luck", "lucky", "lunch", "machine",
      "magic", "mail", "main", "major", "man", "manage", "manager", "map", "mark",
      "market", "master", "match", "matter", "maybe", "mean", "media", "meet",
      "member", "memory", "menu", "message", "middle", "might", "mile", "mind",
      "mine", "minute", "minutes", "miss", "mode", "model", "modern", "moment",
      "money", "month", "months", "moon", "morning", "mother", "mountain", "move",
      "much", "museum", "myself", "national", "natural", "nature", "near", "nearly",
      "network", "nice", "nobody", "noise", "none", "normal", "north", "note",
      "nothing", "notice", "ocean", "offer", "office", "often", "okay", "once",
      "online", "order", "original", "outside", "page", "paint", "pair", "paper",
      "parent", "park", "party", "pass", "password", "past", "path", "pause",
      "pay", "peace", "perfect", "person", "phone", "photo", "photos", "pick",
      "picture", "piece", "plan", "planet", "plant", "plus", "popular", "port",
      "position", "possible", "power", "practice", "prepare", "present", "press",
      "pretty", "price", "print", "private", "probably", "problem", "product",
      "profile", "project", "protect", "provide", "public", "pull", "push",
      "quality", "question", "quickly", "quiet", "quite", "radio", "rain", "raise",
      "range", "rate", "rather", "reach", "read", "ready", "real", "reason",
      "receive", "recent", "record", "red", "reduce", "remember", "remote",
      "remove", "repeat", "replace", "reply", "report", "request", "reset",
      "rest", "result", "return", "rich", "ride", "ring", "rise", "river", "road",
      "rock", "role", "round", "rule", "safe", "save", "scene", "school",
      "science", "score", "sea", "season", "seat", "secret", "secure", "select",
      "send", "sense", "serious", "serve", "service", "session", "seven", "share",
      "sharp", "short", "shot", "should", "shout", "show", "sign", "signal",
      "simple", "since", "sing", "single", "sister", "sit", "site", "six", "size",
      "skill", "sky", "sleep", "slow", "smile", "snow", "social", "soft",
      "solution", "somebody", "someone", "something", "sometimes", "soon", "sorry",
      "sort", "source", "south", "space", "speak", "special", "speed", "spend",
      "sport", "spot", "spring", "square", "stage", "stand", "star", "stars",
      "station", "stay", "step", "stop", "store", "storm", "straight", "strange",
      "street", "strong", "student", "studio", "style", "subject", "success",
      "sudden", "summer", "sun", "sunday", "super", "support", "sure", "surface",
      "surprise", "sweet", "switch", "table", "talk", "taste", "teach", "team",
      "tech", "technology", "television", "ten", "term", "test", "text", "theater",
      "theme", "theory", "third", "thousand", "throw", "ticket", "tight", "title",
      "tomorrow", "tone", "top", "total", "touch", "tour", "town", "track",
      "trade", "train", "travel", "tree", "trial", "trick", "trip", "true", "trust",
      "truth", "try", "tuesday", "tune", "tv", "type", "understand", "unit",
      "united", "universe", "unless", "upload", "user", "username", "usual",
      "usually", "value", "various", "version", "view", "village", "visit",
      "voice", "volume", "wait", "wake", "walk", "wall", "war", "warm", "wash",
      "waste", "watch", "wave", "wear", "weather", "website", "wednesday", "weight",
      "welcome", "west", "western", "whatever", "wheel", "whenever", "wherever",
      "whether", "whole", "wide", "wife", "wild", "win", "wind", "wine", "winner",
      "winter", "wire", "wireless", "wise", "wish", "within", "woman", "women",
      "wonder", "wonderful", "wood", "word", "words", "worker", "write", "writer",
      "wrong", "yard", "yellow", "yesterday", "young", "zero", "zone",
      // Useful streaming / domain / TV words
      "gmail", "com", "org", "net", "http", "https", "www", "hdmi", "wifi",
      "bluetooth", "subtitle", "subtitles", "captions", "playlist", "episode",
      "premiere", "recap", "soundtrack", "workout", "yoga", "meditation",
      "recipe", "recipes", "podcast", "comedy", "standup", "highlights",
      "tutorial", "unboxing", "review", "reviews", "livestream", "shorts",
    )
  }
}
