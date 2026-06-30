package com.taivs.socialmedia.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Formatter;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ConversationHashUtil {

    private ConversationHashUtil() {}
    public static String generateParticipantsHash(List<UUID> userIds) {
        String joined = userIds.stream()
                .sorted()
                .map(UUID::toString)
                .collect(Collectors.joining("_"));

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(joined.getBytes());

            Formatter formatter = new Formatter();
            for (byte b : hash) {
                formatter.format("%02x", b);
            }
            String hex = formatter.toString();
            formatter.close();
            return hex.length() > 64 ? hex.substring(0, 64) : hex;
        } catch (NoSuchAlgorithmException e) {
            return joined.length() > 64 ? joined.substring(0, 64) : joined;
        }
    }
}

