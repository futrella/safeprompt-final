package edu.wit.comp1050.safeprompt;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Scanner;


 
public class Advisor {

    private ArrayList<String> customWords = new ArrayList<>();

    //Checks every word in the text and returns what it found.
    public ArrayList<Detection> scan(String text) {
        ArrayList<Detection> list = new ArrayList<>();
        String[] words = text.split(" ");

        for (int i = 0; i < words.length; i++) {
            String word = cleanWord(words[i]);
            int digits = countDigits(word);
            int phoneWords = spacedPhoneLength(words, i);

            if (phoneWords > 0) {
                // Join the pieces back together: "(617)" + " " + "555-0123"
                String phone = words[i];
                for (int k = 1; k < phoneWords; k++) {
                    phone = phone + " " + words[i + k];
                }
                list.add(new Detection("PHONE", cleanWord(phone), "MEDIUM"));
                i = i + phoneWords - 1;   // skip the words that were part of this phone number
            } else if (word.contains("@") && word.contains(".")) {
                list.add(new Detection("EMAIL", word, "MEDIUM"));
            } else if (isApiKey(word)) {
                list.add(new Detection("API_KEY", word, "HIGH"));
            } else if (digits == 9) {                list.add(new Detection("SSN", word, "HIGH"));
            } else if (digits == 10) {
                list.add(new Detection("PHONE", word, "MEDIUM"));
            } else if (digits >= 13 && digits <= 16) {
                list.add(new Detection("CARD", word, "HIGH"));
            }
        }

        for (String custom : customWords) {
            if (text.contains(custom)) {
                list.add(new Detection("CUSTOM", custom, "HIGH"));
            }
        }
        return list;
    }

    //Replaces each accepted detection witth its placeholder
    public String redact(String text, ArrayList<Detection> list) {
        String safe = text;
        for (Detection d : list) {
            if (d.isAccepted()) {
                safe = safe.replace(d.getText(), d.getPlaceholder());
            }
        }
        return safe;
    }

    //Any accepted HIGH: "Do not send". Any accepted MEDIUM: "Review suggested"
    public String getVerdict(ArrayList<Detection> list) {
        boolean hasMedium = false;
        for (Detection d : list) {
            if (d.isAccepted() && d.getRisk().equals("HIGH")) {
                return "Do not send";
            }
            if (d.isAccepted() && d.getRisk().equals("MEDIUM")) {
                hasMedium = true;
            }
        }
        if (hasMedium) {
            return "Review suggested";
        }
        return "Safe to send";
    }

    //countDigits("603-123-4567") returns 10
    public int countDigits(String word) {
        int count = 0;
        for (int i = 0; i < word.length(); i++) {
            if (Character.isDigit(word.charAt(i))) {
                count++;
            }
        }
        return count;
    }
    
    
     //Checks for a phone number written with spaces, starting at words[i].
     //"(617) 555-0123" is 2 words: 3 digits, then 7 digits.
     //"617 555 0123" is 3 words: 3 digits, then 3, then 4.
     //Returns how many words the phone number uses, or 0 if there isn't one.
    public int spacedPhoneLength(String[] words, int i) {
        if (!isNumberPiece(words[i]) || countDigits(words[i]) != 3) {
            return 0;
        }
        // 3 digits, then 7: "(617) 555-0123"
        if (i + 1 < words.length) {
            String next = cleanWord(words[i + 1]);
            if (isNumberPiece(next) && countDigits(next) == 7) {
                return 2;
            }
        }
        // 3 digits, then 3, then 4: "617 555 0123"
        if (i + 2 < words.length) {
            String middle = words[i + 1];
            String last = cleanWord(words[i + 2]);
            if (isNumberPiece(middle) && countDigits(middle) == 3
                    && isNumberPiece(last) && countDigits(last) == 4) {
                return 3;
            }
        }
        return 0;
    }

    //True if the word is only digits and phone symbols ( ) - and has at least one digit
    public boolean isNumberPiece(String word) {
        if (countDigits(word) == 0) {
            return false;
        }
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (!Character.isDigit(c) && c != '(' && c != ')' && c != '-') {
                return false;
            }
        }
        return true;
    }

     //True if the word looks like an API key: it starts with a common key prefix
     //(like "sk-" or "AKIA"), or it is one long word (20+ characters) mixing
     //letters and digits. Web links, emails and file names are not counted.
    public boolean isApiKey(String word) {
        if (word.length() < 20 || word.contains("@") || word.contains("/") || word.contains(".")) {
            return false;
        }
        String[] prefixes = {"sk-", "sk_", "AKIA", "AIza", "ghp_", "xoxb-", "xoxp-"};
        for (String prefix : prefixes) {
            if (word.startsWith(prefix)) {
                return true;
            }
        }
        boolean hasLetter = false;
        boolean hasDigit = false;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (Character.isLetter(c)) {
                hasLetter = true;
            } else if (Character.isDigit(c)) {
                hasDigit = true;
            }
        }
        return hasLetter && hasDigit;
    }

    //Removes punctuation from the end, "andrew@wit.edu," becomes "andrew@wit.edu"
    public String cleanWord(String word) {
        while (word.length() > 0 && !Character.isLetterOrDigit(word.charAt(word.length() - 1))) {
            word = word.substring(0, word.length() - 1);
        }
        return word;
    }

    //Custom words and file handling

    public ArrayList<String> getCustomWords() {
        return customWords;
    }

    //Adds a word. Returns false if it is blank or already saved
    public boolean addCustomWord(String word) {
        word = word.trim();
        if (word.isEmpty() || customWords.contains(word)) {
            return false;
        }
        customWords.add(word);
        return true;
    }

    //Reads one word per line. A missing file just means no words yet
    public void loadCustomWords(String fileName) {
        customWords.clear();
        try {
            Scanner in = new Scanner(new File(fileName));
            while (in.hasNextLine()) {
                addCustomWord(in.nextLine());
            }
            in.close();
        } catch (FileNotFoundException e) {
            // no file yet: start with an empty list
        }
    }

    //Writes one word per line. Returns false if the file could not be written.
    public boolean saveCustomWords(String fileName) {
        try {
            PrintWriter out = new PrintWriter(new FileWriter(fileName));
            for (String word : customWords) {
                out.println(word);
            }
            out.close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
