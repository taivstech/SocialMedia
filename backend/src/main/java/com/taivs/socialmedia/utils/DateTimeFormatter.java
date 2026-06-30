package com.taivs.socialmedia.utils;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

@Component
public class DateTimeFormatter {

    private Map<Long, Function<Instant, String>> strategyMap = new LinkedHashMap<>();

    public DateTimeFormatter() {
        strategyMap.put(60L, this::formatInSeconds);
        strategyMap.put(3600L, this::formatInMinutes);
        strategyMap.put(86400L, this::formatInHours);
        strategyMap.put(604800L, this::formatInDays);
        strategyMap.put(Long.MAX_VALUE, this::formatInDate);
    }

    private String formatInSeconds(Instant instant) {
        long existedSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());
        
        if (existedSeconds < 5) {
            return "Just now";
        }
        
        return existedSeconds + "s";
    }

    private String formatInMinutes(Instant instant) {
        long existedSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());
        return existedSeconds / 60 + "m";
    }

    private String formatInHours(Instant instant) {
        long existedSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());
        return existedSeconds / 3600 + "h";
    }

    private String formatInDays(Instant instant) {
        long existedSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());
        return existedSeconds / 86400 + "d";
    }

    private String formatInDate(Instant instant) {
        LocalDateTime localDateTime = instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
        java.time.format.DateTimeFormatter dateTimeFormatter;

        LocalDateTime now = LocalDateTime.now();
        if (localDateTime.getYear() == now.getYear()) {
            dateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("MMM dd");
        } else {
            dateTimeFormatter = java.time.format.DateTimeFormatter.ofPattern("MMM dd, yyyy");
        }
        
        return localDateTime.format(dateTimeFormatter);
    }

    public String format(Instant instant) {
        if (instant == null) {
            return "";
        }

        long existedSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());
        if (existedSeconds < 0) {
            return "Just now";
        }

        var strategy = strategyMap.entrySet().stream()
                .filter(longFunctionEntry -> existedSeconds < longFunctionEntry.getKey())
                .findFirst()
                .orElseThrow();

        return strategy.getValue().apply(instant);
    }

    public String formatDetailed(Instant instant) {
        if (instant == null) {
            return "";
        }

        long existedSeconds = ChronoUnit.SECONDS.between(instant, Instant.now());

        if (existedSeconds < 5) {
            return "Just now";
        } else if (existedSeconds < 60) {
            return existedSeconds + " seconds ago";
        } else if (existedSeconds < 3600) {
            long minutes = existedSeconds / 60;
            return minutes + (minutes > 1 ? " minutes ago" : " minute ago");
        } else if (existedSeconds < 86400) {
            long hours = existedSeconds / 3600;
            return hours + (hours > 1 ? " hours ago" : " hour ago");
        } else if (existedSeconds < 604800) {
            long days = existedSeconds / 86400;
            return days + (days > 1 ? " days ago" : " day ago");
        } else {
            return formatInDate(instant);
        }
    }
}


